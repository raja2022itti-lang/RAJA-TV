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
  r = await call(app, "POST", "/api/login", { username: "ali", password: "111" });
  assert.equal(r.status, 401);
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

test("rate limit", async () => {
  cookie = "";
  const app = newApp();
  let last;
  for (let i = 0; i < 13; i++) last = await call(app, "POST", "/api/login", { username: "a", password: "b" }, "9.9.9.9");
  assert.equal(last.status, 429);
  assert.equal((await call(app, "POST", "/api/login", { username: "a", password: "b" }, "8.8.8.8")).status, 401);
});
