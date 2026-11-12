// node --test panel/test/schedule.test.mjs
import test from "node:test";
import assert from "node:assert/strict";
import { regionOf, eventOf } from "../schedule/build.mjs";

test("competitions by region; women's and youth left out", () => {
  assert.equal(regionOf("ksa.1"), "sa");
  assert.equal(regionOf("ksa.kings_cup"), "sa");
  assert.equal(regionOf("uae.1"), "gulf");
  assert.equal(regionOf("egy.1"), "gulf");
  assert.equal(regionOf("esp.copa_del_rey"), "eu");
  assert.equal(regionOf("uefa.champions"), "eu");
  assert.equal(regionOf("fifa.worldq.afc"), "world");
  assert.equal(regionOf("eng.w.1"), null);
  assert.equal(regionOf("uefa.u21"), null);
  assert.equal(regionOf("usa.1"), null);
  for (const c of ["uefa.wchampions", "fifa.wworldq.uefa", "esp.copa_de_la_reina", "fifa.friendly_u21", "uefa.euro_u21_qual"]) {
    assert.equal(regionOf(c), null, c);
  }
  assert.equal(regionOf("eng.5"), "eu");
  assert.equal(regionOf("ksa.kings.cup"), "sa");
});

test("an ESPN event in the schedule's short form", () => {
  const e = eventOf({ id: 7, date: "2026-11-08T20:00Z", competitions: [{
    venue: { fullName: "Riyadh Air Metropolitano", address: { city: "Madrid" } }, notes: [{ headline: "Matchday 12" }],
    status: { type: { state: "in", shortDetail: "67'" } },
    competitors: [
      { homeAway: "home", score: "1", team: { id: "1068", displayName: "Atlético Madrid", shortDisplayName: "Atlético", abbreviation: "ATM", color: "cb3524", logo: "https://a.espncdn.com/i/teamlogos/soccer/500/1068.png" } },
      { homeAway: "away", score: "2", team: { displayName: "Barcelona", abbreviation: "BAR", color: "zzz" } },
    ] }] }, "esp.1");
  assert.deepEqual(e, { id: "7", l: "esp.1", ko: Date.parse("2026-11-08T20:00Z"),
    h: { n: "Atlético Madrid", s: "Atlético", a: "ATM", c: "cb3524", i: "1068", lg: "https://a.espncdn.com/i/teamlogos/soccer/500/1068.png" }, a: { n: "Barcelona", s: "", a: "BAR", c: "", i: "", lg: "" },
    st: "in", d: "67'", hs: "1", as: "2", v: "Riyadh Air Metropolitano", vc: "Madrid", r: "Matchday 12" });
  assert.equal(eventOf({ id: 1, competitions: [{ competitors: [] }] }, "x"), null);
});

import { logoOf } from "../schedule/build.mjs";
test("team logo: ESPN's own https link only", () => {
  assert.equal(logoOf({ logo: "https://a.espncdn.com/i/teamlogos/soccer/500/83.png" }), "https://a.espncdn.com/i/teamlogos/soccer/500/83.png");
  assert.equal(logoOf({ logos: [{ href: "https://a.espncdn.com/i/teamlogos/countries/500/ita.png" }] }), "https://a.espncdn.com/i/teamlogos/countries/500/ita.png");
  assert.equal(logoOf({ logo: "http://a.espncdn.com/x.png" }), "");
  assert.equal(logoOf({ logo: "https://evil.example/x.png" }), "");
  assert.equal(logoOf({}), "");
});
