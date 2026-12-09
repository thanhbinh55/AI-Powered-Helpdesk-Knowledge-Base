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
import urllib.request
from pathlib import Path

BASE_URL = os.environ.get("API_BASE_URL", "http://localhost:8080").rstrip("/")
ADMIN_EMAIL = os.environ.get("ADMIN_BOOTSTRAP_EMAIL", "admin@clarune.vn")
ADMIN_PASSWORD = os.environ.get("ADMIN_BOOTSTRAP_PASSWORD", "")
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


def main():
    if not ADMIN_PASSWORD or not DEMO_PASSWORD:
        raise SystemExit("Please set ADMIN_BOOTSTRAP_PASSWORD and DEMO_USER_PASSWORD in environment / .env")
    print(f"Seeding Clarune demo data at {BASE_URL} ...")
    admin_token = login(ADMIN_EMAIL, ADMIN_PASSWORD)

    for full_name, email in [
        ("Nguyễn Văn An", "agent1@clarune.vn"),
        ("Trần Thị Bình", "agent2@clarune.vn"),
    ]:
        code, _ = http_json(
            "POST",
            "/api/v1/admin/agents",
            {"fullName": full_name, "email": email, "password": DEMO_PASSWORD},
            token=admin_token,
        )
        print(f"  Agent {email}: {'created' if code == 201 else f'skipped (HTTP {code})'}")

    customer_tokens = []
    for full_name, email in [
        ("Lê Minh Khách", "customer1@clarune.vn"),
        ("Phạm Thu Hà", "customer2@clarune.vn"),
    ]:
        code, _ = http_json(
            "POST",
            "/api/v1/auth/register",
            {
                "fullName": full_name,
                "email": email,
                "password": DEMO_PASSWORD,
                "confirmPassword": DEMO_PASSWORD,
            },
        )
        print(f"  Customer {email}: {'created' if code == 201 else f'skipped (HTTP {code})'}")
        customer_tokens.append(login(email, DEMO_PASSWORD))

    manifest = json.loads((CORPUS_DIR / "manifest.json").read_text(encoding="utf-8"))
    _, existing_docs = http_json("GET", "/api/v1/knowledge/documents?page=0&size=100", token=admin_token)
    existing_by_title = {d["title"]: d for d in existing_docs.get("data", [])}

    pending_publish_ids = []
    for doc in manifest.get("documents", []):
        title = doc["title"]
        existing = existing_by_title.get(title)
        if existing is not None:
            if existing.get("status") != "PUBLISHED":
                pending_publish_ids.append(existing["id"])
                print(f"  Existing unpublished KB doc queued for publish: {title} ({existing.get('status')})")
            continue
        created = upload_markdown(admin_token, title, CORPUS_DIR / doc["path"])
        pending_publish_ids.append(created["id"])
        print(f"  Uploaded KB doc: {title}")

    for doc_id in pending_publish_ids:
        for _ in range(24):
            _, detail = http_json("GET", f"/api/v1/knowledge/documents/{doc_id}", token=admin_token)
            st = detail.get("data", {}).get("status")
            if st == "READY":
                http_json("POST", f"/api/v1/knowledge/documents/{doc_id}/publish", token=admin_token)
                print(f"  Published KB doc {doc_id}")
                break
            if st == "FAILED":
                print(f"  WARNING: KB doc {doc_id} failed ingestion", file=sys.stderr)
                break
            time.sleep(2.5)

    _, existing_tickets = http_json("GET", "/api/v1/tickets?page=0&size=20", token=admin_token)
    if not existing_tickets.get("data"):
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
        for tok, subj, desc in samples:
            code, _ = http_json("POST", "/api/v1/tickets", {"subject": subj, "description": desc}, token=tok)
            print(f"  Sample ticket '{subj}': HTTP {code}")
    else:
        print("  Sample tickets already present; skipped.")

    print("Seed completed.")


if __name__ == "__main__":
    main()
