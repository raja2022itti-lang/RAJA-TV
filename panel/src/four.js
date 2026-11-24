import { SharedFeed } from "./shared-feed.js";
// A slot contains an operator-owned MPEG-TS feed. Its source never leaves the panel.
const headers = { "cache-control": "no-store" };
const reply = (body, status = 200) => Response.json(body, { status, headers });
function config(app) {
  return JSON.parse(app.meta("four-match") || '{"league":"","table":"","news":"","slots":[{},{},{},{}]}');
}
export async function editFour(app, request, method) {
  const cfg = config(app);
  if (method === "GET") return reply({ ...cfg, slots: cfg.slots.map(s => ({ label: s.label || "", active: !!s.url })) });
  if (method !== "POST") return reply({}, 405);
  const b = await app.body(request);
  if (!Array.isArray(b.slots) || b.slots.length !== 4) return reply({}, 400);
  const slots = [];
  for (const [i, s] of b.slots.entries()) {
    if (!s || typeof s !== "object") return reply({}, 400);
    const old = cfg.slots[i];
    const url = s.clear ? "" : String(s.url || old.url || "").trim();
    if (url) {
      let u;
      try { u = new URL(url); } catch { return reply({}, 400); }
      if (u.protocol !== "https:" || u.username || u.password) return reply({}, 400);
    }
    slots.push({ label: String(s.label || "").slice(0, 80), url, rev: old.url === url ? old.rev : crypto.randomUUID() });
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
