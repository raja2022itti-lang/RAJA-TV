// «استوديو الحملة»: a public page where students make the campaign posters themselves (their own photos, a template,
// a mood, team kit colours, the plans and a discount). It shares the poster engine with the admin page (cut from it
// here, so the two never drift) and knows nothing of customers, servers' links or anything private.
import { PAGE } from "./page.js";

function cut(from, to) {
  const i = PAGE.indexOf(from), j = PAGE.indexOf(to, i);
  return i >= 0 && j > i ? PAGE.slice(i, j) : "";
}
function fn(name) {
  const i = PAGE.indexOf("function " + name + "(");
  if (i < 0) return "";
  const j = PAGE.indexOf("\n}\n", i);
  const k = PAGE.indexOf("\n", i);
  // One-line functions end on their own line.
  return PAGE.slice(i, PAGE.slice(i, k).trim().endsWith("}") ? k + 1 : j + 3);
}
const ENGINE = cut("var DD_THEMES", "// ---- a discount poster (1080") + fn("roundRect") + fn("dFont") + fn("dCover") + fn("fit") + fn("esc");

export const STUDIO_PAGE = `<!doctype html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>استوديو تصميم الحملة</title>
<style>
body{margin:0;background:#0B0B0B;color:#F2F2F2;font-family:-apple-system,"SF Arabic",system-ui,sans-serif}
main{max-width:720px;margin:0 auto;padding:16px}
h1{font-size:22px;color:#F2C14E;margin:8px 0}
.card{background:#151515;border:1px solid #2a2a2a;border-radius:14px;padding:14px;margin-top:12px}
.muted{color:#9a9a9a;font-size:13px}
.row{display:flex;gap:6px;flex-wrap:wrap;margin-top:8px;align-items:center}
.btn{background:#1f1f1f;color:#eee;border:1px solid #333;border-radius:10px;padding:8px 12px;font-size:14px}
.btn.acc{background:#F2C14E;color:#1A1200;border-color:#F2C14E;font-weight:700}
.full{width:100%;margin-top:12px;padding:12px;font-size:16px}
.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin-top:12px}
.grid img{width:100%;border-radius:10px;border:1px solid #333}
</style></head><body><main>
<h1>🎨 استوديو تصميم الحملة</h1>
<div class="muted">ارفع صورك، اختر القالب والنوع وألوان الفريق، والأسعار تنحسب تلقائياً من سعر كل سيرفر.</div>
<div class="card"><b>صورك</b><div class="muted">ارفع أي صورة أو تصميم، وحدّد الوجه بالإطار: هذا الجزء بس اللي يطلع في البوسترات. الصور تبقى في جهازك فقط.</div>
<div class="row"><button class="btn" id="up">📷 أضف صور (<span id="nup">0</span>)</button><button class="btn" id="clr">🗑️ حذف الصور</button><input type="file" id="file" accept="image/*" multiple hidden></div><div class="row" id="thumbs"></div></div>
<div class="card"><b>السيرفر</b><div class="row" id="srv"></div>
<b style="display:block;margin-top:12px">المدة</b><div class="row" id="plans"></div>
<b style="display:block;margin-top:12px">الخصم</b><div class="row"><button class="btn" id="rnd">🎲 عشوائي 1–88%</button><input id="pc" type="range" min="1" max="88" value="50" style="flex:1"><b id="pcv"></b></div></div>
<div class="card"><b>القالب</b><div class="row" id="tpl"></div><b style="display:block;margin-top:12px">النوع</b><div class="row" id="mood"></div>
<b style="display:block;margin-top:12px">وضعية اللاعبين (قالب «لاعبين بوجوهكم»)</b><div class="row" id="pose"></div>
<b style="display:block;margin-top:12px">قمصان اللاعبين (فريق، أو فريقين للمواجهة)</b><div class="row" id="kit"></div></div>
<button class="btn acc full" id="make">🎨 صمّم البوسترات</button>
<div class="grid" id="out"></div>
</main>
<script>
var S = { data: { servers: [], prices: {} } };
var STUDIO_SERVERS = [{ id: 1, name: "السيرفر 1", y: 300, h: 250, q: 120 }, { id: 2, name: "السيرفر 2", y: 150, h: 150, q: 80 }, { id: 3, name: "السيرفر 3", y: "", h: 100, q: 65 }];
` + ENGINE.replace(/<\/script/gi, "<\\/script") + `
cpPrices = function(){ return STUDIO_SERVERS; };
function chips(id, list, isOn, onPick){
  var box = document.getElementById(id); box.innerHTML = "";
  list.forEach(function(it){ var b = document.createElement("button"); b.className = "btn" + (isOn(it.v) ? " acc" : ""); b.textContent = it.t;
    b.onclick = function(){ onPick(it.v); chips(id, list, isOn, onPick); }; box.appendChild(b); });
}
function draw(){
  var sv = [{ v: -1, t: "كل السيرفرات" }].concat(STUDIO_SERVERS.map(function(s){ return { v: s.id, t: s.name }; }));
  chips("srv", sv, function(v){ return cpGet("srv", 1) === v; }, function(v){ cpSet("srv", v); });
  chips("plans", CP_PLANS.map(function(p){ return { v: p[0], t: p[1] }; }), function(v){ return cpGet("plans", ["y", "h", "q"]).indexOf(v) >= 0; },
    function(v){ var on = cpGet("plans", ["y", "h", "q"]); on = on.indexOf(v) >= 0 ? on.filter(function(x){ return x !== v; }) : on.concat([v]); if (on.length) cpSet("plans", on); });
  chips("tpl", [{ v: -1, t: "كل القوالب" }].concat(CP_TPL.map(function(t, i){ return { v: i, t: t }; })), function(v){ return cpGet("tpl", -1) === v; }, function(v){ cpSet("tpl", v); });
  chips("mood", CP_MOODS.map(function(m, i){ return { v: i, t: m.k }; }), function(v){ return cpGet("mood", 2) === v; }, function(v){ cpSet("mood", v); });
  chips("pose", [{ v: -1, t: "منوّعة" }].concat(CP_BODY_POSES.map(function(o, i){ return { v: i, t: o }; })), function(v){ return cpGet("pose", -1) === v; }, function(v){ cpSet("pose", v); });
  chips("kit", [{ v: -1, t: "بدون" }].concat(CP_KITS.map(function(k, i){ return { v: i, t: k.n }; })), function(v){ var on = cpGet("kits", []); return v < 0 ? !on.length : on.indexOf(v) >= 0; },
    function(v){ var on = cpGet("kits", []); on = v < 0 ? [] : on.indexOf(v) >= 0 ? on.filter(function(x){ return x !== v; }) : on.concat([v]).slice(-2); cpSet("kits", on); });
  var rnd = cpGet("rnd", true), pc = document.getElementById("pc");
  document.getElementById("rnd").className = "btn" + (rnd ? " acc" : ""); pc.disabled = rnd; pc.value = cpGet("pc", 50);
  document.getElementById("pcv").textContent = rnd ? "؟" : cpGet("pc", 50) + "%";
  document.getElementById("nup").textContent = cpGet("players", []).length;
}
document.getElementById("rnd").onclick = function(){ cpSet("rnd", !cpGet("rnd", true)); draw(); };
document.getElementById("pc").oninput = function(){ cpSet("pc", +this.value); draw(); };
var file = document.getElementById("file");
document.getElementById("up").onclick = function(){ file.click(); };
document.getElementById("clr").onclick = function(){ cpSet("players", []); cpSet("faces", []); draw(); thumbs(); };
function thumbs(){ cpThumbs(document.getElementById("thumbs"), draw); }
file.onchange = function(){
  var fs = [].slice.call(file.files || []).slice(0, 6);
  Promise.all(fs.map(function(f){ return new Promise(function(done){ var im = new Image(); im.onload = function(){
    var sc = Math.min(1, 1000 / Math.max(im.naturalWidth, im.naturalHeight)), cv = document.createElement("canvas"); cv.width = Math.round(im.naturalWidth * sc); cv.height = Math.round(im.naturalHeight * sc);
    cv.getContext("2d").drawImage(im, 0, 0, cv.width, cv.height); URL.revokeObjectURL(im.src); done(cv.toDataURL("image/jpeg", 0.85)); }; im.onerror = function(){ done(null); }; im.src = URL.createObjectURL(f); }); }))
  .then(function(l){ var old = cpGet("players", []).length, fs0 = cpGet("faces", []).slice(0, old); while (fs0.length < old) fs0.push(null); cpSet("faces", fs0.concat(l.filter(Boolean).map(function(){ return null; })).slice(-6)); cpSet("players", cpGet("players", []).concat(l.filter(Boolean)).slice(-6)); file.value = ""; draw(); thumbs(); });
};
function load(u){ return new Promise(function(d){ var i = new Image(); i.onload = function(){ d(i); }; i.onerror = function(){ d(null); }; i.src = u; }); }
document.getElementById("make").onclick = function(){
  var out = document.getElementById("out"); out.innerHTML = '<div class="muted">جاري التصميم…</div>';
  Promise.all([cpPlayerImgs(), cpArt(), load("/mark.webp")]).then(function(r){
    var sel = cpGet("srv", 1), srv = sel === -1 ? { all: true, name: "كل السيرفرات" } : STUDIO_SERVERS.filter(function(s){ return s.id === sel; })[0] || STUDIO_SERVERS[0];
    var M = CP_MOODS[cpGet("mood", 2)] || CP_MOODS[2], art = cpArtFor(r[1], M.k), tpl = cpGet("tpl", -1), tpls = tpl >= 0 ? [tpl, tpl, tpl] : CP_TPL.map(function(t, i){ return i; });
    var ks = cpGet("kits", []), A = { pics: art.slice().reverse(), crests: [], players: r[0].length ? r[0] : art, cast: [r[1][3], r[1][2]].filter(Boolean),
      faces: r[0], pose: cpGet("pose", -1), kit: ks.length ? CP_KITS[ks[0]] : null, kit2: ks.length > 1 ? CP_KITS[ks[1]] : ks.length ? CP_KITS[(ks[0] + 7) % CP_KITS.length] : null };
    out.innerHTML = "";
    tpls.forEach(function(t, k){
      var pc = cpGet("rnd", true) ? 1 + Math.floor(Math.random() * 88) : cpGet("pc", 50), plans = cpPlans(srv, pc);
      var url = campaignPoster(t, r[2], M, pc, plans, A, Math.floor(Math.random() * 1000) + k).toDataURL("image/jpeg", 0.92);
      var a = document.createElement("a"); a.href = url; a.download = "poster-" + (k + 1) + ".jpg"; var im = document.createElement("img"); im.src = url; a.appendChild(im); out.appendChild(a);
    });
  });
};
draw(); thumbs();
</script></body></html>`;
