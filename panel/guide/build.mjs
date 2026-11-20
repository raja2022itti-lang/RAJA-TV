// Builds RAJA TV's light TV guide: for every channel in the sources, only what is on now and the next
// few programmes (the app shows the programme on now, its time left, and the next one).
// Run by GitHub Actions every 2 hours: node panel/guide/build.mjs out/guide.json
import zlib from "node:zlib";
import fs from "node:fs";

export const SOURCES = ["BEIN1", "AE1", "SA2", "SA1", "AR1"].map(
  (n) => `https://epgshare01.online/epgshare01/epg_ripper_${n}.xml.gz`
);
/**
 * Source channels whose programmes are known to be wrong (checked 2026-11-08: SSC showed cartoons,
 * the UAE file's Alkass channels showed unrelated shows). Better no guide than a wrong one.
 */
export const EXCLUDE = [/^KSA\.sports\./i, /^Alkass\..*\.ae$/i];

const WINDOW_MS = 10 * 3600 * 1000; // programmes starting within the next 10 hours
const PER_CHANNEL = 5;
// Sports channels: the whole day ahead, so the match schedule finds the channel of tonight's matches too.
const SPORTS_WINDOW_MS = 24 * 3600 * 1000;
const SPORTS_PER_CHANNEL = 18;
export const SPORTS = /bein|ssc|ksa.?sport|ad.?sport|abu.?dhabi.?sport|dubai.?sport|alkass|al.?kass|sharjah.?sport|on.?time.?sport|starz.?play.?sport|thmanyah|ثمانية|رياضي|سبورت/i;

const ENTITIES = { amp: "&", lt: "<", gt: ">", quot: '"', apos: "'" };
export function decode(s) {
  return s.replace(/&(#x?[0-9a-f]+|\w+);/gi, (m, e) => {
    if (e[0] === "#") return String.fromCodePoint(e[1] === "x" || e[1] === "X" ? parseInt(e.slice(2), 16) : parseInt(e.slice(1), 10));
    return ENTITIES[e.toLowerCase()] ?? m;
  });
}

const DROP = new Set(["hd", "fhd", "uhd", "sd", "4k", "8k", "hevc", "h265", "h264", "hdr", "digital", "mono", "tv",
  "channel", "live", "new", "logos", "logo", "g", "ar", "en", "fr", "backup", "vip", "plus"]);

/**
 * A channel name or guide id reduced to a key both sides agree on:
 * "BEIN SPORTS 01 4K", "beIN_SPORTS1_DIGITAL_Mono_AR.bein", "AR: beIN Sports 1 HD" -> "beinsports1".
 * Kept in step with Kotlin's GuideKey.of (app/.../data/GuideKey.kt); both are tested on the same names.
 */
export function key(name) {
  let s = decode(String(name)).normalize("NFKC").toLowerCase();
  s = s.replace(/[\s\u00a0\u1680\u2000-\u200f\u2028-\u202f\u205f\u2060\u3000\ufeff]+/g, " ").trim();
  s = s.replace(/\.(bein|ae|qa|sa|us|uk|hk|ca|eg|kw|bh|om|jo|lb|fr|tr|com)(@[\w]+)?$/g, "");
  s = s.replace(/^\|?\s*[a-z]{2,3}\s*[|:\-]\s*/, ""); // "ar: ", "SA| ", "|AR| "
  s = s.replace(/[._\-|:()[\]{}+&,/\\]+/g, " ");
  s = s.replace(/\bsport\b/g, "sports");
  s = s.split(/\s+/).filter((t) => t && !DROP.has(t)).join(" ");
  s = s.replace(/\b0+(\d)/g, "$1");
  s = s.replace(/[^a-z0-9؀-ۿ]/g, "");
  if (s.startsWith("ssc")) s = "ksasports" + s.slice(3); // SSC = KSA Sports in the guides
  return s;
}

/** "20261107180000 +0300" -> ms. */
export function time(t) {
  const m = /^(\d{4})(\d{2})(\d{2})(\d{2})(\d{2})(\d{2})\s*([+-])?(\d{2})?(\d{2})?/.exec(String(t).trim());
  if (!m) return 0;
  let ms = Date.UTC(+m[1], +m[2] - 1, +m[3], +m[4], +m[5], +m[6]);
  if (m[7]) ms -= (m[7] === "+" ? 1 : -1) * ((+m[8]) * 60 + (+m[9] || 0)) * 60000;
  return ms;
}

/**
 * The commentator a programme names: «تعليق: فهد العتيبي», «بتعليق عصام الشوالي», «المعلق - …», "Commentator: …".
 * Null when none is named (nothing is guessed).
 */
export function commentatorOf(text) {
  const m = /(?:بتعليق|التعليق|تعليق|المعلقين|المعلق|معلق|commentators?|commentary(?:\s+by)?)\s*(?:من|:|：|-|–|—)?\s*([^\n\r.,،|()\[\]{}؛;:!؟?"«»]{3,60})/i.exec(String(text || ""));
  if (!m) return null;
  const name = m[1].replace(/\s+و?(?:مباشر|حصري|من|في|على|بين|عبر|live|from|at|on)(?:\s.*)?$/i, "").replace(/\s+/g, " ").trim();
  // A name: two to five words, no digits.
  const words = name.split(" ");
  if (words.length < 2 || words.length > 5 || /\d/.test(name)) return null;
  return name;
}

/** One XMLTV file -> { channels: Map(id -> names[]), programmes: Map(id -> [[start, end, title]]) } (window only). */
export function parse(xml, now) {
  const channels = new Map();
  for (const m of xml.matchAll(/<channel\s+id="([^"]+)"[^>]*>([\s\S]*?)<\/channel>/g)) {
    const names = [...m[2].matchAll(/<display-name[^>]*>([^<]*)<\/display-name>/g)].map((d) => decode(d[1]).trim());
    channels.set(m[1], names);
  }
  const programmes = new Map();
  for (const m of xml.matchAll(/<programme\s+([^>]*)>([\s\S]*?)<\/programme>/g)) {
    const a = m[1];
    const ch = /channel="([^"]+)"/.exec(a)?.[1];
    const start = time(/start="([^"]+)"/.exec(a)?.[1]);
    const end = time(/stop="([^"]+)"/.exec(a)?.[1]) || start + 30 * 60000;
    if (!ch || !start || end <= now || start > now + SPORTS_WINDOW_MS) continue;
    const title = decode(/<title[^>]*>([^<]*)<\/title>/.exec(m[2])?.[1] ?? "").trim();
    if (!title) continue;
    if (!programmes.has(ch)) programmes.set(ch, []);
    // A match's commentator, when the guide names one (Arabic sports channels often write «تعليق: …»):
    // kept as a fourth item, only when found (the app reads the first three).
    const desc = decode(/<desc[^>]*>([^<]*)<\/desc>/.exec(m[2])?.[1] ?? "");
    const by = commentatorOf(title + "\n" + desc);
    programmes.get(ch).push(by ? [start, end, title, by] : [start, end, title]);
  }
  return { channels, programmes };
}

/** All sources -> the file the app reads: { at, keys: { key: n }, p: [ [[start, end, title], ...], ... ], ids: [source id per list] }. */
export function build(parsed, now = Date.now()) {
  const keys = {};
  const lists = [];
  const ids = []; // the source channel of each list (to check a match)
  const names = []; // its display name ("beIN SPORTS 1"), for the match schedule
  const arabic = new Set();
  for (const { channels, programmes } of parsed) {
    for (const [id, list] of programmes) {
      if (EXCLUDE.some((r) => r.test(id))) continue;
      list.sort((x, y) => x[0] - y[0]);
      const sports = [id, ...(channels.get(id) || [])].some((n) => SPORTS.test(n));
      const keep = sports ? list.slice(0, SPORTS_PER_CHANNEL) : list.filter((x) => x[0] <= now + WINDOW_MS).slice(0, PER_CHANNEL);
      const n = lists.push(keep) - 1;
      ids.push(id);
      names.push(((channels.get(id) || [])[0] || id).trim());
      const isAr = /(_ar\b|_ar\.|^ar:|[؀-ۿ])/i.test(id) || (channels.get(id) || []).some((d) => /[؀-ۿ]/.test(d));
      for (const name of [id, ...(channels.get(id) || [])]) {
        const k = key(name);
        if (k.length < 3 || /^\d+$/.test(k)) continue;
        // Arabic titles win when a channel is in the guide in both languages.
        if (k in keys && (arabic.has(k) || !isAr)) continue;
        keys[k] = n;
        if (isAr) arabic.add(k);
      }
    }
  }
  return { at: Date.now(), keys, p: lists, ids, names };
}

async function main() {
  const out = process.argv[2] || "guide.json";
  const now = Date.now();
  const parsed = [];
  for (const url of SOURCES) {
    try {
      const r = await fetch(url, { headers: { "user-agent": "RAJA-TV-guide" } });
      if (!r.ok) throw new Error("HTTP " + r.status);
      const xml = zlib.gunzipSync(Buffer.from(await r.arrayBuffer())).toString("utf8");
      const p = parse(xml, now);
      console.log(`${url}: ${p.channels.size} channels, ${p.programmes.size} with programmes`);
      parsed.push(p);
    } catch (e) {
      console.log(`::warning::${url}: ${e.message}`);
    }
  }
  const guide = build(parsed, now);
  if (!Object.keys(guide.keys).length) throw new Error("Empty guide");
  fs.writeFileSync(out, JSON.stringify(guide));
  console.log(`::notice::Guide: ${Object.keys(guide.keys).length} names, ${guide.p.length} channels, ${fs.statSync(out).size} bytes`);
}

if (import.meta.url === `file://${process.argv[1]}`) main().catch((e) => { console.error(e); process.exit(1); });
