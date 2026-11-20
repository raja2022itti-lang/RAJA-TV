// The guide builder: names reduce to the same key as in the app (GuideKey.kt has the same cases).
import test from "node:test";
import assert from "node:assert/strict";
import { key, time, parse, build } from "../guide/build.mjs";

export const CASES = [
  ["BEIN SPORTS 01 4K", "beinsports1"],
  ["beIN_SPORTS1_DIGITAL_Mono_AR.bein", "beinsports1"],
  ["AR: beIN Sports 1 HD", "beinsports1"],
  ["Bein Sport 1 (G) 4k", "beinsports1"],
  ["beIN_SPORTS_MAX1_DIGITAL_Mono_AR.bein", "beinsportsmax1"],
  ["BEIN SPORTS MAX 1 HD", "beinsportsmax1"],
  ["MBC.1.ae", "mbc1"],
  ["|AR| MBC 1 FHD", "mbc1"],
  ["SA| MBC Drama HD", "mbcdrama"],
  ["KSA.sports.1.ae", "ksasports1"],
  ["SSC 1 HD", "ksasports1"],
  ["Alkass_1_AR.bein", "alkass1"],
  ["ar:.السعودية.1.ae", "السعودية1"],
  ["Rotana Cinema KSA", "rotanacinemaksa"],
];

test("names reduce to one key", () => {
  for (const [name, k] of CASES) assert.equal(key(name), k, name);
});

test("XMLTV time with zone", () => {
  assert.equal(time("20261107180000 +0300"), Date.UTC(2026, 10, 7, 15, 0, 0));
  assert.equal(time("20261107180000"), Date.UTC(2026, 10, 7, 18, 0, 0));
});

test("only now and the next few, Arabic preferred", () => {
  const now = Date.UTC(2026, 10, 7, 18, 0, 0);
  const t = (h, m = 0) => {
    const d = new Date(Date.UTC(2026, 10, 7, h, m));
    return d.toISOString().replace(/[-:T]/g, "").slice(0, 14) + " +0000";
  };
  const xml = `<tv>
  <channel id="beIN_SPORTS1_DIGITAL_Mono_EN.bein"><display-name>beIN SPORTS 1</display-name></channel>
  <channel id="beIN_SPORTS1_DIGITAL_Mono_AR.bein"><display-name>بي ان سبورت 1</display-name></channel>
  <programme start="${t(15)}" stop="${t(16)}" channel="beIN_SPORTS1_DIGITAL_Mono_AR.bein"><title>Old</title></programme>
  <programme start="${t(17, 30)}" stop="${t(19)}" channel="beIN_SPORTS1_DIGITAL_Mono_AR.bein"><title>مباراة &amp; تحليل</title></programme>
  <programme start="${t(19)}" stop="${t(21)}" channel="beIN_SPORTS1_DIGITAL_Mono_AR.bein"><title>بعدها</title></programme>
  <programme start="${t(17, 30)}" stop="${t(19)}" channel="beIN_SPORTS1_DIGITAL_Mono_EN.bein"><title>Match</title></programme>
  <programme start="${t(23)}" stop="${t(23, 30)}" channel="beIN_SPORTS1_DIGITAL_Mono_EN.bein"><title>Late</title></programme>
</tv>`;
  const g = build([parse(xml, now)]);
  const list = g.p[g.keys["beinsports1"]];
  assert.deepEqual(list.map((x) => x[2]), ["مباراة & تحليل", "بعدها"]);
});

test("channels with known wrong data are left out", () => {
  const now = Date.UTC(2026, 10, 7, 18, 0, 0);
  const xml = `<tv><channel id="KSA.sports.1.ae"><display-name>KSA Sports 1</display-name></channel>
  <programme start="20261107173000 +0000" stop="20261107190000 +0000" channel="KSA.sports.1.ae"><title>Scooby-Doo</title></programme></tv>`;
  assert.equal(build([parse(xml, now)]).keys["ksasports1"], undefined);
});

test("commentator: taken from the guide only when a name is written", async () => {
  const { commentatorOf } = await import("../guide/build.mjs");
  assert.equal(commentatorOf("الهلال × النصر\nتعليق: فهد العتيبي"), "فهد العتيبي");
  assert.equal(commentatorOf("مباراة مباشرة بتعليق عصام الشوالي من ملعب المملكة"), "عصام الشوالي");
  assert.equal(commentatorOf("Real Madrid v Barcelona. Commentator: Peter Drury"), "Peter Drury");
  assert.equal(commentatorOf("الهلال × النصر"), null);
  assert.equal(commentatorOf("تعليق 2024"), null);
});
