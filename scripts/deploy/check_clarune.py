"""Check a deployed Clarune instance and optionally finish both real email flows."""

import argparse
import getpass
import json
import re
import secrets
import sys
from http.cookies import SimpleCookie
from urllib.error import HTTPError, URLError
from urllib.parse import urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener


class CheckFailed(Exception):
    pass


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def public_origin(value):
    try:
        parsed = urlsplit(value)
        if (parsed.scheme != 'https' or not parsed.hostname or parsed.username is not None
                or parsed.password is not None or parsed.path not in ('', '/') or parsed.query or parsed.fragment):
            raise ValueError
        return parsed.hostname.lower(), parsed.port or 443
    except ValueError:
        raise CheckFailed('Cần URL HTTPS gốc của Clarune, ví dụ https://clarune.onrender.com.') from None


def request(origin, path, expected, body=None, headers=None):
    data = None if body is None else json.dumps(body).encode('utf-8')
    headers = dict(headers or {})
    if data is not None:
        headers['Content-Type'] = 'application/json'
    req = Request(origin + path, data=data, headers=headers)
    try:
        try:
            response = build_opener(NoRedirect).open(req, timeout=30)
        except HTTPError as error:
            response = error
        with response:
            if response.code != expected:
                raise CheckFailed(f'{path} trả HTTP {response.code}, cần {expected}.')
            return response.read(256 * 1024), response.headers
    except (TimeoutError, URLError):
        raise CheckFailed(f'Không kết nối được với {path}.') from None


def data_from(body):
    try:
        data = json.loads(body)['data']
    except (ValueError, TypeError, KeyError):
        raise CheckFailed('Phản hồi API không có dữ liệu như mong đợi.') from None
    if not isinstance(data, dict):
        raise CheckFailed('Phản hồi API không có dữ liệu như mong đợi.')
    return data


def check_health(origin):
    body, _ = request(origin, '/api/v1/health', 200)
    data = data_from(body)
    if data.get('status') != 'UP' or data.get('database') != 'CONNECTED':
        raise CheckFailed('Health check chưa xác nhận backend và PostgreSQL đều hoạt động.')
    body, headers = request(origin, '/', 200)
    if 'text/html' not in headers.get('Content-Type', '') or b'id="root"' not in body:
        raise CheckFailed('Trang chủ không trả về giao diện Clarune.')
    print('OK — backend, PostgreSQL và trang chủ.')


def email_token(origin, action):
    while True:
        raw = getpass.getpass(f'Dán riêng liên kết {action} từ hộp thư (không hiện ký tự): ').strip()
        try:
            url = urlsplit(raw)
            link_origin = public_origin(f'{url.scheme}://{url.netloc}')
        except (ValueError, CheckFailed):
            link_origin = None
        if link_origin == public_origin(origin) and url.path in ('', '/') and not url.query:
            match = re.fullmatch(rf'{action}=([A-Za-z0-9_-]{{43}})', url.fragment)
            if match:
                return match[1]
        print('Liên kết không khớp môi trường hoặc loại thư. Vui lòng kiểm tra lại.', file=sys.stderr)


def check_mail(origin, email):
    if not sys.stdin.isatty():
        raise CheckFailed('Kiểm tra email cần phiên terminal tương tác.')
    print('Dùng hộp thư thử do bạn kiểm soát và địa chỉ chưa có tài khoản Clarune.')
    if input('Gõ TEST để gửi mail thật và tạo tài khoản thử: ').strip() != 'TEST':
        raise CheckFailed('Đã hủy lượt kiểm tra email.')
    prefix = '/api/v1/auth/'
    old_password = secrets.token_urlsafe(27)
    new_password = secrets.token_urlsafe(27)

    request(origin, prefix + 'register', 202, {'email': email, 'fullName': 'Clarune Release Test'})
    verify = email_token(origin, 'verify-email')
    request(origin, prefix + 'verify-email', 204, {
        'token': verify, 'password': old_password, 'confirmPassword': old_password,
    })
    login_body, login_headers = request(origin, prefix + 'login', 200,
                                        {'email': email, 'password': old_password})
    access = data_from(login_body).get('accessToken')
    cookies = SimpleCookie()
    cookies.load(login_headers.get('Set-Cookie', ''))
    if not isinstance(access, str) or not access or 'clarune_refresh_token' not in cookies:
        raise CheckFailed('Đăng nhập chưa trả đủ access token và cookie phiên.')
    print('OK — nhận thư xác minh, kích hoạt tài khoản và đăng nhập.')

    request(origin, prefix + 'forgot-password', 202, {'email': email})
    reset = email_token(origin, 'reset-password')
    payload = {'token': reset, 'password': new_password, 'confirmPassword': new_password}
    request(origin, prefix + 'reset-password', 204, payload)
    request(origin, prefix + 'reset-password', 400, payload)
    request(origin, '/api/v1/users/me', 401, headers={'Authorization': 'Bearer ' + access})
    request(origin, prefix + 'refresh', 401, headers={
        'Cookie': cookies['clarune_refresh_token'].OutputString().split(';', 1)[0],
    }, body={})
    request(origin, prefix + 'login', 401, {'email': email, 'password': old_password})
    request(origin, prefix + 'login', 200, {'email': email, 'password': new_password})
    print('OK — nhận thư đặt lại, từ chối mật khẩu và phiên cũ, đăng nhập bằng mật khẩu mới.')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('url', help='URL HTTPS gốc của Clarune')
    parser.add_argument('--test-email', help='địa chỉ thử mới để kiểm tra hai luồng gửi email thật')
    args = parser.parse_args()
    try:
        public_origin(args.url)
        origin = args.url.rstrip('/')
        check_health(origin)
        if args.test_email:
            check_mail(origin, args.test_email.strip())
    except (CheckFailed, EOFError, KeyboardInterrupt) as error:
        print(f'Chưa đạt — {error or "Đã dừng kiểm tra."}', file=sys.stderr)
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main())
