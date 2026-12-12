"""Authorize a dedicated Gmail sender and save its OAuth credentials to the ignored .env."""

import argparse
import base64
import hashlib
from http.server import BaseHTTPRequestHandler, HTTPServer
import json
import os
from pathlib import Path
import re
import secrets
import subprocess
import sys
import tempfile
import time
from urllib.error import HTTPError
from urllib.parse import parse_qs, urlencode, urlsplit
from urllib.request import Request, urlopen
import webbrowser

ROOT = Path(__file__).resolve().parents[2]
SCOPE = 'https://www.googleapis.com/auth/gmail.send'


def authorize(client, sender):
    verifier = secrets.token_urlsafe(64)
    challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).rstrip(b'=').decode()
    state = secrets.token_urlsafe(32)
    result = {}

    class Callback(BaseHTTPRequestHandler):
        def log_message(self, *_):
            pass

        def do_GET(self):
            url = urlsplit(self.path)
            params = parse_qs(url.query)
            valid = url.path == '/oauth/callback' and secrets.compare_digest(params.get('state', [''])[0], state)
            if valid:
                result.update(code=params.get('code', [''])[0], denied='error' in params)
            self.send_response(200 if valid else 400)
            self.send_header('Content-Type', 'text/plain; charset=utf-8')
            self.send_header('Cache-Control', 'no-store')
            self.send_header('Referrer-Policy', 'no-referrer')
            self.end_headers()
            self.wfile.write(('Bạn có thể đóng tab này và quay về terminal.' if valid
                              else 'Yêu cầu xác thực không hợp lệ.').encode())

    with HTTPServer(('127.0.0.1', 0), Callback) as server:
        redirect = f'http://127.0.0.1:{server.server_port}/oauth/callback'
        query = urlencode({
            'client_id': client['client_id'], 'redirect_uri': redirect,
            'response_type': 'code', 'access_type': 'offline', 'prompt': 'consent select_account',
            'code_challenge': challenge, 'code_challenge_method': 'S256',
            'scope': SCOPE, 'state': state, 'login_hint': sender,
        })
        url = 'https://accounts.google.com/o/oauth2/v2/auth?' + query
        if not webbrowser.open(url):
            print('Mở liên kết cấp quyền trong trình duyệt trên máy này:')
            print(url)
        print(f'Chọn đúng hộp thư {sender} và cấp quyền gửi Gmail.', flush=True)
        server.timeout = 1
        deadline = time.monotonic() + 300
        while not result and time.monotonic() < deadline:
            server.handle_request()
    if not result.get('code') or result.get('denied'):
        raise ValueError('Google chưa cấp quyền gửi email.')

    payload = urlencode({
        'code': result['code'], 'code_verifier': verifier, 'redirect_uri': redirect,
        'client_id': client['client_id'], 'client_secret': client['client_secret'],
        'grant_type': 'authorization_code',
    }).encode()
    req = Request('https://oauth2.googleapis.com/token', data=payload,
                  headers={'Content-Type': 'application/x-www-form-urlencoded'})
    try:
        with urlopen(req, timeout=15) as response:
            token = json.load(response)
    except HTTPError as error:
        raise ValueError(f'Google từ chối cấp token (HTTP {error.code}).') from None
    if SCOPE not in token.get('scope', '').split() or not token.get('refresh_token'):
        raise ValueError('Google chưa trả refresh token có quyền gửi Gmail.')
    return token['refresh_token']


def save_env(values):
    if subprocess.run(['git', 'check-ignore', '-q', '.env'], cwd=ROOT).returncode != 0:
        raise ValueError('File .env phải được git ignore để lưu thông tin nhạy cảm.')
    if any(not re.fullmatch(r'[A-Za-z0-9_@.!/~+\-=]+', value) for value in values.values()):
        raise ValueError('Thông tin OAuth có định dạng ngoài dự kiến.')
    path = ROOT / '.env'
    content = path.read_text() if path.exists() else ''
    for key, value in values.items():
        content, count = re.subn(rf'(?m)^[ \t]*(?:export[ \t]+)?{key}[ \t]*=.*$',
                                 lambda _: f'{key}={value}', content)
        if count == 0:
            content = content.rstrip('\n') + f'\n{key}={value}\n'
    with tempfile.NamedTemporaryFile('w', encoding='utf-8', dir=ROOT, prefix='.env.gmail-', delete=False) as output:
        partial = Path(output.name)
        try:
            output.write(content)
            output.flush()
            os.replace(partial, path)
        finally:
            partial.unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('client_json', type=Path, help='file JSON của OAuth client Desktop app')
    parser.add_argument('--sender', required=True, help='địa chỉ Gmail gửi thư')
    args = parser.parse_args()
    sender = args.sender.strip()
    if not re.fullmatch(r'[A-Za-z0-9._+\-]+@[A-Za-z0-9.\-]+', sender):
        parser.error('Nhập email hộp thư gửi.')
    try:
        document = json.loads(args.client_json.expanduser().read_text())
        client = document.get('installed')
        if not isinstance(client, dict) or not client.get('client_id') or not client.get('client_secret'):
            raise ValueError('Tải JSON của OAuth client loại Desktop app.')
        refresh = authorize(client, sender)
        save_env({'AUTH_GMAIL_FROM': sender, 'AUTH_GMAIL_CLIENT_ID': client['client_id'],
                  'AUTH_GMAIL_CLIENT_SECRET': client['client_secret'], 'AUTH_GMAIL_REFRESH_TOKEN': refresh})
    except (ValueError, OSError) as error:
        message = str(error) if type(error) is ValueError else 'Không đọc được file hoặc không kết nối được.'
        print(message, file=sys.stderr)
        return 1
    print('Đã lưu thông tin Gmail OAuth trong .env. Chọn AUTH_MAIL_PROVIDER=gmail khi cần dùng.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
