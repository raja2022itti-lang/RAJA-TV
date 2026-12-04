"""What RAJA PRO keeps on this computer: settings, favourites, watch progress, saved accounts and the catalogue cache.

Saved passwords are encrypted with Windows DPAPI (readable only by the same Windows user). Where DPAPI is not
available, passwords are not saved at all.
"""
import base64
import hashlib
import json
import os
import sys
import time
from pathlib import Path


def default_dir():
    base = os.environ.get('APPDATA') or str(Path.home() / '.config')
    return Path(base) / 'RAJA PRO'


# ---------- Windows DPAPI ----------
def _dpapi(data, protect):
    if sys.platform != 'win32':
        return None
    import ctypes
    from ctypes import wintypes

    class Blob(ctypes.Structure):
        _fields_ = [('cbData', wintypes.DWORD), ('pbData', ctypes.POINTER(ctypes.c_char))]

    buf = ctypes.create_string_buffer(data, len(data))
    blob_in, blob_out = Blob(len(data), ctypes.cast(buf, ctypes.POINTER(ctypes.c_char))), Blob()
    crypt32, kernel32 = ctypes.windll.crypt32, ctypes.windll.kernel32
    fn = crypt32.CryptProtectData if protect else crypt32.CryptUnprotectData
    ok = fn(ctypes.byref(blob_in), None, None, None, None, 0x1, ctypes.byref(blob_out))  # 0x1: no UI
    if not ok:
        return None
    try:
        return ctypes.string_at(blob_out.pbData, blob_out.cbData)
    finally:
        kernel32.LocalFree(blob_out.pbData)


def protect(text):
    out = _dpapi(text.encode('utf-8'), True)
    return base64.b64encode(out).decode('ascii') if out else None


def unprotect(value):
    try:
        out = _dpapi(base64.b64decode(value), False)
        return out.decode('utf-8') if out else None
    except (ValueError, TypeError, UnicodeError):
        return None


def can_save_passwords():
    return sys.platform == 'win32'


class Store:
    DEFAULTS = {'hide_adult': True, 'open_last_channel': False, 'last_channel': None, 'last_user': '',
                'accounts': [], 'favorites': {}, 'progress': {}}

    def __init__(self, folder=None):
        self.dir = Path(folder) if folder else default_dir()
        self.file = self.dir / 'settings.json'
        self.data = dict(self.DEFAULTS)
        try:
            loaded = json.loads(self.file.read_text(encoding='utf-8'))
            if isinstance(loaded, dict):
                self.data.update(loaded)
        except (OSError, ValueError):
            pass
        self.user = ''

    def save(self):
        try:
            self.dir.mkdir(parents=True, exist_ok=True)
            tmp = self.file.with_suffix('.tmp')
            tmp.write_text(json.dumps(self.data, ensure_ascii=False), encoding='utf-8')
            tmp.replace(self.file)
        except OSError:
            pass

    def get(self, key):
        return self.data.get(key, self.DEFAULTS.get(key))

    def set(self, key, value):
        self.data[key] = value; self.save()

    # ----- per-user sections (favourites, progress and last channel belong to the account that made them) -----
    def _section(self, name):
        root = self.data.setdefault(name, {})
        if not isinstance(root, dict): root = self.data[name] = {}
        mine = root.setdefault(self.user or '_', {})
        if not isinstance(mine, dict): mine = root[self.user or '_'] = {}
        return mine

    # ----- saved accounts -----
    def accounts(self):
        return [a for a in self.get('accounts') or [] if isinstance(a, dict) and a.get('username')]

    def remember(self, username, password):
        secret = protect(password)
        if not secret:
            return False
        rest = [a for a in self.accounts() if a['username'] != username]
        self.data['accounts'] = [{'username': username, 'secret': secret}] + rest
        self.data['last_user'] = username; self.save()
        return True

    def password_of(self, username):
        a = next((a for a in self.accounts() if a['username'] == username), None)
        return unprotect(a['secret']) if a and a.get('secret') else None

    def forget(self, username):
        self.data['accounts'] = [a for a in self.accounts() if a['username'] != username]
        if self.get('last_user') == username: self.data['last_user'] = ''
        self.save()

    # ----- favourites -----
    def favorites(self, kind):
        fav = self._section('favorites').get(kind)
        return fav if isinstance(fav, list) else []

    def is_favorite(self, kind, item_id):
        return str(item_id) in self.favorites(kind)

    def toggle_favorite(self, kind, item_id):
        item_id = str(item_id); fav = [f for f in self.favorites(kind) if f != item_id]
        added = len(fav) == len(self.favorites(kind))
        if added: fav.insert(0, item_id)
        self._section('favorites')[kind] = fav; self.save()
        return added

    # ----- watch progress (films and episodes) -----
    def progress(self, key):
        p = self._section('progress').get(key)
        return p if isinstance(p, dict) else None

    def set_progress(self, key, position, duration, entry):
        section = self._section('progress')
        if duration <= 0:
            return
        if position < 60_000 or position > duration - 90_000:
            section.pop(key, None)  # barely started, or finished
        else:
            section[key] = {'pos': int(position), 'dur': int(duration), 't': int(time.time()), **entry}
            if len(section) > 60:  # keep the 60 most recent
                for old in sorted(section, key=lambda k: section[k].get('t', 0))[:-60]: section.pop(old, None)
        self.save()

    def remove_progress(self, key):
        self._section('progress').pop(key, None); self.save()

    def recent_progress(self):
        section = self._section('progress')
        return [dict(v, key=k) for k, v in sorted(section.items(), key=lambda kv: -kv[1].get('t', 0)) if isinstance(v, dict)]

    # ----- last channel -----
    def last_channel(self):
        return self._section('last').get('channel')

    def set_last_channel(self, stream_id):
        self._section('last')['channel'] = str(stream_id); self.save()

    # ----- catalogue cache -----
    def _cache_file(self, server):
        tag = hashlib.sha256(f'{server}|{self.user}'.encode('utf-8')).hexdigest()[:16]
        return self.dir / 'cache' / f'{tag}.json'

    def read_catalog(self, server):
        try:
            data = json.loads(self._cache_file(server).read_text(encoding='utf-8'))
            return data if isinstance(data, dict) else None
        except (OSError, ValueError):
            return None

    def write_catalog(self, server, catalog):
        try:
            f = self._cache_file(server); f.parent.mkdir(parents=True, exist_ok=True)
            tmp = f.with_suffix('.tmp'); tmp.write_text(json.dumps(catalog, ensure_ascii=False), encoding='utf-8'); tmp.replace(f)
        except OSError:
            pass

    def clear_catalog(self, server):
        try: self._cache_file(server).unlink()
        except OSError: pass
