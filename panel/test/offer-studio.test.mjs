// «استوديو العروض والخصومات»: the price arithmetic, and saving designs, prices and pictures without touching anything else.
import test from "node:test";
import assert from "node:assert/strict";
import { DatabaseSync } from "node:sqlite";
import { PanelApp } from "../src/app.js";
import { PAGE } from "../src/page.js";

function fnSrc(name) { const i = PAGE.indexOf("function " + name + "("); return PAGE.slice(i, PAGE.indexOf("\n", i)); }
const osPrice = new Function(fnSrc("osPrice") + "; return osPrice;")();

test("price after discount = base × (1 − pct/100), for every base and every percentage", () => {
  const bases = { y: [300, 150], h: [250, 150, 100], q: [120, 80, 65] };
  for (const list of Object.values(bases)) for (const base of list) for (let pct = 1; pct <= 88; pct++) {
    const want = Math.round(base * (100 - pct)) / 100; // exact in cents
    assert.equal(osPrice(base, pct), want, `${base} at ${pct}%`);
  }
  assert.equal(osPrice(300, 50), 150); assert.equal(osPrice(65, 33), 43.55); assert.equal(osPrice(80, 88), 9.6); assert.equal(osPrice(120, 1), 118.8);
});

test("the studio is in the panel's main menu, with 18 templates", () => {
  assert.ok(PAGE.includes('["discountStudio","🎨","استوديو العروض والخصومات"]'));
  const n = (PAGE.match(/\{ n: "[^"]+", l: \d, bg: "#[0-9A-F]{6}"/g) || []).length;
  assert.equal(n, 18);
  for (const tab of ["customers", "add", "requests", "matches", "fresh", "ads", "offers", "features", "servers", "settings"]) assert.ok(PAGE.includes('["' + tab + '"'), tab);
});

test("saving designs, base prices and licensed pictures", async () => {
  const d = new DatabaseSync(":memory:");
  const app = new PanelApp({ all: (q, ...a) => d.prepare(q).all(...a), one: (q, ...a) => d.prepare(q).all(...a)[0] ?? null });
  let cookie = "";
  const call = async (method, path, body) => {
    const headers = {}; if (cookie) headers.cookie = cookie; if (body !== undefined) headers["content-type"] = "application/json";
    const r = await app.fetch(new Request("https://p.example" + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) }));
    const sc = r.headers.get("set-cookie"); if (sc) cookie = sc.split(";")[0];
    return { status: r.status, body: (r.headers.get("content-type") || "").includes("json") ? await r.json() : r };
  };
  assert.equal((await call("GET", "/admin/api/offer-studio")).status, 401);
  await call("POST", "/admin/api/setup", { password: "secret-123" });
  await call("POST", "/admin/api/prices", { year: 150, half: 100, quarter: 65 });
  const before = (await call("GET", "/admin/api/data")).body;

  let r = await call("GET", "/admin/api/offer-studio");
  assert.deepEqual([r.body.designs, r.body.prices, r.body.images], [[], {}, []]);
  r = await call("POST", "/admin/api/offer-studio", { designs: [{ name: "أ", d: { tpl: 3, pct: 40 } }], prices: { 1: { y: 300, h: 250, q: 120 }, 2: { y: "", h: 100, q: 65 }, x: { y: 1 } } });
  assert.equal(r.status, 200);
  r = await call("GET", "/admin/api/offer-studio");
  assert.equal(r.body.designs[0].d.pct, 40);
  assert.deepEqual(r.body.prices, { 1: { y: 300, h: 250, q: 120 }, 2: { y: "", h: 100, q: 65 } });

  const png = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==";
  assert.equal((await call("POST", "/admin/api/offer-studio/image", { data: png })).status, 400); // no licence confirmation
  assert.equal((await call("POST", "/admin/api/offer-studio/image", { data: "data:text/html;base64,PGI+", licensed: true })).status, 400);
  r = await call("POST", "/admin/api/offer-studio/image", { data: png, licensed: true, kind: "player", name: "a.png" });
  assert.equal(r.status, 200); const id = r.body.id;
  const img = await call("GET", "/admin/api/offer-studio/image/" + id);
  assert.equal(img.status, 200); assert.equal(img.body.headers.get("content-type"), "image/png");
  r = await call("DELETE", "/admin/api/offer-studio/image/" + id, {});
  assert.equal(r.body.images.length, 0);
  assert.equal((await call("GET", "/admin/api/offer-studio/image/" + id)).status, 404);

  const after = (await call("GET", "/admin/api/data")).body;
  assert.deepEqual(after.prices, before.prices); assert.deepEqual(after.servers, before.servers); assert.deepEqual(after.customers, before.customers);
});
