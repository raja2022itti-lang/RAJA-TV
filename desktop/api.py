"""RAJA Panel and subscription client for the Windows preview."""
import json
import socket
import ssl
import trusted_roots
from dataclasses import dataclass
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode, quote, urlparse
from urllib.request import Request, urlopen

PANEL = 'https://raja-tv.ctcnvzw6kj.workers.dev'
APP_NAME = 'RAJA PRO Windows Preview'
PLAYER_USER_AGENT = 'RAJA TV/1.0 (Linux; Android)'

class ServiceError(Exception):
    def __init__(self, message, code='service'):
        super().__init__(message)
        self.code = code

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


def secure_context():
    """Keep OS trust and add Mozilla roots; certificate and hostname checks stay enabled."""
    context = ssl.create_default_context()
    context.load_verify_locations(cadata=trusted_roots.CA_CERTIFICATES)
    return context


def request_json(url, data=None, timeout=25, service='الخدمة'):
    payload = None if data is None else json.dumps(data).encode('utf-8')
    request = Request(url, data=payload, headers={'User-Agent': PLAYER_USER_AGENT, 'Accept': 'application/json', **({'Content-Type': 'application/json'} if data is not None else {})})
    try:
        with urlopen(request, timeout=timeout, context=secure_context()) as response:
            return response.status, json.loads(response.read().decode('utf-8-sig'))
    except HTTPError as exc:
        try:
            return exc.code, json.loads(exc.read().decode('utf-8-sig'))
        except (ValueError, UnicodeError):
            raise ServiceError(f'{service}: رد غير متوقع (HTTP {exc.code})', 'response') from None
    except (URLError, OSError) as exc:
        reason = exc.reason if isinstance(exc, URLError) else exc
        if isinstance(reason, ssl.SSLCertVerificationError):
            detail, code = 'تعذر التحقق من شهادة الأمان. تأكد من تاريخ ووقت الجهاز', 'tls'
        elif isinstance(reason, (socket.timeout, TimeoutError)):
            detail, code = 'انتهت مهلة الاتصال. تأكد من الإنترنت وحاول مرة ثانية', 'timeout'
        elif isinstance(reason, socket.gaierror):
            detail, code = 'تعذر العثور على عنوان الخدمة. تأكد من الإنترنت', 'dns'
        elif isinstance(reason, ssl.SSLError):
            detail, code = 'فشل الاتصال الآمن بالخدمة', 'tls'
        else:
            detail, code = 'تعذر الاتصال. تأكد من الإنترنت وحاول مرة ثانية', 'network'
        raise ServiceError(f'{service}: {detail}', code) from None
    except (ValueError, UnicodeError):
        raise ServiceError(f'{service}: رد غير متوقع من الخدمة', 'response') from None


def post(path, username, password, **kwargs):
    return request_json(PANEL + path, {'username': username, 'password': password, 'app': APP_NAME, **kwargs}, service='لوحة راجا')


def subscription(account, action=None, **extra):
    params = {'username': account.username, 'password': account.password}
    if action:
        params['action'] = action
    params.update(extra)
    status, data = request_json(account.server + '/player_api.php?' + urlencode(params), service='سيرفر الاشتراك')
    if not 200 <= status < 300:
        raise ServiceError(f'سيرفر الاشتراك: تعذر جلب البيانات (HTTP {status})', 'response')
    return data


def verify(account):
    data = subscription(account)
    info = data.get('user_info', {}) if isinstance(data, dict) else {}
    if str(info.get('auth', '0')) != '1' or str(info.get('status', '')).lower() not in ('active', ''):
        raise ServiceError('تعذر التحقق من بيانات الاشتراك', 'account')


def login(username, password):
    username, password = username.strip(), password.strip()
    if not username or not password:
        raise ServiceError('اكتب اسم المستخدم وكلمة المرور')
    status, response = post('/api/login', username, password)
    if not isinstance(response, dict):
        raise ServiceError('رد غير متوقع من اللوحة')
    if status == 404 and response.get('error') == 'unknown':
        found = None
        connection_error = None
        for server in response.get('servers', []):
            try:
                candidate = Account(safe_server(server), username, password)
                verify(candidate)
                found = candidate.server
                break
            except ServiceError as exc:
                if exc.code != 'account':
                    connection_error = exc
                continue
        if not found:
            if connection_error is not None:
                raise connection_error
            raise ServiceError('لم نتمكن من العثور على الاشتراك. تأكد من البيانات', 'account')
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
