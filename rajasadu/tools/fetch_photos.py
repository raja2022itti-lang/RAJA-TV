"""Fetches a real photo of each city's landmark from Wikidata/Wikimedia Commons (free licences), saves it as
WebP (1920x1080, centre crop) in the app's drawables, and writes the credits the licences require."""
import io, json, sys, time, urllib.parse, urllib.request
from PIL import Image

UA = {"User-Agent": "RAJA-OS-photo-fetch/1.0 (github.com/raja2022itti-lang)"}
OUT = "rajasadu/app/src/main/res/drawable-nodpi/"
SA = "Q851"  # Saudi Arabia

PLACES = [
    ("taif", ["Shubra Palace"]),
    ("diriyah", ["At-Turaif", "Turaif District", "Diriyah"]),
    ("abha", ["Al-Muftaha Village", "Abha"]),
    ("riyadh", ["Kingdom Centre"]),
    ("madinah", ["Al-Masjid an-Nabawi", "Prophet's Mosque"]),
    ("ahsa", ["Ibrahim Palace", "Al-Qarah Mountain", "Al-Ahsa Oasis"]),
    ("ula", ["Qasr al-Farid", "Hegra"]),
    ("hail", ["A'arif Fort", "Airif Fort", "Al Qishlah", "Qishla Palace", "Ha'il", "Hail"]),
    ("najran", ["Al-Ukhdood", "Najran"]),
    ("tabuk", ["Tabuk Castle", "Hisma Desert", "Tabuk"]),
    ("baha", ["Dhee Ain", "Dhi Ain", "Thee Ain", "Al Bahah"]),
    ("elephant", ["Elephant Rock", "Jabal AlFil"]),
    ("farasan", ["Farasan Islands", "Farasan Island"]),
]

def get(url):
    for t in range(6):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
                return r.read()
        except Exception as e:
            err = e; time.sleep(15 + t * 15 if "429" in str(e) else 3)
    raise err

def js(url): return json.loads(get(url))

def entity_photo(q):
    s = js("https://www.wikidata.org/w/api.php?action=wbsearchentities&format=json&language=en&limit=8&search=" + urllib.parse.quote(q))
    for hit in s.get("search", []):
        e = js(f"https://www.wikidata.org/wiki/Special:EntityData/{hit['id']}.json")["entities"][hit["id"]]
        cl = e.get("claims", {})
        countries = [c["mainsnak"].get("datavalue", {}).get("value", {}).get("id") for c in cl.get("P17", [])]
        if SA not in countries or "P18" not in cl: continue
        return hit["id"], e.get("labels", {}).get("en", {}).get("value", q), cl["P18"][0]["mainsnak"]["datavalue"]["value"]
    return None

credits = []
fails = 0
for key, queries in PLACES:
    found = None
    for q in queries:
        try: found = entity_photo(q)
        except Exception as e: print(f"::warning::{key}: {q}: {e}")
        if found: break
    if not found:
        print(f"::warning::{key}: no photo found"); fails += 1; continue
    qid, label, fname = found
    import os
    if os.path.exists(OUT + f"photo_{key}.webp"):
        print(f"::notice::{key}: kept the photo already saved"); credits.append(None); continue
    info = js("https://commons.wikimedia.org/w/api.php?action=query&prop=imageinfo&iiprop=url|extmetadata&iiurlwidth=1920&format=json&titles=" + urllib.parse.quote("File:" + fname))
    page = next(iter(info["query"]["pages"].values()))
    ii = page["imageinfo"][0]
    meta = ii.get("extmetadata", {})
    lic = meta.get("LicenseShortName", {}).get("value", "")
    artist = meta.get("Artist", {}).get("value", "")
    import re
    artist = re.sub("<[^>]+>", "", artist).strip()
    img = Image.open(io.BytesIO(get(ii.get("thumburl") or ii["url"]))).convert("RGB")
    w, h = img.size; t = 1920 / 1080
    if w / h > t: nw = int(h * t); img = img.crop(((w - nw) // 2, 0, (w - nw) // 2 + nw, h))
    else: nh = int(w / t); img = img.crop((0, (h - nh) // 2, w, (h - nh) // 2 + nh))
    img = img.resize((1920, 1080), Image.LANCZOS)
    img.save(OUT + f"photo_{key}.webp", "WEBP", quality=72, method=6)
    credits.append(f"{key}\t{label} ({qid})\t{fname}\t{artist}\t{lic}\t{ii.get('descriptionurl','')}")
    print(f"::notice::{key}: {label} {qid} — {fname} — {lic}")
    time.sleep(6)

# Keep the credits of photos kept from earlier runs.
path = "rajasadu/app/src/main/assets/photo_credits.txt"
old = {}
try:
    for l in open(path, encoding="utf-8"):
        if "\t" in l: old[l.split("\t")[0]] = l.rstrip("\n")
except FileNotFoundError: pass
for l in credits:
    if l: old[l.split("\t")[0]] = l
credits = [c for c in credits if c]
with open(path, "w", encoding="utf-8") as f:
    f.write("\n".join(old.values()) + "\n")
print(f"::notice::photos: {len(credits)} saved, {fails} missing")
