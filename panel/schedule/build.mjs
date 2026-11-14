// The match schedule for the Mudarraj app: every football competition ESPN's public data covers in the
// countries and regions below, two days back and 30 days ahead, in one file. Run every 6 hours by
// GitHub Actions (.github/workflows/schedule.yml); RAJA Panel serves it, with Arabic names, at /api/schedule.
import fs from "node:fs";
import { blockedMatch } from "../src/blocked.js";

/** Where a competition belongs in the app: Saudi, Gulf and Arab, Europe, or world (clubs and national teams). */
export const REGIONS = {
  sa: ["ksa"],
  gulf: ["uae", "qat", "kuw", "oma", "bhr", "irq", "jor", "egy", "mar", "tun", "alg", "lby", "syr", "leb", "pal", "yem", "sud"],
  eu: ["eng", "esp", "ita", "ger", "fra", "ned", "por", "bel", "tur", "sco", "gre", "aut", "sui", "den", "nor", "swe", "rus",
    "ukr", "cze", "pol", "cro", "srb", "rou", "hun", "irl", "wal", "cyp", "bul", "svk", "svn", "fin", "isl", "uefa"],
  world: ["fifa", "afc", "caf", "conmebol", "concacaf", "club", "arab", "gcc", "uafa", "waff"],
};

/** The region of a competition code ("esp.copa_del_rey" → "eu"), or null when it is not covered. */
export function regionOf(code) {
  const c = String(code).toLowerCase();
  // Women's, youth and reserve competitions are left out.
  if (/(^|\.)w(\.|$)|\.w(champions|world|wc|euro|nations|friendly|cup|league)|wwc|women|wom|reina|feminin|frauen|(^|[._])u\d{2}|youth|reserve|\.res\b|futsal|beach/.test(c)) return null;
  const head = c.split(".")[0];
  for (const [r, list] of Object.entries(REGIONS)) if (list.includes(head)) return r;
  return null;
}

/** The known competitions, so a catalogue that cannot be read still gives a schedule. */
export const BASE = [
  "ksa.1", "ksa.2", "ksa.kings_cup", "ksa.super_cup", "uae.1", "qat.1", "egy.1", "mar.1",
  "eng.1", "eng.2", "eng.fa", "eng.league_cup", "esp.1", "esp.2", "esp.copa_del_rey", "ita.1", "ita.2", "ita.coppa_italia",
  "ger.1", "ger.2", "ger.dfb_pokal", "fra.1", "fra.2", "fra.coupe_de_france", "ned.1", "por.1", "bel.1", "tur.1", "sco.1",
  "uefa.champions", "uefa.europa", "uefa.europa.conf", "uefa.nations", "uefa.euroq", "uefa.super_cup",
  "afc.champions", "afc.cup", "afc.asian.cup", "afc.asian.cupq", "fifa.worldq.afc", "fifa.worldq.uefa", "fifa.friendly",
  "fifa.cwc", "fifa.arab", "caf.champions", "caf.nations", "conmebol.libertadores", "conmebol.america",
];

const UA = { "user-agent": "Mozilla/5.0 (RAJA TV schedule)" };

/** Why the first few requests failed, printed for checking. */
const problems = [];

async function getJson(url) {
  for (let i = 0; i < 3; i++) {
    try {
      const r = await fetch(url, { headers: UA });
      if (r.status === 404 || r.status === 400) {
        if (problems.length < 6) problems.push(`${r.status} ${url}`);
        return null;
      }
      if (r.ok) return await r.json();
      if (problems.length < 6) problems.push(`${r.status} ${url}`);
    } catch (e) {
      if (problems.length < 6) problems.push(`${e.message} ${url}`);
    }
    await new Promise((ok) => setTimeout(ok, 800 * (i + 1)));
  }
  return null;
}

/** Every soccer competition code ESPN lists ("eng.1", "esp.copa_del_rey", …). */
async function catalogue() {
  const codes = new Set();
  for (let page = 1; page <= 6; page++) {
    const o = await getJson(`https://sports.core.api.espn.com/v2/sports/soccer/leagues?limit=500&page=${page}`);
    const items = (o && o.items) || [];
    for (const it of items) {
      const m = String(it.$ref || "").match(/\/leagues\/([^/?]+)/);
      if (m) codes.add(decodeURIComponent(m[1]));
    }
    if (!o || page >= (o.pageCount || 1)) break;
  }
  return [...codes];
}

const day = (ms) => new Date(ms).toISOString().slice(0, 10).replace(/-/g, "");

/** One ESPN event in the schedule's short form. */
/** ESPN's logo link for a team: https on ESPN's own image host only. */
export function logoOf(team) {
  const url = String((team && (team.logo || (team.logos && team.logos[0] && team.logos[0].href))) || "");
  return /^https:\/\/a\.espncdn\.com\/[\w\/.\-]+\.png$/i.test(url) ? url : "";
}

export function eventOf(ev, code) {
  const comp = (ev.competitions || [])[0] || {};
  const teams = comp.competitors || [];
  const h = teams.find((t) => t.homeAway === "home"), a = teams.find((t) => t.homeAway === "away");
  if (!h || !a || !h.team || !a.team) return null;
  const team = (t) => ({
    n: t.team.displayName || t.team.name || "",
    s: t.team.shortDisplayName || "",
    a: (t.team.abbreviation || "").slice(0, 4),
    c: /^[0-9a-f]{6}$/i.test(t.team.color || "") ? t.team.color : "",
    i: String(t.team.id || ""),
    // The team's logo as ESPN serves it (a link, not a copy).
    lg: logoOf(t.team),
  });
  const st = (comp.status || ev.status || {}).type || {};
  const ko = Date.parse(ev.date || comp.date || "");
  if (!Number.isFinite(ko)) return null;
  const note = ((comp.notes || [])[0] || {}).headline || "";
  return {
    id: String(ev.id || ""), l: code, ko,
    h: team(h), a: team(a),
    st: st.state || "pre", // pre, in, post
    d: st.shortDetail || "",
    hs: h.score ?? "", as: a.score ?? "",
    v: (comp.venue && comp.venue.fullName) || "",
    // The venue's city, when ESPN gives it.
    vc: (comp.venue && comp.venue.address && comp.venue.address.city) || "",
    r: note,
  };
}

export async function build(now = Date.now()) {
  let codes = (await catalogue()).filter((c) => regionOf(c));
  const from = codes.length ? "catalogue" : "built-in list";
  if (!codes.length) codes = BASE;
  for (const c of BASE) if (!codes.includes(c)) codes.push(c);
  // A week at a time: long ranges are cut short by the source.
  const ranges = [];
  for (let d = -2; d < 31; d += 7) ranges.push(`${day(now + d * 86400_000)}-${day(now + Math.min(d + 6, 31) * 86400_000)}`);
  const leagues = {};
  const matches = [];
  const counts = [];
  // Which way of asking the source accepts (it has refused some): logged, then used for every competition.
  const probe = "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard";
  const ways = [
    (r) => `?dates=${r}`,
    (r) => `?dates=${r}&limit=100`,
    (r) => `?dates=${r.slice(0, 8)}`,
  ];
  let way = null;
  for (const [i, w] of ways.entries()) {
    const r = await fetch(probe + w(ranges[0]), { headers: UA }).catch(() => null);
    console.log(`::notice::probe ${i}: ${r ? r.status : "no answer"}`);
    if (r && r.ok && way == null) way = i;
  }
  if (way === 2) {
    // Day by day only: every day of the window.
    ranges.length = 0;
    for (let d = -2; d <= 31; d++) ranges.push(`${day(now + d * 86400_000)}`);
  }
  const query = ways[way ?? 0];
  const queue = codes.slice();
  async function worker() {
    while (queue.length) {
      const code = queue.shift();
      let evs = [], lg = null;
      for (const range of ranges) {
        const o = await getJson(`https://site.api.espn.com/apis/site/v2/sports/soccer/${code}/scoreboard${query(range)}`);
        if (!o) { if (range === ranges[0]) break; else continue; }
        lg = lg || (o.leagues || [])[0] || {};
        evs.push(...((o.events || []).map((e) => eventOf(e, code)).filter(Boolean)));
      }
      if (!evs.length) continue;
      lg = lg || {};
      leagues[code] = { n: lg.name || code, s: lg.abbreviation || "", r: regionOf(code) || "world" };
      matches.push(...evs);
      counts.push(`${code}:${evs.length}`);
    }
  }
  await Promise.all(Array.from({ length: 8 }, worker));
  const seen = new Set();
  const list = matches.filter((m) => !blockedMatch(m) && !seen.has(m.id) && seen.add(m.id)).sort((x, y) => x.ko - y.ko);
  counts.sort();
  return { at: now, from, leagues, m: list, counts };
}

async function main() {
  const out = process.argv[2] || "schedule.json";
  const s = await build();
  for (const p of problems) console.log(`::warning::${p}`);
  if (!s.m.length) throw new Error("Empty schedule");
  const { counts, ...file } = s;
  fs.writeFileSync(out, JSON.stringify(file));
  console.log(`::notice::Schedule: ${s.m.length} matches in ${Object.keys(s.leagues).length} competitions (${s.from}), ${fs.statSync(out).size} bytes`);
  // Which competitions came with matches (for checking the coverage).
  for (let i = 0; i < counts.length; i += 40) console.log(`::notice::${counts.slice(i, i + 40).join(" ")}`);
}

if (import.meta.url === `file://${process.argv[1]}`) main().catch((e) => { console.error(e); process.exit(1); });
