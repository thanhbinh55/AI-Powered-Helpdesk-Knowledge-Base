#!/usr/bin/env python3
from __future__ import annotations

"""
SCRUM-49: Seed demo accounts, Electronics FAQ/Policy KB documents, and sample tickets
against a running Clarune backend (default: http://localhost:8080).
Idempotent: safe to re-run without creating duplicate users or documents.
"""
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

BASE_URL = os.environ.get("API_BASE_URL", "http://localhost:8080").rstrip("/")
ADMIN_EMAIL = os.environ.get("BOOTSTRAP_ADMIN_EMAIL", "admin@clarune.vn")
ADMIN_PASSWORD = os.environ.get("BOOTSTRAP_ADMIN_PASSWORD", "")
DEMO_PASSWORD = os.environ.get("DEMO_USER_PASSWORD", "")
CORPUS_DIR = Path(__file__).resolve().parent.parent / "crawler" / "corpus" / "electronics-faq-policy"


def http_json(method: str, path: str, payload=None, token: str | None = None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"Accept": "application/json"}
    if data is not None:
        headers["Content-Type"] = "application/json"
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(f"{BASE_URL}{path}", data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            raw = resp.read().decode()
            return resp.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as err:
        raw = err.read().decode()
        return err.code, json.loads(raw) if raw else {}


def upload_markdown(token: str, title: str, file_path: Path):
    boundary = f"----ClaruneBoundary{int(time.time() * 1000)}"
    content = file_path.read_bytes()
    body = (
        f"--{boundary}\r\n"
        f'Content-Disposition: form-data; name="title"\r\n\r\n{title}\r\n'
        f"--{boundary}\r\n"
        f'Content-Disposition: form-data; name="file"; filename="{file_path.name}"\r\n'
        f"Content-Type: text/markdown\r\n\r\n"
    ).encode() + content + f"\r\n--{boundary}--\r\n".encode()
    req = urllib.request.Request(
        f"{BASE_URL}/api/v1/knowledge/documents",
        data=body,
        method="POST",
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": f"multipart/form-data; boundary={boundary}",
            "Accept": "application/json",
        },
    )
    with urllib.request.urlopen(req, timeout=20) as resp:
        return json.loads(resp.read().decode())["data"]


def login(email: str, password: str) -> str:
    code, res = http_json("POST", "/api/v1/auth/login", {"email": email, "password": password})
    if code != 200:
        raise RuntimeError(f"Login failed for {email}: HTTP {code} {res}")
    return res["data"]["accessToken"]


def require_status(code: int, response: dict, expected: int, action: str):
    if code != expected:
        error = response.get("error", {})
        raise RuntimeError(f"{action}: HTTP {code} {error.get('code', '')} {error.get('message', '')}".strip())
    return response["data"]


def seed_user(path: str, full_name: str, email: str, admin_token: str | None = None):
    payload = {"fullName": full_name, "email": email, "password": DEMO_PASSWORD}
    if admin_token is None:
        payload["confirmPassword"] = DEMO_PASSWORD
    code, response = http_json("POST", path, payload, token=admin_token)
    if code == 409 and response.get("error", {}).get("code") == "EMAIL_ALREADY_EXISTS":
        print(f"  Account {email}: already exists")
    else:
        require_status(code, response, 201, f"Create account {email}")
        print(f"  Account {email}: created")


def list_all(path: str, token: str, **filters):
    page = 0
    while True:
        query = urllib.parse.urlencode({"page": page, "size": 100, **filters})
        code, response = http_json("GET", f"{path}?{query}", token=token)
        yield from require_status(code, response, 200, f"List {path}")
        page += 1
        if page >= response["page"]["totalPages"]:
            return


def publish_when_ready(token: str, document: dict):
    doc_id = document["id"]
    path = f"/api/v1/knowledge/documents/{doc_id}"
    for _ in range(24):
        code, response = http_json("GET", path, token=token)
        detail = require_status(code, response, 200, f"Read document {doc_id}")
        if detail["published"]:
            return
        if detail["status"] == "READY":
            code, response = http_json("POST", f"{path}/publish", token=token)
            published = require_status(code, response, 200, f"Publish document {doc_id}")
            if not published["published"]:
                raise RuntimeError(f"Document {doc_id} is still unpublished")
            print(f"  Published KB doc {doc_id}")
            return
        if detail["status"] in ("FAILED", "ARCHIVED"):
            raise RuntimeError(f"Document {doc_id} is {detail['status']}: {detail.get('failureCode') or document['title']}")
        time.sleep(2.5)
    raise RuntimeError(f"Timed out waiting for document {doc_id} to be ready")


def main():
    if not ADMIN_PASSWORD or not DEMO_PASSWORD:
        raise SystemExit("Export BOOTSTRAP_ADMIN_PASSWORD and DEMO_USER_PASSWORD before running this script")
    print(f"Seeding Clarune demo data at {BASE_URL} ...")
    admin_token = login(ADMIN_EMAIL, ADMIN_PASSWORD)

    for full_name, email in [
        ("Nguyễn Văn An", "agent1@clarune.vn"),
        ("Trần Thị Bình", "agent2@clarune.vn"),
    ]:
        seed_user("/api/v1/admin/agents", full_name, email, admin_token)
        login(email, DEMO_PASSWORD)

    customer_tokens = []
    for full_name, email in [
        ("Lê Minh Khách", "customer1@clarune.vn"),
        ("Phạm Thu Hà", "customer2@clarune.vn"),
    ]:
        seed_user("/api/v1/auth/register", full_name, email)
        customer_tokens.append(login(email, DEMO_PASSWORD))

    manifest = json.loads((CORPUS_DIR / "manifest.json").read_text(encoding="utf-8"))
    existing_by_title = {d["title"]: d for d in list_all("/api/v1/knowledge/documents", admin_token)}

    pending_publish = []
    for doc in manifest.get("documents", []):
        title = doc["title"]
        existing = existing_by_title.get(title)
        if existing is not None:
            if not existing["published"]:
                pending_publish.append(existing)
            continue
        created = upload_markdown(admin_token, title, CORPUS_DIR / doc["path"])
        pending_publish.append(created)
        print(f"  Uploaded KB doc: {title}")

    for document in pending_publish:
        publish_when_ready(admin_token, document)

    samples = [
        (
            customer_tokens[0],
            "TV Samsung không lên nguồn",
            "TV Samsung 55 inch nhà mình bật không lên nguồn, đèn standby không sáng. Hướng dẫn kiểm tra giúp mình.",
        ),
        (
            customer_tokens[1],
            "TV mất tiếng khi cắm HDMI",
            "Khi mình cắm laptop qua cổng HDMI vào TV thì có hình nhưng không có tiếng. Cách xử lý như thế nào?",
        ),
    ]
    for token, subject, description in samples:
        if any(ticket["subject"] == subject for ticket in list_all("/api/v1/tickets", token, q=subject)):
            print(f"  Sample ticket '{subject}': already exists")
            continue
        code, response = http_json(
            "POST", "/api/v1/tickets", {"subject": subject, "description": description}, token=token,
        )
        require_status(code, response, 201, f"Create ticket '{subject}'")
        print(f"  Sample ticket '{subject}': created")

    print("Seed completed.")


if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, urllib.error.URLError) as exc:
        sys.exit(f"Seed failed: {exc}")
