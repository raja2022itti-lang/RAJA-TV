// RAJA Panel: the reseller's customers on all their IPTV servers, in one place.
// The app sends only a username and password to /api/login; the panel answers with that
// customer's server, so the customer never needs a server link.
// A customer the panel does not know yet: /api/login answers "unknown" with the servers' links, the
// app tries the details on each, and reports the one that took them to /api/found, which adds the
// customer by itself (lines made on the reseller panels work at once, with nothing to type here).
//
// `db` is a small SQL helper: all(sql, ...args) -> rows, one(sql, ...args) -> row | null.
// It runs on the panel's Durable Object (SQLite) on Cloudflare, and on node:sqlite in the tests.

import { editFour, fourGuide, fourMedia } from "./four.js";
import { FOUR_PAGE } from "./four-page.js";
import { SAFE_PAGE } from "./safe-page.js";
import { SAFE_PREVIEW_PAGE } from "./safe-preview.js";
import { migrateSafe, validateSafe, safeKey } from "./safe.js";
import { PAGE } from "./page.js";
import { SITE, ICON_PNG_B64 } from "./site.js";
import { LOGO_WEBP_B64, MARK_WEBP_B64 } from "./brand.js";
import { ART_JPG_B64 } from "./art.js";
import { STUDIO_PAGE } from "./studio.js";
import { smartFetch } from "./sockfetch.js";
import { blockedMatch } from "./blocked.js";

/** The phone's version stays here until the owner lets it follow the newest (panel → settings → app versions). */
export const PHONE_HELD_AT = "1.0.114";
export const DOWNLOAD_URL = "https://github.com/raja2022itti-lang/-Download/releases/latest/download/RAJA-TV.apk";
/** The Downloader app's short code for the download link (changeable in the panel's settings). */
// The first panel (its Cloudflare account is not reachable any more): where «نقل البيانات» reads from.
export const OLD_PANEL = "https://raja-tv.ctcnvzw6kj.workers.dev";
export const DOWNLOADER_CODE = "1150841";

const SESSION_DAYS = 30;
const LOGIN_LIMIT = 12; // failed app logins per IP per window
const LOGIN_WINDOW_MS = 10 * 60 * 1000;
const ADMIN_LIMIT = 8;

/** Details as typed on a TV: an Arabic keyboard's digits become 0-9; spaces and unseen marks go. */
export const typed = (s) => String(s || "")
  .replace(/[\u0660-\u0669]/g, (c) => String(c.charCodeAt(0) - 0x660))
  .replace(/[\u06f0-\u06f9]/g, (c) => String(c.charCodeAt(0) - 0x6f0))
  .replace(/[\s\u200b-\u200f\u202a-\u202e\u2060-\u2069\ufeff]/g, "");

export function migrate(db) {
  migrateSafe(db);
  db.all("CREATE TABLE IF NOT EXISTS four_tickets(token TEXT PRIMARY KEY, customer_id INTEGER NOT NULL, expires INTEGER NOT NULL)");
  db.all(`CREATE TABLE IF NOT EXISTS servers(
    id INTEGER PRIMARY KEY, name TEXT NOT NULL, url TEXT NOT NULL UNIQUE, created INTEGER)`);
  db.all(`CREATE TABLE IF NOT EXISTS customers(
    id INTEGER PRIMARY KEY, server_id INTEGER NOT NULL, username TEXT NOT NULL, password TEXT NOT NULL,
    name TEXT NOT NULL DEFAULT '', note TEXT NOT NULL DEFAULT '', enabled INTEGER NOT NULL DEFAULT 1,
    expires TEXT NOT NULL DEFAULT '', created INTEGER, last_login INTEGER, logins INTEGER NOT NULL DEFAULT 0,
    UNIQUE(server_id, username))`);
  db.all(`CREATE INDEX IF NOT EXISTS customers_login ON customers(username)`);
  // Added later: what the IPTV server itself says about the line (expiry date, status).
  const cols = db.all(`PRAGMA table_info(customers)`).map((c) => c.name);
  if (!cols.includes("server_exp")) db.all(`ALTER TABLE customers ADD COLUMN server_exp TEXT NOT NULL DEFAULT ''`);
  if (!cols.includes("server_status")) db.all(`ALTER TABLE customers ADD COLUMN server_status TEXT NOT NULL DEFAULT ''`);
  // Added later: when the line started, how many devices it allows and how many play now, trial or not.
  if (!cols.includes("server_created")) db.all(`ALTER TABLE customers ADD COLUMN server_created TEXT NOT NULL DEFAULT ''`);
  if (!cols.includes("max_cons")) db.all(`ALTER TABLE customers ADD COLUMN max_cons INTEGER`);
  if (!cols.includes("active_cons")) db.all(`ALTER TABLE customers ADD COLUMN active_cons INTEGER`);
  if (!cols.includes("trial")) db.all(`ALTER TABLE customers ADD COLUMN trial INTEGER NOT NULL DEFAULT 0`);
  // Added later: a second line of the same customer (often on another server), for commentary from another channel.
  if (!cols.includes("link_id")) db.all(`ALTER TABLE customers ADD COLUMN link_id INTEGER`);
  if (!cols.includes("checked_at")) db.all(`ALTER TABLE customers ADD COLUMN checked_at INTEGER NOT NULL DEFAULT 0`);
  // Added later: the loyalty programme. Each customer's own invite code, who invited them, and their balance (SAR).
  if (!cols.includes("ref_code")) db.all(`ALTER TABLE customers ADD COLUMN ref_code TEXT NOT NULL DEFAULT ''`);
  if (!cols.includes("referred_by")) db.all(`ALTER TABLE customers ADD COLUMN referred_by INTEGER`);
  if (!cols.includes("balance")) db.all(`ALTER TABLE customers ADD COLUMN balance INTEGER NOT NULL DEFAULT 0`);
  // One row per new customer who came with someone's code: the reward waits for the owner (free days or balance).
  db.all(`CREATE TABLE IF NOT EXISTS referrals(id INTEGER PRIMARY KEY, referrer_id INTEGER NOT NULL, new_id INTEGER NOT NULL,
    days INTEGER NOT NULL DEFAULT 0, amount INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL DEFAULT 'pending', at INTEGER NOT NULL, done_at INTEGER)`);
  // Every customer gets an invite code once (6 letters/digits, no look-alikes).
  for (const r of db.all(`SELECT id FROM customers WHERE ref_code = ''`)) db.all(`UPDATE customers SET ref_code = ? WHERE id = ?`, refCode(db), r.id);
  // The devices each customer's app runs on, and how playback went on each (sent by the app while watching).
  db.all(`CREATE TABLE IF NOT EXISTS devices(
    customer_id INTEGER NOT NULL, device TEXT NOT NULL, model TEXT NOT NULL DEFAULT '', app TEXT NOT NULL DEFAULT '',
    first_seen INTEGER, last_seen INTEGER, watching TEXT NOT NULL DEFAULT '', height INTEGER, kbps INTEGER,
    buffer_s REAL, stalls INTEGER NOT NULL DEFAULT 0, stall_s REAL NOT NULL DEFAULT 0, dropped INTEGER NOT NULL DEFAULT 0,
    minutes REAL NOT NULL DEFAULT 0, PRIMARY KEY(customer_id, device))`);
  // Added later: the supplier's WhatsApp for each server, and when its library was last searched.
  // Added later: a TV or a phone ("" until the app says so).
  if (!db.all(`PRAGMA table_info(devices)`).some((c) => c.name === "kind")) db.all(`ALTER TABLE devices ADD COLUMN kind TEXT NOT NULL DEFAULT ''`);
  const scols = db.all(`PRAGMA table_info(servers)`).map((c) => c.name);
  if (!scols.includes("whatsapp")) db.all(`ALTER TABLE servers ADD COLUMN whatsapp TEXT NOT NULL DEFAULT ''`);
  if (!scols.includes("library_at")) db.all(`ALTER TABLE servers ADD COLUMN library_at INTEGER NOT NULL DEFAULT 0`);
  // Films and series the customers ask for. status: new → sent (to the supplier) → available | rejected.
  db.all(`CREATE TABLE IF NOT EXISTS requests(
    id INTEGER PRIMARY KEY, customer_id INTEGER NOT NULL, server_id INTEGER NOT NULL, title TEXT NOT NULL,
    kind TEXT NOT NULL, norm TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'new', found TEXT NOT NULL DEFAULT '',
    created INTEGER, updated INTEGER, seen INTEGER NOT NULL DEFAULT 0)`);
  db.all(`CREATE INDEX IF NOT EXISTS requests_open ON requests(server_id, status)`);
  // What the supplier's request form asks for: year, number of seasons, subtitled or dubbed, a poster.
  const rcols = db.all(`PRAGMA table_info(requests)`).map((c) => c.name);
  for (const c of ["year", "seasons", "lang", "poster", "reason"]) {
    if (!rcols.includes(c)) db.all(`ALTER TABLE requests ADD COLUMN ${c} TEXT NOT NULL DEFAULT ''`);
  }
  // Team names in Arabic learnt from the AI (for the match schedule), kept so it is asked once per team.
  db.all(`CREATE TABLE IF NOT EXISTS team_ar(en TEXT PRIMARY KEY, ar TEXT NOT NULL)`);
  db.all(`CREATE TABLE IF NOT EXISTS meta(k TEXT PRIMARY KEY, v TEXT)`);
  // Pictures the reseller chose for a work (by its name and kind), over any the server or the lookups give.
  // A work's country and year set by hand (Arabic works the lookups do not know).
  db.all(`CREATE TABLE IF NOT EXISTS work_meta(key TEXT PRIMARY KEY, country TEXT NOT NULL DEFAULT '', year TEXT NOT NULL DEFAULT '', at INTEGER NOT NULL)`);
  db.all(`CREATE TABLE IF NOT EXISTS covers(key TEXT PRIMARY KEY, type TEXT NOT NULL, data TEXT NOT NULL, at INTEGER NOT NULL)`);
  db.all(`CREATE TABLE IF NOT EXISTS sessions(token TEXT PRIMARY KEY, expires INTEGER NOT NULL)`);
}

import { LEAGUES, TEAM_AR, COMP_AR, TAG_AR, matchOf, channelsFor, commentatorFor, riyadhDay } from "./matches.js";

// ------------------------------------------------------------------ helpers

/**
 * A title reduced for matching ("AR - Maraya 99 (2023) 4K", "مَرايا ٩٩" → "maraya99", "مرايا99"):
 * one spelling for the Arabic letters, no marks, years, quality tags or punctuation.
 */
export /** The country a server's category names («مسلسلات خليجية» → «خليجي»), or "". */
function categoryCountry(c) {
  const m = String(c || "").match(/(^|\s|ال)(سعود|كويت|إمارات|امارات|قطر|بحرين|عمان|عُمان|يمن|عراق|سوري|لبنان|أردن|اردن|فلسطين|مصر|سودان|ليبي|تونس|جزائر|مغرب|موريتان|خليج|ترك|كوري|هند|ياباني|صين)/);
  return m ? m[2] : "";
}

/** A server's title without its extras: «AR - », «- مدبلج», «(2025)», «4K»… */
function cleanWorkTitle(t) {
  return String(t || "")
    .replace(/^\s*[A-Z]{2,3}\s*[-|:]\s*/, "")
    .replace(/\((?:19|20)\d\d\)|\[(?:19|20)\d\d\]/g, " ")
    .replace(/\s*[-–|(]?\s*(مدبلج|مترجم|dubbed|subbed)\s*\)?\s*$/i, " ")
    .replace(/\b(4k|uhd|fhd|hd|sd|multi|vip)\b/gi, " ")
    .replace(/\s+/g, " ").trim();
}

function normTitle(t) {
  return String(t || "")
    .normalize("NFKC")
    .toLowerCase()
    .replace(/[\u064B-\u065F\u0670\u0640]/g, "")
    .replace(/[أإآٱ]/g, "ا").replace(/ى/g, "ي").replace(/ة/g, "ه").replace(/ؤ/g, "و").replace(/ئ/g, "ي")
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x660))
    .replace(/\((?:19|20)\d\d\)|\b(?:19|20)\d\d\b/g, " ")
    .replace(/\b(?:4k|uhd|fhd|hd|sd|hevc|multi ?sub|dubbed|مدبلج|مترجم)\b/g, " ")
    .replace(/[^\p{L}\p{N}]+/gu, "");
}

/** Where request pictures may come from: IMDb, Apple, Wikipedia. */
const POSTER_HOSTS = /^https:\/\/(m\.media-amazon\.com|[a-z0-9]+\.mzstatic\.com|upload\.wikimedia\.org)\//;

/** WhatsApp number in international form, digits only ("0551234567" → "966551234567"); "" if none. */
export function normPhone(p) {
  let d = String(p || "").replace(/\D/g, "");
  if (d.startsWith("00")) d = d.slice(2);
  if (/^05\d{8}$/.test(d)) d = "966" + d.slice(1);
  return d.length >= 8 && d.length <= 15 ? d : "";
}

const json = (data, status = 200, headers = {}) =>
  new Response(JSON.stringify(data), {
    status,
    headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", ...headers },
  });

const fail = (status, error, message) => json({ ok: false, error, message }, status);

const str = (v, max = 200) => (typeof v === "string" ? v.trim().slice(0, max) : v == null ? "" : String(v).trim().slice(0, max));

const today = () => new Date().toISOString().slice(0, 10);
/** A new invite code no customer has (letters and digits that can't be mistaken for each other). */
function refCode(db) {
  const abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  for (;;) {
    let c = "";
    for (const b of crypto.getRandomValues(new Uint8Array(6))) c += abc[b % abc.length];
    if (!db.one(`SELECT id FROM customers WHERE ref_code = ?`, c)) return c;
  }
}
/** Days from today to [d] (YYYY-MM-DD); 0 when past or empty. */
function daysLeft(d) {
  if (!d) return 0;
  return Math.max(0, Math.round((Date.parse(d + "T00:00:00Z") - Date.parse(today() + "T00:00:00Z")) / 86_400_000));
}

function validDate(d) {
  return d === "" || /^\d{4}-\d{2}-\d{2}$/.test(d);
}

/** scheme://host[:port] of a server link, or null. */
export function normalizeServer(input) {
  let s = str(input, 500);
  if (!s) return null;
  if (!/^https?:\/\//i.test(s)) s = "http://" + s;
  try {
    const u = new URL(s);
    if (!u.hostname || !u.hostname.includes(".") && u.hostname !== "localhost") return null;
    return `${u.protocol}//${u.host}`.toLowerCase();
  } catch {
    return null;
  }
}

/** A customer line from a pasted link (get.php / player_api.php / m3u link), or null. */
export function parseLink(text) {
  const m = text.match(/https?:\/\/\S+/i);
  if (!m) return null;
  try {
    const u = new URL(m[0]);
    const user = u.searchParams.get("username");
    const pass = u.searchParams.get("password");
    if (!user || !pass) return null;
    return { server: `${u.protocol}//${u.host}`.toLowerCase(), username: user.trim(), password: pass.trim(),
      rest: text.replace(m[0], "").trim() };
  } catch {
    return null;
  }
}

/** A customer line written as "user pass [name]", "user:pass" or "user,pass". */
export function parsePair(text) {
  const t = text.trim();
  let m = t.match(/^([^\s:,;|]+)\s*[:,;|]\s*([^\s,;|]+)\s*[,;|]?\s*(.*)$/);
  if (!m) m = t.match(/^(\S+)\s+(\S+)\s*(.*)$/);
  if (!m) return null;
  return { username: m[1], password: m[2], rest: m[3].trim() };
}

const enc = new TextEncoder();
const hex = (buf) => [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
const randomHex = (n) => hex(crypto.getRandomValues(new Uint8Array(n)));

async function pbkdf2(password, saltHex) {
  const key = await crypto.subtle.importKey("raw", enc.encode(password), "PBKDF2", false, ["deriveBits"]);
  const salt = new Uint8Array(saltHex.match(/../g).map((h) => parseInt(h, 16)));
  const bits = await crypto.subtle.deriveBits({ name: "PBKDF2", hash: "SHA-256", salt, iterations: 100000 }, key, 256);
  return hex(bits);
}

async function hashPassword(password) {
  const salt = randomHex(16);
  return `pbkdf2$${salt}$${await pbkdf2(password, salt)}`;
}

async function checkPassword(password, stored) {
  const [, salt, hash] = String(stored || "").split("$");
  if (!salt || !hash) return false;
  const got = await pbkdf2(password, salt);
  if (got.length !== hash.length) return false;
  let diff = 0;
  for (let i = 0; i < got.length; i++) diff |= got.charCodeAt(i) ^ hash.charCodeAt(i);
  return diff === 0;
}

function cookieToken(request) {
  const c = request.headers.get("cookie") || "";
  const m = c.match(/(?:^|;\s*)rp=([a-f0-9]{64})/);
  return m ? m[1] : null;
}

const sessionCookie = (token, maxAge) =>
  `rp=${token}; Path=/; HttpOnly; Secure; SameSite=Strict; Max-Age=${maxAge}`;

/** Versions before this one have no in-app update button: customers sent back there could not come forward. */
const MIN_ROLLBACK = 24;

// ------------------------------------------------------------------ the panel

export class PanelApp {
  /** [env]: the worker's settings; GH_DISPATCH_TOKEN lets the panel start a rollback on GitHub. */
  constructor(db, env = {}) {
    this.db = db;
    this.env = env || {};
    // Servers on another port or on an IP are reached over a socket (fetch cannot).
    this.http = this.env.http || smartFetch();
    this.attempts = new Map();
    migrate(db);
  }

  limited(key, limit) {
    const now = Date.now();
    const a = this.attempts.get(key);
    if (!a || now - a.t > LOGIN_WINDOW_MS) return false;
    return a.n >= limit;
  }

  failed(key) {
    const now = Date.now();
    const a = this.attempts.get(key);
    if (!a || now - a.t > LOGIN_WINDOW_MS) this.attempts.set(key, { n: 1, t: now });
    else a.n++;
    if (this.attempts.size > 5000) this.attempts.clear();
  }

  meta(k) {
    return this.db.one(`SELECT v FROM meta WHERE k = ?`, k)?.v ?? null;
  }

  setMeta(k, v) {
    this.db.all(`INSERT INTO meta(k, v) VALUES(?, ?) ON CONFLICT(k) DO UPDATE SET v = excluded.v`, k, v);
  }

  authed(request) {
    const t = cookieToken(request);
    if (!t) return false;
    const s = this.db.one(`SELECT expires FROM sessions WHERE token = ?`, t);
    return !!s && s.expires > Date.now();
  }

  async newSession() {
    const token = randomHex(32);
    this.db.all(`DELETE FROM sessions WHERE expires < ?`, Date.now());
    this.db.all(`INSERT INTO sessions(token, expires) VALUES(?, ?)`, token, Date.now() + SESSION_DAYS * 86400000);
    return token;
  }

  async fetch(request) {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const method = request.method;
    try {
      if (path === "/") return await this.site();
      if (path === "/app.apk" || path === "/apk" || path === "/download" || path === "/d") return await this.apk(url, method);
      if (path === "/icon.png" || path === "/favicon.ico") return this.icon();
      // A team logo from ESPN's image host, kept at the edge (the shared match pictures need it from here).
      if (path === "/crest") return await this.crest(url.searchParams.get("u"));
      if (path === "/studio") return new Response(STUDIO_PAGE, { headers: { "content-type": "text/html; charset=utf-8", "cache-control": "no-store" } });
      const art = path.match(/^\/art\/([1-9])\.jpg$/);
      if (art && ART_JPG_B64[+art[1] - 1]) {
        const bytes = Uint8Array.from(atob(ART_JPG_B64[+art[1] - 1]), (c) => c.charCodeAt(0));
        return new Response(bytes, { headers: { "content-type": "image/jpeg", "cache-control": "public, max-age=86400" } });
      }
      // /offer-fonts/*.woff2 and /offer-art-4k/*.webp are Workers static assets (panel/public), served by Cloudflare
      // before this code runs: 6 MB of pictures and fonts kept out of the Worker script, which has a size limit.
      if (path === "/logo.webp" || path === "/mark.webp") {
        const bytes = Uint8Array.from(atob(path === "/logo.webp" ? LOGO_WEBP_B64 : MARK_WEBP_B64), (c) => c.charCodeAt(0));
        return new Response(bytes, { headers: { "content-type": "image/webp", "cache-control": "public, max-age=86400" } });
      }
      if ((path === "/admin/safe" || path === "/admin/safe-preview") && method === "GET") {
        if (!this.authed(request)) return Response.redirect(new URL("/admin", request.url), 302);
        return new Response(path.endsWith("-preview") ? SAFE_PREVIEW_PAGE : SAFE_PAGE, {headers: {"content-type":"text/html; charset=utf-8","cache-control":"no-store","x-frame-options":"DENY","referrer-policy":"no-referrer"}});
      }
      if (path === "/api/safe" && method === "POST") return await this.safeLookup(request);
      if (path === "/admin/four") return new Response(FOUR_PAGE, {headers: {"content-type":"text/html; charset=utf-8","cache-control":"no-store","x-frame-options":"DENY"}});
      if (path === "/api/four" && method === "POST") return await fourGuide(this, request, today());
      const media = path.match(/^\/api\/four\/media\/([0-3])\/([0-9a-f-]{36})\.(ts|m3u8)$/);
      if (media && method === "GET") return await fourMedia(this, Number(media[1]), media[2], today(), media[3], "", null, url.searchParams.get("rev"));
      const part = path.match(/^\/api\/four\/media\/([0-3])\/([0-9a-f-]{36})\/([0-9a-f-]{36})\/([0-9a-f-]{36})\.(bin|m3u8)$/);
      if (part && method === "GET") return await fourMedia(this, Number(part[1]), part[2], today(), part[5], part[4], request.headers.get("range"), part[3]);
      if (path === "/admin") {
        return new Response(PAGE, {
          headers: {
            "content-type": "text/html; charset=utf-8",
            "cache-control": "no-store, max-age=0",
            "x-frame-options": "DENY",
            // Which panel this is (to check that a deploy reached it).
            "x-panel-look": "raja-colours",
            "referrer-policy": "no-referrer",
          },
        });
      }
      if (path === "/api/login" && method === "POST") return await this.appLogin(request);
      if (path === "/api/found" && method === "POST") return await this.appFound(request);
      if (path === "/api/request" && method === "POST") return await this.appRequest(request);
      if (path === "/api/fresh-report" && method === "POST") return await this.freshReport(request);
      if (path === "/api/heartbeat" && method === "POST") return await this.heartbeat(request);
      if (path === "/api/crash" && method === "POST") return await this.crash(request);
      if (path === "/api/country" && method === "GET") return await this.countryRoute(request, url);
      if (path === "/api/cover" && method === "GET") return this.coverOf(str(url.searchParams.get("t"), 150), url.searchParams.get("k")) || fail(404, "none", "No picture");
      if (path === "/api/lookup") return await this.lookup(url);
      if (path === "/api/requests" && method === "POST") return await this.appRequests(request);
      if (path === "/api/ping") return json({ ok: true, name: "RAJA Panel" });
      if (path === "/api/version") return await this.version(url);
      if (path === "/api/guide") return await this.guide();
      if (path === "/api/schedule") return await this.schedule(url.searchParams.get("days"));
      // The app's «جدول المباريات» channel: the day's matches, ready to show (no login needed: public fixtures).
      if (path === "/api/today") {
        return json({ ok: true, ...(await this.matches(url.searchParams.get("day"))) }, 200, { "cache-control": "public, max-age=300" });
      }
      if (path.startsWith("/admin/api/")) return await this.admin(request, path.slice("/admin/api/".length), method);
      return fail(404, "not_found", "Not found");
    } catch (e) {
      return fail(500, "server_error", String(e && e.message || e));
    }
  }

  // ------------------------------------------------------------ the public site

  async crest(u) {
    if (!/^https:\/\/a\.espncdn\.com\/[\w\/.\-]+\.png$/i.test(String(u || ""))) return fail(400, "url", "Not a team logo");
    const r = await this.http(u, { cf: { cacheTtl: 30 * 86400, cacheEverything: true } });
    if (!r.ok) return fail(404, "not_found", "No logo");
    return new Response(r.body, {
      headers: { "content-type": "image/png", "cache-control": "public, max-age=604800", "access-control-allow-origin": "*" },
    });
  }

  /** The newest app version's tag ("v1.0.23"), or "" when GitHub does not answer. */
  async latestTag() {
    return (await this.latestRelease()).tag;
  }

  /** The newest release: its tag and what it fixes ({ ar: [...], en: [...] }), from GitHub. */
  async latestRelease() {
    // Asked at most every 2 minutes, and the last good answer kept: GitHub's API refuses Cloudflare's shared
    // addresses now and then (its hourly limit), and the app then saw no update at all.
    const kept = JSON.parse(this.meta("release") || "null");
    if (kept && Date.now() - kept.at < 120_000) return kept;
    const get = async (url, init) => {
      const ctl = new AbortController();
      const t = setTimeout(() => ctl.abort(), 4000);
      try { return await fetch(url, { ...init, signal: ctl.signal }); } finally { clearTimeout(t); }
    };
    let tag = "", notes = null;
    try {
      const r = await get("https://api.github.com/repos/raja2022itti-lang/-Download/releases/latest",
        { headers: { "user-agent": "RAJA-TV-site", accept: "application/vnd.github+json" } });
      const rel = r.ok ? await r.json() : {};
      tag = /^v[\d.]+$/.test(rel.tag_name || "") ? rel.tag_name : "";
      const m = String(rel.body || "").match(/<!--notes:([\s\S]*?)-->/);
      if (m) {
        try {
          const n = JSON.parse(m[1]);
          notes = { ar: Array.isArray(n.ar) ? n.ar.map(String) : [], en: Array.isArray(n.en) ? n.en.map(String) : [] };
        } catch {}
      }
    } catch {}
    // The API did not answer: the website's own "latest" link says the version (no limit there).
    if (!tag) {
      try {
        const r = await get("https://github.com/raja2022itti-lang/-Download/releases/latest", { redirect: "manual", headers: { "user-agent": "RAJA-TV-site" } });
        const m = String(r.headers.get("location") || "").match(/\/releases\/tag\/(v[\d.]+)$/);
        if (m) tag = m[1];
      } catch {}
    }
    if (!tag) return kept || { tag: "", notes: { ar: [], en: [] } };
    const out = { at: Date.now(), tag, notes: notes || (kept && kept.tag === tag ? kept.notes : { ar: [], en: [] }) };
    this.setMeta("release", JSON.stringify(out));
    return out;
  }

  /** The version a kind of device is held at ("" : it always gets the newest). The phone is held until the owner opens it. */
  held(kind) {
    const v = this.meta("hold_" + kind);
    return v == null ? (kind === "phone" ? PHONE_HELD_AT : "") : v;
  }

  /** The owner's choice for each kind: { tv: "", phone: "1.0.114" }. */
  setHold(b) {
    for (const k of ["tv", "phone"]) {
      if (b[k] === undefined) continue;
      const v = str(b[k], 20).replace(/^v/, "");
      if (v && !/^1\.0\.\d+$/.test(v)) return fail(400, "version", "رقم النسخة غير صحيح.");
      this.setMeta("hold_" + k, v);
    }
    return json({ ok: true, tv: this.held("tv"), phone: this.held("phone") });
  }

  /**
   * For the app's own update button: the newest version's number and where to get it. A kind held at a version is
   * told that one (nothing newer). Apps before 1.0.114 do not say what they run on: they get the TV's.
   */
  async version(url) {
    const kind = url.searchParams.get("k") === "phone" ? "phone" : "tv";
    const hold = this.held(kind);
    const newest = await this.latestRelease();
    const n = (t) => Number((String(t).match(/(\d+)$/) || [])[1] || 0);
    const { tag, notes } = hold && n(newest.tag) > n(hold) ? { tag: "v" + hold, notes: { ar: [], en: [] } } : newest;
    const m = tag.match(/(\d+)$/);
    if (!m) return fail(503, "unknown", "No version");
    // The app downloads straight from GitHub's file servers (fast, resumable); the panel's own link is the spare.
    const direct = "https://github.com/raja2022itti-lang/-Download/releases/download/" + encodeURIComponent(tag) + "/RAJA-TV.apk";
    return json({ ok: true, code: Number(m[1]), name: tag.replace(/^v/, ""), url: direct, mirror: url.origin + "/app.apk", notes });
  }

  /** The light TV guide (now and next for every channel), built every 2 hours by GitHub Actions. */
  async guide() {
    const r = await this.fetchGuide();
    if (!r.ok) return fail(503, "guide", "No guide yet");
    return new Response(r.body, {
      headers: { "content-type": "application/json; charset=utf-8", "cache-control": "public, max-age=600" },
    });
  }

  fetchGuide() {
    return fetch("https://github.com/raja2022itti-lang/-Download/releases/download/guide/guide.json", {
      redirect: "follow",
      cf: { cacheTtl: 600, cacheEverything: true },
    });
  }

  /** The newest app version's name ("الإصدار 1.0.13"), or "" when GitHub does not answer. */
  async latestVersion() {
    const tag = await this.latestTag();
    return tag ? "الإصدار " + tag.replace(/^v/, "") : "";
  }

  async site() {
    const code = this.meta("downloader_code");
    const version = await this.latestVersion();
    const html = SITE.replaceAll("{{CODE}}", code == null ? DOWNLOADER_CODE : code)
      .replaceAll("{{VERSION}}", version || "أحدث إصدار");
    return new Response(html, {
      headers: { "content-type": "text/html; charset=utf-8", "cache-control": "public, max-age=300" },
    });
  }

  icon() {
    const bytes = Uint8Array.from(atob(ICON_PNG_B64), (c) => c.charCodeAt(0));
    return new Response(bytes, { headers: { "content-type": "image/png", "cache-control": "public, max-age=86400" } });
  }

  /** The app itself, served from this address (the GitHub link and account stay out of sight). */
  async apk(url, method) {
    const r = await this.fetchApk();
    if (!r.ok) return fail(502, "apk", "ما قدرنا نجيب التطبيق الحين. جرّب بعد شوي.");
    const headers = {
      "content-type": "application/vnd.android.package-archive",
      "content-disposition": 'attachment; filename="RAJA-TV.apk"',
      "cache-control": "public, max-age=300",
    };
    const len = r.headers.get("content-length");
    if (len) headers["content-length"] = len;
    return new Response(method === "HEAD" ? null : r.body, { headers });
  }

  fetchApk() {
    return fetch(DOWNLOAD_URL, { redirect: "follow", cf: { cacheTtl: 300, cacheEverything: true } });
  }

  async body(request) {
    try {
      return await request.json();
    } catch {
      return {};
    }
  }

  // ------------------------------------------------------------ the app's sign-in

  async appLogin(request) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    if (this.limited("app:" + ip, LOGIN_LIMIT)) {
      return fail(429, "too_many", "محاولات كثيرة. انتظر 10 دقائق وحاول مرة ثانية.");
    }
    const b = await this.body(request);
    const username = typed(str(b.username, 120));
    const password = typed(str(b.password, 120));
    if (!username || !password) return fail(400, "missing", "اكتب اسم المستخدم وكلمة المرور.");
    const find = (user) => this.db.all(
      `SELECT c.*, s.url AS server_url, s.name AS server_name FROM customers c JOIN servers s ON s.id = c.server_id
       WHERE ${user} AND c.password = ? ORDER BY c.enabled DESC, c.id DESC`,
      username, password);
    let rows = find("c.username = ?");
    // A keyboard's capital first letter: the same name in other letters is taken, with the exact password.
    if (!rows.length) rows = find("c.username = ? COLLATE NOCASE");
    if (!rows.length) {
      this.failed("app:" + ip);
      const servers = this.db.all(`SELECT url FROM servers ORDER BY id`).map((r) => r.url);
      if (!servers.length) return fail(401, "wrong", "اسم المستخدم أو كلمة المرور غير صحيحة.");
      return json({ ok: false, error: "unknown", message: "حساب جديد: نبحث عن سيرفره…", servers }, 404);
    }
    return this.signedIn(rows[0]);
  }

  signedIn(c) {
    if (!c.enabled) return fail(403, "disabled", "اشتراكك موقوف. تواصل مع المزوّد.");
    if (c.expires && c.expires < today()) return fail(403, "expired", "انتهى اشتراكك. تواصل مع المزوّد للتجديد.");
    this.db.all(`UPDATE customers SET last_login = ?, logins = logins + 1 WHERE id = ?`, Date.now(), c.id);
    const s = this.db.one(`SELECT url FROM servers WHERE id = ?`, c.server_id);
    // The customer's second line, if linked and usable: its channels can give the commentary for this line's picture.
    const l = c.link_id ? this.db.one(
      `SELECT c.*, s.url AS server_url FROM customers c JOIN servers s ON s.id = c.server_id WHERE c.id = ?`, c.link_id) : null;
    const usable = l && l.enabled && !(l.expires && l.expires < today());
    const link = usable ? { server: l.server_url, username: l.username, password: l.password, name: l.name || "" } : null;
    return json({
      ok: true,
      server: s.url,
      username: c.username,
      password: c.password,
      name: c.name,
      expires: c.expires || null,
      link,
      // Two streams at once: a linked line (one each), or one line that allows two devices.
      mix: !!link || (c.max_cons != null && c.max_cons >= 2),
    });
  }

  /**
   * Asks the server itself about a line: { auth: true | false | null (no clear answer),
   * exp: "YYYY-MM-DD" | "never" | "", status }.
   */
  async lineInfo(server, username, password) {
    try {
      const u = `${server}/player_api.php?username=${encodeURIComponent(username)}&password=${encodeURIComponent(password)}`;
      const o = JSON.parse(await this.fetchLine(u));
      const ui = o && o.user_info;
      const a = ui ? ui.auth : o && o.auth;
      if (a === 0 || a === "0") return { auth: false, exp: "", status: "" };
      if (!(a === 1 || a === "1")) return { auth: null, exp: "", status: "" };
      const secs = Number(ui.exp_date);
      // Riyadh time (UTC+3), like the reseller panel shows it.
      const exp = ui.exp_date == null || ui.exp_date === "" || secs === 0 ? "never"
        : Number.isFinite(secs) ? new Date((secs + 3 * 3600) * 1000).toISOString().slice(0, 10) : "";
      const created = Number(ui.created_at);
      const num = (v) => (v === undefined || v === null || v === "" || !Number.isFinite(Number(v)) ? null : Number(v));
      return {
        auth: true, exp, status: String(ui.status || ""),
        created: Number.isFinite(created) && created > 0 ? new Date((created + 3 * 3600) * 1000).toISOString().slice(0, 10) : "",
        max: num(ui.max_connections), active: num(ui.active_cons), trial: ui.is_trial === "1" || ui.is_trial === 1 ? 1 : 0,
      };
    } catch {
      return { auth: null, exp: "", status: "" };
    }
  }

  /** Whether the server takes these details: true, false, or null (no clear answer). */
  async checkLine(server, username, password) {
    return (await this.lineInfo(server, username, password)).auth;
  }

  saveLineInfo(id, info) {
    if (info.auth !== true) return;
    this.db.all(
      `UPDATE customers SET server_exp = ?, server_status = ?, server_created = ?, max_cons = ?, active_cons = ?, trial = ?, checked_at = ?
       WHERE id = ?`,
      info.exp, info.status, info.created || "", info.max ?? null, info.active ?? null, info.trial || 0, Date.now(), id);
  }

  async fetchLine(url) {
    const ctl = new AbortController();
    const t = setTimeout(() => ctl.abort(), 6000);
    try {
      const r = await fetch(url, { signal: ctl.signal, headers: { "user-agent": "RAJA Panel" } });
      return await r.text();
    } finally {
      clearTimeout(t);
    }
  }

  /** The app found which server takes a new customer's details: add (or update) the customer. */
  async appFound(request) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    if (this.limited("app:" + ip, LOGIN_LIMIT)) {
      return fail(429, "too_many", "محاولات كثيرة. انتظر 10 دقائق وحاول مرة ثانية.");
    }
    const b = await this.body(request);
    const username = str(b.username, 120);
    const password = str(b.password, 120);
    const url = normalizeServer(b.server);
    const server = url ? this.serverByUrl(url) : null;
    if (!username || !password || !server || /\s/.test(username) || /\s/.test(password)) {
      this.failed("app:" + ip);
      return fail(400, "bad", "بيانات غير صحيحة.");
    }
    // The server is asked too when it can be reached; an app cannot add made-up customers.
    const info = await this.lineInfo(server.url, username, password);
    if (info.auth === false) {
      this.failed("app:" + ip);
      return fail(401, "wrong", "اسم المستخدم أو كلمة المرور غير صحيحة.");
    }
    let c = this.db.one(`SELECT * FROM customers WHERE server_id = ? AND username = ?`, server.id, username);
    if (c) {
      if (c.password !== password) {
        c = this.db.one(`UPDATE customers SET password = ? WHERE id = ? RETURNING *`, password, c.id);
      }
    } else {
      c = this.db.one(
        `INSERT INTO customers(server_id, username, password, note, created) VALUES(?, ?, ?, ?, ?) RETURNING *`,
        server.id, username, password, "انضاف تلقائياً من التطبيق", Date.now());
    }
    this.saveLineInfo(c.id, info);
    return this.signedIn(c);
  }

  // ------------------------------------------------------------ admin

  async admin(request, route, method) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    const hasAdmin = !!this.meta("admin");

    if (route === "state") return json({ ok: true, setup: !hasAdmin, authed: hasAdmin && this.authed(request), download: DOWNLOAD_URL });

    if (route === "setup" && method === "POST") {
      if (hasAdmin) return fail(409, "exists", "اللوحة مجهّزة من قبل.");
      const b = await this.body(request);
      const pw = str(b.password, 200);
      if (pw.length < 8) return fail(400, "short", "كلمة السر لازم 8 أحرف أو أكثر.");
      this.setMeta("admin", await hashPassword(pw));
      const token = await this.newSession();
      return json({ ok: true }, 200, { "set-cookie": sessionCookie(token, SESSION_DAYS * 86400) });
    }

    if (route === "login" && method === "POST") {
      if (!hasAdmin) return fail(409, "setup", "جهّز اللوحة أولاً.");
      if (this.limited("admin:" + ip, ADMIN_LIMIT)) return fail(429, "too_many", "محاولات كثيرة. انتظر 10 دقائق.");
      const b = await this.body(request);
      if (!(await checkPassword(str(b.password, 200), this.meta("admin")))) {
        this.failed("admin:" + ip);
        return fail(401, "wrong", "كلمة السر غير صحيحة.");
      }
      const token = await this.newSession();
      return json({ ok: true }, 200, { "set-cookie": sessionCookie(token, SESSION_DAYS * 86400) });
    }

    // Forgotten password: the owner puts a code of their own in the worker's secret ADMIN_RESET (Cloudflare),
    // types it here with a new password, then deletes the secret. Customers and servers are untouched.
    if (route === "reset" && method === "POST") {
      if (!hasAdmin) return fail(409, "setup", "جهّز اللوحة أولاً.");
      if (this.limited("admin:" + ip, ADMIN_LIMIT)) return fail(429, "too_many", "محاولات كثيرة. انتظر 10 دقائق.");
      const want = str(this.env.ADMIN_RESET, 200);
      if (!want) return fail(400, "no_code", "ما فيه رمز استرجاع: أضف السر ADMIN_RESET في Cloudflare أولاً.");
      const b = await this.body(request);
      if (str(b.code, 200) !== want) {
        this.failed("admin:" + ip);
        return fail(401, "wrong", "رمز الاسترجاع غير صحيح.");
      }
      const pw = str(b.password, 200);
      if (pw.length < 8) return fail(400, "short", "كلمة السر لازم 8 أحرف أو أكثر.");
      this.setMeta("admin", await hashPassword(pw));
      this.db.all(`DELETE FROM sessions`);
      const token = await this.newSession();
      return json({ ok: true }, 200, { "set-cookie": sessionCookie(token, SESSION_DAYS * 86400) });
    }

    if (!this.authed(request)) return fail(401, "auth", "سجّل الدخول.");
    // Writes must be JSON (a plain form from another site cannot send this).
    if (method !== "GET" && !(request.headers.get("content-type") || "").includes("application/json")) {
      return fail(415, "json", "JSON only");
    }

    if (route === "safe" && method === "GET") {
      const servers = this.db.all("SELECT id,name FROM servers ORDER BY name");
      const items = this.db.all("SELECT server_id,item_key,duration_ms,version,ranges,published,updated FROM safe_timelines ORDER BY updated DESC").map(r=>({...r,ranges:JSON.parse(r.ranges)}));
      return json({ok:true,servers,items});
    }
    if (route === "safe" && method === "POST") {
      let b;
      try { b = validateSafe(await this.body(request)); } catch(e) { return fail(400,"invalid",e.message); }
      const server = this.db.one("SELECT url FROM servers WHERE id = ?",b.server_id);
      if (!server) return fail(404,"server","السيرفر غير موجود.");
      this.db.all(`INSERT INTO safe_timelines(server_id,server_url,item_key,duration_ms,version,ranges,published,updated)
        VALUES(?,?,?,?,?,?,?,?)
        ON CONFLICT(server_id,item_key) DO UPDATE SET server_url=excluded.server_url,duration_ms=excluded.duration_ms,
        version=excluded.version,ranges=excluded.ranges,published=excluded.published,updated=excluded.updated`,
        b.server_id,server.url,b.key,b.duration_ms,b.version,JSON.stringify(b.ranges),b.published?1:0,Date.now());
      return json({ok:true,published:b.published});
    }
    if (route === "safe" && method === "DELETE") {
      const b = await this.body(request);
      if (!Number.isSafeInteger(b.server_id) || !safeKey(b.key)) return fail(400,"invalid","معرّف غير صحيح.");
      this.db.all("DELETE FROM safe_timelines WHERE server_id=? AND item_key=?",b.server_id,b.key);
      return json({ok:true});
    }
    if (route === "four") return await editFour(this, request, method);
    if (route === "logout" && method === "POST") {
      const t = cookieToken(request);
      if (t) this.db.all(`DELETE FROM sessions WHERE token = ?`, t);
      return json({ ok: true }, 200, { "set-cookie": sessionCookie("", 0) });
    }

    if (route === "password" && method === "POST") {
      const b = await this.body(request);
      if (!(await checkPassword(str(b.current, 200), this.meta("admin")))) return fail(401, "wrong", "كلمة السر الحالية غير صحيحة.");
      const next = str(b.next, 200);
      if (next.length < 8) return fail(400, "short", "كلمة السر الجديدة لازم 8 أحرف أو أكثر.");
      this.setMeta("admin", await hashPassword(next));
      this.db.all(`DELETE FROM sessions`);
      const token = await this.newSession();
      return json({ ok: true }, 200, { "set-cookie": sessionCookie(token, SESSION_DAYS * 86400) });
    }

    if (route === "data" && method === "GET") return json({ ok: true, ...this.data() });

    // The loyalty programme: the reward share, and the owner's choice for each waiting reward.
    if (route === "ref-pct" && method === "POST") {
      const pct = Math.round(+(await this.body(request)).pct);
      if (!(pct >= 1 && pct <= 100)) return fail(400, "pct", "النسبة من 1 إلى 100.");
      this.setMeta("ref_pct", String(pct));
      return json({ ok: true });
    }
    const refMatch = /^referrals\/(\d+)$/.exec(route);
    if (refMatch && method === "POST") return this.reward(Number(refMatch[1]), (await this.body(request)).as);
    const balMatch = /^customers\/(\d+)\/balance$/.exec(route);
    if (balMatch && method === "POST") {
      const v = Math.round(+(await this.body(request)).balance);
      if (!(v >= 0 && v <= 100000)) return fail(400, "balance", "الرصيد رقم من 0 فما فوق.");
      const c = this.db.one(`UPDATE customers SET balance = ? WHERE id = ? RETURNING id, balance`, v, Number(balMatch[1]));
      return c ? json({ ok: true, customer: c }) : fail(404, "not_found", "العميل غير موجود.");
    }

    if (route === "settings" && method === "POST") {
      const b = await this.body(request);
      const code = str(b.downloader_code, 20);
      if (code && !/^\d{3,12}$/.test(code)) return fail(400, "code", "كود Downloader أرقام فقط.");
      this.setMeta("downloader_code", code);
      return json({ ok: true });
    }

    // The subscription prices for the advertising posters, and Friday's offer (which plan, at what price).
    if (route === "prices" && method === "POST") {
      const b = await this.body(request);
      const n = (v) => { const x = Math.round(+v); return x > 0 && x < 100000 ? x : 0; };
      const p = { year: n(b.year), half: n(b.half), quarter: n(b.quarter), offer: ["year", "half", "quarter"].includes(b.offer) ? b.offer : "",
        offerYear: n(b.offerYear), offerHalf: n(b.offerHalf), offerQuarter: n(b.offerQuarter) };
      if (!p.year || !p.half || !p.quarter) return fail(400, "prices", "اكتب سعر كل باقة بالأرقام.");
      this.setMeta("prices", JSON.stringify(p));
      return json({ ok: true, prices: p });
    }

    // «استوديو العروض والخصومات»: saved designs, each server's base prices, and the licensed pictures the owner uploads.
    // Kept in meta beside everything else; nothing here touches customers, servers or their links.
    if (route === "offer-studio" && method === "GET") {
      return json({ ok: true, designs: JSON.parse(this.meta("os_designs") || "[]"), prices: JSON.parse(this.meta("os_prices") || "{}"), images: JSON.parse(this.meta("os_images") || "[]") });
    }
    if (route === "offer-studio" && method === "POST") {
      const b = await this.body(request);
      if (b.designs !== undefined) {
        const list = Array.isArray(b.designs) ? b.designs.slice(0, 60) : [];
        const text = JSON.stringify(list);
        if (text.length > 300000) return fail(413, "too_big", "التصاميم المحفوظة كثيرة، احذف بعضها.");
        this.setMeta("os_designs", text);
      }
      if (b.prices !== undefined) {
        const out = {}, n = (v) => { const x = +v; return x > 0 && x < 100000 ? Math.round(x * 100) / 100 : ""; };
        for (const [id, p] of Object.entries(b.prices || {}).slice(0, 100)) if (/^\d+$/.test(id)) out[id] = { y: n(p && p.y), h: n(p && p.h), q: n(p && p.q) };
        this.setMeta("os_prices", JSON.stringify(out));
      }
      return json({ ok: true });
    }
    if (route === "offer-studio/image" && method === "POST") {
      const b = await this.body(request);
      const data = String(b.data || "");
      if (!b.licensed) return fail(400, "license", "أكّد إن عندك حق استخدام الصورة.");
      if (!/^data:image\/(jpeg|png|webp);base64,[A-Za-z0-9+/=]+$/.test(data) || data.length > 900000) return fail(400, "image", "الصورة غير صالحة أو كبيرة.");
      const list = JSON.parse(this.meta("os_images") || "[]");
      if (list.length >= 24) return fail(400, "full", "وصلت 24 صورة، احذف صورة قبل ما تضيف.");
      const id = crypto.randomUUID();
      this.setMeta("osimg:" + id, data);
      list.push({ id, kind: b.kind === "show" ? "show" : "player", name: String(b.name || "").slice(0, 60), at: Date.now() });
      this.setMeta("os_images", JSON.stringify(list));
      return json({ ok: true, id, images: list });
    }
    const osm = route.match(/^offer-studio\/image\/([0-9a-f-]{36})$/);
    if (osm) {
      if (method === "GET") {
        const data = this.meta("osimg:" + osm[1]);
        if (!data) return fail(404, "none", "الصورة غير موجودة.");
        const [head, b64] = data.split(",");
        const bytes = Uint8Array.from(atob(b64), (c) => c.charCodeAt(0));
        return new Response(bytes, { headers: { "content-type": head.slice(5, head.indexOf(";")), "cache-control": "private, max-age=86400" } });
      }
      if (method === "DELETE") {
        const list = JSON.parse(this.meta("os_images") || "[]").filter((x) => x.id !== osm[1]);
        this.db.all(`DELETE FROM meta WHERE k = ?`, "osimg:" + osm[1]);
        this.setMeta("os_images", JSON.stringify(list));
        return json({ ok: true, images: list });
      }
    }

    let m;
    if (route === "servers" && method === "POST") return this.saveServer(null, await this.body(request));
    if ((m = route.match(/^servers\/(\d+)$/))) {
      if (method === "PUT") return this.saveServer(+m[1], await this.body(request));
      if (method === "DELETE") return this.deleteServer(+m[1]);
    }
    if (route === "customers" && method === "POST") return this.saveCustomer(null, await this.body(request));
    if ((m = route.match(/^customers\/(\d+)$/))) {
      if (method === "PUT") return this.saveCustomer(+m[1], await this.body(request));
      if (method === "DELETE") {
        this.db.all(`UPDATE customers SET link_id = NULL WHERE link_id = ?`, +m[1]);
        this.db.all(`DELETE FROM customers WHERE id = ?`, +m[1]);
        return json({ ok: true });
      }
    }
    if ((m = route.match(/^customers\/(\d+)\/link$/)) && method === "POST") return this.linkLines(+m[1], (await this.body(request)).other_id);
    if ((m = route.match(/^customers\/(\d+)\/check$/)) && method === "POST") {
      const c = this.db.one(
        `SELECT c.*, s.url AS server_url FROM customers c JOIN servers s ON s.id = c.server_id WHERE c.id = ?`, +m[1]);
      if (!c) return fail(404, "not_found", "العميل غير موجود.");
      const info = await this.lineInfo(c.server_url, c.username, c.password);
      this.saveLineInfo(c.id, info);
      const fresh = this.db.one(`SELECT * FROM customers WHERE id = ?`, c.id);
      return json({ ok: true, reached: info.auth !== null, valid: info.auth, customer: fresh });
    }
    if (route === "import" && method === "POST") return this.importLines(await this.body(request));
    if (route === "copy-from" && method === "POST") return await this.copyFrom(await this.body(request));
    if (route === "requests" && method === "GET") return json({ ok: true, ...this.requestGroups() });
    if (route === "poster" && method === "GET") return await this.poster(new URL(request.url).searchParams.get("u"));
    if (route === "requests/status" && method === "POST") return this.setRequests(await this.body(request));
    if (route === "fresh" && method === "GET") {
      const f = await this.freshTitles(new URL(request.url).searchParams.get("force") === "1");
      // Which titles have a picture chosen by hand (so the page can offer to remove it).
      const have = new Set(this.db.all(`SELECT key FROM covers`).map((r) => r.key));
      for (const sv of f.servers || []) for (const x of sv.items) x.cv = have.has(this.coverKey(x.n, x.k)) ? 1 : 0;
      return json({ ok: true, ...f });
    }
    if (route === "work-meta" && method === "POST") {
      const b = await this.body(request);
      const country = str(b.country, 30), year = /^(19|20)\d\d$/.test(str(b.year, 4)) ? str(b.year, 4) : "";
      if (!str(b.t, 150)) return fail(400, "t", "no title");
      if (!country && !year) this.db.all(`DELETE FROM work_meta WHERE key = ?`, this.coverKey(str(b.t, 150), b.k));
      else this.db.all(`INSERT INTO work_meta(key, country, year, at) VALUES(?, ?, ?, ?) ON CONFLICT(key) DO UPDATE SET country = excluded.country, year = excluded.year, at = excluded.at`,
        this.coverKey(str(b.t, 150), b.k), country, year, Date.now());
      return json({ ok: true });
    }
    if (route === "unknown" && method === "GET") return json({ ok: true, ...this.unknownWorks() });
    if (route === "cover" && method === "POST") {
      const b = await this.body(request);
      const m = String(b.data || "").match(/^data:(image\/(?:jpeg|png|webp));base64,([A-Za-z0-9+/=]+)$/);
      if (!m || !str(b.t, 150)) return fail(400, "cover", "اختر صورة.");
      if (m[2].length > 900_000) return fail(413, "cover", "الصورة كبيرة.");
      this.db.all(`INSERT INTO covers(key, type, data, at) VALUES(?, ?, ?, ?) ON CONFLICT(key) DO UPDATE SET type = excluded.type, data = excluded.data, at = excluded.at`,
        this.coverKey(str(b.t, 150), b.k), m[1], m[2], Date.now());
      return json({ ok: true });
    }
    if (route === "cover" && method === "DELETE") {
      const q = new URL(request.url).searchParams;
      this.db.all(`DELETE FROM covers WHERE key = ?`, this.coverKey(str(q.get("t"), 150), q.get("k")));
      return json({ ok: true });
    }
    if (route === "art" && method === "GET") return await this.art(new URL(request.url).searchParams.get("u"));
    if (route === "commentator" && method === "POST") {
      // A match's commentator typed in the posters page: kept for the app's «جدول المباريات» channel too.
      const b = await this.body(request);
      const id = str(b.id, 40), by = str(b.by, 60).replace(/\s+/g, " ").trim();
      if (!id) return fail(400, "id", "no match");
      const list = this.commentators();
      if (by) list[id] = by; else delete list[id];
      const keys = Object.keys(list);
      for (const k of keys.slice(0, Math.max(0, keys.length - 300))) delete list[k];
      this.setMeta("commentators", JSON.stringify(list));
      return json({ ok: true });
    }
    if (route === "matches" && method === "GET") return json({ ok: true, ...(await this.matches(new URL(request.url).searchParams.get("date"))) });
    if (route === "lines/refresh" && method === "POST") return json({ ok: true, checked: await this.refreshLines(60) });
    if (route === "requests/check" && method === "POST") return json({ ok: true, found: await this.checkLibraries(true) });
    if (route === "hold" && method === "POST") return this.setHold(await this.body(request));
    if (route === "releases" && method === "GET") return await this.releases();
    if (route === "rollback" && method === "POST") return await this.rollback(await this.body(request));
    return fail(404, "not_found", "Not found");
  }

  // ------------------------------------------------------------ app versions and rollback

  gh(url, init = {}) {
    const headers = { "user-agent": "RAJA Panel", accept: "application/vnd.github+json", ...(init.headers || {}) };
    const token = this.env.GH_DISPATCH_TOKEN;
    if (token) headers.authorization = "Bearer " + token;
    return this.http(url, { ...init, headers });
  }

  /** The published versions (newest first), which one the customers get now, and any rollback in progress. */
  async releases() {
    const r = await this.gh("https://api.github.com/repos/raja2022itti-lang/-Download/releases?per_page=40");
    if (!r.ok) return fail(502, "github", "GitHub ما رد. جرّب بعد دقيقة.");
    const list = (await r.json())
      .filter((x) => /^v1\.0\.\d+$/.test(x.tag_name || "") && !x.draft && !x.prerelease)
      .map((x) => {
        const body = String(x.body || "");
        const back = body.match(/<!--rollback:([\d.]+)-->/);
        const version = x.tag_name.slice(1);
        const code = Number(version.split(".")[2]);
        return { version, code, date: String(x.published_at || "").slice(0, 10), rollbackOf: back ? back[1] : null, canRollback: code >= MIN_ROLLBACK };
      })
      .sort((a, b) => b.code - a.code);
    let run = null;
    if (this.env.GH_DISPATCH_TOKEN) {
      try {
        const w = await this.gh("https://api.github.com/repos/raja2022itti-lang/RAJA-TV/actions/workflows/rollback.yml/runs?per_page=1");
        const x = w.ok ? (await w.json()).workflow_runs?.[0] : null;
        if (x) run = { status: x.status, conclusion: x.conclusion, at: x.created_at, title: x.display_title || "" };
      } catch {}
    }
    return json({ ok: true, current: list[0]?.version || "", list, ready: !!this.env.GH_DISPATCH_TOKEN, run, kinds: this.kinds() });
  }

  /** For each kind of device: where it is held, and how many of those seen in the last 30 days run each version. */
  kinds() {
    const rows = this.db.all(`SELECT kind, app, COUNT(*) AS n FROM devices WHERE last_seen > ? GROUP BY kind, app ORDER BY n DESC`, Date.now() - 30 * 86400_000);
    const of = (k) => rows.filter((r) => r.kind === k).map((r) => ({ app: r.app, n: r.n }));
    return { tv: { held: this.held("tv"), apps: of("tv") }, phone: { held: this.held("phone"), apps: of("phone") }, unknown: of("") };
  }

  /** Starts rollback.yml on GitHub: it rebuilds [version] with a new number, so every TV gets it as an update. */
  async rollback(b) {
    const version = str(b.version, 20).replace(/^v/, "");
    const m = version.match(/^1\.0\.(\d+)$/);
    if (!m) return fail(400, "version", "رقم النسخة غير صحيح.");
    if (Number(m[1]) < MIN_ROLLBACK) return fail(400, "version", "النسخ قبل 1.0." + MIN_ROLLBACK + " ما فيها زر التحديث، ما ينفع الرجوع لها.");
    if (!this.env.GH_DISPATCH_TOKEN) {
      return fail(400, "token", "الرجوع يحتاج مفتاح GitHub: أضف السر GH_DISPATCH_TOKEN في إعدادات Cloudflare للوحة.");
    }
    const r = await this.gh("https://api.github.com/repos/raja2022itti-lang/RAJA-TV/actions/workflows/rollback.yml/dispatches", {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ ref: "main", inputs: { version } }),
    });
    if (r.status === 401 || r.status === 403 || r.status === 404) {
      return fail(502, "token", "GitHub رفض المفتاح (" + r.status + "): تأكد إن GH_DISPATCH_TOKEN على مستودع RAJA-TV وفيه صلاحية Actions: Read and write.");
    }
    if (!r.ok) return fail(502, "github", "GitHub ما قبل الطلب (" + r.status + ").");
    return json({ ok: true, version });
  }

  // ------------------------------------------------------------ match schedule (to share)

  /**
   * The day's matches (Riyadh time) for the shareable schedule: from the month schedule (every competition),
   * leaving out lower divisions and club friendlies; Arabic names, team colours and the channel from the guide.
   */
  async matches(day) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(String(day || ""))) day = riyadhDay(Date.now());
    const f = await this.withLive(await this.scheduleFile());
    if (!f) return { day, matches: [] };
    const minor = /^(eng\.[3-9]|eng\.trophy|eng\.national|club\.friendly|.*\.(3|4|5)$)/;
    const order = new Map(LEAGUES.map(([c], i) => [c, i]));
    const list = (f.m || []).filter((x) => riyadhDay(x.ko) === day && !minor.test(x.l) && (f.leagues || {})[x.l]);
    // Names still missing are learnt behind the answer (the AI can take seconds); they show next time.
    // Waited for a few seconds at most, so most names are Arabic on the first look.
    await Promise.race([Promise.all([
      this.learnArabic(list.flatMap((x) => [x.h.n, x.a.n])).catch(() => 0),
      this.learnArabic(list.map((x) => x.v).filter(Boolean), "V|").catch(() => 0),
      this.learnArabic([...new Set(list.map((x) => x.l))].filter((l) => !COMP_AR[l]).map((l) => f.leagues[l].n), "L|").catch(() => 0),
    ]), new Promise((ok) => setTimeout(ok, 5000))]);
    let guide = null;
    try {
      const r = await this.fetchGuide();
      if (r.ok) guide = await r.json();
    } catch {}
    const team = (t) => ({
      name: t.n, short: t.s || t.n, abbr: t.a, ar: TEAM_AR[t.n] || TEAM_AR[t.s] || this.arName(t.n) || t.s || t.n,
      color: t.c ? "#" + t.c : "#3a3a3a", alt: "#ffffff",
      logo: t.lg ? "/crest?u=" + encodeURIComponent(t.lg) : "",
    });
    const matches = list.map((x) => {
      const m = {
        id: x.id, league: x.l, league_ar: COMP_AR[x.l] || this.arName(f.leagues[x.l].n, "L|") || f.leagues[x.l].n,
        time: x.ko, home: { ...team(x.h), score: x.hs }, away: { ...team(x.a), score: x.as }, state: x.st, detail: x.d,
        venue: x.v || "",
        venue_ar: x.v ? this.arName(x.v, "V|") : "",
        city: x.vc ? (this.arName(x.vc, "V|") || x.vc) : "",
      };
      m.channels = channelsFor(m, guide);
      m.commentator = this.commentators()[m.id] || commentatorFor(m, guide);
      return m;
    }).sort((a, b) => a.time - b.time || (order.get(a.league) ?? 99) - (order.get(b.league) ?? 99));
    return { day, matches };
  }

  // ------------------------------------------------------------ the Mudarraj app's month schedule

  fetchSchedule() {
    return this.http("https://github.com/raja2022itti-lang/-Download/releases/download/schedule/schedule.json", { redirect: "follow" });
  }

  /** The built schedule file (every 6 hours by GitHub Actions), kept here for 10 minutes. */
  /**
   * The schedule file is built every 6 hours; a kick-off moved since, the live minute and the score are taken
   * again from ESPN for the matches of these hours (each competition asked at most every 90 seconds).
   */
  async withLive(f) {
    if (!f) return f;
    const now = Date.now();
    // The competitions with a match on now or about to start first (a busy day has many), then the rest.
    const near = (f.m || []).filter((x) => x.ko > now - 8 * 3600_000 && x.ko < now + 20 * 3600_000)
      .sort((p, q) => Math.abs(p.ko + 3600_000 - now) - Math.abs(q.ko + 3600_000 - now));
    const codes = [...new Set(near.map((x) => x.l))].slice(0, 60);
    this.live = this.live || {};
    const day = (t) => new Date(t).toISOString().slice(0, 10).replace(/-/g, "");
    const range = day(now - 86400_000) + "-" + day(now + 86400_000);
    await Promise.all(codes.map(async (code) => {
      const kept = this.live[code];
      if (kept && now - kept.at < 90_000) return;
      // A scoreboard of three days is big: 12 seconds (the usual 4 is too short for it, so live matches stayed «pre»).
      const o = await this.getJsonSlow(`https://site.api.espn.com/apis/site/v2/sports/soccer/${encodeURIComponent(code)}/scoreboard?dates=${range}`).catch(() => null);
      if (!o) { this.live[code] = { at: now, ev: kept ? kept.ev : {} }; return; }
      const ev = {};
      for (const e of o.events || []) {
        const comp = (e.competitions || [])[0] || {}, st = (comp.status || e.status || {}).type || {};
        const teams = comp.competitors || [], h = teams.find((t) => t.homeAway === "home"), a = teams.find((t) => t.homeAway === "away");
        const ko = Date.parse(e.date || comp.date || "");
        // The goals as ESPN lists them: which side, the minute shown ("67'", "45'+2'") and the match time in
        // seconds; for the app's score clock, which holds each goal until the viewer's stream reaches it.
        const side = (id) => (h && String(h.id) === String(id) ? "h" : a && String(a.id) === String(id) ? "a" : "");
        const g = (comp.details || []).filter((x) => x && x.scoringPlay).map((x) => ({
          k: String(x.id || (x.team && x.team.id) + ":" + (x.clock && x.clock.value)),
          t: side(x.team && x.team.id), m: String((x.clock && x.clock.displayValue) || ""), s: Math.round(+((x.clock && x.clock.value) || 0)),
          o: x.ownGoal ? 1 : 0, p: x.penaltyKick ? 1 : 0,
        })).filter((x) => x.t);
        ev[String(e.id)] = { ko: Number.isFinite(ko) ? ko : 0, st: st.state || "", d: st.shortDetail || "", hs: h ? h.score ?? "" : "", as: a ? a.score ?? "" : "", g };
      }
      this.live[code] = { at: now, ev };
    }));
    let moved = false;
    for (const x of f.m || []) {
      const e = this.live[x.l] && this.live[x.l].ev[x.id];
      if (!e) continue;
      if (e.ko && e.ko !== x.ko) { x.ko = e.ko; moved = true; }
      if (e.st) { x.st = e.st; x.d = e.d; x.hs = e.hs; x.as = e.as; x.g = e.g; }
    }
    if (moved) f.m.sort((p, q) => p.ko - q.ko);
    return f;
  }

  async scheduleFile() {
    if (this.sched && Date.now() - this.sched.at < 10 * 60_000) return this.sched.file;
    const r = await this.fetchSchedule();
    if (!r.ok) return this.sched ? this.sched.file : null;
    const file = await r.json();
    // Left out everywhere: matches with Israeli teams or in Israel (also when an older file still has them).
    file.m = (file.m || []).filter((m) => !blockedMatch(m));
    this.sched = { at: Date.now(), file };
    return file;
  }

  /** An Arabic name, from the lists, then what the AI gave before ([kind] keeps teams and competitions apart). */
  arName(name, kind = "") {
    if (!name) return "";
    if (!kind && TEAM_AR[name]) return TEAM_AR[name];
    return this.db.one(`SELECT ar FROM team_ar WHERE en = ?`, kind + name)?.ar || "";
  }

  /**
   * Asks the AI for the Arabic names still missing, in small batches side by side (a big batch often ran out of
   * time and was lost whole, leaving those names in English); kept for next time.
   */
  async learnArabic(names, kind = "") {
    const missing = [...new Set(names.filter((n) => n && !this.arName(n, kind)))].slice(0, 80);
    if (!missing.length) return 0;
    // Wikipedia's own Arabic names (free, no daily allowance) alongside the AI; Wikipedia's win when both answer.
    const wikiRun = this.wikiArabic(missing.slice(0, 25), kind).catch(() => 0);
    if (!this.env.AI) return wikiRun;
    const what = kind === "V|" ? "football stadium names and city names (write proper names in Arabic letters as Arab sports media do)"
      : kind ? "football competition names (leagues and cups)" : "football club and national team names";
    const batches = [];
    for (let i = 0; i < missing.length; i += 20) batches.push(missing.slice(i, i + 20));
    const one = async (batch) => {
      const r = await Promise.race([
        this.env.AI.run("@cf/meta/llama-3.3-70b-instruct-fp8-fast", {
          max_tokens: 900,
          temperature: 0,
          messages: [
            { role: "system", content: `Translate these ${what} into the Arabic names used by Arab sports media (beIN, Kooora). Every name must be written in Arabic letters, even unknown ones (write them as they sound). Answer ONLY a JSON object {"English name": "الاسم العربي"}.` },
            { role: "user", content: JSON.stringify(batch) },
          ],
        }),
        new Promise((_, no) => setTimeout(() => no(new Error("slow")), 15000)),
      ]);
      const text = String((r && (r.response ?? r.result?.response)) || "");
      const m = text.match(/\{[\s\S]*\}/);
      const got = m ? JSON.parse(m[0]) : {};
      // The AI sometimes changes a name's case or spacing: matched loosely.
      const loose = {};
      for (const [k, v] of Object.entries(got)) loose[String(k).toLowerCase().replace(/\s+/g, " ").trim()] = v;
      let n = 0;
      for (const en of batch) {
        const v = got[en] ?? loose[en.toLowerCase().replace(/\s+/g, " ").trim()];
        const ar = typeof v === "string" ? v.trim().slice(0, 80) : "";
        if (ar && /[\u0600-\u06FF]/.test(ar)) {
          this.db.all(`INSERT OR IGNORE INTO team_ar(en, ar) VALUES(?, ?)`, kind + en, ar);
          n++;
        }
      }
      return n;
    };
    const done = await Promise.allSettled(batches.map(one));
    const wiki = await wikiRun;
    return wiki + done.reduce((n, d) => n + (d.status === "fulfilled" ? d.value : 0), 0);
  }

  /** Arabic names from Wikidata (the names on Arabic Wikipedia), for teams, competitions and stadiums. */
  async wikiArabic(names, kind = "") {
    const head = { "user-agent": "RAJA-Panel/1.0 (team names)" };
    const api = "https://www.wikidata.org/w/api.php?format=json&origin=*&";
    const fits = kind === "V|" ? /stadium|arena|ground|venue|park|city|town|capital|municipality|commune/i
      : kind ? /league|cup|competition|championship|tournament|football|soccer/i
      : /football|soccer|national team|club/i;
    const get = async (q) => {
      const r = await Promise.race([fetch(api + q, { headers: head }), new Promise((_, no) => setTimeout(() => no(new Error("slow")), 6000))]);
      return r.ok ? r.json() : {};
    };
    // Each name: its first few matches on Wikidata.
    const found = await Promise.allSettled(names.map((n) =>
      get("action=wbsearchentities&type=item&language=en&limit=7&search=" + encodeURIComponent(n))
        .then((o) => ({ n, ids: (o.search || []).filter((x) => fits.test(x.description || "")).map((x) => x.id) }))));
    const want = found.filter((f) => f.status === "fulfilled" && f.value.ids.length).map((f) => f.value);
    const ids = [...new Set(want.flatMap((w) => w.ids))].slice(0, 50);
    if (!ids.length) return 0;
    const ents = (await get("action=wbgetentities&props=labels&languages=ar&ids=" + ids.join("|"))).entities || {};
    let n = 0;
    for (const w of want) {
      const id = w.ids.find((i) => ents[i]?.labels?.ar?.value);
      const ar = id ? ents[id].labels.ar.value.replace(/\s*\(.*?\)\s*/g, " ").trim().slice(0, 80) : "";
      if (ar && /[\u0600-\u06FF]/.test(ar)) {
        this.db.all(`INSERT OR REPLACE INTO team_ar(en, ar) VALUES(?, ?)`, kind + w.n, ar);
        n++;
      }
    }
    return n;
  }

  /** Teaches the Arabic names of a whole schedule, a batch at a time (run by the half-hourly alarm). */
  async learnScheduleNames() {
    const f = await this.scheduleFile();
    if (!f) return 0;
    const comps = Object.entries(f.leagues || {}).filter(([c]) => !COMP_AR[c]).map(([, l]) => l.n);
    let n = await this.learnArabic(comps, "L|");
    const teams = (f.m || []).flatMap((m) => [m.h.n, m.a.n]);
    for (let i = 0; i < 3; i++) n += await this.learnArabic(teams);
    // Stadiums and cities of the next two days.
    const soon = (f.m || []).filter((m) => m.ko > Date.now() - 6 * 3600_000 && m.ko < Date.now() + 48 * 3600_000);
    n += await this.learnArabic(soon.flatMap((m) => [m.v, m.vc]), "V|");
    return n;
  }

  /**
   * For the Mudarraj app: 30 days of matches with Arabic names, each competition's region (sa, gulf, eu,
   * world) and country, and the channel for matches in the next hours (from the TV guide). Open to any app.
   */
  /** The schedule; with [days], only the matches within that many days of now (the TV asks for 2: a small answer). */
  /** Commentators typed in the panel, by match id. */
  commentators() {
    try { return JSON.parse(this.meta("commentators") || "{}") || {}; } catch { return {}; }
  }

  async schedule(days) {
    const f = await this.withLive(await this.scheduleFile());
    const cors = { "access-control-allow-origin": "*", "cache-control": "public, max-age=60" };
    if (!f) return json({ ok: false, error: "schedule", message: "الجدول يتجهز، جرّب بعد شوي." }, 503, cors);
    // A few names learnt on the way when some are still missing (the alarm learns the rest).
    // Names still missing are learnt behind the answer (the AI can take seconds: the TV must not wait for it);
    // they are in the next answer. The half-hourly alarm learns the rest.
    const near = (x) => Math.abs(x.ko - Date.now()) < 36 * 3600_000;
    this.learnArabic((f.m || []).filter(near).flatMap((m) => [m.h.n, m.a.n]))
      .then(() => this.learnArabic((f.m || []).filter(near).flatMap((m) => [m.v, m.vc]), "V|")).catch(() => {});
    let guide = null;
    try {
      const r = await this.fetchGuide();
      if (r.ok) guide = await r.json();
    } catch {}
    const comps = Object.entries(f.leagues || {}).map(([id, l]) => ({
      id, cat: l.r, name: COMP_AR[id] || this.arName(l.n, "L|") || l.n, tag: TAG_AR[id.split(".")[0]] || "",
    }));
    const now = Date.now();
    const team = (t) => ({ n: TEAM_AR[t.n] || TEAM_AR[t.s] || this.arName(t.n) || t.s || t.n, en: t.n, a: t.a, c: t.c ? "#" + t.c : "", lg: t.lg || "" });
    const span = Math.min(40, Math.max(0, parseFloat(days) || 0)) * 86_400_000;
    const typed = this.commentators();
    const m = (f.m || []).filter((x) => !span || Math.abs(x.ko - now) < span).map((x) => {
      const out = { id: x.id, c: x.l, ko: x.ko, h: team(x.h), a: team(x.a), st: x.st, d: x.d, hs: x.hs, as: x.as, v: x.v, r: x.r };
      if (x.g && x.g.length) out.g = x.g;
      // Arabic for the stadium and its city when learnt; the source's own spelling otherwise (never made up).
      if (x.v) out.va = this.arName(x.v, "V|");
      if (x.vc) { out.vc = x.vc; out.ca = this.arName(x.vc, "V|"); }
      // The guide covers the next hours only.
      if (guide && x.ko > now - 3 * 3600_000 && x.ko < now + 12 * 3600_000) {
        const g = { time: x.ko, home: { name: x.h.n, short: x.h.s, ar: out.h.n }, away: { name: x.a.n, short: x.a.s, ar: out.a.n } };
        out.ch = channelsFor(g, guide);
        const by = commentatorFor(g, guide);
        if (by) out.cm = by;
      }
      // The commentator typed in the panel wins over the guide's.
      if (typed[x.id]) out.cm = typed[x.id];
      return out;
    });
    return json({ ok: true, at: f.at, comps, m }, 200, cors);
  }

  /** Puts the Arabic name on each team: the known list, then names learnt before, then the AI once. */
  async arabicTeams(list) {
    const teams = list.flatMap((m) => [m.home, m.away]);
    const known = (t) => TEAM_AR[t.name] || TEAM_AR[t.short] || this.db.one(`SELECT ar FROM team_ar WHERE en = ?`, t.name)?.ar;
    const missing = [...new Set(teams.filter((t) => !known(t)).map((t) => t.name))];
    if (missing.length) await this.learnArabic(missing).catch(() => 0);
    for (const t of teams) t.ar = known(t) || t.short || t.name;
  }

  // ------------------------------------------------------------ devices and connection quality

  /**
   * The app, on start and every few minutes while watching: which device, and how playback went since the last
   * report (stalls, seconds stalled, buffer ahead, picture height, estimated speed, dropped frames).
   */
  async heartbeat(request) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    if (this.limited("hb:" + ip, 120)) return fail(429, "too_many", "Too many");
    const b = await this.body(request);
    const c = this.customerFor(b);
    if (!c) return fail(401, "auth", "سجّل الدخول مرة ثانية.");
    this.failed("hb:" + ip);
    const device = str(b.device, 64);
    if (!device) return fail(400, "device", "No device");
    const n = (v, max) => { const x = Number(v); return Number.isFinite(x) && x >= 0 ? Math.min(x, max) : null; };
    const now = Date.now();
    const minutes = n(b.minutes, 60) || 0;
    const old = this.db.one(`SELECT * FROM devices WHERE customer_id = ? AND device = ?`, c.id, device);
    // Recent playback weighs most: the old totals fade by half every report.
    const fade = (a, x) => (old ? (old[a] || 0) / 2 : 0) + (x || 0);
    this.db.all(
      `INSERT INTO devices(customer_id, device, model, app, kind, first_seen, last_seen, watching, height, kbps, buffer_s, stalls, stall_s, dropped, minutes)
       VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
       ON CONFLICT(customer_id, device) DO UPDATE SET model = excluded.model, app = excluded.app, kind = COALESCE(NULLIF(excluded.kind, ''), kind), last_seen = excluded.last_seen,
         watching = excluded.watching, height = COALESCE(excluded.height, height), kbps = COALESCE(excluded.kbps, kbps),
         buffer_s = COALESCE(excluded.buffer_s, buffer_s), stalls = excluded.stalls, stall_s = excluded.stall_s,
         dropped = excluded.dropped, minutes = excluded.minutes`,
      c.id, device, str(b.model, 80), str(b.app, 40), b.kind === "tv" || b.kind === "phone" ? b.kind : "", now, now, str(b.watching, 120),
      minutes ? n(b.height, 4320) : null, minutes ? n(b.kbps, 1e6) : null, minutes ? n(b.buffer, 600) : null,
      fade("stalls", n(b.stalls, 1000)), fade("stall_s", n(b.stall_s, 3600)), fade("dropped", n(b.dropped, 1e6)), fade("minutes", minutes));
    return json({ ok: true });
  }

  /** Connection quality from a device's recent playback: "good", "ok", "poor", or "" before any watching. */
  static quality(d) {
    if (!d || !(d.minutes > 0.5)) return "";
    const perHour = (d.stalls || 0) / d.minutes * 60;
    const stalledShare = (d.stall_s || 0) / (d.minutes * 60);
    if (perHour < 1 && stalledShare < 0.005) return "good";
    if (perHour < 6 && stalledShare < 0.03) return "ok";
    return "poor";
  }

  /** Asks the servers again about the lines not checked for a while (expiry, devices); a few per run. */
  async refreshLines(limit = 40) {
    const rows = this.db.all(
      `SELECT c.*, s.url AS server_url FROM customers c JOIN servers s ON s.id = c.server_id
       WHERE c.enabled = 1 ORDER BY c.checked_at ASC LIMIT ?`, limit);
    for (const c of rows) this.saveLineInfo(c.id, await this.lineInfo(c.server_url, c.username, c.password));
    return rows.length;
  }

  // ------------------------------------------------------------ film and series requests

  /** The customer behind the app's saved details (any server), or null. */
  customerFor(b) {
    const username = str(b.username, 120), password = str(b.password, 120);
    if (!username || !password) return null;
    return this.db.one(`SELECT * FROM customers WHERE username = ? AND password = ? ORDER BY enabled DESC, id DESC`, username, password);
  }

  /**
   * The app tells the newest titles of its customer's server, as the server gave them to the app. Used for the
   * «جديد السيرفرات» tab only for a server the panel cannot reach itself (one that refuses Cloudflare): the
   * customer's device reaches it. Only from an enabled customer of that server; kept per server.
   */
  async freshReport(request) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    if (this.limited("fr:" + ip, 20)) return fail(429, "too_many", "طلبات كثيرة.");
    const b = await this.body(request);
    const c = this.customerFor(b);
    if (!c || !c.enabled || !c.server_id) { this.failed("fr:" + ip); return fail(401, "auth", "سجّل الدخول مرة ثانية."); }
    const url = (v) => { const t = str(v, 600); return /^https?:\/\//i.test(t) ? t : ""; };
    const items = (Array.isArray(b.items) ? b.items : []).slice(0, 12).map((x) => {
      const at = +x.at || 0;
      const o = { k: x.k === "series" ? "series" : "movie", id: str(x.id, 30), n: str(x.n, 150).trim(), p: url(x.p), c: str(x.c, 100),
        at: at > 99_999_999_999 ? Math.floor(at / 1000) : Math.floor(at), r: str(x.r, 6), g: str(x.g, 100), b: url(x.b) };
      const y = str(x.y, 4); if (/^(19|20)\d\d$/.test(y)) o.y = y;
      if (o.k === "series" && +x.se > 0 && +x.ep > 0) { o.se = Math.min(+x.se, 999); o.ep = Math.min(+x.ep, 9999); }
      for (const k of Object.keys(o)) if (o[k] === "") delete o[k];
      return o;
    }).filter((o) => o.n && o.at > 946_684_800);
    if (!items.length) return json({ ok: true, kept: false });
    this.setMeta("rep:" + c.server_id, JSON.stringify({ at: Date.now(), items }));
    // When this server is in the list of those the panel could not reach, it shows at once.
    const kept = JSON.parse(this.meta("fresh") || "null");
    const s = this.db.one(`SELECT id, name FROM servers WHERE id = ?`, c.server_id);
    if (kept && s && !kept.servers.some((x) => x.id === s.id)) {
      kept.missed = (kept.missed || []).filter((m) => m.name !== s.name);
      kept.servers.push({ id: s.id, name: s.name, items, app: true });
      this.setMeta("fresh", JSON.stringify(kept));
    }
    return json({ ok: true, kept: true });
  }

  /**
   * The app tells why it stopped last time (the error's lines only: no account, no link). The last 15 are kept
   * for the settings tab, so a crash on a customer's TV can be seen and fixed.
   */
  async crash(request) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    if (this.limited("crash:" + ip, 10)) return fail(429, "too_many", "طلبات كثيرة.");
    this.failed("crash:" + ip);
    const b = await this.body(request);
    const text = str(b.text, 4000).replace(/https?:\/\/\S+/g, "[link]");
    if (!text) return fail(400, "text", "no text");
    const list = JSON.parse(this.meta("crashes") || "[]");
    list.unshift({ at: Date.now(), app: str(b.app, 40), device: str(b.device, 80), text });
    this.setMeta("crashes", JSON.stringify(list.slice(0, 15)));
    return json({ ok: true });
  }

  /** A reviewed map for the signed-in customer's own server only. No links or credentials in response. */
  async safeLookup(request) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    if (this.limited("safe:" + ip, 30)) return fail(429,"too_many","حاول لاحقاً.");
    const b = await this.body(request);
    const c = this.customerFor(b);
    if (!c || !c.enabled || (c.expires && c.expires < today())) {
      this.failed("safe:" + ip);
      return fail(401,"auth","سجّل الدخول مرة ثانية.");
    }
    if (!safeKey(b.key)) return fail(400,"invalid","معرّف غير صحيح.");
    const r = this.db.one(`SELECT t.duration_ms,t.version,t.ranges,t.updated FROM safe_timelines t JOIN servers s ON s.id=t.server_id
      WHERE t.server_id=? AND t.item_key=? AND t.published=1 AND t.server_url=s.url`,c.server_id,b.key);
    if (!r) return json({ok:true,supported:false});
    return json({ok:true,supported:true,duration_ms:r.duration_ms,version:r.version,ranges:JSON.parse(r.ranges),updated:r.updated});
  }

  /** A customer asks for a film or a series from the app. */
  async appRequest(request) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    if (this.limited("req:" + ip, 30)) return fail(429, "too_many", "طلبات كثيرة. حاول بعد شوي.");
    const b = await this.body(request);
    const c = this.customerFor(b);
    if (!c || !c.enabled) {
      this.failed("req:" + ip);
      return fail(401, "auth", "سجّل الدخول مرة ثانية.");
    }
    const title = str(b.title, 100).replace(/\s+/g, " ");
    const kind = b.kind === "series" ? "series" : "movie";
    const norm = normTitle(title);
    if (norm.length < 2) return fail(400, "title", "اكتب اسم الفيلم أو المسلسل.");
    const same = this.db.one(`SELECT * FROM requests WHERE customer_id = ? AND norm = ? AND status IN ('new','sent')`, c.id, norm);
    if (same) return json({ ok: true, request: this.publicRequest(same), again: true });
    const open = this.db.one(`SELECT COUNT(*) AS n FROM requests WHERE customer_id = ? AND status IN ('new','sent')`, c.id).n;
    if (open >= 10) return fail(429, "many", "عندك 10 طلبات تحت المتابعة. انتظر لين تتوفر.");
    this.failed("req:" + ip); // counts toward the per-line limit too
    const year = /^(19|20)\d\d$/.test(str(b.year, 4)) ? str(b.year, 4) : "";
    const seasons = kind === "series" ? str(b.seasons, 20).replace(/[^\d\-–,، ]/g, "").trim() : "";
    const lang = b.lang === "dubbed" ? "dubbed" : b.lang === "subtitled" ? "subtitled" : "";
    const now = Date.now();
    let r = this.db.one(
      `INSERT INTO requests(customer_id, server_id, title, kind, norm, year, seasons, lang, created, updated)
       VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING *`,
      c.id, c.server_id, title, kind, norm, year, seasons, lang, now, now);
    // A poster for the supplier's form (and its WhatsApp preview): the one the customer picked, or found by the title.
    const picked = str(b.poster, 500);
    const poster = POSTER_HOSTS.test(picked) ? picked : await this.findPoster(title, kind, year);
    if (poster) r = this.db.one(`UPDATE requests SET poster = ? WHERE id = ? RETURNING *`, poster, r.id);
    return json({ ok: true, request: this.publicRequest(r) });
  }

  /** The customer's requests (newest first); [seen] lists the ones the app has now shown as available. */
  async appRequests(request) {
    const b = await this.body(request);
    const c = this.customerFor(b);
    if (!c) return fail(401, "auth", "سجّل الدخول مرة ثانية.");
    const seen = Array.isArray(b.seen) ? b.seen.map(Number).filter(Number.isInteger).slice(0, 50) : [];
    for (const id of seen) this.db.all(`UPDATE requests SET seen = 1 WHERE id = ? AND customer_id = ?`, id, c.id);
    const rows = this.db.all(`SELECT * FROM requests WHERE customer_id = ? ORDER BY id DESC LIMIT 30`, c.id);
    return json({ ok: true, requests: rows.map((r) => this.publicRequest(r)) });
  }

  publicRequest(r) {
    return {
      id: r.id, title: r.title, kind: r.kind, status: r.status, found: r.found, created: r.created, seen: !!r.seen,
      year: r.year || "", seasons: r.seasons || "", lang: r.lang || "", poster: r.poster || "", reason: r.reason || "",
    };
  }

  /** A poster for a title: from IMDb first, else Apple's film and TV catalogue (neither needs a key); "" if none. */
  async findPoster(title, kind, year) {
    return (await this.imdbPoster(title, kind, year)) || (await this.applePoster(title, kind, year));
  }

  async getJsonSlow(url, ms = 12_000) {
    const ctl = new AbortController();
    const t = setTimeout(() => ctl.abort(), ms);
    try {
      const r = await this.http(url, { signal: ctl.signal, headers: { "user-agent": "Mozilla/5.0 RAJA Panel" } });
      return r.ok ? await r.json() : null;
    } finally {
      clearTimeout(t);
    }
  }

  async getJson(url) {
    const ctl = new AbortController();
    const t = setTimeout(() => ctl.abort(), 4000);
    try {
      const r = await this.http(url, { signal: ctl.signal, headers: { "user-agent": "Mozilla/5.0 RAJA Panel" } });
      return r.ok ? await r.json() : null;
    } finally {
      clearTimeout(t);
    }
  }

  /** IMDb's own search box suggestions: [{ id, title, year, kind, poster }] (films and series with a picture). */
  async imdb(title) {
    try {
      const q = title.trim().toLowerCase().replace(/\s+/g, "_");
      if (!q) return [];
      const first = /^[a-z0-9]/.test(q) ? q[0] : "x";
      const o = await this.getJson(`https://v3.sg.media-imdb.com/suggestion/${first}/${encodeURIComponent(q)}.json`);
      return ((o && o.d) || [])
        .filter((x) => x.i && x.i.imageUrl && /^tt/.test(x.id || "") && !/episode|game|video|podcast/i.test(x.qid || x.q || ""))
        .map((x) => ({
          id: x.id,
          title: String(x.l || ""),
          year: x.y ? String(x.y) : "",
          kind: /series/i.test(x.qid || x.q || "") ? "series" : "movie",
          poster: String(x.i.imageUrl).replace(/\._V1_.*\.jpg$/, "._V1_SX600.jpg"),
        }));
    } catch {
      return [];
    }
  }

  /**
   * Titles typed in Arabic (Turkish, Korean, Indian series…): Wikidata knows their Arabic names and their IMDb
   * number; the picture then comes from IMDb by that number. [{ id, title (Arabic), year, kind, poster }].
   */
  async arabic(title) {
    try {
      const api = "https://www.wikidata.org/w/api.php?format=json&origin=*";
      const found = await this.getJson(`${api}&action=wbsearchentities&type=item&limit=8&language=ar&uselang=ar&search=${encodeURIComponent(title.trim())}`);
      const ids = ((found && found.search) || []).map((x) => x.id).filter((x) => /^Q\d+$/.test(x));
      if (!ids.length) return [];
      const o = await this.getJson(`${api}&action=wbgetentities&props=claims|labels&languages=ar|en&ids=${ids.join("|")}`);
      const SERIES = new Set(["Q5398426", "Q1259759", "Q526877", "Q581714", "Q117467246", "Q63952888", "Q3464665"]);
      const FILM = new Set(["Q11424", "Q24869", "Q506240", "Q202866", "Q17123180"]);
      const value = (e, p) => (((e.claims || {})[p] || [])[0] || {}).mainsnak?.datavalue?.value;
      const list = ids.map((id) => {
        const e = (o && o.entities && o.entities[id]) || {};
        const tt = value(e, "P345");
        if (!/^tt\d+$/.test(String(tt || ""))) return null;
        const types = ((e.claims || {}).P31 || []).map((c) => c.mainsnak?.datavalue?.value?.id);
        const kind = types.some((t) => SERIES.has(t)) ? "series" : types.some((t) => FILM.has(t)) ? "movie" : null;
        if (!kind) return null;
        const date = value(e, "P580") || value(e, "P577");
        const year = (String((date && date.time) || "").match(/^\+?(\d{4})/) || [])[1] || "";
        const name = (e.labels && (e.labels.ar || e.labels.en) || {}).value || title;
        return { id: tt, title: name, year, kind };
      }).filter(Boolean);
      // The picture of each from IMDb, by its number.
      return (await Promise.all(list.map(async (x) => {
        const s = await this.getJson(`https://v3.sg.media-imdb.com/suggestion/t/${x.id}.json`).catch(() => null);
        const hit = ((s && s.d) || []).find((d) => d.id === x.id && d.i && d.i.imageUrl);
        return { ...x, poster: hit ? String(hit.i.imageUrl).replace(/\._V1_.*\.jpg$/, "._V1_SX600.jpg") : "" };
      }))).filter((x) => x.poster);
    } catch {
      return [];
    }
  }

  /**
   * The country a film or series was made in, for the app's «جديد الأفلام والمسلسلات» when the server does
   * not say: Wikidata's "country of origin" of the one work whose name (and year, when given) is exactly this
   * title and of this kind. Two different answers, or none: null (nothing is guessed). Kept 30 days.
   */
  async countryRoute(request, url) {
    const ip = request.headers.get("cf-connecting-ip") || "local";
    const title = str(url.searchParams.get("t"), 150), year = str(url.searchParams.get("y"), 4), kind = url.searchParams.get("k") === "series" ? "series" : "movie";
    // A country and year set by hand come first.
    const own = this.db.one(`SELECT country, year FROM work_meta WHERE key = ?`, this.coverKey(title, kind));
    const set = own ? { country: own.country || null, year: own.year || null } : null;
    // A picture chosen by hand comes first (the app shows it before the server's own).
    const chosen = this.db.one(`SELECT at FROM covers WHERE key = ?`, this.coverKey(title, kind));
    const mine = chosen ? url.origin + "/api/cover?t=" + encodeURIComponent(title) + "&k=" + kind + "&v=" + chosen.at : null;
    const known = this.workKept(title, year, kind);
    if (known) return json({ ok: true, country: known.c || null, poster: known.p || null, chosen: mine, set });
    if (this.limited("cty:" + ip, 300)) return fail(429, "too_many", "طلبات كثيرة.");
    this.failed("cty:" + ip);
    const w = await this.workInfo(title, year, kind);
    return json({ ok: true, country: w.c || null, poster: w.p || null, chosen: mine, set });
  }

  /**
   * The newest Arabic works on the servers whose country nobody could tell (not the server's category, not the
   * lookups): for the «غير معروف» tab, where the reseller sets it. Those already set are listed apart.
   */
  unknownWorks() {
    const kept = JSON.parse(this.meta("fresh") || "null");
    const unknown = [], set = [], seen = new Set();
    for (const sv of (kept && kept.servers) || []) for (const x of sv.items) {
      const key = this.coverKey(x.n, x.k);
      if (seen.has(key)) continue;
      seen.add(key);
      // Arabic works only: an Arabic name that is not a dubbed or subtitled copy.
      if (!/[\u0600-\u06FF]/.test(x.n) || /مدبلج|مترجم/.test(x.n)) continue;
      const m = this.db.one(`SELECT country, year FROM work_meta WHERE key = ?`, key);
      const row = { n: x.n, k: x.k, c: x.c || "", y: x.y || "", server: sv.name, country: m ? m.country : "", year: m ? m.year : "" };
      if (m && m.country) { set.push(row); continue; }
      if (categoryCountry(x.c)) continue;
      const w = this.workKept(x.n, x.y || "", x.k === "series" ? "series" : "movie");
      if (w && w.c) continue;
      unknown.push(row);
    }
    return { unknown, set };
  }

  coverKey(title, kind) { return (kind === "series" ? "series" : "movie") + "|" + normTitle(cleanWorkTitle(title)); }

  /** The picture chosen by hand for a work, as a response, or null. */
  coverOf(title, kind) {
    const r = this.db.one(`SELECT type, data FROM covers WHERE key = ?`, this.coverKey(title, kind));
    if (!r) return null;
    const bin = Uint8Array.from(atob(r.data), (ch) => ch.charCodeAt(0));
    return new Response(bin, { headers: { "content-type": r.type, "cache-control": "public, max-age=600" } });
  }

  workKey(title, year, kind) { return "cty4:" + kind + "|" + normTitle(cleanWorkTitle(title)) + "|" + year; }

  workKept(title, year, kind) {
    const kept = this.meta(this.workKey(title, year, kind));
    if (!kept) return null;
    const o = JSON.parse(kept);
    return Date.now() - o.at < 30 * 86400_000 ? o : null;
  }

  /** A work's country and a poster (looked up once, kept 30 days): { c, p }. */
  async workInfo(title, year, kind) {
    const k = this.workKept(title, year, kind);
    if (k) return k;
    const clean = cleanWorkTitle(title);
    if (clean.length < 2) return { c: null, p: "" };
    const key = this.workKey(title, year, kind);
    // With it, a poster from IMDb or Apple's catalogue for a work whose server picture is missing or broken.
    let [c, p] = await Promise.all([this.countryOf(clean, year, kind).catch(() => undefined), this.strictPoster(clean, kind, year).catch(() => "")]);
    // An Arabic name Wikidata does not settle: Arabic Wikipedia's article of exactly this name says it
    // («مسلسل تلفزيوني مصري»), and has its poster.
    if ((!c || !p) && /[\u0600-\u06FF]/.test(clean)) {
      const w = (await this.arWiki(clean).catch(() => [])).filter((x) => x.kind === kind && normTitle(x.title) === normTitle(clean) &&
        (!/^\d{4}$/.test(year) || !x.year || Math.abs(+x.year - +year) <= 1));
      const ADJ = ["مصري", "سعودي", "كويتي", "سوري", "لبناني", "أردني", "إماراتي", "عراقي", "خليجي", "قطري", "بحريني", "عماني", "مغربي",
        "جزائري", "تونسي", "فلسطيني", "يمني", "تركي", "كوري", "هندي", "إيراني", "باكستاني", "أمريكي", "بريطاني", "ياباني", "صيني"];
      const found = [...new Set(w.map((x) => ADJ.find((a) => new RegExp("(^|\\s)" + a + "(ة|ي)?(\\s|$|،|\\.)").test(x.about))).filter(Boolean))];
      if (!c && found.length === 1) c = found[0];
      if (!p && w.length === 1 && w[0].poster && /^\d{4}$/.test(year) && w[0].year) p = w[0].poster;
    }
    if (c !== undefined) this.setMeta(key, JSON.stringify({ at: Date.now(), c, p: p || "" }));
    return { c: c || null, p: p || "" };
  }

  async countryOf(title, year, kind) {
    const api = "https://www.wikidata.org/w/api.php?format=json&origin=*";
    const lang = /[\u0600-\u06FF]/.test(title) ? "ar" : "en";
    const found = await this.getJson(`${api}&action=wbsearchentities&type=item&limit=8&language=${lang}&uselang=${lang}&search=${encodeURIComponent(title)}`);
    if (!found) return undefined; // no answer: asked again next time
    const ids = (found.search || []).map((x) => x.id).filter((x) => /^Q\d+$/.test(x));
    if (!ids.length) return null;
    const o = await this.getJson(`${api}&action=wbgetentities&props=claims|labels|aliases&languages=ar|en&ids=${ids.join("|")}`);
    if (!o) return undefined;
    const SERIES = new Set(["Q5398426", "Q1259759", "Q526877", "Q581714", "Q117467246", "Q63952888", "Q3464665", "Q1366112"]);
    const FILM = new Set(["Q11424", "Q24869", "Q506240", "Q202866", "Q17123180", "Q20650540"]);
    const want = normTitle(title);
    const hits = ids.map((id) => (o.entities || {})[id]).filter((e) => {
      if (!e) return false;
      const types = ((e.claims || {}).P31 || []).map((c) => c.mainsnak?.datavalue?.value?.id);
      if (!types.some((t) => (kind === "series" ? SERIES : FILM).has(t))) return false;
      const names = [...Object.values(e.labels || {}).map((l) => l.value), ...Object.values(e.aliases || {}).flat().map((l) => l.value)];
      if (!names.some((n) => normTitle(n) === want)) return false;
      if (/^\d{4}$/.test(year)) {
        const d = ((((e.claims || {}).P580 || (e.claims || {}).P577 || [])[0] || {}).mainsnak?.datavalue?.value || {}).time || "";
        const y = +((d.match(/^\+?(\d{4})/) || [])[1] || 0);
        if (y && Math.abs(y - +year) > 1) return false;
      }
      return true;
    });
    const countries = [...new Set(hits.map((e) => (((e.claims || {}).P495 || [])[0] || {}).mainsnak?.datavalue?.value?.id).filter(Boolean))];
    if (countries.length !== 1) return null;
    const l = await this.getJson(`${api}&action=wbgetentities&props=labels&languages=en|ar&ids=${countries[0]}`);
    if (!l) return undefined;
    const labels = ((l.entities || {})[countries[0]] || {}).labels || {};
    return (labels.en && labels.en.value) || (labels.ar && labels.ar.value) || null;
  }

  /**
   * Arabic and Gulf series and films that IMDb barely knows: Arabic Wikipedia's articles about them,
   * with the poster from the article. [{ id, title, year, kind, poster }].
   */
  async arWiki(title) {
    try {
      const u = "https://ar.wikipedia.org/w/api.php?format=json&origin=*&action=query&generator=search&gsrlimit=8" +
        "&prop=pageimages|description&piprop=thumbnail&pithumbsize=600&gsrsearch=" + encodeURIComponent(title.trim());
      const o = await this.getJson(u);
      const pages = Object.values((o && o.query && o.query.pages) || {}).sort((a, b) => (a.index || 0) - (b.index || 0));
      return pages.map((p) => {
        const about = (p.title || "") + " " + (p.description || "");
        const kind = /مسلسل|برنامج تلفزيوني|سلسلة/.test(about) ? "series" : /فيلم/.test(about) ? "movie" : null;
        const poster = p.thumbnail && p.thumbnail.source;
        if (!kind || !poster) return null;
        const year = (about.match(/\b(19[5-9]\d|20\d\d)\b/) || [])[1] || "";
        const name = String(p.title || "").replace(/\s*\((?:مسلسل|فيلم)[^)]*\)\s*$/, "");
        return { id: "arwiki:" + p.pageid, title: name, year, kind, poster, about: String(p.description || "") };
      }).filter(Boolean);
    } catch {
      return [];
    }
  }

  /**
   * The AI's reading of a title typed in Arabic — the Arabic name Shahid, MBC or Netflix gives a dubbed or
   * subtitled work — as its original name(s): [{ title, year, kind }]. Remembered per title.
   */
  async aiNames(title) {
    if (!this.env.AI) return [];
    const key = normTitle(title);
    this.aiCache = this.aiCache || new Map();
    if (this.aiCache.has(key)) return this.aiCache.get(key);
    let out = [];
    try {
      const r = await Promise.race([
        this.env.AI.run("@cf/meta/llama-3.3-70b-instruct-fp8-fast", {
          max_tokens: 220,
          temperature: 0.1,
          messages: [
            {
              role: "system",
              content: "You identify films and TV series from the Arabic title used in the Arab world (Shahid, MBC, Netflix MENA, " +
                "dubbed Turkish/Korean/Indian series, Arabic translations of Hollywood titles, and original Arabic works). " +
                "Answer ONLY a JSON array of up to 3 likely matches, best first: " +
                '[{"title":"original title as on IMDb","year":2019,"type":"series"|"movie"}]. If unsure, give your best guesses; if none, [].',
            },
            { role: "user", content: title.trim() },
          ],
        }),
        new Promise((_, no) => setTimeout(() => no(new Error("slow")), 6000)),
      ]);
      const text = String((r && (r.response ?? r.result?.response)) || "");
      const m = text.match(/\[[\s\S]*\]/);
      out = (m ? JSON.parse(m[0]) : [])
        .filter((x) => x && typeof x.title === "string" && x.title.trim())
        .slice(0, 3)
        .map((x) => ({ title: x.title.trim(), year: /^\d{4}$/.test(String(x.year)) ? String(x.year) : "", kind: x.type === "series" ? "series" : "movie" }));
    } catch {
      out = [];
    }
    if (this.aiCache.size > 500) this.aiCache.clear();
    this.aiCache.set(key, out);
    return out;
  }

  /** The AI's names, each looked up on IMDb (picture and year), shown with the Arabic name the customer typed. */
  async aiTitles(title) {
    const names = await this.aiNames(title);
    const lists = await Promise.all(names.map((n) => this.imdb(n.title)));
    const out = [];
    names.forEach((n, i) => {
      const same = lists[i].filter((x) => x.kind === n.kind);
      const hit = same.find((x) => n.year && x.year === n.year) || same[0];
      if (hit) out.push({ ...hit, title: hit.title, original: hit.title });
    });
    return out;
  }

  /** IMDb suggestions; typed in Arabic: Wikidata (dubbed Turkish…) and Arabic Wikipedia (Arabic works) first. */
  async titles(title) {
    const ar = /[\u0600-\u06FF]/.test(title);
    const [wd, wiki, imdb, ai] = await Promise.all([
      ar ? this.arabic(title) : [], ar ? this.arWiki(title) : [], this.imdb(title), ar ? this.aiTitles(title) : [],
    ]);
    const out = [], ids = new Set(), names = new Set();
    for (const x of [...wd, ...wiki, ...ai, ...imdb]) {
      const n = normTitle(x.title) + ":" + x.kind;
      if (ids.has(x.id) || names.has(n)) continue;
      ids.add(x.id);
      names.add(n);
      out.push(x);
    }
    return out;
  }

  /**
   * A poster only for the one work of exactly this name and kind (and year, when known; an Arabic name always
   * needs its year). No AI reading and no "closest" pick: a wrong poster is worse than none.
   */
  async strictPoster(title, kind, year) {
    const ar = /[\u0600-\u06FF]/.test(title);
    const y = /^\d{4}$/.test(String(year || "")) ? +year : 0;
    if (ar && !y) return "";
    const [wd, wiki, imdb] = await Promise.all([ar ? this.arabic(title) : [], ar ? this.arWiki(title) : [], ar ? [] : this.imdb(title)]);
    const want = normTitle(title);
    const hits = [...wd, ...wiki, ...imdb].filter((x) => x.kind === kind && x.poster && normTitle(x.title) === want &&
      (y ? x.year && Math.abs(+x.year - y) <= 1 : true));
    return new Set(hits.map((x) => x.year)).size === 1 ? hits[0].poster : "";
  }

  async imdbPoster(title, kind, year) {
    const list = (await this.titles(title)).filter((x) => x.kind === kind);
    const pick = list.find((x) => year && x.year === year) || list[0];
    return pick ? pick.poster : "";
  }

  /** A request's picture through the panel, so the panel page can share it as a photo (IMDb and Apple only). */
  async poster(u) {
    const ok = POSTER_HOSTS.test(String(u || "")) && !/\s/.test(String(u));
    if (!ok) return fail(400, "url", "Not a poster");
    const r = await this.http(u, { headers: { "user-agent": "Mozilla/5.0 RAJA Panel" } });
    if (!r.ok) return fail(502, "poster", "ما قدرنا نجيب الصورة.");
    return new Response(r.body, {
      headers: { "content-type": r.headers.get("content-type") || "image/jpeg", "cache-control": "private, max-age=86400" },
    });
  }

  /** For the app's request screen: IMDb suggestions while the customer types (cached 1 day). */
  async lookup(url) {
    const q = str(url.searchParams.get("q"), 80);
    if (q.length < 2) return json({ ok: true, results: [] });
    const results = (await this.titles(q)).slice(0, 8);
    return json({ ok: true, results }, 200, { "cache-control": "public, max-age=86400" });
  }

  async applePoster(title, kind, year) {
    try {
      const media = kind === "series" ? "tvShow" : "movie";
      const entity = kind === "series" ? "tvSeason" : "movie";
      const o = await this.getJson(`https://itunes.apple.com/search?media=${media}&entity=${entity}&limit=10&term=${encodeURIComponent(title)}`);
      const list = (o && o.results) || [];
      const pick = list.find((x) => year && String(x.releaseDate || "").startsWith(year)) || list[0];
      const art = pick && (pick.artworkUrl100 || pick.artworkUrl60);
      return art ? String(art).replace(/\/\d+x\d+bb\./, "/600x600bb.") : "";
    } catch {
      return "";
    }
  }

  /** For the panel: requests of the same title on the same server shown once, with how many asked. */
  requestGroups() {
    const rows = this.db.all(
      `SELECT r.*, c.name AS customer_name, c.username AS customer_username FROM requests r
       LEFT JOIN customers c ON c.id = r.customer_id ORDER BY r.id DESC LIMIT 2000`);
    const map = new Map();
    for (const r of rows) {
      const key = r.server_id + ":" + r.norm + ":" + r.status;
      let g = map.get(key);
      if (!g) {
        g = {
          server_id: r.server_id, title: r.title, kind: r.kind, status: r.status, found: r.found, created: r.created,
          year: r.year || "", seasons: r.seasons || "", lang: r.lang || "", poster: r.poster || "", reason: r.reason || "",
          ids: [], customers: [], usernames: [],
        };
        map.set(key, g);
      }
      g.ids.push(r.id);
      g.customers.push(r.customer_name || r.customer_username || "؟");
      if (r.customer_username) g.usernames.push(r.customer_username);
      for (const k of ["year", "seasons", "lang", "poster"]) if (!g[k] && r[k]) g[k] = r[k];
      if (r.created < g.created) g.created = r.created;
    }
    const order = { new: 0, sent: 1, available: 2, rejected: 3 };
    const groups = [...map.values()].sort((a, b) => order[a.status] - order[b.status] || b.ids.length - a.ids.length || b.created - a.created);
    return { groups };
  }

  setRequests(b) {
    const status = str(b.status, 20);
    const ids = Array.isArray(b.ids) ? b.ids.map(Number).filter(Number.isInteger).slice(0, 500) : [];
    if (status === "delete") {
      for (const id of ids) this.db.all(`DELETE FROM requests WHERE id = ?`, id);
      return json({ ok: true });
    }
    if (!["new", "sent", "available", "rejected"].includes(status)) return fail(400, "status", "حالة غير صحيحة.");
    const now = Date.now();
    // Why it was turned down, for the customer (wrong picture, unclear name, not available…).
    const reason = status === "rejected" ? str(b.reason, 200) : "";
    for (const id of ids) this.db.all(`UPDATE requests SET status = ?, reason = ?, updated = ?, seen = 0 WHERE id = ?`, status, reason, now, id);
    return json({ ok: true });
  }

  /**
   * Searches each server's own film and series lists for the open requests (through one of its customers'
   * lines); a title found there becomes "available" and the customer's app says so. Every 3 hours, or now.
   * Returns how many requests were found.
   */
  /**
   * The newest films and series of each server (through one of its customers' own lines), with what the server
   * says about the newest few (wide picture, genre, year, rating, newest episode). Kept for the «جديد السيرفرات»
   * tab and its WhatsApp posters; done once an hour (the alarm) or when asked.
   */
  async freshTitles(force = false) {
    const kept = JSON.parse(this.meta("fresh") || "null");
    if (!force && kept && Date.now() - kept.at < 55 * 60_000) return kept;
    const out = { at: Date.now(), servers: [], missed: [] };
    for (const s of this.db.all(`SELECT * FROM servers ORDER BY name COLLATE NOCASE`)) {
      const line = this.db.one(
        `SELECT username, password FROM customers WHERE server_id = ? AND enabled = 1 ORDER BY last_login DESC, id DESC LIMIT 1`, s.id);
      const rep = JSON.parse(this.meta("rep:" + s.id) || "null");
      const fromApp = rep && Date.now() - rep.at < 48 * 3_600_000 && rep.items.length ? rep.items : null;
      if (!line) {
        if (fromApp) out.servers.push({ id: s.id, name: s.name, items: fromApp, app: true });
        else out.missed.push({ name: s.name, why: "ما فيه عميل مفعّل على هذا السيرفر نسحب بخطه." });
        continue;
      }
      let status = 0;
      const api = (action) => `${s.url}/player_api.php?username=${encodeURIComponent(line.username)}&password=${encodeURIComponent(line.password)}&action=${action}`;
      const get = async (action) => {
        const ctl = new AbortController();
        const t = setTimeout(() => ctl.abort(), 25_000);
        try {
          const r = await this.http(api(action), { signal: ctl.signal, headers: { "user-agent": "Mozilla/5.0 RAJA Panel" } });
          if (!r.ok) { status = status || r.status; return null; }
          return await r.json();
        } catch (e) { status = status || (e && e.name === "AbortError" ? -1 : -2); return null; } finally { clearTimeout(t); }
      };
      const cats = async (action) => Object.fromEntries((((await get(action)) || [])).map((c) => [String(c.category_id), String(c.category_name || "")]));
      const items = [];
      const [vod, ser, vc, sc] = await Promise.all([get("get_vod_streams"), get("get_series"), cats("get_vod_categories"), cats("get_series_categories")]);
      for (const m of Array.isArray(vod) ? vod : []) {
        const at = +m.added || 0;
        if (at) items.push({ k: "movie", id: String(m.stream_id), n: String(m.name || "").trim(), p: m.stream_icon || "", c: vc[String(m.category_id)] || "", at, r: m.rating && m.rating !== "0" ? String(m.rating) : "" });
      }
      for (const m of Array.isArray(ser) ? ser : []) {
        const at = +m.last_modified || 0;
        if (at) items.push({ k: "series", id: String(m.series_id), n: String(m.name || "").trim(), p: m.cover || "", c: sc[String(m.category_id)] || "", at, r: m.rating && m.rating !== "0" ? String(m.rating) : "", g: m.genre || "", y: String(m.releaseDate || m.release_date || "").slice(0, 4) });
      }
      const seen = new Set();
      const top = items.sort((a, b) => b.at - a.at).filter((x) => x.n && !seen.has(x.k + x.n.toLowerCase()) && seen.add(x.k + x.n.toLowerCase())).slice(0, 12);
      // The newest five: their wide picture and details (one small request each).
      await Promise.all(top.slice(0, 5).map(async (x) => {
        const info = await get(x.k === "movie" ? `get_vod_info&vod_id=${x.id}` : `get_series_info&series_id=${x.id}`);
        const i = (info && info.info) || {};
        const bd = Array.isArray(i.backdrop_path) ? i.backdrop_path[0] : "";
        if (bd) x.b = bd;
        if (i.genre) x.g = String(i.genre);
        const year = String(i.releasedate || i.release_date || i.releaseDate || "").slice(0, 4);
        if (/^\d{4}$/.test(year)) x.y = year;
        if (i.rating && i.rating !== "0") x.r = String(i.rating);
        if (x.k === "series" && info && info.episodes) {
          let best = null;
          for (const list of Object.values(info.episodes)) for (const e of list || []) {
            if (+e.added && e.episode_num != null && (!best || +e.added > +best.added)) best = e;
          }
          if (best) { x.se = +best.season || 0; x.ep = +best.episode_num || 0; }
        }
      }));
      for (const x of top) if (!/^\d{4}$/.test(x.y || "")) delete x.y;
      if (top.length) out.servers.push({ id: s.id, name: s.name, items: top });
      else if (fromApp) out.servers.push({ id: s.id, name: s.name, items: fromApp, app: true });
      else out.missed.push({ name: s.name, why:
        !Array.isArray(vod) && !Array.isArray(ser) ? (status === -1 ? "السيرفر تأخر في الرد (مكتبته كبيرة أو بطيء)." : status === -2 ? "السيرفر يحجب اللوحة. أول ما يفتح أي عميل عليه تطبيق RAJA TV، يرسل التطبيق آخر الإضافات ويطلع هنا." : "السيرفر رفض الطلب" + (status ? " (HTTP " + status + ")" : "") + ": ممكن خط العميل منتهي.")
        : "السيرفر ما يعطي تاريخ إضافة للأفلام والمسلسلات، فما نقدر نعرف الجديد." });
    }
    this.setMeta("fresh", JSON.stringify(out));
    return out;
  }

  /** A picture named in the kept «جديد السيرفرات» list (only those), for the posters drawn in the page. */
  async art(u) {
    const kept = JSON.parse(this.meta("fresh") || "null");
    let item = null;
    if (kept) for (const s of kept.servers) for (const x of s.items) if ((u && (x.p === u || x.b === u)) || u === "item:" + x.k + ":" + x.id) item = item || x;
    if (!item) return fail(404, "not_found", "Not a known picture");
    const own = this.coverOf(item.n, item.k);
    if (own) return own;
    const get = async (link) => {
      try {
        const r = await this.http(link, { headers: { "user-agent": "Mozilla/5.0 RAJA Panel" } });
        const type = r.headers.get("content-type") || "";
        return r.ok && !/text|json|html/i.test(type) ? r : null;
      } catch { return null; }
    };
    // The server's picture; when it cannot be had (a server that refuses Cloudflare, a dead link), a poster of
    // the same work from IMDb or Wikipedia (by its exact name).
    let r = u && !u.startsWith("item:") ? await get(u) : null;
    if (!r) {
      const w = await this.workInfo(item.n, item.y || "", item.k === "series" ? "series" : "movie").catch(() => null);
      if (w && w.p) r = await get(w.p);
    }
    if (!r) return fail(502, "art", "ما قدرنا نجيب الصورة.");
    return new Response(r.body, { headers: { "content-type": r.headers.get("content-type") || "image/jpeg", "cache-control": "private, max-age=86400" } });
  }

  async checkLibraries(force = false) {
    const servers = this.db.all(
      `SELECT DISTINCT s.* FROM servers s JOIN requests r ON r.server_id = s.id WHERE r.status IN ('new','sent')`);
    let found = 0;
    for (const s of servers) {
      if (!force && Date.now() - s.library_at < 3 * 3600_000) continue;
      const line = this.db.one(
        `SELECT username, password FROM customers WHERE server_id = ? AND enabled = 1 ORDER BY last_login DESC, id DESC LIMIT 1`, s.id);
      if (!line) continue;
      const open = this.db.all(`SELECT * FROM requests WHERE server_id = ? AND status IN ('new','sent')`, s.id);
      for (const kind of ["movie", "series"]) {
        const want = open.filter((r) => r.kind === kind && r.norm.length >= 2 && !r.found);
        if (!want.length) continue;
        const action = kind === "series" ? "get_series" : "get_vod_streams";
        const url = `${s.url}/player_api.php?username=${encodeURIComponent(line.username)}&password=${encodeURIComponent(line.password)}&action=${action}`;
        try {
          await this.scanNames(url, (name) => {
            const n = normTitle(name);
            for (const r of want) {
              if (!r.found && n.includes(r.norm)) r.found = name.slice(0, 120);
            }
          });
        } catch {}
        const now = Date.now();
        for (const r of want) {
          if (!r.found) continue;
          this.db.all(`UPDATE requests SET status = 'available', found = ?, updated = ?, seen = 0 WHERE id = ?`, r.found, now, r.id);
          found++;
        }
      }
      this.db.all(`UPDATE servers SET library_at = ? WHERE id = ?`, Date.now(), s.id);
    }
    return found;
  }

  /** Reads a (possibly huge) Xtream list as it arrives and hands each "name" to [onName], without keeping it. */
  async scanNames(url, onName) {
    const ctl = new AbortController();
    const t = setTimeout(() => ctl.abort(), 25000);
    try {
      const r = await this.http(url, { signal: ctl.signal, headers: { "user-agent": "RAJA Panel" } });
      if (!r.ok || !r.body) return;
      const reader = r.body.getReader();
      const dec = new TextDecoder();
      const re = /"name"\s*:\s*"((?:[^"\\]|\\.)*)"/g;
      let buf = "";
      for (;;) {
        const { done, value } = await reader.read();
        buf += done ? dec.decode() : dec.decode(value, { stream: true });
        re.lastIndex = 0;
        let m, end = 0;
        while ((m = re.exec(buf))) {
          let name = m[1];
          try { name = JSON.parse('"' + m[1] + '"'); } catch {}
          onName(name);
          end = re.lastIndex;
        }
        buf = buf.slice(Math.max(end, buf.length - 400));
        if (done) break;
      }
    } finally {
      clearTimeout(t);
    }
  }

  data() {
    const servers = this.db.all(
      `SELECT s.id, s.name, s.url, s.whatsapp, COUNT(c.id) AS count FROM servers s LEFT JOIN customers c ON c.server_id = s.id
       GROUP BY s.id ORDER BY s.name COLLATE NOCASE`);
    const customers = this.db.all(
      `SELECT id, server_id, username, password, name, note, enabled, expires, created, last_login, logins,
       server_exp, server_status, server_created, max_cons, active_cons, trial, checked_at, link_id, ref_code, referred_by, balance FROM customers ORDER BY id DESC`);
    const referrals = this.db.all(
      `SELECT r.*, a.username AS referrer, a.name AS referrer_name, b.username AS invited, b.name AS invited_name
       FROM referrals r LEFT JOIN customers a ON a.id = r.referrer_id LEFT JOIN customers b ON b.id = r.new_id
       ORDER BY r.status = 'pending' DESC, r.id DESC LIMIT 200`);
    const ref_pct = Number(this.meta("ref_pct") || 25);
    const devices = this.db.all(
      `SELECT customer_id, device, model, app, kind, first_seen, last_seen, watching, height, kbps, buffer_s, stalls, stall_s, dropped, minutes
       FROM devices ORDER BY last_seen DESC`).map((d) => ({ ...d, quality: PanelApp.quality(d) }));
    const code = this.meta("downloader_code");
    const open = this.db.one(`SELECT COUNT(DISTINCT server_id || ':' || norm) AS n FROM requests WHERE status = 'new'`).n;
    const prices = Object.assign({ year: 150, half: 100, quarter: 65, offer: "", offerYear: 120, offerHalf: 80, offerQuarter: 50 }, JSON.parse(this.meta("prices") || "{}"));
    return { servers, customers, devices, requests_new: open, today: today(), download: DOWNLOAD_URL, downloader_code: code == null ? DOWNLOADER_CODE : code, prices, referrals, ref_pct,
      crashes: JSON.parse(this.meta("crashes") || "[]") };
  }

  serverByUrl(url) {
    return this.db.one(`SELECT * FROM servers WHERE url = ?`, url);
  }

  createServer(url, name) {
    return this.db.one(`INSERT INTO servers(name, url, created) VALUES(?, ?, ?) RETURNING *`,
      name || new URL(url).hostname, url, Date.now());
  }

  saveServer(id, b) {
    const url = normalizeServer(b.url);
    const name = str(b.name, 80);
    if (!url) return fail(400, "url", "رابط السيرفر غير صحيح. مثال: http://server.com:8080");
    const other = this.serverByUrl(url);
    if (other && other.id !== id) return fail(409, "exists", `هذا الرابط موجود باسم «${other.name}».`);
    const wa = normPhone(b.whatsapp);
    if (str(b.whatsapp, 40) && !wa) return fail(400, "whatsapp", "رقم واتساب غير صحيح. مثال: 0551234567 أو 9665…");
    if (id == null) {
      const created = this.createServer(url, name);
      if (wa) this.db.all(`UPDATE servers SET whatsapp = ? WHERE id = ?`, wa, created.id);
      return json({ ok: true, server: { ...created, whatsapp: wa } });
    }
    const s = this.db.one(`UPDATE servers SET name = ?, url = ?, whatsapp = ? WHERE id = ? RETURNING *`,
      name || new URL(url).hostname, url, wa, id);
    return s ? json({ ok: true, server: s }) : fail(404, "not_found", "السيرفر غير موجود.");
  }

  deleteServer(id) {
    const n = this.db.one(`SELECT COUNT(*) AS n FROM customers WHERE server_id = ?`, id).n;
    if (n > 0) return fail(409, "busy", `في السيرفر ${n} عميل. انقلهم أو احذفهم أولاً.`);
    this.db.all(`DELETE FROM servers WHERE id = ?`, id);
    return json({ ok: true });
  }

  saveCustomer(id, b) {
    const serverId = Number(b.server_id);
    const username = str(b.username, 120);
    const password = str(b.password, 120);
    const name = str(b.name, 80);
    const note = str(b.note, 300);
    const expires = str(b.expires, 10);
    const enabled = b.enabled === false || b.enabled === 0 ? 0 : 1;
    if (!this.db.one(`SELECT id FROM servers WHERE id = ?`, serverId)) return fail(400, "server", "اختر السيرفر.");
    if (!username || !password) return fail(400, "missing", "اكتب اسم المستخدم وكلمة المرور.");
    if (/\s/.test(username) || /\s/.test(password)) return fail(400, "space", "اسم المستخدم وكلمة المرور بدون مسافات.");
    if (!validDate(expires)) return fail(400, "date", "تاريخ الانتهاء غير صحيح.");
    const dup = this.db.one(`SELECT id FROM customers WHERE server_id = ? AND username = ?`, serverId, username);
    if (dup && dup.id !== id) return fail(409, "exists", "هذا المستخدم موجود في نفس السيرفر.");
    if (id == null) {
      // The invite code of whoever brought this customer (optional): checked before anything is added.
      const code = str(b.ref, 12).toUpperCase();
      const by = code ? this.db.one(`SELECT * FROM customers WHERE ref_code = ?`, code) : null;
      if (code && !by) return fail(400, "ref", "كود الإحالة غير صحيح.");
      if (by && by.username === username) return fail(400, "ref", "العميل ما يقدر يستخدم كوده لنفسه.");
      const c = this.db.one(
        `INSERT INTO customers(server_id, username, password, name, note, enabled, expires, created, ref_code, referred_by)
         VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING *`,
        serverId, username, password, name, note, enabled, expires, Date.now(), refCode(this.db), by ? by.id : null);
      if (by) {
        // The reward is a share of what the new customer took: of its days (free time) and of what they paid (balance).
        const pct = Number(this.meta("ref_pct") || 25) / 100;
        const paid = Math.max(0, Math.min(100000, Math.round(+b.paid || 0)));
        this.db.all(`INSERT INTO referrals(referrer_id, new_id, days, amount, at) VALUES(?, ?, ?, ?, ?)`,
          by.id, c.id, Math.round(daysLeft(expires) * pct), Math.round(paid * pct), Date.now());
      }
      return json({ ok: true, customer: c });
    }
    const c = this.db.one(
      `UPDATE customers SET server_id = ?, username = ?, password = ?, name = ?, note = ?, enabled = ?, expires = ?
       WHERE id = ? RETURNING *`,
      serverId, username, password, name, note, enabled, expires, id);
    return c ? json({ ok: true, customer: c }) : fail(404, "not_found", "العميل غير موجود.");
  }

  /**
   * Gives a waiting referral reward: "days" adds its free days to the inviter's expiry in the panel (from today
   * if already ended), "credit" adds its amount to the inviter's balance, "reject" drops it. Each reward once.
   */
  reward(id, as) {
    const r = this.db.one(`SELECT * FROM referrals WHERE id = ?`, id);
    if (!r) return fail(404, "not_found", "المكافأة غير موجودة.");
    if (r.status !== "pending") return fail(409, "done", "هذي المكافأة انعطت قبل.");
    if (!["days", "credit", "reject"].includes(as)) return fail(400, "as", "اختر أيام أو رصيد.");
    const c = this.db.one(`SELECT * FROM customers WHERE id = ?`, r.referrer_id);
    if (!c && as !== "reject") return fail(404, "not_found", "صاحب الكود محذوف.");
    if (as === "days") {
      if (r.days < 1) return fail(400, "days", "ما فيه أيام لهذي الإحالة (العميل الجديد بدون تاريخ انتهاء).");
      const from = c.expires && c.expires > today() ? c.expires : today();
      const next = new Date(Date.parse(from + "T00:00:00Z") + r.days * 86_400_000).toISOString().slice(0, 10);
      this.db.all(`UPDATE customers SET expires = ? WHERE id = ?`, next, c.id);
    }
    if (as === "credit") {
      if (r.amount < 1) return fail(400, "amount", "ما فيه مبلغ لهذي الإحالة (ما انكتب كم دفع العميل الجديد).");
      this.db.all(`UPDATE customers SET balance = balance + ? WHERE id = ?`, r.amount, c.id);
    }
    this.db.all(`UPDATE referrals SET status = ?, done_at = ? WHERE id = ?`, as, Date.now(), id);
    return json({ ok: true });
  }

  /** Links two lines of the same customer (both ways); [other] null unlinks. */
  linkLines(id, other) {
    const c = this.db.one(`SELECT * FROM customers WHERE id = ?`, id);
    if (!c) return fail(404, "not_found", "العميل غير موجود.");
    // Whatever either was linked to before is let go.
    this.db.all(`UPDATE customers SET link_id = NULL WHERE id = ? OR link_id = ?`, id, id);
    if (other == null || other === "") return json({ ok: true });
    const o = this.db.one(`SELECT * FROM customers WHERE id = ?`, Number(other));
    if (!o) return fail(404, "not_found", "الخط الثاني غير موجود.");
    if (o.id === id) return fail(400, "same", "اختر خط ثاني غير هذا.");
    this.db.all(`UPDATE customers SET link_id = NULL WHERE id = ? OR link_id = ?`, o.id, o.id);
    this.db.all(`UPDATE customers SET link_id = ? WHERE id = ?`, o.id, id);
    this.db.all(`UPDATE customers SET link_id = ? WHERE id = ?`, id, o.id);
    return json({ ok: true });
  }

  /** Many customers at once: one per line, a full link or "user pass [name]" (with a chosen server). */
/**
   * Moves a panel: signs in to the old panel with its admin password (typed by the owner here, never kept),
   * reads its servers, customers and their links, and adds what is missing here. Nothing here is removed or
   * overwritten; running it twice adds nothing twice. Customers keep their usernames and passwords, so
   * their TVs sign in on this panel without doing anything.
   */
  async copyFrom(b) {
    let from;
    try {
      from = new URL(str(b.url, 300) || OLD_PANEL);
    } catch {
      return fail(400, "url", "رابط اللوحة القديمة غير صحيح.");
    }
    if (from.protocol !== "https:") return fail(400, "url", "رابط اللوحة القديمة لازم يبدأ بـ https://");
    const base = from.origin;
    const pw = str(b.password, 200);
    if (!pw) return fail(400, "password", "اكتب كلمة سر أدمن اللوحة القديمة.");
    let login;
    try {
      login = await this.http(base + "/admin/api/login", {
        method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ password: pw }),
      });
    } catch {
      return fail(502, "unreachable", "ما قدرنا نوصل للوحة القديمة.");
    }
    if (login.status === 401) return fail(401, "wrong", "كلمة سر اللوحة القديمة غير صحيحة.");
    if (login.status === 429) return fail(429, "too_many", "اللوحة القديمة قفلت المحاولات 10 دقائق. جرّب بعدها.");
    const cookie = (login.headers.get("set-cookie") || "").split(";")[0];
    if (!login.ok || !cookie) return fail(502, "login", `اللوحة القديمة ما قبلت الدخول (HTTP ${login.status}).`);
    let old;
    try {
      const r = await this.http(base + "/admin/api/data", { headers: { cookie } });
      old = await r.json();
      if (!r.ok || !old || !Array.isArray(old.customers) || !Array.isArray(old.servers)) throw new Error("bad");
    } catch {
      return fail(502, "data", "اللوحة القديمة ما أعطت بياناتها.");
    } finally {
      this.http(base + "/admin/api/logout", { method: "POST", headers: { cookie } }).catch(() => {});
    }

    const serverIds = new Map(); // old id -> id here
    let newServers = 0;
    for (const sv of old.servers) {
      const url = normalizeServer(sv.url);
      if (!url) continue;
      let here = this.serverByUrl(url);
      if (!here) {
        here = this.createServer(url, str(sv.name, 80));
        newServers++;
      }
      const wa = normPhone(sv.whatsapp);
      if (wa && !here.whatsapp) this.db.all(`UPDATE servers SET whatsapp = ? WHERE id = ?`, wa, here.id);
      serverIds.set(sv.id, here.id);
    }

    const customerIds = new Map(); // old id -> id here
    let added = 0, kept = 0;
    // Oldest first, so the list keeps its order.
    for (const c of [...old.customers].sort((x, y) => x.id - y.id)) {
      const sid = serverIds.get(c.server_id);
      const username = str(c.username, 120), password = str(c.password, 120);
      if (!sid || !username || !password) continue;
      const have = this.db.one(`SELECT id FROM customers WHERE server_id = ? AND username = ?`, sid, username);
      if (have) {
        customerIds.set(c.id, have.id);
        kept++;
        continue;
      }
      const row = this.db.one(
        `INSERT INTO customers(server_id, username, password, name, note, enabled, expires, created, last_login, logins,
           server_exp, server_status, server_created, max_cons, active_cons, trial, checked_at)
         VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id`,
        sid, username, password, str(c.name, 120), str(c.note, 500), c.enabled ? 1 : 0, str(c.expires, 10),
        c.created ?? Date.now(), c.last_login ?? null, +c.logins || 0, str(c.server_exp, 20), str(c.server_status, 40),
        str(c.server_created, 20), c.max_cons ?? null, c.active_cons ?? null, c.trial ? 1 : 0, +c.checked_at || 0);
      customerIds.set(c.id, row.id);
      added++;
    }
    // A customer's second line (commentary), once both are here.
    let links = 0;
    for (const c of old.customers) {
      if (!c.link_id) continue;
      const a = customerIds.get(c.id), l = customerIds.get(c.link_id);
      if (!a || !l) continue;
      const cur = this.db.one(`SELECT link_id FROM customers WHERE id = ?`, a);
      if (cur && !cur.link_id) {
        this.db.all(`UPDATE customers SET link_id = ? WHERE id = ?`, l, a);
        links++;
      }
    }
    const code = str(old.downloader_code, 20);
    if (code && /^\d{3,12}$/.test(code) && this.meta("downloader_code") == null) this.setMeta("downloader_code", code);
    return json({ ok: true, from: base, servers: old.servers.length, newServers, customers: old.customers.length, added, kept, links });
  }

  importLines(b) {
    const text = typeof b.text === "string" ? b.text.slice(0, 500000) : "";
    const fallback = b.server_id ? this.db.one(`SELECT * FROM servers WHERE id = ?`, Number(b.server_id)) : null;
    const expires = str(b.expires, 10);
    if (!validDate(expires)) return fail(400, "date", "تاريخ الانتهاء غير صحيح.");
    let added = 0, updated = 0, newServers = 0;
    const errors = [];
    const lines = text.split(/\r?\n/).map((l) => l.trim()).filter((l) => l && !l.startsWith("#"));
    if (lines.length > 5000) return fail(400, "too_many", "أكثر من 5000 سطر. قسّمها على دفعات.");
    for (const line of lines) {
      let item = parseLink(line), server = null;
      if (item) {
        server = this.serverByUrl(item.server);
        if (!server) {
          server = this.createServer(item.server, "");
          newServers++;
        }
      } else {
        item = parsePair(line);
        if (!item) {
          errors.push({ line, reason: "ما فهمت السطر" });
          continue;
        }
        if (!fallback) {
          errors.push({ line, reason: "اختر السيرفر لهذه الأسطر (ما فيها رابط)" });
          continue;
        }
        server = fallback;
      }
      const name = item.rest.slice(0, 80);
      const old = this.db.one(`SELECT id FROM customers WHERE server_id = ? AND username = ?`, server.id, item.username);
      if (old) {
        this.db.all(
          `UPDATE customers SET password = ?, name = CASE WHEN ? <> '' THEN ? ELSE name END,
           expires = CASE WHEN ? <> '' THEN ? ELSE expires END WHERE id = ?`,
          item.password, name, name, expires, expires, old.id);
        updated++;
      } else {
        this.db.all(
          `INSERT INTO customers(server_id, username, password, name, expires, created) VALUES(?, ?, ?, ?, ?, ?)`,
          server.id, item.username, item.password, name, expires, Date.now());
        added++;
      }
    }
    return json({ ok: true, added, updated, newServers, errors: errors.slice(0, 50), errorCount: errors.length });
  }
}

