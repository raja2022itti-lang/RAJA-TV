"""RAJA Panel and subscription client for the Windows preview."""
import json
import re
import unicodedata
import socket
import ssl
import trusted_roots
from dataclasses import dataclass
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode, quote, urlparse
from urllib.request import Request, urlopen

PANEL = 'https://raja-tv.ctcnvzw6kj.workers.dev'
APP_NAME = 'RAJA PRO Windows Preview'
APP_VERSION = '0.5.1'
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


# ---------- added for TV feature parity ----------
def account_info(account):
    """Subscription status, expiry (unix seconds or None) and connections, as the TV's «حسابي» shows them."""
    data = subscription(account)
    info = data.get('user_info', {}) if isinstance(data, dict) else {}
    def num(key):
        try: return int(float(info.get(key) or 0))
        except (TypeError, ValueError): return 0
    exp = num('exp_date')
    return {'status': str(info.get('status') or ''), 'expires': exp or None,
            'max_connections': num('max_connections'), 'active_connections': num('active_cons')}


def vod_info(account, stream_id):
    data = subscription(account, 'get_vod_info', vod_id=stream_id)
    info = data.get('info') if isinstance(data, dict) else None
    return info if isinstance(info, dict) else {}


def trailer_url(value):
    """A YouTube trailer id or link as a safe https link, or ''."""
    value = str(value or '').strip()
    if value.startswith('https://www.youtube.com/') or value.startswith('https://youtu.be/'):
        return value
    return f'https://www.youtube.com/watch?v={value}' if re.fullmatch(r'[A-Za-z0-9_-]{6,20}', value) else ''


def panel_get(path, timeout=20):
    status, data = request_json(PANEL + path, timeout=timeout, service='لوحة راجا')
    if not 200 <= status < 300 or not isinstance(data, dict):
        raise ServiceError(f'لوحة راجا: تعذر جلب البيانات (HTTP {status})', 'response')
    return data


# Channel names reduced to the key RAJA Panel's guide uses (same rules as GuideKey.kt and panel/guide/build.mjs).
_DROP = {'hd', 'fhd', 'uhd', 'sd', '4k', '8k', 'hevc', 'h265', 'h264', 'hdr', 'digital', 'mono', 'tv', 'channel', 'live',
         'new', 'logos', 'logo', 'g', 'ar', 'en', 'fr', 'backup', 'vip', 'plus'}
_SUFFIX = re.compile(r'\.(bein|ae|qa|sa|us|uk|hk|ca|eg|kw|bh|om|jo|lb|fr|tr|com)(@\w+)?$')
_PREFIX = re.compile(r'^\|?\s*[a-z]{2,3}\s*[|:\-]\s*')
_SEPARATORS = re.compile(r'[._\-|:()\[\]{}+&,/\\]+')
_SPACES = re.compile('[\\s   -‏ -  ⁠　﻿]+')


def _tokens(name):
    s = unicodedata.normalize('NFKC', str(name)).lower()
    s = _SPACES.sub(' ', s).strip()
    s = _SUFFIX.sub('', s); s = _PREFIX.sub('', s); s = _SEPARATORS.sub(' ', s)
    s = re.sub(r'\bsport\b', 'sports', s)
    return [t for t in s.split(' ') if t and t not in _DROP]


def _reduce(tokens):
    s = re.sub(r'\b0+(\d)', r'\1', ' '.join(tokens))
    s = re.sub('[^a-z0-9؀-ۿ]', '', s)
    return 'ksasports' + s[3:] if s.startswith('ssc') else s


def guide_key(name):
    return _reduce(_tokens(name))


def guide_candidates(name):
    t = _tokens(name); out = []; n = len(t)
    while n >= 1:
        k = _reduce(t[:n])
        if len(k) >= 3 and k not in out: out.append(k)
        if n == 1 or any(c.isdigit() for c in t[n - 1]): break
        if n == 2 and not any(c.isdigit() for c in t[0]): break
        n -= 1
    return out


def _ms(value):
    try: v = int(value)
    except (TypeError, ValueError): return 0
    return v * 1000 if 0 < v < 100_000_000_000 else v


def panel_guide():
    """RAJA Panel's light guide: {'keys': {key: index}, 'p': [[[start, end, title], ...], ...]}."""
    return panel_get('/api/guide', timeout=30)


def programmes_for(guide, channel, now_ms):
    """Programmes still to end for a channel (by its name, then its guide id), oldest first."""
    if not isinstance(guide, dict): return []
    keys, lists = guide.get('keys') or {}, guide.get('p') or []
    index = next((keys[c] for c in guide_candidates(channel.get('name', '')) if isinstance(keys.get(c), int)), None)
    if index is None and channel.get('epg_channel_id'):
        index = keys.get(guide_key(channel['epg_channel_id']))
    if not isinstance(index, int) or not 0 <= index < len(lists) or not isinstance(lists[index], list): return []
    out = []
    for p in lists[index]:
        if isinstance(p, list) and len(p) >= 3 and _ms(p[1]) > now_ms:
            out.append((_ms(p[0]), _ms(p[1]), str(p[2])))
    return sorted(out)


def now_and_next(programmes, now_ms):
    current = next((p for p in programmes if p[0] <= now_ms < p[1]), None)
    upcoming = next((p for p in programmes if p[0] > now_ms), None)
    return current, upcoming


# Matches: never shown when they involve Israeli teams or competitions, or are played in Israel (same rule as the panel's).
_BLOCKED = re.compile(r"isra[eë]l|maccabi|hapoel|beitar|bnei[ -]?(yehuda|sakhnin|reineh)|ironi|ashdod|netanya|sakhnin|kiryat|tel[- ]?aviv|haifa|be'?er[- ]?sheva|petah[- ]?tikva|إسرائيل|اسرائيل|مكابي|هبوعيل|بيتار|تل أبيب|حيفا", re.IGNORECASE)
RIYADH_MS = 3 * 3600_000


def blocked_match(m):
    if str(m.get('c', '')).lower().startswith('isr.') or str(m.get('l', '')).lower().startswith('isr.'): return True
    def side(s): return ' '.join(str(s.get(k, '')) for k in ('n', 'en', 'a')) if isinstance(s, dict) else ''
    return bool(_BLOCKED.search(' '.join([side(m.get('h')), side(m.get('a')), str(m.get('v', '')), str(m.get('vc', ''))])))


def parse_schedule(data, now_ms):
    """Today's matches in Riyadh time, sorted by kick-off."""
    if not isinstance(data, dict): return []
    day = (now_ms + RIYADH_MS) // 86_400_000
    comps = {str(c.get('id')): str(c.get('name', '')) for c in data.get('comps') or [] if isinstance(c, dict)}
    out = []
    for m in data.get('m') or []:
        if not isinstance(m, dict): continue
        ko = _ms(m.get('ko'))
        if (ko + RIYADH_MS) // 86_400_000 != day or m.get('c') == 'club.friendly' or blocked_match(m): continue
        h, a = m.get('h') if isinstance(m.get('h'), dict) else {}, m.get('a') if isinstance(m.get('a'), dict) else {}
        out.append({'id': str(m.get('id', '')), 'comp': comps.get(str(m.get('c')), ''), 'ko': ko,
                    'home': str(h.get('n') or h.get('en') or ''), 'away': str(a.get('n') or a.get('en') or ''),
                    'hs': str(m.get('hs') or ''), 'as': str(m.get('as') or ''), 'state': str(m.get('st') or ''),
                    'detail': str(m.get('d') or ''), 'venue': str(m.get('v') or ''),
                    'channels': [str(c) for c in m.get('ch') or [] if str(c).strip()]})
    return sorted(out, key=lambda x: x['ko'])


def schedule(now_ms):
    return parse_schedule(panel_get('/api/schedule?days=2'), now_ms)


# ---------- title requests (sent to the provider through RAJA Panel, like the TV app) ----------
REQUEST_STATUS = {'sent': 'أُرسل للمزوّد', 'available': 'متوفر ✓', 'rejected': 'غير متوفر عند المزوّد'}


def _panel_answer(status, response):
    if 200 <= status < 300 and isinstance(response, dict) and response.get('ok'):
        return response
    message = response.get('message') if isinstance(response, dict) else ''
    raise ServiceError(str(message or f'لوحة راجا: تعذر إرسال الطلب (HTTP {status})'), 'response')


def lookup(query):
    """IMDb suggestions through RAJA Panel: [{'id','title','year','kind','poster'}]."""
    query = str(query).strip()
    if len(query) < 2: return []
    data = panel_get('/api/lookup?' + urlencode({'q': query}))
    return [r for r in data.get('results') or [] if isinstance(r, dict)][:10]


def request_title(account, title, kind, year='', seasons='', lang='subtitled', poster=''):
    if not str(title).strip(): raise ServiceError('اكتب اسم الفيلم أو المسلسل')
    if kind not in ('movie', 'series') or lang not in ('subtitled', 'dubbed'): raise ServiceError('بيانات الطلب غير صالحة')
    status, response = post('/api/request', account.username, account.password, title=str(title).strip(), kind=kind,
                            year=str(year).strip(), seasons=str(seasons).strip() if kind == 'series' else '', lang=lang,
                            poster=poster if str(poster).startswith('https://') else '')
    ok = _panel_answer(status, response)
    return ok.get('request') or {}, bool(ok.get('again'))


def my_requests(account):
    status, response = post('/api/requests', account.username, account.password, seen=[])
    return [r for r in _panel_answer(status, response).get('requests') or [] if isinstance(r, dict)]
