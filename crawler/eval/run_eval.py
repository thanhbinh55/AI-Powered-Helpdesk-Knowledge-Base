#!/usr/bin/env python3
"""Run the frozen evaluation questions against an isolated Clarune backend."""

import argparse
import hashlib
import json
import os
import subprocess
import tempfile
import time
from datetime import datetime, timezone
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode, urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener
from uuid import uuid4

HERE = Path(__file__).resolve().parent
QUESTIONS = HERE / "questions.json"
CORPUS = HERE.parent / "corpus" / "electronics-faq-policy"
FIXTURES = HERE / "fixtures"
TOP_K = 5
MIN_SIMILARITY = 0.72
RETRY_STATUSES = {429, 502, 504}
STATUSES = {"GENERATED", "INSUFFICIENT_EVIDENCE", "FAILED"}
DOCUMENT_STATES = {"PUBLISHED": ("READY", True), "READY": ("READY", False),
                   "ARCHIVED": ("ARCHIVED", False)}


class EvalError(Exception):
    pass


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class Api:
    def __init__(self, base_url):
        self.base_url = base_url.rstrip("/")
        self.opener = build_opener(NoRedirect())
        self.secrets = set()

    def request(self, method, path, payload=None, token=None, multipart=None):
        headers = {"Accept": "application/json"}
        body = None
        if payload is not None:
            body = json.dumps(payload).encode()
            headers["Content-Type"] = "application/json"
        if multipart is not None:
            body, boundary = multipart
            headers["Content-Type"] = f"multipart/form-data; boundary={boundary}"
        if token:
            headers["Authorization"] = f"Bearer {token}"
        request = Request(f"{self.base_url}/api/v1{path}", data=body, method=method, headers=headers)
        try:
            with self.opener.open(request, timeout=30) as response:
                status, raw = response.status, response.read()
        except HTTPError as error:
            with error:
                status, raw = error.code, error.read()
        except (URLError, OSError):
            return None, {"error": {"code": "TRANSPORT_ERROR"}}
        try:
            body = json.loads(raw) if raw else {}
        except (ValueError, UnicodeError):
            body = {}
        return status, body if isinstance(body, dict) else {}

    def checked(self, method, path, **kwargs):
        status, body = self.request(method, path, **kwargs)
        if status is None or not 200 <= status < 300 or "data" not in body:
            raise EvalError(f"{method} {path.split('?')[0]}: HTTP {status} ({error_code(status, body)})")
        return body

    def session(self, email, password):
        self.secrets.add(password)
        token, expires = None, 0

        def current_token():
            nonlocal token, expires
            if time.monotonic() >= expires:
                start = time.monotonic()
                login = self.checked("POST", "/auth/login", payload={"email": email, "password": password})["data"]
                token = login["accessToken"]
                self.secrets.add(token)
                ttl = login["expiresInSeconds"]
                expires = start + ttl - min(30, ttl / 2)
            return token

        return current_token

    def redact(self, value):
        if isinstance(value, str):
            for secret in sorted(self.secrets, key=len, reverse=True):
                value = value.replace(secret, "[REDACTED]")
        elif isinstance(value, list):
            value = [self.redact(item) for item in value]
        elif isinstance(value, dict):
            value = {key: self.redact(item) for key, item in value.items()}
        return value


def error_code(status, body):
    error = body.get("error")
    code = error.get("code") if isinstance(error, dict) else None
    return code or (f"HTTP_{status}" if status is not None else "TRANSPORT_ERROR")


def upload_fixture(api, admin, fixture):
    path = FIXTURES / fixture["path"]
    boundary = f"ClaruneEval{uuid4().hex}"
    body = (
        f"--{boundary}\r\n"
        f'Content-Disposition: form-data; name="title"\r\n\r\n{fixture["title"]}\r\n'
        f"--{boundary}\r\n"
        f'Content-Disposition: form-data; name="file"; filename="{path.name}"\r\n'
        "Content-Type: text/markdown\r\n\r\n"
    ).encode() + path.read_bytes() + f"\r\n--{boundary}--\r\n".encode()
    return api.checked("POST", "/knowledge/documents", token=admin(),
                       multipart=(body, boundary))["data"]


def document_state(document):
    return document["status"], document["published"]


def require_state(title, document, target):
    if document is None:
        raise EvalError(f"Missing document: {title!r}. Seed the evaluation database first.")
    if document["title"] != title or document_state(document) != DOCUMENT_STATES[target]:
        status, published = document_state(document)
        raise EvalError(f"Wrong document state for {title!r}: expected {target}, got {status} (published={published})")


def prepare_documents(api, admin):
    corpus = json.loads((CORPUS / "manifest.json").read_bytes())["documents"]
    fixtures = json.loads((FIXTURES / "manifest.json").read_bytes())["documents"]
    expected = {entry["title"] for entry in corpus + fixtures}
    documents = {}
    page = 0
    while True:
        ledger = api.checked("GET", f"/knowledge/documents?page={page}&size=100", token=admin())
        for document in ledger["data"]:
            title = document["title"]
            if title in expected:
                if title in documents:
                    raise EvalError(f"Duplicate document title: {title!r}")
                documents[title] = document
        page += 1
        if page >= ledger["page"]["totalPages"]:
            break

    for entry in corpus:
        title = entry["title"]
        require_state(title, documents.get(title), "PUBLISHED")

    for fixture in fixtures:
        title, target = fixture["title"], fixture["state"]
        document = documents.get(title)
        if document is None:
            document = upload_fixture(api, admin, fixture)
        path = f'/knowledge/documents/{document["id"]}'
        deadline = time.monotonic() + 60
        while document["status"] in {"UPLOADED", "PROCESSING"}:
            if time.monotonic() >= deadline:
                raise EvalError(f"Timed out waiting for fixture {title!r} to become READY")
            time.sleep(2.5)
            document = api.checked("GET", path, token=admin())["data"]
        if target in {"PUBLISHED", "ARCHIVED"} and document_state(document) == DOCUMENT_STATES["READY"]:
            document = api.checked("POST", f"{path}/publish", token=admin())["data"]
        if target == "ARCHIVED" and document_state(document) == DOCUMENT_STATES["PUBLISHED"]:
            document = api.checked("POST", f"{path}/archive", token=admin())["data"]
        require_state(title, document, target)


class Generator:
    def __init__(self, request, clock=time.monotonic, sleep=time.sleep):
        self.request = request
        self.clock = clock
        self.sleep = sleep
        self.last_start = None

    def generate(self, path, agent, attempts):
        for _ in range(4):
            if self.last_start is not None:
                delay = self.last_start + 13 - self.clock()
                if delay > 0:
                    self.sleep(delay)
            token = agent()
            start = self.last_start = self.clock()
            http_status, body = self.request("POST", path, token=token)
            elapsed = self.clock() - start
            data = body.get("data")
            if http_status is not None and 200 <= http_status < 300:
                valid = isinstance(data, dict) and data.get("status") in STATUSES
                code = data.get("errorCode") if valid else "INVALID_RESPONSE"
                if valid and data["status"] == "FAILED":
                    code = code or "FAILED"
            else:
                valid = False
                code = error_code(http_status, body)
            attempts.append({"http_status": http_status, "error_code": code, "seconds": round(elapsed, 3)})
            if http_status in RETRY_STATUSES:
                continue
            if (http_status is not None and 400 <= http_status < 500) or code == "INVALID_RESPONSE":
                raise EvalError(f"Suggestion request failed: HTTP {http_status} ({code})")
            return data if valid else {}
        return {}


def automatic_checks(question, result):
    cited = {item["title"] for item in result["citations"]}
    retrieved = {item["title"] for item in result["retrieved"]}
    eligible = {item["title"] for item in result["retrieved"] if item["score"] >= MIN_SIMILARITY}
    expected = set(question["expected_sources"])
    answer = (result["answer"] or "").casefold()
    return {
        "expected_cited": bool(cited & expected),
        "expected_retrieved": bool(eligible & expected),
        "forbidden_source_found": bool((cited | retrieved) & set(question.get("forbidden_sources", []))),
        "forbidden_text_found": any(term.casefold() in answer for term in question.get("forbidden_text", [])),
        "probe_retrieved": not question.get("probe_sources") or bool(eligible & set(question["probe_sources"])),
    }


def run_case(api, agent, customer, generator, question, result):
    ticket = api.checked("POST", "/tickets", token=customer(), payload={
        "subject": question["subject"], "description": question["question"],
    })["data"]
    path = f'/tickets/{ticket["id"]}'
    api.checked("POST", f"{path}/claim", token=agent(), payload={"version": ticket["version"]})
    query = urlencode({"q": question["subject"] + "\n" + question["question"], "limit": TOP_K})
    items = api.checked("GET", f"/knowledge/search?{query}", token=agent())["data"]
    result["retrieved"] = [
        {"title": item["documentTitle"], "chunk_id": item["chunkId"], "score": item["similarityScore"],
         "above_threshold": item["similarityScore"] >= MIN_SIMILARITY}
        for item in items
    ]
    draft = generator.generate(f"{path}/ai-suggestions", agent, result["attempts"])
    result.update(status=draft.get("status", "FAILED"), answer=draft.get("suggestedText"),
                  latency_ms=draft.get("latencyMs"), citations=[
                      {"order": item["citationOrder"], "title": item["documentTitle"], "chunk_id": item["chunkId"],
                       "excerpt": item["excerpt"], "score": item["score"]}
                      for item in draft.get("citations", [])
                  ])
    return draft


def checkpoint(path, document):
    # Keep the previous complete snapshot if writing is interrupted.
    temporary = tempfile.NamedTemporaryFile(mode="w", encoding="utf-8", dir=path.parent, delete=False)
    snapshot = Path(temporary.name)
    try:
        with temporary:
            json.dump(document, temporary, ensure_ascii=False, indent=2)
            temporary.write("\n")
        snapshot.replace(path)
    finally:
        snapshot.unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("--only", metavar="ID[,ID]")
    args = parser.parse_args()
    raw = QUESTIONS.read_bytes()
    questions = json.loads(raw)["cases"]
    if args.only is not None:
        ids = {case_id.strip() for case_id in args.only.split(",")}
        unknown = ids - {question["id"] for question in questions}
        if unknown:
            parser.error("unknown case IDs: " + ", ".join(repr(case_id) for case_id in sorted(unknown)))
        questions = [question for question in questions if question["id"] in ids]
    base_url = os.environ.get("API_BASE_URL", "http://localhost:8080")
    url = urlsplit(base_url)
    if url.scheme not in {"http", "https"} or not url.hostname or url.username or url.password or url.query or url.fragment:
        parser.error("API_BASE_URL must be an HTTP(S) backend URL without credentials, query, or fragment")
    api = Api(base_url)
    try:
        admin_password = os.environ.get("BOOTSTRAP_ADMIN_PASSWORD")
        demo_password = os.environ.get("DEMO_USER_PASSWORD")
        if not admin_password or not demo_password:
            raise EvalError("Set BOOTSTRAP_ADMIN_PASSWORD and DEMO_USER_PASSWORD in the environment")
        admin = api.session(os.environ.get("BOOTSTRAP_ADMIN_EMAIL", "admin@clarune.vn"), admin_password)
        agent = api.session("agent1@clarune.vn", demo_password)
        customer = api.session("customer1@clarune.vn", demo_password)
        metadata = {
            "started_at": datetime.now(timezone.utc).isoformat(),
            "git_revision": subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=HERE, text=True).strip(),
            "questions_sha256": hashlib.sha256(raw).hexdigest(),
            "model_name": None, "prompt_version": None, "top_k": TOP_K, "min_similarity": MIN_SIMILARITY,
        }
        output = {"metadata": metadata, "cases": []}
        with args.output.open("x", encoding="utf-8") as stream:
            json.dump(output, stream, ensure_ascii=False, indent=2)
        prepare_documents(api, admin)
        generator = Generator(api.request)
        for question in questions:
            result = {"id": question["id"], "attempts": [], "status": "FAILED", "answer": None,
                      "citations": [], "retrieved": [], "latency_ms": None}
            stop_error = None
            try:
                draft = run_case(api, agent, customer, generator, question, result)
                for key, field in (("model_name", "modelName"), ("prompt_version", "promptVersion")):
                    if draft.get(field) is not None:
                        metadata[key] = api.redact(draft[field])
            except EvalError as error:
                stop_error = error
            if result["attempts"]:
                result["automatic_checks"] = automatic_checks(question, result)
                for key in ("answer", "citations", "retrieved", "attempts"):
                    result[key] = api.redact(result[key])
                output["cases"].append(result)
                checkpoint(args.output, output)
                print(f'{result["id"]} {result["status"]} ({len(result["attempts"])} attempts)', flush=True)
            if stop_error:
                raise stop_error
    except (EvalError, OSError, KeyError, ValueError, subprocess.CalledProcessError) as error:
        parser.exit(1, api.redact(f"Evaluation stopped: {error}\n"))


if __name__ == "__main__":
    main()
