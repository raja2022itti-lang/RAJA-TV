import { MatchHls } from "./match-hls.js";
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
function selectedAccount(app, b, cfg) {
  const id = b.registeredId ?? cfg.registeredId;
  if (!id) return accountFor(b.account, cfg.account || cfg.slots[b.slot]?.account);
  const row = app.db.one("SELECT s.url AS server,c.username AS user,c.password AS pass FROM customers c JOIN servers s ON s.id=c.server_id WHERE c.id=? AND c.enabled=1 AND (c.expires='' OR c.expires>=?)", Number(id), new Date().toISOString().slice(0,10));
  if (!row) throw Error();
  return accountFor(row);
}
async function channelList(app, b, cfg) {
  try {
    const a = selectedAccount(app,b,cfg);
    if (!a) return reply({}, 400);
    const params = new URLSearchParams({username:a.user, password:a.pass, action:"get_live_streams"});
    const rows = JSON.parse(await app.fetchLine(a.server + "/player_api.php?" + params));
    if (!Array.isArray(rows)) return reply({}, 502);
    return reply({channels: rows.filter(r => r && /^\d+$/.test(String(r.stream_id))).map(r => ({id:String(r.stream_id), name:String(r.name || r.stream_id)}))});
  } catch { return reply({}, 400); }
}
function studioAction(app, b, cfg) {
  const previews = app.fourPreviews ??= new Map();
  for (const [key, p] of previews) if (p.expires <= Date.now()) previews.delete(key);
  if (b.action === "studio-preview") {
    try {
      let source = String(b.url || "").trim();
      if (!source) {
        const account = selectedAccount(app,b,cfg);
        if (!account || !/^\d+$/.test(String(b.channelId))) return reply({},400);
        source = account.server + "/live/" + encodeURIComponent(account.user) + "/" + encodeURIComponent(account.pass) + "/" + b.channelId + ".m3u8";
      }
      const u = new URL(source);
      if (u.protocol !== "https:" || u.username || u.password || !/\.m3u8$/i.test(u.pathname)) return reply({},400);
      const id = crypto.randomUUID();
      if (previews.size >= 2) previews.delete(previews.keys().next().value);
      previews.set(id,{source, label:String(b.label || "بث مباشر").slice(0,80), relay:new MatchHls(source), expires:Date.now()+10*60_000});
      return reply({id,path:"/admin/api/four?preview="+id+"&part=index.m3u8"});
    } catch { return reply({},400); }
  }
  const preview=previews.get(b.id);
  if (!preview) return reply({},410);
  if (b.action === "studio-close") { previews.delete(b.id); return reply({ok:true}); }
  if (!Number.isInteger(b.slot) || !cfg.slots[b.slot]) return reply({},400);
  if ((cfg.updated || "") !== b.updated) return reply({},409);
  const old=cfg.slots[b.slot];
  const slot={url:preview.source, label:preview.label, channelName:preview.label,hls:true,rev:old.url===preview.source ? old.rev : crypto.randomUUID()};
  cfg.slots[b.slot]=slot;
  cfg.updated=crypto.randomUUID();
  app.setMeta("four-match",JSON.stringify(cfg));
  return reply({ok:true,updated:cfg.updated,label:slot.label});
}

export async function editFour(app, request, method) {
  const cfg = config(app);
  if (method === "GET" && request.url) {
    const params = new URL(request.url).searchParams;
    if (params.has("preview")) {
      const id = params.get("preview");
      const preview = app.fourPreviews?.get(id);
      if (!preview || preview.expires <= Date.now()) return reply({},410);
      const part = /^(index\.m3u8|([0-9a-f-]{36})\.(?:bin|m3u8))$/.exec(params.get("part") || "");
      if (!part) return reply({},404);
      return preview.relay.serve(part[2] || "", "/admin/api/four?preview="+id+"&part=",request.headers.get("range"));
    }
  }
  if (method === "GET") return reply({ registeredId:cfg.registeredId || "", registered:app.db.all("SELECT c.id,c.username,s.name AS serverName, CASE WHEN lower(s.url) LIKE 'https://%' THEN 1 ELSE 0 END AS secure FROM customers c JOIN servers s ON s.id=c.server_id WHERE c.enabled=1 AND (c.expires='' OR c.expires>=?) ORDER BY c.username,s.name",new Date().toISOString().slice(0,10)), league:cfg.league, table:cfg.table, news:cfg.news, updated:cfg.updated || "", savedAccount:!!cfg.account, slots: cfg.slots.map(s => ({ label: s.label || "", active: !!s.url, savedAccount: !!s.account, channelName: s.channelName || "" })) });
  if (method !== "POST") return reply({}, 405);
  const b = await app.body(request);
  if (["studio-preview","studio-take","studio-close"].includes(b.action)) return studioAction(app,b,config(app));
  if (b.action === "resolve") {
    const user = String(b.username || "").trim(), pass = String(b.password || "");
    if (!user || !pass || user.length > 120 || pass.length > 120) return reply({},400);
    const matches = app.db.all("SELECT c.id,c.username,s.name AS serverName,CASE WHEN lower(s.url) LIKE 'https://%' THEN 1 ELSE 0 END AS secure FROM customers c JOIN servers s ON s.id=c.server_id WHERE c.username=? AND c.password=? AND c.enabled=1 AND (c.expires='' OR c.expires>=?) ORDER BY s.name,c.id",user,pass,new Date().toISOString().slice(0,10));
    return reply({matches});
  }
  if (b.action === "channels") return channelList(app, b, cfg);
  if (!Array.isArray(b.slots) || b.slots.length !== 4) return reply({}, 400);
  const current = config(app);
  if (b.updated !== undefined && b.updated !== (current.updated || "")) return reply({}, 409);
  let shared;
  try { shared = selectedAccount(app,b,current); } catch { return reply({}, 400); }
  const slots = [];
  for (const [i, s] of b.slots.entries()) {
    if (!s || typeof s !== "object") return reply({}, 400);
    const old = current.slots[i];
    let account = old.account, channelName = old.channelName;
    let hls = old.hls;
    let url = s.clear ? "" : String(s.url || old.url || "").trim();
    if (s.clear || s.url) { account = undefined; channelName = ""; }
    else if (s.channelId) {
      try {
        account = accountFor(s.account, shared || old.account);
        if (!account || !/^\d+$/.test(s.channelId)) return reply({}, 400);
        url = account.server + "/live/" + encodeURIComponent(account.user) + "/" + encodeURIComponent(account.pass) + "/" + s.channelId + ".ts";
        channelName = String(s.channelName || "").slice(0, 150);
      } catch { return reply({}, 400); }
    }
    if (s.channelId && !s.url && !s.clear && s.format === "hls") url = url.replace(/\.ts$/, ".m3u8");
    if (s.clear || s.url || s.channelId) hls = !!url && /\.m3u8(?:[?#]|$)/i.test(url);
    if (url) {
      let u;
      try { u = new URL(url); } catch { return reply({}, 400); }
      if (u.protocol !== "https:" || u.username || u.password) return reply({}, 400);
    }
    slots.push({ label: String(s.label || "").slice(0, 80), url, hls, account: shared && account === shared ? undefined : account, channelName, rev: old.url === url ? old.rev : crypto.randomUUID() });
  }
  app.setMeta("four-match", JSON.stringify({ registeredId:b.registeredId ?? current.registeredId, account: (b.registeredId ?? current.registeredId) ? undefined : shared, updated: crypto.randomUUID(), league: String(b.league || "").slice(0,100), table: String(b.table || "").slice(0,600), news: String(b.news || "").slice(0,400), slots }));
  for (const [i, slot] of slots.entries()) {
    if (!slot.url) for (const [key, feed] of app.fourFeeds || []) {
      if (key.startsWith(i + "/")) feed.stop();
    }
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
  let row = app.db.one("SELECT token FROM four_tickets WHERE customer_id=? AND expires>?", c.id, Date.now());
  if (!row) {
    row = { token: crypto.randomUUID() };
    app.db.all("INSERT INTO four_tickets(token,customer_id,expires) VALUES(?,?,?)",row.token,c.id,Date.now()+600000);
  }
  if (row) app.db.all("UPDATE four_tickets SET expires=? WHERE token=?",Date.now()+600000,row.token);
  return reply({ ok:true, league:cfg.league, table:cfg.table, news:cfg.news, slots:cfg.slots.map((s,i)=>({ label:s.label || "", rev:s.rev || "", path:s.url ? "/api/four/media/"+i+"/"+row.token+(s.hls ? ".m3u8?rev="+s.rev : ".ts") : "" })) });
}
export async function fourMedia(app, index, token, today, format="ts", id="", range=null, revision="") {
  const c = app.db.one("SELECT c.* FROM four_tickets t JOIN customers c ON c.id=t.customer_id WHERE t.token=? AND t.expires>?",token,Date.now());
  if (!usable(c,today)) return reply({},403);
  const slot=config(app).slots[index];
  if (!slot?.url) return reply({},404);
  if (format !== "ts") {
    const relays = app.matchHls ??= new Map();
    let state = relays.get(index);
    if (!state || state.rev !== slot.rev) {
      state = {rev:slot.rev, current:slot.hls ? new MatchHls(slot.url) : null, previous:state?.current, previousRev:state?.rev};
      relays.set(index,state);
    }
    const rev = revision || slot.rev;
    const relay = rev === state.rev ? state.current : rev === state.previousRev ? state.previous : null;
    if (!relay) return reply({},404);
    return relay.serve(id, "/api/four/media/"+index+"/"+token+"/"+rev+"/", range);
  }
  if (slot.hls) return reply({},409);
  const feeds = app.fourFeeds ??= new Map();
  const key = index + "/" + slot.rev;
  let feed = feeds.get(key);
  if (!feed || feed.url !== slot.url) {
    feed?.stop();
    feed = new SharedFeed(slot.url, finished => {
      if (feeds.get(key) === finished) feeds.delete(key);
    });
    feeds.set(key, feed);
  }
  return feed.subscribe();
}



