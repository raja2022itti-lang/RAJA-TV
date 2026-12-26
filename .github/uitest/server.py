"""A made-up panel and IPTV server for the TV screens' test in CI (invented names; nothing real)."""
import json, os, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

H = os.path.dirname(os.path.abspath(__file__))
B = "http://10.0.2.2:8787"
T = {"dunes": "رمال الليل", "sea": "حارس البحر", "city": "شارع 19", "peak": "قمة الصمت", "train": "آخر قطار", "road": "طريق الربع", "race": "سباق الفجر",
     "storm": "العاصفة", "space": "مدار سبعة", "forest": "الغابة الزرقاء", "ramadan": "ليالي الحارة", "riyadh": "قصر الطين"}
PLOT = {"race": "سائق شاب يرجع للحلبة بعد غياب سنتين، وقدامه سباق واحد يغيّر حياته.", "sea": "حارس منارة يلتقط نداء استغاثة من سفينة غرقت قبل ثلاثين سنة.",
        "riyadh": "عائلة تحرس سر قصر قديم، والسر يطلع مع أول مطر."}
K = list(T)
now = int(time.time())
LIVE = [("RAJA SPORT 1 4K", 1, "1"), ("AR| BEIN SPORT 01 FHD", 2, "1"), ("سرعة HD", 3, "1"), ("السينما", 4, "2"), ("التراث", 5, "3"), ("ليالي", 6, "2"), ("العائلة", 7, "3"), ("الأخبار", 8, "4")]
PROG = ["ديربي الرياض", "الاستوديو التحليلي", "سباق الفجر، اللفة الأخيرة", "ليلة الأفلام", "قصر الطين، وثائقي", "ليالي الحارة، حلقة 12", "مساء الخير", "نشرة التاسعة"]
films = ["race", "sea", "dunes", "city", "peak", "train", "road", "storm", "space", "forest"]
shows = ["riyadh", "ramadan", "forest", "space", "storm"]


def side(n, a, c, en, lg=""):
    return {"n": n, "a": a, "c": c, "en": en, "lg": lg and "https://a.espncdn.com/i/teamlogos/soccer/500/%s.png" % lg}


HIL, NAS = side("الهلال", "HIL", "1d4fc4", "Al Hilal", "929"), side("النصر", "NAS", "f2c312", "Al Nassr", "817")
ITT, AHL = side("الاتحاد", "ITT", "f0b400", "Al Ittihad"), side("الأهلي", "AHL", "0e7f4c", "Al Ahli")
SHA, ETT = side("الشباب", "SHB", "ffffff", "Al Shabab"), side("الاتفاق", "ETT", "c5282f", "Al Ettifaq")


def schedule():
    k = now * 1000
    day = lambda h: k + int(h * 60000)  # minutes from now: the run stays inside one Riyadh day
    m = [dict(id="1", c="ksa.1", ko=k - 60000, h=HIL, a=NAS, hs="2", **{"as": "1"}, st="in", d="67'", ch=["RAJA SPORT 1 4K"], cm="فهد العتيبي"),
         dict(id="2", c="ksa.1", ko=day(2), h=ITT, a=AHL, hs="", **{"as": ""}, st="pre", d="", ch=["beIN_SPORTS1_DIGITAL_Mono_AR.bein"], cm=""),
         dict(id="3", c="ksa.kings.cup", ko=day(4), h=SHA, a=ETT, hs="", **{"as": ""}, st="pre", d="", ch=[], cm=""),
         dict(id="4", c="ksa.1", ko=k - 120000, h=AHL, a=SHA, hs="3", **{"as": "0"}, st="post", d="FT", ch=["RAJA SPORT 2 HD"], cm="")]
    names = ["Alpha", "Beta", "Gamma", "Delta", "Sigma", "Omega", "Kappa", "Lambda", "Zeta", "Theta"]
    cols = ["c8102e", "003da5", "00843d", "6a1b9a", "ff6f00", "00838f", "ad1457", "37474f", "5d4037", "283593"]
    for i in range(10):
        m.append(dict(id=str(20 + i), c="xyz.1" if i % 2 else "eng.1", ko=day(1 + i * .1), h=side(names[i], names[i][:3].upper(), cols[i], names[i]), a=side(names[-1 - i] + " B", names[-1 - i][:3].upper(), cols[-1 - i], names[-1 - i]), hs="0" if i < 3 else "", **{"as": "1" if i < 3 else ""}, st="in" if i < 3 else "pre" if i < 8 else "post", d="%d'" % (12 + i * 9) if i < 3 else "", ch=[], cm=""))
    return {"comps": [{"id": "eng.1", "name": "الدوري الإنجليزي"}, {"id": "xyz.1", "name": "دوري الدرجة الثالثة"}, {"id": "ksa.1", "name": "الدوري السعودي"}, {"id": "ksa.kings.cup", "name": "كأس الملك"}], "m": m}


def guide():
    s = (now - 50 * 60) * 1000
    p = [[[s, s + (90 + i * 7) * 60000, PROG[i]], [s + (90 + i * 7) * 60000, s + 200 * 60000, "الملخص والتحليل"]] for i in range(8)]
    return {"keys": {"demo" + "abcdefgh"[i]: i for i in range(8)}, "p": p}


def api(q):
    a = q.get("action", [""])[0]
    if a == "": return {"user_info": {"auth": 1, "status": "Active", "exp_date": str(now + 198 * 86400), "active_cons": "1", "max_connections": "2"}}
    if a == "get_live_categories": return [{"category_id": str(i + 1), "category_name": n} for i, n in enumerate(["AR| الرياضة", "### الأفلام ###", "منوعات", "الأخبار", "الأطفال", "وثائقي", "4K UHD"])]
    if a == "get_live_streams":
        l = [dict(stream_id=i + 1, num=i + 1, name=n, stream_icon="%s/art/l_%d.png" % (B, k), category_id=c, epg_channel_id="demo" + "abcdefgh"[i]) for i, (n, k, c) in enumerate(LIVE)]
        return l + [dict(stream_id=100 + i, num=9 + i, name="RAJA SPORT %d HD" % (i + 3), stream_icon="", category_id="1") for i in range(24)]
    if a == "get_vod_categories": return [{"category_id": str(i + 1), "category_name": n} for i, n in enumerate(["أكشن", "دراما", "كوميديا", "أفلام 4K", "عائلي", "أفلام عربية", "رعب", "خيال علمي"])]
    if a == "get_vod_streams": return [dict(stream_id=i + 1, name="AR - " + T[films[i % 10]] + (" %d" % (i // 10 + 1) if i > 9 else ""), stream_icon="%s/art/p_%s.jpg" % (B, films[i % 10]), category_id=str(i % 4 + 1), container_extension="mp4", rating="%.1f" % (8.6 - i % 10 * .2), added=str(now - i * 3600)) for i in range(60)]
    if a == "get_series_categories": return [{"category_id": str(i + 1), "category_name": n} for i, n in enumerate(["خليجي", "تركي", "رمضان"])]
    if a == "get_series": return [dict(series_id=i + 1, name=T[shows[i % 5]] + (" %d" % (i // 5 + 1) if i > 4 else ""), cover="%s/art/p_%s.jpg" % (B, shows[i % 5]), category_id=str(i % 3 + 1), rating="8.%d" % (i % 9 + 1), last_modified=str(now - i * 5000), plot=PLOT["riyadh"]) for i in range(25)]
    if a == "get_vod_info":
        k = films[(int(q["vod_id"][0]) - 1) % 10]
        return {"info": {"plot": PLOT.get(k, "حكاية قصيرة تبدأ بخبر عابر وتنتهي بقرار ما يتأجل."), "cast": "سعد العمر، نورة السالم", "genre": "دراما", "duration": "01:52:00", "rating": "8.1", "releasedate": "2026-05-01", "backdrop_path": [] if k == "peak" else ["%s/art/w_%s.jpg" % (B, k)]}}
    if a == "get_series_info":
        k = shows[(int(q["series_id"][0]) - 1) % 5]
        eps = {str(s): [{"id": "%s%d%02d" % (q["series_id"][0], s, e), "title": "", "season": s, "episode_num": e, "container_extension": "mp4", "info": {"plot": "حلقة %d من الموسم %d." % (e, s), "movie_image": "%s/art/w_%s.jpg" % (B, K[(e * 3 + s) % 12])}} for e in range(1, 11)] for s in (1, 2)}
        return {"info": {"plot": PLOT["riyadh"], "genre": "تاريخي", "rating": "8.9", "releaseDate": "2026-02-01", "backdrop_path": ["%s/art/w_%s.jpg" % (B, k)]}, "episodes": eps}
    return []


class S(BaseHTTPRequestHandler):
    def out(self, body, kind="application/json"):
        if not isinstance(body, bytes): body = json.dumps(body, ensure_ascii=False).encode()
        self.send_response(200)
        self.send_header("Content-Type", kind)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        try: self.wfile.write(body)
        except OSError: pass

    def do_POST(self):
        sent = json.loads(self.rfile.read(int(self.headers.get("Content-Length") or 0)) or "{}")
        p = urlparse(self.path).path
        if p == "/api/login": return self.out({"ok": True, "server": B, "username": sent.get("username", "demo"), "password": "demo"})
        if p == "/api/four": return self.out({"ok": True, "league": "الدوري السعودي", "slots": [], "table": "", "news": ""})
        self.out({"ok": True, "requests": []})

    def do_GET(self):
        u = urlparse(self.path)
        if u.path == "/api/schedule": return self.out(schedule())
        if u.path == "/api/guide": return self.out(guide())
        if u.path == "/player_api.php": return self.out(api(parse_qs(u.query)))
        if u.path.startswith("/art/"): return self.out(open(os.path.join(H, "art", os.path.basename(u.path)), "rb").read(), "image/png" if u.path.endswith("png") else "image/jpeg")
        if u.path.startswith("/live/"): print("LIVE", u.path, flush=True)
        if u.path.endswith(".m3u8"): return self.out(b"#EXTM3U\n#EXT-X-TARGETDURATION:90\n#EXTINF:90,\n/live/seg.ts\n#EXT-X-ENDLIST\n", "application/vnd.apple.mpegurl")
        if u.path == "/live/demo/demo/2.ts":  # stops after a while: the backup user takes over
            self.send_response(200); self.send_header("Content-Type", "video/mp2t"); self.end_headers()
            try:
                self.wfile.write(open(H + "/live.ts", "rb").read()[:700000]); self.wfile.flush(); time.sleep(60)
            except OSError: pass
            return
        if u.path.startswith("/live/"): return self.out(open(H + "/live.ts", "rb").read(), "video/mp2t")
        if u.path.startswith(("/movie/", "/series/")): return self.out(open(H + "/film.mp4", "rb").read(), "video/mp4")
        self.send_error(404)


ThreadingHTTPServer(("0.0.0.0", 8787), S).serve_forever()
