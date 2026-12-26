// Runs the panel on node:sqlite: node --test panel/test
import test from "node:test";
import assert from "node:assert/strict";
import { DatabaseSync } from "node:sqlite";
import { PanelApp, parseLink, parsePair, normalizeServer } from "../src/app.js";

function newApp() {
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  return new PanelApp(db);
}
let cookie = "";
async function call(app, method, path, body, ip = "1.1.1.1") {
  const headers = { "cf-connecting-ip": ip };
  if (cookie) headers.cookie = cookie;
  if (body !== undefined) headers["content-type"] = "application/json";
  const r = await app.fetch(new Request("https://p.example" + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) }));
  const sc = r.headers.get("set-cookie");
  if (sc) cookie = sc.split(";")[0];
  const ct = r.headers.get("content-type") || "";
  return { status: r.status, body: ct.includes("json") ? await r.json() : await r.text() };
}

test("parsers", () => {
  assert.deepEqual(parseLink("http://X.com:8080/get.php?username=ali&password=1%2B2&type=m3u_plus  Ali Saleh"),
    { server: "http://x.com:8080", username: "ali", password: "1+2", rest: "Ali Saleh" });
  assert.equal(parseLink("http://x.com/get.php"), null);
  assert.deepEqual(parsePair("ahmed 4567 Ahmed K"), { username: "ahmed", password: "4567", rest: "Ahmed K" });
  assert.deepEqual(parsePair("ahmed:4567"), { username: "ahmed", password: "4567", rest: "" });
  assert.deepEqual(parsePair("ahmed,4567,Ahmed"), { username: "ahmed", password: "4567", rest: "Ahmed" });
  assert.equal(normalizeServer("server.com:8080/"), "http://server.com:8080");
  assert.equal(normalizeServer("nonsense"), null);
});

test("whole flow", async () => {
  cookie = "";
  const app = newApp();
  assert.equal((await call(app, "GET", "/admin")).status, 200);
  let s = await call(app, "GET", "/admin/api/state");
  assert.equal(s.body.setup, true);
  assert.equal((await call(app, "GET", "/admin/api/data")).status, 401);
  assert.equal((await call(app, "POST", "/admin/api/setup", { password: "short" })).status, 400);
  assert.equal((await call(app, "POST", "/admin/api/setup", { password: "secret-123" })).status, 200);
  assert.ok(cookie.startsWith("rp="));
  assert.equal((await call(app, "POST", "/admin/api/setup", { password: "another-123" })).status, 409);
  s = await call(app, "GET", "/admin/api/state");
  assert.equal(s.body.authed, true);

  // bulk: links make servers; pairs need a server
  let r = await call(app, "POST", "/admin/api/import", { text:
    "http://x.com:8080/get.php?username=ali&password=111&type=m3u_plus Ali\n" +
    "http://hydra.tv/player_api.php?username=sara&password=222\n" +
    "omar 333 Omar\n# comment\n" });
  assert.equal(r.body.added, 2); assert.equal(r.body.newServers, 2); assert.equal(r.body.errorCount, 1);
  const data = (await call(app, "GET", "/admin/api/data")).body;
  const x = data.servers.find((v) => v.url === "http://x.com:8080");
  r = await call(app, "POST", "/admin/api/import", { text: "omar 333 Omar\nali 999", server_id: x.id, expires: "2099-01-01" });
  assert.equal(r.body.added, 1); assert.equal(r.body.updated, 1);

  // the app signs in with only user + pass
  cookie = "";
  r = await call(app, "POST", "/api/login", { username: "ali", password: "999" });
  assert.equal(r.status, 200);
  assert.equal(r.body.server, "http://x.com:8080"); assert.equal(r.body.username, "ali"); assert.equal(r.body.name, "Ali");
  // Typed on a TV: Arabic digits, a capital first letter, a stray space.
  assert.equal((await call(app, "POST", "/api/login", { username: "Ali ", password: "١١١" })).body.username, "ali");
  r = await call(app, "POST", "/api/login", { username: "ali", password: "111" });
  assert.equal(r.status, 404);
  assert.equal(r.body.error, "unknown");
  assert.deepEqual(r.body.servers.sort(), ["http://hydra.tv", "http://x.com:8080"]);
  r = await call(app, "POST", "/api/login", { username: "sara", password: "222" });
  assert.equal(r.body.server, "http://hydra.tv");

  // admin needs the session
  assert.equal((await call(app, "GET", "/admin/api/data")).status, 401);
  assert.equal((await call(app, "POST", "/admin/api/login", { password: "wrong-pass" })).status, 401);
  assert.equal((await call(app, "POST", "/admin/api/login", { password: "secret-123" })).status, 200);
  let d = (await call(app, "GET", "/admin/api/data")).body;
  const sara = d.customers.find((c) => c.username === "sara");
  assert.equal(sara.logins, 1);

  // stop a customer, expire one, move a server
  r = await call(app, "PUT", "/admin/api/customers/" + sara.id, { ...sara, enabled: false });
  assert.equal(r.status, 200);
  const omar = d.customers.find((c) => c.username === "omar");
  await call(app, "PUT", "/admin/api/customers/" + omar.id, { ...omar, expires: "2000-01-01" });
  r = await call(app, "PUT", "/admin/api/servers/" + x.id, { name: "سيرفر اكس", url: "https://new-x.net:2096/" });
  assert.equal(r.body.server.url, "https://new-x.net:2096");
  assert.equal((await call(app, "DELETE", "/admin/api/servers/" + x.id, {})).status, 409);
  const saved = cookie; cookie = "";
  assert.equal((await call(app, "POST", "/api/login", { username: "sara", password: "222" })).body.error, "disabled");
  assert.equal((await call(app, "POST", "/api/login", { username: "omar", password: "333" })).body.error, "expired");
  assert.equal((await call(app, "POST", "/api/login", { username: "ali", password: "999" })).body.server, "https://new-x.net:2096");
  cookie = saved;

  // single add, duplicate, bad data, non-JSON write
  r = await call(app, "POST", "/admin/api/customers", { server_id: x.id, username: "new1", password: "p1", name: "N" });
  assert.equal(r.status, 200);
  assert.equal((await call(app, "POST", "/admin/api/customers", { server_id: x.id, username: "new1", password: "p2" })).status, 409);
  assert.equal((await call(app, "POST", "/admin/api/customers", { server_id: 999, username: "z", password: "p" })).status, 400);
  const raw = await app.fetch(new Request("https://p.example/admin/api/customers", { method: "POST", headers: { cookie, "content-type": "text/plain" }, body: "{}" }));
  assert.equal(raw.status, 415);
  r = await call(app, "DELETE", "/admin/api/customers/" + r.body.customer?.id, {});

  // change password logs other sessions out
  assert.equal((await call(app, "POST", "/admin/api/password", { current: "secret-123", next: "brand-new-1" })).status, 200);
  assert.equal((await call(app, "GET", "/admin/api/data")).status, 200);
  await call(app, "POST", "/admin/api/logout", {});
  assert.equal((await call(app, "GET", "/admin/api/data")).status, 401);
});

test("new customer found by the app", async () => {
  cookie = "";
  const app = newApp();
  // the IPTV servers as the panel sees them
  const lines = { "http://x.com:8080": { new1: "pw1" } };
  app.fetchLine = async (u) => {
    const url = new URL(u);
    const origin = url.origin;
    if (origin === "http://down.tv") throw new Error("unreachable");
    const ok = lines[origin] && lines[origin][url.searchParams.get("username")] === url.searchParams.get("password");
    return JSON.stringify({ user_info: { auth: ok ? 1 : 0 } });
  };
  await call(app, "POST", "/admin/api/setup", { password: "secret-123" });
  await call(app, "POST", "/admin/api/servers", { name: "X", url: "x.com:8080" });
  await call(app, "POST", "/admin/api/servers", { name: "Down", url: "http://down.tv" });
  cookie = "";
  let r = await call(app, "POST", "/api/login", { username: "new1", password: "pw1" });
  assert.equal(r.body.error, "unknown");
  // made-up details on a server that answers: refused
  r = await call(app, "POST", "/api/found", { username: "fake", password: "nope", server: "http://x.com:8080" });
  assert.equal(r.status, 401);
  // unknown server: refused
  r = await call(app, "POST", "/api/found", { username: "new1", password: "pw1", server: "http://evil.com" });
  assert.equal(r.status, 400);
  // the real line: added, signed in
  r = await call(app, "POST", "/api/found", { username: "new1", password: "pw1", server: "http://x.com:8080" });
  assert.equal(r.status, 200); assert.equal(r.body.server, "http://x.com:8080");
  // a server the panel cannot reach: trusted (the app already got in)
  r = await call(app, "POST", "/api/found", { username: "d1", password: "p", server: "http://down.tv" });
  assert.equal(r.status, 200);
  // next time it is known
  r = await call(app, "POST", "/api/login", { username: "new1", password: "pw1" });
  assert.equal(r.status, 200);
  // admin sees them; stopping one stops /api/found too
  await call(app, "POST", "/admin/api/login", { password: "secret-123" });
  const d = (await call(app, "GET", "/admin/api/data")).body;
  assert.equal(d.customers.length, 2);
  const n1 = d.customers.find((c) => c.username === "new1");
  assert.equal(n1.note, "انضاف تلقائياً من التطبيق");
  await call(app, "PUT", "/admin/api/customers/" + n1.id, { ...n1, enabled: false });
  cookie = "";
  lines["http://x.com:8080"].new1 = "pw2"; // password changed on the reseller panel
  r = await call(app, "POST", "/api/found", { username: "new1", password: "pw2", server: "http://x.com:8080" });
  assert.equal(r.body.error, "disabled");
});

test("expiry from the server and Downloader code", async () => {
  cookie = "";
  const app = newApp();
  app.fetchLine = async (u) => {
    const url = new URL(u);
    if (url.searchParams.get("username") === "gone") return JSON.stringify({ user_info: { auth: 0 } });
    if (url.searchParams.get("username") === "forever") return JSON.stringify({ user_info: { auth: 1, status: "Active", exp_date: null } });
    // 02/02/2028 20:08 Riyadh = 17:08 UTC
    return JSON.stringify({ user_info: { auth: 1, status: "Active", exp_date: String(Date.UTC(2028, 1, 2, 17, 8) / 1000) } });
  };
  await call(app, "POST", "/admin/api/setup", { password: "secret-123" });
  const sv = (await call(app, "POST", "/admin/api/servers", { name: "H", url: "http://rajatv.xyz:80" })).body.server;
  assert.equal(sv.url, "http://rajatv.xyz");
  let d = (await call(app, "GET", "/admin/api/data")).body;
  assert.equal(d.downloader_code, "1150841");
  const c = (await call(app, "POST", "/admin/api/customers", { server_id: sv.id, username: "u1", password: "p1" })).body.customer;
  let r = await call(app, "POST", "/admin/api/customers/" + c.id + "/check", {});
  assert.equal(r.body.reached, true); assert.equal(r.body.customer.server_exp, "2028-02-02");
  const f = (await call(app, "POST", "/admin/api/customers", { server_id: sv.id, username: "forever", password: "p" })).body.customer;
  r = await call(app, "POST", "/admin/api/customers/" + f.id + "/check", {});
  assert.equal(r.body.customer.server_exp, "never");
  const g = (await call(app, "POST", "/admin/api/customers", { server_id: sv.id, username: "gone", password: "p" })).body.customer;
  r = await call(app, "POST", "/admin/api/customers/" + g.id + "/check", {});
  assert.equal(r.body.valid, false); assert.equal(r.body.customer.server_exp, "");
  assert.equal((await call(app, "POST", "/admin/api/settings", { downloader_code: "12ab" })).status, 400);
  await call(app, "POST", "/admin/api/settings", { downloader_code: "777" });
  d = (await call(app, "GET", "/admin/api/data")).body;
  assert.equal(d.downloader_code, "777");
  await call(app, "POST", "/admin/api/settings", { downloader_code: "" });
  assert.equal((await call(app, "GET", "/admin/api/data")).body.downloader_code, "");
  // found by the app also stores the date
  cookie = "";
  r = await call(app, "POST", "/api/found", { username: "new9", password: "x", server: "http://rajatv.xyz" });
  assert.equal(r.status, 200);
});

test("public site and short download link", async () => {
  cookie = "";
  const app = newApp();
  app.latestVersion = async () => "الإصدار 1.0.13";
  app.fetchApk = async () => new Response(new Uint8Array([80, 75, 3, 4]), { headers: { "content-length": "4" } });
  let r = await call(app, "GET", "/");
  assert.equal(r.status, 200);
  assert.ok(r.body.includes("1150841")); assert.ok(r.body.includes("الإصدار 1.0.13"));
  assert.ok(!r.body.includes("{{")); assert.ok(!r.body.includes("raja2022itti"));
  const apk = await app.fetch(new Request("https://p.example/app.apk"));
  assert.equal(apk.status, 200);
  assert.equal(apk.headers.get("content-type"), "application/vnd.android.package-archive");
  assert.match(apk.headers.get("content-disposition"), /RAJA-TV\.apk/);
  assert.equal((await apk.arrayBuffer()).byteLength, 4);
  const ic = await app.fetch(new Request("https://p.example/icon.png"));
  assert.equal(ic.headers.get("content-type"), "image/png");
  const b = new Uint8Array(await ic.arrayBuffer());
  assert.deepEqual([...b.slice(1, 4)], [80, 78, 71]); // PNG
  app.latestRelease = async () => ({ tag: "v1.0.23", notes: { ar: ["أ"], en: ["a"] } });
  const v = await call(app, "GET", "/api/version");
  assert.deepEqual([v.body.code, v.body.name, v.body.url, v.body.mirror],
    [23, "1.0.23", "https://github.com/raja2022itti-lang/-Download/releases/download/v1.0.23/RAJA-TV.apk", "https://p.example/app.apk"]);
  assert.deepEqual(v.body.notes, { ar: ["أ"], en: ["a"] });
  // The phone's updates are apart from the TV's: held until opened, and each can be held at a version.
  app.latestRelease = async () => ({ tag: "v1.0.120", notes: { ar: ["أ"], en: ["a"] } });
  const ver = async (q) => (await call(app, "GET", "/api/version" + q)).body;
  assert.deepEqual([(await ver("")).code, (await ver("?k=tv&v=114")).code, (await ver("?k=phone&v=114")).code], [120, 120, 114]);
  assert.deepEqual((await ver("?k=phone")).notes, { ar: [], en: [] });
  app.setHold({ phone: "", tv: "1.0.118" });
  assert.deepEqual([(await ver("?k=tv")).code, (await ver("?k=phone")).code], [118, 120]);
  assert.equal(app.setHold({ tv: "abc" }).status, 400);
  app.latestRelease = async () => ({ tag: "v1.0.110", notes: { ar: [], en: [] } });
  assert.equal((await ver("?k=tv")).code, 110); // never a version that is not out yet
  app.setHold({ tv: "" });
  app.latestRelease = async () => ({ tag: "", notes: { ar: [], en: [] } });
  assert.equal((await call(app, "GET", "/api/version")).status, 503);
  app.fetchGuide = async () => new Response('{"at":1,"keys":{"mbc1":0},"p":[[[1,2,"x"]]]}');
  const g = await app.fetch(new Request("https://p.example/api/guide"));
  assert.equal(g.status, 200); assert.equal((await g.json()).keys.mbc1, 0);
  app.fetchGuide = async () => new Response("no", { status: 404 });
  assert.equal((await app.fetch(new Request("https://p.example/api/guide"))).status, 503);
  app.fetchApk = async () => new Response("no", { status: 404 });
  assert.equal((await app.fetch(new Request("https://p.example/app.apk"))).status, 502);
  assert.equal((await call(app, "GET", "/admin")).status, 200);
});

test("rate limit", async () => {
  cookie = "";
  const app = newApp();
  let last;
  for (let i = 0; i < 13; i++) last = await call(app, "POST", "/api/login", { username: "a", password: "b" }, "9.9.9.9");
  assert.equal(last.status, 429);
  assert.equal((await call(app, "POST", "/api/login", { username: "a", password: "b" }, "8.8.8.8")).status, 401);
});

test("app versions and rollback", async () => {
  cookie = "";
  const calls = [];
  const releases = [
    { tag_name: "v1.0.31", published_at: "2026-11-09T10:00:00Z", body: "x <!--rollback:1.0.27-->" },
    { tag_name: "v1.0.29", published_at: "2026-11-08T10:00:00Z", body: "" },
    { tag_name: "v1.0.20", published_at: "2026-11-07T10:00:00Z", body: "" },
    { tag_name: "guide", prerelease: true, body: "" },
  ];
  const http = async (url, init = {}) => {
    calls.push({ url, init });
    if (url.includes("/releases?")) return Response.json(releases);
    if (url.includes("/runs?")) return Response.json({ workflow_runs: [{ status: "in_progress", conclusion: null, created_at: "x" }] });
    if (url.endsWith("/dispatches")) return new Response(null, { status: 204 });
    return new Response("no", { status: 404 });
  };
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  let app = new PanelApp(db, { http });
  await call(app, "POST", "/admin/api/setup", { password: "secret-pass-1" });
  assert.equal((await call(app, "GET", "/admin/api/releases")).status, 200);

  let r = (await call(app, "GET", "/admin/api/releases")).body;
  assert.equal(r.current, "1.0.31");
  assert.equal(r.ready, false);
  assert.deepEqual(r.list.map((v) => v.version), ["1.0.31", "1.0.29", "1.0.20"]);
  assert.equal(r.list[0].rollbackOf, "1.0.27");
  assert.equal(r.list[2].canRollback, false);
  assert.match((await call(app, "POST", "/admin/api/rollback", { version: "1.0.29" })).body.message, /GH_DISPATCH_TOKEN/);

  // With the GitHub key: starts rollback.yml with the version, and never for versions without the update button.
  app = new PanelApp(db, { http, GH_DISPATCH_TOKEN: "t0k" });
  r = (await call(app, "GET", "/admin/api/releases")).body;
  assert.equal(r.ready, true);
  assert.equal(r.run.status, "in_progress");
  assert.equal((await call(app, "POST", "/admin/api/rollback", { version: "1.0.20" })).status, 400);
  assert.equal((await call(app, "POST", "/admin/api/rollback", { version: "../x" })).status, 400);
  const ok = await call(app, "POST", "/admin/api/rollback", { version: "v1.0.29" });
  assert.equal(ok.status, 200);
  const sent = calls.at(-1);
  assert.match(sent.url, /RAJA-TV\/actions\/workflows\/rollback\.yml\/dispatches$/);
  assert.equal(sent.init.headers.authorization, "Bearer t0k");
  assert.deepEqual(JSON.parse(sent.init.body), { ref: "main", inputs: { version: "1.0.29" } });

  // Signed out: no versions, no rollback.
  cookie = "";
  assert.equal((await call(app, "POST", "/admin/api/rollback", { version: "1.0.29" })).status, 401);
});

test("forgotten admin password", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  let app = new PanelApp(db, {});
  await call(app, "POST", "/admin/api/setup", { password: "old-password" });
  await call(app, "POST", "/admin/api/servers", { name: "S", url: "http://s.com" });
  cookie = "";
  // No code set in Cloudflare: says how to set one.
  assert.match((await call(app, "POST", "/admin/api/reset", { code: "x", password: "new-password" })).body.message, /ADMIN_RESET/);
  app = new PanelApp(db, { ADMIN_RESET: "my-secret-code" });
  assert.equal((await call(app, "POST", "/admin/api/reset", { code: "wrong", password: "new-password" })).status, 401);
  assert.equal((await call(app, "POST", "/admin/api/reset", { code: "my-secret-code", password: "short" })).status, 400);
  assert.equal((await call(app, "POST", "/admin/api/reset", { code: "my-secret-code", password: "new-password" })).status, 200);
  assert.equal((await call(app, "GET", "/admin/api/data")).body.servers.length, 1);
  cookie = "";
  assert.equal((await call(app, "POST", "/admin/api/login", { password: "old-password" })).status, 401);
  assert.equal((await call(app, "POST", "/admin/api/login", { password: "new-password" })).status, 200);
});

test("film and series requests", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  const http = async (url) => {
    if (url.includes("action=get_vod_streams")) return new Response('[{"num":1,"name":"AR - مَرايا ٩٩ (2023)","x":"a\\"b"},{"name":"Inception 4K"}]');
    if (url.includes("action=get_series")) return new Response('[{"name":"EN - The Office"}]');
    if (url.startsWith("https://v3.sg.media-imdb.com/suggestion/b/breaking_bad.json")) {
      return Response.json({ d: [
        { id: "tt9999999", qid: "movie", y: 2019, l: "El Camino", i: { imageUrl: "https://m.media-amazon.com/images/M/film._V1_.jpg" } },
        { id: "tt0903747", qid: "tvSeries", y: 2008, l: "Breaking Bad", i: { imageUrl: "https://m.media-amazon.com/images/M/bb._V1_.jpg" } },
      ] });
    }
    if (url.startsWith("https://ar.wikipedia.org/") && !url.includes(encodeURIComponent("الست"))) return Response.json({});
    if (url.startsWith("https://ar.wikipedia.org/")) {
      return Response.json({ query: { pages: {
        "11": { pageid: 11, index: 1, title: "الست موناليزا", description: "مسلسل تلفزيوني مصري 2026",
          thumbnail: { source: "https://upload.wikimedia.org/wikipedia/ar/thumb/m.jpg/600px-m.jpg" } },
        "12": { pageid: 12, index: 2, title: "مي عمر", description: "ممثلة مصرية", thumbnail: { source: "https://upload.wikimedia.org/x.jpg" } },
      } } });
    }
    if (url.includes("action=wbsearchentities") && url.includes(encodeURIComponent("الست"))) return Response.json({ search: [] });
    if (url.includes("action=wbsearchentities")) return Response.json({ search: [{ id: "Q1" }, { id: "Q2" }] });
    if (url.includes("action=wbgetentities")) {
      return Response.json({ entities: {
        Q1: { labels: { ar: { value: "المؤسس عثمان" } }, claims: {
          P345: [{ mainsnak: { datavalue: { value: "tt10804262" } } }],
          P31: [{ mainsnak: { datavalue: { value: { id: "Q5398426" } } } }],
          P580: [{ mainsnak: { datavalue: { value: { time: "+2019-11-20T00:00:00Z" } } } }] } },
        Q2: { labels: { ar: { value: "عثمان (اسم)" } }, claims: {} },
      } });
    }
    if (url.endsWith("/suggestion/t/tt10804262.json")) {
      return Response.json({ d: [{ id: "tt10804262", i: { imageUrl: "https://m.media-amazon.com/images/M/osman._V1_QL75.jpg" } }] });
    }
    if (url.includes("media-imdb.com")) return Response.json({ d: [] });
    if (url.startsWith("https://itunes.apple.com/")) {
      return Response.json({ results: [{ releaseDate: "2008-01-20", artworkUrl100: "https://is1.mzstatic.com/a/100x100bb.jpg" }] });
    }
    return new Response("no", { status: 404 });
  };
  const app = new PanelApp(db, { http });
  await call(app, "POST", "/admin/api/setup", { password: "secret-pass-1" });
  const srv = (await call(app, "POST", "/admin/api/servers", { name: "X", url: "http://x.com", whatsapp: "0551234567" })).body.server;
  assert.equal(srv.whatsapp, "966551234567");
  assert.equal((await call(app, "POST", "/admin/api/servers", { name: "Y", url: "http://y.com", whatsapp: "12" })).status, 400);
  await call(app, "POST", "/admin/api/customers", { server_id: srv.id, username: "ali", password: "1234", name: "علي" });
  await call(app, "POST", "/admin/api/customers", { server_id: srv.id, username: "sara", password: "99", name: "سارة" });

  const me = { username: "ali", password: "1234" };
  assert.equal((await call(app, "POST", "/api/request", { username: "ali", password: "x", title: "a" })).status, 401);
  assert.equal((await call(app, "POST", "/api/request", { ...me, title: " " })).status, 400);
  const r1 = await call(app, "POST", "/api/request", { ...me, title: "مرايا 99", kind: "movie" });
  assert.equal(r1.body.request.status, "new");
  assert.equal((await call(app, "POST", "/api/request", { ...me, title: "مَرايا ٩٩" })).body.again, true);
  await call(app, "POST", "/api/request", { username: "sara", password: "99", title: "مرايا 99" });
  const bb = await call(app, "POST", "/api/request", { ...me, title: "Breaking Bad", kind: "series", year: "2008", seasons: "1-5", lang: "subtitled" });
  assert.deepEqual([bb.body.request.year, bb.body.request.seasons, bb.body.request.lang, bb.body.request.poster],
    ["2008", "1-5", "subtitled", "https://m.media-amazon.com/images/M/bb._V1_SX600.jpg"]);
  // The app's suggestions while typing, and a poster the customer picked is kept.
  const look = (await call(app, "GET", "/api/lookup?q=Breaking%20Bad")).body.results;
  assert.deepEqual(look.map((x) => [x.title, x.year, x.kind]), [["El Camino", "2019", "movie"], ["Breaking Bad", "2008", "series"]]);
  const chosen = await call(app, "POST", "/api/request", { ...me, title: "El Camino", kind: "movie", poster: look[0].poster });
  assert.equal(chosen.body.request.poster, "https://m.media-amazon.com/images/M/film._V1_SX600.jpg");
  // Typed in Arabic: found through Wikidata, picture from IMDb.
  const osman = (await call(app, "GET", "/api/lookup?q=" + encodeURIComponent("المؤسس عثمان"))).body.results;
  assert.deepEqual(osman, [{ id: "tt10804262", title: "المؤسس عثمان", year: "2019", kind: "series",
    poster: "https://m.media-amazon.com/images/M/osman._V1_SX600.jpg" }]);
  // The panel hands a request's picture to its page (only IMDb/Apple pictures).
  assert.equal((await call(app, "GET", "/admin/api/poster?u=" + encodeURIComponent("https://evil.example/x.jpg"))).status, 400);
  // Arabic series IMDb barely knows: from Arabic Wikipedia.
  const mona = (await call(app, "GET", "/api/lookup?q=" + encodeURIComponent("الست موناليزا"))).body.results;
  assert.deepEqual(mona.map((x) => [x.title, x.year, x.kind, x.poster]),
    [["الست موناليزا", "2026", "series", "https://upload.wikimedia.org/wikipedia/ar/thumb/m.jpg/600px-m.jpg"]]);
  // Not on IMDb: Apple's catalogue.
  const rare = await call(app, "POST", "/api/request", { ...me, title: "فيلم نادر", kind: "movie" });
  assert.equal(rare.body.request.poster, "https://is1.mzstatic.com/a/600x600bb.jpg");

  // The panel shows the same title once, with who asked.
  let g = (await call(app, "GET", "/admin/api/requests")).body.groups;
  assert.equal(g.length, 4);
  assert.deepEqual(g[0].customers.sort(), ["سارة", "علي"].sort());
  assert.equal(g.find((x) => x.kind === "series").usernames[0], "ali");
  assert.equal((await call(app, "GET", "/admin/api/data")).body.requests_new, 4);
  await call(app, "POST", "/admin/api/requests/status", { ids: g[0].ids, status: "sent" });

  // The library search finds the film on the server; the series is not there.
  assert.equal((await call(app, "POST", "/admin/api/requests/check", {})).body.found, 2);
  const mine = (await call(app, "POST", "/api/requests", me)).body.requests;
  const film = mine.find((r) => r.title === "مرايا 99");
  assert.equal(film.status, "available");
  assert.equal(film.found, "AR - مَرايا ٩٩ (2023)");
  assert.equal(film.seen, false);
  assert.equal(mine.find((r) => r.kind === "series").status, "new");
  // Shown once in the app, then marked seen.
  const after = (await call(app, "POST", "/api/requests", { ...me, seen: [film.id] })).body.requests;
  assert.equal(after.find((r) => r.id === film.id).seen, true);
});

test("AI reads Arabic titles; rejection reasons reach the customer", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  const http = async (url) => {
    if (url.includes("/suggestion/o/omur_usta.json")) {
      return Response.json({ d: [{ id: "tt3000001", qid: "tvSeries", y: 2026, l: "Ömür Usta", i: { imageUrl: "https://m.media-amazon.com/images/M/omur._V1_.jpg" } }] });
    }
    return Response.json({});
  };
  let asked = 0;
  const AI = { run: async (model, input) => { asked++; return { response: 'Sure: [{"title":"Omur Usta","year":2026,"type":"series"}]' }; } };
  const app = new PanelApp(db, { http, AI });
  const r = (await call(app, "GET", "/api/lookup?q=" + encodeURIComponent("الست أومور"))).body.results;
  assert.deepEqual(r.map((x) => [x.id, x.title, x.year, x.kind]), [["tt3000001", "Ömür Usta", "2026", "series"]]);
  await call(app, "GET", "/api/lookup?q=" + encodeURIComponent("الست أومور"));
  assert.equal(asked, 1); // remembered

  await call(app, "POST", "/admin/api/setup", { password: "secret-pass-1" });
  const srv = (await call(app, "POST", "/admin/api/servers", { name: "X", url: "http://x.com" })).body.server;
  await call(app, "POST", "/admin/api/customers", { server_id: srv.id, username: "ali", password: "1234" });
  const req = (await call(app, "POST", "/api/request", { username: "ali", password: "1234", title: "شي غلط" })).body.request;
  await call(app, "POST", "/admin/api/requests/status", { ids: [req.id], status: "rejected", reason: "الصورة خطأ، اختر الصورة الصحيحة" });
  const mine = (await call(app, "POST", "/api/requests", { username: "ali", password: "1234" })).body.requests;
  assert.deepEqual([mine[0].status, mine[0].reason, mine[0].seen], ["rejected", "الصورة خطأ، اختر الصورة الصحيحة", false]);
});

test("subscription period, devices and connection quality", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  const app = new PanelApp(db, {});
  app.fetchLine = async () => JSON.stringify({ user_info: {
    auth: 1, status: "Active", exp_date: "1798750800", created_at: "1767214800", max_connections: "2", active_cons: "1", is_trial: "0" } });
  await call(app, "POST", "/admin/api/setup", { password: "secret-pass-1" });
  const srv = (await call(app, "POST", "/admin/api/servers", { name: "X", url: "http://x.com" })).body.server;
  const c = (await call(app, "POST", "/admin/api/customers", { server_id: srv.id, username: "ali", password: "1234" })).body.customer;
  await call(app, "POST", `/admin/api/customers/${c.id}/check`, {});
  assert.equal((await call(app, "POST", "/admin/api/lines/refresh", {})).body.checked, 1);
  let data = (await call(app, "GET", "/admin/api/data")).body;
  const row = data.customers[0];
  assert.deepEqual([row.server_created, row.max_cons, row.active_cons, row.trial], ["2026-01-01", 2, 1, 0]);

  const me = { username: "ali", password: "1234", device: "abc", model: "TCL 55C645", app: "1.0.45" };
  assert.equal((await call(app, "POST", "/api/heartbeat", { ...me, password: "x" })).status, 401);
  await call(app, "POST", "/api/heartbeat", me); // app start: no watching yet
  data = (await call(app, "GET", "/admin/api/data")).body;
  assert.equal(data.devices[0].quality, "");
  await call(app, "POST", "/api/heartbeat", { ...me, minutes: 5, stalls: 0, stall_s: 0, buffer: 9.5, height: 1080, kbps: 8000, watching: "beIN 1" });
  data = (await call(app, "GET", "/admin/api/data")).body;
  assert.deepEqual([data.devices[0].quality, data.devices[0].model, data.devices[0].height, data.devices[0].watching], ["good", "TCL 55C645", 1080, "beIN 1"]);
  await call(app, "POST", "/api/heartbeat", { ...me, minutes: 5, stalls: 4, stall_s: 30 });
  data = (await call(app, "GET", "/admin/api/data")).body;
  assert.equal(data.devices[0].quality, "poor");
  await call(app, "POST", "/api/heartbeat", { ...me, device: "tv2", model: "Haier" });
  assert.equal((await call(app, "GET", "/admin/api/data")).body.devices.length, 2);
});

test("two lines of one customer, linked for commentary", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  const app = new PanelApp(db, {});
  app.fetchLine = async () => JSON.stringify({ user_info: { auth: 1, status: "Active", exp_date: "", max_connections: "1", active_cons: "0" } });
  await call(app, "POST", "/admin/api/setup", { password: "secret-pass-1" });
  const hydra = (await call(app, "POST", "/admin/api/servers", { name: "Hydra", url: "http://rajatv.xyz:80" })).body.server;
  const x = (await call(app, "POST", "/admin/api/servers", { name: "X", url: "http://x.com" })).body.server;
  const a = (await call(app, "POST", "/admin/api/customers", { server_id: hydra.id, username: "sky1", password: "11", name: "علي" })).body.customer;
  const b = (await call(app, "POST", "/admin/api/customers", { server_id: x.id, username: "bein1", password: "22" })).body.customer;
  const c = (await call(app, "POST", "/admin/api/customers", { server_id: x.id, username: "other", password: "33" })).body.customer;

  let login = (await call(app, "POST", "/api/login", { username: "sky1", password: "11" })).body;
  assert.deepEqual([login.link, login.mix], [null, false]);

  assert.equal((await call(app, "POST", `/admin/api/customers/${a.id}/link`, { other_id: b.id })).status, 200);
  login = (await call(app, "POST", "/api/login", { username: "sky1", password: "11" })).body;
  assert.deepEqual(login.link, { server: "http://x.com", username: "bein1", password: "22", name: "" });
  assert.equal(login.mix, true);
  // Both ways.
  assert.equal((await call(app, "POST", "/api/login", { username: "bein1", password: "22" })).body.link.username, "sky1");

  // Linking to a third line lets the first link go on both sides.
  await call(app, "POST", `/admin/api/customers/${a.id}/link`, { other_id: c.id });
  let rows = (await call(app, "GET", "/admin/api/data")).body.customers;
  const by = (id) => rows.find((r) => r.id === id);
  assert.deepEqual([by(a.id).link_id, by(b.id).link_id, by(c.id).link_id], [c.id, null, a.id]);
  // A stopped second line is not handed out.
  await call(app, "PUT", `/admin/api/customers/${c.id}`, { server_id: x.id, username: "other", password: "33", enabled: false });
  assert.equal((await call(app, "POST", "/api/login", { username: "sky1", password: "11" })).body.link, null);
  // Unlink, and deleting a line unlinks its partner.
  await call(app, "POST", `/admin/api/customers/${a.id}/link`, { other_id: b.id });
  await call(app, "DELETE", `/admin/api/customers/${b.id}`, {});
  rows = (await call(app, "GET", "/admin/api/data")).body.customers;
  assert.equal(rows.find((r) => r.id === a.id).link_id, null);
});

test("today's matches: Riyadh day, Arabic names, channel from the guide", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  const ko = Date.parse("2026-11-08T20:00:00Z"); // 23:00 Riyadh
  const t = (n, a, c) => ({ n, s: n, a, c });
  const AI = { run: async () => ({ response: '{"Kawkab Club": "الكوكب"}' }) };
  const app = new PanelApp(db, { AI });
  app.fetchSchedule = async () => Response.json({ at: 1, leagues: {
    "esp.1": { n: "LaLiga", r: "eu" }, "ksa.1": { n: "Saudi Pro League", r: "sa" }, "eng.4": { n: "League Two", r: "eu" } }, m: [
    { id: "3", l: "ksa.1", ko: Date.parse("2026-11-08T15:00Z"), h: t("Al Hilal", "HIL", "1d4ed8"), a: t("Kawkab Club", "KAW", ""), st: "pre", hs: "", as: "" },
    { id: "1", l: "esp.1", ko, h: t("Atlético Madrid", "ATM", "cb3524"), a: t("Barcelona", "BAR", "004d98"), st: "pre", hs: "", as: "" },
    { id: "2", l: "esp.1", ko: Date.parse("2026-11-08T22:30Z"), h: t("Sevilla", "SEV", ""), a: t("Girona", "GIR", ""), st: "pre", hs: "", as: "" }, // the 9th in Riyadh
    { id: "4", l: "eng.4", ko, h: t("Crewe", "CRE", ""), a: t("Barnet", "BAR", ""), st: "pre", hs: "", as: "" }, // lower division: left out
  ] });
  app.fetchGuide = async () => Response.json({ keys: {}, ids: ["beIN.Sports.1.HD.qa", "beIN.Sports.1.4K.qa"],
    names: ["beIN SPORTS 1 HD", "beIN SPORTS 1 4K"], p: [
      [[ko - 600_000, ko + 6_000_000, "الدوري الإسباني: أتلتيكو مدريد × برشلونة"]],
      [[ko - 600_000, ko + 6_000_000, "LaLiga: Atletico Madrid v Barcelona"]],
    ] });
  await call(app, "POST", "/admin/api/setup", { password: "secret-pass-1" });
  const r = (await call(app, "GET", "/admin/api/matches?date=2026-11-08")).body;
  assert.equal(r.day, "2026-11-08");
  assert.deepEqual(r.matches.map((m) => [m.home.ar, m.away.ar, m.league_ar]),
    [["الهلال", "الكوكب", "دوري روشن السعودي"], ["أتلتيكو مدريد", "برشلونة", "الدوري الإسباني"]]);
  assert.deepEqual(r.matches[1].channels, ["beIN SPORTS 1 HD"]); // one per channel family (no 4K twice)
  assert.deepEqual([r.matches[1].home.color, r.matches[1].away.color], ["#cb3524", "#004d98"]);
  assert.deepEqual(r.matches[0].channels, []);
});

test("the Mudarraj schedule: Arabic names, regions, open to the app", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  let asked = [];
  const AI = { run: async (m, input) => {
    asked.push(input.messages[1].content);
    return { response: input.messages[0].content.includes("competition") ? '{"Some Cup": "كأس ما"}' : '{"Kawkab Club": "الكوكب"}' };
  } };
  const app = new PanelApp(db, { AI });
  const ko = Date.now() + 3600_000;
  app.fetchSchedule = async () => Response.json({ at: 1, leagues: { "esp.1": { n: "LaLiga", r: "eu" }, "xyz.cup": { n: "Some Cup", r: "world" } }, m: [
    { id: "1", l: "esp.1", ko, h: { n: "Barcelona", s: "Barcelona", a: "BAR", c: "004d98" }, a: { n: "Kawkab Club", s: "", a: "KAW", c: "" }, st: "pre", d: "", hs: "", as: "", v: "Camp Nou", r: "" },
  ] });
  app.fetchGuide = async () => Response.json({ names: ["beIN SPORTS 3 HD"], ids: ["x"], p: [[[ko - 600_000, ko + 6e6, "برشلونة × الكوكب"]]] });
  const r = await app.fetch(new Request("https://p.example/api/schedule"));
  assert.equal(r.headers.get("access-control-allow-origin"), "*");
  const b = await r.json();
  assert.deepEqual(b.comps.find((c) => c.id === "esp.1"), { id: "esp.1", cat: "eu", name: "الدوري الإسباني", tag: "إسبانيا" });
  assert.deepEqual([b.m[0].h.n, b.m[0].a.n, b.m[0].h.c, b.m[0].v], ["برشلونة", "الكوكب", "#004d98", "Camp Nou"]);
  assert.deepEqual(b.m[0].ch, ["beIN SPORTS 3 HD"]);
  // Competition names are learnt by the alarm.
  await app.learnScheduleNames();
  const b2 = await (await app.fetch(new Request("https://p.example/api/schedule"))).json();
  assert.equal(b2.comps.find((c) => c.id === "xyz.cup").name, "كأس ما");
});

test("copy everything from the old panel", async () => {
  // The old panel, with servers, customers, a linked second line and a Downloader code.
  cookie = "";
  const old = newApp();
  await call(old, "POST", "/admin/api/setup", { password: "old-secret-1" });
  await call(old, "POST", "/admin/api/import", { text:
    "http://x.com:8080/get.php?username=ali&password=111 Ali\nhttp://y.tv/get.php?username=ali2&password=222 Ali second\nhttp://x.com:8080/get.php?username=sara&password=333 Sara" });
  let d = (await call(old, "GET", "/admin/api/data")).body;
  const ali = d.customers.find((c) => c.username === "ali"), ali2 = d.customers.find((c) => c.username === "ali2");
  assert.equal((await call(old, "POST", `/admin/api/customers/${ali.id}/link`, { other_id: ali2.id })).status, 200);
  await call(old, "POST", "/admin/api/settings", { downloader_code: "777123" });
  // A disabled one stays disabled.
  const sara = d.customers.find((c) => c.username === "sara");
  assert.equal((await call(old, "PUT", `/admin/api/customers/${sara.id}`, { ...sara, enabled: false })).status, 200);

  // The new panel reaches the old one through its http.
  const d2 = new DatabaseSync(":memory:");
  const db2 = { all: (q, ...a) => d2.prepare(q).all(...a), one: (q, ...a) => d2.prepare(q).all(...a)[0] ?? null };
  const neu = new PanelApp(db2, { http: (url, init) => old.fetch(new Request(url, { ...init, headers: { ...(init?.headers || {}), "cf-connecting-ip": "9.9.9.9" } })) });
  cookie = "";
  await call(neu, "POST", "/admin/api/setup", { password: "new-secret-1" });
  assert.equal((await call(neu, "POST", "/admin/api/copy-from", { password: "nope" })).status, 401);
  let r = await call(neu, "POST", "/admin/api/copy-from", { password: "old-secret-1" });
  assert.equal(r.status, 200, JSON.stringify(r.body));
  assert.equal(r.body.added, 3); assert.equal(r.body.newServers, 2); assert.equal(r.body.links, 2); // linked both ways
  const n = (await call(neu, "GET", "/admin/api/data")).body;
  assert.equal(n.downloader_code, "777123");
  const nAli = n.customers.find((c) => c.username === "ali"), nAli2 = n.customers.find((c) => c.username === "ali2");
  assert.equal(nAli.link_id, nAli2.id);
  assert.equal(n.customers.find((c) => c.username === "sara").enabled, 0);
  // Twice: nothing added twice.
  r = await call(neu, "POST", "/admin/api/copy-from", { password: "old-secret-1" });
  assert.equal(r.body.added, 0); assert.equal(r.body.kept, 3);
  // The customer's TV signs in on the new panel with nothing to do (and gets its commentary line).
  const login = await call(neu, "POST", "/api/login", { username: "ali", password: "111" });
  assert.equal(login.status, 200); assert.equal(login.body.link.username, "ali2");
  // Not without the new panel's own admin login.
  cookie = "";
  assert.equal((await call(neu, "POST", "/admin/api/copy-from", { password: "old-secret-1" })).status, 401);
});

test("newest titles reported by the app for a server that refuses the panel", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  const http = async () => { throw new TypeError("network"); };
  const app = new PanelApp(db, { http });
  await call(app, "POST", "/admin/api/setup", { password: "secret-pass-1" });
  const srv = (await call(app, "POST", "/admin/api/servers", { name: "XTV", url: "http://x.com:25461" })).body.server;
  await call(app, "POST", "/admin/api/customers", { server_id: srv.id, username: "ali", password: "1234", name: "علي" });
  let f = (await call(app, "GET", "/admin/api/fresh?force=1")).body;
  assert.equal(f.servers.length, 0);
  assert.match(f.missed[0].why, /يحجب اللوحة/);
  assert.equal((await call(app, "POST", "/api/fresh-report", { username: "ali", password: "no", items: [] })).status, 401);
  const items = [
    { k: "movie", id: "7", n: "Film A", p: "https://img/a.jpg", c: "أفلام", at: 1_763_000_000, b: "javascript:x", y: "2025" },
    { k: "series", id: "9", n: "Show B", at: 1_763_100_000_000, se: 2, ep: 5 },
    { k: "movie", id: "1", n: "No date", at: 0 },
  ];
  const r = await call(app, "POST", "/api/fresh-report", { username: "ali", password: "1234", items });
  assert.equal(r.body.kept, true);
  f = (await call(app, "GET", "/admin/api/fresh")).body;
  assert.equal(f.servers[0].name, "XTV");
  assert.equal(f.servers[0].app, true);
  assert.equal(f.servers[0].items.length, 2);
  assert.equal(f.servers[0].items[0].b, undefined);
  assert.equal(f.servers[0].items[1].at, 1_763_100_000);
  assert.equal(f.missed.length, 0);
  // Built again later: the report is still used.
  f = (await call(app, "GET", "/admin/api/fresh?force=1")).body;
  assert.equal(f.servers[0].items[1].se, 2);
});

test("a picture chosen by hand for a title", async () => {
  cookie = "";
  const d = new DatabaseSync(":memory:");
  const db = { all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null };
  const app = new PanelApp(db, { http: async () => new Response("", { status: 404 }) });
  await call(app, "POST", "/admin/api/setup", { password: "secret-pass-1" });
  const png = "data:image/jpeg;base64," + Buffer.from("fake-jpeg").toString("base64");
  assert.equal((await call(app, "POST", "/admin/api/cover", { t: "في الظل - مدبلج", k: "series", data: "nope" })).status, 400);
  assert.equal((await call(app, "POST", "/admin/api/cover", { t: "في الظل - مدبلج", k: "series", data: png })).status, 200);
  // The same work with or without «مدبلج» has the picture.
  const r = await app.fetch(new Request("https://p.example/api/cover?t=" + encodeURIComponent("في الظل") + "&k=series"));
  assert.equal(r.status, 200);
  assert.equal(await r.text(), "fake-jpeg");
  const c = await call(app, "GET", "/api/country?t=" + encodeURIComponent("في الظل - مدبلج") + "&k=series");
  assert.match(c.body.chosen, /\/api\/cover\?t=/);
  assert.equal((await call(app, "DELETE", "/admin/api/cover?t=" + encodeURIComponent("في الظل") + "&k=series", {})).status, 200);
  assert.equal((await app.fetch(new Request("https://p.example/api/cover?t=" + encodeURIComponent("في الظل") + "&k=series"))).status, 404);
});

test("loyalty: invite codes, rewards as free days or balance, each once", async () => {
  cookie = "";
  const app = newApp();
  await call(app, "POST", "/admin/api/setup", { password: "secret123" });
  const sv = (await call(app, "POST", "/admin/api/servers", { url: "http://s.com:80", name: "S" })).body.server;
  const a = (await call(app, "POST", "/admin/api/customers", { server_id: sv.id, username: "aa", password: "p" })).body.customer;
  assert.match(a.ref_code, /^[A-Z2-9]{6}$/);
  assert.equal((await call(app, "POST", "/admin/api/customers", { server_id: sv.id, username: "bb", password: "p", ref: "NOPE00" })).status, 400);
  const exp = new Date(Date.now() + 100 * 86_400_000).toISOString().slice(0, 10);
  const b = (await call(app, "POST", "/admin/api/customers", { server_id: sv.id, username: "bb", password: "p", expires: exp, ref: a.ref_code.toLowerCase(), paid: 150 })).body.customer;
  assert.equal(b.referred_by, a.id);
  let d = (await call(app, "GET", "/admin/api/data")).body;
  const r = d.referrals[0];
  assert.equal(r.status, "pending");
  assert.equal(r.amount, 38); // 25% of 150
  assert.ok(r.days >= 24 && r.days <= 26); // 25% of ~100 days
  assert.equal((await call(app, "POST", "/admin/api/referrals/" + r.id, { as: "credit" })).status, 200);
  assert.equal((await call(app, "POST", "/admin/api/referrals/" + r.id, { as: "days" })).status, 409);
  d = (await call(app, "GET", "/admin/api/data")).body;
  assert.equal(d.customers.find((c) => c.id === a.id).balance, 38);
  assert.equal((await call(app, "POST", "/admin/api/ref-pct", { pct: 10 })).status, 200);
});

test("the admin page: its script parses, every page has a place in the menu, and the ads' pictures are there", async () => {
  const { existsSync } = await import("node:fs");
  const { PAGE } = await import("../src/page.js");
  const js = PAGE.split("<script>")[1].split("</script>")[0];
  new Function(js);
  const pick = (name) => new Function("return " + js.match(new RegExp("var " + name + " = ([\\s\\S]*?);\\n"))[1])();
  const tabs = pick("TABS").map((t) => t[0]), meta = pick("META"), nav = pick("NAV").map((n) => n[0]);
  assert.deepEqual([...tabs].sort(), Object.keys(meta).sort());
  for (const k of tabs) assert.ok(nav.includes(meta[k].g), k);
  for (const k of pick("POSTER_TABS")) assert.equal(meta[k].g, "posters");
  const pal = pick("PAL");
  assert.ok(pal.length >= 8); // a set of eight never repeats a palette
  for (const p of pal) for (const h of [...p.g, p.ink, p.a, p.on, p.b, p.p, p.po, ...p.t]) assert.match(h, /^#[0-9A-F]{6}$/);
  for (const n of js.match(/var AD_ART = (\[[^\]]*\])/)[1].match(/[a-z]+/g)) assert.ok(existsSync(new URL("../public/ad-art/" + n + ".webp", import.meta.url)), n);
});
