"""In-app updates for the packaged Windows app.

The app reads a small manifest from RAJA's public download repository, downloads the new build as a zip,
checks its SHA-256, unpacks it beside the running copy and lets a short script swap the files after the app
closes, then starts the new version. Settings, saved accounts and the catalogue live in %APPDATA%, so they
are kept. Only https links on GitHub hosts are accepted.
"""
import hashlib
import json
import os
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path
from urllib.parse import urlparse
from urllib.request import Request, urlopen

import api

BASE = 'https://github.com/raja2022itti-lang/-Download/releases/download/raja-pro-windows/'
MANIFEST_URL = BASE + 'RAJA-PRO-Windows.json'
ALLOWED_HOSTS = ('github.com', 'objects.githubusercontent.com', 'release-assets.githubusercontent.com')


def version_tuple(v):
    out = []
    for part in str(v).strip().lstrip('v').split('.'):
        digits = ''.join(c for c in part if c.isdigit())
        out.append(int(digits) if digits else 0)
    return tuple(out + [0] * (3 - len(out)))


def newer(remote, local=None):
    return version_tuple(remote) > version_tuple(local or api.APP_VERSION)


def safe_link(url):
    p = urlparse(str(url))
    return p.scheme == 'https' and p.hostname in ALLOWED_HOSTS


def _open(url, timeout):
    if not safe_link(url):
        raise api.ServiceError('رابط التحديث غير موثوق')
    req = Request(url, headers={'User-Agent': f'RAJA-PRO-Windows/{api.APP_VERSION}', 'Accept': '*/*'})
    response = urlopen(req, timeout=timeout, context=api.secure_context())
    if not safe_link(response.geturl()):
        response.close(); raise api.ServiceError('رابط التحديث غير موثوق')
    return response


def check():
    """The manifest when a newer version is published, else None."""
    try:
        with _open(MANIFEST_URL, 20) as r:
            data = json.loads(r.read(65536).decode('utf-8-sig'))
    except api.ServiceError:
        raise
    except Exception:
        raise api.ServiceError('تعذر التحقق من التحديثات', 'network') from None
    if not isinstance(data, dict) or not data.get('version') or not safe_link(data.get('url', '')):
        raise api.ServiceError('ملف التحديث غير صالح', 'response')
    sha = str(data.get('sha256', '')).lower()
    if len(sha) != 64 or any(c not in '0123456789abcdef' for c in sha):
        raise api.ServiceError('ملف التحديث غير صالح', 'response')
    return data if newer(data['version']) else None


def install_dir():
    return Path(sys.executable).resolve().parent


def can_install():
    return sys.platform == 'win32' and getattr(sys, 'frozen', False)


def download(manifest, progress=None):
    """Downloads and checks the update; returns the folder holding the new files."""
    work = Path(tempfile.mkdtemp(prefix='raja-pro-update-'))
    target = work / 'update.zip'; digest = hashlib.sha256(); done = 0
    try:
        with _open(manifest['url'], 60) as r, open(target, 'wb') as f:
            total = int(r.headers.get('Content-Length') or manifest.get('size') or 0)
            while True:
                chunk = r.read(256 * 1024)
                if not chunk: break
                f.write(chunk); digest.update(chunk); done += len(chunk)
                if progress and total: progress(min(99, done * 100 // total))
    except api.ServiceError:
        raise
    except Exception:
        raise api.ServiceError('انقطع تنزيل التحديث، حاول مرة ثانية', 'network') from None
    if digest.hexdigest() != manifest['sha256'].lower():
        raise api.ServiceError('ملف التحديث تالف، حاول مرة ثانية', 'response')
    out = work / 'new'
    with zipfile.ZipFile(target) as z:
        root = out.resolve()
        for name in z.namelist():
            dest = (out / name).resolve()
            if root not in dest.parents and dest != root:
                raise api.ServiceError('ملف التحديث غير صالح', 'response')
        z.extractall(out)
    if not (out / 'RAJA-PRO.exe').exists():
        raise api.ServiceError('ملف التحديث غير مكتمل', 'response')
    target.unlink(missing_ok=True)
    return out


def apply_and_restart(new_files):
    """Starts a hidden script that waits for this app to close, copies the new files over and starts it again."""
    folder = install_dir(); exe = folder / 'RAJA-PRO.exe'
    script = Path(new_files).parent / 'apply.cmd'
    log = '"%APPDATA%\\RAJA PRO\\update.log"'
    script.write_text('\r\n'.join([
        '@echo off',
        'chcp 65001 >NUL',
        'if not exist "%APPDATA%\\RAJA PRO" mkdir "%APPDATA%\\RAJA PRO"',
        f'echo [%date% %time%] update to {folder} >> {log}',
        'set N=0',
        ':again',
        'ping -n 2 127.0.0.1 >NUL',
        f'robocopy "{new_files}" "{folder}" /E /R:1 /W:1 /NP /NJH >> {log} 2>&1',
        'set RC=%ERRORLEVEL%',
        f'echo robocopy exit %RC% >> {log}',
        'if %RC% LSS 8 goto done',
        'set /a N+=1',
        'if %N% LSS 30 goto again',
        f'echo gave up after 30 tries >> {log}',
        ':done',
        f'start "" "{exe}"',
        f'echo started >> {log}',
        f'rmdir /S /Q "{Path(new_files).parent}"',
    ]) + '\r\n', encoding='utf-8')
    # CREATE_NO_WINDOW only: combined with DETACHED_PROCESS Windows ignores it and opens a visible console.
    subprocess.Popen(['cmd.exe', '/c', str(script)], creationflags=0x08000000, close_fds=True,
                     stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
