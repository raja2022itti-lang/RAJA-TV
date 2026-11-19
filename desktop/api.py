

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
