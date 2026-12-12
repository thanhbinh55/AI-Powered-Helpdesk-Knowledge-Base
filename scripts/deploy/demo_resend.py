"""Run Clarune and a disposable PostgreSQL locally with the Resend demo sender."""

import os
from pathlib import Path
import secrets
import shutil
import subprocess
import sys
import tempfile
import time

ROOT = Path(__file__).resolve().parents[2]
PORT = 8443
URL = f'https://localhost:{PORT}'


def key_from_workspace():
    env_file = ROOT / '.env'
    if env_file.exists():
        for line in env_file.read_text(encoding='utf-8').splitlines():
            name, sep, value = line.strip().partition('=')
            if sep and name.strip() == 'AUTH_MAIL_API_KEY':
                return value.strip().strip('"').strip("'")
    return ''


def run(args, **kwargs):
    return subprocess.run(args, check=True, **kwargs)


def build(work):
    frontend = work / 'frontend'
    backend = work / 'backend'
    shutil.copytree(ROOT / 'frontend', frontend,
                    ignore=shutil.ignore_patterns('node_modules', 'dist', 'test-results', '.env*'))
    shutil.copytree(ROOT / 'backend', backend,
                    ignore=shutil.ignore_patterns('target', 'storage', '.env*'))
    offline = os.environ.get('CLARUNE_DEMO_OFFLINE') == '1'
    run(['npm', 'ci', '--no-audit', '--no-fund', *(['--offline'] if offline else [])], cwd=frontend)
    run(['npm', 'run', 'build'], cwd=frontend, env=dict(os.environ, VITE_API_BASE_URL=''))
    shutil.copytree(frontend / 'dist', backend / 'src/main/resources/static', dirs_exist_ok=True)
    maven = ['mvn'] if shutil.which('mvn') else ['./mvnw']
    flags = ['-o'] if offline else []
    if cache := os.environ.get('CLARUNE_DEMO_MAVEN_REPO'):
        flags.append('-Dmaven.repo.local=' + cache)
    run([*maven, *flags, '-B', '-ntp', '-DskipTests', 'package'], cwd=backend)
    jars = list((backend / 'target').glob('helpdesk-backend-*.jar'))
    if len(jars) != 1:
        raise RuntimeError('Không tìm được đúng một file JAR của Clarune.')
    return jars[0]


def certificate(work):
    password = secrets.token_hex(18)
    tls_env = dict(os.environ, CLARUNE_DEMO_TLS_PASSWORD=password)
    run(['openssl', 'req', '-x509', '-newkey', 'rsa:2048', '-nodes', '-days', '2',
         '-keyout', 'localhost.key', '-out', 'localhost.crt', '-subj', '/CN=localhost',
         '-addext', 'subjectAltName=DNS:localhost,IP:127.0.0.1'],
        cwd=work, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    run(['openssl', 'pkcs12', '-export', '-in', 'localhost.crt', '-inkey', 'localhost.key',
         '-out', 'localhost.p12', '-passout', 'env:CLARUNE_DEMO_TLS_PASSWORD'], cwd=work, env=tls_env)
    return password


def start_database(name, password):
    run(['docker', 'run', '--detach', '--rm', '--name', name, '--publish', '127.0.0.1::5432',
         '--env', 'POSTGRES_DB=clarune_demo', '--env', 'POSTGRES_USER=clarune',
         '--env', 'POSTGRES_PASSWORD', 'pgvector/pgvector:pg16'],
        env=dict(os.environ, POSTGRES_PASSWORD=password), stdout=subprocess.DEVNULL)
    port = subprocess.check_output(['docker', 'port', name, '5432/tcp'], text=True).strip().rsplit(':', 1)[1]
    for _ in range(30):
        probe = subprocess.run(['docker', 'exec', name, 'pg_isready', '-h', '127.0.0.1',
                                '-U', 'clarune', '-d', 'clarune_demo'], stdout=subprocess.DEVNULL)
        if probe.returncode == 0:
            return port
        time.sleep(1)
    raise RuntimeError('PostgreSQL demo chưa sẵn sàng.')


def main():
    key = key_from_workspace()
    if not key:
        print('Thiếu AUTH_MAIL_API_KEY trong .env.', file=sys.stderr)
        return 1
    try:
        if not os.environ.get('JAVA_HOME'):
            for prefix in (Path('/opt/homebrew'), Path('/usr/local')):
                jdk = prefix / 'opt/openjdk@21/libexec/openjdk.jdk/Contents/Home'
                if (jdk / 'bin/java').is_file():
                    os.environ['JAVA_HOME'] = str(jdk)
                    break
        run(['docker', 'info', '--format', '{{.ServerVersion}}'], stdout=subprocess.DEVNULL)
        with tempfile.TemporaryDirectory(prefix='clarune-resend-demo-') as tmp:
            work = Path(tmp)
            jar = build(work)
            tls_password = certificate(work)
            name = 'clarune-resend-demo-' + secrets.token_hex(4)
            db_password = secrets.token_hex(18)
            try:
                db_port = start_database(name, db_password)
                # Launch from the temp directory. The application never loads the repository .env.
                env = dict(os.environ, DB_URL=f'jdbc:postgresql://127.0.0.1:{db_port}/clarune_demo',
                           DB_USERNAME='clarune', DB_PASSWORD=db_password, JWT_SECRET=secrets.token_hex(32),
                           AI_MODE='mock', KNOWLEDGE_STORAGE_DIR=str(work / 'storage'),
                           AUTH_MAIL_PROVIDER='resend', AUTH_MAIL_FROM='Clarune <onboarding@resend.dev>',
                           AUTH_MAIL_API_KEY=key, AUTH_PUBLIC_URL=URL, AUTH_MAIL_REQUIRED='true',
                           AUTH_COOKIE_SECURE='true', CORS_ALLOWED_ORIGINS=URL,
                           SERVER_ADDRESS='127.0.0.1', SERVER_PORT=str(PORT), SERVER_SSL_ENABLED='true',
                           SERVER_SSL_KEY_STORE=str(work / 'localhost.p12'), SERVER_SSL_KEY_STORE_TYPE='PKCS12',
                           SERVER_SSL_KEY_STORE_PASSWORD=tls_password)
                java_home = env.get('JAVA_HOME')
                java = str(Path(java_home) / 'bin/java') if java_home else 'java'
                print(f'Clarune demo khởi động tại {URL}. Bấm Ctrl+C để dừng.', flush=True)
                run([java, '-jar', str(jar)], cwd=work, env=env)
            finally:
                subprocess.run(['docker', 'stop', name], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    except KeyboardInterrupt:
        return 0
    except (subprocess.CalledProcessError, OSError, RuntimeError) as exc:
        print(f'Không khởi động được demo ({type(exc).__name__}). Xem thông báo bên trên.', file=sys.stderr)
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main())
