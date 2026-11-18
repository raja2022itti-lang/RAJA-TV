"""RAJA Panel and subscription client for the Windows preview."""
import json
from dataclasses import dataclass
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode, quote, urlparse
from urllib.request import Request, urlopen

PANEL = 'https://raja-tv.ctcnvzw6kj.workers.dev'
APP_NAME = 'RAJA PRO Windows Preview'

class ServiceError(Exception):
    pass

@dataclass(frozen=True, repr=False)
class Account:
    server: str
    username: str
    password: str


def safe_server(value):
    parsed = urlparse(str(value).strip())
    if parsed.scheme not in ('http', 'https') or not parsed.hostname or parsed.username or parsed.password or parsed.query or parsed.fragment:
        raise ServiceError('عنوان السيرفر غير صالح')
    return f'{parsed.scheme}://{parsed.netloc}{parsed.path}'.rstrip('/')


def request_json(url, data=None, timeout=20):
    payload = None if data is None else json.dumps(data).encode('utf-8')
    request = Request(url, data=payload, headers={'User-Agent': APP_NAME, 'Accept': 'application/json', **({'Content-Type': 'application/json'} if data is not None else {})})
    try:
        with urlopen(request, timeout=timeout) as response:
            return response.status, json.loads(response.read().decode('utf-8-sig'))
    except HTTPError as exc:
        try:
            return exc.code, json.loads(exc.read().decode('utf-8-sig'))
        except (ValueError, UnicodeError):
            raise ServiceError('تعذر الاتصال بالخدمة، حاول مرة ثانية') from None
    except (URLError, OSError, ValueError, UnicodeError):
        raise ServiceError('تعذر الاتصال بالخدمة، تأكد من الإنترنت وحاول مرة ثانية') from None


def post(path, username, password, **kwargs):
    return request_json(PANEL + path, {'username': username, 'password': password, 'app': APP_NAME, **kwargs})


def subscription(account, action=None, **extra):
    params = {'username': account.username, 'password': account.password}
    if action:
        params['action'] = action
    params.update(extra)
    status, data = request_json(account.server + '/player_api.php?' + urlencode(params))
    if not 200 <= status < 300:
        raise ServiceError('تعذر تحميل المحتوى من سيرفر الاشتراك')
    return data


def verify(account):
    data = subscription(account)
    info = data.get('user_info', {}) if isinstance(data, dict) else {}
    if str(info.get('auth', '0')) != '1' or str(info.get('status', '')).lower() not in ('active', ''):
        raise ServiceError('تعذر التحقق من الاشتراك')


def login(username, password):
    username, password = username.strip(), password.strip()
    if not username or not password:
        raise ServiceError('اكتب اسم المستخدم وكلمة المرور')
    status, response = post('/api/login', username, password)
    if not isinstance(response, dict):
        raise ServiceError('رد غير متوقع من اللوحة')
    if status == 404 and response.get('error') == 'unknown':
        found = None
        for server in response.get('servers', []):
            try:
                candidate = Account(safe_server(server), username, password)
                verify(candidate)
                found = candidate.server
                break
            except ServiceError:
                continue
        if not found:
            raise ServiceError('لم نتمكن من العثور على الاشتراك. تأكد من البيانات والاتصال')
        status, response = post('/api/found', username, password, server=found)
    if not (200 <= status < 300 and isinstance(response, dict) and response.get('ok')):
        code = response.get('error') if isinstance(response, dict) else None
        messages = {'wrong': 'اسم المستخدم أو كلمة المرور غير صحيحة', 'disabled': 'الاشتراك موقوف', 'expired': 'انتهى الاشتراك', 'too_many': 'محاولات كثيرة، حاول لاحقاً'}
        raise ServiceError(messages.get(code, 'تعذر تسجيل الدخول، حاول مرة ثانية'))
    account = Account(safe_server(response.get('server', '')), str(response.get('username', '')), str(response.get('password', '')))
    if not account.username or not account.password:
        raise ServiceError('بيانات الاشتراك غير مكتملة')
    verify(account)
    return account


def stream_url(account, kind, stream_id, ext='mp4'):
    if kind not in ('live', 'movie', 'series') or not str(stream_id).isdigit():
        raise ServiceError('رابط التشغيل غير صالح')
    ext = ''.join(c for c in str(ext).lower() if c.isascii() and c.isalnum()) or 'mp4'
    if kind == 'live':
        ext = 'ts'
    return '/'.join([account.server, kind, quote(account.username, safe=''), quote(account.password, safe=''), quote(str(stream_id), safe='') + '.' + ext])


def get_list(account, action, **extra):
    data = subscription(account, action, **extra)
    if not isinstance(data, list):
        raise ServiceError('تعذر تحميل القائمة')
    return [x for x in data if isinstance(x, dict)]


def get_episodes(account, series_id):
    data = subscription(account, 'get_series_info', series_id=series_id)
    episodes = data.get('episodes', {}) if isinstance(data, dict) else {}
    result = []
    if isinstance(episodes, dict):
        for season, items in episodes.items():
            if isinstance(items, list):
                for item in items:
                    if isinstance(item, dict):
                        result.append({**item, 'season_label': str(season)})
    elif isinstance(episodes, list):
        result = [e for e in episodes if isinstance(e, dict)]
    return result
