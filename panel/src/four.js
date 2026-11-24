import { SharedFeed } from "./shared-feed.js";
// A slot contains an operator-owned MPEG-TS feed. Its source never leaves the panel.
const headers = { "cache-control": "no-store" };
const reply = (body, status = 200) => Response.json(body, { status, headers });
function config(app) {
  return JSON.parse(app.meta("four-match") || '{"league":"","table":"","news":"","slots":[{},{},{},{}]}');
}
function accountFor(input, saved) {
  if (!input?.server && !input?.user && !input?.pass) return saved;
  const base = new URL(String(input.server).trim());
  if (base.protocol !== "https:" || base.search || base.hash || base.username || base.password || !input.user || !input.pass) throw Error();
  return {server: base.href.replace(/\/+$/, ""), user: String(input.user), pass: String(input.pass)};
}
async function channelList(app, b, cfg) {
  try {
    if (!Number.isInteger(b.slot) || !cfg.slots[b.slot]) return reply({}, 400);
    const a = accountFor(b.account, cfg.slots[b.slot].account);
    if (!a) return reply({}, 400);
    const params = new URLSearchParams({username:a.user, password:a.pass, action:"get_live_streams"});
    const rows = JSON.parse(await app.fetchLine(a.server + "/player_api.php?" + params));
    if (!Array.isArray(rows)) return reply({}, 502);
    return reply({channels: rows.filter(r => r && /^\d+$/.test(String(r.stream_id))).map(r => ({id:String(r.stream_id), name:String(r.name || r.stream_id)}))});
  } catch { return reply({}, 400); }
}
export async function editFour(app, request, method) {
  const cfg = config(app);
  if (method === "GET") return reply({ ...cfg, slots: cfg.slots.map(s => ({ label: s.label || "", active: !!s.url, savedAccount: !!s.account, channelName: s.channelName || "" })) });
  if (method !== "POST") return reply({}, 405);
  const b = await app.body(request);
  if (b.action === "channels") return channelList(app, b, cfg);
  if (!Array.isArray(b.slots) || b.slots.length !== 4) return reply({}, 400);
  const slots = [];
  for (const [i, s] of b.slots.entries()) {
    if (!s || typeof s !== "object") return reply({}, 400);
    const old = cfg.slots[i];
    let account = old.account, channelName = old.channelName;
    let url = s.clear ? "" : String(s.url || old.url || "").trim();
    if (s.clear || s.url) { account = undefined; channelName = ""; }
    else if (s.channelId) {
      try {
        account = accountFor(s.account, old.account);
        if (!account || !/^\d+$/.test(s.channelId)) return reply({}, 400);
        url = account.server + "/live/" + encodeURIComponent(account.user) + "/" + encodeURIComponent(account.pass) + "/" + s.channelId + ".ts";
        channelName = String(s.channelName || "").slice(0, 150);
      } catch { return reply({}, 400); }
    }
    if (url) {
      let u;
      try { u = new URL(url); } catch { return reply({}, 400); }
      if (u.protocol !== "https:" || u.username || u.password) return reply({}, 400);
    }
    slots.push({ label: String(s.label || "").slice(0, 80), url, account, channelName, rev: old.url === url ? old.rev : crypto.randomUUID() });
  }
  app.setMeta("four-match", JSON.stringify({ league: String(b.league || "").slice(0,100), table: String(b.table || "").slice(0,600), news: String(b.news || "").slice(0,400), slots }));
  for (const [i, slot] of slots.entries()) {
    if (cfg.slots[i].url !== slot.url) app.fourFeeds?.get(i)?.stop();
  }
  return reply({ ok: true });
}
function usable(c, today) { return c && c.enabled && (!c.expires || c.expires >= today); }
export async function fourGuide(app, request, today) {
  const key = "four:" + (request.headers.get("cf-connecting-ip") || "local");
  if (app.limited(key, 12)) return reply({}, 429);
  const c = app.customerFor(await app.body(request));
  if (!usable(c, today)) { app.failed(key); return reply({}, 403); }
  const cfg = config(app);
  app.db.all("DELETE FROM four_tickets WHERE expires < ?", Date.now());
  let row = app.db.one("SELECT token FROM four_tickets WHERE customer_id=? AND expires>?", c.id, Date.now()+60000);
  if (!row) {
    row = { token: crypto.randomUUID() };
    app.db.all("INSERT INTO four_tickets(token,customer_id,expires) VALUES(?,?,?)",row.token,c.id,Date.now()+600000);
  }
  return reply({ ok:true, league:cfg.league, table:cfg.table, news:cfg.news, slots:cfg.slots.map((s,i)=>({ label:s.label || "", rev:s.rev || "", path:s.url ? "/api/four/media/"+i+"/"+row.token+".ts" : "" })) });
}
export async function fourMedia(app, index, token, today) {
  const c = app.db.one("SELECT c.* FROM four_tickets t JOIN customers c ON c.id=t.customer_id WHERE t.token=? AND t.expires>?",token,Date.now());
  if (!usable(c,today)) return reply({},403);
  const slot=config(app).slots[index];
  if (!slot?.url) return reply({},404);
  const feeds = app.fourFeeds ??= new Map();
  let feed = feeds.get(index);
  if (!feed || feed.url !== slot.url) {
    feed?.stop();
    feed = new SharedFeed(slot.url, finished => {
      if (feeds.get(index) === finished) feeds.delete(index);
    });
    feeds.set(index, feed);
  }
  return feed.subscribe();
}
