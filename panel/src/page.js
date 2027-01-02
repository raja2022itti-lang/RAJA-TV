// The admin page (one file, no outside scripts). Keep it free of backticks and dollar-brace.
export const PAGE = String.raw`<!doctype html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="theme-color" content="#11121D">
<link rel="icon" href="/icon.png">
<link rel="apple-touch-icon" href="/icon.png">
<meta name="robots" content="noindex">
<title>RAJA Panel</title>
<style>
@font-face{font-family:RAJA-kufi;src:url(/offer-fonts/kufi.woff2) format("woff2");font-weight:100 900;font-display:swap}
@font-face{font-family:RAJA-sans;src:url(/offer-fonts/sans.woff2) format("woff2");font-weight:100 900;font-display:swap}
@font-face{font-family:RAJA-amiri;src:url(/offer-fonts/amiri.woff2) format("woff2");font-weight:100 900;font-display:swap}

/* RAJA Panel's look: an ink-blue night, the falcon's gold for what you press, and a colour of its own for each section. */
:root{--bg:#11121D;--s1:#1B1D2C;--s2:#262940;--line:rgba(255,255,255,.09);--acc:#FFCB1F;--on-acc:#1D1400;--t1:#F5F6FC;--t2:#BEC2D8;--t3:#8A8FAB;--red:#FF6476;--gold:#FFB340;--green:#3DDC97;--r:18px;--c:#FFCB1F;--head:RAJA-kufi,-apple-system,"SF Arabic","Segoe UI",Tahoma,sans-serif}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html,body{margin:0;background:var(--bg);color:var(--t1);font:16px/1.55 -apple-system,"SF Arabic",RAJA-sans,"Segoe UI",Tahoma,sans-serif}
body{padding:0 0 calc(92px + env(safe-area-inset-bottom))}
button,input,select,textarea{font:inherit;color:inherit}
button{touch-action:manipulation}
:focus-visible{outline:3px solid var(--acc);outline-offset:2px}
.wrap{max-width:760px;margin:0 auto;padding:16px}
header{position:sticky;top:0;z-index:5;background:rgba(17,18,29,.93);-webkit-backdrop-filter:blur(12px);backdrop-filter:blur(12px)}
header .wrap{display:flex;align-items:center;gap:10px;padding-top:calc(10px + env(safe-area-inset-top));padding-bottom:10px;min-height:58px}
.logo{font-weight:800;font-size:19px;display:flex;align-items:center;gap:8px;direction:ltr}.logo b{color:var(--acc)}
.logo img{height:34px;width:auto}
.brand{display:block;width:200px;max-width:70%;margin:0 auto 4px}
.back{display:flex;align-items:center;gap:6px;background:var(--s2);border:0;border-radius:99px;padding:8px 14px 8px 16px;font-weight:700;font-size:14px;min-height:40px;cursor:pointer}
.sp{flex:1}
h1,h2{font-family:var(--head);line-height:1.4}
h2{font-size:18px;font-weight:800;margin:26px 0 10px}
.muted{color:var(--t2)}.small{font-size:13px}.dim{color:var(--t3)}
.card{background:var(--s1);border-radius:var(--r);padding:16px}
.stack>*+*{margin-top:12px}
.card.stack>code{display:block}
.row{display:flex;gap:8px;align-items:center;flex-wrap:wrap}
label{display:block;font-size:13px;color:var(--t2);margin:0 0 5px}
input,select,textarea{width:100%;background:var(--s2);border:1.5px solid transparent;border-radius:14px;padding:12px 14px;outline:none;min-height:48px}
input:focus,select:focus,textarea:focus{border-color:var(--acc)}
input::placeholder,textarea::placeholder{color:var(--t3)}
input[type=radio],input[type=checkbox]{width:22px;height:22px;min-height:0;padding:0;margin:0;flex:none;accent-color:var(--acc)}
input[type=range]{padding:0;background:none;border:0;accent-color:var(--acc);min-height:40px}
input[type=color]{padding:4px;height:48px}
input[dir=ltr],textarea[dir=ltr]{text-align:left}
textarea{min-height:150px;resize:vertical;font-family:ui-monospace,Menlo,monospace;font-size:14px}
.btn{border:0;border-radius:14px;padding:11px 16px;background:rgba(255,255,255,.09);cursor:pointer;min-height:46px;font-weight:700}
.btn.acc{background:var(--acc);color:var(--on-acc)}
.btn.red{color:var(--red)}
.btn.sm{padding:8px 13px;min-height:40px;font-size:14px;border-radius:12px}
.btn.full{width:100%}
.btn:disabled{opacity:.5}
.btn:active,.tile:active,.num:active,.li:active{transform:scale(.98)}
.hero{position:relative;overflow:hidden;border-radius:24px;padding:18px 20px;margin-bottom:14px;background:var(--c);color:#fff;display:flex;align-items:center;gap:12px}
.hero:before,.hero:after{content:"";position:absolute;border-radius:50%;background:rgba(255,255,255,.14)}
.hero:before{width:170px;height:170px;left:-46px;top:-60px}.hero:after{width:96px;height:96px;left:92px;bottom:-58px}
.hero>*{position:relative;z-index:1}
.hero h1{margin:0;font-size:22px;font-weight:900}.hero p{margin:3px 0 0;font-size:14px;line-height:1.6}
.hero i{font-style:normal;font-size:44px;line-height:1;margin-inline-start:auto}
.hero.ink{color:#1D1400}
.nums{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.num{border:0;border-radius:20px;padding:14px 16px;text-align:start;cursor:pointer;background:var(--k);color:var(--ki,#fff);min-height:92px;display:flex;flex-direction:column;justify-content:space-between}
.num b{font:900 34px/1.1 var(--head)}.num span{font-size:14px;font-weight:700}
.tiles{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.tile{position:relative;overflow:hidden;border:0;border-radius:22px;padding:16px;min-height:138px;text-align:start;cursor:pointer;background:var(--k);color:#fff;display:flex;flex-direction:column;justify-content:flex-end}
.tile:before{content:"";position:absolute;width:120px;height:120px;border-radius:50%;background:rgba(255,255,255,.15);left:-26px;top:-34px}
.tile i{position:absolute;left:14px;top:12px;font-style:normal;font-size:40px;line-height:1}
.tile b{font:900 18px/1.5 var(--head)}.tile span{font-size:13px;line-height:1.5}
.pills{display:flex;gap:8px;overflow-x:auto;scrollbar-width:none;margin:0 -16px 14px;padding:2px 16px}
.pills::-webkit-scrollbar{display:none}
.pill{flex:none;border:0;border-radius:99px;padding:9px 15px;min-height:42px;background:var(--s1);color:var(--t2);font-weight:700;font-size:14px;cursor:pointer;white-space:nowrap}
.pill.on{background:var(--k,var(--acc));color:var(--ki,#fff)}
.pill b{font-weight:800;margin-inline-start:5px}
.seg{display:flex;background:var(--s1);border-radius:16px;padding:4px;gap:4px;margin-bottom:14px}
.seg button{flex:1;border:0;background:none;border-radius:12px;min-height:44px;padding:6px 4px;font-weight:700;font-size:14px;color:var(--t2);cursor:pointer}
.seg button.on{background:var(--c);color:#fff}
.lst{background:var(--s1);border-radius:20px;overflow:hidden}
.li{display:flex;align-items:center;gap:12px;width:100%;border:0;background:none;padding:13px 14px;min-height:60px;text-align:start;cursor:pointer;color:var(--t1);text-decoration:none;font-weight:700}
.li+.li{border-top:1px solid var(--line)}
.li i{flex:none;width:40px;height:40px;border-radius:13px;background:var(--k,var(--s2));display:flex;align-items:center;justify-content:center;font-style:normal;font-size:20px}
.li div{flex:1;min-width:0}.li small{display:block;font-weight:500;font-size:13px;color:var(--t2);line-height:1.5}
.li:after{content:"‹";color:var(--t3);font-size:24px;line-height:1}
.li .n{background:var(--red);color:#2A0308;border-radius:99px;min-width:26px;padding:2px 8px;font-size:13px;font-weight:800;text-align:center}
.cust{display:flex;flex-direction:column;gap:10px}
.cust .top{display:flex;align-items:center;gap:12px}
.av{flex:none;width:46px;height:46px;border-radius:16px;display:flex;align-items:center;justify-content:center;font:900 20px var(--head);background:#1E7F5A;color:#fff}
.k-soon .av{background:#B36A00}.k-off .av{background:#A32B3F}
.cust .nm{font-weight:800;flex:1;min-width:0;line-height:1.5}
.cust .nm span{display:block;font-weight:500;font-size:13px;color:var(--t2);overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.cust .left{display:flex;justify-content:space-between;gap:10px;font-size:14px;background:var(--s2);border-radius:12px;padding:9px 12px}
.cust .left b{color:var(--green)}.k-soon .left b{color:var(--gold)}.k-off .left b{color:var(--red)}
.chip{font-size:12.5px;border-radius:99px;padding:3px 10px;background:rgba(255,255,255,.08);color:var(--t2);white-space:nowrap;font-weight:600}
.chip.ok{background:rgba(61,220,151,.16);border:0;color:var(--green);padding:3px 10px}
.chip.off{background:rgba(255,100,118,.16);color:var(--red)}
.chip.soon{background:rgba(255,179,64,.16);color:var(--gold)}
.kv{font-size:14px;color:var(--t2);display:flex;gap:8px 12px;flex-wrap:wrap;align-items:center}
.kv code,.chip code{color:var(--t1);font-family:ui-monospace,Menlo,monospace;direction:ltr;unicode-bidi:embed}
.acts{display:grid;grid-template-columns:1fr auto auto;gap:8px}
nav.tabs{position:fixed;bottom:0;left:0;right:0;z-index:6;background:#1B1D2C;display:flex;justify-content:center;padding:8px 8px calc(8px + env(safe-area-inset-bottom));box-shadow:0 -10px 30px rgba(0,0,0,.35)}
nav.tabs button{position:relative;flex:1;max-width:150px;background:none;border:0;padding:6px 0 4px;color:var(--t3);font-size:12px;font-weight:700;cursor:pointer;display:flex;flex-direction:column;align-items:center;gap:3px;min-height:54px}
nav.tabs svg{width:25px;height:25px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}
nav.tabs button.on{color:var(--acc)}
nav.tabs button.on svg{fill:rgba(255,203,31,.22)}
nav.tabs em{position:absolute;top:0;left:calc(50% + 6px);font-style:normal;background:var(--red);color:#2A0308;border-radius:99px;min-width:20px;padding:0 5px;font-size:12px;line-height:20px;font-weight:800}
.pgrid{display:grid;grid-template-columns:1fr 1fr;gap:12px}
@media(min-width:620px){.pgrid{grid-template-columns:repeat(3,1fr)}.tiles,.nums{grid-template-columns:repeat(4,1fr)}}
.pt{border:0;background:none;padding:0;cursor:pointer;display:block;width:100%}
.pt img{display:block;width:100%;border-radius:18px;background:var(--s2);aspect-ratio:9/16;object-fit:cover}
.pc .row{margin-top:8px;gap:6px;flex-wrap:nowrap}.pc .btn{flex:1;padding:8px 4px;min-height:42px;font-size:13px}
.view img{display:block;margin:0 auto;max-width:100%;max-height:62vh;border-radius:18px}
.view pre{white-space:pre-line;font:inherit;font-size:14px;background:var(--s2);border-radius:14px;padding:12px;margin:0;max-height:150px;overflow:auto}
details.help,details.fold{background:var(--s1);border-radius:16px;margin-bottom:12px}
details.help{background:none}
details>summary{cursor:pointer;list-style:none;font-weight:700;display:flex;align-items:center;gap:8px;min-height:44px}
details>summary::-webkit-details-marker{display:none}
details.help>summary{font-size:14px;color:var(--t2);min-height:36px}
details.help>div{font-size:14px;color:var(--t2);background:var(--s1);border-radius:14px;padding:12px 14px}
details.fold>summary{padding:8px 16px;min-height:56px}
details.fold>summary:after{content:"⌄";margin-inline-start:auto;font-size:22px;line-height:1;color:var(--t3);transform:translateY(-4px)}
details.fold[open]>summary:after{transform:rotate(180deg) translateY(-2px)}
details.fold>.in{padding:0 16px 16px}
.card details.fold{background:var(--s2)}
.sheet-bg{position:fixed;inset:0;background:rgba(6,6,14,.72);z-index:20;display:flex;align-items:flex-end;justify-content:center}
.sheet{background:var(--s1);border-radius:26px 26px 0 0;width:100%;max-width:760px;max-height:92vh;overflow:auto;padding:12px 16px calc(18px + env(safe-area-inset-bottom))}
.sheet:before{content:"";display:block;width:42px;height:5px;border-radius:9px;background:var(--s2);margin:0 auto 12px}
.sheet h2{margin-top:0}.sheet .card{background:var(--s2)}.sheet .lst{background:var(--s2)}
.sheet .li i{background:var(--s1)}
.toast{position:fixed;left:50%;transform:translateX(-50%);bottom:calc(104px + env(safe-area-inset-bottom));background:var(--t1);color:var(--bg);padding:11px 18px;border-radius:22px;font-weight:700;z-index:30;width:max-content;max-width:90vw;text-align:center}
.err{background:rgba(255,100,118,.14);color:#FFD5DB;border-radius:14px;padding:11px 14px;font-size:14px}
.ok{background:rgba(61,220,151,.13);border-radius:14px;padding:11px 14px;font-size:14px}
.center{min-height:80vh;display:flex;align-items:center;justify-content:center}
.toggle{display:flex;align-items:center;gap:10px;font-size:15px}
.hidden{display:none!important}
.grid2{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.wait{display:flex;align-items:center;gap:12px}
.wait:before{content:"";flex:none;width:22px;height:22px;border-radius:50%;border:3px solid var(--s2);border-top-color:var(--acc);animation:sp 1s linear infinite}
@keyframes sp{to{transform:rotate(360deg)}}
@media(max-width:420px){.grid2{grid-template-columns:1fr}}
@media(prefers-reduced-motion:reduce){*{animation-duration:4s!important;transition:none!important}}
</style>
</head>
<body>
<div id="app"></div>
<script>
"use strict";
var S = { data: null, tab: "home", sec: "", q: "", server: "", status: "" };
var app = document.getElementById("app");

function esc(s){ return String(s == null ? "" : s).replace(/[&<>"']/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;","\"":"&quot;","'":"&#39;"}[c]; }); }
function el(html){ var d = document.createElement("div"); d.innerHTML = html; return d.firstElementChild; }
function toast(msg){ var t = el('<div class="toast">' + esc(msg) + '</div>'); document.body.appendChild(t); setTimeout(function(){ t.remove(); }, 2600); }

function api(path, method, body){
  var opt = { method: method || "GET", headers: {}, credentials: "same-origin" };
  if (body !== undefined){ opt.headers["content-type"] = "application/json"; opt.body = JSON.stringify(body); }
  return fetch("/admin/api/" + path, opt).then(function(r){
    return r.json().catch(function(){ return { ok:false, message:"خطأ في الاتصال (" + r.status + ")" }; }).then(function(j){
      if (r.status === 401 && path !== "login" && path !== "password" && path !== "reset" && path !== "copy-from"){ start(); throw new Error(j.message || "سجّل الدخول"); }
      if (!j.ok) throw new Error(j.message || "صار خطأ");
      return j;
    });
  });
}

function start(){
  api("state").then(function(s){
    if (s.setup) return showSetup();
    if (!s.authed) return showLogin();
    load();
  }).catch(function(e){ app.innerHTML = '<div class="wrap center"><div class="err">' + esc(e.message) + '</div></div>'; });
}

function authScreen(title, sub, button, path){
  app.innerHTML =
    '<div class="wrap center"><form class="card stack" style="width:100%;max-width:420px" id="f">' +
    '<img class="brand" src="/logo.webp" alt="RAJA TV"><div class="logo" style="font-size:24px;justify-content:center">RAJA <b>Panel</b></div>' +
    '<div class="muted">' + sub + '</div>' +
    '<div><label>' + title + '</label><input type="password" id="pw" autocomplete="current-password" required></div>' +
    (path === "setup" ? '<div><label>أعد كتابة كلمة السر</label><input type="password" id="pw2" required></div>' : '') +
    '<div id="e"></div><button class="btn acc full">' + button + '</button>' +
    (path === "login" ? '<button type="button" class="btn full" id="forgot">نسيت كلمة السر؟</button>' : '') + '</form></div>';
  var f = document.getElementById("f");
  if (path === "login") document.getElementById("forgot").onclick = showReset;
  f.onsubmit = function(ev){
    ev.preventDefault();
    var pw = document.getElementById("pw").value, e = document.getElementById("e");
    if (path === "setup" && pw !== document.getElementById("pw2").value){ e.innerHTML = '<div class="err">كلمتا السر غير متطابقتين.</div>'; return; }
    f.querySelector("button").disabled = true;
    api(path, "POST", { password: pw }).then(load).catch(function(x){
      e.innerHTML = '<div class="err">' + esc(x.message) + '</div>'; f.querySelector("button").disabled = false;
    });
  };
  document.getElementById("pw").focus();
}
function showReset(){
  app.innerHTML =
    '<div class="wrap center"><form class="card stack" style="width:100%;max-width:420px" id="f">' +
    '<img class="brand" src="/logo.webp" alt="RAJA TV"><div class="logo" style="font-size:24px;justify-content:center">RAJA <b>Panel</b></div>' +
    '<div class="muted">نسيت كلمة السر؟ اكتب رمز الاسترجاع اللي حطيته في Cloudflare باسم ADMIN_RESET، واختر كلمة سر جديدة. عملاؤك وسيرفراتك ما تتأثر.</div>' +
    '<div><label>رمز الاسترجاع</label><input type="password" id="code" autocomplete="off" required></div>' +
    '<div><label>كلمة السر الجديدة (8 أحرف أو أكثر)</label><input type="password" id="pw" autocomplete="new-password" required></div>' +
    '<div><label>أعد كتابتها</label><input type="password" id="pw2" autocomplete="new-password" required></div>' +
    '<div id="e"></div><button class="btn acc full">تغيير كلمة السر</button>' +
    '<button type="button" class="btn full" id="back">رجوع</button></form></div>';
  var f = document.getElementById("f");
  document.getElementById("back").onclick = showLogin;
  f.onsubmit = function(ev){
    ev.preventDefault();
    var pw = document.getElementById("pw").value, e = document.getElementById("e");
    if (pw !== document.getElementById("pw2").value){ e.innerHTML = '<div class="err">كلمتا السر غير متطابقتين.</div>'; return; }
    f.querySelector("button.acc").disabled = true;
    api("reset", "POST", { code: document.getElementById("code").value.trim(), password: pw }).then(function(){
      toast("تغيّرت كلمة السر. احذف ADMIN_RESET من Cloudflare الحين.");
      return load();
    }).catch(function(x){
      e.innerHTML = '<div class="err">' + esc(x.message) + '</div>'; f.querySelector("button.acc").disabled = false;
    });
  };
  document.getElementById("code").focus();
}
function showSetup(){ authScreen("كلمة سر المدير (8 أحرف أو أكثر)", "أول مرة: اختر كلمة سر للوحة. احفظها، ما تقدر تسترجعها.", "تجهيز اللوحة", "setup"); }
function showLogin(){ authScreen("كلمة سر المدير", "سجّل الدخول لإدارة عملائك.", "دخول", "login"); }

function load(){
  return api("data").then(function(d){ S.data = d; render(); });
}

function counts(){ return S.data.customers.length + ' عميل · ' + S.data.servers.length + ' سيرفر'; }
function serverName(id){ var s = S.data.servers.find(function(x){ return x.id === id; }); return s ? s.name : "—"; }
function expOf(c){ return c.expires || (c.server_exp && c.server_exp !== "never" ? c.server_exp : ""); }
function expText(c){ var e = expOf(c); return e ? e : (c.server_exp === "never" ? "بدون انتهاء" : "—"); }
function statusOf(c){
  if (!c.enabled) return { k:"off", t:"موقوف" };
  var e = expOf(c);
  if (e && e < S.data.today) return { k:"off", t:"منتهي" };
  if (e){
    var days = Math.round((new Date(e) - new Date(S.data.today)) / 86400000);
    if (days <= 7) return { k:"soon", t:"ينتهي بعد " + days + " يوم" };
  }
  return { k:"ok", t:"فعّال" };
}
function ago(ms){
  if (!ms) return "ما دخل بعد";
  var m = Math.floor((Date.now() - ms) / 60000);
  if (m < 1) return "الآن"; if (m < 60) return "قبل " + m + " د";
  var h = Math.floor(m / 60); if (h < 24) return "قبل " + h + " س";
  return "قبل " + Math.floor(h / 24) + " يوم";
}

// ------------------------------------------------------------ the pages: five in the bar, the rest inside them
// Every page: its key, emoji and name. [META]: the bar page it sits under, its colour and one line about it.
var TABS = [["home","🏠","الرئيسية"],["customers","👥","العملاء"],["add","➕","عميل جديد"],["requests","📩","الطلبات"],["posters","🖼️","البوسترات"],["matches","⚽","المباريات"],["fresh","🎬","جديد السيرفرات"],["ads","📣","دعاية"],["offers","🔥","عروض وخصومات"],["discountStudio","🎨","استوديو العروض والخصومات"],["features","✨","ميزات التطبيق"],["servers","🖥️","السيرفرات"],["unknown","❓","أعمال بدون دولة"],["settings","⚙️","المزيد"]];
var META = {
  home: { g: "home", c: "#FFCB1F" }, customers: { g: "customers", c: "#2F6BFF" }, add: { g: "customers", c: "#2F6BFF" }, requests: { g: "requests", c: "#0B7C89" },
  posters: { g: "posters", c: "#7A3FF2" }, matches: { g: "posters", c: "#0B8A50", s: "بوستر لكل مباراة بالقناة والوقت" }, fresh: { g: "posters", c: "#7A3FF2", s: "أحدث الأفلام والمسلسلات" },
  ads: { g: "posters", c: "#C24A05", s: "8 إعلانات لـ RAJA TV" }, offers: { g: "posters", c: "#D3204F", s: "عروض جاهزة ونسبة خصم" },
  discountStudio: { g: "posters", c: "#1767D2", s: "صمّم عرضك بنفسك" }, features: { g: "posters", c: "#0C7F8C", s: "بوستر لكل ميزة مع نصه" },
  servers: { g: "settings", c: "#2F6BFF" }, unknown: { g: "settings", c: "#7A3FF2" }, settings: { g: "settings", c: "#4A5080" }
};
var POSTER_TABS = ["matches", "fresh", "ads", "offers", "discountStudio", "features"];
// The settings, each on a page of its own.
var SECS = { prices: ["💰", "أسعار الاشتراكات", "الأسعار وعرض الجمعة", "#B36A00"], ref: ["🎁", "نظام الولاء", "النسبة ومكافآت الإحالات", "#D3204F"], dl: ["⬇️", "كود ورابط التحميل", "اللي يوصل للعميل في رسالته", "#0B8A50"],
  rel: ["🚀", "إصدارات التطبيق", "تحديثات التلفزيون والجوال", "#7A3FF2"], crash: ["🛠️", "أعطال التطبيق", "آخر توقفات عند العملاء", "#B0342B"], mv: ["📦", "نقل البيانات", "من لوحة قديمة لهذي اللوحة", "#4A5080"], pf: ["🔐", "كلمة سر المدير", "تغيير كلمة السر", "#4A5080"] };
var NAV = [["home", "الرئيسية", '<path d="M3 11.5 12 4l9 7.5"/><path d="M5.5 10v9.5h13V10"/><path d="M10 19.5V14h4v5.5"/>'],
  ["customers", "العملاء", '<circle cx="9" cy="8" r="3.6"/><path d="M2.5 20c.6-4 3-6 6.5-6s5.9 2 6.5 6"/><path d="M16 4.8a3.4 3.4 0 0 1 0 6.5M18.2 14.5c2 .8 3 2.6 3.3 5.5"/>'],
  ["requests", "الطلبات", '<rect x="3" y="5" width="18" height="14" rx="3"/><path d="m4 7.5 8 6 8-6"/>'],
  ["posters", "البوسترات", '<rect x="3.5" y="3.5" width="17" height="17" rx="4"/><circle cx="9" cy="9" r="1.8"/><path d="m4.5 17.5 5-5 3.5 3.5 2.5-2.5 4.5 4.5"/>'],
  ["settings", "المزيد", '<rect x="4" y="4" width="6.5" height="6.5" rx="2"/><rect x="13.5" y="4" width="6.5" height="6.5" rx="2"/><rect x="4" y="13.5" width="6.5" height="6.5" rx="2"/><rect x="13.5" y="13.5" width="6.5" height="6.5" rx="2"/>']];
function tabOf(k){ return TABS.filter(function(t){ return t[0] === k; })[0]; }
// Moving between pages keeps the address, so the phone's back swipe and a refresh stay in the panel.
function readHash(){
  var h = decodeURIComponent(location.hash.slice(1)).split("/");
  S.tab = META[h[0]] ? h[0] : "home"; S.sec = S.tab === "settings" && SECS[h[1]] ? h[1] : "";
}
function go(tab, sec){
  S.tab = tab; S.sec = sec || "";
  try { history.pushState(null, "", "#" + tab + (sec ? "/" + sec : "")); } catch (e) {}
  render(); window.scrollTo(0, 0);
}
window.addEventListener("popstate", function(){
  document.querySelectorAll(".sheet-bg").forEach(function(s){ s.remove(); });
  if (!S.data) return; readHash(); render(); window.scrollTo(0, 0);
});
readHash();
function hero(emoji, title, sub, ink){ return '<div class="hero' + (ink ? ' ink' : '') + '"><div><h1>' + title + '</h1>' + (sub ? '<p>' + sub + '</p>' : '') + '</div><i>' + emoji + '</i></div>'; }
function help(text, title){ return '<details class="help"><summary>ⓘ ' + (title || "كيف تشتغل؟") + '</summary><div>' + text + '</div></details>'; }
function waiting(text){ return '<div class="card muted wait">' + text + '</div>'; }

function render(){
  var m = META[S.tab], sec = S.tab === "settings" && S.sec, root = S.tab === m.g && !sec, nreq = S.data.requests_new || 0, y = window.scrollY, same = S.drawn === S.tab + "/" + S.sec;
  app.innerHTML =
    '<header><div class="wrap">' + (root ? '<div class="logo"><img src="/mark.webp" alt="">RAJA <b>Panel</b></div>' : '<button class="back" id="back"><span aria-hidden="true">→</span> ' + tabOf(m.g)[2] + '</button>') + '<div class="sp"></div>' +
    '<span class="small muted" id="hc">' + counts() + '</span></div></header>' +
    '<main class="wrap" id="main" style="--c:' + (sec ? SECS[S.sec][3] : m.c) + '"></main>' +
    '<nav class="tabs">' + NAV.map(function(t){
      return '<button data-tab="' + t[0] + '" class="' + (m.g === t[0] ? "on" : "") + '"><svg viewBox="0 0 24 24" aria-hidden="true">' + t[2] + '</svg>' + t[1] + (t[0] === "requests" && nreq ? '<em>' + nreq + '</em>' : '') + '</button>';
    }).join("") + '</nav>';
  app.querySelectorAll("nav.tabs button").forEach(function(b){ b.onclick = function(){ go(b.dataset.tab); }; });
  if (!root) document.getElementById("back").onclick = function(){ go(m.g); };
  var main = document.getElementById("main"), tab = S.tab, view = { home: viewHome, customers: viewCustomers, add: viewAdd, requests: viewRequests, posters: viewPosters, matches: viewMatches, fresh: viewFresh, unknown: viewUnknown, ads: viewAds, offers: viewOffers, discountStudio: viewDiscountStudio, features: viewFeatures, servers: viewServers, settings: viewSettings }[tab];
  S.drawn = S.tab + "/" + S.sec;
  if (POSTER_TABS.indexOf(tab) < 0){ view(main); if (same) window.scrollTo(0, y); return; }
  // The poster pages: the way to the other ones on top, and the posters' font loaded before any is drawn.
  main.innerHTML = '<div class="pills" id="pp">' + POSTER_TABS.map(function(k){ var t = tabOf(k); return '<button class="pill' + (k === tab ? ' on" style="--k:' + META[k].c : '') + '" data-go="' + k + '">' + t[1] + ' ' + (k === "discountStudio" ? "الاستوديو" : k === "fresh" ? "الجديد" : k === "offers" ? "عروض" : k === "features" ? "الميزات" : t[2]) + '</button>'; }).join("") + '</div><div id="pv" style="min-width:0">' + waiting("جاري التجهيز…") + '</div>';
  wireGo(main);
  var on = main.querySelector(".pill.on"), bar = document.getElementById("pp"); if (on) bar.scrollLeft = on.offsetLeft - (bar.clientWidth - on.offsetWidth) / 2;
  var pv = document.getElementById("pv"); posterFonts().then(function(){ if (document.body.contains(pv)) view(pv); });
}
function wireGo(root){ root.querySelectorAll("[data-go]").forEach(function(b){ b.onclick = function(){ var k = b.dataset.go.split("/"); if (b.dataset.st != null){ S.status = b.dataset.st; S.q = ""; S.server = ""; } go(k[0], k[1]); }; }); }
function posterTiles(){ return '<div class="tiles">' + POSTER_TABS.map(function(k){ var t = tabOf(k); return '<button class="tile" style="--k:' + META[k].c + '" data-go="' + k + '"><i>' + t[1] + '</i><b>' + (k === "discountStudio" ? "استوديو العروض" : t[2]) + '</b><span>' + META[k].s + '</span></button>'; }).join("") + '</div>'; }
function viewPosters(main){ main.innerHTML = hero("🖼️", "البوسترات", "اختر النوع، وكل بوستر جاهز للنشر في الحالة") + posterTiles(); wireGo(main); }

// ------------------------------------------------------------ home: how things stand, what needs you, and the shortcuts
function viewHome(main){
  var n = { ok: 0, soon: 0, off: 0 }, cs = S.data.customers, soon = [];
  cs.forEach(function(c){ var s = statusOf(c).k; n[s]++; if (s === "soon") soon.push(c); });
  soon.sort(function(a, b){ return expOf(a) < expOf(b) ? -1 : 1; });
  var refs = (S.data.referrals || []).filter(function(r){ return r.status === "pending"; }).length, req = S.data.requests_new || 0, day = "";
  try { day = arDate(dayStr(0)); } catch (e) {}
  var num = function(go1, st, v, t, k, ki){ return '<button class="num" style="--k:' + k + (ki ? ';--ki:' + ki : '') + '" data-go="' + go1 + '"' + (st == null ? '' : ' data-st="' + st + '"') + '><b>' + v + '</b><span>' + t + '</span></button>'; };
  var todo = [];
  if (req) todo.push('<button class="li" data-go="requests"><i style="--k:#0B7C89">📩</i><div>طلبات أفلام ومسلسلات<small>تنتظر ترسلها للمورد</small></div><span class="n">' + req + '</span></button>');
  if (refs) todo.push('<button class="li" data-go="settings/ref"><i style="--k:#D3204F">🎁</i><div>مكافآت إحالة<small>اختر أيام مجانية أو رصيد</small></div><span class="n">' + refs + '</span></button>');
  soon.slice(0, 5).forEach(function(c){ var d = daysLeft(c); todo.push('<button class="li" data-c="' + c.id + '"><i style="--k:#B36A00">⏳</i><div>' + esc(c.name || c.username) + '<small>' + (d === 0 ? "ينتهي اليوم" : d === 1 ? "ينتهي بكرة" : "ينتهي بعد " + d + " أيام") + ' · ' + esc(serverName(c.server_id)) + '</small></div></button>'); });
  main.innerHTML = hero("🦅", "أهلاً بك", (day ? day + "<br>" : "") + (S.data.servers.length ? "عندك " + cs.length + " عميل على " + S.data.servers.length + " سيرفر" : "ابدأ بإضافة سيرفراتك من «المزيد»"), true) +
    '<div class="nums">' + num("customers", "ok", n.ok, "فعّال", "#0B8A50") + num("customers", "soon", n.soon, "ينتهي خلال أسبوع", "#FFB340", "#2A1700") + num("customers", "off", n.off, "منتهي أو موقوف", "#C62F48") + num("requests", null, req, "طلبات جديدة", "#2F6BFF") + '</div>' +
    '<button class="btn acc full" data-go="add" style="margin-top:12px;min-height:54px">➕ أضف عميل جديد</button>' +
    '<h2>يحتاج انتباهك</h2>' + (todo.length ? '<div class="lst">' + todo.join("") + '</div>' + (soon.length > 5 ? '<button class="btn full" data-go="customers" data-st="soon" style="margin-top:8px">كل اللي ينتهون قريباً (' + soon.length + ')</button>' : '') : '<div class="card muted">كل شي تمام، ما فيه شي ينتظرك 👍</div>') +
    '<h2>سوّ بوستر</h2>' + posterTiles();
  wireGo(main);
  main.querySelectorAll("[data-c]").forEach(function(b){ b.onclick = function(){ var c = cs.filter(function(x){ return x.id === +b.dataset.c; })[0]; S.q = c.username; S.status = S.server = ""; go("customers"); }; });
}

// ------------------------------------------------------------ made posters: a grid; a tap opens one large with its buttons
// [o]: name (the files), texts (each poster's message, when it has one).
function posterGrid(box, list, o){
  box.innerHTML = '<div class="pgrid">' + list.map(function(u, i){
    return '<div class="pc"><button class="pt" data-v="' + i + '" aria-label="فتح البوستر ' + (i + 1) + '"><img src="' + u + '" alt="بوستر ' + (i + 1) + '"></button><div class="row"><button class="btn acc" data-s="' + i + '">نشر</button>' + (o.texts && o.texts[i] ? '<button class="btn" data-t="' + i + '">نسخ النص</button>' : '') + '</div></div>'; }).join("") + '</div>';
  var share = function(i){ var t = o.texts && o.texts[i]; if (t) copyText(t); shareCanvases([list[i]], o.name, t); };
  box.querySelectorAll("[data-s]").forEach(function(b){ b.onclick = function(){ share(+b.dataset.s); }; });
  box.querySelectorAll("[data-t]").forEach(function(b){ b.onclick = function(){ copyText(o.texts[+b.dataset.t], b); }; });
  box.querySelectorAll("[data-v]").forEach(function(b){ b.onclick = function(){
    var i = +b.dataset.v, t = o.texts && o.texts[i];
    sheet('<div class="view stack"><img src="' + list[i] + '" alt="">' + (t ? '<pre>' + esc(t) + '</pre>' : '') + '<div class="row"><button class="btn acc" id="vs" style="flex:2">📤 نشر</button>' + (t ? '<button class="btn" id="vt" style="flex:1">نسخ النص</button>' : '') + '<button class="btn" id="vx">إغلاق</button></div></div>', function(sh, close){
      sh.querySelector("#vx").onclick = close; sh.querySelector("#vs").onclick = function(){ share(i); }; if (t) sh.querySelector("#vt").onclick = function(){ copyText(t, this); };
    });
  }; });
}

// ------------------------------------------------------------ the servers' newest titles (WhatsApp posters)
// Five posters each hour from the newest titles, in the style of the app's «جديد الأفلام والمسلسلات» channel:
// the wide picture over the whole poster, the name in gold, the details the server gives, the server's name.
var F = { data: null, posters: [] };
// A title with no picture from its server: the panel finds one for it by name.
function picOf(x){ return "item:" + x.k + ":" + x.id; }
var ART_V = 3;
function artUrl(u){ return "/admin/api/art?v=" + ART_V + "&u=" + encodeURIComponent(u); }
// A picture made into a RAJA TV poster (600×900): the picture filling it, dark at the foot, a gold frame,
// RAJA TV's mark at the top and the title in gold at the foot.
function brandCover(img, logo, x){
  var W = 600, H = 900, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  c.fillStyle = "#070708"; c.fillRect(0, 0, W, H);
  var s = Math.max(W / img.naturalWidth, H / img.naturalHeight), iw = img.naturalWidth * s, ih = img.naturalHeight * s;
  c.drawImage(img, (W - iw) / 2, (H - ih) / 2, iw, ih);
  var g = c.createLinearGradient(0, H * 0.45, 0, H); g.addColorStop(0, "rgba(7,7,8,0)"); g.addColorStop(1, "rgba(7,7,8,.96)"); c.fillStyle = g; c.fillRect(0, 0, W, H);
  var t = c.createLinearGradient(0, 0, 0, 160); t.addColorStop(0, "rgba(7,7,8,.75)"); t.addColorStop(1, "rgba(7,7,8,0)"); c.fillStyle = t; c.fillRect(0, 0, W, 160);
  if (logo){ var lw = 64, lh = lw * (logo.naturalHeight / logo.naturalWidth || 1); c.drawImage(logo, 26, 24, lw, lh); }
  c.direction = "ltr"; c.textAlign = "left"; c.fillStyle = "#FFD000"; c.font = "900 30px -apple-system, system-ui, sans-serif"; c.fillText("RAJA TV", logo ? 100 : 28, 66);
  c.direction = "rtl"; c.textAlign = "center";
  var tg = c.createLinearGradient(0, H - 190, 0, H - 120); tg.addColorStop(0, "#FFE9A0"); tg.addColorStop(0.5, "#FFD000"); tg.addColorStop(1, "#B8860B");
  c.fillStyle = tg; fit(c, x.n, W - 70, 54, "900"); c.fillText(x.n, W / 2, H - 120);
  c.fillStyle = "#FFD000"; c.fillRect(W / 2 - 60, H - 96, 120, 4);
  c.fillStyle = "#fff"; c.font = "700 22px -apple-system, \"SF Arabic\", system-ui, sans-serif"; c.fillText("متوفر الآن على RAJA TV", W / 2, H - 52);
  c.lineWidth = 8; c.strokeStyle = "#FFD000"; roundRect(4, c, 4, W - 8, H - 8, 26); c.stroke();
  var out = cv.toDataURL("image/jpeg", 0.88); cv.width = 1;
  return out;
}
// A picture from the phone for a title: made smaller (600 wide at most) and kept in the panel for that title.
function pickCover(x, done){
  var inp = document.createElement("input"); inp.type = "file"; inp.accept = "image/*";
  inp.onchange = function(){
    var f = inp.files && inp.files[0]; if (!f) return;
    var img = new Image(), url = URL.createObjectURL(f);
    img.onload = function(){
      var w = Math.min(600, img.naturalWidth), h = Math.round(img.naturalHeight * w / img.naturalWidth);
      var cv = document.createElement("canvas"); cv.width = w; cv.height = h; cv.getContext("2d").drawImage(img, 0, 0, w, h);
      cv.width = 1;
      var logo = new Image();
      logo.onload = logo.onerror = function(){
        var branded = brandCover(img, logo.complete && logo.naturalWidth ? logo : null, x);
        URL.revokeObjectURL(url);
        // Made into a RAJA TV poster, always.
        api("cover", "POST", { t: x.n, k: x.k, data: branded }).then(function(){ ART_V = Date.now(); done(); }).catch(function(e){ alert(e.message); });
      };
      logo.src = "/mark.webp";
    };
    img.src = url;
  };
  inp.click();
}
function loadImg(u){
  return new Promise(function(done){ if (!u) return done(null); var i = new Image(); i.onload = function(){ done(i); }; i.onerror = function(){ done(null); }; i.src = artUrl(u); setTimeout(function(){ done(i.complete && i.naturalWidth ? i : null); }, 8000); });
}
// ------------------------------------------------------------ «غير معروف»: Arabic works without a country
var AR_COUNTRIES = [["سعودي","السعودية"],["كويتي","الكويت"],["إماراتي","الإمارات"],["قطري","قطر"],["بحريني","البحرين"],["عماني","عُمان"],
  ["يمني","اليمن"],["عراقي","العراق"],["سوري","سوريا"],["لبناني","لبنان"],["أردني","الأردن"],["فلسطيني","فلسطين"],["مصري","مصر"],
  ["سوداني","السودان"],["ليبي","ليبيا"],["تونسي","تونس"],["جزائري","الجزائر"],["مغربي","المغرب"],["موريتاني","موريتانيا"],
  ["صومالي","الصومال"],["جيبوتي","جيبوتي"],["قمري","جزر القمر"],["خليجي","خليجي (أكثر من دولة خليجية)"],["عربي مشترك","عربي مشترك"]];
function viewUnknown(main){
  main.innerHTML = hero("❓", "أعمال بدون دولة", "حدد دولتها وسنتها وتطلع في قناة «الجديد» عند العملاء") + help('هنا المسلسلات والبرامج العربية الجديدة اللي ما قدرنا نعرف دولتها: لا السيرفر يذكرها في قسمها، ولا لقيناها في ويكيبيديا أو Wikidata. هي أعمال عربية، بس دولتها غير معروفة. حدد دولتها وسنة إنتاجها، وتطلع في قناة «جديد الأفلام والمسلسلات» عند كل العملاء. لو ما تعرفها خلّها، وما يطلع شي غلط.') +
    '<div id="unk" class="stack">' + waiting("جاري التحميل…") + '</div>';
  api("unknown").then(function(r){
    var box = document.getElementById("unk"); if (!box) return;
    var row = function(x, i, group){
      var opts = '<option value="">— الدولة —</option>' + AR_COUNTRIES.map(function(c){ return '<option value="' + c[0] + '"' + (x.country === c[0] ? ' selected' : '') + '>' + c[1] + '</option>'; }).join("");
      return '<div class="card stack"><div><b>' + (x.k === "movie" ? "🎬 " : "📺 ") + esc(x.n) + '</b></div><div class="small muted">' + esc(x.server) + (x.c ? ' · القسم: ' + esc(x.c) : '') + '</div>' +
        '<div class="row" style="gap:8px"><select data-c="' + group + i + '" style="flex:2">' + opts + '</select><input data-y="' + group + i + '" inputmode="numeric" placeholder="سنة الإنتاج" maxlength="4" dir="ltr" value="' + esc(x.year || x.y || "") + '" style="flex:1"></div>' +
        '<button class="btn acc" data-s="' + group + i + '">حفظ</button></div>';
    };
    var h = '';
    h += r.unknown.length ? r.unknown.map(function(x, i){ return row(x, i, "u"); }).join("") : '<div class="card muted">كل الأعمال العربية الجديدة معروفة دولتها 👍</div>';
    if (r.set.length) h += '<h2>تم تحديدها</h2>' + r.set.map(function(x, i){ return row(x, i, "s"); }).join("");
    box.innerHTML = h;
    box.querySelectorAll("button[data-s]").forEach(function(b){ b.onclick = function(){
      var id = b.dataset.s, x = (id[0] === "u" ? r.unknown : r.set)[+id.slice(1)];
      var c = box.querySelector('[data-c="' + id + '"]').value, y = box.querySelector('[data-y="' + id + '"]').value.trim();
      if (y && !/^(19|20)\d\d$/.test(y)){ alert("اكتب السنة بأربعة أرقام، مثل 2025"); return; }
      b.disabled = true; b.textContent = "…";
      api("work-meta", "POST", { t: x.n, k: x.k, country: c, year: y }).then(function(){ viewUnknown(document.getElementById("main")); }).catch(function(e){ b.disabled = false; b.textContent = "حفظ"; alert(e.message); });
    }; });
  }).catch(function(e){ var box = document.getElementById("unk"); if (box) box.innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
}
function viewFresh(main){
  main.innerHTML = hero("🎬", "جديد السيرفرات", "أحدث الأفلام والمسلسلات، وكل بوستر بألوان صورته") +
    '<div id="fres" class="stack"></div><button class="btn full" id="fnow" style="margin-top:12px">🔄 اسحب الجديد الحين</button><div class="small dim" style="margin-top:6px;text-align:center">يتجدد لحاله كل ساعة</div>';
  document.getElementById("fnow").onclick = function(){ loadFresh(true); };
  loadFresh(false);
}
function loadFresh(force){
  var box = document.getElementById("fres");
  box.innerHTML = waiting("جاري سحب الجديد من السيرفرات… (ممكن ياخذ دقيقة)");
  api("fresh" + (force ? "?force=1" : "")).then(function(r){
    F.data = r;
    if (!document.getElementById("fres")) return;
    var missed = (r.missed || []).map(function(m){ return '<div class="small">⚠️ <b>' + esc(m.name) + '</b>: ' + esc(m.why) + '</div>'; }).join("");
    if (!r.servers.length){ box.innerHTML = '<div class="card muted">ما قدرنا نجيب جديد من أي سيرفر.</div>' + (missed ? '<div class="card stack">' + missed + '</div>' : ''); return; }
    // The five newest across the servers.
    var all = [];
    r.servers.forEach(function(s){ s.items.slice(0, 5).forEach(function(x){ all.push({ x: x, s: s }); }); });
    all.sort(function(a, b){ return b.x.at - a.x.at; });
    var five = all.slice(0, 5);
    var logo = new Image();
    logo.onload = logo.onerror = function(){
      Promise.all(five.map(function(o){ return loadImg(o.x.b || o.x.p || picOf(o.x)).then(function(img){ o.img = img; return o.x.b ? loadImg(o.x.p || picOf(o.x)).then(function(p){ o.poster = p; }) : (o.poster = img); }); })).then(function(){
        F.posters = five.map(function(o){ return keep(drawFresh(o, logo.complete && logo.naturalWidth ? logo : null)); });
        var h = '<button class="btn acc full" id="fshare">📤 نشر الـ' + F.posters.length + ' كلها</button><div id="fgrid"></div>';
        if (missed) h += '<div class="card stack">' + missed + '</div>';
        h += '<h2>كل سيرفر لحاله</h2>';
        r.servers.forEach(function(s, k){
          h += '<details class="fold"' + (F.open === k ? ' open' : '') + ' data-k="' + k + '"><summary>🖥️ ' + esc(s.name) + ' <span class="chip">' + s.items.length + '</span>' + (s.app ? '<span class="small muted">من تطبيق عميل</span>' : '') + '</summary><div class="in stack"><button class="btn acc full" data-sv="' + k + '">📤 نشر بوسترات هذا السيرفر</button>' +
            s.items.map(function(x, j){ return '<div class="row small" style="flex-wrap:nowrap"><span style="flex:1;min-width:0">' + (x.k === "movie" ? "🎬" : "📺") + ' <b>' + esc(x.n) + '</b>' + (x.se ? ' · م' + x.se + ' ح' + x.ep : '') + ' <span class="muted">' + esc(x.c || "") + '</span></span>' +
              '<button class="btn sm" data-cv="' + k + ':' + j + '">' + (x.cv ? 'غيّر الصورة' : 'صورة') + '</button>' + (x.cv ? '<button class="btn sm" data-cx="' + k + ':' + j + '" aria-label="حذف الصورة">✕</button>' : '') + '</div>'; }).join("") + '</div></details>';
        });
        box.innerHTML = h;
        posterGrid(document.getElementById("fgrid"), F.posters, { name: "RAJA-TV-new" });
        box.querySelectorAll("details[data-k]").forEach(function(d){ d.ontoggle = function(){ if (d.open) F.open = +d.dataset.k; else if (F.open === +d.dataset.k) F.open = null; }; });
        document.getElementById("fshare").onclick = function(){ shareCanvases(F.posters, "RAJA-TV-new"); };
        var itemOf = function(v){ var p = v.split(":"); return r.servers[+p[0]].items[+p[1]]; };
        box.querySelectorAll("button[data-cv]").forEach(function(b){ b.onclick = function(){ pickCover(itemOf(b.dataset.cv), function(){ loadFresh(false); }); }; });
        box.querySelectorAll("button[data-cx]").forEach(function(b){ b.onclick = function(){
          var x = itemOf(b.dataset.cx);
          api("cover?t=" + encodeURIComponent(x.n) + "&k=" + x.k, "DELETE", {}).then(function(){ ART_V = Date.now(); loadFresh(false); }).catch(function(e){ alert(e.message); });
        }; });
        box.querySelectorAll("button[data-sv]").forEach(function(b){ b.onclick = function(){
          var s = r.servers[+b.dataset.sv];
          b.disabled = true; b.textContent = "…";
          Promise.all(s.items.slice(0, 5).map(function(x){ return loadImg(x.b || x.p || picOf(x)).then(function(img){ return loadImg(x.p || picOf(x)).then(function(p){ return keep(drawFresh({ x: x, s: s, img: img, poster: p }, logo)); }); }); }))
            .then(function(list){ b.disabled = false; b.textContent = "📤 نشر بوسترات هذا السيرفر"; shareCanvases(list, "RAJA-TV-" + s.name); });
        }; });
      });
    };
    logo.src = "/mark.webp";
  }).catch(function(e){ box.innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
}
// ---- the posters' colours: twelve bright palettes (three-colour background, three accents), dealt so that the posters
// of one set never share one. g: background from top to foot; ink/sub: text; a, b, p: accents (on, po: ink on a and p).
var PF = "RAJA-kufi, -apple-system, \"SF Arabic\", \"Geeza Pro\", system-ui, sans-serif";
var PAL = [
  { n: "غروب", g: ["#FF6B35", "#E02D6B", "#4F1A94"], ink: "#FFFFFF", sub: "#FFE6DA", a: "#FFE14D", on: "#4A0A3C", b: "#4FE8DA", p: "#3A1187", po: "#FFFFFF", card: "rgba(48,8,70,.42)", t: ["#FFFFFF", "#FFF0A8"] },
  { n: "ملعب", g: ["#10AE57", "#067A49", "#03352E"], ink: "#FFFFFF", sub: "#D5F8E3", a: "#FFF04D", on: "#05382C", b: "#7CF0FF", p: "#FF4B3E", po: "#FFFFFF", card: "rgba(0,40,30,.42)", t: ["#FFFFFF", "#F4FF9E"] },
  { n: "نيون", g: ["#3B0CA8", "#8A12C9", "#F72585"], ink: "#FFFFFF", sub: "#EBDDFF", a: "#4DF3FF", on: "#1A0650", b: "#FFE14D", p: "#3DFFB0", po: "#1A0650", card: "rgba(22,4,70,.45)", t: ["#FFFFFF", "#A8F8FF"] },
  { n: "بحر", g: ["#139FE0", "#0A5FD0", "#071A62"], ink: "#FFFFFF", sub: "#D6EEFF", a: "#FFD84D", on: "#0A1C5E", b: "#FF8CC3", p: "#FF4D6D", po: "#FFFFFF", card: "rgba(4,20,80,.42)", t: ["#FFFFFF", "#FFEFA6"] },
  { n: "برتقال", light: 1, g: ["#FFDB45", "#FFB224", "#FF7F1F"], ink: "#2A0F00", sub: "#4F2503", a: "#C9153F", on: "#FFFFFF", b: "#0B6E78", p: "#33117A", po: "#FFFFFF", card: "rgba(255,255,255,.78)", t: ["#2A0F00", "#5C1400"] },
  { n: "توت", g: ["#F43F7F", "#B8158F", "#380B85"], ink: "#FFFFFF", sub: "#FFDDEB", a: "#FFF04D", on: "#4A0A5C", b: "#5CF2E3", p: "#4B17C9", po: "#FFFFFF", card: "rgba(50,4,80,.42)", t: ["#FFFFFF", "#FFF4A3"] },
  { n: "فيروز", g: ["#0BAF95", "#0B7FA8", "#0A2A62"], ink: "#FFFFFF", sub: "#D3FBF3", a: "#FFD166", on: "#08284F", b: "#FF9DBB", p: "#F9426B", po: "#FFFFFF", card: "rgba(4,30,70,.42)", t: ["#FFFFFF", "#FFEDB8"] },
  { n: "نار", g: ["#FF5A2B", "#D8122C", "#54061E"], ink: "#FFFFFF", sub: "#FFE0D6", a: "#FFE14D", on: "#5A0620", b: "#FFFFFF", p: "#FFFFFF", po: "#C4102C", card: "rgba(60,0,16,.42)", t: ["#FFFFFF", "#FFEC8F"] },
  { n: "ورق", light: 1, g: ["#FFF9EC", "#FFEFD2", "#FFDFB2"], ink: "#1B1740", sub: "#4B4673", a: "#F2452A", on: "#FFFFFF", b: "#0B9B72", p: "#5B4BFF", po: "#FFFFFF", card: "#FFFFFF", t: ["#1B1740", "#3A2FA0"] },
  { n: "ليلك", g: ["#8D5BFA", "#6231DE", "#1F0E63"], ink: "#FFFFFF", sub: "#E9DFFF", a: "#C6FF3D", on: "#1F0E5C", b: "#FF9ADF", p: "#FF4FA0", po: "#FFFFFF", card: "rgba(24,8,80,.42)", t: ["#FFFFFF", "#E3FFA3"] },
  { n: "ليمون", light: 1, g: ["#DDFF5C", "#79E66F", "#17B077"], ink: "#04301F", sub: "#0A4630", a: "#04301F", on: "#DDFF5C", b: "#5A2BE0", p: "#E8286A", po: "#FFFFFF", card: "rgba(255,255,255,.72)", t: ["#04301F", "#0A5A3A"] },
  { n: "ليل الصقر", g: ["#1F2C78", "#43208A", "#120C33"], ink: "#FFFFFF", sub: "#DCDDFF", a: "#FFCB1F", on: "#1D1400", b: "#3DE0E8", p: "#FF3F6C", po: "#FFFFFF", card: "rgba(8,6,40,.5)", t: ["#FFF3B8", "#FFC61A"] }
];
var PX = PAL[0], AD_V = 4;
function palette(i){ if (i == null) i = Math.floor(Math.random() * PAL.length); PX = PAL[((i % PAL.length) + PAL.length) % PAL.length]; return PX; }
// The next palette, never one already used in the same set.
function dealPal(seen, used){ var k, n = 0; do { k = adDeal(seen, "pal", PAL.length); } while (used[k] && n++ < 40); used[k] = 1; return k; }
function pa(al){ return hexA(PX.a, al); }
function inkOn(hex){ return lum(hex) > 150 ? (PX.light ? "#1B1230" : PX.on === "#FFFFFF" ? "#1B1230" : PX.on) : "#FFFFFF"; }
// The three accents in turn, so rows and tiles are not all one colour.
function acc(i){ return [PX.a, PX.b, PX.p][i % 3]; }
function tgrad(c, y0, y1){ var g = c.createLinearGradient(0, y0, 0, y1); g.addColorStop(0, PX.t[0]); g.addColorStop(1, PX.t[1]); return g; }
function pfont(c, size, weight){ c.font = (weight || "900") + " " + size + "px " + PF; }
function soft(c, on){ c.shadowColor = on && !PX.light ? "rgba(0,0,0,.38)" : "transparent"; c.shadowBlur = on ? 22 : 0; c.shadowOffsetY = on ? 6 : 0; }
// The panel's Arabic poster font, loaded before anything is drawn (a canvas does not wait for it).
var FONTS_READY = null;
function posterFonts(){
  if (!FONTS_READY) FONTS_READY = !document.fonts ? Promise.resolve() : Promise.race([
    Promise.all(["900", "700"].map(function(w){ return document.fonts.load(w + " 40px RAJA-kufi", "رجا 150"); })).catch(function(){}),
    new Promise(function(d){ setTimeout(d, 4000); })]);
  return FONTS_READY;
}
// Real scenes for the ads (small copies of the owner's own pictures), loaded once.
var AD_ART = ["stadium", "cinema", "race", "riyadh", "ramadan", "family", "lounge", "eid", "green"], AD_ART_READY = null;
// The scenes that suit each advertising subject, in the subjects' order.
var AD_SCENE = [["family", "lounge"], ["stadium", "green"], ["cinema"], ["lounge", "cinema"], ["family"], ["lounge", "race"], ["stadium", "race", "lounge"], ["lounge", "family"], ["cinema", "lounge"], ["lounge", "cinema"], ["lounge", "family"],
  ["cinema", "stadium", "family"], ["cinema", "stadium", "family"], ["family", "lounge"], ["stadium", "race"], ["ramadan"], ["eid"], ["eid"], ["riyadh"], ["riyadh"], ["race", "cinema"], ["lounge", "family"], ["lounge", "cinema"]];
function adArt(){
  if (!AD_ART_READY) AD_ART_READY = Promise.all(AD_ART.map(function(n){ return new Promise(function(d){
    var i = new Image(); i.onload = function(){ d([n, i]); }; i.onerror = function(){ d([n, null]); }; i.src = "/ad-art/" + n + ".webp"; setTimeout(function(){ d([n, i.complete && i.naturalWidth ? i : null]); }, 8000);
  }); })).then(function(l){ var o = {}; l.forEach(function(x){ o[x[0]] = x[1]; }); return o; });
  return AD_ART_READY;
}
function star(c, x, y, r1, r2, n, rot){
  c.beginPath(); for (var i = 0; i < n * 2; i++){ var r = i % 2 ? r2 : r1, an = (rot || 0) + i * Math.PI / n; c[i ? "lineTo" : "moveTo"](x + Math.cos(an) * r, y + Math.sin(an) * r); } c.closePath();
}
// The falcon on its dark round badge, so it stays clear on every colour. [w]: the falcon's width.
function mark(c, logo, x, y, w){
  if (!logo) return;
  var h = w * (logo.naturalHeight / logo.naturalWidth || 1), cx = x + w / 2, cy = y + h / 2, r = w * 0.66;
  c.save(); c.shadowColor = "rgba(0,0,0,.35)"; c.shadowBlur = 26; c.shadowOffsetY = 8; c.fillStyle = "#15131F"; c.beginPath(); c.arc(cx, cy, r, 0, Math.PI * 2); c.fill(); c.restore();
  c.lineWidth = Math.max(4, w * 0.035); c.strokeStyle = "#FFCB1F"; c.beginPath(); c.arc(cx, cy, r, 0, Math.PI * 2); c.stroke();
  c.drawImage(logo, x, y, w, h);
}
// A picture filling a box, its middle kept.
function fillImg(c, img, x, y, w, h){
  var s = Math.max(w / img.naturalWidth, h / img.naturalHeight), iw = img.naturalWidth * s, ih = img.naturalHeight * s;
  c.save(); c.beginPath(); c.rect(x, y, w, h); c.clip(); c.drawImage(img, x + (w - iw) / 2, y + (h - ih) / 2, iw, ih); c.restore();
}
// ---- advertising posters (1080×1920)
var AD_THEME = 0;
function adBase(c, W, H){
  var t = AD_THEME % 12, i, j, g, r = ddRng(t * 7 + PAL.indexOf(PX) * 13 + 3), w = PX.light ? "rgba(255,255,255," : "rgba(255,255,255,", soft1 = PX.light ? 0.45 : 0.10;
  g = c.createLinearGradient(W * 0.15, 0, W * 0.85, H); g.addColorStop(0, PX.g[0]); g.addColorStop(0.5, PX.g[1]); g.addColorStop(1, PX.g[2]); c.fillStyle = g; c.fillRect(0, 0, W, H);
  // Two soft lights in the accents, on every background.
  var glow = function(x, y, rad, col, al){ var q = c.createRadialGradient(x, y, 10, x, y, rad); q.addColorStop(0, hexA(col, al)); q.addColorStop(1, hexA(col, 0)); c.fillStyle = q; c.fillRect(x - rad, y - rad, rad * 2, rad * 2); };
  // (as light, not as paint: two strong colours laid over each other turn grey)
  c.save(); if (!PX.light) c.globalCompositeOperation = "screen"; glow(W * (r() < 0.5 ? 0.05 : 0.95), H * 0.16, 720, PX.b, PX.light ? 0.16 : 0.34); glow(W * (r() < 0.5 ? 0.1 : 0.9), H * 0.72, 760, PX.a, PX.light ? 0.10 : 0.22); c.restore();
  var deco = PX.light ? ["#FFFFFF", "#FFFFFF", "#FFFFFF"] : [PX.a, PX.b, PX.p];
  c.save();
  if (t === 0){ // big overlapping discs
    if (!PX.light) c.globalCompositeOperation = "screen"; [[0.92, 0.10, 330, deco[1]], [0.04, 0.30, 250, deco[2]], [0.98, 0.62, 280, deco[0]], [0.02, 0.86, 340, deco[1]]].forEach(function(o){ c.globalAlpha = PX.light ? 0.34 : 0.26; c.fillStyle = o[3]; c.beginPath(); c.arc(W * o[0], H * o[1], o[2], 0, 7); c.fill(); });
  } else if (t === 1){ // sun rays from the foot
    c.translate(W / 2, H * 0.62); for (i = 0; i < 24; i += 2){ c.fillStyle = w + soft1 + ")"; c.beginPath(); c.moveTo(0, 0); c.arc(0, 0, 1700, i * Math.PI / 12, (i + 1) * Math.PI / 12); c.closePath(); c.fill(); }
  } else if (t === 2){ // slanted ribbons in the three accents
    [[-0.05, 60, deco[0]], [0.05, 26, deco[1]], [0.11, 90, deco[2]], [0.74, 70, deco[1]], [0.83, 28, deco[0]]].forEach(function(o){ c.save(); c.globalAlpha = 0.5; if (!PX.light) c.globalCompositeOperation = "screen"; c.translate(W / 2, H * o[0] + 160); c.rotate(-0.42); c.fillStyle = o[2]; c.fillRect(-1300, 0, 2600, o[1]); c.restore(); });
  } else if (t === 3){ // confetti
    for (i = 0; i < 120; i++){ var fy = r() * H, fx0 = r() * W; if (fy > 270 && fy < 660 && fx0 > 70 && fx0 < W - 70) continue; c.save(); c.globalAlpha = 0.75; c.translate(fx0, fy); c.rotate(r() * 6); c.fillStyle = [PX.a, PX.b, PX.p, "#FFFFFF"][Math.floor(r() * 4)]; if (i % 3) c.fillRect(-9, -5, 18 + r() * 14, 9); else { c.beginPath(); c.arc(0, 0, 6 + r() * 7, 0, 7); c.fill(); } c.restore(); }
  } else if (t === 4){ // checks fading down from the top and up from the foot
    for (j = 0; j < 7; j++) for (i = 0; i < 12; i++) if ((i + j) % 2){ c.fillStyle = w + (soft1 * 1.5 * (1 - j / 7)) + ")"; c.fillRect(i * 90, j * 90, 90, 90); c.fillRect(i * 90, H - (j + 1) * 90, 90, 90); }
  } else if (t === 5){ // rings
    c.lineWidth = 26; for (i = 1; i < 9; i++){ c.strokeStyle = i % 3 === 0 ? hexA(PX.a, 0.28) : w + soft1 + ")"; c.beginPath(); c.arc(W * 0.5, H * 0.40, i * 150, 0, 7); c.stroke(); }
  } else if (t === 6){ // halftone growing to one corner
    for (j = 0; j < 40; j++) for (i = 0; i < 23; i++){ var dd = (i / 23 + j / 40) / 2, rr = Math.max(0, 15 * (dd - 0.35) * 2.2); if (rr > 1){ c.fillStyle = hexA(PX.b, 0.38); c.beginPath(); c.arc(i * 48 + (j % 2) * 24, j * 48, rr, 0, 7); c.fill(); } }
  } else if (t === 7){ // three waves at the head and the foot
    [[PX.p, 250, 0.95], [PX.b, 170, 0.95], [PX.a, 90, 1]].forEach(function(o, k){ c.globalAlpha = o[2]; c.fillStyle = o[0]; [0, 1].forEach(function(f){ c.beginPath(); c.moveTo(0, f ? H : 0); for (var x = 0; x <= W; x += 20) c.lineTo(x, (f ? H - o[1] * 0.8 : o[1] * 0.8) + Math.sin(x / 170 + k * 1.3 + f * 2) * 44); c.lineTo(W, f ? H : 0); c.closePath(); c.fill(); }); });
  } else if (t === 8){ // stage lights
    if (!PX.light) c.globalCompositeOperation = "screen"; [[0.12, -0.42, deco[1]], [0.36, -0.16, deco[0]], [0.64, 0.16, deco[2]], [0.88, 0.42, deco[1]]].forEach(function(o){ c.save(); c.translate(W * o[0], -60); c.rotate(-o[1]); var q = c.createLinearGradient(0, 0, 0, 1500); q.addColorStop(0, hexA(o[2], 0.5)); q.addColorStop(1, hexA(o[2], 0)); c.fillStyle = q; c.beginPath(); c.moveTo(-30, 0); c.lineTo(30, 0); c.lineTo(260, 1500); c.lineTo(-260, 1500); c.closePath(); c.fill(); c.restore(); });
  } else if (t === 9){ // honeycomb, some cells filled
    var hr = 84, hw = hr * Math.sqrt(3); c.lineWidth = 4;
    for (j = 0; j * hr * 1.5 < H + hr; j++) for (i = -1; i * hw < W + hw; i++){ var hx = i * hw + (j % 2 ? hw / 2 : 0), hy = j * hr * 1.5; c.beginPath(); for (var k2 = 0; k2 < 6; k2++){ var an = Math.PI / 6 + k2 * Math.PI / 3; c[k2 ? "lineTo" : "moveTo"](hx + (hr - 5) * Math.cos(an), hy + (hr - 5) * Math.sin(an)); } c.closePath(); if (r() < 0.14){ c.fillStyle = hexA(acc(Math.floor(r() * 3)), 0.32); c.fill(); } else { c.strokeStyle = w + soft1 + ")"; c.stroke(); } }
  } else if (t === 10){ // flowing lines
    c.lineWidth = 9; for (i = 0; i < 13; i++){ c.strokeStyle = hexA(i % 2 ? PX.b : PX.a, 0.24); c.beginPath(); for (var xw = 0; xw <= W; xw += 20) c[xw ? "lineTo" : "moveTo"](xw, 120 + i * 150 + Math.sin(xw / 150 + i * 0.7) * 60); c.stroke(); }
  } else { // loose shapes: triangles, rings, bars, plus signs
    for (i = 0; i < 30; i++){ var sx = r() * W, sy = r() * H, col = acc(i), z = 26 + r() * 34; if (sy > 250 && sy < 690 && sx > 60 && sx < W - 60) continue; c.save(); c.globalAlpha = 0.55; c.translate(sx, sy); c.rotate(r() * 6); c.fillStyle = c.strokeStyle = col; c.lineWidth = 12;
      if (i % 4 === 0){ c.beginPath(); c.moveTo(0, -z); c.lineTo(z, z); c.lineTo(-z, z); c.closePath(); c.fill(); } else if (i % 4 === 1){ c.beginPath(); c.arc(0, 0, z, 0, 7); c.stroke(); } else if (i % 4 === 2){ roundRect(-z * 1.4, c, -9, z * 2.8, 18, 9); c.fill(); } else { c.fillRect(-z, -7, z * 2, 14); c.fillRect(-7, -z, 14, z * 2); } c.restore(); }
  }
  c.restore();
}
function adHead(c, W, logo, title, sub){
  mark(c, logo, W / 2 - 75, 78, 150);
  c.direction = "rtl"; c.textAlign = "center"; c.textBaseline = "alphabetic";
  soft(c, 1); c.fillStyle = tgrad(c, 310, 420); fit(c, title, W - 120, 108, "900"); c.fillText(title, W / 2, 410);
  if (sub){ c.fillStyle = PX.ink; fit(c, sub, W - 140, 44, "700"); c.fillText(sub, W / 2, 490); }
  soft(c, 0);
}
function adFoot(c, W, H, line){
  c.save(); c.shadowColor = "rgba(0,0,0,.28)"; c.shadowBlur = 30; c.shadowOffsetY = 10; c.fillStyle = PX.a; roundRect(60, c, H - 236, W - 120, 132, 66); c.fill(); c.restore();
  c.fillStyle = PX.on; c.textAlign = "center"; c.direction = "rtl"; fit(c, line, W - 200, 50, "900"); c.fillText(line, W / 2, H - 152);
  c.fillStyle = PX.light && lum(PX.g[2]) < 150 ? "#FFFFFF" : PX.light ? PX.ink : "#FFFFFF"; pfont(c, 32, "800"); c.direction = "ltr"; c.fillText("RAJA TV", W / 2, H - 46); c.direction = "rtl";
}
function adWall(imgs, logo, title, sub, foot, labels){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  adBase(c, W, H); adHead(c, W, logo, title, sub);
  var cols = 3, pw = 300, ph = 450, gap = 30, x0 = (W - cols * pw - (cols - 1) * gap) / 2, y0 = 560;
  imgs.slice(0, 6).forEach(function(img, i){
    var x = x0 + (i % cols) * (pw + gap), y = y0 + Math.floor(i / cols) * (ph + 70);
    c.save(); roundRect(x, c, y, pw, ph, 20); c.clip(); if (img) c.drawImage(img, x, y, pw, ph); else { c.fillStyle = "#1c1c20"; c.fillRect(x, y, pw, ph); } c.restore();
    c.lineWidth = 4; c.strokeStyle = "rgba(255,208,0,.8)"; roundRect(x, c, y, pw, ph, 20); c.stroke();
    if (labels && labels[i]){ c.fillStyle = "#fff"; c.textAlign = "center"; fit(c, labels[i], pw, 26, "700"); c.fillText(labels[i], x + pw / 2, y + ph + 40); }
  });
  adFoot(c, W, H, foot);
  return cv;
}
function adMatches(list, logo){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  adBase(c, W, H); adHead(c, W, logo, "مباريات الليلة", arDate(dayStr(0)));
  list.slice(0, 7).forEach(function(m, i){
    var y = 560 + i * 150;
    c.fillStyle = "#121214"; roundRect(60, c, y, W - 120, 126, 24); c.fill();
    c.lineWidth = 2; c.strokeStyle = "rgba(255,208,0,.35)"; roundRect(60, c, y, W - 120, 126, 24); c.stroke();
    c.direction = "rtl"; c.textAlign = "right"; c.fillStyle = "#fff"; fit(c, m.home.ar + "  ×  " + m.away.ar, 620, 40, "800"); c.fillText(m.home.ar + "  ×  " + m.away.ar, W - 100, y + 58);
    c.fillStyle = "#aaa"; fit(c, (m.channels && m.channels[0]) || m.league_ar, 620, 26, "600"); c.fillText((m.channels && m.channels[0]) || m.league_ar, W - 100, y + 100);
    c.textAlign = "left"; c.fillStyle = "#FFD000"; c.font = "900 46px -apple-system, \"SF Arabic\", system-ui, sans-serif"; c.fillText(arTime(m.time), 100, y + 78);
  });
  adFoot(c, W, H, "شاهدها كلها على RAJA TV ⚽");
  return cv;
}
function adSubscribe(imgs, logo, code){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  adBase(c, W, H);
  // A slanted strip of posters behind.
  c.save(); c.globalAlpha = 0.35; c.translate(W / 2, 1000); c.rotate(-0.18);
  imgs.slice(0, 8).forEach(function(img, i){ if (img) c.drawImage(img, -1300 + i * 330, -240, 300, 450); });
  c.restore();
  var g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, "rgba(7,7,8,.2)"); g.addColorStop(0.75, "rgba(7,7,8,.95)"); c.fillStyle = g; c.fillRect(0, 0, W, H);
  adHead(c, W, logo, "اشترك الحين", "قنوات · أفلام · مسلسلات · مباريات");
  c.direction = "rtl"; c.textAlign = "center"; c.fillStyle = "#fff";
  ["✓  كل القنوات الرياضية بجودة عالية", "✓  أحدث الأفلام والمسلسلات أول بأول", "✓  جدول المباريات والقنوات الناقلة", "✓  تطبيق للتلفزيون والجوال"].forEach(function(t, i){
    fit(c, t, W - 160, 44, "700"); c.fillText(t, W / 2, 1180 + i * 90);
  });
  if (code){ c.fillStyle = "#FFD000"; fit(c, "كود التحميل في Downloader: " + code, W - 140, 46, "900"); c.fillText("كود التحميل في Downloader: " + code, W / 2, 1580); }
  adFoot(c, W, H, "راسلنا للاشتراك 📩");
  return cv;
}
// ---- «دعاية»: eight advertising posters, made again every hour, each hour in another order, with other titles
// and other wording, from the servers' newest titles and the day's matches.
var A = { hour: -1, ads: [], extra: 0 };
// Back to the page after a while (Safari stops timers in the background): a new hour gets its new posters.
document.addEventListener("visibilitychange", function(){
  if (!document.hidden && document.getElementById("ares") && A.hour !== Math.floor(Date.now() / 3600000)) makeAds();
});
function rot(list, k){ if (!list.length) return list; k = k % list.length; return list.slice(k).concat(list.slice(0, k)); }
function pick(list, hour){ return list[hour % list.length]; }
// ------------------------------------------------------------ «عروض»: a special offer and the prices
// Each press of «عرض جديد» brings the next of the offers (all of them come once before any comes back),
// in another look and background, with the prices poster beside it.
var OF = { ads: [] };
var OFFER_KINDS = [["ready", "عروض جاهزة"], ["all", "خصم على الكل"], ["camp", "حملة السيرفرات"]];
function viewOffers(main){
  if (!OFFER_KINDS.some(function(k){ return k[0] === S.offer; })) S.offer = "ready";
  main.innerHTML = hero("🔥", "عروض وخصومات", "اختر النوع، صمّم، وانشر") +
    '<div class="seg" id="ofk">' + OFFER_KINDS.map(function(k){ return '<button data-k="' + k[0] + '" class="' + (k[0] === S.offer ? "on" : "") + '">' + k[1] + '</button>'; }).join("") + '</div>' +
    (S.offer === "all" ? discountCard() : S.offer === "camp" ? campaignCard() : help("6 عروض كل مرة من أكثر من 1200 عرض، وما يتكرر عرض إلا بعد ما تطلع كلها. الأسعار من «المزيد» ← «أسعار الاشتراكات».", "من وين تجي العروض؟")) +
    '<div id="ores" class="stack" style="margin-top:14px"></div>';
  main.querySelectorAll("#ofk button").forEach(function(b){ b.onclick = function(){ S.offer = b.dataset.k; viewOffers(main); }; });
  wireCampaign(); wireDiscount();
  if (OF.ads.length && OF.mode === S.offer) showOffers(); else if (S.offer === "ready"){ document.getElementById("ores").innerHTML = waiting("جاري تصميم العروض…"); makeOffers(); }
}
// ---- «خصم على جميع الاشتراكات»: one percentage (50 to 88) taken off every plan's price, with its posters and message.
function discountPct(){ var v = 70; try { v = +localStorage.getItem("discountPct") || 70; } catch (e) {} return Math.min(88, Math.max(50, Math.round(v))); }
var DISCOUNT_FOR = [["24", "24 ساعة"], ["48", "48 ساعة"], ["72", "3 أيام"], ["168", "أسبوع"], ["336", "أسبوعين"], ["720", "شهر"]];
function discountFor(){ var v = "24"; try { v = localStorage.getItem("discountFor") || "24"; } catch (e) {} return DISCOUNT_FOR.some(function(d){ return d[0] === v; }) ? v : "24"; }
// «العرض لمدة 24 ساعة فقط» and when it ends, counted from now («ينتهي الأحد 4:30 م»).
function discountWhen(){
  var h = +discountFor(), name = DISCOUNT_FOR.filter(function(d){ return d[0] === String(h); })[0][1];
  var end = new Date(Date.now() + h * 3600000), at = "";
  try { at = end.toLocaleString("ar-EG", { weekday: "long", day: "numeric", month: "long", hour: "numeric", minute: "2-digit" }); } catch (e) {}
  return { span: "العرض لمدة " + name + " فقط", end: at ? "ينتهي " + at : "" };
}
function discountPlans(pc){
  var P = S.data.prices || {};
  return [["سنة", +P.year || 150], ["6 شهور", +P.half || 100], ["3 شهور", +P.quarter || 65]].map(function(p){
    return { name: p[0], old: p[1], now: Math.max(1, Math.round(p[1] * (100 - pc) / 100)) };
  });
}
function discountCard(){
  var pc = discountPct();
  return '<div class="card"><b>🏷️ خصم على جميع الاشتراكات</b>' +
    '<div class="small muted">اختر نسبة الخصم من 50٪ إلى 88٪، وتنطبق على السنة و6 شهور و3 شهور (من «أسعار الاشتراكات» في «المزيد»).</div>' +
    '<div class="row" style="gap:10px;align-items:center;margin-top:10px">' +
    '<input id="dpRange" type="range" min="50" max="88" step="1" value="' + pc + '" style="flex:1">' +
    '<input id="dpNum" type="number" min="50" max="88" step="1" value="' + pc + '" style="width:72px;text-align:center"><b>٪</b></div>' +
    '<div class="small muted" style="margin-top:10px">مدة العرض</div>' +
    '<div class="row" id="dpFor" style="gap:6px;flex-wrap:wrap;margin-top:6px">' + DISCOUNT_FOR.map(function(d){
      return '<button class="btn' + (d[0] === discountFor() ? ' acc' : '') + '" data-h="' + d[0] + '" style="padding:6px 12px;font-size:13px">' + d[1] + '</button>'; }).join("") + '</div>' +
    '<div class="small muted" style="margin-top:10px">طابع البوسترات (130 تصميم، ما يتكرر تصميم إلا بعد ما تطلع كلها)</div>' +
    '<div class="row" id="dpMood" style="gap:6px;flex-wrap:wrap;margin-top:6px">' + DD_MOODS.map(function(m){
      return '<button class="btn' + (m === ddMood() ? ' acc' : '') + '" data-m="' + m + '" style="padding:6px 12px;font-size:13px">' + m + '</button>'; }).join("") + '</div>' +
    '<div id="dpList" class="small" style="margin-top:8px"></div>' +
    '<div class="row" style="gap:8px;margin-top:10px"><button class="btn acc" style="flex:1" id="dpMake">🎨 صمّم 6 بوسترات خصم</button><button class="btn" id="dpCopy">📋 نسخ الرسالة</button></div></div>';
}
function discountText(pc){
  var L = ["🔥 خصم " + pc + "٪ على جميع اشتراكات RAJA TV 🔥", ""];
  discountPlans(pc).forEach(function(p){ L.push("📦 " + p.name + ": بدل " + p.old + " ريال صار بـ " + p.now + " ريال"); });
  var w = discountWhen();
  L.push("", "📺 قنوات ⚽ مباريات 🎬 أفلام 🍿 مسلسلات", "⏳ " + w.span);
  if (w.end) L.push("🕒 " + w.end);
  L.push("📩 راسلنا الحين واحجز العرض");
  if (S.data.downloader_code) L.push("⬇️ كود التطبيق في Downloader: " + S.data.downloader_code);
  return L.join("\n");
}
function wireDiscount(){
  var r = document.getElementById("dpRange"), n = document.getElementById("dpNum"), list = document.getElementById("dpList");
  if (!r) return;
  function set(v, from){
    v = Math.min(88, Math.max(50, Math.round(+v || 70)));
    if (from !== r) r.value = v; if (from !== n) n.value = v;
    try { localStorage.setItem("discountPct", v); } catch (e) {}
    var w = discountWhen();
    list.innerHTML = discountPlans(v).map(function(p){ return '<div>📦 ' + esc(p.name) + ': <s class="muted">' + p.old + '</s> ← <b style="color:var(--acc)">' + p.now + ' ريال</b></div>'; }).join("") +
      '<div class="muted" style="margin-top:4px">⏳ ' + esc(w.span) + (w.end ? ' · ' + esc(w.end) : '') + '</div>';
  }
  document.querySelectorAll("#dpMood button").forEach(function(b){ b.onclick = function(){
    try { localStorage.setItem("ddMood", b.dataset.m); } catch (e) {}
    document.querySelectorAll("#dpMood button").forEach(function(x){ x.classList.toggle("acc", x === b); });
  }; });
  document.querySelectorAll("#dpFor button").forEach(function(b){ b.onclick = function(){
    try { localStorage.setItem("discountFor", b.dataset.h); } catch (e) {}
    document.querySelectorAll("#dpFor button").forEach(function(x){ x.classList.toggle("acc", x === b); });
    set(r.value, null);
  }; });
  r.oninput = function(){ set(r.value, r); };
  n.oninput = function(){ if (n.value !== "") set(n.value, n); };
  n.onchange = function(){ set(n.value, null); };
  set(discountPct(), null);
  document.getElementById("dpCopy").onclick = function(){ copyText(discountText(discountPct()), this); };
  document.getElementById("dpMake").onclick = function(){
    var box = document.getElementById("ores"); if (box) box.innerHTML = waiting("جاري تجهيز الصور وتصميم البوسترات… (ممكن ياخذ دقيقة)");
    var pc = discountPct(), wait = function(p){ return Promise.race([p.catch(function(){ return null; }), new Promise(function(d){ setTimeout(function(){ d(null); }, 30000); })]); };
    Promise.all([wait(api("fresh")), wait(api("matches?date=" + dayStr(0))), wait(api("matches?date=" + dayStr(1)))]).then(function(r){
      // Series first (then films): the newest posters across the servers.
      var items = [];
      ((r[0] && r[0].servers) || []).forEach(function(s){ (s.items || []).forEach(function(x){ if (x.p) items.push(x); }); });
      items.sort(function(a, b){ return (b.k === "series") - (a.k === "series") || b.at - a.at; });
      var seenN = {}; items = items.filter(function(x){ if (seenN[x.n]) return false; seenN[x.n] = 1; return true; }).slice(0, 16);
      var matches = [].concat((r[1] && r[1].matches) || [], (r[2] && r[2].matches) || []).filter(function(m){ return m.state !== "post"; });
      var leagues = []; matches.forEach(function(m){ var n = m.league_ar || m.league; if (n && leagues.indexOf(n) < 0) leagues.push(n); });
      return Promise.all([Promise.all(items.map(function(x){ return loadImg(x.p); })), loadCrests(matches.slice(0, 24))]).then(function(got){
        var crests = [], seenC = {};
        matches.forEach(function(m){ [m.home, m.away].forEach(function(t){ var im = t && t.logo && CRESTS[t.logo]; if (im && im.ok && !seenC[t.logo]){ seenC[t.logo] = 1; crests.push(im); } }); });
        return { pics: got[0].filter(Boolean), crests: crests.slice(0, 12), leagues: leagues.slice(0, 6) };
      });
    }).then(function(A){ return cpArt().then(function(art){ A.pics = art.filter(Boolean).concat(A.pics || []); return A; }); }).then(function(A){
      var logo = new Image();
      logo.onload = logo.onerror = function(){
        try {
          var L = logo.complete && logo.naturalWidth ? logo : null, text = discountText(pc), plans = discountPlans(pc), w = discountWhen();
          OF.ads = ddNext(ddMood(), 6).map(function(n){ return keep(discountDesign(L, n, pc, plans, w, A)); });
          OF.texts = OF.ads.map(function(){ return text; }); OF.mode = "all";
          OF.prices = keep(adPrices(L, S.data.prices || {}, isFriday()));
          showOffers();
        } catch (e) { if (box) box.innerHTML = '<div class="err">ما قدرنا نرسم العرض: ' + esc(e.message || e) + '</div>'; }
      };
      logo.src = "/mark.webp";
    });
  };
}
// ---- 130 discount designs (13 colour themes × 10 layouts), in the spirit of the posters the owner chose:
// the percentage huge, «خصومات تصل إلى» on a tag, the three plans with the old price struck, features, a call,
// and real pictures (newest series and films, today's teams). Grouped by mood: حماسي، رياضي، ترفيه، تجاري.
var DD_THEMES = [
  { m: "حماسي", g: ["#E3001B", "#6E000E"], ink: "#FFFFFF", sub: "#FFD6D6", a: "#FFE600", on: "#2A0000", card: "rgba(0,0,0,.30)", line: "rgba(255,255,255,.35)" },
  { m: "حماسي", g: ["#FF7A00", "#C2185B"], ink: "#FFFFFF", sub: "#FFE3CC", a: "#FFFFFF", on: "#7A1030", card: "rgba(0,0,0,.25)", line: "rgba(255,255,255,.45)" },
  { m: "حماسي", g: ["#FF2E93", "#5B00D6"], ink: "#FFFFFF", sub: "#F6D4FF", a: "#FFF200", on: "#2E0060", card: "rgba(20,0,50,.35)", line: "rgba(0,240,255,.6)" },
  { m: "حماسي", g: ["#C6FF00", "#00B248"], ink: "#062400", sub: "#0E3D07", a: "#062400", on: "#C6FF00", card: "rgba(255,255,255,.55)", line: "rgba(6,36,0,.35)" },
  { m: "رياضي", g: ["#00A651", "#003D1F"], ink: "#FFFFFF", sub: "#C8F5DA", a: "#FFE600", on: "#003D1F", card: "rgba(0,0,0,.30)", line: "rgba(255,255,255,.4)" },
  { m: "رياضي", g: ["#0057FF", "#00113D"], ink: "#FFFFFF", sub: "#CFE0FF", a: "#00E5FF", on: "#00113D", card: "rgba(0,10,40,.40)", line: "rgba(0,229,255,.55)" },
  { m: "رياضي", g: ["#00B2FF", "#0039A6"], ink: "#FFFFFF", sub: "#D9F2FF", a: "#FF1744", on: "#FFFFFF", card: "rgba(0,20,70,.35)", line: "rgba(255,255,255,.5)" },
  { m: "ترفيه", g: ["#7B2FF7", "#1E0646"], ink: "#FFFFFF", sub: "#E4D4FF", a: "#FF4FD8", on: "#FFFFFF", card: "rgba(10,0,30,.40)", line: "rgba(255,79,216,.6)" },
  { m: "ترفيه", g: ["#00D1C1", "#002F45"], ink: "#FFFFFF", sub: "#D2FFFB", a: "#FFDD00", on: "#002F45", card: "rgba(0,20,35,.40)", line: "rgba(255,221,0,.55)" },
  { m: "ترفيه", g: ["#FF5F6D", "#FFB347"], ink: "#FFFFFF", sub: "#FFF1E0", a: "#2B0040", on: "#FFFFFF", card: "rgba(60,0,40,.28)", line: "rgba(255,255,255,.55)" },
  { m: "تجاري", g: ["#FFFFFF", "#E9EDF3"], ink: "#111418", sub: "#4A5260", a: "#E3001B", on: "#FFFFFF", card: "#FFFFFF", line: "rgba(17,20,24,.15)" },
  { m: "تجاري", g: ["#123A82", "#0A1F4D"], ink: "#FFFFFF", sub: "#C9D6F2", a: "#FF6B4A", on: "#FFFFFF", card: "rgba(255,255,255,.08)", line: "rgba(255,107,74,.6)" },
  { m: "تجاري", g: ["#E9FFF6", "#B6F2D8"], ink: "#063B2E", sub: "#2E6B58", a: "#00A86B", on: "#FFFFFF", card: "#FFFFFF", line: "rgba(6,59,46,.15)" }
];
var DD_MOODS = ["الكل", "حماسي", "رياضي", "ترفيه", "تجاري"];
var DD_FEATS = [["مشاهدة بلا حدود", "جودة عالية", "سيرفرات متعددة"], ["قنوات ومباريات", "أفلام ومسلسلات", "تفعيل فوري"], ["كل الدوريات", "جودة 4K", "دعم سريع"], ["محتوى متنوع", "بدون تقطيع", "يشتغل على كل الأجهزة"]];
var DD_HEADS = ["خصومات تصل إلى", "خصم حتى", "وفّر حتى", "عرض لا يتكرر", "خصم من 1٪ إلى"];
var DD_CALLS = ["اشترك الآن", "لا تفوّت الفرصة", "احجز العرض الحين", "راسلنا واشترك", "الحق العرض"];
function ddRng(seed){ var s = seed * 9301 + 49297; return function(){ s = (s * 9301 + 49297) % 233280; return s / 233280; }; }
// A brush stroke (ragged edges), for tags and splashes.
function ddBrush(c, x, y, w, h, color, seed, tilt){
  var r = ddRng(seed + 7); c.save(); c.translate(x + w / 2, y + h / 2); c.rotate(tilt || 0); c.fillStyle = color; c.beginPath();
  var n = 26, i; c.moveTo(-w / 2, -h / 2 + r() * 14);
  for (i = 1; i <= n; i++) c.lineTo(-w / 2 + w * i / n, -h / 2 + (r() - 0.5) * 22);
  for (i = 0; i < 6; i++) c.lineTo(w / 2 + r() * 30, -h / 2 + h * (i + 0.5) / 6);
  for (i = n; i >= 0; i--) c.lineTo(-w / 2 + w * i / n, h / 2 + (r() - 0.5) * 22);
  for (i = 5; i >= 0; i--) c.lineTo(-w / 2 - r() * 30, -h / 2 + h * (i + 0.5) / 6);
  c.closePath(); c.fill(); c.restore();
}
function ddBg(c, W, H, T, kind){
  var g = c.createLinearGradient(0, 0, W * 0.4, H); g.addColorStop(0, T.g[0]); g.addColorStop(1, T.g[1]); c.fillStyle = g; c.fillRect(0, 0, W, H);
  c.save(); c.globalAlpha = 0.10; c.fillStyle = T.ink === "#FFFFFF" ? "#FFFFFF" : T.ink; var i;
  if (kind === 0){ for (i = -H; i < W + H; i += 120){ c.beginPath(); c.moveTo(i, 0); c.lineTo(i + 50, 0); c.lineTo(i + 50 - H, H); c.lineTo(i - H, H); c.fill(); } }
  else if (kind === 1){ c.translate(W / 2, H * 0.32); for (i = 0; i < 24; i++){ c.rotate(Math.PI / 12); c.beginPath(); c.moveTo(0, 0); c.lineTo(1400, -60); c.lineTo(1400, 60); c.fill(); } }
  else if (kind === 2){ for (var y = 30; y < H; y += 54) for (var x = 30 + (y / 54 % 2) * 27; x < W; x += 54){ c.beginPath(); c.arc(x, y, 6, 0, 7); c.fill(); } }
  else { c.globalAlpha = 0.14; c.beginPath(); c.arc(W * 0.85, H * 0.12, 420, 0, 7); c.fill(); c.beginPath(); c.arc(W * 0.1, H * 0.7, 300, 0, 7); c.fill(); }
  c.restore();
}
function ddLogo(c, logo, x, y, h, T, align){
  var w = logo ? h * (logo.naturalWidth / logo.naturalHeight || 1) : 0;
  if (logo) c.drawImage(logo, align === "c" ? x - w / 2 : x - w, y, w, h);
  c.textAlign = align === "c" ? "center" : "right"; dFont(c, Math.round(h * 0.42), "900"); c.fillStyle = T.ink;
  c.fillText("RAJA TV", align === "c" ? x : x - w - 14, y + h * (align === "c" ? 1.45 : 0.55)); c.textAlign = "center";
}
// The percentage: huge, filled with the accent, with a deep outline so it reads on any picture.
function ddPct(c, pc, x, y, size, T, fill){
  c.save(); c.direction = "ltr"; c.textAlign = "center"; dFont(c, size, "900"); var t = pc + "%";
  c.lineJoin = "round"; c.lineWidth = size * 0.07; c.strokeStyle = "rgba(0,0,0,.35)"; c.strokeText(t, x + size * 0.03, y + size * 0.04);
  c.fillStyle = fill || T.a; c.fillText(t, x, y); c.restore();
}
function ddTag(c, text, x, y, T, seed, tilt){
  dFont(c, 54, "900"); var w = c.measureText(text).width + 90; ddBrush(c, x - w / 2, y - 52, w, 92, T.a, seed, tilt || -0.04);
  c.save(); c.translate(x, y); c.rotate(tilt || -0.04); c.fillStyle = T.on; c.textAlign = "center"; c.fillText(text, 0, 16); c.restore();
}
// One plan: a card (column) or a row, old price struck, new price large.
function ddPlan(c, p, x, y, w, h, T, row, hot){
  c.fillStyle = T.card; roundRect(x, c, y, w, h, 26); c.fill(); c.lineWidth = hot ? 5 : 2.5; c.strokeStyle = hot ? T.a : T.line; c.stroke();
  if (row){
    c.textAlign = "right"; var nr = w < 640; dFont(c, nr ? 42 : 54, "900"); c.fillStyle = T.ink; c.fillText(p.name, x + w - (nr ? 24 : 36), y + h / 2 + 18);
    c.textAlign = "left"; dFont(c, nr ? 78 : 96, "900"); c.fillStyle = hot ? T.a : T.ink; c.direction = "ltr"; c.fillText(String(p.now), x + 34, y + h / 2 + 34);
    var nw = c.measureText(String(p.now)).width; dFont(c, nr ? 28 : 34, "800"); c.fillText("ريال", x + 46 + nw, y + h / 2 + 28);
    dFont(c, nr ? 34 : 44, "800"); c.fillStyle = T.sub; var o = String(p.old), ox = x + 76 + nw + c.measureText("ريال").width; c.fillText(o, ox, y + h / 2 + 28);
    var ow = c.measureText(o).width; c.strokeStyle = "#FF1744"; c.lineWidth = 5; c.beginPath(); c.moveTo(ox - 4, y + h / 2 + 18); c.lineTo(ox + ow + 4, y + h / 2 + 4); c.stroke();
    c.direction = "rtl";
  } else {
    var cx = x + w / 2; c.textAlign = "center"; dFont(c, 48, "900"); c.fillStyle = T.ink; c.fillText(p.name, cx, y + 70);
    c.strokeStyle = T.line; c.lineWidth = 2; c.beginPath(); c.moveTo(x + 30, y + 98); c.lineTo(x + w - 30, y + 98); c.stroke();
    dFont(c, 40, "800"); c.fillStyle = T.sub; var o2 = p.old + " ريال"; c.fillText(o2, cx, y + 158);
    var ow2 = c.measureText(o2).width; c.strokeStyle = "#FF1744"; c.lineWidth = 5; c.beginPath(); c.moveTo(cx - ow2 / 2 - 6, y + 150); c.lineTo(cx + ow2 / 2 + 6, y + 132); c.stroke();
    dFont(c, 92, "900"); c.fillStyle = hot ? T.a : T.ink; c.fillText(p.now + "", cx, y + 262); dFont(c, 34, "800"); c.fillText("ريال", cx, y + 306);
  }
  c.textAlign = "center";
}
function ddFeats(c, y, W, T, k){
  var f = DD_FEATS[k % DD_FEATS.length]; dFont(c, 36, "800"); c.fillStyle = T.ink;
  c.fillText("✔ " + f[0] + "      ✔ " + f[1] + "      ✔ " + f[2], W / 2, y);
}
function ddCall(c, text, y, W, T){
  dFont(c, 52, "900"); var w = c.measureText(text).width + 140;
  c.fillStyle = T.a; roundRect(W / 2 - w / 2, c, y - 62, w, 104, 52); c.fill(); c.fillStyle = T.on; c.fillText(text, W / 2, y + 8);
}
function ddWhen(c, when, y, W, T){
  dFont(c, 40, "900"); var t = "⏳ " + when.span, w = c.measureText(t).width + 80;
  c.fillStyle = "rgba(0,0,0,.32)"; roundRect(W / 2 - w / 2, c, y - 50, w, 84, 42); c.fill(); c.fillStyle = "#FFFFFF"; c.fillText(t, W / 2, y + 6);
}
function ddCrests(c, crests, y, W, size, n){
  n = Math.min(n, crests.length); if (!n) return;
  var gap = 22, x0 = (W - (n * size + (n - 1) * gap)) / 2;
  for (var i = 0; i < n; i++){ var im = crests[i], s = size * 0.78 / Math.max(im.naturalWidth, im.naturalHeight), x = x0 + i * (size + gap);
    c.fillStyle = "rgba(255,255,255,.92)"; c.beginPath(); c.arc(x + size / 2, y + size / 2, size / 2, 0, 7); c.fill();
    c.drawImage(im, x + (size - im.naturalWidth * s) / 2, y + (size - im.naturalHeight * s) / 2, im.naturalWidth * s, im.naturalHeight * s); }
}
// The pictures across a band: posters side by side, cut on a slant, fading into the background.
function ddStrip(c, pics, y, h, W, T, n){
  n = Math.min(n, pics.length); if (!n) return false;
  var w = W / n; for (var i = 0; i < n; i++){ c.save(); c.beginPath(); c.moveTo(i * w + 20, y); c.lineTo((i + 1) * w + 20, y); c.lineTo((i + 1) * w - 20, y + h); c.lineTo(i * w - 20, y + h); c.closePath(); c.clip();
    var im = pics[i], s = Math.max((w + 40) / im.naturalWidth, h / im.naturalHeight); c.drawImage(im, i * w - 20 + (w + 40 - im.naturalWidth * s) / 2, y + (h - im.naturalHeight * s) / 2, im.naturalWidth * s, im.naturalHeight * s); c.restore(); }
  var f = c.createLinearGradient(0, y + h * 0.4, 0, y + h); f.addColorStop(0, "rgba(0,0,0,0)"); f.addColorStop(1, T.g[1]); c.fillStyle = f; c.fillRect(0, y, W, h);
  return true;
}
// Excitement over the background: a tilted wall of the newest series and films, stadium light beams,
// speed lines and sparks (each design picks its own mix).
function ddHype(c, W, H, T, pics, n){
  var r = ddRng(n + 31), i;
  if (pics.length){
    c.save(); c.globalAlpha = 0.22; c.translate(W / 2, H / 2); c.rotate(-0.18);
    for (i = 0; i < 30; i++){ var col = i % 5, row = Math.floor(i / 5); dCover(c, pics[(i + n) % pics.length], -720 + col * 300 + (row % 2) * 150, -1250 + row * 430, 270, 400, 18); }
    c.restore();
    var v = c.createLinearGradient(0, 0, 0, H); v.addColorStop(0, "rgba(0,0,0,.05)"); v.addColorStop(0.5, "rgba(0,0,0,.35)"); v.addColorStop(1, "rgba(0,0,0,.55)");
    c.fillStyle = v; c.fillRect(0, 0, W, H);
  }
  c.save(); c.globalCompositeOperation = "lighter";
  [[0, -40], [W, -40]].forEach(function(o, k){
    var g = c.createRadialGradient(o[0], o[1], 10, o[0], o[1], 1100); g.addColorStop(0, "rgba(255,255,255,.55)"); g.addColorStop(0.25, "rgba(255,255,255,.12)"); g.addColorStop(1, "rgba(255,255,255,0)");
    c.fillStyle = g; c.beginPath(); c.moveTo(o[0], o[1]); var a = k ? 1.95 : 0.55; c.arc(o[0], o[1], 1300, a, a + 0.65); c.closePath(); c.fill();
  });
  if (n % 2 === 0){ c.strokeStyle = "rgba(255,255,255,.18)"; c.lineWidth = 3; for (i = 0; i < 22; i++){ var y = r() * H, x = r() * W, l = 120 + r() * 260; c.beginPath(); c.moveTo(x, y); c.lineTo(x - l, y + l * 0.35); c.stroke(); } }
  for (i = 0; i < 70; i++){ var sx = r() * W, sy = r() * H, sr = 1.5 + r() * 4.5; c.fillStyle = r() < 0.5 ? "rgba(255,255,255,.8)" : T.a; c.globalAlpha = 0.35 + r() * 0.6; c.beginPath(); c.arc(sx, sy, sr, 0, 7); c.fill(); }
  c.restore();
}
function discountDesign(logo, n, pc, plans, when, A){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  var T = DD_THEMES[Math.floor(n / 10) % DD_THEMES.length], L = n % 10, pics = A.pics || [], crests = A.crests || [];
  var head = DD_HEADS[(n + Math.floor(n / 10)) % DD_HEADS.length], call = DD_CALLS[(n * 3) % DD_CALLS.length];
  if (head === "خصم من 1٪ إلى") head = "خصم من 1٪ إلى " + pc + "٪";
  ddBg(c, W, H, T, (n + L) % 4); ddHype(c, W, H, T, pics, n);
  c.direction = "rtl"; c.textAlign = "center"; c.textBaseline = "alphabetic";
  var y, i, hot = 0;
  if (L === 0){ // logo and % side by side, three plan cards, features, call
    ddLogo(c, logo, W - 90, 120, 150, T, "r"); ddTag(c, head, 330, 330, T, n, -0.05); ddPct(c, pc, W / 2, 610, 260, T);
    dFont(c, 50, "900"); c.fillStyle = T.ink; c.fillText("على جميع الاشتراكات", W / 2, 680);
    for (i = 0; i < 3; i++) ddPlan(c, plans[i], W - 90 - (i + 1) * 300 - i * 15 + 15, 760, 290, 340, T, false, i === hot);
    ddWhen(c, when, 1200, W, T); ddCrests(c, crests, 1290, W, 120, 6); ddFeats(c, 1520, W, T, n); ddCall(c, call, 1700, W, T);
  } else if (L === 1){ // posters across the top, logo, brush band with the %, cards
    var has = ddStrip(c, pics, 0, 620, W, T, 4); ddLogo(c, logo, W / 2, has ? 470 : 140, 120, T, "c");
    ddBrush(c, 60, 760, W - 120, 190, T.a, n, -0.04); c.save(); c.translate(W / 2, 880); c.rotate(-0.04); dFont(c, 110, "900"); c.fillStyle = T.on; c.fillText(head.indexOf("1٪") > 0 ? head : head + " " + pc + "٪", 0, 0); c.restore();
    dFont(c, 52, "900"); c.fillStyle = T.ink; c.fillText("على جميع الاشتراكات", W / 2, 1050);
    for (i = 0; i < 3; i++) ddPlan(c, plans[i], W - 70 - (i + 1) * 300 - i * 20 + 20, 1110, 300, 340, T, false, i === hot);
    ddWhen(c, when, 1560, W, T); ddFeats(c, 1680, W, T, n + 1); ddCall(c, call, 1810, W, T);
  } else if (L === 2){ // huge % with a ribbon, poster wall at the side, row plans
    ddLogo(c, logo, W - 80, 90, 130, T, "r");
    for (i = 0; i < Math.min(6, pics.length); i++) dCover(c, pics[i], 40 + (i % 2) * 170, 70 + Math.floor(i / 2) * 230, 155, 215, 14);
    ddTag(c, head, W - 300, 420, T, n + 3, -0.06); ddPct(c, pc, W / 2 + 175, 760, 270, T);
    ddBrush(c, 90, 830, W - 180, 120, T.ink === "#FFFFFF" ? "rgba(0,0,0,.45)" : "rgba(255,255,255,.7)", n + 5, 0.03);
    c.save(); c.translate(W / 2, 908); c.rotate(0.03); dFont(c, 58, "900"); c.fillStyle = T.ink === "#FFFFFF" ? "#FFFFFF" : T.ink; c.fillText("على جميع الاشتراكات", 0, 0); c.restore();
    for (i = 0; i < 3; i++) ddPlan(c, plans[i], 90, 1010 + i * 165, W - 180, 145, T, true, i === hot);
    ddWhen(c, when, 1560, W, T); ddCall(c, call, 1730, W, T);
  } else if (L === 3){ // a big picture down one side, the plans as rows on the other
    var big = pics[0] || crests[0];
    if (big) dCover(c, big, -40, 380, 520, 1120, 40);
    ddLogo(c, logo, W - 80, 90, 140, T, "r"); ddTag(c, head, W - 300, 470, T, n, -0.04);
    ddPct(c, pc, W - 300, 780, 250, T);
    dFont(c, 46, "900"); c.fillStyle = T.ink; c.fillText("على جميع الاشتراكات", W - 300, 880);
    for (i = 0; i < 3; i++) ddPlan(c, plans[i], 510, 950 + i * 170, W - 560, 150, T, true, i === hot);
    ddWhen(c, when, 1560, W, T); ddFeats(c, 1680, W, T, n); ddCall(c, call, 1810, W, T);
  } else if (L === 4){ // % in a slanted frame, stacked rows beside it
    ddLogo(c, logo, W / 2, 80, 140, T, "c");
    c.save(); c.translate(W / 2, 640); c.rotate(-0.06); c.fillStyle = T.card; roundRect(-440, c, -230, 880, 400, 40); c.fill(); c.lineWidth = 8; c.strokeStyle = T.a; c.stroke(); c.restore();
    ddTag(c, head, W / 2, 440, T, n + 2, -0.06); ddPct(c, pc, W / 2, 760, 300, T, T.ink);
    dFont(c, 50, "900"); c.fillStyle = T.a; c.fillText("على جميع الاشتراكات", W / 2, 920);
    for (i = 0; i < 3; i++) ddPlan(c, plans[i], 120 + (i % 2) * 40, 1000 + i * 165, W - 280, 145, T, true, i === hot);
    ddCrests(c, crests, 1510, W, 100, 7); ddCall(c, call, 1790, W, T);
  } else if (L === 5){ // red splash behind the %, rows, a brush note
    ddLogo(c, logo, W / 2, 70, 150, T, "c"); dFont(c, 40, "800"); c.fillStyle = T.sub; c.fillText("كل قنواتك ومحتواك في مكان واحد", W / 2, 345);
    ddTag(c, head, W / 2, 450, T, n + 4, -0.03); ddBrush(c, 90, 520, W - 180, 300, "#E3001B", n + 9, -0.02); ddPct(c, pc, W / 2, 770, 280, T, "#FFFFFF");
    for (i = 0; i < 3; i++) ddPlan(c, plans[i], 90, 890 + i * 165, W - 180, 145, T, true, i === hot);
    ddBrush(c, 140, 1420, W - 280, 150, T.a, n + 11, -0.03); c.save(); c.translate(W / 2, 1510); c.rotate(-0.03); dFont(c, 52, "900"); c.fillStyle = T.on; c.fillText("الخصم يطبق على جميع الاشتراكات", 0, 0); c.restore();
    ddWhen(c, when, 1660, W, T); ddCall(c, call, 1810, W, T);
  } else if (L === 6){ // sports: crests on top, scoreboard of plans
    ddLogo(c, logo, W / 2, 60, 120, T, "c"); ddCrests(c, crests, 290, W, 130, 6);
    if (A.leagues && A.leagues.length){ dFont(c, 36, "800"); c.fillStyle = T.ink; c.fillText(A.leagues.slice(0, 3).join("  •  "), W / 2, 480); }
    ddTag(c, head, W / 2, 580, T, n, 0.03); ddPct(c, pc, W / 2, 880, 300, T);
    for (i = 0; i < 3; i++){ y = 960 + i * 165; c.fillStyle = "rgba(0,0,0,.45)"; roundRect(70, c, y, W - 140, 145, 12); c.fill(); c.fillStyle = T.a; c.fillRect(W - 90, y, 20, 145); ddPlan(c, plans[i], 90, y, W - 200, 145, { ink: "#FFFFFF", sub: "#BFC6D4", a: T.a, card: "rgba(0,0,0,0)", line: "rgba(0,0,0,0)" }, true, i === hot); }
    ddWhen(c, when, 1550, W, T); ddFeats(c, 1670, W, T, 2); ddCall(c, call, 1810, W, T);
  } else if (L === 7){ // entertainment: a film strip of posters, cards
    c.fillStyle = "rgba(0,0,0,.55)"; c.fillRect(0, 70, W, 400);
    for (i = 0; i < 20; i++){ c.fillStyle = "rgba(255,255,255,.7)"; c.fillRect(i * 56 + 14, 84, 28, 20); c.fillRect(i * 56 + 14, 436, 28, 20); }
    for (i = 0; i < Math.min(5, pics.length); i++) dCover(c, pics[i], 30 + i * 206, 118, 196, 304, 8);
    ddLogo(c, logo, W / 2, 520, 110, T, "c"); ddTag(c, head, W / 2, 760, T, n, -0.04); ddPct(c, pc, W / 2, 1040, 280, T);
    for (i = 0; i < 3; i++) ddPlan(c, plans[i], W - 70 - (i + 1) * 300 - i * 20 + 20, 1090, 300, 340, T, false, i === hot);
    ddWhen(c, when, 1550, W, T); ddFeats(c, 1670, W, T, 3); ddCall(c, call, 1810, W, T);
  } else if (L === 8){ // tickets: each plan a ticket with a torn edge
    ddLogo(c, logo, W / 2, 70, 140, T, "c"); ddTag(c, head, W / 2, 420, T, n + 1, 0.04); ddPct(c, pc, W / 2, 720, 320, T);
    dFont(c, 50, "900"); c.fillStyle = T.ink; c.fillText("على جميع الاشتراكات", W / 2, 820);
    for (i = 0; i < 3; i++){ y = 880 + i * 190; ddPlan(c, plans[i], 90, y, W - 180, 160, T, true, i === hot);
      c.save(); c.fillStyle = T.g[1]; c.beginPath(); c.arc(90, y + 80, 26, 0, 7); c.arc(W - 90, y + 80, 26, 0, 7); c.fill(); c.restore();
      c.setLineDash([12, 12]); c.strokeStyle = T.line; c.lineWidth = 3; c.beginPath(); c.moveTo(W - 330, y + 20); c.lineTo(W - 330, y + 140); c.stroke(); c.setLineDash([]); }
    ddWhen(c, when, 1520, W, T); ddCrests(c, crests, 1580, W, 96, 6); ddCall(c, call, 1820, W, T);
  } else { // L 9: diagonal split, the % turned, plans below
    c.save(); c.fillStyle = "rgba(0,0,0,.28)"; c.beginPath(); c.moveTo(0, 900); c.lineTo(W, 620); c.lineTo(W, H); c.lineTo(0, H); c.fill(); c.restore();
    if (pics.length) ddStrip(c, pics, 0, 420, W, T, 3);
    ddLogo(c, logo, W - 90, pics.length ? 330 : 90, 120, T, "r");
    c.save(); c.translate(W / 2, 760); c.rotate(-0.12); ddPct(c, pc, 0, 0, 330, T); c.restore();
    ddTag(c, head, 330, 470, T, n + 6, -0.12);
    for (i = 0; i < 3; i++) ddPlan(c, plans[i], W - 70 - (i + 1) * 300 - i * 20 + 20, 1000, 300, 340, T, false, i === hot);
    ddWhen(c, when, 1450, W, T); ddCrests(c, crests, 1520, W, 100, 6); ddCall(c, call, 1800, W, T);
  }
  return cv;
}
// Which designs come next: never the same one twice until all of that mood have come.
function ddNext(mood, count){
  var pool = []; for (var i = 0; i < 130; i++) if (mood === "الكل" || DD_THEMES[Math.floor(i / 10)].m === mood) pool.push(i);
  var seen = []; try { seen = JSON.parse(localStorage.getItem("ddSeen") || "[]"); } catch (e) {}
  var left = pool.filter(function(i){ return seen.indexOf(i) < 0; });
  if (left.length < count){ seen = seen.filter(function(i){ return pool.indexOf(i) < 0; }); left = pool.slice(); }
  left.sort(function(){ return Math.random() - 0.5; });
  // Different colours and layouts within a set, as far as the mood allows.
  var out = [], th = {}, la = {}; [2, 1, 0].forEach(function(want){ left.forEach(function(i){ var a = Math.floor(i / 10), b = i % 10; if (out.length < count && out.indexOf(i) < 0 && (want < 2 || !la[b]) && (want < 1 || !th[a])){ out.push(i); th[a] = la[b] = 1; } }); });
  try { localStorage.setItem("ddSeen", JSON.stringify(seen.concat(out))); } catch (e) {}
  return out;
}
function ddMood(){ var v = "الكل"; try { v = localStorage.getItem("ddMood") || "الكل"; } catch (e) {} return DD_MOODS.indexOf(v) >= 0 ? v : "الكل"; }
// The pictures for the posters: the newest series and films of the servers, and today's and tomorrow's teams.
function ddAssets(){
  var wait = function(p){ return Promise.race([p.catch(function(){ return null; }), new Promise(function(d){ setTimeout(function(){ d(null); }, 30000); })]); };
  return Promise.all([wait(api("fresh")), wait(api("matches?date=" + dayStr(0))), wait(api("matches?date=" + dayStr(1)))]).then(function(r){
      // Series first (then films): the newest posters across the servers.
      var items = [];
      ((r[0] && r[0].servers) || []).forEach(function(s){ (s.items || []).forEach(function(x){ if (x.p) items.push(x); }); });
      items.sort(function(a, b){ return (b.k === "series") - (a.k === "series") || b.at - a.at; });
      var seenN = {}; items = items.filter(function(x){ if (seenN[x.n]) return false; seenN[x.n] = 1; return true; }).slice(0, 16);
      var matches = [].concat((r[1] && r[1].matches) || [], (r[2] && r[2].matches) || []).filter(function(m){ return m.state !== "post"; });
      var leagues = []; matches.forEach(function(m){ var n = m.league_ar || m.league; if (n && leagues.indexOf(n) < 0) leagues.push(n); });
      return Promise.all([Promise.all(items.map(function(x){ return loadImg(x.p); })), loadCrests(matches.slice(0, 24))]).then(function(got){
        var crests = [], seenC = {};
        matches.forEach(function(m){ [m.home, m.away].forEach(function(t){ var im = t && t.logo && CRESTS[t.logo]; if (im && im.ok && !seenC[t.logo]){ seenC[t.logo] = 1; crests.push(im); } }); });
        return { pics: got[0].filter(Boolean), crests: crests.slice(0, 12), leagues: leagues.slice(0, 6) };
      });
    }).catch(function(){ return { pics: [], crests: [], leagues: [] }; });
}
// ------------------------------------------------------------ RAJA TV DISCOUNT CAMPAIGN
// Five poster templates (stadium, lightning, series, gold ribbon, splash) in RAJA TV's black and gold with the falcon,
// each in six moods. Every server keeps its own base prices; a discount (chosen, or random from 1% to 88%) is taken
// from that base price only — never from a price already lowered — and the poster shows the price before and after.
// 1080×1920 (9:16) for TikTok, Snapchat and WhatsApp status.
var CP_MOODS = [
  { k: "حماسي", head: "عروض نارية", sub: "حماس بلا حدود", a: "#FF5A1F", pics: "mix" },
  { k: "عاطفي", head: "لحظات تستاهل", sub: "شاركها مع اللي تحبهم", a: "#E2486B", pics: "series" },
  { k: "رياضي", head: "عروض الاشتراكات", sub: "كل المباريات وكل الدوريات", a: "#18A957", pics: "sport" },
  { k: "ترفيه", head: "أقوى المسلسلات", sub: "أفلام ومسلسلات بلا حدود", a: "#8E44FF", pics: "series" },
  { k: "عائلي", head: "عرض العائلة", sub: "محتوى لكل أفراد البيت", a: "#2EC4B6", pics: "series" },
  { k: "فرصة لا تتكرر", head: "فرصة لا تتكرر", sub: "العرض لفترة محدودة جداً", a: "#E3001B", pics: "mix" }
];
var CP_TPL = ["الملعب", "البرق", "المسلسلات", "الشريط الذهبي", "البقعة", "المواجهة", "Match Day", "النهائي", "السينما", "بطاقات اللاعبين", "لاعبين بوجوهكم"];
var CP_BODY_POSES = ["حماس", "احتفال", "شغف", "صراخ"];
// Kit colours of clubs and national teams (colours only, no badges): the players' shirts take them.
var CP_KITS = [
  { n: "الهلال", a: "#1450B4", b: "#FFFFFF" }, { n: "النصر", a: "#FFD100", b: "#1B2F8F" }, { n: "الاتحاد", a: "#FFD100", b: "#111111" }, { n: "الأهلي", a: "#00813F", b: "#FFFFFF" },
  { n: "الشباب", a: "#FFFFFF", b: "#D71920" }, { n: "ريال مدريد", a: "#F4F4F4", b: "#C9A227" }, { n: "برشلونة", a: "#A50044", b: "#004D98" }, { n: "ليفربول", a: "#C8102E", b: "#F2F2F2" },
  { n: "مانشستر سيتي", a: "#6CABDD", b: "#FFFFFF" }, { n: "السعودية", a: "#006C35", b: "#FFFFFF" }, { n: "الأرجنتين", a: "#75AADB", b: "#FFFFFF" }, { n: "البرازيل", a: "#FFDC02", b: "#009C3B" },
  { n: "إسبانيا", a: "#C60B1E", b: "#FFC400" }, { n: "فرنسا", a: "#0A2A66", b: "#FFFFFF" }, { n: "المغرب", a: "#C1272D", b: "#006233" }, { n: "مصر", a: "#CE1126", b: "#FFFFFF" }
];
var CP_PLANS = [["y", "سنة"], ["h", "6 أشهر"], ["q", "3 أشهر"]];
var CP_DEFAULT = [{ y: 300, h: 250, q: 120 }, { y: 150, h: 150, q: 80 }, { y: "", h: 100, q: 65 }];
function cpGet(k, d){ try { var v = JSON.parse(localStorage.getItem("cp_" + k)); return v == null ? d : v; } catch (e) { return d; } }
function cpSet(k, v){ try { localStorage.setItem("cp_" + k, JSON.stringify(v)); } catch (e) {} }
// Each server's own base prices (an empty box: the server has no such plan).
function cpPrices(){
  var saved = cpGet("prices", {}), P = S.data.prices || {};
  return (S.data.servers || []).map(function(s, i){
    var d = saved[s.id] || CP_DEFAULT[i] || { y: +P.year || 150, h: +P.half || 100, q: +P.quarter || 65 };
    return { id: s.id, name: s.name, y: d.y, h: d.h, q: d.q };
  });
}
// The plans on a poster: the server's base price, and that price less the discount (rounded, at least 1 riyal).
function cpPlans(srv, pc){
  var on = cpGet("plans", ["y", "h", "q"]);
  if (srv.all){ // «كل السيرفرات»: each chosen plan, once per server that has it, from that server's own base price
    var out = [];
    CP_PLANS.filter(function(p){ return on.indexOf(p[0]) >= 0; }).forEach(function(p){ cpPrices().forEach(function(s){ var base = +s[p[0]];
      if (base > 0) out.push({ name: p[1] + " · " + s.name, old: base, now: Math.max(1, Math.round(base * (100 - pc) / 100)) }); }); });
    return out;
  }
  return CP_PLANS.filter(function(p){ return on.indexOf(p[0]) >= 0 && +srv[p[0]] > 0; }).map(function(p){
    var base = +srv[p[0]]; return { name: p[1], old: base, now: Math.max(1, Math.round(base * (100 - pc) / 100)) };
  });
}
function cpServer(){
  var list = cpPrices(), sel = cpGet("srv", list[0] ? list[0].id : 0);
  if (sel === -1) return list.length ? { all: true, name: "كل السيرفرات" } : null;
  return list.filter(function(x){ return x.id === sel; })[0] || list[0];
}
// Players: the pictures the owner uploads (kept on this device). Without them, gold athlete figures drawn here.
// The owner's own campaign pictures (players, players celebrating, an epic scene, a series cast), served by the panel.
var CP_ART = null;
function cpArt(){
  if (!CP_ART) CP_ART = Promise.all([1, 2, 3, 4].map(function(n){ return new Promise(function(d){ var i = new Image(); i.onload = function(){ d(i); }; i.onerror = function(){ d(null); }; i.src = "/art/" + n + ".jpg"; }); }));
  return CP_ART;
}
// Which of them lead for a mood: players for sport, the cast for drama and family, the epic scene for excitement.
function cpArtFor(art, k){
  var order = k === "رياضي" ? [0, 1, 2, 3] : (k === "ترفيه" || k === "عاطفي" || k === "عائلي") ? [3, 2, 0, 1] : [2, 0, 1, 3];
  return order.map(function(i){ return art[i]; }).filter(Boolean);
}
// Only the face (and shoulders) of each uploaded picture is used, not the whole picture: a 4:5 frame the owner places
// over it (centre cx, cy and width w, as parts of the picture). Without one, a guess: the top middle.
function cpFaceBox(i, im){ var f = cpGet("faces", [])[i]; return f || { cx: 0.5, cy: im && im.naturalHeight > im.naturalWidth ? 0.3 : 0.38, w: 0.62 }; }
function cpFaceCanvas(im, f){
  var W0 = im.naturalWidth, H0 = im.naturalHeight, w = Math.min(W0, f.w * W0), h = Math.min(H0, w * 1.25); w = h / 1.25;
  var x = Math.max(0, Math.min(W0 - w, f.cx * W0 - w / 2)), y = Math.max(0, Math.min(H0 - h, f.cy * H0 - h / 2));
  var cv = document.createElement("canvas"); cv.width = 640; cv.height = 800; cv.getContext("2d").drawImage(im, x, y, w, h, 0, 0, 640, 800); return cv;
}
function cpLoadImgs(){
  return Promise.all(cpGet("players", []).map(function(u){ return new Promise(function(d){ var i = new Image(); i.onload = function(){ d(i); }; i.onerror = function(){ d(null); }; i.src = u; }); }));
}
function cpPlayerImgs(){
  return cpLoadImgs().then(function(l){ return l.map(function(im, i){ if (!im) return null; var cv = cpFaceCanvas(im, cpFaceBox(i, im)); cv.naturalWidth = cv.width; cv.naturalHeight = cv.height; return cv; }).filter(Boolean); });
}
// The uploaded pictures as small cards; a tap opens the frame to place over the face (drag it, size it).
function cpThumbs(box, onChange){
  if (!box) return;
  cpLoadImgs().then(function(list){
    box.innerHTML = "";
    list.forEach(function(im, i){ if (!im) return;
      var cv = cpFaceCanvas(im, cpFaceBox(i, im)); cv.style.cssText = "width:64px;height:80px;border-radius:10px;border:2px solid #F2C14E;cursor:pointer";
      cv.title = "اضغط لتحديد الوجه"; cv.onclick = function(){ cpFaceEditor(im, i, function(){ cpThumbs(box, onChange); if (onChange) onChange(); }); }; box.appendChild(cv); });
    if (list.length){ var n = document.createElement("div"); n.style.cssText = "font-size:12px;color:#9a9a9a;width:100%"; n.textContent = "اضغط على أي صورة لتحديد الوجه، وهذا الجزء بس اللي يطلع في التصاميم."; box.appendChild(n); }
  });
}
function cpFaceEditor(im, i, done){
  var wrap = document.createElement("div"); wrap.style.cssText = "position:fixed;inset:0;background:rgba(0,0,0,.85);z-index:99;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:10px;padding:12px";
  var sc = Math.min((window.innerWidth - 24) / im.naturalWidth, (window.innerHeight - 200) / im.naturalHeight), cw = Math.round(im.naturalWidth * sc), ch = Math.round(im.naturalHeight * sc);
  var cv = document.createElement("canvas"); cv.width = cw; cv.height = ch; cv.style.cssText = "touch-action:none;border-radius:8px;max-width:100%"; var c = cv.getContext("2d"), f = JSON.parse(JSON.stringify(cpFaceBox(i, im)));
  var rng = document.createElement("input"); rng.type = "range"; rng.min = 10; rng.max = 100; rng.value = Math.round(f.w * 100); rng.style.width = Math.min(cw, 320) + "px";
  var row = document.createElement("div"); row.style.cssText = "display:flex;gap:8px";
  var mk = function(t, acc){ var b = document.createElement("button"); b.textContent = t; b.style.cssText = "padding:10px 16px;border-radius:10px;border:1px solid #444;font-size:15px;" + (acc ? "background:#F2C14E;color:#1A1200;border-color:#F2C14E;font-weight:700" : "background:#1f1f1f;color:#eee"); row.appendChild(b); return b; };
  var save = mk("حفظ", true), del = mk("حذف الصورة"), cancel = mk("إلغاء");
  var tip = document.createElement("div"); tip.style.cssText = "color:#ddd;font-size:14px"; tip.textContent = "حرّك الإطار على الوجه، وكبّره أو صغّره من الشريط";
  function paint(){
    c.drawImage(im, 0, 0, cw, ch); var w = f.w * cw, h = w * 1.25, x = f.cx * cw - w / 2, y = f.cy * ch - h / 2;
    c.fillStyle = "rgba(0,0,0,.55)"; c.fillRect(0, 0, cw, y); c.fillRect(0, y + h, cw, ch - y - h); c.fillRect(0, y, x, h); c.fillRect(x + w, y, cw - x - w, h);
    c.strokeStyle = "#F2C14E"; c.lineWidth = 3; c.strokeRect(x, y, w, h);
  }
  var drag = null;
  cv.onpointerdown = function(e){ var r = cv.getBoundingClientRect(); drag = { x: e.clientX, y: e.clientY, cx: f.cx, cy: f.cy, k: cw / r.width }; cv.setPointerCapture(e.pointerId); };
  cv.onpointermove = function(e){ if (!drag) return; f.cx = Math.max(0, Math.min(1, drag.cx + (e.clientX - drag.x) * drag.k / cw)); f.cy = Math.max(0, Math.min(1, drag.cy + (e.clientY - drag.y) * drag.k / ch)); paint(); };
  cv.onpointerup = cv.onpointercancel = function(){ drag = null; };
  rng.oninput = function(){ f.w = +rng.value / 100; paint(); };
  var close = function(){ wrap.remove(); };
  save.onclick = function(){ var fs = cpGet("faces", []); fs[i] = f; cpSet("faces", fs); close(); done(); };
  del.onclick = function(){ var ps = cpGet("players", []), fs = cpGet("faces", []); ps.splice(i, 1); fs.splice(i, 1); cpSet("players", ps); cpSet("faces", fs); close(); done(); };
  cancel.onclick = close;
  wrap.appendChild(tip); wrap.appendChild(cv); wrap.appendChild(rng); wrap.appendChild(row); document.body.appendChild(wrap); paint();
}
var CP_POSES = {
  run: { h: [0.05, 0.92], s: [0.03, 0.8], p: [-0.02, 0.5], l: [[[0.16, 0.66], [0.27, 0.75]], [[-0.1, 0.67], [-0.21, 0.57]], [[0.15, 0.32], [0.09, 0.03]], [[-0.13, 0.3], [-0.32, 0.2]]] },
  kick: { h: [0, 0.92], s: [0, 0.8], p: [0, 0.5], l: [[[-0.16, 0.78], [-0.31, 0.86]], [[0.15, 0.72], [0.29, 0.8]], [[-0.05, 0.27], [-0.06, 0.02]], [[0.19, 0.44], [0.39, 0.49]]], ball: [0.52, 0.5] },
  win: { h: [0, 0.9], s: [0, 0.79], p: [0, 0.5], l: [[[-0.15, 0.93], [-0.22, 1.08]], [[0.15, 0.93], [0.22, 1.08]], [[-0.08, 0.27], [-0.13, 0.02]], [[0.08, 0.27], [0.13, 0.02]]] }
};
function cpAthlete(c, cx, gy, s, pose, flip, kit){
  var P = CP_POSES[pose], X = function(v){ return cx + (flip ? -v[0] : v[0]) * s; }, Y = function(v){ return gy - v[1] * s; };
  var g = c.createLinearGradient(0, gy - s, 0, gy); g.addColorStop(0, "#FFF1B8"); g.addColorStop(0.5, "#E2B24C"); g.addColorStop(1, "#8C5E14");
  c.save(); c.lineCap = "round"; c.lineJoin = "round"; c.shadowColor = "rgba(247,212,106,.8)"; c.shadowBlur = s * 0.08; c.strokeStyle = g; c.fillStyle = g;
  var limb = function(l, from, w, col){ c.lineWidth = w; c.strokeStyle = col; c.beginPath(); c.moveTo(X(from), Y(from)); c.lineTo(X(l[0]), Y(l[0])); c.lineTo(X(l[1]), Y(l[1])); c.stroke(); };
  var body = function(w, col){ c.lineWidth = w; c.strokeStyle = col; c.beginPath(); c.moveTo(X(P.s), Y(P.s)); c.lineTo(X(P.p), Y(P.p)); c.stroke(); };
  if (kit){ // a gold edge, then the shirt (body and arms) and the shorts and socks (legs) in the team's colours
    body(s * 0.16, g); P.l.forEach(function(l, i){ limb(l, i < 2 ? P.s : P.p, s * 0.105, g); });
    c.shadowBlur = 0; body(s * 0.13, kit.a); P.l.forEach(function(l, i){ limb(l, i < 2 ? P.s : P.p, s * 0.08, i < 2 ? kit.a : kit.b); }); c.fillStyle = g;
  } else { body(s * 0.13, g); P.l.forEach(function(l, i){ limb(l, i < 2 ? P.s : P.p, s * 0.08, g); }); }
  c.beginPath(); c.arc(X(P.h), Y(P.h), s * 0.075, 0, 7); c.fill();
  if (P.ball){ c.fillStyle = "#FFFFFF"; c.beginPath(); c.arc(X(P.ball), Y(P.ball), s * 0.06, 0, 7); c.fill(); }
  c.restore();
}
// The players in a band of the poster: uploaded pictures side by side on a slant (fading at the foot), else three figures.
function cpHero(c, x, y, w, h, players, seed, alpha, kit){
  c.save(); c.globalAlpha = alpha || 1;
  if (players.length){
    var n = Math.min(3, players.length), pw = w / n;
    for (var i = 0; i < n; i++){ var im = players[(i + seed) % players.length], x0 = x + i * pw;
      c.save(); c.beginPath(); c.moveTo(x0 + 50, y); c.lineTo(x0 + pw + 50, y); c.lineTo(x0 + pw - 50, y + h); c.lineTo(x0 - 50, y + h); c.closePath(); c.clip();
      var s = Math.max((pw + 100) / im.naturalWidth, h / im.naturalHeight); c.drawImage(im, x0 - 50 + (pw + 100 - im.naturalWidth * s) / 2, y + (h - im.naturalHeight * s) * 0.2, im.naturalWidth * s, im.naturalHeight * s);
      cpTint(c, x0 - 60, y, pw + 120, h, kit); c.restore();
      if (i){ c.strokeStyle = cpGold(c, y, y + h); c.lineWidth = 6; c.beginPath(); c.moveTo(x0 + 50, y); c.lineTo(x0 - 50, y + h); c.stroke(); } }
    var f = c.createLinearGradient(0, y + h * 0.55, 0, y + h); f.addColorStop(0, "rgba(6,6,6,0)"); f.addColorStop(1, "rgba(6,6,6,1)"); c.fillStyle = f; c.fillRect(x, y + h * 0.55, w, h * 0.45 + 2);
  } else {
    var poses = [["run", false], ["kick", true], ["win", false]], sz = Math.min(h * 0.86, w / 3.2);
    poses.forEach(function(q, i){ cpAthlete(c, x + w * (0.2 + i * 0.3), y + h * (i === 1 ? 0.96 : 0.9), i === 1 ? sz * 1.12 : sz, q[0], q[1], kit); });
  }
  c.restore();
}
// A team's colour laid over the lower part of a picture (where the shirt is), keeping its light and shade.
// An approximation: the shirt takes the colour, and so does what is around it at that height.
function cpTint(c, x, y, w, h, kit){
  if (!kit) return;
  var g = c.createLinearGradient(0, y + h * 0.35, 0, y + h * 0.6); g.addColorStop(0, hexA(kit.a, 0)); g.addColorStop(1, hexA(kit.a, 0.85));
  c.save(); c.globalCompositeOperation = "color"; c.fillStyle = g; c.fillRect(x, y + h * 0.35, w, h * 0.65); c.restore();
}
// A player card (shield shape): the kit's colours, a gold edge, the face inside; empty, a silhouette and «صورة اللاعب».
function cpCard(c, x, y, w, h, face, kit, big){
  var path = function(){ c.beginPath(); c.moveTo(x + w * 0.5, y); c.lineTo(x + w, y + h * 0.08); c.lineTo(x + w, y + h * 0.82); c.lineTo(x + w * 0.5, y + h); c.lineTo(x, y + h * 0.82); c.lineTo(x, y + h * 0.08); c.closePath(); };
  var k = kit || { a: "#2A2418", b: "#E2B24C" }, g = c.createLinearGradient(0, y, 0, y + h); g.addColorStop(0, k.a); g.addColorStop(1, "#0B0B0B");
  c.save(); c.shadowColor = "rgba(247,212,106,.6)"; c.shadowBlur = big ? 40 : 24; path(); c.fillStyle = g; c.fill(); c.restore();
  c.save(); path(); c.clip();
  if (face){ var s = Math.max(w / face.naturalWidth, (h * 0.86) / face.naturalHeight); c.drawImage(face, x + (w - face.naturalWidth * s) / 2, y + h * 0.04, face.naturalWidth * s, face.naturalHeight * s);
    var f = c.createLinearGradient(0, y + h * 0.6, 0, y + h); f.addColorStop(0, "rgba(0,0,0,0)"); f.addColorStop(1, hexA(k.a, 0.95)); c.fillStyle = f; c.fillRect(x, y + h * 0.6, w, h * 0.4); }
  else { c.fillStyle = "rgba(255,255,255,.18)"; c.beginPath(); c.arc(x + w / 2, y + h * 0.36, w * 0.17, 0, 7); c.fill(); c.beginPath(); c.ellipse(x + w / 2, y + h * 0.78, w * 0.34, h * 0.22, 0, Math.PI, 0); c.fill();
    c.setLineDash([12, 10]); c.strokeStyle = "rgba(255,255,255,.45)"; c.lineWidth = 3; c.strokeRect(x + w * 0.12, y + h * 0.12, w * 0.76, h * 0.66); c.setLineDash([]);
    dFont(c, Math.round(w * 0.11), "800"); c.fillStyle = "rgba(255,255,255,.75)"; c.textAlign = "center"; c.fillText("صورة اللاعب", x + w / 2, y + h * 0.9); }
  c.restore(); path(); c.lineWidth = big ? 8 : 6; c.strokeStyle = cpGold(c, y, y + h); c.stroke();
}
// A ready-made player (head to hips) in the team's kit, in one of four poses; the uploaded face goes on the head.
var CP_ARMS = {
  "حماس": [[[0.36, 0.18], [0.3, -0.05]], [[-0.3, 0.56], [-0.12, 0.47]]],
  "احتفال": [[[0.34, 0.12], [0.37, -0.12]], [[-0.34, 0.12], [-0.37, -0.12]]],
  "شغف": [[[0.3, 0.6], [0.06, 0.44]], [[-0.3, 0.62], [-0.35, 0.9]]],
  "صراخ": [[[0.41, 0.56], [0.22, 0.42]], [[-0.41, 0.56], [-0.22, 0.42]]]
};
function cpBody(c, cx, top, s, pose, kit, face){
  var k = kit || { a: "#14161C", b: "#E2B24C" }, skin = "#C98E68", P = function(v){ return [cx + v[0] * s, top + v[1] * s]; };
  c.save(); c.lineCap = "round"; c.lineJoin = "round";
  // Neck and torso (shirt), a collar and stripes in the second colour.
  c.fillStyle = "#B97C58"; c.fillRect(cx - s * 0.055, top + s * 0.19, s * 0.11, s * 0.13);
  var sh = c.createLinearGradient(cx - s * 0.2, 0, cx + s * 0.2, 0); sh.addColorStop(0, k.a); sh.addColorStop(0.5, k.a); sh.addColorStop(1, "rgba(0,0,0,.35)");
  c.beginPath(); c.moveTo(cx - s * 0.22, top + s * 0.31); c.quadraticCurveTo(cx, top + s * 0.27, cx + s * 0.22, top + s * 0.31); c.lineTo(cx + s * 0.18, top + s * 1.02); c.lineTo(cx - s * 0.18, top + s * 1.02); c.closePath();
  c.fillStyle = k.a; c.fill(); c.fillStyle = sh; c.globalAlpha = 0.35; c.fill(); c.globalAlpha = 1;
  c.strokeStyle = k.b; c.lineWidth = s * 0.02; c.beginPath(); c.moveTo(cx - s * 0.06, top + s * 0.29); c.lineTo(cx, top + s * 0.37); c.lineTo(cx + s * 0.06, top + s * 0.29); c.stroke();
  c.beginPath(); c.moveTo(cx - s * 0.205, top + s * 0.36); c.lineTo(cx - s * 0.17, top + s * 1.0); c.moveTo(cx + s * 0.205, top + s * 0.36); c.lineTo(cx + s * 0.17, top + s * 1.0); c.stroke();
  // Arms: sleeve in the kit, then the forearm and a fist.
  (CP_ARMS[pose] || CP_ARMS["حماس"]).forEach(function(arm, i){
    var sp = P([i ? -0.19 : 0.19, 0.34]), el = P(arm[0]), hd = P(arm[1]), mid = [sp[0] + (el[0] - sp[0]) * 0.55, sp[1] + (el[1] - sp[1]) * 0.55];
    var fa = c.createLinearGradient(el[0] - s * 0.05, el[1], el[0] + s * 0.05, el[1]); fa.addColorStop(0, "#A86E4C"); fa.addColorStop(0.5, skin); fa.addColorStop(1, "#A86E4C");
    c.strokeStyle = fa; c.lineWidth = s * 0.088; c.beginPath(); c.moveTo(mid[0], mid[1]); c.lineTo(el[0], el[1]); c.lineTo(hd[0], hd[1]); c.stroke();
    c.fillStyle = "#B97C58"; c.beginPath(); c.ellipse(hd[0], hd[1], s * 0.058, s * 0.052, 0, 0, 7); c.fill();
    c.strokeStyle = k.a; c.lineWidth = s * 0.12; c.beginPath(); c.moveTo(sp[0], sp[1]); c.lineTo(mid[0], mid[1]); c.stroke();
    c.fillStyle = k.a; c.beginPath(); c.arc(sp[0], sp[1], s * 0.075, 0, 7); c.fill();
    c.strokeStyle = k.b; c.lineWidth = s * 0.014; c.beginPath(); c.moveTo(mid[0] - s * 0.05, mid[1]); c.lineTo(mid[0] + s * 0.05, mid[1]); c.stroke();
  });
  // The head: the face from the upload, else an empty head waiting for one.
  var hx = cx, hy = top + s * 0.11, rx = s * 0.11, ry = s * 0.137;
  c.save(); c.beginPath(); c.ellipse(hx, hy, rx, ry, 0, 0, 7); c.clip();
  if (face){ var fw = rx * 2.5, fh = fw * 1.25; c.drawImage(face, hx - fw / 2, hy - fh * 0.42, fw, fh); }
  else { c.fillStyle = "#3A3A3A"; c.fillRect(hx - rx, hy - ry, rx * 2, ry * 2); dFont(c, Math.round(s * 0.09), "900"); c.fillStyle = "#9A9A9A"; c.textAlign = "center"; c.fillText("؟", hx, hy + s * 0.035); }
  c.restore(); c.lineWidth = s * 0.012; c.strokeStyle = "rgba(0,0,0,.35)"; c.beginPath(); c.ellipse(hx, hy, rx, ry, 0, 0, 7); c.stroke();
  c.restore();
}
function cpGold(c, y0, y1){ var g = c.createLinearGradient(0, y0, 0, y1); g.addColorStop(0, "#FFF4C2"); g.addColorStop(0.35, "#F7D46A"); g.addColorStop(0.65, "#D9A63A"); g.addColorStop(1, "#8C5E14"); return g; }
function cpSilver(c, y0, y1){ var g = c.createLinearGradient(0, y0, 0, y1); g.addColorStop(0, "#FFFFFF"); g.addColorStop(0.5, "#E6E8EE"); g.addColorStop(1, "#9AA0AE"); return g; }
// Big 3D-looking text: a dark extrusion, then the fill.
function cpBig(c, text, x, y, size, fill, ltr){
  c.save(); if (ltr) c.direction = "ltr"; dFont(c, size, "900"); c.lineJoin = "round";
  for (var d = 8; d > 0; d -= 2){ c.fillStyle = "rgba(0,0,0,.55)"; c.fillText(text, x + d * 0.6, y + d); }
  c.lineWidth = size * 0.035; c.strokeStyle = "#3A2606"; c.strokeText(text, x, y); c.fillStyle = fill; c.fillText(text, x, y); c.restore();
}
function cpBg(c, W, H, a){
  var g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, shade(a, 0.42)); g.addColorStop(0.45, shade(a, 0.26)); g.addColorStop(1, shade(a, 0.09)); c.fillStyle = g; c.fillRect(0, 0, W, H);
  var r = c.createRadialGradient(W / 2, H * 0.4, 50, W / 2, H * 0.4, 1100); r.addColorStop(0, hexA(a, 0.36)); r.addColorStop(1, hexA(a, 0)); c.fillStyle = r; c.fillRect(0, 0, W, H);
}
function hexA(h, al){ var n = parseInt(h.slice(1), 16); return "rgba(" + (n >> 16) + "," + (n >> 8 & 255) + "," + (n & 255) + "," + al + ")"; }
// Stadium: banks of floodlights, beams, the crowd's glow and the pitch below.
function cpStadium(c, W, H){
  var p = c.createLinearGradient(0, H * 0.62, 0, H); p.addColorStop(0, "rgba(20,70,30,0)"); p.addColorStop(0.3, "rgba(24,90,40,.55)"); p.addColorStop(1, "rgba(10,40,18,.9)"); c.fillStyle = p; c.fillRect(0, H * 0.62, W, H * 0.38);
  c.save(); c.globalCompositeOperation = "lighter";
  [[110, 170], [W - 110, 170], [330, 90], [W - 330, 90]].forEach(function(o){
    var b = c.createRadialGradient(o[0], o[1], 5, o[0], o[1], 520); b.addColorStop(0, "rgba(255,255,255,.95)"); b.addColorStop(0.08, "rgba(255,250,230,.45)"); b.addColorStop(1, "rgba(255,255,255,0)"); c.fillStyle = b; c.fillRect(o[0] - 520, o[1] - 520, 1040, 1040);
    c.fillStyle = "#fff"; for (var i = 0; i < 4; i++) for (var j = 0; j < 2; j++){ c.beginPath(); c.arc(o[0] - 45 + i * 30, o[1] - 12 + j * 24, 8, 0, 7); c.fill(); }
  });
  c.restore();
}
function cpSparks(c, W, H, seed, col){
  var r = ddRng(seed); c.save(); c.globalCompositeOperation = "lighter";
  for (var i = 0; i < 140; i++){ var x = r() * W, y = r() * H, l = 6 + r() * 26, a = -0.9 + r() * 0.5; c.strokeStyle = r() < 0.6 ? "rgba(255,190,80," + (0.4 + r() * 0.6) + ")" : col; c.lineWidth = 2 + r() * 3;
    c.beginPath(); c.moveTo(x, y); c.lineTo(x + Math.cos(a) * l, y + Math.sin(a) * l); c.stroke(); }
  c.restore();
}
function cpBolt(c, x, y, len, ang, seed, col){
  var r = ddRng(seed); c.save(); c.globalCompositeOperation = "lighter"; c.shadowColor = col; c.shadowBlur = 40;
  [[9, col], [3, "#FFFFFF"]].forEach(function(s){ var rr = ddRng(seed); c.strokeStyle = s[1]; c.lineWidth = s[0]; c.beginPath(); c.moveTo(x, y); var px = x, py = y;
    for (var i = 0; i < 14; i++){ px += Math.cos(ang) * len / 14 + (rr() - 0.5) * 90; py += Math.sin(ang) * len / 14 + (rr() - 0.5) * 40; c.lineTo(px, py); } c.stroke(); });
  c.restore();
}
function cpLogo(c, logo, x, y, s){
  if (logo){ var w = s * (logo.naturalWidth / logo.naturalHeight || 1); c.drawImage(logo, x - w / 2, y, w, s); }
  c.textAlign = "center"; dFont(c, s * 0.48, "900"); c.fillStyle = cpGold(c, y + s, y + s * 1.6); c.direction = "ltr"; c.fillText("RAJA TV", x, y + s * 1.52); c.direction = "rtl";
  dFont(c, s * 0.24, "800"); c.fillStyle = "#F2E2B0"; c.fillText("رجا تي في", x, y + s * 1.85);
}
function cpCall(c, text, x, y, w, a){
  c.save(); c.shadowColor = "rgba(247,212,106,.7)"; c.shadowBlur = 30; c.fillStyle = "#0B0B0B"; roundRect(x - w / 2, c, y - 60, w, 112, 56); c.fill(); c.restore();
  c.lineWidth = 6; c.strokeStyle = cpGold(c, y - 60, y + 52); roundRect(x - w / 2, c, y - 60, w, 112, 56); c.stroke();
  dFont(c, 54, "900"); c.fillStyle = "#FFFFFF"; c.textAlign = "center"; c.fillText(text, x, y + 16);
}
// The plans: as rows (name | old struck | new) or as cards.
function cpRows(c, plans, x, y, w, h, gap, a, end){
  if (end && plans.length) h = Math.max(56, Math.min(h, Math.floor((end - y) / plans.length) - gap));
  plans.forEach(function(p, i){
    var yy = y + i * (h + gap), k = h / 150; c.fillStyle = "rgba(12,12,12,.82)"; roundRect(x, c, yy, w, h, 26 * k); c.fill(); c.lineWidth = 4; c.strokeStyle = cpGold(c, yy, yy + h); c.stroke();
    c.textAlign = "right"; dFont(c, Math.round(52 * k), "900"); c.fillStyle = "#FFFFFF"; fit(c, p.name, w * 0.5, Math.round(52 * k), "900"); c.fillText(p.name, x + w - 34, yy + h / 2 + 18 * k);
    // New price (big, gold) and «ريال», then the old price struck through, on one line.
    var base = yy + h / 2 + 30 * k; c.textAlign = "left"; c.direction = "ltr";
    dFont(c, Math.round(84 * k), "900"); c.fillStyle = cpGold(c, yy + 10, yy + h - 10); c.fillText(String(p.now), x + 36, base); var nw = c.measureText(String(p.now)).width;
    dFont(c, Math.round(36 * k), "800"); c.fillText("ريال", x + 48 + nw, base - 4 * k); var rw = c.measureText("ريال").width;
    dFont(c, Math.round(42 * k), "800"); c.fillStyle = "#B9BCC6"; var o = String(p.old), ox = x + 84 + nw + rw; c.fillText(o, ox, base - 6 * k);
    var ow = c.measureText(o).width; c.strokeStyle = "#FF2D3D"; c.lineWidth = Math.max(3, 5 * k); c.beginPath(); c.moveTo(ox - 6, base - 14 * k); c.lineTo(ox + ow + 6, base - 34 * k); c.stroke();
    c.direction = "rtl"; c.textAlign = "center";
  });
  return y + plans.length * (h + gap);
}
function cpCards(c, plans, y, W, a){
  var n = plans.length, gap = 22, w = Math.min(310, (W - 140 - (n - 1) * gap) / n), x0 = (W + (n * w + (n - 1) * gap)) / 2;
  plans.forEach(function(p, i){
    var x = x0 - (i + 1) * w - i * gap, h = 330; c.fillStyle = "rgba(10,10,10,.85)"; roundRect(x, c, y, w, h, 28); c.fill(); c.lineWidth = 4; c.strokeStyle = cpGold(c, y, y + h); c.stroke();
    var cx = x + w / 2; dFont(c, 50, "900"); c.fillStyle = "#FFFFFF"; c.fillText(p.name, cx, y + 70);
    c.fillStyle = "rgba(247,212,106,.45)"; c.fillRect(x + 30, y + 96, w - 60, 2);
    dFont(c, 40, "800"); c.fillStyle = "#B9BCC6"; var o = p.old + " ريال"; c.fillText(o, cx, y + 160); var ow = c.measureText(o).width;
    c.strokeStyle = "#FF2D3D"; c.lineWidth = 5; c.beginPath(); c.moveTo(cx - ow / 2 - 6, y + 152); c.lineTo(cx + ow / 2 + 6, y + 134); c.stroke();
    dFont(c, 96, "900"); c.fillStyle = cpGold(c, y + 180, y + 270); c.fillText(String(p.now), cx, y + 262); dFont(c, 36, "800"); c.fillText("ريال", cx, y + 306);
  });
  return y + 330;
}
function cpPct(c, pc, x, y, size){ cpBig(c, pc + "%", x, y, size, cpGold(c, y - size * 0.8, y), true); }
function cpRibbon(c, text, x, y, w, seed, tilt){
  ddBrush(c, x - w / 2, y - 60, w, 110, "#E2B24C", seed, tilt); c.save(); c.translate(x, y); c.rotate(tilt); dFont(c, 56, "900"); c.fillStyle = "#1A1000"; c.textAlign = "center"; c.fillText(text, 0, 18); c.restore();
}
function campaignPoster(tpl, logo, M, pc, plans, A, seed){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  c.direction = "rtl"; c.textAlign = "center"; c.textBaseline = "alphabetic";
  var pics = A.pics || [], crests = A.crests || [], sportFirst = M.pics === "sport", y, i;
  var nRows = Math.max(1, plans.length), rowH = nRows > 3 ? Math.max(84, Math.floor(470 / nRows) - 10) : 150, gap = nRows > 3 ? 10 : 18, players = A.players || [], kit = A.kit || null, kit2 = A.kit2 || null, cast = A.cast || [];
  cpBg(c, W, H, M.a);
  if (tpl === 0){ // stadium, diagonal slashes, crests or posters, the mood's head in gold
    cpStadium(c, W, H);
    [[M.a, 0, 170], ["#E2B24C", 120, 120], ["#14215C", 230, 100]].forEach(function(b, k){
      c.save(); c.translate(W / 2 + b[1] - 60, 820); c.rotate(-1.05); ddBrush(c, -1300, -b[2] / 2, 2600, b[2], b[0], seed + k * 3, 0); c.restore(); });
    cpSparks(c, W, H, seed, M.a);
    cpLogo(c, logo, W / 2, 50, 150);
    cpBig(c, M.head, W / 2, 500, 120, cpGold(c, 390, 500));
    cpHero(c, 40, 520, W - 80, 380, players, seed, 1, kit);
    y = 940; c.save(); c.fillStyle = "rgba(0,0,0,.6)"; roundRect(140, c, y - 62, W - 280, 90, 45); c.fill(); c.restore();
    dFont(c, 54, "900"); c.fillStyle = "#FFFFFF"; c.fillText("خصم " + pc + "% على جميع الاشتراكات", W / 2, y);
    y = cpRows(c, plans, 90, 1000, W - 180, rowH, gap, M.a, H - 200);
    cpCall(c, "اشترك الآن", W / 2, Math.min(H - 120, y + 120), 520, M.a);
  } else if (tpl === 1){ // lightning, a film strip of posters in flames, «خصومات تصل إلى» and a huge gold %
    cpBolt(c, W + 40, 120, 1300, 2.2, seed, M.a); cpBolt(c, W - 60, 900, 900, 2.6, seed + 4, M.a); cpBolt(c, -40, 1300, 800, -0.4, seed + 8, M.a);
    c.save(); c.translate(260, 520); c.rotate(-0.22); c.fillStyle = "rgba(0,0,0,.8)"; c.fillRect(-330, -230, 760, 460);
    for (i = 0; i < 12; i++){ c.fillStyle = "rgba(255,255,255,.65)"; c.fillRect(-310 + i * 62, -215, 30, 18); c.fillRect(-310 + i * 62, 197, 30, 18); }
    for (i = 0; i < Math.min(3, pics.length); i++) dCover(c, pics[i], -300 + i * 245, -180, 230, 360, 6);
    c.restore(); cpHero(c, W / 2 - 20, 330, W / 2 + 20, 470, players.length ? [players[seed % players.length]] : [], seed, 1, kit); cpSparks(c, W, H, seed, "#FFB347");
    cpLogo(c, logo, W - 230, 70, 140);
    dFont(c, 66, "900"); c.fillStyle = cpGold(c, 820, 900); c.fillText("خصومات تصل إلى", W / 2, 900);
    cpPct(c, pc, W / 2, 1170, 300); cpRibbon(c, "على جميع الاشتراكات", W / 2, 1260, 760, seed, -0.03);
    y = plans.length <= 3 && plans.length > 1 ? cpCards(c, plans, 1330, W, M.a) : cpRows(c, plans, 90, 1330, W - 180, rowH, gap, M.a, H - 240);
    dFont(c, 56, "900"); c.fillStyle = "#FFFFFF"; c.fillText(M.sub, W / 2, Math.min(H - 200, y + 80));
    cpCall(c, "اشترك الآن", W / 2, H - 90, 480, M.a);
  } else if (tpl === 2){ // series: posters in slanted panels with gold dividers, silver head, gold badge
    pics = players.concat(pics); var np = Math.min(4, Math.max(1, pics.length)), pw = W / np;
    for (i = 0; i < np && pics.length; i++){ c.save(); c.beginPath(); c.moveTo(i * pw + 60, 0); c.lineTo((i + 1) * pw + 60, 0); c.lineTo((i + 1) * pw - 60, 820); c.lineTo(i * pw - 60, 820); c.closePath(); c.clip();
      var im = pics[i], s = Math.max((pw + 120) / im.naturalWidth, 820 / im.naturalHeight); c.drawImage(im, i * pw - 60 + (pw + 120 - im.naturalWidth * s) / 2, (820 - im.naturalHeight * s) / 2, im.naturalWidth * s, im.naturalHeight * s); c.restore();
      if (i){ c.strokeStyle = cpGold(c, 0, 820); c.lineWidth = 8; c.beginPath(); c.moveTo(i * pw + 60, 0); c.lineTo(i * pw - 60, 820); c.stroke(); } }
    var f = c.createLinearGradient(0, 520, 0, 860); f.addColorStop(0, "rgba(0,0,0,0)"); f.addColorStop(1, "#060606"); c.fillStyle = f; c.fillRect(0, 520, W, 340);
    if (!players.length) cpHero(c, 60, 260, W - 120, 440, [], seed, 1, kit);
    cpSparks(c, W, H, seed, M.a); cpLogo(c, logo, W / 2, 700, 120);
    cpBig(c, M.head, W / 2, 1080, 128, cpSilver(c, 960, 1080));
    c.save(); c.translate(W / 2, 1170); c.rotate(-0.03); c.fillStyle = cpGold(c, -55, 55); roundRect(-360, c, -55, 720, 100, 18); c.fill(); dFont(c, 50, "900"); c.fillStyle = "#1A1000"; c.fillText("خصومات تصل إلى " + pc + "%", 0, 16); c.restore();
    y = cpRows(c, plans, 90, 1260, W - 180, 140, 16, M.a, H - 190);
    c.save(); c.shadowColor = hexA(M.a, 0.8); c.shadowBlur = 30; c.fillStyle = M.a; roundRect(W / 2 - 250, c, H - 160, 500, 110, 55); c.fill(); c.restore();
    c.lineWidth = 5; c.strokeStyle = cpGold(c, H - 160, H - 50); roundRect(W / 2 - 250, c, H - 160, 500, 110, 55); c.stroke(); dFont(c, 56, "900"); c.fillStyle = "#FFFFFF"; c.fillText("اشترك الآن", W / 2, H - 86);
  } else if (tpl === 3){ // the gold ribbon classic, a faint wall of posters, features
    ddHype(c, W, H, { a: "#F7D46A" }, pics, seed);
    cpHero(c, 0, 300, W, 700, players, seed, players.length ? 0.75 : 0.45, kit);
    cpLogo(c, logo, W / 2, 60, 170);
    c.save(); c.translate(W / 2, 520); c.rotate(-0.04); c.fillStyle = cpGold(c, -55, 55); roundRect(-300, c, -55, 600, 100, 20); c.fill(); dFont(c, 56, "900"); c.fillStyle = "#1A1000"; c.fillText(M.k === "فرصة لا تتكرر" ? "فرصة لا تتكرر" : "خصم حتى", 0, 18); c.restore();
    cpPct(c, pc, W / 2, 860, 330); cpRibbon(c, "على جميع الاشتراكات", W / 2, 950, 840, seed + 2, 0.03);
    y = plans.length <= 3 && plans.length > 1 ? cpCards(c, plans, 1060, W, M.a) : cpRows(c, plans, 90, 1060, W - 180, rowH, gap, M.a, H - 260);
    dFont(c, 40, "800"); c.fillStyle = "#F2E2B0"; c.fillText("⚡ " + M.sub + "    ✔ جودة عالية    ✔ سيرفرات متعددة", W / 2, Math.min(H - 220, y + 90));
    cpCall(c, "لا تفوّت الفرصة", W / 2, H - 110, 560, M.a);
  } else if (tpl === 5){ // face-off: two slanted panels in the two teams' colours, a player in each, VS between
    var k1 = kit || { a: "#1450B4", b: "#FFFFFF" }, k2 = kit2 || { a: "#C8102E", b: "#FFFFFF" };
    [[k1, 0], [k2, 1]].forEach(function(q){ var right = q[1] === 0;
      c.save(); c.beginPath(); if (right){ c.moveTo(W / 2 + 40, 300); c.lineTo(W, 300); c.lineTo(W, 1060); c.lineTo(W / 2 - 40, 1060); } else { c.moveTo(0, 300); c.lineTo(W / 2 + 30, 300); c.lineTo(W / 2 - 50, 1060); c.lineTo(0, 1060); } c.closePath(); c.clip();
      var bg = c.createLinearGradient(0, 300, 0, 1060); bg.addColorStop(0, hexA(q[0].a, 0.95)); bg.addColorStop(1, hexA(q[0].a, 0.35)); c.fillStyle = bg; c.fillRect(0, 300, W, 760);
      var im = players[(seed + q[1]) % Math.max(1, players.length)];
      if (players.length && im){ var sc = Math.max(560 / im.naturalWidth, 760 / im.naturalHeight); c.drawImage(im, (right ? W / 2 : 0) + (560 - im.naturalWidth * sc) / 2 - (right ? 0 : 20), 300 + (760 - im.naturalHeight * sc) * 0.15, im.naturalWidth * sc, im.naturalHeight * sc); cpTint(c, right ? W / 2 - 40 : 0, 300, W / 2 + 40, 760, q[0]); }
      else cpAthlete(c, right ? W * 0.75 : W * 0.25, 1040, 640, right ? "win" : "run", right, q[0]);
      c.restore(); });
    var fd = c.createLinearGradient(0, 860, 0, 1080); fd.addColorStop(0, "rgba(6,6,6,0)"); fd.addColorStop(1, "#060606"); c.fillStyle = fd; c.fillRect(0, 860, W, 220);
    cpLogo(c, logo, W / 2, 40, 110); dFont(c, 54, "900"); c.fillStyle = "#FFFFFF"; c.fillText(M.head, W / 2, 270);
    cpBig(c, "VS", W / 2, 760, 200, cpSilver(c, 600, 760), true);
    c.save(); c.translate(W / 2, 1110); c.fillStyle = cpGold(c, -55, 55); roundRect(-330, c, -55, 660, 100, 50); c.fill(); dFont(c, 52, "900"); c.fillStyle = "#1A1000"; c.fillText("خصم " + pc + "% على الاشتراكات", 0, 16); c.restore();
    y = cpRows(c, plans, 90, 1200, W - 180, rowH, gap, M.a, H - 190); cpCall(c, "اشترك الآن", W / 2, H - 95, 460, M.a);
  } else if (tpl === 6){ // match day: team-coloured brush streaks, a player, MATCH in big letters with «Day» written over it
    var kk = kit || { a: M.a, b: "#E2B24C" };
    ddBrush(c, -150, 200, W + 300, 260, hexA(kk.a, 0.75), seed, -0.5); ddBrush(c, -150, 520, W + 300, 200, hexA(kk.b === "#FFFFFF" ? "#E2B24C" : kk.b, 0.6), seed + 4, 0.45);
    cpSparks(c, W, H, seed, kk.a); cpHero(c, 80, 140, W - 160, 640, players.slice(0, 1).length ? [players[seed % players.length]] : [], seed, 1, kit);
    cpLogo(c, logo, W - 150, 40, 90);
    c.save(); c.direction = "ltr"; dFont(c, 230, "900"); c.lineWidth = 3; c.strokeStyle = "rgba(255,255,255,.9)"; c.fillStyle = "rgba(255,255,255,.92)"; c.fillText("MATCH", W / 2, 960);
    c.font = "italic 700 190px \"Snell Roundhand\", \"Brush Script MT\", \"Segoe Script\", cursive"; c.fillStyle = "#E2B24C"; c.fillText("Day", W / 2 + 90, 1010); c.restore();
    dFont(c, 50, "900"); c.fillStyle = "#FFFFFF"; c.fillText(M.head + " · خصم " + pc + "%", W / 2, 1110);
    y = cpRows(c, plans, 90, 1170, W - 180, rowH, gap, M.a, H - 190); cpCall(c, "اشترك الآن", W / 2, H - 95, 460, M.a);
  } else if (tpl === 7){ // the final: paper ground, huge black letters, two team blocks with a player each, the % in a gold medal
    c.fillStyle = "#EFEDE8"; c.fillRect(0, 0, W, H); var tx = c.createLinearGradient(0, 0, W, H); tx.addColorStop(0, "rgba(0,0,0,.03)"); tx.addColorStop(1, "rgba(0,0,0,.08)"); c.fillStyle = tx; c.fillRect(0, 0, W, H);
    if (logo){ var lw2 = 120 * (logo.naturalWidth / logo.naturalHeight || 1); c.drawImage(logo, W / 2 - lw2 / 2, 40, lw2, 120); }
    c.save(); c.direction = "ltr"; c.font = "italic 700 110px \"Snell Roundhand\", \"Brush Script MT\", cursive"; c.fillStyle = "#C8102E"; c.fillText("The", W / 2 - 120, 260);
    dFont(c, 300, "900"); c.fillStyle = "#1A1A1A"; c.fillText("FINAL", W / 2, 520); c.restore();
    var f1 = kit || { a: "#75AADB", n: "" }, f2 = kit2 || { a: "#C60B1E", n: "" };
    [[f1, 60], [f2, W / 2 + 20]].forEach(function(q, i){ c.fillStyle = q[0].a; c.fillRect(q[1], 620, W / 2 - 80, 560);
      var im = players[(seed + i) % Math.max(1, players.length)];
      if (players.length && im){ c.save(); c.beginPath(); c.rect(q[1], 580, W / 2 - 80, 600); c.clip(); var sc = Math.max((W / 2 - 80) / im.naturalWidth, 600 / im.naturalHeight); c.drawImage(im, q[1] + (W / 2 - 80 - im.naturalWidth * sc) / 2, 580, im.naturalWidth * sc, im.naturalHeight * sc); cpTint(c, q[1], 580, W / 2 - 80, 600, q[0]); c.restore(); }
      else cpAthlete(c, q[1] + (W / 2 - 80) / 2, 1160, 520, i ? "win" : "kick", !!i, q[0]); });
    c.save(); c.shadowColor = "rgba(0,0,0,.35)"; c.shadowBlur = 30; c.fillStyle = "#1A1A1A"; c.beginPath(); c.arc(W / 2, 900, 150, 0, 7); c.fill(); c.restore();
    c.lineWidth = 10; c.strokeStyle = cpGold(c, 750, 1050); c.beginPath(); c.arc(W / 2, 900, 150, 0, 7); c.stroke(); cpBig(c, pc + "%", W / 2, 945, 110, cpGold(c, 860, 945), true);
    dFont(c, 46, "900"); c.fillStyle = "#1A1A1A"; c.fillText(M.head + " · على جميع الاشتراكات", W / 2, 1250);
    y = cpRows(c, plans, 90, 1290, W - 180, rowH, gap, M.a, H - 170);
    c.direction = "ltr"; dFont(c, 30, "700"); c.fillStyle = "#555"; c.fillText("O N E   D R E A M .   O N E   C H A M P I O N .", W / 2, H - 60); c.direction = "rtl";
  } else if (tpl === 8){ // cinema: a dark smoky room, a light from above, the cast of the series and films
    var beam = c.createRadialGradient(W / 2, 0, 10, W / 2, 0, 1100); beam.addColorStop(0, "rgba(255,255,240,.55)"); beam.addColorStop(0.3, "rgba(255,240,200,.12)"); beam.addColorStop(1, "rgba(0,0,0,0)");
    c.fillStyle = beam; c.beginPath(); c.moveTo(W / 2 - 60, 0); c.lineTo(W / 2 + 60, 0); c.lineTo(W, 1100); c.lineTo(0, 1100); c.closePath(); c.fill();
    var room = cast.length ? cast : pics;
    if (room.length){ var im8 = room[seed % room.length], sc8 = Math.max(W / im8.naturalWidth, 980 / im8.naturalHeight); c.save(); c.globalAlpha = 0.95; c.drawImage(im8, (W - im8.naturalWidth * sc8) / 2, 120, im8.naturalWidth * sc8, im8.naturalHeight * sc8); c.restore(); }
    var r8 = ddRng(seed + 2); for (var q8 = 0; q8 < 14; q8++){ var sm = c.createRadialGradient(r8() * W, 200 + r8() * 900, 10, r8() * W, 200 + r8() * 900, 260); sm.addColorStop(0, "rgba(200,200,210,.10)"); sm.addColorStop(1, "rgba(200,200,210,0)"); c.fillStyle = sm; c.fillRect(0, 0, W, H); }
    var fd8 = c.createLinearGradient(0, 760, 0, 1120); fd8.addColorStop(0, "rgba(6,6,6,0)"); fd8.addColorStop(1, "#060606"); c.fillStyle = fd8; c.fillRect(0, 760, W, 360);
    cpLogo(c, logo, W / 2, 30, 100);
    cpBig(c, M.k === "رياضي" ? "أقوى الأفلام والمسلسلات" : M.head, W / 2, 1060, 96, cpSilver(c, 970, 1060));
    c.save(); c.translate(W / 2, 1150); c.fillStyle = cpGold(c, -50, 50); roundRect(-320, c, -50, 640, 92, 46); c.fill(); dFont(c, 48, "900"); c.fillStyle = "#1A1000"; c.fillText("خصومات تصل إلى " + pc + "%", 0, 16); c.restore();
    y = cpRows(c, plans, 90, 1230, W - 180, rowH, gap, M.a, H - 190); cpCall(c, "اشترك الآن", W / 2, H - 95, 460, M.a);
  } else if (tpl === 9){ // player cards: shield-shaped frames in the kit's colours; each takes a face, the rest wait empty
    cpStadium(c, W, H); cpSparks(c, W, H, seed, M.a);
    cpLogo(c, logo, W / 2, 30, 110); cpBig(c, M.head, W / 2, 300, 84, cpGold(c, 230, 300));
    var slots = [[70, 340, 290, 400], [395, 320, 290, 420], [720, 340, 290, 400], [215, 770, 270, 360], [595, 770, 270, 360]];
    slots.forEach(function(sl, i){ cpCard(c, sl[0], sl[1], sl[2], sl[3], players.length ? players[(i + seed) % players.length] : null, i % 2 && kit2 ? kit2 : kit, i === 1); });
    c.save(); c.translate(W / 2, 1200); c.fillStyle = cpGold(c, -50, 50); roundRect(-330, c, -50, 660, 92, 46); c.fill(); dFont(c, 48, "900"); c.fillStyle = "#1A1000"; c.fillText("خصم " + pc + "% على الاشتراكات", 0, 16); c.restore();
    y = cpRows(c, plans, 90, 1270, W - 180, rowH, gap, M.a, H - 190); cpCall(c, "اشترك الآن", W / 2, H - 95, 460, M.a);
  } else if (tpl === 10){ // ready-made players in the team's kit, the uploaded faces on them, in the chosen poses
    cpStadium(c, W, H);
    ddBrush(c, -200, 560, W + 400, 140, hexA((kit || { a: M.a }).a, 0.7), seed, -0.35); ddBrush(c, -200, 700, W + 400, 100, "rgba(226,178,76,.65)", seed + 3, -0.35);
    cpSparks(c, W, H, seed, M.a);
    cpLogo(c, logo, W / 2, 30, 100); cpBig(c, M.head, W / 2, 290, 84, cpGold(c, 220, 290));
    var poses = A.pose >= 0 ? [CP_BODY_POSES[A.pose], CP_BODY_POSES[A.pose], CP_BODY_POSES[A.pose]] : [CP_BODY_POSES[(seed + 1) % 4], CP_BODY_POSES[seed % 4], CP_BODY_POSES[(seed + 2) % 4]];
    var faces = A.faces || [];
    cpBody(c, W * 0.2, 470, 520, poses[0], kit2 || kit, faces[1 % Math.max(1, faces.length)] || null);
    cpBody(c, W * 0.8, 470, 520, poses[2], kit2 || kit, faces[2 % Math.max(1, faces.length)] || null);
    cpBody(c, W / 2, 360, 700, poses[1], kit, faces[0] || null);
    var fb = c.createLinearGradient(0, 900, 0, 1130); fb.addColorStop(0, "rgba(6,6,6,0)"); fb.addColorStop(1, "#060606"); c.fillStyle = fb; c.fillRect(0, 900, W, 230);
    c.save(); c.translate(W / 2, 1150); c.fillStyle = cpGold(c, -50, 50); roundRect(-330, c, -50, 660, 92, 46); c.fill(); dFont(c, 48, "900"); c.fillStyle = "#1A1000"; c.fillText("خصم " + pc + "% على الاشتراكات", 0, 16); c.restore();
    y = cpRows(c, plans, 90, 1230, W - 180, rowH, gap, M.a, H - 190); cpCall(c, "اشترك الآن", W / 2, H - 95, 460, M.a);
  } else { // splash: a picture band, the mood's colour splashed behind a white %, rows, a brush note
    cpStadium(c, W, H);
    if (players.length) cpHero(c, 0, 0, W, 540, players, seed, 0.95, kit);
    else { cpAthlete(c, 170, 520, 380, "run", false, kit); cpAthlete(c, W - 170, 520, 380, "win", false, kit); }
    cpLogo(c, logo, W / 2, 60, 130);
    dFont(c, 44, "800"); c.fillStyle = "#FFFFFF"; c.fillText("كل قنواتك ومحتواك في مكان واحد", W / 2, 560);
    cpRibbon(c, "خصومات تصل إلى", W / 2, 650, 640, seed, -0.03);
    ddBrush(c, 70, 700, W - 140, 290, M.a, seed + 9, -0.02); cpBig(c, pc + "%", W / 2, 940, 260, "#FFFFFF", true);
    y = cpRows(c, plans, 90, 1030, W - 180, rowH, gap, M.a, H - 330);
    cpRibbon(c, "الخصم يطبق على جميع الاشتراكات", W / 2, Math.min(H - 250, y + 80), 880, seed + 11, -0.03);
    cpCall(c, "اشترك الآن", W / 2, H - 100, 460, M.a);
  }
  return cv;
}
// The message sent with a poster.
function cpText(M, pc, srv, plans){
  var L = ["🦅 RAJA TV — " + M.head, "🔥 خصم " + pc + "% على الاشتراكات", ""];
  plans.forEach(function(p){ L.push("📦 " + p.name + ": بدل " + p.old + " ريال صار بـ " + p.now + " ريال"); });
  L.push("", "✨ " + M.sub, "📺 قنوات ⚽ مباريات 🎬 أفلام 🍿 مسلسلات", "📩 راسلنا الحين واشترك");
  if (S.data.downloader_code) L.push("⬇️ كود التطبيق في Downloader: " + S.data.downloader_code);
  return L.join("\n");
}
function campaignCard(){
  var list = cpPrices(), sel = cpGet("srv", list[0] ? list[0].id : 0), on = cpGet("plans", ["y", "h", "q"]), mood = cpGet("mood", 0), tpl = cpGet("tpl", -1), rnd = cpGet("rnd", true), pc = cpGet("pc", 50);
  var chip = function(attr, v, label, act){ return '<button class="btn' + (act ? ' acc' : '') + '" ' + attr + '="' + v + '" style="padding:6px 12px;font-size:13px">' + esc(label) + '</button>'; };
  return '<div class="card"><b>🦅 RAJA TV DISCOUNT CAMPAIGN</b>' +
    '<div class="small muted">كل سيرفر بسعره الأساسي، والخصم ينحسب من السعر الأساسي فقط. الأسعار الأساسية ما تتغير.</div>' +
    '<div class="small muted" style="margin-top:10px">الأسعار الأساسية لكل سيرفر (سنة · 6 أشهر · 3 أشهر — فاضي = ما عنده هالاشتراك)</div>' +
    '<label style="display:flex;gap:6px;align-items:center;margin-top:6px"><input type="radio" name="cpsrv" value="-1"' + (sel === -1 ? ' checked' : '') + '>كل السيرفرات (كل سيرفر بسعره)</label>' +
    list.map(function(s){ return '<div class="row" style="gap:6px;align-items:center;margin-top:6px"><label style="flex:1;display:flex;gap:6px;align-items:center"><input type="radio" name="cpsrv" value="' + s.id + '"' + (s.id === sel ? ' checked' : '') + '>' + esc(s.name) + '</label>' +
      CP_PLANS.map(function(p){ return '<input data-cp="' + s.id + ':' + p[0] + '" type="number" min="1" value="' + (s[p[0]] === "" ? "" : s[p[0]]) + '" placeholder="—" style="width:70px;text-align:center">'; }).join("") + '</div>'; }).join("") +
    '<div class="small muted" style="margin-top:10px">الاشتراكات في البوستر</div><div class="row" id="cpPlans" style="gap:6px;flex-wrap:wrap;margin-top:6px">' + CP_PLANS.map(function(p){ return chip("data-p", p[0], p[1], on.indexOf(p[0]) >= 0); }).join("") + '</div>' +
    '<div class="small muted" style="margin-top:10px">نسبة الخصم</div><div class="row" style="gap:8px;align-items:center;margin-top:6px">' + chip("data-r", 1, "🎲 عشوائي 1–88%", rnd) +
    '<input id="cpPc" type="range" min="1" max="88" step="1" value="' + pc + '" style="flex:1"' + (rnd ? ' disabled' : '') + '><b id="cpPcV">' + (rnd ? "؟" : pc + "%") + '</b></div>' +
    '<details class="fold" style="margin:14px 0 0"><summary>خيارات أكثر: الصور والقمصان والقوالب</summary><div class="in"><div class="small muted">صور اللاعبين (ارفع صورك، تنحفظ في هذا الجهاز؛ بدونها تطلع رسومات لاعبين ذهبية)</div>' +
    '<div class="row" style="gap:6px;align-items:center;margin-top:6px"><button class="btn" id="cpUp">📷 أضف صور (' + cpGet("players", []).length + ')</button><button class="btn" id="cpClr">🗑️ حذف الصور</button><input type="file" id="cpFile" accept="image/*" multiple style="display:none"></div><div class="row" id="cpThumbs" style="gap:6px;flex-wrap:wrap;margin-top:6px"></div>' +
    '<div class="small muted" style="margin-top:10px">قمصان اللاعبين (اختر فريق أو فريقين للمواجهة)</div><div class="row" id="cpKit" style="gap:6px;flex-wrap:wrap;margin-top:6px">' +
      chip("data-k", -1, "بدون", !cpGet("kits", []).length) + CP_KITS.map(function(k, i){ return chip("data-k", i, k.n, cpGet("kits", []).indexOf(i) >= 0); }).join("") + '</div>' +
    '<div class="small muted" style="margin-top:10px">وضعية اللاعبين (قالب «لاعبين بوجوهكم»)</div><div class="row" id="cpPose" style="gap:6px;flex-wrap:wrap;margin-top:6px">' + chip("data-o", -1, "منوّعة", cpGet("pose", -1) === -1) + CP_BODY_POSES.map(function(o, i){ return chip("data-o", i, o, cpGet("pose", -1) === i); }).join("") + '</div>' +
    '<div class="small muted" style="margin-top:10px">النوع</div><div class="row" id="cpMood" style="gap:6px;flex-wrap:wrap;margin-top:6px">' + CP_MOODS.map(function(m, i){ return chip("data-m", i, m.k, i === mood); }).join("") + '</div>' +
    '<div class="small muted" style="margin-top:10px">القالب</div><div class="row" id="cpTpl" style="gap:6px;flex-wrap:wrap;margin-top:6px">' + chip("data-t", -1, "كل القوالب", tpl === -1) + CP_TPL.map(function(t, i){ return chip("data-t", i, t, i === tpl); }).join("") + '</div></div></details>' +
    '<div id="cpPrev" class="small" style="margin-top:8px"></div>' +
    '<button class="btn acc full" id="cpMake" style="margin-top:10px">🎨 صمّم بوسترات الحملة (1080×1920)</button></div>';
}
function wireCampaign(){
  if (!document.getElementById("cpMake")) return;
  var prev = function(){
    var s = cpServer(), rnd = cpGet("rnd", true), pc = cpGet("pc", 50);
    var box = document.getElementById("cpPrev"); if (!s){ box.textContent = "أضف سيرفر أولاً من «السيرفرات»."; return; }
    box.innerHTML = rnd ? '<span class="muted">كل بوستر بنسبة عشوائية من 1% إلى 88%، محسوبة من أسعار ' + esc(s.name) + ' الأساسية (كل سيرفر من سعره).</span>' :
      cpPlans(s, pc).map(function(p){ return '<div>📦 ' + esc(p.name) + ': <s class="muted">' + p.old + '</s> ← <b style="color:var(--acc)">' + p.now + ' ريال</b></div>'; }).join("");
  };
  document.querySelectorAll('input[name="cpsrv"]').forEach(function(r){ r.onchange = function(){ cpSet("srv", +r.value); prev(); }; });
  document.querySelectorAll("input[data-cp]").forEach(function(inp){ inp.oninput = function(){
    var k = inp.dataset.cp.split(":"), all = cpGet("prices", {}), cur = cpPrices().filter(function(x){ return x.id === +k[0]; })[0];
    all[k[0]] = all[k[0]] || { y: cur.y, h: cur.h, q: cur.q }; all[k[0]][k[1]] = inp.value === "" ? "" : Math.max(1, Math.round(+inp.value)); cpSet("prices", all); prev(); }; });
  var group = function(id, attr, key, multi){ document.querySelectorAll("#" + id + " button").forEach(function(b){ b.onclick = function(){
    if (multi){ var on = cpGet(key, []), v = b.dataset[attr]; on = on.indexOf(v) >= 0 ? on.filter(function(x){ return x !== v; }) : on.concat([v]); if (!on.length) return; cpSet(key, on); b.classList.toggle("acc", on.indexOf(v) >= 0); }
    else { cpSet(key, +b.dataset[attr]); document.querySelectorAll("#" + id + " button").forEach(function(x){ x.classList.toggle("acc", x === b); }); }
    prev(); }; }); };
  document.querySelectorAll("#cpKit button").forEach(function(b){ b.onclick = function(){
    var v = +b.dataset.k, on = cpGet("kits", []);
    on = v < 0 ? [] : on.indexOf(v) >= 0 ? on.filter(function(x){ return x !== v; }) : on.concat([v]).slice(-2);
    cpSet("kits", on); document.querySelectorAll("#cpKit button").forEach(function(x){ var k = +x.dataset.k; x.classList.toggle("acc", k < 0 ? !on.length : on.indexOf(k) >= 0); });
  }; });
  group("cpPlans", "p", "plans", true); group("cpMood", "m", "mood"); group("cpPose", "o", "pose"); group("cpTpl", "t", "tpl");
  var rb = document.querySelector("button[data-r]"), rg = document.getElementById("cpPc"), rv = document.getElementById("cpPcV");
  rb.onclick = function(){ var r = !cpGet("rnd", true); cpSet("rnd", r); rb.classList.toggle("acc", r); rg.disabled = r; rv.textContent = r ? "؟" : cpGet("pc", 50) + "%"; prev(); };
  rg.oninput = function(){ cpSet("pc", +rg.value); rv.textContent = rg.value + "%"; prev(); };
  prev();
  var file = document.getElementById("cpFile"), up = document.getElementById("cpUp");
  up.onclick = function(){ file.click(); };
  var thumbs = function(){ up.textContent = "📷 أضف صور (" + cpGet("players", []).length + ")"; cpThumbs(document.getElementById("cpThumbs"), function(){ up.textContent = "📷 أضف صور (" + cpGet("players", []).length + ")"; }); };
  thumbs();
  document.getElementById("cpClr").onclick = function(){ cpSet("players", []); cpSet("faces", []); thumbs(); };
  file.onchange = function(){
    var fs = [].slice.call(file.files || []).slice(0, 6);
    Promise.all(fs.map(function(f){ return new Promise(function(done){ var im = new Image(); im.onload = function(){
      var sc = Math.min(1, 1000 / Math.max(im.naturalWidth, im.naturalHeight)), cv = document.createElement("canvas"); cv.width = Math.round(im.naturalWidth * sc); cv.height = Math.round(im.naturalHeight * sc);
      cv.getContext("2d").drawImage(im, 0, 0, cv.width, cv.height); URL.revokeObjectURL(im.src); done(cv.toDataURL("image/jpeg", 0.85)); }; im.onerror = function(){ done(null); }; im.src = URL.createObjectURL(f); }); }))
    .then(function(l){ var old = cpGet("players", []).length, fs0 = cpGet("faces", []).slice(0, old); while (fs0.length < old) fs0.push(null); cpSet("faces", fs0.concat(l.filter(Boolean).map(function(){ return null; })).slice(-6)); var all = cpGet("players", []).concat(l.filter(Boolean)).slice(-6); cpSet("players", all);
      if (cpGet("players", []).length !== all.length) alert("الصور كبيرة على ذاكرة المتصفح، جرّب صور أقل");
      file.value = ""; thumbs(); });
  };
  document.getElementById("cpMake").onclick = function(){
    var s = cpServer();
    if (!s){ alert("أضف سيرفر أولاً"); return; }
    var box = document.getElementById("ores"); if (box) box.innerHTML = waiting("جاري تجهيز الصور وتصميم بوسترات الحملة…");
    var M = CP_MOODS[cpGet("mood", 0)] || CP_MOODS[0], tpl = cpGet("tpl", -1), tpls = tpl >= 0 ? [tpl, tpl, tpl] : CP_TPL.map(function(t, i){ return i; });
    Promise.all([ddAssets(), cpPlayerImgs(), cpArt()]).then(function(r){ var A = r[0], art = cpArtFor(r[2], M.k);
      A.players = r[1].length ? r[1] : art; A.pics = art.slice().reverse().concat(A.pics || []);
      A.cast = [r[2][3], r[2][2]].filter(Boolean); A.faces = r[1]; A.pose = cpGet("pose", -1);
      var ks = cpGet("kits", []); A.kit = ks.length ? CP_KITS[ks[0]] : null; A.kit2 = ks.length > 1 ? CP_KITS[ks[1]] : ks.length ? CP_KITS[(ks[0] + 7) % CP_KITS.length] : null;
      var logo = new Image();
      logo.onload = logo.onerror = function(){
        try {
          var L = logo.complete && logo.naturalWidth ? logo : null, texts = [];
          OF.ads = tpls.map(function(t, k){
            var pc = cpGet("rnd", true) ? 1 + Math.floor(Math.random() * 88) : cpGet("pc", 50), plans = cpPlans(s, pc);
            texts.push(cpText(M, pc, s, plans));
            var Mk = Object.assign({}, M, { a: CP_MOODS[(Math.max(0, CP_MOODS.indexOf(M)) + k) % CP_MOODS.length].a });
            return keep(campaignPoster(t, L, Mk, pc, plans, A, Math.floor(Math.random() * 1000) + k));
          });
          OF.texts = texts; OF.mode = "camp"; OF.prices = keep(adPrices(L, S.data.prices || {}, isFriday())); showOffers();
        } catch (e) { if (box) box.innerHTML = '<div class="err">ما قدرنا نرسم البوستر: ' + esc(e.message || e) + '</div>'; }
      };
      logo.src = "/mark.webp";
    });
  };
}
// ---- a discount poster (1080×1920, for the status): its own look, unlike the other ads. Black and gold, the
// percentage huge, the three plans on cards (old price struck), how long it lasts on a red ribbon, and real
// pictures: the newest series and films of the servers, and the teams and competitions of today and tomorrow.
// style 0: posters along the top and crests at the foot; 1: sports (crests and competitions); 2: series (a fan of posters).
function dCover(c, img, x, y, w, h, r){
  c.save(); roundRect(x, c, y, w, h, r || 18); c.clip();
  var s = Math.max(w / img.naturalWidth, h / img.naturalHeight), iw = img.naturalWidth * s, ih = img.naturalHeight * s;
  c.drawImage(img, x + (w - iw) / 2, y + (h - ih) / 2, iw, ih); c.restore();
  c.save(); roundRect(x, c, y, w, h, r || 18); c.lineWidth = 4; c.strokeStyle = "#E8B54A"; c.stroke(); c.restore();
}
function dFont(c, size, weight){ c.font = (weight || "900") + " " + size + "px -apple-system, \"SF Arabic\", \"Geeza Pro\", system-ui, sans-serif"; }
function discountPoster(logo, pc, plans, when, A, style){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  var G = c.createLinearGradient(0, 0, 0, H); G.addColorStop(0, "#0B0F1C"); G.addColorStop(0.55, "#07080D"); G.addColorStop(1, "#000");
  c.fillStyle = G; c.fillRect(0, 0, W, H);
  var glow = c.createRadialGradient(W / 2, 760, 40, W / 2, 760, 720); glow.addColorStop(0, "rgba(242,193,78,.28)"); glow.addColorStop(1, "rgba(242,193,78,0)");
  c.fillStyle = glow; c.fillRect(0, 0, W, H);
  c.direction = "rtl"; c.textAlign = "center"; c.textBaseline = "alphabetic";
  var pics = A.pics || [], crests = A.crests || [], gold = function(y0, y1){ var g = c.createLinearGradient(0, y0, 0, y1); g.addColorStop(0, "#FFF1B8"); g.addColorStop(0.45, "#F2C14E"); g.addColorStop(1, "#B07A1E"); return g; };
  var top = 70;
  // Pictures at the top.
  if (style === 0 && pics.length){
    var n = Math.min(5, pics.length), pw = 190, gap = 14, x0 = (W - (n * pw + (n - 1) * gap)) / 2;
    for (var i = 0; i < n; i++) dCover(c, pics[i], x0 + i * (pw + gap), 60 + (i % 2) * 30, pw, 285, 16);
    var fade = c.createLinearGradient(0, 200, 0, 420); fade.addColorStop(0, "rgba(7,8,13,0)"); fade.addColorStop(1, "#07080D"); c.fillStyle = fade; c.fillRect(0, 200, W, 220);
    top = 400;
  } else if (style === 2 && pics.length){
    var m = Math.min(5, pics.length);
    for (var k = 0; k < m; k++){
      var a = (k - (m - 1) / 2) * 0.16; c.save(); c.translate(W / 2 + (k - (m - 1) / 2) * 150, 330); c.rotate(a);
      dCover(c, pics[k], -125, -190, 250, 375, 20); c.restore();
    }
    var fade2 = c.createLinearGradient(0, 380, 0, 560); fade2.addColorStop(0, "rgba(7,8,13,0)"); fade2.addColorStop(1, "#07080D"); c.fillStyle = fade2; c.fillRect(0, 380, W, 180);
    top = 560;
  } else if (style === 1 && crests.length){
    var cn = Math.min(4, crests.length), cw = 150, cg = 22, cx0 = (W - (Math.min(4, cn) * cw + (Math.min(4, cn) - 1) * cg)) / 2;
    for (var j = 0; j < cn; j++){
      var row = Math.floor(j / 4), col = j % 4, x = cx0 + col * (cw + cg), y = 70 + row * (cw + 26);
      c.fillStyle = "rgba(255,255,255,.06)"; roundRect(x, c, y, cw, cw, 75); c.fill(); c.strokeStyle = "rgba(242,193,78,.6)"; c.lineWidth = 3; c.stroke();
      var im = crests[j], s2 = 104 / Math.max(im.naturalWidth, im.naturalHeight); c.drawImage(im, x + (cw - im.naturalWidth * s2) / 2, y + (cw - im.naturalHeight * s2) / 2, im.naturalWidth * s2, im.naturalHeight * s2);
    }
    top = 70 + Math.ceil(cn / 4) * (cw + 26) + 20;
  }
  if (logo){ var lh = 90, lw = lh * (logo.naturalWidth / logo.naturalHeight || 1); c.drawImage(logo, W / 2 - lw / 2, top, lw, lh); top += lh + 10; }
  // The percentage.
  dFont(c, 52, "800"); c.fillStyle = "#fff"; c.fillText("خصم على جميع الاشتراكات", W / 2, top + 60);
  c.fillStyle = gold(top + 80, top + 290); dFont(c, 260, "900"); c.fillText(pc + "٪", W / 2, top + 290);
  top += 330;
  // Competitions (sports look, or at the foot of the others).
  var chips = function(y){
    if (!A.leagues || !A.leagues.length) return y;
    dFont(c, 30, "800"); var ls = A.leagues.slice(0, 4), widths = ls.map(function(t){ return c.measureText(t).width + 50; }), tot = widths.reduce(function(a, b){ return a + b + 14; }, -14);
    var x = W / 2 + tot / 2;
    ls.forEach(function(t, i){ x -= widths[i]; c.fillStyle = "rgba(242,193,78,.14)"; roundRect(x, c, y, widths[i], 58, 29); c.fill(); c.strokeStyle = "#E8B54A"; c.lineWidth = 2; c.stroke();
      c.fillStyle = "#F2C14E"; c.fillText(t, x + widths[i] / 2, y + 40); x -= 14; });
    return y + 80;
  };
  if (style === 1) top = chips(top);
  // The three plans.
  var ch = 150, cgap = 18;
  plans.forEach(function(p, i){
    var y = top + i * (ch + cgap), x = 80, w = W - 160;
    var cg2 = c.createLinearGradient(0, y, 0, y + ch); cg2.addColorStop(0, i === 0 ? "#2A2210" : "#1A1F2E"); cg2.addColorStop(1, i === 0 ? "#141007" : "#10131C");
    c.fillStyle = cg2; roundRect(x, c, y, w, ch, 30); c.fill(); c.lineWidth = i === 0 ? 4 : 2; c.strokeStyle = i === 0 ? "#F2C14E" : "rgba(242,193,78,.45)"; c.stroke();
    c.textAlign = "right"; dFont(c, 52, "900"); c.fillStyle = "#fff"; c.fillText("اشتراك " + p.name, x + w - 40, y + 70);
    dFont(c, 34, "700"); c.fillStyle = "#8C93A6"; c.fillText("بدل " + p.old + " ريال", x + w - 40, y + 122);
    var ow = c.measureText("بدل " + p.old + " ريال").width; c.strokeStyle = "#E5484D"; c.lineWidth = 4; c.beginPath(); c.moveTo(x + w - 40 - ow, y + 110); c.lineTo(x + w - 40, y + 110); c.stroke();
    c.textAlign = "left"; c.fillStyle = gold(y + 30, y + 130); dFont(c, 92, "900"); c.fillText(String(p.now), x + 40, y + 108);
    var nw = c.measureText(String(p.now)).width; dFont(c, 36, "800"); c.fillStyle = "#F2C14E"; c.fillText("ريال", x + 56 + nw, y + 102);
    c.textAlign = "center";
  });
  top += plans.length * (ch + cgap) + 10;
  // How long it lasts, on a red ribbon.
  dFont(c, 44, "900"); var rt = "⏳ " + when.span, rw = c.measureText(rt).width + 90;
  c.save(); c.translate(W / 2, top + 50); c.rotate(-0.03); c.fillStyle = "#E5484D"; roundRect(-rw / 2, c, -48, rw, 96, 48); c.fill(); c.fillStyle = "#fff"; c.fillText(rt, 0, 16); c.restore();
  top += 110;
  if (when.end){ dFont(c, 32, "700"); c.fillStyle = "#C9CED8"; c.fillText(when.end, W / 2, top + 20); top += 50; }
  // The foot: crests (posters look) or posters (sports look), then the competitions, then the call.
  if (style === 0 && crests.length){
    var fn = Math.min(6, crests.length), fs = 96, fx = (W - (fn * fs + (fn - 1) * 18)) / 2, fy = H - 330;
    for (var q = 0; q < fn; q++){ var ci = crests[q], sc = 84 / Math.max(ci.naturalWidth, ci.naturalHeight); c.fillStyle = "rgba(255,255,255,.07)"; roundRect(fx + q * (fs + 18), c, fy, fs, fs, 48); c.fill();
      c.drawImage(ci, fx + q * (fs + 18) + (fs - ci.naturalWidth * sc) / 2, fy + (fs - ci.naturalHeight * sc) / 2, ci.naturalWidth * sc, ci.naturalHeight * sc); }
  }
  if (style === 1 && pics.length){
    var pn = Math.min(6, pics.length), pw2 = 140, px0 = (W - (pn * pw2 + (pn - 1) * 12)) / 2;
    for (var z = 0; z < pn; z++) dCover(c, pics[z], px0 + z * (pw2 + 12), H - 400, pw2, 210, 12);
  }
  if (style !== 1) chips(H - 210);
  c.fillStyle = gold(H - 150, H - 60); roundRect(160, c, H - 130, W - 320, 96, 48); c.fill();
  dFont(c, 44, "900"); c.fillStyle = "#1A1200"; c.fillText("📩 راسلنا الحين واحجز العرض", W / 2, H - 66);
  return cv;
}
function makeOffers(){
  var logo = new Image();
  logo.onload = logo.onerror = function(){ Promise.all([adArt(), posterFonts()]).then(function(got){
    var box = document.getElementById("ores"), arts = got[0], pals = {}, scenes = ["family", "stadium", "cinema", "lounge", "race", "green"].sort(function(){ return Math.random() - 0.5; });
    if (S.offer !== "ready") return;
    try {
      var L = logo.complete && logo.naturalWidth ? logo : null, P = S.data.prices || {}, seen = adSeen();
      if (seen.v !== AD_V) seen = { v: AD_V };
      // One of each kind: a discount, free days, both, several devices, renewal, a friend.
      var offers = adOffers(P), made = [], texts = [];
      if (seen.offerN !== offers.length){ for (var z = 0; z < 7; z++) seen["offer" + z] = null; seen.offerN = offers.length; }
      // A «عرض خيالي» first each time, and five of the six other kinds.
      [6].concat([0, 1, 2, 3, 4, 5].sort(function(){ return Math.random() - 0.5; }).slice(0, 5)).forEach(function(kd, at){
        var mine = offers.filter(function(o){ return o.kind === kd; });
        var O = mine[adDeal(seen, "offer" + kd, mine.length)];
        made.push(keep(adOffer(L, P, O, adDeal(seen, "offerLook", 4), adDeal(seen, "offerBg", 12), dealPal(seen, pals), arts[scenes[at]])));
        texts.push(adOfferText(O, S.data.downloader_code));
      });
      try { localStorage.setItem("adSeen", JSON.stringify(seen)); } catch (e) {}
      AD_THEME = 0;
      OF.ads = made; OF.texts = texts; OF.mode = "ready"; OF.prices = keep(adPrices(L, P, isFriday()));
    } catch (e) {
      if (box) box.innerHTML = '<div class="err">ما قدرنا نرسم العرض: ' + esc(e.message || e) + '</div>';
      return;
    }
    showOffers();
  }); };
  logo.src = "/mark.webp";
}
// The message sent with an offer (to groups and broadcast lists): its own opening, the offer, three things
// RAJA TV has, the time line and a closing, each picked anew.
function adOfferText(O, code){
  var pick = function(a){ return a[Math.floor(Math.random() * a.length)]; };
  var open = ["🔥 عرض خاص من RAJA TV 🔥", "📢 لا يفوتك العرض!", "✨ عرض جديد وصل ✨", "🎉 فرصتك الحين مع RAJA TV", "⚡ عرض لفترة محدودة ⚡", "👑 RAJA TV يقدم لك", "🚨 عرض ما يتفوّت 🚨", "💥 الحق العرض قبل لا يخلص"];
  var has = ["📺 قنوات عربية وعالمية", "⚽ كل المباريات والدوريات", "🎬 أحدث الأفلام", "🍿 مسلسلات أول بأول", "📱 يشتغل على التلفزيون والجوال", "⚡ تفعيل سريع", "💬 دعم ومتابعة", "🗓️ جدول المباريات داخل التطبيق", "🆕 قناة لجديد الأفلام والمسلسلات", "👨‍👩‍👧 محتوى لكل العائلة"]
    .sort(function(){ return Math.random() - 0.5; }).slice(0, 3);
  var close = ["📩 راسلنا الحين واحجز العرض", "💬 للاشتراك راسلني على الخاص", "👇 راسلني وأفعّل لك على طول", "📲 احجز مكانك قبل لا يخلص العرض", "✅ التفعيل خلال دقائق، راسلنا الحين"];
  var L = [pick(open), "", "🎯 " + O.head, "📦 " + O.plan];
  if (O.old && O.now) L.push("💰 بدل " + O.old + " ريال صار بـ " + O.now + " ريال بس");
  else if (O.now) L.push("💰 السعر: " + O.now + " ريال");
  if (O.free) L.push("🎁 " + O.free);
  if (O.note) L.push("✅ " + O.note);
  L.push("", "مع RAJA TV:");
  has.forEach(function(h){ L.push(h); });
  L.push("", "⏳ " + (O.when || "العرض لفترة محدودة"), pick(close));
  if (code) L.push("⬇️ كود التطبيق في Downloader: " + code);
  return L.join("\n");
}
function copyText(t, btn){
  var done = function(){ if (btn){ var o = btn.textContent; btn.textContent = "✅ تم النسخ"; setTimeout(function(){ btn.textContent = o; }, 1500); } };
  try { if (navigator.clipboard && navigator.clipboard.writeText) return navigator.clipboard.writeText(t).then(done, function(){ copyOld(t); done(); }); } catch (e) {}
  copyOld(t); done();
}
function copyOld(t){ var a = document.createElement("textarea"); a.value = t; a.setAttribute("readonly", ""); a.style.position = "fixed"; a.style.opacity = "0"; document.body.appendChild(a); a.select(); try { document.execCommand("copy"); } catch (e) {} a.remove(); }
function showOffers(){
  var box = document.getElementById("ores"); if (!box || OF.mode !== S.offer) return;
  box.innerHTML = '<div class="row">' + (OF.mode === "ready" ? '<button class="btn acc" style="flex:1" id="ofnew">🔄 6 عروض جديدة</button>' : '<b style="flex:1">البوسترات جاهزة 👇</b>') + '<button class="btn" id="ofprice">💰 بوستر الأسعار</button></div>' +
    '<div class="small muted">اضغط البوستر تشوفه كبير مع نص رسالته. «نشر» ينسخ النص معه.</div><div id="ofgrid"></div>';
  posterGrid(document.getElementById("ofgrid"), OF.ads, { name: "RAJA-TV-offer", texts: OF.texts });
  document.getElementById("ofprice").onclick = function(){ shareCanvases([OF.prices], "RAJA-TV-prices"); };
  if (OF.mode === "ready") document.getElementById("ofnew").onclick = function(){ box.innerHTML = waiting("جاري تصميم 6 عروض جديدة…"); makeOffers(); };
}
// ------------------------------------------------------------ «الميزات»: what the RAJA TV app has
// Only what the app really has. Each press: four posters,
// each about one feature (in a look of the ads), its message, and the app's description to copy.
var APP_FEATS = [
  { i: "📺", t: ["تطبيق للتلفزيون والجوال", "شاشة البيت والجوال", "معك على كل شاشة"], d: "نسخة لأندرويد TV بالريموت، ونسخة للجوال باللمس" },
  { i: "🔑", t: ["دخول بخطوة وحدة", "بدون روابط ولا تعقيد", "اسم وكلمة مرور بس"], d: "تدخل باسم المستخدم وكلمة المرور بس، بدون رابط سيرفر" },
  { i: "📡", t: ["القنوات المباشرة", "كل القنوات مرتبة", "قنواتك بأقسامها"], d: "القنوات المباشرة مرتبة بالأقسام مع دليل البرامج" },
  { i: "🎬", t: ["أفلام بصورها وتفاصيلها", "مكتبة أفلام كاملة", "اختر فيلمك براحتك"], d: "الأفلام بالبوستر والقصة والتصنيف والسنة" },
  { i: "🍿", t: ["مسلسلات بالمواسم", "كل الحلقات مرتبة", "تابع مسلسلك"], d: "المسلسلات مرتبة بالمواسم والحلقات" },
  { i: "⚽", t: ["قناة جدول المباريات", "مبارياتك بقناة خاصة", "جدول المباريات متحرك"], d: "قناة متحركة فيها مباريات اليوم والقناة الناقلة والملعب والتوقيت" },
  { i: "🆕", t: ["قناة جديد الأفلام والمسلسلات", "الجديد يوصلك أول", "شوف آخر الإضافات"], d: "قناة تعرض آخر ما نزل في سيرفرك من أفلام وحلقات" },
  { i: "▶️", t: ["كمّل من حيث وقفت", "ما يضيع مكانك", "كمّل المشاهدة"], d: "يرجعك لنفس الدقيقة اللي وقفت عندها" },
  { i: "📩", t: ["اطلب فيلمك من التطبيق", "ما لقيت مسلسلك؟ اطلبه", "طلباتك توصلنا"], d: "تطلب الفيلم أو المسلسل اللي ما لقيته من داخل التطبيق" },
  { i: "💎", t: ["جودة عالية", "يدعم H.265", "تشغيل سريع وثابت"], d: "مشغّل يدعم الجودة العالية وترميز H.265 ويبدأ بسرعة" },
  { i: "⬇️", t: ["شاهد بدون إنترنت", "حمّل وشاهد بعدين", "أفلامك معك بدون نت"], d: "تحمّل الأفلام والحلقات وتشوفها بدون إنترنت، حسب ما يسمح سيرفرك" },
  { i: "🇸🇦", t: ["واجهة عربية", "مصمم بالعربي", "سهل على الكل"], d: "واجهة عربية واضحة بالأسود والذهبي، مريحة للكبار والصغار" }
];
var APP_DESC = "📺 RAJA TV\n\nتطبيق عربي للتلفزيون والجوال يجمع لك القنوات المباشرة والأفلام والمسلسلات والمباريات في مكان واحد.\n\n" +
  APP_FEATS.map(function(f){ return f.i + " " + f.d; }).join("\n") +
  "\n\nتدخل باسم المستخدم وكلمة المرور، وتبدأ المشاهدة على طول.";
// The scene that suits each feature, in their order.
var FEAT_SCENE = ["family", "lounge", "lounge", "cinema", "lounge", "stadium", "cinema", "family", "cinema", "stadium", "lounge", "family"];
var FT = { ads: [], texts: [] };
function featText(F, others, code){
  var pick = function(a){ return a[Math.floor(Math.random() * a.length)]; };
  var L = [pick(["✨ تعرّف على RAJA TV", "📺 ليش RAJA TV؟", "🔥 ميزة تفرق في RAJA TV", "👑 RAJA TV غير", "💡 تدري إن RAJA TV فيه…"]), "",
    F.i + " " + pick(F.t), F.d, "", "وكمان فيه:"];
  others.forEach(function(o){ L.push(o.i + " " + o.d); });
  L.push("", pick(["📩 راسلنا للاشتراك", "💬 للاشتراك راسلني على الخاص", "✅ اشترك وجرّب بنفسك", "📲 ابدأ الحين، راسلنا"]));
  if (code) L.push("⬇️ كود التطبيق في Downloader: " + code);
  return L.join("\n");
}
function viewFeatures(main){
  main.innerHTML = hero("✨", "ميزات التطبيق", "بوستر لكل ميزة ومعه نص جاهز للرسايل الجماعية") + '<div id="fres2" class="stack">' + waiting("جاري التصميم…") + '</div>';
  if (FT.ads.length) showFeatures(); else makeFeatures();
}
function makeFeatures(){
  var logo = new Image();
  logo.onload = logo.onerror = function(){ Promise.all([adArt(), posterFonts()]).then(function(got){
    var box = document.getElementById("fres2"), arts = got[0], pals = {}, looks = {}, ln;
    try {
      var L = logo.complete && logo.naturalWidth ? logo : null, code = S.data.downloader_code, seen = adSeen();
      if (seen.v !== AD_V) seen = { v: AD_V };
      var ads = [], texts = [], used = {};
      for (var n = 0; n < 4; n++){
        var k; do { k = adDeal(seen, "feat", APP_FEATS.length); } while (used[k] && Object.keys(used).length < APP_FEATS.length);
        used[k] = 1;
        var F = APP_FEATS[k], others = APP_FEATS.filter(function(_, j){ return j !== k; }).sort(function(){ return Math.random() - 0.5; }).slice(0, 4);
        var sp = { title: F.t[adDeal(seen, "featT" + k, F.t.length)], sub: F.d, points: others.map(function(o){ return o.t[0]; }), icons: others.map(function(o){ return o.i; }),
          foot: ["حمّل RAJA TV الحين 📲", "اشترك وجرّب بنفسك ✨", "@code", "راسلنا للاشتراك 📩"][n], theme: adDeal(seen, "featB", 12), pal: dealPal(seen, pals), art: arts[FEAT_SCENE[k]] };
        do { ln = adDeal(seen, "featL", 16); } while (looks[ln]); looks[ln] = 1; sp.look = ln;
        ads.push(keep(adPromo(sp, L, [], sp.look, code)));
        texts.push(featText(F, others, code));
      }
      try { localStorage.setItem("adSeen", JSON.stringify(seen)); } catch (e) {}
      AD_THEME = 0;
      FT.ads = ads; FT.texts = texts;
    } catch (e) {
      if (box) box.innerHTML = '<div class="err">ما قدرنا نرسم البوسترات: ' + esc(e.message || e) + '</div>';
      return;
    }
    showFeatures();
  }); };
  logo.src = "/mark.webp";
}
function showFeatures(){
  var box = document.getElementById("fres2"); if (!box) return;
  box.innerHTML = '<button class="btn acc full" id="ftnew">🔄 تصاميم جديدة</button><div id="ftgrid"></div>' +
    '<details class="fold"><summary>📄 وصف التطبيق الكامل</summary><div class="in stack"><button class="btn full" id="ftdesc">نسخ الوصف</button><div class="small" style="white-space:pre-line">' + esc(APP_DESC) + '</div></div></details>';
  posterGrid(document.getElementById("ftgrid"), FT.ads, { name: "RAJA-TV-feature", texts: FT.texts });
  document.getElementById("ftnew").onclick = function(){ box.innerHTML = waiting("جاري تصميم بوسترات جديدة…"); makeFeatures(); };
  document.getElementById("ftdesc").onclick = function(){ copyText(APP_DESC, this); };
}
function viewAds(main){
  main.innerHTML = hero("📣", "دعاية RAJA TV", "8 إعلانات بألوان وأفكار مختلفة، تتجدد كل ساعة") + '<div id="ares" class="stack">' + waiting("جاري تصميم البوسترات…") + '</div>';
  makeAds();
}
// The advertising ideas: only RAJA TV itself (no titles, no matches). Each hour eight others, in another look.
// The advertising ideas, by subject: each subject's titles, lines and points belong together. A poster takes one
// title, one line and four of its subject's points: 12 subjects × 5 titles × 4 lines × 5 sets of points = 1200
// ideas, each drawn in one of 6 looks on one of 6 backgrounds.
var AD_SUBJECTS = [
  { t: ["اشترك الحين", "اشتراكك جاهز", "ابدأ اشتراكك", "انضم لـ RAJA TV", "خلك معنا", "وقتك يستاهل", "ترفيهك يبدأ هنا", "اشتراك واحد يكفي", "جاهز تبدأ؟", "مكانك محجوز", "الحين وقتك", "خطوة وتبدأ"],
    s: ["قنوات · أفلام · مسلسلات · مباريات", "خلال دقائق تبدأ المشاهدة", "كل الترفيه في اشتراك واحد", "باقات تناسب الكل"],
    p: ["كل القنوات الرياضية", "أحدث الأفلام والمسلسلات", "جدول المباريات والقنوات الناقلة", "تطبيق للتلفزيون والجوال", "تفعيل سريع", "دعم ومتابعة", "باقات بأسعار مناسبة", "تحديثات مستمرة"],
    f: ["راسلنا للاشتراك 📩", "اشترك الحين ✨", "اشترك واستمتع 📺", "@code"], i: ["⚽","🎬","📅","📺","⚡","💬","💰","🔄"] },
  { t: ["لا تفوتك مباراة", "عشّاق الكورة", "كل الدوريات", "الكورة على أصولها", "مباراة الليلة", "فريقك يلعب الليلة", "الملعب في بيتك", "قمة الأسبوع", "كورة بلا توقف", "الديربي يناديك", "صافرة البداية", "جمهور RAJA TV"],
    s: ["جدول المباريات داخل التطبيق", "كل الدوريات في مكان واحد", "روشن · الإنجليزي · الإسباني · الأبطال", "تابع فريقك وين ما كان"],
    p: ["الدوري السعودي", "الدوريات الأوروبية", "دوري أبطال أوروبا", "مباريات المنتخبات", "مواعيد المباريات بتوقيت السعودية", "القناة الناقلة لكل مباراة", "الملعب والبطولة", "يتحدث كل يوم لحاله"],
    f: ["RAJA TV معك ⚽", "اشترك قبل المباراة ⚽", "لا تفوتك المباراة 🔥", "راسلنا للاشتراك 📩"], i: ["🇸🇦","🏆","⭐","🌍","🕘","📺","🏟️","🔄"] },
  { t: ["سهرتك علينا", "جهّز الفشار 🍿", "ليلة سينما", "ودّع الملل", "ترفيه بلا حدود", "فيلم الويكند", "السينما في بيتك", "أفلام بلا نهاية", "اختر فيلمك", "شاشتك سينما", "سهرة أفلام", "أكشن ودراما وكوميديا"],
    s: ["آلاف الأفلام بين يديك", "الليلة سهرة سينما", "أفلام لكل ذوق", "دايم فيه شي يستاهل"],
    p: ["أفلام عربية", "أفلام أجنبية", "أفلام تركية", "أفلام آسيوية", "أفلام عائلية", "أكشن وإثارة", "كوميديا", "أحدث إصدارات السينما"],
    f: ["اشترك الليلة 🍿", "جهّز الفشار 🍿", "شاهدها الحين 🎬", "راسلنا للاشتراك 📩"], i: ["🎬","🌍","🎞️","🏯","👨‍👩‍👧","💥","😂","✨"] },
  { t: ["مسلسلاتك المفضلة", "تابع أول بأول", "مسلسل الليلة", "عالم المسلسلات", "لا يفوتك المسلسل", "الحلقة الجديدة وصلت", "كمّل مسلسلك", "قصص ما تنتهي", "مسلسلات بلا انتظار", "موسم جديد", "ليلة مسلسلات", "حلقة ورا حلقة"],
    s: ["عربية · خليجية · تركية · أجنبية", "حلقات جديدة كل يوم", "كمّل من وين ما وقفت", "مواسم كاملة بين يديك"],
    p: ["مسلسلات خليجية", "مسلسلات مصرية وشامية", "مسلسلات تركية", "مسلسلات أجنبية", "مسلسلات رمضان", "مواسم كاملة", "حلقات جديدة أول بأول", "كمّل من آخر حلقة"],
    f: ["تابعها الحين 📺", "اشترك وتابع 📺", "لا تفوتك الحلقة 🔥", "راسلنا للاشتراك 📩"], i: ["🏜️","🎭","🌙","🌍","🌙","📚","🆕","▶️"] },
  { t: ["العائلة كلها", "عالم الأطفال", "متعة للجميع", "سهرة العائلة", "لكل أفراد البيت", "جمعة العائلة", "الصغار مبسوطين", "ترفيه البيت كله", "اشتراك يجمعكم", "وقت العائلة", "ضحكة الأطفال", "كل البيت راضي"],
    s: ["اشتراك واحد يكفي الكل", "كرتون وبرامج لأطفالك", "كل واحد يلقى اللي يحبه", "ترفيه يجمع العائلة"],
    p: ["كرتون وأطفال", "أفلام عائلية", "مسلسلات للكل", "رياضة للشباب", "قنوات وثائقية", "برامج منوعة", "قنوات أطفال", "تطبيق سهل للكبار والصغار"],
    f: ["اشتراك واحد للعائلة 👨‍👩‍👧", "اشترك الحين ✨", "راسلنا للاشتراك 📩", "اشترك واستمتع 📺"], i: ["🧸","👨‍👩‍👧","📺","⚽","🌍","🎤","🎈","👍"] },
  { t: ["شاهد في أي مكان", "تلفزيونك وجوالك", "معك وين ما رحت", "على كل شاشة", "شاشة البيت والجوال", "بيتك وطلعتك", "جوالك تلفزيونك", "شاشة بكل مكان", "في السفر والبيت", "خذه معك", "من الصالة للجوال", "ما يفوتك شي برّا"],
    s: ["نفس الاشتراك على أجهزتك", "واجهة لكل جهاز", "التلفزيون والجوال", "تجربة مريحة في كل مكان"],
    p: ["واجهة مخصصة للتلفزيون", "واجهة مخصصة للجوال", "التحكم بالريموت", "التحكم باللمس", "كمّل من وين ما وقفت", "مفضلتك محفوظة", "تصميم عربي مريح", "تشغيل سريع"],
    f: ["حمّل التطبيق الحين 📲", "اشترك واستمتع 📺", "@code", "راسلنا للاشتراك 📩"], i: ["📺","📱","🎮","👆","▶️","⭐","🎨","⚡"] },
  { t: ["جودة تفرق", "صورة واضحة", "متعة المشاهدة", "جودة عالية", "شوف الفرق", "وضوح يبهرك", "صورة تحسها", "تفاصيل أوضح", "مشاهدة أنقى", "بث ثابت", "صوت وصورة", "جودة تستاهل"],
    s: ["بجودة وثبات", "صورة واضحة على شاشتك", "قنوات HD و4K", "تجربة مشاهدة ممتعة"],
    p: ["قنوات HD", "قنوات 4K", "تشغيل سريع", "إعدادات ألوان للشاشة", "صوت تختاره", "ترجمة تختارها", "ثبات في البث", "حجم صورة يناسب شاشتك"],
    f: ["شوف الفرق بنفسك ✨", "اشترك واستمتع 📺", "راسلنا للاشتراك 📩", "جرّب وشوف بنفسك ✨"], i: ["📺","🖥️","⚡","🎨","🔊","💬","📶","🔲"] },
  { t: ["تطبيق RAJA TV", "تجربة مختلفة", "ليش RAJA TV؟", "تطبيق مصمم لك", "كل شي في تطبيق واحد", "بسيط وسريع", "تطبيق بالعربي", "سهل على الكل", "واجهة تريّحك", "صُنع لمشاهدتك", "تطبيقك الجديد", "ترفيهك مرتب"],
    s: ["لأنك تستاهل الأفضل", "سريع · خفيف · سهل", "تطبيق عربي مريح", "قنوات وأفلام ومسلسلات"],
    p: ["تطبيق سريع وخفيف", "تصميم عربي مريح", "بحث بالعربي", "المفضلة", "كمّل المشاهدة", "دليل البرامج", "تحديثات مستمرة", "دعم ومتابعة"],
    f: ["حمّل التطبيق الحين 📲", "@code", "جرّب وشوف بنفسك ✨", "راسلنا للاشتراك 📩"], i: ["⚡","🎨","🔍","⭐","▶️","📋","🔄","💬"] },
  { t: ["الجديد يوصلك أول", "كل جديد أول بأول", "جديد كل يوم", "وصل الجديد", "أحدث الإضافات", "إضافات اليوم", "توّه نازل", "الجديد عندنا", "أول من يشوف", "محتوى يتجدد", "جديد الأسبوع", "لا يفوتك الجديد"],
    s: ["قناة «جديد الأفلام والمسلسلات»", "أفلام وحلقات جديدة كل يوم", "شوف وش نزل اليوم", "بدون ما تدوّر"],
    p: ["كل ما ينزل فيلم جديد", "كل ما تنزل حلقة جديدة", "تشوفه أول بأول", "بدون ما تدوّر", "قناة خاصة للجديد", "تتحدث لحالها", "صور وتفاصيل كل عمل", "من سيرفرك مباشرة"],
    f: ["شغّل القناة وتابع 🎬", "شوف الجديد الحين ✨", "اشترك وتابع الجديد 📺", "راسلنا للاشتراك 📩"], i: ["🎬","📺","🆕","🔍","📡","🔄","🖼️","⚡"] },
  { t: ["فيلمك مو موجود؟", "اطلب اللي تبيه", "طلبك يوصل", "ما لقيت مسلسلك؟", "اطلبه وحنا نجيبه", "طلبك أمر", "قول وش تبي", "نجيبه لك", "اقترح علينا", "اطلب من التطبيق", "ودك بفيلم؟", "طلبات المشتركين"],
    s: ["اطلبه من داخل التطبيق", "نوصّل طلبك للسيرفر", "بالعربي وبكل سهولة", "ويوصلك تنبيه أول ما يوصل"],
    p: ["اكتب اسم الفيلم أو المسلسل", "بالعربي أو الإنجليزي", "اختر من الاقتراحات", "نوصّله للسيرفر", "تابع حالة طلبك", "تنبيه أول ما ينضاف", "يفتح لك مباشرة", "بدون ما تراسل أحد"],
    f: ["اطلب الحين 🎞️", "اطلبه من التطبيق 📲", "اشترك واطلب اللي تبيه ✨", "راسلنا للاشتراك 📩"], i: ["⌨️","🔤","👆","📡","📋","🔔","▶️","✅"] },
  { t: ["تحميل سهل", "ثبّت التطبيق", "ابدأ في دقيقة", "خطوات بسيطة", "جاهز في دقايق", "ثبّت وابدأ", "تشغيل فوري", "كود وتبدأ", "بدون تعقيد", "سهل التثبيت", "دقيقة وتشوف", "جرّب الحين"],
    s: ["ثبّت RAJA TV بخطوة وحدة", "من تطبيق Downloader", "على التلفزيون والجوال", "بدون تعقيد"],
    p: ["افتح تطبيق Downloader", "اكتب الكود", "ثبّت التطبيق", "سجّل دخولك", "واستمتع", "يتحدث لحاله", "على أجهزة أندرويد", "على شاشات أندرويد TV"],
    f: ["@code", "حمّل التطبيق الحين 📲", "ابدأ الحين ✨", "راسلنا للمساعدة 💬"], i: ["📲","🔢","⬇️","🔐","🎉","🔄","📱","📺"] },
  { t: ["لا تفوّت العرض", "عرض خاص", "فرصتك الحين", "اشترك ووفّر", "الأوفر لك", "عرض الجمعة", "وفّر أكثر", "سعر ما يتكرر", "العرض لفترة محدودة", "خصم يستاهل", "الحق العرض", "عرض المشتركين"],
    s: ["باقات تناسب الكل", "اشتراك السنة الأوفر", "اسأل عن عروضنا", "راسلنا واعرف التفاصيل"],
    p: ["باقة 3 شهور", "باقة 6 شهور", "باقة السنة الأوفر", "عروض يوم الجمعة", "تفعيل سريع", "تجديد سهل", "دعم ومتابعة", "كل المحتوى في كل الباقات"],
    f: ["لا تفوّت العرض 🔥", "راسلنا للاشتراك 📩", "اشترك ووفّر 💰", "اسأل عن العرض 💬"], i: ["3️⃣","6️⃣","🏆","🔥","⚡","🔄","💬","✅"] },
];
var AD_FOOTS = ["راسلنا للاشتراك 📩", "اشترك الحين ✨", "حمّل التطبيق الحين 📲", "اشترك واستمتع 📺", "RAJA TV معك ⚽", "شغّل وتابع 🎬", "اطلب الحين 🎞️", "اشترك الليلة 🍿", "@code", "جرّب وشوف بنفسك ✨", "راسلنا الحين 💬", "لا تفوّت العرض 🔥"];
// A random poster from a subject: one title, one line, four of its points, an ending, a look and a background.
function adSeen(){ try { return JSON.parse(localStorage.getItem("adSeen") || "{}"); } catch (e) { return {}; } }
var AD_TITLE_PARTS = [
  [["اشترك و", "ابدأ و", "انضم و", "فعّل اشتراكك و", "سجّل و", "اشترك الحين و", "خذ اشتراكك و", "جهّز اشتراكك و", "احجز مكانك و", "اختر باقتك و"], ["استمتع", "تابع كل شي", "شوف الأقوى", "عيش الترفيه", "ودّع الملل", "خلك معنا", "شاهد براحتك", "ابدأ سهرتك", "لا تفوّت شي", "وفّر وقتك"]],
  [["تابع ", "شوف ", "عيش ", "لا تفوّت ", "استعد لـ", "جهّز نفسك لـ", "انتظر ", "اشترك قبل ", "حضّر القهوة لـ", "خلك جاهز لـ"], ["مباراة الليلة", "الديربي", "قمة الأسبوع", "الكلاسيكو", "نهائي البطولة", "دوري روشن", "دوري الأبطال", "مباريات المنتخب", "الدوري الإنجليزي", "الجولة الجاية"]],
  [["شوف ", "اختر ", "عيش ", "جهّز ", "لا تفوّت ", "ابدأ ", "استمتع بـ", "اكتشف ", "خلك مع ", "اجمع الشلة على "], ["فيلم الليلة", "سهرة الأفلام", "أفلام الأكشن", "أفلام الكوميديا", "أفلام الرعب", "السينما في بيتك", "أفلام الإثارة", "أحدث الأفلام", "أفلام العائلة", "أفلام الويكند"]],
  [["تابع ", "كمّل ", "لا تفوّت ", "شوف ", "عيش ", "ابدأ ", "استمتع بـ", "اكتشف ", "خلك مع ", "جهّز السهرة على "], ["مسلسل الليلة", "الحلقة الجديدة", "الموسم الجديد", "مسلسلاتك المفضلة", "المسلسلات الخليجية", "المسلسلات التركية", "المسلسلات الأجنبية", "الدراما العربية", "المسلسلات الكورية", "مسلسلات رمضان"]],
  [["اجمع العائلة على ", "فرّح الصغار بـ", "شاركهم ", "استمتعوا بـ", "عيشوا ", "خلكم مع ", "اختاروا ", "سهرتكم مع ", "وقتكم مع ", "جهّزوا "], ["أفلام الكرتون", "قنوات الأطفال", "سهرة العائلة", "أفلام العائلة", "ضحكة الصغار", "ويكند العائلة", "الرسوم المتحركة", "البرامج المنوعة", "وقت ممتع", "قعدة البيت"]],
  [["شاهد ", "تابع ", "شغّل ", "خذ ", "استمتع ", "عيش ", "افتح ", "كمّل ", "جرّب ", "لا تفوّت "], ["على التلفزيون", "على الجوال", "في البيت", "في السفر", "في الاستراحة", "في المكتب", "وين ما كنت", "على شاشتك", "في أي وقت", "بدون حدود"]],
  [["استمتع بـ", "عيش ", "شوف ", "جرّب ", "حس بـ", "لاحظ ", "تابع بـ", "اكتشف ", "خلك مع ", "ارتقِ لـ"], ["صورة أوضح", "جودة عالية", "بث ثابت", "تفاصيل أدق", "صوت أنقى", "ألوان أجمل", "مشاهدة أنقى", "تشغيل أسرع", "تجربة أفضل", "الفرق بنفسك"]],
  [["جرّب ", "اكتشف ", "حمّل ", "استخدم ", "ثبّت ", "شوف ", "عيش ", "ابدأ مع ", "خلك مع ", "تعرّف على "], ["تطبيق RAJA TV", "تجربة مختلفة", "واجهة عربية", "تطبيق أسرع", "تصميم مريح", "بحث أسهل", "ترتيب أوضح", "تطبيق بسيط", "كل الترفيه", "تطبيقك الجديد"]],
  [["شوف ", "تابع ", "اكتشف ", "لا تفوّت ", "خلك أول من يشوف ", "استمتع بـ", "عيش ", "جرّب ", "افتح ", "شغّل "], ["الجديد اليوم", "إضافات الأسبوع", "أحدث الأفلام", "أحدث الحلقات", "الموسم الجديد", "جديد السينما", "الإضافات الجديدة", "المحتوى الجديد", "آخر ما نزل", "قناة الجديد"]],
  [["اطلب ", "قول لنا ", "اقترح ", "ودك بـ", "دوّر على ", "حنا نجيب لك ", "اكتب اسم ", "نوفر لك ", "ما لقيت ", "وصّلنا طلب "], ["فيلمك", "مسلسلك", "الموسم اللي تبيه", "فيلم قديم", "مسلسل جديد", "فيلم الويكند", "حلقة ناقصة", "فيلم العائلة", "وثائقي", "كرتون الأطفال"]],
  [["ثبّت ", "حمّل ", "فعّل ", "شغّل ", "جهّز ", "ابدأ ", "جرّب ", "افتح ", "سجّل في ", "ركّب "], ["التطبيق الحين", "التطبيق في دقيقة", "التطبيق بسهولة", "التطبيق بكود", "التطبيق على التلفزيون", "التطبيق على الجوال", "التطبيق على الرسيفر", "التطبيق اليوم", "التطبيق بخطوات", "التطبيق وابدأ"]],
  [["الحق ", "لا تفوّت ", "استغل ", "اطلب ", "احجز ", "اسأل عن ", "خذ ", "فعّل ", "وفّر مع ", "استفد من "], ["عرض الجمعة", "خصم الاشتراك", "العرض الخاص", "عرض السنة", "عرض 6 شهور", "عرض 3 شهور", "سعر مخفّض", "عرض محدود", "عرض الأسبوع", "الباقة الأوفر"]]
];
// Every subject's titles: the written ones, then each opening with each ending (12 + 100 each, 1344 in all).
// More lines, points and icons for the first twelve subjects (in their order).
var AD_MORE = [
  [["سعر يناسبك وترفيه ما يخلص", "اشتراك واحد لكل البيت", "تفعيل خلال دقائق", "كل شي بمكان واحد"], ["قنوات عربية وعالمية", "أفلام مترجمة", "مسلسلات خليجية وعربية", "أكثر من جهاز"], ["🌍", "🎞️", "🎭", "📱"]],
  [["مواعيد المباريات بتوقيتك", "القناة الناقلة قدامك", "كل مباراة في وقتها", "عيش أجواء الملعب"], ["الدوري الإنجليزي", "الدوري الإسباني", "كأس الملك", "البطولات الآسيوية"], ["🏴", "🇪🇸", "🏆", "🌏"]],
  [["أفلام جديدة كل أسبوع", "سينما بدون تذاكر", "اختر فيلمك وارتاح", "لكل ذوق فيلم"], ["أفلام رعب", "أفلام إثارة", "أفلام عربية", "أفلام وثائقية"], ["👻", "🔪", "🎥", "🌿"]],
  [["مسلسلات بدون انتظار", "مواسم كاملة", "حلقات أول بأول", "قصص تشدّك"], ["مسلسلات تركية", "مسلسلات كورية", "مواسم كاملة", "مسلسلات مترجمة"], ["🇹🇷", "🇰🇷", "📦", "💬"]],
  [["محتوى يناسب كل البيت", "الصغار والكبار مبسوطين", "ترفيه آمن للعائلة", "سهرة تجمعكم"], ["رسوم متحركة", "برامج تعليمية", "أفلام عائلية", "برامج منوعة"], ["🎨", "📖", "🎬", "🎉"]],
  [["في البيت والسفر", "على التلفزيون والجوال", "وين ما كنت تابع", "شاشتك معك"], ["أجهزة أندرويد", "أندرويد TV", "تابع من الجوال", "كمّل من نفس المكان"], ["🤖", "📺", "📲", "⏯️"]],
  [["صورة واضحة وبث ثابت", "جودة تحسها", "مشاهدة بدون تقطيع", "وضوح يفرق"], ["جودة FHD", "جودة 4K حسب القناة", "تشغيل سريع", "ترجمة واضحة"], ["🔷", "💎", "⚡", "💬"]],
  [["سهل وسريع", "بالعربي ومرتب", "كل شي بضغطة", "تصميم يريحك"], ["بحث سريع", "المفضلة", "كمّل المشاهدة", "ترتيب القنوات"], ["🔍", "❤️", "⏯️", "🗂️"]],
  [["جديد كل يوم", "أول بأول من السيرفر", "آخر الإضافات قدامك", "قناة الجديد في التطبيق"], ["أفلام الأسبوع", "حلقات اليوم", "مواسم جديدة", "إضافات مستمرة"], ["📅", "🆕", "📦", "🔄"]],
  [["اطلب من التطبيق", "طلبك يوصلنا على طول", "قول وش ناقصك", "نوفر لك اللي تبيه"], ["اطلب فيلم", "اطلب مسلسل", "تابع حالة طلبك", "يوصلك تنبيه"], ["🎬", "📺", "📋", "🔔"]],
  [["ثبّت بكود واحد", "خطوات بسيطة", "جاهز خلال دقيقة", "نساعدك بالتثبيت"], ["عن طريق Downloader", "يدعم الرسيفرات", "يدعم الجوالات", "مساعدة بالتثبيت"], ["⬇️", "📡", "📱", "🤝"]],
  [["عرض لفترة محدودة", "وفّر مع العرض", "الحق قبل لا يخلص", "أفضل سعر"], ["سعر مخفض", "تفعيل فوري", "نفس المحتوى كامل", "عرض كل جمعة"], ["💰", "⚡", "✅", "📅"]]
];
AD_MORE.forEach(function(m, k){ var S0 = AD_SUBJECTS[k]; S0.s = S0.s.concat(m[0]); S0.p = S0.p.concat(m[1]); S0.i = S0.i.concat(m[2]); });
// New subjects. Those with "w" only in their season: Ramadan, the two Eids (by the Umm al-Qura calendar),
// the National Day, the Founding Day, summer and winter. Their openings and endings are in v and o.
var AD_EID_P = ["أفلام العيد", "مسرحيات العيد", "سهرات العائلة", "برامج العيد", "أفلام الأطفال", "عرض العيد", "قنوات منوعة", "ترفيه لكل البيت"],
    AD_EID_I = ["🎬", "🎭", "👨‍👩‍👧", "🎉", "🧸", "🎁", "📺", "🏠"],
    AD_EID_V = ["عيش ", "استمتع بـ", "احتفل بـ", "شاركهم ", "جهّز ", "لا تفوّت ", "افرح بـ", "اجمع العائلة على ", "ابدأ ", "خلك مع "],
    AD_GEN_F = ["راسلنا للاشتراك 📩", "اشترك الحين ✨", "@code"];
AD_SUBJECTS.push(
  { t: ["سهرة الويكند", "الويكند علينا", "ويكندك أحلى", "نهاية أسبوع ممتعة", "ارتاح وتابع", "ويكند بلا ملل"],
    s: ["أفلام ومسلسلات ومباريات", "سهرتك جاهزة", "وقت الراحة", "ويكند مع العائلة"],
    p: ["فيلم السهرة", "مباريات الويكند", "مسلسل كامل", "قنوات منوعة", "سهرة العائلة", "سهرة الشباب", "أفلام جديدة", "بدون ملل"],
    i: ["🎬", "⚽", "📺", "📡", "👨‍👩‍👧", "🎮", "🆕", "😎"], f: ["ويكندك مع RAJA TV 😎"].concat(AD_GEN_F),
    v: ["عيش ", "استمتع بـ", "جهّز ", "لا تفوّت ", "شوف ", "ابدأ ", "خلك مع ", "اكتشف ", "رتّب ", "اختر "],
    o: ["سهرة الويكند", "فيلم الويكند", "مباريات الويكند", "ويكند العائلة", "ليلة الخميس", "سهرة الجمعة", "ويكند هادي", "ويكند الشباب", "مسلسل الويكند", "ويكند ممتع"] },
  { t: ["أهدِ اشتراك", "هدية تفرّحهم", "فاجئ أهلك", "هدية ما تُنسى", "هدية للعائلة", "شارك المتعة"],
    s: ["اشتراك هدية لمن تحب", "فرحة لكل البيت", "هدية تدوم شهور", "أجمل هدية ترفيه"],
    p: ["هدية للوالدين", "هدية للإخوان", "هدية للأصدقاء", "تفعيل باسمهم", "باقات مختلفة", "يوصلهم الكود", "دعم ومتابعة", "فرحة تدوم"],
    i: ["👨‍👩‍👦", "🤝", "🎁", "✍️", "💳", "📩", "💬", "😊"], f: ["اطلب الهدية الحين 🎁"].concat(AD_GEN_F),
    v: ["أهدِ ", "فاجئ أهلك بـ", "فرّحهم بـ", "شاركهم ", "قدّم ", "اختر ", "أرسل ", "خصّهم بـ", "جهّز ", "فاجئ أصحابك بـ"],
    o: ["اشتراك RAJA TV", "هدية الترفيه", "اشتراك سنة", "اشتراك 6 شهور", "اشتراك 3 شهور", "هدية مختلفة", "سهرة كاملة", "باقة العائلة", "هدية الشهر", "متعة المشاهدة"] },
  { t: ["سهرة الشباب", "جمعة الربع", "الاستراحة جاهزة", "قعدة الشباب", "سهرة الاستراحة", "الشلة كلها"],
    s: ["المباراة والسهرة على شاشة وحدة", "جمعة الربع على RAJA TV", "مباريات وأفلام للشلة", "الاستراحة صارت أحلى"],
    p: ["مباريات مباشرة", "أفلام أكشن", "سهرة ضحك", "على شاشة الاستراحة", "بث ثابت", "قنوات رياضية", "سهرة لآخر الليل", "تشغيل سريع"],
    i: ["⚽", "💥", "😂", "📺", "📶", "🏆", "🌙", "⚡"], f: ["جهّز الاستراحة ⚽"].concat(AD_GEN_F),
    v: ["جهّز ", "عيش ", "شغّل ", "لا تفوّت ", "تابع ", "استمتع بـ", "جمّع الشباب على ", "رتّب ", "ابدأ ", "استعد لـ"],
    o: ["سهرة الشباب", "مباراة الاستراحة", "فيلم الشلة", "جمعة الربع", "سهرة الخميس", "قعدة الاستراحة", "تحدي الليلة", "الديربي مع الربع", "سهرة لآخر الليل", "ليلة المباراة"] },
  { w: "ramadan", t: ["رمضان كريم", "رمضان على RAJA TV", "مسلسلات رمضان", "سهرات رمضان", "ليالي رمضان", "رمضانك أحلى"],
    s: ["كل مسلسلات رمضان في مكان واحد", "تابع مسلسلك بعد الفطور", "برامج رمضان أول بأول", "سهرة رمضان مع العائلة"],
    p: ["مسلسلات رمضان", "برامج دينية", "مسابقات رمضان", "برامج الطبخ", "الحلقة أول بأول", "كمّل من آخر حلقة", "قنوات عربية", "سهرة بعد التراويح"],
    i: ["🌙", "🕌", "🎁", "🍲", "🆕", "▶️", "📺", "✨"], f: ["رمضان كريم 🌙"].concat(AD_GEN_F),
    v: ["تابع ", "عيش ", "لا تفوّت ", "استمتع بـ", "شوف ", "كمّل ", "جهّز ", "اجمع العائلة على ", "ابدأ ", "خلك مع "],
    o: ["مسلسلات رمضان", "ليالي رمضان", "سهرة رمضان", "برامج رمضان", "دراما رمضان", "حلقة اليوم", "مسابقات رمضان", "سهرة بعد الفطور", "مسلسل رمضان", "أجواء رمضان"] },
  { w: "fitr", t: ["عيدكم مبارك", "عيد سعيد", "فرحة العيد", "العيد على RAJA TV", "كل عام وأنتم بخير", "عيدك أحلى"],
    s: ["عيدية RAJA TV", "سهرات العيد مع العائلة", "أفلام العيد", "فرحة العيد في بيتك"],
    p: AD_EID_P, i: AD_EID_I, f: ["عيدكم مبارك 🎉"].concat(AD_GEN_F), v: AD_EID_V,
    o: ["فرحة العيد", "سهرة العيد", "أفلام العيد", "مسرحيات العيد", "عيدية RAJA TV", "أيام العيد", "ليالي العيد", "عرض العيد", "جمعة العيد", "أجواء العيد"] },
  { w: "adha", t: ["عيد أضحى مبارك", "عيدكم مبارك", "أضحى سعيد", "إجازة العيد علينا", "العيد على RAJA TV", "كل عام وأنتم بخير"],
    s: ["عيدية RAJA TV", "سهرات العيد مع العائلة", "أفلام إجازة العيد", "فرحة العيد في بيتك"],
    p: AD_EID_P, i: AD_EID_I, f: ["عيدكم مبارك 🐑"].concat(AD_GEN_F), v: AD_EID_V,
    o: ["عيد الأضحى", "سهرة العيد", "أفلام العيد", "إجازة العيد", "عيدية RAJA TV", "أيام العيد", "ليالي العيد", "عرض العيد", "جمعة العيد", "أجواء العيد"] },
  { w: "national", t: ["اليوم الوطني", "دام عزك يا وطن", "همة حتى القمة", "فخر وطن", "عز الوطن", "يومنا الوطني"],
    s: ["احتفل مع RAJA TV", "كل عام والوطن بخير", "أجواء اليوم الوطني", "فخورين بوطننا"],
    p: ["قنوات سعودية", "الدوري السعودي", "برامج وطنية", "احتفالات اليوم الوطني", "أفلام سعودية", "مسلسلات سعودية", "عرض اليوم الوطني", "سهرة الاحتفال"],
    i: ["🇸🇦", "⚽", "🎙️", "🎆", "🎬", "📺", "🎁", "✨"], f: ["دام عزك يا وطن 🇸🇦"].concat(AD_GEN_F),
    v: ["احتفل بـ", "عيش ", "تابع ", "شاركنا ", "استمتع بـ", "لا تفوّت ", "اكتشف ", "شوف ", "جهّز ", "خلك مع "],
    o: ["اليوم الوطني", "فرحة الوطن", "احتفالات الوطن", "أجواء اليوم الوطني", "عرض اليوم الوطني", "الدوري السعودي", "القنوات السعودية", "ليلة الوطن", "سهرة الاحتفال", "عز الوطن"] },
  { w: "founding", t: ["يوم التأسيس", "يوم بدينا", "فخر التأسيس", "تاريخ وعز", "ذكرى التأسيس", "يوم التأسيس السعودي"],
    s: ["احتفل مع RAJA TV", "تاريخ نفخر فيه", "أجواء يوم التأسيس", "عرض يوم التأسيس"],
    p: ["قنوات سعودية", "برامج تاريخية", "وثائقيات", "احتفالات يوم التأسيس", "الدوري السعودي", "مسلسلات سعودية", "عرض خاص", "سهرة الاحتفال"],
    i: ["🇸🇦", "📜", "🎥", "🎆", "⚽", "📺", "🎁", "✨"], f: ["يوم بدينا 🇸🇦"].concat(AD_GEN_F),
    v: ["احتفل بـ", "عيش ", "تابع ", "شاركنا ", "استمتع بـ", "لا تفوّت ", "اكتشف ", "شوف ", "جهّز ", "خلك مع "],
    o: ["يوم التأسيس", "ذكرى التأسيس", "أجواء يوم التأسيس", "عرض يوم التأسيس", "الوثائقيات التاريخية", "القنوات السعودية", "الدوري السعودي", "ليلة التأسيس", "سهرة الاحتفال", "تاريخنا"] },
  { w: "summer", t: ["إجازة الصيف", "صيفك أحلى", "الإجازة علينا", "صيف بلا ملل", "إجازتك ممتعة", "صيف RAJA TV"],
    s: ["أفلام ومسلسلات طول الإجازة", "ترفيه للصغار والكبار", "تابع وأنت مسافر", "إجازة بدون ملل"],
    p: ["أفلام الصيف", "مسلسلات كاملة", "برامج الأطفال", "تابع في السفر", "بطولات الصيف", "سهرات طويلة", "على الجوال والتلفزيون", "جديد كل يوم"],
    i: ["☀️", "📺", "🧸", "✈️", "🏆", "🌙", "📱", "🆕"], f: ["صيفك مع RAJA TV ☀️"].concat(AD_GEN_F),
    v: ["عيش ", "استمتع بـ", "اكتشف ", "لا تفوّت ", "جهّز ", "شوف ", "ابدأ ", "خلك مع ", "رتّب ", "تابع "],
    o: ["إجازة الصيف", "سهرات الصيف", "أفلام الصيف", "صيف ممتع", "الإجازة كاملة", "ليالي الصيف", "بطولات الصيف", "صيف العائلة", "مسلسلات الإجازة", "الصيف مع RAJA TV"] },
  { w: "winter", t: ["ليالي الشتاء", "شتاء دافي", "سهرات الشتاء", "الشتاء علينا", "دفا الشتاء", "شتاؤك أحلى"],
    s: ["بطانية وفيلم", "سهرة دافية في البيت", "ليل الشتاء طويل", "أفلام ومسلسلات للبرد"],
    p: ["أفلام السهرة", "مسلسلات طويلة", "قعدة العائلة", "مباريات الشتاء", "قهوة وفيلم", "ليالي طويلة", "جديد كل أسبوع", "سهرة دافية"],
    i: ["🎬", "📺", "👨‍👩‍👧", "⚽", "☕", "🌙", "🆕", "🔥"], f: ["شتاؤك مع RAJA TV ☕"].concat(AD_GEN_F),
    v: ["عيش ", "استمتع بـ", "جهّز ", "لا تفوّت ", "شوف ", "ابدأ ", "خلك مع ", "استعد لـ", "اكتشف ", "تابع "],
    o: ["ليالي الشتاء", "سهرة الشتاء", "أفلام الشتاء", "شتاء دافي", "قعدة الشتاء", "مسلسلات الشتاء", "ليل الشتاء الطويل", "سهرة البطانية", "شتاء العائلة", "مباريات الشتاء"] }
);
AD_SUBJECTS.push({ t: ["شاهد بدون إنترنت", "حمّل وشاهد بعدين", "أفلامك معك بدون نت", "السفر صار أمتع", "لا تشيل هم النت", "حمّل الموسم كامل"],
  s: ["حمّل الفيلم أو الحلقة وشاهدها بدون نت", "في الطيارة والسفر والبر", "حمّل موسم كامل بضغطة", "تحميلاتك محفوظة في التطبيق"],
  p: ["تحميل الأفلام", "تحميل الحلقات", "تحميل موسم كامل", "إيقاف واستئناف التحميل", "يكمّل التحميل لو انقطع النت", "يوضح المساحة الفاضية", "قائمة «تحميلاتي»", "مشاهدة بدون إنترنت"],
  i: ["🎬", "📺", "📦", "⏸️", "🔄", "💾", "📂", "✈️"], f: ["حمّل وشاهد بدون نت ⬇️"].concat(AD_GEN_F),
  v: ["حمّل ", "شاهد ", "خذ معك ", "جهّز ", "استمتع بـ", "لا تفوّت ", "شوف ", "خلك مع ", "احفظ ", "تابع "],
  o: ["فيلم السفر", "مسلسلك بدون نت", "الموسم كامل", "أفلام الرحلة", "حلقات الطيارة", "سهرة البر", "أفلامك المفضلة", "حلقة الليلة", "مسلسل الإجازة", "فيلم الويكند"] });
// "بـ" and "لـ" join the word after them (بالديربي، للديربي، لمباراة).
function adJoin(v, o){
  if (/(بـ|لـ)$/.test(v)){ var b = v.slice(0, -2), ch = v.slice(-2, -1);
    if (ch === "ل" && o.indexOf("ال") === 0) return b + "ل" + o.slice(1);
    return b + ch + o; }
  return v + o;
}
// Whether a seasonal subject is in its time now.
function adSeason(w){
  var d = new Date(), m = d.getMonth() + 1, day = d.getDate();
  if (w === "national") return m === 9 && day >= 10 && day <= 25;
  if (w === "founding") return m === 2 && day >= 12 && day <= 23;
  if (w === "summer") return m >= 6 && m <= 8;
  if (w === "winter") return m === 12 || m <= 2;
  try {
    var parts = new Intl.DateTimeFormat("en-u-ca-islamic-umalqura", { month: "numeric", day: "numeric" }).formatToParts(d), hm = 0, hd = 0;
    parts.forEach(function(x){ if (x.type === "month") hm = +x.value; if (x.type === "day") hd = +x.value; });
    if (w === "ramadan") return hm === 9 || (hm === 8 && hd >= 20);
    if (w === "fitr") return (hm === 9 && hd >= 25) || (hm === 10 && hd <= 8);
    if (w === "adha") return (hm === 11 && hd >= 28) || (hm === 12 && hd <= 14);
  } catch (e) {}
  return false;
}
// More endings for every subject (in order), and lines that fit any subject.
var AD_MORE_O = [
  ["تابع مسلسلك", "شوف مبارياتك", "جهّز سهرتك", "ارتاح", "فرّح أهلك"],
  ["مباراة فريقك", "الدوري الإسباني", "كأس الملك", "مباريات اليوم", "قمة الجولة", "الدوري الإيطالي", "البطولات الآسيوية", "مباريات الأسبوع"],
  ["الأفلام العربية", "فيلم جديد", "أفلام الخيال العلمي", "أفلام المغامرة", "أفلام الأنمي"],
  ["مسلسلات الأكشن", "مسلسلات الجريمة", "المسلسلات المصرية", "مسلسل جديد", "المواسم الكاملة"],
  ["أفلام الأنمي", "برامج الأطفال", "مسلسلات العائلة", "سهرة الجمعة", "ترفيه آمن"],
  ["في الرحلة", "على الرسيفر", "من غرفتك", "في الكوفي", "مع العائلة"],
  ["وضوح عالي", "بث بدون تقطيع", "جودة FHD", "صورة تبهرك", "مشاهدة مريحة"],
  ["المفضلة", "كمّل المشاهدة", "قناة الجديد", "جدول المباريات", "طلبات الأفلام"],
  ["جديد الليلة", "حلقات اليوم", "أفلام الأسبوع", "مواسم جديدة", "جديد السيرفر"],
  ["فيلم أجنبي", "مسلسل تركي", "أنمي", "مسلسل كامل", "فيلم عربي"],
  ["التطبيق مع العائلة", "التطبيق بدون تعقيد", "التطبيق على الشاشة", "التطبيق خلال دقيقة", "التطبيق بكل سهولة"],
  ["عرض نهاية الأسبوع", "أقل سعر", "عرض الاشتراك السنوي", "خصم المشتركين", "الباقة المميزة"],
  ["ويكند الأفلام", "سهرة السبت", "ويكند المباريات", "ويكند المسلسلات", "راحة الويكند"],
  ["هدية الويكند", "اشتراك العائلة", "هدية التخرج", "هدية النجاح", "هدية الزواج"],
  ["المباراة مع الربع", "مباريات الدوري", "فيلم أكشن", "سهرة الجمعة", "قعدة الربع"],
  ["سهرة السحور", "مسلسلات الخليج", "برامج الطبخ", "مسلسلات الكوميديا", "حلقة الليلة"],
  ["صباح العيد", "هدية العيد", "سهرة العائلة", "ضحكة العيد", "أفلام الأطفال"],
  ["صباح العيد", "هدية العيد", "سهرة العائلة", "ضحكة العيد", "أفلام الأطفال"],
  ["الفخر الوطني", "الأغاني الوطنية", "البرامج الوطنية", "الأفلام السعودية", "يومنا الوطني"],
  ["يوم بدينا", "الأفلام السعودية", "البرامج الوطنية", "حكاية التأسيس", "فخر التأسيس"],
  ["رحلة الصيف", "أنمي الصيف", "مباريات الصيف", "ويكند الصيف", "سهرات الإجازة"],
  ["قعدة الدفاية", "سهرة المخيم", "ليالي البرد", "أفلام البطانية", "مسلسل الشتاء"],
  ["أفلام بدون نت", "حلقات السفر", "مسلسل الرحلة", "تحميلاتك", "فيلم الكشتة"]
];
var AD_ANY_S = ["كل الترفيه في تطبيق واحد", "قنوات · أفلام · مسلسلات", "على التلفزيون والجوال", "تفعيل سريع ودعم متواصل", "تطبيق عربي سهل",
  "جديد كل يوم", "سهرتك جاهزة", "اشترك وابدأ خلال دقائق", "مباريات وأفلام ومسلسلات", "ترفيه لكل البيت", "بث ثابت وصورة واضحة", "اختر باقتك وابدأ",
  "كل اللي تحبه في مكان واحد", "متعة ما تخلص", "معك وين ما كنت", "ترفيه بدون حدود", "أسعار تناسبك", "جودة وسرعة", "شاشتك صارت أمتع",
  "كل يوم شي جديد", "سهرة بدون ملل", "تابع براحتك", "اشتراك واحد يكفيك", "RAJA TV معك دايم"];
AD_SUBJECTS.forEach(function(S0, k){
  var O = (S0.o || AD_TITLE_PARTS[k][1]).filter(function(o){ return o !== "الديربي مع الربع"; });
  O = O.concat(AD_MORE_O[k] || []); if (S0.o) S0.o = O; else AD_TITLE_PARTS[k][1] = O;
  S0.s = S0.s.concat(AD_ANY_S);
});
// Words of a time that is not now (a derby, a final, Ramadan out of its season) are left out of the titles.
var AD_OFF = /الديربي|الكلاسيكو|نهائي/;
// Openings that fit any subject whose endings are things to watch (not the subscribe, place, quality, app, request or install ones).
var AD_ANY_V = ["حان وقت ", "موعدك مع ", "الليلة ", "جاهز لـ", "ودك بـ", "لا يفوتك ", "وقتك مع ", "يومك أحلى مع ", "سهرتك مع ", "متعة "];
[1, 2, 3, 4, 8, 12, 14, 15, 16, 17, 18, 19, 20, 21].forEach(function(k){ var S0 = AD_SUBJECTS[k];
  if (S0.v) S0.v = S0.v.concat(AD_ANY_V); else AD_TITLE_PARTS[k][0] = AD_TITLE_PARTS[k][0].concat(AD_ANY_V); });
AD_SUBJECTS.forEach(function(S0, k){ var V = S0.v || AD_TITLE_PARTS[k][0], O = S0.o || AD_TITLE_PARTS[k][1]; V.forEach(function(v){ O.forEach(function(o){ S0.t.push(adJoin(v, o)); }); }); });
AD_SUBJECTS.forEach(function(S0){ S0.t = S0.t.filter(function(t){ return !AD_OFF.test(t) && (S0.w || t.indexOf("رمضان") < 0); }); });
// A shuffled deck per subject (kept on this phone): each card comes once before any comes back.
function adDeal(seen, name, n){
  var d = seen[name];
  if (!d || !d.length) { d = []; for (var k = 0; k < n; k++) d.push(k); d.sort(function(){ return Math.random() - 0.5; }); }
  var c = d.shift(); seen[name] = d; return c;
}
function adSpec(subject, seen){
  var S0 = AD_SUBJECTS[subject], r = function(n){ return Math.floor(Math.random() * n); };
  var ti = adDeal(seen, "t" + subject, S0.t.length), si = adDeal(seen, "s" + subject, S0.s.length);
  var idx = S0.p.map(function(_, k){ return k; }).filter(function(k){ return S0.p.indexOf(S0.p[k]) === k; }).sort(function(){ return Math.random() - 0.5; }).slice(0, 4);
  return { title: S0.t[ti], sub: S0.s[si], points: idx.map(function(k){ return S0.p[k]; }), icons: idx.map(function(k){ return S0.i[k]; }),
    foot: S0.f[r(S0.f.length)], look: r(12), theme: r(12) };
}
function adPromo(P, logo, imgs, look, code){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  var title = P.title, sub = P.sub, bullets = P.points, icons = P.icons || [], foot = P.foot === "@code" ? (code ? "كود Downloader: " + code : "راسلنا للاشتراك 📩") : P.foot, art = P.art || null;
  AD_THEME = P.theme; palette(P.pal);
  if (look >= 12 && !art) look -= 12;
  if (look === 0 && !imgs.some(Boolean)) look = 3;
  adBase(c, W, H);
  c.direction = "rtl"; c.textBaseline = "alphabetic";
  var ico = function(e, x, y, size){ c.textAlign = "center"; c.fillStyle = PX.ink; c.font = size + "px -apple-system, system-ui, sans-serif"; c.fillText(e || "⭐", x, y); };
  var head = function(y, size, max){ soft(c, 1); c.fillStyle = tgrad(c, y - size, y); fit(c, title, max || W - 120, size, "900"); c.fillText(title, c.textAlign === "right" ? W - 70 : W / 2, y); };
  var line = function(y, size, max){ c.fillStyle = PX.ink; fit(c, sub, max || W - 140, size, "700"); c.fillText(sub, c.textAlign === "right" ? W - 70 : W / 2, y); soft(c, 0); };
  if (look === 0){
    // The newest posters slanted across the middle, the points ticked under them.
    c.save(); c.translate(W / 2, 860); c.rotate(-0.10);
    [PX.p, PX.a].forEach(function(col, k){ c.fillStyle = col; c.fillRect(-900, -262 + k * 26, 1800, 500); });
    imgs.slice(0, 5).forEach(function(img, i){ if (img) fillImg(c, img, -800 + i * 325, -210, 305, 446); });
    c.restore();
    adHead(c, W, logo, title, sub);
    bullets.forEach(function(t, i){ c.fillStyle = PX.card; roundRect(110, c, 1190 + i * 112, W - 220, 94, 47); c.fill(); c.fillStyle = acc(i); c.beginPath(); c.arc(W - 160, 1237 + i * 112, 30, 0, 7); c.fill();
      c.textAlign = "center"; c.fillStyle = inkOn(acc(i)); pfont(c, 34, "900"); c.fillText("✓", W - 160, 1249 + i * 112); c.fillStyle = PX.ink; fit(c, t, W - 400, 42, "700"); c.fillText(t, W / 2, 1252 + i * 112); });
  } else if (look === 1){
    // A big word with a coloured echo behind it, the points as pills of different colours.
    mark(c, logo, W / 2 - 80, 110, 160); c.textAlign = "center";
    fit(c, title, W - 110, 150, "900"); c.fillStyle = PX.p; c.fillText(title, W / 2 + 10, 712); c.fillStyle = PX.b; c.fillText(title, W / 2 + 5, 706); head(700, 150, W - 110); line(810, 50);
    bullets.forEach(function(t, i){ var x = i % 2 ? 70 : 170; c.fillStyle = acc(i); roundRect(x, c, 930 + i * 142, W - 240, 114, 57); c.fill(); ico(icons[i], x + W - 310, 1010 + i * 142, 60);
      c.fillStyle = inkOn(acc(i)); fit(c, t, W - 460, 44, "800"); c.fillText(t, x + (W - 340) / 2, 1003 + i * 142); });
  } else if (look === 2){
    // A slanted band of colour with the title, numbered points under it.
    c.fillStyle = PX.p; c.beginPath(); c.moveTo(0, 300); c.lineTo(W, 150); c.lineTo(W, 780); c.lineTo(0, 930); c.closePath(); c.fill();
    c.fillStyle = PX.a; c.beginPath(); c.moveTo(0, 260); c.lineTo(W, 110); c.lineTo(W, 720); c.lineTo(0, 870); c.closePath(); c.fill();
    mark(c, logo, 90, 90, 150);
    c.textAlign = "right"; c.fillStyle = PX.on; fit(c, title, W - 140, 124, "900"); c.fillText(title, W - 70, 500); fit(c, sub, W - 140, 48, "800"); c.fillText(sub, W - 70, 610);
    bullets.forEach(function(t, i){
      var y = 1060 + i * 152; c.fillStyle = acc(i + 1); c.beginPath(); c.arc(W - 120, y - 16, 48, 0, 7); c.fill();
      c.fillStyle = inkOn(acc(i + 1)); c.textAlign = "center"; pfont(c, 50, "900"); c.fillText(String(i + 1), W - 120, y + 2);
      c.textAlign = "right"; c.fillStyle = PX.ink; fit(c, t, W - 290, 52, "800"); c.fillText(t, W - 200, y + 2);
    });
  } else if (look === 4){
    // The falcon large in rings of colour.
    [[340, PX.b], [308, PX.p], [276, PX.a]].forEach(function(o){ c.fillStyle = o[1]; c.beginPath(); c.arc(W / 2, 520, o[0], 0, 7); c.fill(); });
    c.fillStyle = "#15131F"; c.beginPath(); c.arc(W / 2, 520, 246, 0, 7); c.fill();
    if (logo){ var lw = 360, lh = lw * (logo.naturalHeight / logo.naturalWidth || 1); c.drawImage(logo, W / 2 - lw / 2, 520 - lh / 2, lw, lh); }
    c.textAlign = "center"; head(1040, 122); line(1130, 48);
    bullets.forEach(function(t, i){ var x = 70 + (i % 2) * 480, y = 1220 + Math.floor(i / 2) * 170; c.fillStyle = PX.card; roundRect(x, c, y, 460, 146, 34); c.fill(); ico(icons[i], x + 390, y + 96, 62); c.fillStyle = PX.ink; fit(c, t, 310, 40, "800"); c.fillText(t, x + 175, y + 90); });
  } else if (look === 5){
    // A ticket with torn edges, its stub in another colour.
    mark(c, logo, W / 2 - 75, 90, 150);
    var tx = 80, ty = 370, tw = W - 160, th = 1190;
    c.save(); c.shadowColor = "rgba(0,0,0,.35)"; c.shadowBlur = 50; c.shadowOffsetY = 16; c.fillStyle = "#FFFDF6"; roundRect(tx, c, ty, tw, th, 46); c.fill(); c.restore();
    c.save(); roundRect(tx, c, ty, tw, th, 46); c.clip(); c.fillStyle = PX.a; c.fillRect(tx, ty, tw, 330); c.fillStyle = PX.p; c.fillRect(tx, ty + th - 200, tw, 200); c.restore();
    [ty + 330, ty + th - 200].forEach(function(y, k){ c.fillStyle = PX.g[k ? 2 : 1]; c.beginPath(); c.arc(tx, y, 44, 0, 7); c.fill(); c.beginPath(); c.arc(tx + tw, y, 44, 0, 7); c.fill(); c.setLineDash([20, 18]); c.strokeStyle = "rgba(20,14,40,.35)"; c.lineWidth = 5; c.beginPath(); c.moveTo(tx + 66, y); c.lineTo(tx + tw - 66, y); c.stroke(); c.setLineDash([]); });
    c.textAlign = "center"; c.fillStyle = PX.on; fit(c, title, tw - 100, 112, "900"); c.fillText(title, W / 2, ty + 175); fit(c, sub, tw - 120, 42, "800"); c.fillText(sub, W / 2, ty + 262);
    bullets.forEach(function(t, i){ ico(icons[i], tx + tw - 110, ty + 470 + i * 140, 66); c.fillStyle = "#1C1735"; c.textAlign = "right"; fit(c, t, tw - 260, 48, "800"); c.fillText(t, tx + tw - 180, ty + 466 + i * 140); });
    c.textAlign = "center"; c.fillStyle = PX.po; c.direction = "ltr"; pfont(c, 76, "900"); c.fillText("RAJA TV", W / 2, ty + th - 72); c.direction = "rtl";
  } else if (look === 6){
    // A side band with RAJA TV standing up, the points with their icons on coloured discs.
    c.fillStyle = PX.p; c.fillRect(W - 200, 0, 200, H); c.fillStyle = PX.a; c.fillRect(W - 176, 0, 176, H);
    c.save(); c.translate(W - 88, H / 2); c.rotate(-Math.PI / 2); c.fillStyle = PX.on; c.textAlign = "center"; c.direction = "ltr"; pfont(c, 116, "900"); c.fillText("RAJA TV", 0, 40); c.restore(); c.direction = "rtl";
    mark(c, logo, 90, 90, 150);
    c.textAlign = "right"; soft(c, 1); c.fillStyle = tgrad(c, 330, 450); fit(c, title, W - 330, 112, "900"); c.fillText(title, W - 250, 460); c.fillStyle = PX.ink; fit(c, sub, W - 330, 44, "700"); c.fillText(sub, W - 250, 545); soft(c, 0);
    bullets.forEach(function(t, i){ var y = 740 + i * 215; c.fillStyle = PX.card; roundRect(60, c, y - 90, W - 310, 180, 40); c.fill(); c.fillStyle = acc(i); c.beginPath(); c.arc(W - 350, y, 66, 0, 7); c.fill(); ico(icons[i], W - 350, y + 24, 68);
      c.textAlign = "right"; c.fillStyle = PX.ink; fit(c, t, W - 570, 46, "800"); c.fillText(t, W - 440, y + 16); });
  } else if (look === 7){
    // Three pictures fanned at the top, the title under them, the points as pills.
    [[-0.2, -290, PX.b], [0.2, 290, PX.p], [0, 0, PX.a]].forEach(function(f, i){
      var img = imgs[i]; c.save(); c.translate(W / 2 + f[1], 500 + Math.abs(f[1]) / 5); c.rotate(f[0]); c.shadowColor = "rgba(0,0,0,.45)"; c.shadowBlur = 44; c.fillStyle = f[2]; roundRect(-180, c, -260, 360, 520, 30); c.fill(); c.shadowBlur = 0; c.shadowColor = "transparent";
      if (img){ roundRect(-164, c, -244, 328, 488, 20); c.save(); c.clip(); fillImg(c, img, -164, -244, 328, 488); c.restore(); } else ico(icons[i] || "📺", 0, 55, 160);
      c.restore();
    });
    mark(c, logo, W / 2 - 55, 60, 110); c.textAlign = "center"; head(990, 116); line(1078, 46);
    bullets.forEach(function(t, i){ var x = 70 + (i % 2) * 480, y = 1170 + Math.floor(i / 2) * 170; c.fillStyle = acc(i); roundRect(x, c, y, 460, 136, 68); c.fill(); c.fillStyle = inkOn(acc(i)); fit(c, t, 380, 42, "800"); c.fillText(t, x + 230, y + 84); });
  } else if (look === 8){
    // One big icon on a burst of colour, the points on tiles.
    c.fillStyle = PX.p; star(c, W / 2, 500, 370, 300, 14, 0.1); c.fill(); c.fillStyle = PX.a; star(c, W / 2, 500, 320, 262, 14, 0.32); c.fill();
    ico(icons[0] || "📺", W / 2, 600, 270); mark(c, logo, 90, 90, 130); c.textAlign = "center"; head(985, 120); line(1070, 46);
    bullets.forEach(function(t, i){ var x = 70 + (i % 2) * 480, y = 1140 + Math.floor(i / 2) * 252; c.fillStyle = PX.card; roundRect(x, c, y, 460, 230, 38); c.fill(); c.fillStyle = acc(i); roundRect(x, c, y, 460, 14, 7); c.fill(); ico(icons[i], x + 230, y + 112, 74); c.fillStyle = PX.ink; fit(c, t, 410, 40, "800"); c.fillText(t, x + 230, y + 188); });
  } else if (look === 9){
    // A magazine page: the title large to the right, big coloured numbers before the points.
    mark(c, logo, 90, 90, 150); c.textAlign = "right"; head(500, 136, W - 140); c.fillStyle = PX.p; roundRect(W - 470, c, 540, 400, 20, 10); c.fill(); c.fillStyle = PX.b; roundRect(W - 560, c, 540, 70, 20, 10); c.fill(); line(640, 46, W - 140);
    bullets.forEach(function(t, i){ var y = 850 + i * 205; c.fillStyle = PX.card; roundRect(60, c, y - 105, W - 120, 180, 40); c.fill(); c.fillStyle = [PX.a, PX.b][i % 2]; pfont(c, 124, "900"); c.direction = "ltr"; c.textAlign = "left"; c.fillText("0" + (i + 1), 100, y + 30); c.direction = "rtl"; c.textAlign = "right"; c.fillStyle = PX.ink; fit(c, t, W - 430, 50, "800"); c.fillText(t, W - 110, y + 4); });
  } else if (look === 10){
    // A speech bubble holding the title, the points as messages from both sides.
    mark(c, logo, W / 2 - 70, 80, 140);
    c.fillStyle = PX.a; roundRect(70, c, 310, W - 140, 480, 80); c.fill(); c.beginPath(); c.moveTo(W - 300, 770); c.lineTo(W - 170, 770); c.lineTo(W - 130, 890); c.closePath(); c.fill();
    c.textAlign = "center"; c.fillStyle = PX.on; fit(c, title, W - 240, 124, "900"); c.fillText(title, W / 2, 560); fit(c, sub, W - 240, 48, "800"); c.fillText(sub, W / 2, 670);
    bullets.forEach(function(t, i){ var y = 960 + i * 158, x = i % 2 ? 70 : 230; c.fillStyle = [PX.card, PX.p, PX.card, PX.b][i]; roundRect(x, c, y, W - 300, 128, 64); c.fill(); ico(icons[i], x + W - 380, y + 88, 64); c.fillStyle = i === 1 ? PX.po : i === 3 ? inkOn(PX.b) : PX.ink; fit(c, t, W - 540, 44, "800"); c.fillText(t, x + (W - 420) / 2, y + 80); });
  } else if (look === 11){
    // A white card with a coloured header, each point ticked in its own colour.
    mark(c, logo, W / 2 - 65, 60, 130);
    c.save(); c.shadowColor = "rgba(0,0,0,.35)"; c.shadowBlur = 50; c.fillStyle = "#FFFDF6"; roundRect(80, c, 290, W - 160, 1290, 56); c.fill(); c.restore();
    c.save(); roundRect(80, c, 290, W - 160, 1290, 56); c.clip(); c.fillStyle = PX.a; c.fillRect(80, 290, W - 160, 380); c.fillStyle = PX.p; c.fillRect(80, 670, W - 160, 18); c.restore();
    c.textAlign = "center"; c.fillStyle = PX.on; fit(c, title, W - 260, 114, "900"); c.fillText(title, W / 2, 500); fit(c, sub, W - 260, 44, "800"); c.fillText(sub, W / 2, 595);
    bullets.forEach(function(t, i){ var y = 850 + i * 195, col = [PX.a, PX.p, PX.b, PX.a][i]; if (lum(col) > 225) col = PX.g[1]; c.fillStyle = col; roundRect(W - 250, c, y - 72, 104, 104, 30); c.fill(); c.textAlign = "center"; c.fillStyle = lum(col) > 150 ? "#1B1230" : "#fff"; pfont(c, 60, "900"); c.fillText("✓", W - 198, y + 2); c.textAlign = "right"; c.fillStyle = "#1C1735"; fit(c, t, W - 440, 50, "800"); c.fillText(t, W - 290, y - 2); });
  } else if (look === 12){
    // A real scene across the top, its foot cut by three waves; the points as coloured pills.
    fillImg(c, art, 0, 0, W, 980); var sh = c.createLinearGradient(0, 0, 0, 980); sh.addColorStop(0, hexA(PX.g[0], 0.35)); sh.addColorStop(0.4, hexA(PX.g[1], 0)); sh.addColorStop(1, hexA(PX.g[1], 0.55)); c.fillStyle = sh; c.fillRect(0, 0, W, 980);
    [[PX.p, 820], [PX.b, 860], [PX.a, 895], [PX.g[1], 930]].forEach(function(o, k){ c.fillStyle = o[0]; c.beginPath(); c.moveTo(0, 1010); for (var x = 0; x <= W; x += 20) c.lineTo(x, o[1] + Math.sin(x / 190 + k * 0.35) * 46); c.lineTo(W, 1010); c.closePath(); c.fill(); });
    var und = c.createLinearGradient(0, 990, 0, 1500); und.addColorStop(0, PX.g[1]); und.addColorStop(1, hexA(PX.g[1], 0)); c.fillStyle = und; c.fillRect(0, 990, W, 510);
    mark(c, logo, W - 220, 80, 140); c.textAlign = "center"; head(1130, 122); line(1220, 48);
    bullets.forEach(function(t, i){ var x = 70 + (i % 2) * 480, y = 1290 + Math.floor(i / 2) * 150; c.fillStyle = acc(i); roundRect(x, c, y, 460, 124, 62); c.fill(); c.fillStyle = inkOn(acc(i)); fit(c, t, 390, 42, "800"); c.fillText(t, x + 230, y + 78); });
  } else if (look === 13){
    // The scene in a tilted frame over blocks of colour, an icon sticker on its corner.
    mark(c, logo, W / 2 - 65, 60, 130);
    c.save(); c.translate(W / 2, 640); c.rotate(0.06); c.fillStyle = PX.p; roundRect(-450, c, -340, 900, 680, 50); c.fill(); c.restore();
    c.save(); c.translate(W / 2, 640); c.rotate(-0.045); c.shadowColor = "rgba(0,0,0,.4)"; c.shadowBlur = 50; c.fillStyle = "#FFFFFF"; roundRect(-440, c, -325, 880, 650, 44); c.fill(); c.shadowBlur = 0; c.shadowColor = "transparent"; roundRect(-416, c, -301, 832, 602, 28); c.save(); c.clip(); fillImg(c, art, -416, -301, 832, 602); c.restore(); c.restore();
    c.fillStyle = PX.a; star(c, 180, 930, 130, 104, 12, 0.2); c.fill(); ico(icons[0], 180, 978, 130);
    c.textAlign = "center"; head(1160, 122); line(1248, 48);
    bullets.forEach(function(t, i){ var x = 70 + (i % 2) * 480, y = 1310 + Math.floor(i / 2) * 145; c.fillStyle = PX.card; roundRect(x, c, y, 460, 124, 32); c.fill(); c.fillStyle = acc(i); roundRect(x + 428, c, y, 32, 124, 16); c.fill(); c.fillStyle = PX.ink; fit(c, t, 370, 42, "800"); c.fillText(t, x + 215, y + 77); });
  } else if (look === 14){
    // The scene cut on a slash with three stripes, the title on the colour under it.
    c.save(); c.beginPath(); c.moveTo(0, 0); c.lineTo(W, 0); c.lineTo(W, 760); c.lineTo(0, 1060); c.closePath(); c.clip(); fillImg(c, art, 0, 0, W, 1060); c.fillStyle = hexA(PX.g[0], 0.18); c.fillRect(0, 0, W, 1060); c.restore();
    [PX.a, PX.b, PX.p].forEach(function(col, k){ c.fillStyle = col; c.beginPath(); c.moveTo(0, 1030 + k * 34); c.lineTo(W, 730 + k * 34); c.lineTo(W, 764 + k * 34); c.lineTo(0, 1064 + k * 34); c.closePath(); c.fill(); });
    mark(c, logo, 90, 90, 150); c.textAlign = "right"; head(1235, 124, W - 140); line(1318, 46, W - 140);
    bullets.forEach(function(t, i){ var x = 70 + (1 - i % 2) * 480, y = 1382 + Math.floor(i / 2) * 135; c.fillStyle = acc(i); c.beginPath(); c.arc(x + 400, y + 50, 54, 0, 7); c.fill(); ico(icons[i], x + 400, y + 72, 58); c.textAlign = "right"; c.fillStyle = PX.ink; fit(c, t, 320, 42, "800"); c.fillText(t, x + 330, y + 64); });
  } else if (look === 15){
    // Blocks: the title, the scene and the four points, each on its own colour.
    c.fillStyle = PX.a; roundRect(50, c, 50, W - 100, 430, 48); c.fill(); mark(c, logo, 110, 110, 130);
    c.textAlign = "right"; c.fillStyle = PX.on; fit(c, title, W - 220, 118, "900"); c.fillText(title, W - 110, 345); fit(c, sub, W - 220, 44, "800"); c.fillText(sub, W - 110, 425);
    c.save(); roundRect(50, c, 504, W - 100, 560, 48); c.clip(); fillImg(c, art, 50, 504, W - 100, 560); c.restore();
    bullets.forEach(function(t, i){ var x = 50 + (1 - i % 2) * 502, y = 1088 + Math.floor(i / 2) * 282, col = [PX.b, PX.p, PX.p, PX.b][i]; c.fillStyle = col; roundRect(x, c, y, 478, 258, 48); c.fill(); ico(icons[i], x + 239, y + 128, 90); c.fillStyle = inkOn(col); fit(c, t, 420, 44, "800"); c.fillText(t, x + 239, y + 212); });
  } else {
    // Four tiles, each in its own colour.
    adHead(c, W, logo, title, sub);
    bullets.forEach(function(t, i){
      var x = 70 + (i % 2) * 480, y = 590 + Math.floor(i / 2) * 500, w = 460, h = 470, col = [PX.a, PX.p, PX.b, PX.a][i]; if (i === 3) col = PX.card;
      c.fillStyle = col; roundRect(x, c, y, w, h, 56); c.fill(); ico(icons[i % 4] || "📺", x + w / 2, y + 220, 150);
      var lines = wrap(c, t, w - 60, 48, "800"); c.fillStyle = i === 3 ? PX.ink : inkOn(col);
      lines.slice(0, 2).forEach(function(l, k){ c.fillText(l, x + w / 2, y + 330 + k * 62); });
    });
  }
  adFoot(c, W, H, foot);
  return cv;
}
function makeAds(){
  var box = document.getElementById("ares");
  // The set of this hour; «تصاميم جديدة» moves on to the next set at once.
  var hour = Math.floor(Date.now() / 3600000) + A.extra;
  if (A.hour === hour && A.ads.length) return showAds(box);
  // Posters only as decoration behind one look (no names, no matches).
  api("fresh").catch(function(){ return { servers: [] }; }).then(function(r){
    var pics = [];
    r.servers.forEach(function(s){ s.items.slice(0, 4).forEach(function(x){ if (x.p) pics.push(x.p); }); });
    var logo = new Image();
    logo.onload = logo.onerror = function(){
      var L = logo.complete && logo.naturalWidth ? logo : null;
      Promise.all([Promise.all(rot(pics, hour).slice(0, 8).map(function(u){ return loadImg(u); })), adArt(), posterFonts()]).then(function(got){
        var imgs = got[0], arts = got[1], used = {};
        try {
          var P = S.data.prices || {}, code = S.data.downloader_code;
          // Eight others each hour: the prices (on Friday its offer, first) and seven ideas, each in a look of its own.
          // Seven posters, each from its own mix of title, line, points, ending, look and background.
          // Seven different subjects each time, chosen anew (each press of «تصاميم جديدة» or each hour).
          var last = A.subjects || [];
          // Subjects of the season now (Ramadan, Eid, National Day…) always come in; others only in their time.
          var order = AD_SUBJECTS.map(function(_, k){ return k; }).filter(function(k){ var w = AD_SUBJECTS[k].w; return !w || adSeason(w); }).sort(function(){ return Math.random() - 0.5; });
          var inSeason = order.filter(function(k){ return AD_SUBJECTS[k].w; }), rest = order.filter(function(k){ return !AD_SUBJECTS[k].w; });
          var subjects = inSeason.concat(rest.filter(function(k){ return last.indexOf(k) < 0; }), rest.filter(function(k){ return last.indexOf(k) >= 0; })).slice(0, 7);
          A.subjects = subjects;
          var seen = adSeen(); if (seen.v !== AD_V) seen = { v: AD_V };
          // Seven different looks: three with a real scene (12 to 15), four drawn.
          var lookOf = [12, 13, 14, 15].sort(function(){ return Math.random() - 0.5; }).slice(0, 3), ln; while (lookOf.length < 7){ ln = adDeal(seen, "looks", 12); if (lookOf.indexOf(ln) < 0) lookOf.push(ln); } lookOf.sort(function(){ return Math.random() - 0.5; });
          var pricePal = dealPal(seen, used);
          var specs = subjects.map(function(k, n){ var sp = adSpec(k, seen), sc = AD_SCENE[k] || AD_SCENE[0]; sp.look = lookOf[n]; sp.theme = adDeal(seen, "b" + k, 12); sp.pal = dealPal(seen, used); sp.art = arts[sc[Math.floor(Math.random() * sc.length)]]; return sp; });
          try { localStorage.setItem("adSeen", JSON.stringify(seen)); } catch (e) {}
          var list = specs.map(function(sp){ return function(){ return adPromo(sp, L, imgs, sp.look, code); }; });
          var prices = function(){ return adPrices(L, P, isFriday(), pricePal); };
          if (isFriday() && P.offer) list.unshift(prices); else list.splice(hour % 8, 0, prices);
          A.ads = list.slice(0, 8).map(function(f){ return keep(f()); });
          A.hour = hour;
        } catch (e) {
          if (box) box.innerHTML = '<div class="err">ما قدرنا نرسم البوسترات: ' + esc(e.message || e) + '</div>';
          return;
        }
        showAds(document.getElementById("ares"));
      });
    };
    logo.src = "/mark.webp";
  });
}
function showAds(box){
  if (!box) return;
  if (!A.ads.length){ box.innerHTML = '<div class="card muted">ما فيه جديد ولا مباريات نسوي منها دعاية الحين.</div>'; return; }
  var next = 60 - new Date().getMinutes();
  box.innerHTML = '<div class="row"><button class="btn acc" style="flex:1" id="adshare">📤 نشر الـ' + A.ads.length + ' كلها</button><button class="btn" id="adnew">🔄 تصاميم جديدة</button></div><div id="adgrid"></div>';
  posterGrid(document.getElementById("adgrid"), A.ads, { name: "RAJA-TV-ad" });
  document.getElementById("adshare").onclick = function(){ shareCanvases(A.ads, "RAJA-TV-ad"); };
  document.getElementById("adnew").onclick = function(){ A.extra++; box.innerHTML = waiting("جاري تصميم 8 بوسترات جديدة…"); makeAds(); };
  // Made again on the hour while the tab stays open.
  clearTimeout(A.timer);
  A.timer = setTimeout(function(){ if (document.getElementById("ares")) { document.getElementById("ares").innerHTML = waiting("جاري تصميم بوسترات الساعة الجديدة…"); makeAds(); } }, next * 60000 + 5000);
}
// Each drawn image is kept as a JPEG picture and its canvas freed at once: an iPhone has little memory for
// canvases, and when it runs out a new canvas cannot draw (the tab then hung on «جاري تجهيز الجدول»).
function keep(cv){
  var u = cv.toDataURL("image/jpeg", 0.9);
  cv.width = 1; cv.height = 1;
  return u;
}
function priceRow(label, k, ok){
  return '<div class="row" style="gap:10px"><div style="flex:1"><label>' + label + '</label><input name="' + k + '" inputmode="numeric" dir="ltr"></div>' +
    '<div style="flex:1"><label>سعرها في العرض</label><input name="' + ok + '" inputmode="numeric" dir="ltr"></div></div>';
}
function isFriday(){ return new Date(Date.now() + 3 * 3600000).getUTCDay() === 5; }
// ---- the prices poster; on Friday, with the chosen plan's offer (old price struck, new one in gold)
// «عرض خاص»: more than 1200 different offers made from the prices in the settings (so they always agree):
// discounts, free days, both, several devices, early renewal and bringing a friend, each with its own headings
// and its own time line. Six come with each press; each one comes once before any comes back.
function adOffers(P){
  var y = +P.year || 150, h = +P.half || 100, q = +P.quarter || 65, out = [];
  var plans = [["year", "سنة", y, [10, 15, 20, 25, 30, 35, 40, 50], ["أسبوع", "أسبوعين", "شهر", "شهرين"]],
               ["half", "6 شهور", h, [10, 15, 20, 25, 30], ["أسبوع", "أسبوعين", "شهر"]],
               ["quarter", "3 شهور", q, [5, 10, 15, 20], ["3 أيام", "أسبوع", "أسبوعين"]]];
  var WHEN = ["العرض لفترة محدودة", "عرض هذا الأسبوع", "عرض نهاية الأسبوع", "عرض هذا الشهر", "العرض ساري لين ينتهي", "احجز العرض قبل لا يخلص"];
  function add(heads, o){ heads.forEach(function(hd, i){ [0, 2, 4].forEach(function(j){ out.push({ kind: o.kind, head: hd, plan: o.plan, old: o.old, now: o.now, note: o.note, free: o.free, when: WHEN[(i + j) % WHEN.length] }); }); }); }
  plans.forEach(function(p){
    var name = p[1], price = p[2], the = /^\d/.test(name) ? name : "ال" + name, forIt = /^\d/.test(name) ? "لـ" + name : "لل" + name;
    p[3].forEach(function(d){ if (d >= price) return;
      add(["خصم على " + the, "وفّر " + d + " ريال", "سعر خاص " + forIt, the + " بـ" + (price - d), "عرض " + the, "خصم " + Math.round(d * 100 / price) + "٪"],
        { kind: 0, plan: "اشتراك " + name, old: price, now: price - d, note: "وفّر " + d + " ريال" }); });
    p[4].forEach(function(f){
      add([name + " + " + f + " مجانًا", "هدية " + f, f + " علينا", "زيادة " + f, "اشترك " + name + " وخذ " + f, "مدة أطول بنفس السعر"],
        { kind: 1, plan: "اشتراك " + name + " ومعه " + f + " هدية", now: price, free: f + " مجانًا" }); });
    p[3].slice(0, 3).forEach(function(d){ p[4].slice(0, 2).forEach(function(f){
      add(["خصم وهدية", "عرض مزدوج", the + " بـ" + (price - d) + " + " + f, "أقوى عرض " + forIt],
        { kind: 2, plan: "اشتراك " + name + " ومعه " + f + " هدية", old: price, now: price - d, free: f + " مجانًا" }); }); });
    [2, 3, 4, 5].forEach(function(n){ [10, 15, 20, 25].forEach(function(pc){
      var full = price * n, now = Math.round(full * (100 - pc) / 100 / 5) * 5;
      add(["عرض " + n + " أجهزة", n === 2 ? "عرض الجهازين" : "باقة العائلة", "اشتراك لـ" + n + " أجهزة", "كل البيت يشوف", "خصم " + pc + "٪ للأجهزة"],
        { kind: 3, plan: name + " لـ" + n + " أجهزة", old: full, now: now, note: "وفّر " + (full - now) + " ريال" }); }); });
    p[4].forEach(function(f){
      add(["جدّد واكسب", "جدّد قبل ما ينتهي", "هدية التجديد", "تجديد بزيادة " + f],
        { kind: 4, plan: "جدّد " + name + " قبل ما ينتهي اشتراكك", now: price, free: f + " إضافي" });
      add(["ادعُ صديقك", "شارك وخذ هدية", "صديقك يشترك وأنت تكسب", "هدية لكل صديق"],
        { kind: 5, plan: "كل صديق يشترك " + name, free: f + " مجاني لك" }); });
  });
  // The big ones («عرض خيالي»): more time or more devices than usual for the price.
  var big = [
    [["سنتين بسعر خيالي", "اشترك سنتين ووفّر", "عرض السنتين"], { plan: "اشتراك سنتين كاملة", old: y * 2, now: y * 2 - 60, note: "وفّر 60 ريال" }],
    [["18 شهر بسعر السنة", "سنة ونص بسعر سنة", "6 شهور علينا"], { plan: "اشترك سنة وخذ 6 شهور زيادة", now: y, free: "6 شهور مجانًا" }],
    [["سنة + 3 شهور", "15 شهر بسعر 12", "ربع سنة هدية"], { plan: "اشتراك سنة ومعه 3 شهور هدية", now: y, free: "3 شهور مجانًا" }],
    [["جهازين بسعر جهاز", "الجهاز الثاني علينا", "لك ولأهلك"], { plan: "سنة لجهازين", old: y * 2, now: y + 50, note: "الجهاز الثاني بـ50 بس" }],
    [["3 أجهزة بسعر جهازين", "الجهاز الثالث مجاني", "البيت كله يشوف"], { plan: "سنة لـ3 أجهزة", old: y * 3, now: y * 2, free: "جهاز مجاني" }],
    [["اشترك وصديقك علينا", "هدية لصديقك", "اثنين بسعر واحد ونص"], { plan: "اشترك سنة وخذ 3 شهور لصديقك", now: y, free: "3 شهور لصديقك" }],
    [["6 شهور + شهرين", "8 شهور بسعر 6", "شهرين علينا"], { plan: "اشتراك 6 شهور ومعه شهرين هدية", now: h, free: "شهرين مجانًا" }],
    [["الـ6 شهور بسعر خيالي", "نص سنة بسعر خاص", "أقوى خصم للـ6 شهور"], { plan: "اشتراك 6 شهور", old: h, now: h - 35, note: "وفّر 35 ريال" }],
    [["السنة بسعر خيالي", "أقوى خصم على السنة", "سعر ما يتكرر"], { plan: "اشتراك سنة", old: y, now: y - 50, note: "وفّر 50 ريال" }],
    [["3 شهور + شهر", "4 شهور بسعر 3", "شهر علينا"], { plan: "اشتراك 3 شهور ومعه شهر هدية", now: q, free: "شهر مجانًا" }]
  ];
  big.forEach(function(b){ b[1].kind = 6; add(b[0].concat(["عرض خيالي 💎", "عرض ما يتكرر", "الحق قبل لا يخلص"]), b[1]); });
  var seen = {}, list = [];
  out.forEach(function(o){ var k = o.head + "|" + o.plan + "|" + o.now + "|" + (o.free || "") + "|" + o.when; if (!seen[k]){ seen[k] = 1; list.push(o); } });
  return list;
}
// An offer in one of four looks (a card, a ring, a real scene, a burst), its palette and background dealt apart.
function adOffer(logo, P, O, look, theme, pal, art){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  palette(pal); AD_THEME = theme; adBase(c, W, H);
  if (look === 2 && !art) look = 3;
  c.direction = "rtl"; c.textAlign = "center"; c.textBaseline = "alphabetic";
  var top = 0, tag = O.kind === 6 ? "عرض خيالي 💎" : "عرض خاص 🔥";
  if (look === 2){
    fillImg(c, art, 0, 0, W, 800); var sh = c.createLinearGradient(0, 380, 0, 805); sh.addColorStop(0, hexA(PX.g[1], 0)); sh.addColorStop(1, PX.g[1]); c.fillStyle = sh; c.fillRect(0, 380, W, 425);
    var un = c.createLinearGradient(0, 800, 0, 1300); un.addColorStop(0, PX.g[1]); un.addColorStop(1, hexA(PX.g[1], 0)); c.fillStyle = un; c.fillRect(0, 800, W, 500); top = 270;
    mark(c, logo, W - 220, 70, 140);
  } else mark(c, logo, W / 2 - 75, 80, 150);
  pfont(c, 48, "900"); var tw = c.measureText(tag).width + 90;
  c.save(); c.translate(W / 2, 345 + top); c.rotate(look % 2 ? 0.03 : -0.05); c.fillStyle = PX.p; roundRect(-tw / 2, c, -54, tw, 100, 50); c.fill(); c.fillStyle = PX.po; c.fillText(tag, 0, 14); c.restore();
  soft(c, 1); c.fillStyle = tgrad(c, 430 + top, 560 + top); fit(c, O.head, W - 120, 122, "900"); c.fillText(O.head, W / 2, 550 + top);
  c.fillStyle = PX.ink; fit(c, O.plan, W - 140, 52, "800"); c.fillText(O.plan, W / 2, 645 + top); soft(c, 0);
  var cy = look === 2 ? 1200 : look === 3 ? 1086 : 1060, ink = PX.on, ph = look === 2 ? 210 : 300;
  c.save(); c.shadowColor = "rgba(0,0,0,.35)"; c.shadowBlur = 50; c.shadowOffsetY = 14;
  if (look === 1){ c.fillStyle = PX.b; c.beginPath(); c.arc(W / 2, cy, 345, 0, 7); c.fill(); c.restore(); c.fillStyle = PX.p; c.beginPath(); c.arc(W / 2, cy, 318, 0, 7); c.fill(); c.fillStyle = PX.a; c.beginPath(); c.arc(W / 2, cy, 290, 0, 7); c.fill(); }
  else if (look === 3){ c.fillStyle = PX.p; star(c, W / 2, cy, 392, 330, 18, 0); c.fill(); c.restore(); c.fillStyle = PX.a; star(c, W / 2, cy, 350, 298, 18, 0.17); c.fill(); }
  else { c.fillStyle = PX.p; c.translate(W / 2, cy); c.rotate(0.035); roundRect(-430, c, -ph, 860, ph * 2, 60); c.fill(); c.restore(); c.fillStyle = PX.a; roundRect(110, c, cy - ph, W - 220, ph * 2, 60); c.fill(); }
  if (O.now){
    var k = look === 2 ? 0.78 : 1;
    c.direction = "ltr";
    if (O.old){ c.fillStyle = hexA(ink, 0.72); pfont(c, 74 * k, "800"); c.fillText(O.old + "", W / 2, cy - 150 * k); var ow = c.measureText(O.old + "").width; c.strokeStyle = lum(PX.a) > 120 ? "#E0142F" : "#FFFFFF"; c.lineWidth = 11; c.beginPath(); c.moveTo(W / 2 - ow / 2 - 16, cy - 160 * k); c.lineTo(W / 2 + ow / 2 + 16, cy - 192 * k); c.stroke(); }
    c.fillStyle = ink; pfont(c, 226 * k, "900"); c.fillText(O.now + "", W / 2, cy + 82 * k); c.direction = "rtl"; pfont(c, 58 * k, "900"); c.fillText("ريال", W / 2, cy + 165 * k);
  }
  var extra = O.free || O.note;
  if (extra && !O.now){ // nothing to pay: the gift itself is the big thing
    c.fillStyle = ink; c.font = (look === 2 ? 130 : 190) + "px -apple-system, system-ui, sans-serif"; c.fillText("🎁", W / 2, cy + (look === 2 ? -30 : -20)); fit(c, extra, look === 1 || look === 3 ? 500 : 760, 100, "900"); c.fillText(extra, W / 2, cy + 120);
  } else if (extra){
    var ey = cy + (look === 2 ? 225 : look === 3 ? 318 : 300);
    pfont(c, 52, "900"); var ew = Math.min(W - 160, c.measureText("🎁 " + extra).width + 90);
    c.save(); c.translate(W / 2, ey); c.rotate(-0.025); c.fillStyle = PX.b; roundRect(-ew / 2, c, -58, ew, 108, 54); c.fill(); c.fillStyle = inkOn(PX.b); fit(c, "🎁 " + extra, ew - 60, 52, "900"); c.fillText("🎁 " + extra, 0, 14); c.restore();
  }
  var wl = "⏳ " + (O.when || "العرض لفترة محدودة"); pfont(c, 44, "800"); var ww = c.measureText(wl).width + 80; c.fillStyle = PX.card; roundRect(W / 2 - ww / 2, c, 1512, ww, 84, 42); c.fill(); c.fillStyle = PX.ink; c.fillText(wl, W / 2, 1569);
  c.fillStyle = PX.light ? PX.ink : "#FFFFFF"; fit(c, "قنوات · أفلام · مسلسلات · مباريات", W - 140, 38, "700"); c.fillText("قنوات · أفلام · مسلسلات · مباريات", W / 2, 1646);
  adFoot(c, W, H, "راسلنا واحجز العرض 📩");
  return cv;
}
function adPrices(logo, P, friday, pal){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H; var c = cv.getContext("2d");
  palette(pal); AD_THEME = [0, 3, 6, 11][Math.floor(Math.random() * 4)]; adBase(c, W, H);
  var offer = friday && P.offer ? P.offer : "";
  adHead(c, W, logo, offer ? "عرض الجمعة 🔥" : "باقات RAJA TV", offer ? "لليوم فقط" : "قنوات · أفلام · مسلسلات · مباريات");
  var plans = [["year", "سنة", "offerYear", "الأوفر"], ["half", "6 شهور", "offerHalf", ""], ["quarter", "3 شهور", "offerQuarter", ""]];
  plans.forEach(function(p, i){
    // Each plan on a colour of its own; the one on offer stands out with a white edge.
    var y = 575 + i * 350, x = 70, w = W - 140, h = 310, hot = offer === p[0], price = +P[p[0]] || 0, deal = +P[p[2]] || 0, col = [PX.a, PX.p, PX.b][i], ink = i === 0 ? PX.on : i === 1 ? PX.po : inkOn(PX.b);
    c.save(); c.shadowColor = "rgba(0,0,0,.28)"; c.shadowBlur = 34; c.shadowOffsetY = 12; c.fillStyle = col; roundRect(x, c, y, w, h, 56); c.fill(); c.restore();
    c.save(); roundRect(x, c, y, w, h, 56); c.clip(); c.fillStyle = "rgba(255,255,255,.16)"; c.beginPath(); c.arc(x + 120, y + h + 20, 300, 0, 7); c.fill(); c.restore();
    if (hot){ c.lineWidth = 12; c.strokeStyle = "#FFFFFF"; roundRect(x, c, y, w, h, 56); c.stroke(); }
    c.direction = "rtl"; c.textAlign = "right"; c.textBaseline = "alphabetic"; c.fillStyle = ink; pfont(c, 82, "900"); c.fillText(p[1], x + w - 60, y + 140);
    var tag = hot ? "عرض اليوم" : p[3];
    if (tag){ pfont(c, 36, "800"); var tw = c.measureText(tag).width + 52; c.fillStyle = "#15131F"; roundRect(x + w - 60 - tw, c, y + 182, tw, 70, 35); c.fill(); c.fillStyle = "#FFFFFF"; c.fillText(tag, x + w - 86, y + 230); }
    c.textAlign = "left"; c.direction = "ltr"; c.fillStyle = ink; var cut = hot && deal && deal < price, big = cut ? deal : price;
    if (cut){ pfont(c, 60, "800"); c.fillText(price + "", x + 60, y + 105); var ow = c.measureText(price + "").width; c.strokeStyle = ink; c.lineWidth = 9; c.beginPath(); c.moveTo(x + 48, y + 95); c.lineTo(x + 72 + ow, y + 72); c.stroke(); }
    pfont(c, 146, "900"); c.fillText(big + "", x + 60, y + (cut ? 250 : 205)); var pw = c.measureText(big + "").width; c.direction = "rtl"; c.textAlign = "left"; pfont(c, 48, "800"); c.fillText("ريال", x + 84 + pw, y + (cut ? 244 : 199));
  });
  adFoot(c, W, H, offer ? "العرض ينتهي الليلة ⏳ راسلنا الحين" : "راسلنا للاشتراك 📩");
  return cv;
}
function shareCanvases(list, name, text){
  var files = list.map(function(c, i){
    var b64 = (typeof c === "string" ? c : c.toDataURL("image/jpeg", 0.9)).split(",")[1], bin = atob(b64), arr = new Uint8Array(bin.length);
    for (var j = 0; j < bin.length; j++) arr[j] = bin.charCodeAt(j);
    return new File([arr], name + "-" + (i + 1) + ".jpg", { type: "image/jpeg" });
  });
  try { if (navigator.canShare && navigator.canShare({ files: files })){ navigator.share({ files: files, text: text || "جديد RAJA TV 🎬" }).catch(function(){}); return; } } catch (e) {}
  files.forEach(function(f){ var a = document.createElement("a"); a.href = URL.createObjectURL(f); a.download = f.name; document.body.appendChild(a); a.click(); a.remove(); });
}
function cover(c, img, W, H){
  var r = Math.max(W / img.naturalWidth, H / img.naturalHeight), w = img.naturalWidth * r, h = img.naturalHeight * r;
  c.drawImage(img, (W - w) / 2, (H - h) / 2, w, h);
}
// The liveliest colour of a picture, made bright enough to write on: each title's poster takes its colours from it.
function vivid(img){
  var best = null;
  try {
    var q = document.createElement("canvas"); q.width = q.height = 28; var x = q.getContext("2d"); x.drawImage(img, 0, 0, 28, 28); var d = x.getImageData(0, 0, 28, 28).data, bins = {};
    for (var i = 0; i < d.length; i += 4){ var r = d[i], g = d[i + 1], b = d[i + 2], mx = Math.max(r, g, b), mn = Math.min(r, g, b), s = mx ? (mx - mn) / mx : 0; if (mx < 50 || s < 0.28) continue;
      var h = mx === mn ? 0 : mx === r ? ((g - b) / (mx - mn) + 6) % 6 : mx === g ? (b - r) / (mx - mn) + 2 : (r - g) / (mx - mn) + 4, k = Math.floor(h * 2); bins[k] = bins[k] || { w: 0, h: 0 }; var w = s * mx; bins[k].w += w; bins[k].h += h * w; }
    Object.keys(bins).forEach(function(k){ if (!best || bins[k].w > best.w) best = bins[k]; });
  } catch (e) {}
  return best ? Math.round(best.h / best.w * 60) : 268;
}
function hslHex(h, s, l){ h = ((h % 360) + 360) % 360; s /= 100; l /= 100; var f = function(n){ var k = (n + h / 30) % 12; return Math.round(255 * (l - s * Math.min(l, 1 - l) * Math.max(-1, Math.min(k - 3, 9 - k, 1)))); }; return "#" + [f(0), f(8), f(4)].map(function(v){ return (v < 16 ? "0" : "") + v.toString(16); }).join(""); }
function ddHash(t){ var h = 7; String(t).split("").forEach(function(ch){ h = (h * 31 + ch.charCodeAt(0)) % 99991; }); return h; }
// One poster 1080×1920 (a WhatsApp status), in the colours of the title's own picture.
function drawFresh(o, logo){
  var x = o.x, W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H;
  var c = cv.getContext("2d"), hue = o.img || o.poster ? vivid(o.img || o.poster) : 268, 
      // Orange and gold turn brown when darkened: those pictures get a rich second colour instead, picked by the title.
      warm = hue > 12 && hue < 100, dh = warm ? [268, 222, 325, 190][ddHash(x.n) % 4] : hue + 14, A1 = hslHex(hue, 94, 61), A2 = warm ? hslHex(dh + 40, 90, 68) : hslHex(hue + 48, 95, 64), deep = hslHex(dh, 70, 15), mid = hslHex(dh, 68, 34), onA = lum(A1) > 140 ? "#140C22" : "#FFFFFF";
  var bg = c.createLinearGradient(0, 0, W, H); bg.addColorStop(0, mid); bg.addColorStop(1, deep); c.fillStyle = bg; c.fillRect(0, 0, W, H);
  if (o.img){ if (x.b) cover(c, o.img, W, H); else { c.save(); c.globalAlpha = 0.55; c.filter = "blur(30px)"; cover(c, o.img, W, H); c.restore(); c.filter = "none"; } }
  var g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, hexA(deep, 0.6)); g.addColorStop(0.3, hexA(deep, 0)); g.addColorStop(0.52, hexA(mid, 0.45)); g.addColorStop(0.75, hexA(deep, 0.94)); g.addColorStop(1, deep); c.fillStyle = g; c.fillRect(0, 0, W, H);
  // Slanted streaks of the two colours at the foot's edge.
  c.save(); c.globalAlpha = 0.85; [[A1, 0, 16], [A2, 34, 8], ["#FFFFFF", 54, 4]].forEach(function(s){ c.fillStyle = s[0]; c.beginPath(); c.moveTo(0, 1230 + s[1]); c.lineTo(W, 1130 + s[1]); c.lineTo(W, 1130 + s[1] + s[2]); c.lineTo(0, 1230 + s[1] + s[2]); c.closePath(); c.fill(); }); c.restore();
  // Without a wide picture: the poster itself, whole, over two tilted blocks.
  if (!x.b && o.poster){
    var pw = 560, ph = 800, px = (W - pw) / 2, py = 300;
    [[A2, 0.075], [A1, -0.05]].forEach(function(b){ c.save(); c.translate(W / 2, py + ph / 2); c.rotate(b[1]); c.fillStyle = b[0]; roundRect(-pw / 2 - 14, c, -ph / 2 - 6, pw + 28, ph + 12, 34); c.fill(); c.restore(); });
    c.save(); roundRect(px, c, py, pw, ph, 28); c.clip(); fillImg(c, o.poster, px, py, pw, ph); c.restore(); c.lineWidth = 10; c.strokeStyle = "#FFFFFF"; roundRect(px, c, py, pw, ph, 28); c.stroke();
  }
  // Top: the falcon and RAJA TV on one side, the server on the other.
  mark(c, logo, 74, 74, 100); c.direction = "ltr"; c.textAlign = "left"; c.textBaseline = "middle"; c.fillStyle = "#FFFFFF"; pfont(c, 46, "900"); c.fillText("RAJA TV", 210, 112);
  c.direction = "rtl"; fit(c, o.s.name, 420, 40, "800"); var sw = c.measureText(o.s.name).width + 70; c.fillStyle = hexA(deep, 0.78); roundRect(W - 56 - sw, c, 72, sw, 80, 40); c.fill(); c.textAlign = "center"; c.fillStyle = "#FFFFFF"; c.fillText(o.s.name, W - 56 - sw / 2, 114);
  // Foot: what it is, the name, the details on chips.
  c.textBaseline = "alphabetic"; var y = 1330, lab = x.k === "series" && x.se ? "✦ حلقة جديدة" : x.k === "movie" ? "🎬 فيلم جديد" : "📺 مسلسل جديد";
  pfont(c, 42, "900"); var lb = c.measureText(lab).width + 70; c.fillStyle = A1; roundRect(W - 60 - lb, c, y - 58, lb, 84, 42); c.fill(); c.textAlign = "center"; c.fillStyle = onA; c.fillText(lab, W - 60 - lb / 2, y);
  c.textAlign = "right"; var lines = wrap(c, x.n, W - 120, 100, "900").slice(0, 2); c.fillStyle = "#FFFFFF"; c.save(); c.shadowColor = "rgba(0,0,0,.5)"; c.shadowBlur = 20; lines.forEach(function(l, i){ fit(c, l, W - 120, 100, "900"); c.fillText(l, W - 60, y + 135 + i * 116); }); c.restore();
  y += 135 + (lines.length - 1) * 116;
  var facts = []; if (x.se) facts.push("الموسم " + x.se + " · الحلقة " + x.ep); if (x.r) facts.push("★ " + x.r); if (x.y) facts.push(String(x.y)); if (x.g) facts.push(String(x.g).split(/[,/،]/).slice(0, 2).map(function(s){ return s.trim(); }).join(" · "));
  var fx = W - 60; y += 48; facts.forEach(function(f, i){ pfont(c, 36, "700"); var fw = c.measureText(f).width + 52; if (fx - fw < 50) return; c.fillStyle = i ? "rgba(255,255,255,.16)" : hexA(A2, 0.95); roundRect(fx - fw, c, y, fw, 72, 36); c.fill(); c.textAlign = "center"; c.fillStyle = i ? "#FFFFFF" : "#140C22"; c.fillText(f, fx - fw / 2, y + 48); fx -= fw + 14; });
  if (x.c){ c.textAlign = "right"; c.fillStyle = "rgba(255,255,255,.85)"; fit(c, "القسم: " + x.c, W - 120, 32, "600"); c.fillText("القسم: " + x.c, W - 60, y + 124); }
  // The call at the foot, in the title's colour.
  c.fillStyle = A1; roundRect(60, c, H - 160, W - 120, 104, 52); c.fill(); c.textAlign = "center"; c.fillStyle = onA; pfont(c, 46, "900"); c.fillText("متوفر الآن على RAJA TV", W / 2, H - 92);
  return cv;
}
function wrap(c, text, max, size, weight){
  c.font = weight + " " + size + "px " + PF;
  var words = String(text).split(/\s+/), lines = [], cur = "";
  words.forEach(function(w){ var t = cur ? cur + " " + w : w; if (c.measureText(t).width > max && cur){ lines.push(cur); cur = w; } else cur = t; });
  if (cur) lines.push(cur);
  return lines.slice(0, 3);
}

// ------------------------------------------------------------ match schedule (images to share)
// Each team is a circle in its own colours with its short name (no club crests).
var M = { day: null, data: null, images: [] };
var PER_IMAGE = 7;
function dayStr(add){ var d = new Date(Date.now() + 3 * 3600000 + add * 86400000); return d.toISOString().slice(0, 10); }
function arDate(day){
  try { return new Intl.DateTimeFormat("ar-SA-u-ca-gregory-nu-latn", { weekday: "long", day: "numeric", month: "long", timeZone: "UTC" }).format(new Date(day + "T12:00:00Z")); }
  catch (e) { return day; }
}
function arTime(ms){
  var d = new Date(ms + 3 * 3600000), h = d.getUTCHours(), m = d.getUTCMinutes();
  var pm = h >= 12, hh = h % 12 || 12;
  return hh + ":" + (m < 10 ? "0" : "") + m + (pm ? " م" : " ص");
}
function viewMatches(main){
  main.innerHTML = hero("⚽", "المباريات", "بوستر لكل مباراة بألوان الفريقين والقناة الناقلة") +
    '<div class="seg"><button data-d="0">اليوم</button><button data-d="1">بكرة</button></div><div class="small muted" id="mday" style="margin-bottom:10px"></div><div id="mres" class="stack"></div>';
  main.querySelectorAll("button[data-d]").forEach(function(b){ b.onclick = function(){ loadMatches(dayStr(+b.dataset.d)); }; });
  loadMatches(M.day || dayStr(0));
}
function loadMatches(day){
  M.day = day;
  var box = document.getElementById("mres");
  document.getElementById("mday").textContent = arDate(day);
  document.querySelectorAll(".seg button[data-d]").forEach(function(b){ b.classList.toggle("on", dayStr(+b.dataset.d) === day); });
  box.innerHTML = waiting("جاري تجهيز البوسترات…");
  api("matches?date=" + day).then(function(r){
    M.data = r;
    if (!document.getElementById("mres")) return;
    if (!r.matches.length){ box.innerHTML = '<div class="card muted">ما فيه مباريات في البطولات الكبيرة ' + (day === dayStr(0) ? "اليوم" : "هذا اليوم") + '.</div>'; return; }
    var logo = new Image();
    logo.onload = logo.onerror = function(){ try { drawAll(); } catch (e) { box.innerHTML = '<div class="err">ما قدرنا نرسم الصور: ' + esc(e.message || e) + '. حدّث الصفحة وجرب مرة ثانية.</div>'; } };
    function drawAll(){
      // One poster per match, in the style of the app's «جدول المباريات» channel.
      var each = r.matches.filter(function(m){ return m.state !== "post"; }).slice(0, 16);
      box.innerHTML = '<div class="small muted">عدد المباريات: ' + r.matches.length + (each.length < r.matches.length ? '، منها ' + (r.matches.length - each.length) + ' انتهت.' : '.') + ' القناة تطلع إذا لقيناها في دليل البرامج.</div>';
      if (!each.length) box.insertAdjacentHTML("beforeend", '<div class="card muted">كل مباريات هذا اليوم انتهت.</div>');
      if (each.length){
        M.posters = each.map(function(m){ return keep(drawMatchPoster(m, logo.complete && logo.naturalWidth ? logo : null)); });
        box.insertAdjacentHTML("beforeend", '<button class="btn acc full" id="mpshare">📤 نشر الـ' + M.posters.length + ' كلها</button><div id="mgrid"></div>');
        posterGrid(document.getElementById("mgrid"), M.posters, { name: "RAJA-TV-match" });
        document.getElementById("mpshare").onclick = function(){ shareCanvases(M.posters, "RAJA-TV-match"); };
        // The commentator of each match: from the TV guide when it names one, or typed here (redraws its poster).
        box.insertAdjacentHTML("beforeend", '<details class="fold"><summary>🎙️ أسماء المعلقين</summary><div class="in stack"><div class="small muted">يطلع في البوستر وفي قناة «جدول المباريات» بالتطبيق. يتعبى من دليل القنوات إذا ذكره، وتقدر تكتبه أو تعدله.</div>' +
          each.map(function(m, i){ return '<div><label>' + esc(m.home.ar + " × " + m.away.ar) + '</label><input data-by="' + i + '" value="' + esc(m.commentator || "") + '" placeholder="اسم المعلق (اختياري)"></div>'; }).join("") + '</div></details>');
        box.querySelectorAll("input[data-by]").forEach(function(inp){
          inp.onchange = function(){
            var i = +inp.dataset.by, m = each[i];
            m.commentator = inp.value.trim().slice(0, 60);
            api("commentator", "POST", { id: m.id, by: m.commentator }).catch(function(){});
            M.posters[i] = keep(drawMatchPoster(m, logo.complete && logo.naturalWidth ? logo : null));
            var im = box.querySelector('[data-v="' + i + '"] img'); if (im) im.src = M.posters[i];
          };
        });
      }
    }
    loadCrests(r.matches).then(function(){ logo.src = "/mark.webp"; });
  }).catch(function(e){ box.innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
}
// ---- a match poster (1080×1920): the screen split on a slash in the two teams' full colours under floodlights, the teams
// in hexagons, VS on a burst, the competition on a gold tag, and coloured cards (time, channel, commentator, stadium).
// Nothing made up: what is not known says «غير متوفر».
var CH_AR = [[/be\s*in/i, "بي إن سبورتس"], [/\bssc\b/i, "إس إس سي"], [/ksa sport|saudi sport/i, "السعودية الرياضية"], [/thmanyah/i, "ثمانية"],
  [/\bad\s*sport|abu\s*dhabi\s*sport/i, "أبوظبي الرياضية"], [/dubai sport/i, "دبي الرياضية"], [/al\s*kass|alkass/i, "الكأس"], [/\bon\s*sport/i, "أون سبورت"]];
function channelAr(n){
  n = String(n || ""); var hit = CH_AR.filter(function(p){ return p[0].test(n); })[0];
  if (!hit) return n;
  var num = (n.match(/(?:sports?|ssc|max|xtra|premium)\s*(\d{1,2})\b/i) || n.match(/\b(\d{1,2})\b(?!\s*k)/i) || [])[1];
  var extra = /be\s*in/i.test(n) ? (/max/i.test(n) ? " ماكس" : /xtra|extra/i.test(n) ? " إكسترا" : /english|\ben\b/i.test(n) ? " الإنجليزية" : /french|\bfr\b/i.test(n) ? " الفرنسية" : "") : "";
  return hit[1] + extra + (num ? " " + num : "");
}
function hexPath(c, cx, cy, w, h){
  c.beginPath(); c.moveTo(cx, cy - h / 2); c.lineTo(cx + w / 2, cy - h / 4); c.lineTo(cx + w / 2, cy + h / 4);
  c.lineTo(cx, cy + h / 2); c.lineTo(cx - w / 2, cy + h / 4); c.lineTo(cx - w / 2, cy - h / 4); c.closePath();
}
function shade(hex, k){
  var n = parseInt(String(hex || "#21304f").slice(1), 16); if (isNaN(n)) n = 0x21304f;
  var r = (n >> 16 & 255) * k, g = (n >> 8 & 255) * k, b = (n & 255) * k;
  return "rgb(" + (r | 0) + "," + (g | 0) + "," + (b | 0) + ")";
}
function tornCard(c, x, y, w, h, fill){
  c.beginPath(); c.moveTo(x, y + 6);
  for (var i = 1; i <= 12; i++) c.lineTo(x + w * i / 12, y + (i % 2 ? 0 : 6));
  c.lineTo(x + w, y + h - 6);
  for (var j = 11; j >= 0; j--) c.lineTo(x + w * j / 12, y + h - (j % 2 ? 0 : 6));
  c.closePath();
  c.fillStyle = "rgba(0,0,0,.4)"; c.save(); c.translate(0, 10); c.fill(); c.restore();
  c.fillStyle = fill; c.fill();
}
// A team's colour for its half: strong enough for white text, and told apart from the other team's.
function kitColor(t, other){
  var rgb = function(h){ var n = parseInt(String(h || "").slice(1), 16); return isNaN(n) ? [33, 48, 79] : [n >> 16 & 255, n >> 8 & 255, n & 255]; }, far = function(a, b){ a = rgb(a); b = rgb(b); return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]); };
  var col = t.color || "#21304f";
  if (other && far(col, other) < 110) col = t.alt && far(t.alt, other) >= 110 ? t.alt : lum(col) > 90 ? "#1C2340" : "#D9782B";
  return /^#[0-9a-f]{6}$/i.test(col) ? col : "#21304f";
}
function drawMatchPoster(m, logo){
  var W = 1080, H = 1920, cv = document.createElement("canvas"); cv.width = W; cv.height = H;
  var c = cv.getContext("2d"), Y = "#FFCB1F", hc = kitColor(m.home), ac = kitColor(m.away, hc), r = ddRng(String(m.id || m.home.ar).length * 11 + 5), i;
  // White or very light kits are toned down, so the names stay readable on them.
  var tone = function(h, k){ var l = lum(h); return shade(h, l > 190 ? k * 0.62 : l > 140 ? k * 0.82 : l < 40 ? k * 1.5 + 0.2 : k); };
  // The two halves on a slanted line: home on the right, away on the left, in full colour.
  var half = function(col, right){ var g = c.createLinearGradient(right ? W : 0, 0, W / 2, H); g.addColorStop(0, tone(col, 1.08)); g.addColorStop(0.55, tone(col, 0.72)); g.addColorStop(1, tone(col, 0.34)); c.fillStyle = g; c.beginPath(); c.moveTo(right ? W : 0, 0); c.lineTo(W * 0.62, 0); c.lineTo(W * 0.38, H); c.lineTo(right ? W : 0, H); c.closePath(); c.fill(); };
  half(ac, false); half(hc, true);
  // Floodlights, streaks and confetti in the teams' second colours.
  c.save(); c.globalCompositeOperation = "lighter";
  [[90, 60], [W - 90, 60]].forEach(function(o){ var b = c.createRadialGradient(o[0], o[1], 5, o[0], o[1], 620); b.addColorStop(0, "rgba(255,255,255,.75)"); b.addColorStop(0.12, "rgba(255,255,255,.26)"); b.addColorStop(1, "rgba(255,255,255,0)"); c.fillStyle = b; c.fillRect(o[0] - 620, 0, 1240, 700); });
  c.restore();
  c.save(); for (i = 0; i < 16; i++){ var right = i % 2, sx = right ? W * 0.5 + r() * W * 0.55 : r() * W * 0.45 - 60, sy = r() * H; c.globalAlpha = 0.10 + r() * 0.10; c.fillStyle = "#FFFFFF"; c.beginPath(); c.moveTo(sx, sy); c.lineTo(sx + 26, sy); c.lineTo(sx - 60, sy + 420); c.lineTo(sx - 86, sy + 420); c.closePath(); c.fill(); }
  for (i = 0; i < 90; i++){ var px = r() * W, py = r() * 1240, t0 = px > W / 2 ? m.home : m.away; c.save(); c.globalAlpha = 0.85; c.translate(px, py); c.rotate(r() * 6); c.fillStyle = [Y, "#FFFFFF", /^#[0-9a-f]{6}$/i.test(t0.alt || "") ? t0.alt : Y][i % 3]; c.fillRect(-8, -4, 12 + r() * 14, 8); c.restore(); } c.restore();
  // The teams' names, large and outlined, behind.
  c.save(); c.translate(W / 2, 820); c.rotate(-Math.PI / 2); c.direction = "ltr"; c.textAlign = "center"; c.textBaseline = "middle"; c.font = "900 230px -apple-system, system-ui, sans-serif"; c.lineWidth = 4; c.strokeStyle = "rgba(255,255,255,.20)";
  c.strokeText(String(m.home.name || "").toUpperCase(), -40, 270); c.strokeText(String(m.away.name || "").toUpperCase(), 40, -270); c.restore();
  // The slash between them, three lines.
  [["#FFFFFF", 34], [Y, 20]].forEach(function(s){ c.strokeStyle = s[0]; c.lineWidth = s[1]; c.beginPath(); c.moveTo(W * 0.6225, -20); c.lineTo(W * 0.3775, H + 20); c.stroke(); });
  c.direction = "rtl"; c.textBaseline = "alphabetic"; mark(c, logo, W / 2 - 80, 74, 160); c.textAlign = "center";
  // The competition on a slanted tag.
  pfont(c, 46, "900"); var tw = Math.min(W - 160, c.measureText(m.league_ar).width + 110);
  c.save(); c.shadowColor = "rgba(0,0,0,.4)"; c.shadowBlur = 26; c.fillStyle = Y; c.beginPath(); c.moveTo(W / 2 - tw / 2 + 24, 318); c.lineTo(W / 2 + tw / 2, 318); c.lineTo(W / 2 + tw / 2 - 24, 412); c.lineTo(W / 2 - tw / 2, 412); c.closePath(); c.fill(); c.restore();
  c.fillStyle = "#15131F"; fit(c, m.league_ar, tw - 80, 46, "900"); c.fillText(m.league_ar, W / 2, 381);
  // The teams in hexagons edged in white and gold, their names on dark plates.
  [[m.home, W * 0.745, hc], [m.away, W * 0.255, ac]].forEach(function(p){
    var t = p[0], cx = p[1], cy = 690;
    c.save(); c.shadowColor = "rgba(0,0,0,.45)"; c.shadowBlur = 50; hexPath(c, cx, cy, 392, 442); c.fillStyle = "#FFFFFF"; c.fill(); c.restore();
    hexPath(c, cx, cy, 366, 412); c.fillStyle = Y; c.fill(); hexPath(c, cx, cy, 336, 378); c.fillStyle = "#FFFFFF"; c.fill();
    var img = t.logo && CRESTS[t.logo];
    if (img && img.ok) c.drawImage(img, cx - 115, cy - 115, 230, 230);
    else { hexPath(c, cx, cy, 296, 334); c.fillStyle = tone(p[2], 0.95); c.fill(); c.fillStyle = "#FFFFFF"; c.textAlign = "center"; c.direction = "ltr"; pfont(c, 92, "900"); c.fillText(String(t.abbr || t.short || "?").slice(0, 3).toUpperCase(), cx, cy + 32); c.direction = "rtl"; }
    fit(c, t.ar, 400, 56, "900"); var nw = Math.min(480, c.measureText(t.ar).width + 70); c.fillStyle = "rgba(14,12,26,.82)"; roundRect(cx - nw / 2, c, cy + 252, nw, 96, 48); c.fill(); c.fillStyle = "#FFFFFF"; c.textAlign = "center"; c.fillText(t.ar, cx, cy + 319);
  });
  // VS (or the score) on a burst between them.
  var live = m.state === "in", vs = live ? (m.home.score + " - " + m.away.score) : "VS";
  c.save(); c.shadowColor = "rgba(0,0,0,.45)"; c.shadowBlur = 40; c.fillStyle = live ? "#E5203F" : "#15131F"; star(c, W / 2, 1150, live ? 170 : 142, live ? 146 : 122, 14, 0.1); c.fill(); c.restore();
  c.textAlign = "center"; c.fillStyle = live ? "#FFFFFF" : Y; pfont(c, live ? 92 : 100, "900"); c.direction = "ltr"; c.fillText(vs, W / 2, 1184); c.direction = "rtl";
  if (live){ pfont(c, 40, "900"); c.fillStyle = "#FFFFFF"; roundRect(W / 2 - 165, c, 1280, 330, 74, 37); c.fill(); c.fillStyle = "#D3142F"; c.fillText("🔴 مباشر الحين", W / 2, 1331); }
  // The cards: when, the channel, the commentator, the stadium, each in its own colour. What is not known says so.
  var cards = [
    [Y, "#15131F", "موعد المباراة", arTime(m.time) + " بتوقيت السعودية", "🕘"],
    ["#FFFFFF", "#15131F", "القناة الناقلة", m.channels && m.channels.length ? channelAr(m.channels[0]) : "غير متوفر", "📺"],
    ["#15131F", "#FFFFFF", "الملعب", (m.venue_ar || m.venue) ? (m.venue_ar || m.venue) + (m.city ? " · " + m.city : "") : "غير متوفر", "🏟️"]
  ];
  // The commentator (Arabic channels), when the guide names one or it was typed in: a fourth card.
  var by = String(m.commentator || "").trim(); if (by) cards.splice(2, 0, ["#19B37B", "#FFFFFF", "المعلق", by, "🎙️"]);
  var step = cards.length > 3 ? 131 : 166, ch = cards.length > 3 ? 116 : 146, top = live ? 1372 : cards.length > 3 ? 1318 : 1336; if (live){ step = cards.length > 3 ? 118 : 156; ch = cards.length > 3 ? 106 : 138; }
  cards.forEach(function(k, i){
    var x = 60, y = top + i * step, w = W - 120, h = ch;
    c.save(); c.shadowColor = "rgba(0,0,0,.35)"; c.shadowBlur = 22; c.shadowOffsetY = 8; c.fillStyle = k[0]; roundRect(x, c, y, w, h, 36); c.fill(); c.restore();
    c.textAlign = "right"; c.fillStyle = k[1]; c.globalAlpha = 0.78; pfont(c, h > 130 ? 30 : 26, "700"); c.fillText(k[2], x + w - 44, y + h * (h > 130 ? 0.34 : 0.32)); c.globalAlpha = 1; fit(c, k[3], w - 210, h > 130 ? 50 : 42, "900"); c.fillText(k[3], x + w - 44, y + h * 0.80);
    c.textAlign = "center"; c.font = "72px -apple-system, system-ui, sans-serif"; c.fillText(k[4], x + 84, y + h / 2 + 26);
  });
  c.textAlign = "center"; c.fillStyle = "rgba(14,12,26,.85)"; roundRect(W / 2 - 280, c, H - 76, 560, 60, 30); c.fill(); c.fillStyle = "#FFFFFF"; pfont(c, 34, "800"); c.fillText("RAJA TV · لن تفوتك مباراة", W / 2, H - 34);
  return cv;
}
function shareSchedule(){
  var files = M.images.map(function(c, i){
    var b64 = (typeof c === "string" ? c : c.toDataURL("image/jpeg", 0.9)).split(",")[1], bin = atob(b64), arr = new Uint8Array(bin.length);
    for (var j = 0; j < bin.length; j++) arr[j] = bin.charCodeAt(j);
    return new File([arr], "RAJA-TV-matches-" + M.day + (M.images.length > 1 ? "-" + (i + 1) : "") + ".jpg", { type: "image/jpeg" });
  });
  var text = "لن تفوتك مباراة مع RAJA TV ⚽";
  try {
    if (navigator.canShare && navigator.canShare({ files: files })){ navigator.share({ files: files, text: text }).catch(function(){}); return; }
  } catch (e) {}
  // No share sheet: download them.
  files.forEach(function(f){ var a = document.createElement("a"); a.href = URL.createObjectURL(f); a.download = f.name; document.body.appendChild(a); a.click(); a.remove(); });
}
function roundRect(x, c, y, w, h, r){ c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
function lum(hex){ var n = parseInt(String(hex).slice(1), 16); return ((n >> 16 & 255) * 299 + (n >> 8 & 255) * 587 + (n & 255) * 114) / 1000; }
function badge(c, x, y, r, t){
  var img = t.logo && CRESTS[t.logo];
  if (img && img.ok){
    c.beginPath(); c.arc(x, y, r, 0, Math.PI * 2); c.fillStyle = "#ffffff"; c.fill();
    c.lineWidth = 4; c.strokeStyle = "#FFD000"; c.stroke();
    var s = r * 1.45; c.drawImage(img, x - s / 2, y - s / 2, s, s);
    return;
  }
  var fill = t.color || "#3a3a3a", ring = t.alt && t.alt.toLowerCase() !== fill.toLowerCase() ? t.alt : "#FFD000";
  c.beginPath(); c.arc(x, y, r, 0, Math.PI * 2); c.fillStyle = fill; c.fill();
  c.lineWidth = 5; c.strokeStyle = ring; c.stroke();
  c.fillStyle = lum(fill) > 150 ? "#111" : "#fff"; c.font = "800 " + Math.round(r * 0.62) + "px -apple-system, system-ui, sans-serif";
  c.textAlign = "center"; c.textBaseline = "middle"; c.direction = "ltr";
  c.fillText((t.abbr || t.short || "?").slice(0, 3).toUpperCase(), x, y + 2);
}
// Team logos, loaded once (from this panel, so the picture can still be shared).
var CRESTS = {};
function loadCrests(list){
  return Promise.all(list.flatMap(function(m){ return [m.home.logo, m.away.logo]; }).filter(Boolean).map(function(u){
    if (CRESTS[u]) return CRESTS[u].wait;
    var img = new Image(); CRESTS[u] = img;
    img.wait = new Promise(function(done){
      img.onload = function(){ img.ok = true; done(); }; img.onerror = function(){ done(); };
      setTimeout(done, 6000);
    });
    img.src = u;
    return img.wait;
  }));
}
function fit(c, text, max, size, weight){
  var s = size;
  do { c.font = weight + " " + s + "px " + PF; s -= 2; } while (c.measureText(text).width > max && s > 18);
}
function drawSchedule(list, day, page, pages, logo){
  var W = 1080, H = 1350, cv = document.createElement("canvas"); cv.width = W; cv.height = H;
  var c = cv.getContext("2d"), Y = "#FFD000";
  c.fillStyle = "#070708"; c.fillRect(0, 0, W, H);
  var g = c.createRadialGradient(W * 0.85, -60, 40, W * 0.85, -60, 900); g.addColorStop(0, "rgba(255,208,0,0.22)"); g.addColorStop(1, "rgba(255,208,0,0)");
  c.fillStyle = g; c.fillRect(0, 0, W, H);
  // Header
  if (logo) c.drawImage(logo, W - 64 - 120, 52, 120, 120);
  c.direction = "rtl"; c.textAlign = "right"; c.textBaseline = "alphabetic";
  c.fillStyle = "#fff"; fit(c, "مباريات اليوم", 700, 72, "900"); c.fillText(day === dayStr(0) ? "مباريات اليوم" : "مباريات " + arDate(day).split("،")[0], W - 64 - 140, 120);
  c.fillStyle = Y; c.font = "700 36px -apple-system, \"SF Arabic\", \"Geeza Pro\", system-ui, sans-serif"; c.fillText(arDate(day), W - 64 - 140, 172);
  if (pages > 1){ c.textAlign = "left"; c.fillStyle = "#9a9a9a"; c.font = "700 28px -apple-system, system-ui, sans-serif"; c.direction = "ltr"; c.fillText(page + " / " + pages, 64, 120); c.direction = "rtl"; }
  // Rows
  var rowH = 138, gap = 14, x0 = 48, w = W - 96;
  // The rows sit in the middle of the space between the title and the footer.
  var used = list.length * rowH + (list.length - 1) * gap, top = 230 + Math.max(0, (H - 140 - 30 - 230 - used) / 2);
  list.forEach(function(m, i){
    var y = top + i * (rowH + gap);
    roundRect(x0, c, y, w, rowH, 26); c.fillStyle = "#121214"; c.fill(); c.lineWidth = 2; c.strokeStyle = "rgba(255,208,0,0.28)"; c.stroke();
    var cx = W / 2;
    // Home on the right, away on the left (Arabic order).
    badge(c, x0 + w - 70, y + rowH / 2, 44, m.home);
    badge(c, x0 + 70, y + rowH / 2, 44, m.away);
    c.fillStyle = "#fff"; c.textBaseline = "middle";
    c.direction = "rtl"; c.textAlign = "right"; fit(c, m.home.ar, 250, 38, "800"); c.fillText(m.home.ar, x0 + w - 130, y + rowH / 2);
    c.textAlign = "left"; fit(c, m.away.ar, 250, 38, "800"); c.fillText(m.away.ar, x0 + 130, y + rowH / 2);
    // Middle: time (or score), competition, channel
    c.textAlign = "center"; c.direction = "rtl";
    var mid = m.state === "pre" ? arTime(m.time) : (m.home.score != null ? m.home.score + " - " + m.away.score : arTime(m.time));
    c.fillStyle = Y; c.font = "900 44px -apple-system, \"SF Arabic\", system-ui, sans-serif"; c.fillText(mid, cx, y + 44);
    c.fillStyle = "#b9b9b9"; fit(c, m.league_ar, 300, 24, "700"); c.fillText(m.league_ar, cx, y + 84);
    if (m.channels && m.channels.length){ c.fillStyle = "#fff"; fit(c, "📺 " + m.channels.join(" · "), 330, 24, "800"); c.fillText("📺 " + m.channels.join(" · "), cx, y + 116); }
  });
  // Footer
  var fy = H - 120;
  roundRect(48, c, fy, W - 96, 84, 24); c.fillStyle = Y; c.fill();
  c.fillStyle = "#171300"; c.textAlign = "center"; c.textBaseline = "middle"; c.direction = "rtl";
  c.font = "900 40px -apple-system, \"SF Arabic\", \"Geeza Pro\", system-ui, sans-serif"; c.fillText("RAJA TV  |  لن تفوتك مباراة  ⚽", W / 2, fy + 44);
  return cv;
}

// ------------------------------------------------------------ film and series requests
var REQ_STATUS = { "new": ["soon","جديد"], sent: ["","أُرسل للمورد"], available: ["ok","متوفر ✓"], rejected: ["off","مرفوض"] };

// The supplier's own request form, filled in. [photo]: the picture goes with it as a photo, not as a link.
function waForm(g, photo){
  var series = g.kind === "series";
  var lang = g.lang === "dubbed" ? "مدبلج" : g.lang === "subtitled" ? "مترجم" : "";
  return "نموذج طلب اضافة فيلم او مسلسل\n" +
    "ــــــــــــــــــــــــــــــــــــــــــ\n\n" +
    "1- اسم اشتراكك لدينا : " + (g.usernames[0] || "") + "\n" +
    "2- اسم الفيلم  : " + (series ? "" : g.title) + "\n" +
    "3- اسم المسلسل + عدد المواسم : " + (series ? g.title + (g.seasons ? " - المواسم: " + g.seasons : "") : "") + "\n\n" +
    "4- سنة الانتاج : " + (g.year || "") + "\n" +
    "5- مترجم أو مدبلج : " + lang + "\n" +
    "6-  صورة الفيلم او المسلسل : " + (photo ? "مرفقة" : (g.poster || "")) + "\n" +
    "ــــــــــــــــــــــــــــــــــــــــــ";
}
// Pictures fetched ahead, so the share sheet opens straight from the tap (iPhone needs that).
var POSTERS = {};
function posterFile(url){
  if (!url) return Promise.resolve(null);
  if (!POSTERS[url]) POSTERS[url] = fetch("/admin/api/poster?u=" + encodeURIComponent(url), { credentials: "same-origin" })
    .then(function(r){ if (!r.ok) throw new Error("poster"); return r.blob(); })
    .then(function(b){ var f = new File([b], "poster.jpg", { type: b.type || "image/jpeg" }); POSTERS[url].file = f; return f; })
    .catch(function(){ delete POSTERS[url]; return null; });
  return POSTERS[url];
}
function canSharePhotos(){
  try { return !!(navigator.share && navigator.canShare && navigator.canShare({ files: [new File(["x"], "x.jpg", { type: "image/jpeg" })] })); } catch (e) { return false; }
}
// Sends one request: as photo + form through the share sheet (choose WhatsApp), else as a WhatsApp link.
function sendRequest(srv, g){
  var p = g.poster && POSTERS[g.poster];
  var file = p && p.file;
  if (file && canSharePhotos()){
    var text = waForm(g, true);
    copy(text); // WhatsApp sometimes keeps only the photo: the form is ready to paste as its caption.
    navigator.share({ files: [file], text: text }).catch(function(){});
    return;
  }
  window.open("https://wa.me/" + (srv.whatsapp || "") + "?text=" + encodeURIComponent(waForm(g, false)), "_blank");
}

// Turning a request down: the customer sees why in the app.
var REASONS = [
  "اسم الفيلم أو المسلسل غير واضح، اكتبه بشكل أوضح",
  "الصورة خطأ، اختر الصورة الصحيحة",
  "غير متوفر عند المزوّد حاليًا",
  "موجود في التطبيق، ابحث عنه",
  "طلب مكرر"
];
function rejectRequest(g){
  sheet('<h2 style="margin-top:0">رفض «' + esc(g.title) + '»</h2><div class="small muted">اختر السبب، يوصل للعميل في التطبيق:</div>' +
    '<div class="stack" style="margin-top:10px">' + REASONS.map(function(r, i){ return '<button class="btn full" data-r="' + i + '">' + esc(r) + '</button>'; }).join("") +
    '<div><label>أو اكتب سبب ثاني</label><input name="reason" maxlength="200"></div>' +
    '<div class="row"><button class="btn red" id="go">رفض بهذا السبب</button><button class="btn" id="cancel">إلغاء</button></div></div>', function(sh, close){
      var input = sh.querySelector('input[name="reason"]');
      sh.querySelectorAll("button[data-r]").forEach(function(b){ b.onclick = function(){ input.value = REASONS[+b.dataset.r]; }; });
      sh.querySelector("#cancel").onclick = close;
      sh.querySelector("#go").onclick = function(){
        api("requests/status", "POST", { ids: g.ids, status: "rejected", reason: input.value.trim() })
          .then(function(){ close(); toast("انرفض، والعميل بيشوف السبب"); fillRequests(); load(); }).catch(function(e){ toast(e.message); });
      };
    });
}

function waMessage(server, groups){
  return groups.map(function(g){ return waForm(g, false); }).join("\n\n");
}

function viewRequests(main){
  main.innerHTML = hero("📩", "طلبات العملاء", "أفلام ومسلسلات طلبوها من التطبيق") +
    help("أرسل الطلب الجديد لمورد السيرفر بضغطة على واتساب. اللوحة تدوّر في مكتبة السيرفر كل 3 ساعات، ولما تلقى الطلب يصير «متوفر» ويوصل العميل تنبيه في التطبيق.") +
    '<div id="rq" class="stack">' + waiting("جاري التحميل…") + '</div><button class="btn full" id="chk" style="margin-top:14px">🔍 دوّر في مكتبات السيرفرات الحين</button>';
  document.getElementById("chk").onclick = function(){
    var b = this; b.disabled = true; b.textContent = "جاري البحث… (حتى دقيقة)";
    api("requests/check", "POST", {}).then(function(r){ toast(r.found ? "لقينا " + r.found + " طلب متوفر ✓" : "ما لقينا شي جديد في المكتبات"); fillRequests(); })
      .catch(function(e){ toast(e.message); }).then(function(){ b.disabled = false; b.textContent = "🔍 دوّر في مكتبات السيرفرات الحين"; });
  };
  fillRequests();
}

function fillRequests(){
  api("requests").then(function(r){
    var box = document.getElementById("rq");
    if (!box) return;
    if (!r.groups.length){ box.innerHTML = '<div class="card muted">ما فيه طلبات بعد. لما يطلب عميل فيلم أو مسلسل من التطبيق يطلع هنا.</div>'; return; }
    var all = {};
    r.groups.forEach(function(g){ (all[g.server_id] = all[g.server_id] || []).push(g); });
    var h = "";
    Object.keys(all).forEach(function(sid){
      var srv = S.data.servers.find(function(x){ return x.id === +sid; }) || { id: +sid, name: "سيرفر محذوف", whatsapp: "" };
      var groups = all[sid], fresh = groups.filter(function(g){ return g.status === "new"; });
      h += '<div class="card stack" data-sid="' + sid + '"><div class="row"><b style="flex:1">🖥️ ' + esc(srv.name) + '</b>' +
        (srv.whatsapp ? '<span class="small muted" dir="ltr">+' + esc(srv.whatsapp) + '</span>' : '<span class="chip off">بدون رقم مورد</span>') + '</div>';
      if (fresh.length > 1) h += '<button class="btn full" data-a="wa">📲 أرسل كل الجديد في رسالة وحدة (' + fresh.length + ')</button><div class="small dim">إرسال كل طلب لحاله يطلع صورته في واتساب.</div>';
      if (!srv.whatsapp) h += '<div class="small muted">أضف رقم واتساب المورد من تبويب السيرفرات ← تعديل، عشان تنفتح محادثته على طول.</div>';
      var item = function(g, i){
        var st = REQ_STATUS[g.status] || ["", g.status], open = g.status === "new" || g.status === "sent";
        var extra = [g.year, g.kind === "series" && g.seasons ? "المواسم " + g.seasons : "", g.lang === "dubbed" ? "مدبلج" : g.lang === "subtitled" ? "مترجم" : ""].filter(Boolean).join(" · ");
        return '<div class="cust" data-i="' + i + '" style="background:var(--s2);border-radius:16px;padding:12px"><div class="top">' +
          (g.poster ? '<img src="' + esc(g.poster) + '" alt="" style="width:52px;height:76px;object-fit:cover;border-radius:10px;flex:none">' : '<span class="av" style="background:' + (g.kind === "series" ? "#7A3FF2" : "#C24A05") + '">' + (g.kind === "series" ? "📺" : "🎬") + '</span>') +
          '<div class="nm">' + esc(g.title) + (extra ? '<span>' + esc(extra) + '</span>' : '') + '</div><span class="chip ' + st[0] + '">' + st[1] + '</span></div>' +
          '<div class="small muted">' + (g.ids.length > 1 ? '<b>طلبه ' + g.ids.length + ' عملاء</b> · ' : '') + esc(g.customers.slice(0, 5).join("، ")) + (g.customers.length > 5 ? "…" : "") + ' · ' + ago(g.created) + '</div>' +
          (g.found ? '<div class="small">موجود في السيرفر باسم: <b>' + esc(g.found) + '</b></div>' : '') +
          (g.status === "rejected" && g.reason ? '<div class="small">سبب الرفض: <b>' + esc(g.reason) + '</b></div>' : '') +
          '<div class="row">' + (open ? '<button class="btn sm acc" data-s="wa1" style="flex:1">📲 ' + (g.status === "sent" ? "أرسله مرة ثانية" : "أرسل للمورد") + '</button><button class="btn sm" data-s="available">صار متوفر</button>' : '<button class="btn sm" data-s="new" style="flex:1">رجّعه جديد</button>') +
          '<button class="btn sm" data-s="more" aria-label="خيارات الطلب">⋯</button></div></div>';
      };
      var live = [], done = [];
      groups.forEach(function(g, i){ (g.status === "new" || g.status === "sent" ? live : done).push(item(g, i)); });
      h += live.join("") + (done.length ? '<details class="fold"' + (live.length ? '' : ' open') + '><summary>المنتهية (' + done.length + ')</summary><div class="in stack">' + done.join("") + '</div></details>' : '') + '</div>';
      all[sid].srv = srv;
    });
    box.innerHTML = h;
    if (canSharePhotos()) r.groups.forEach(function(g){ if (g.status === "new" || g.status === "sent") posterFile(g.poster); });
    box.querySelectorAll(".card[data-sid]").forEach(function(card){
      var groups = all[card.dataset.sid], srv = groups.srv;
      var wa = card.querySelector('[data-a="wa"]');
      if (wa) wa.onclick = function(){
        var fresh = groups.filter(function(g){ return g.status === "new"; });
        window.open("https://wa.me/" + (srv.whatsapp || "") + "?text=" + encodeURIComponent(waMessage(srv, fresh)), "_blank");
        var ids = [].concat.apply([], fresh.map(function(g){ return g.ids; }));
        api("requests/status", "POST", { ids: ids, status: "sent" }).then(function(){ toast("انحطت «أُرسل للمورد»"); fillRequests(); load(); }).catch(function(e){ toast(e.message); });
      };
      card.querySelectorAll(".cust button[data-s]").forEach(function(b){
        b.onclick = function(){
          var g = groups[+b.closest(".cust").dataset.i], st = b.dataset.s;
          if (st === "more"){ menuSheet(g.title, [g.status === "new" ? ["sent", "✅", "تم الإرسال", "أرسلته للمورد بنفسك"] : null, g.status === "new" || g.status === "sent" ? ["rejected", "🚫", "رفض", "العميل يشوف السبب في التطبيق"] : null, ["delete", "🗑️", "حذف الطلب"]], function(a){ act(g, a); }); return; }
          act(g, st);
        };
      });
      var act = function(g, st){
          if (st === "wa1"){
            sendRequest(srv, g);
            if (g.status === "new") api("requests/status", "POST", { ids: g.ids, status: "sent" }).then(function(){ fillRequests(); load(); }).catch(function(e){ toast(e.message); });
            return;
          }
          if (st === "rejected"){ rejectRequest(g); return; }
          if (st === "delete" && !confirm("حذف طلب «" + g.title + "»؟")) return;
          api("requests/status", "POST", { ids: g.ids, status: st }).then(function(){ fillRequests(); load(); }).catch(function(e){ toast(e.message); });
      };
    });
  }).catch(function(e){ var b = document.getElementById("rq"); if (b) b.innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
}

// ------------------------------------------------------------ customers
function viewCustomers(main){
  var n = { "": S.data.customers.length, ok: 0, soon: 0, off: 0 };
  S.data.customers.forEach(function(c){ n[statusOf(c).k]++; });
  var kinds = [["", "الكل", "#2F6BFF", ""], ["ok", "فعّال", "#0B8A50", ""], ["soon", "ينتهي قريباً", "#FFB340", "#2A1700"], ["off", "منتهي أو موقوف", "#C62F48", ""]];
  main.innerHTML =
    '<div class="row" style="flex-wrap:nowrap;margin-bottom:12px"><input id="q" type="search" placeholder="ابحث بالاسم أو المستخدم" value="' + esc(S.q) + '" style="flex:1"><button class="btn acc" data-go="add" style="white-space:nowrap">➕ جديد</button></div>' +
    '<div class="pills" id="fst">' + kinds.map(function(k){ return '<button class="pill' + (S.status === k[0] ? " on" : "") + '" data-f="' + k[0] + '" style="--k:' + k[2] + (k[3] ? ";--ki:" + k[3] : "") + '">' + k[1] + '<b>' + n[k[0]] + '</b></button>'; }).join("") + '</div>' +
    (S.data.servers.length > 1 ? '<select id="fs" aria-label="السيرفر"><option value="">كل السيرفرات</option>' + S.data.servers.map(function(s){
      return '<option value="' + s.id + '"' + (String(s.id) === S.server ? " selected" : "") + '>' + esc(s.name) + ' (' + s.count + ')</option>'; }).join("") + '</select>' : '') +
    '<div id="list" class="stack" style="margin-top:14px"></div>';
  wireGo(main);
  var q = document.getElementById("q"), fs = document.getElementById("fs");
  q.oninput = function(){ S.q = q.value; drawList(); };
  if (fs) fs.onchange = function(){ S.server = fs.value; drawList(); }; else S.server = "";
  main.querySelectorAll("#fst button").forEach(function(b){ b.onclick = function(){ S.status = b.dataset.f; main.querySelectorAll("#fst button").forEach(function(x){ x.classList.toggle("on", x === b); }); drawList(); }; });
  drawList();
}
// A short menu from the foot of the screen: [key, emoji, name, note].
function menuSheet(title, items, done){
  sheet('<h2>' + esc(title) + '</h2><div class="lst">' + items.filter(Boolean).map(function(m){ return '<button class="li" data-m="' + m[0] + '"' + (/^del/.test(m[0]) ? ' style="color:var(--red)"' : '') + '><i>' + m[1] + '</i><div>' + m[2] + (m[3] ? '<small>' + m[3] + '</small>' : '') + '</div></button>'; }).join("") + '</div><button class="btn full" id="mx" style="margin-top:12px">إغلاق</button>', function(sh, close){
    sh.querySelector("#mx").onclick = close;
    sh.querySelectorAll("[data-m]").forEach(function(b){ b.onclick = function(){ close(); done(b.dataset.m); }; });
  });
}

// ------------------------------------------------------------ period, devices, connection quality
var QUALITY = { good: ["ok","ممتاز"], ok: ["soon","جيد"], poor: ["off","ضعيف"] };
function devicesOf(c){ return (S.data.devices || []).filter(function(d){ return d.customer_id === c.id; }); }
function daysLeft(c){ var e = expOf(c); return e ? Math.round((new Date(e) - new Date(S.data.today)) / 86400000) : null; }
/** The customer's connection: the worst quality among devices that watched in the last day. */
function qualityOf(c){
  var rank = { poor: 0, ok: 1, good: 2 }, worst = null;
  devicesOf(c).forEach(function(d){
    if (!d.quality || Date.now() - d.last_seen > 86400000) return;
    if (worst === null || rank[d.quality] < rank[worst]) worst = d.quality;
  });
  return worst;
}
function lineInfoHtml(c){
  var bits = [], devs = devicesOf(c), q = qualityOf(c), link = linkedOf(c);
  if (c.max_cons != null) bits.push('<span class="chip">📱 ' + (c.active_cons != null ? c.active_cons : "?") + ' شغّال من ' + c.max_cons + '</span>');
  if (devs.length) bits.push('<span class="chip">' + devs.length + ' جهاز بالتطبيق</span>');
  if (c.max_cons != null && devs.filter(function(d){ return Date.now() - d.last_seen < 15 * 60000; }).length > c.max_cons) bits.push('<span class="chip off">⚠ أجهزة أكثر من المسموح</span>');
  if (c.trial) bits.push('<span class="chip soon">تجريبي</span>');
  if (q) bits.push('<span class="chip ' + QUALITY[q][0] + '">📶 الاتصال ' + QUALITY[q][1] + '</span>');
  if (link) bits.push('<span class="chip">🔗 مربوط بـ ' + esc(link.name || link.username) + ' · ' + esc(serverName(link.server_id)) + '</span>');
  if (c.ref_code) bits.push('<span class="chip">🎁 <code>' + esc(c.ref_code) + '</code></span>');
  if (c.balance) bits.push('<span class="chip ok">رصيد ' + c.balance + ' ريال</span>');
  bits.push('<span class="chip">🕘 ' + ago(c.last_login) + '</span>');
  return '<div class="row" style="gap:6px">' + bits.join("") + '</div>';
}
function devicesSheet(c){
  var draw = function(sh){
    var devs = devicesOf(c);
    sh.querySelector("#dv").innerHTML = (c.max_cons != null ? '<div class="small">المسموح من السيرفر: <b>' + c.max_cons + '</b> جهاز · شغّال الحين: <b>' + (c.active_cons != null ? c.active_cons : "?") + '</b></div>' : '') +
      (devs.length ? devs.map(function(d){
        var q = QUALITY[d.quality];
        var perHour = d.minutes > 0.5 ? Math.round((d.stalls || 0) / d.minutes * 60 * 10) / 10 : null;
        var facts = [d.watching ? "يشاهد: " + esc(d.watching) : "", d.height ? d.height + "p" : "",
          d.kbps ? "سرعة تقريبية " + (Math.round(d.kbps / 100) / 10) + " ميقا" : "",
          d.buffer_s != null ? "مخزون " + Math.round(d.buffer_s) + " ث" : "",
          perHour != null ? "توقف " + perHour + " مرة/ساعة" : "", d.app ? "نسخة " + esc(d.app) : ""].filter(Boolean);
        return '<div class="card stack"><div class="row"><b style="flex:1">📺 ' + esc(d.model || "جهاز") + '</b>' +
          (q ? '<span class="chip ' + q[0] + '">' + q[1] + '</span>' : '<span class="chip">ما شاهد بعد</span>') + '</div>' +
          '<div class="small muted">آخر ظهور ' + ago(d.last_seen) + '</div>' +
          (facts.length ? '<div class="small">' + facts.join(" · ") + '</div>' : '') + '</div>';
      }).join("") : '<div class="muted small">ما دخل التطبيق من أي جهاز بعد (يظهر بعد تحديث 1.0.45).</div>');
  };
  sheet('<h2 style="margin-top:0">أجهزة ' + esc(c.name || c.username) + '</h2><div class="small muted">الجودة من آخر مشاهدة: كم مرة وقف البث، وكم كان مخزّن قدّام. «ضعيف» غالبًا نت العميل أو جهازه، أو جهاز ثاني يشاركه الخط.</div>' +
    '<div class="stack" id="dv" style="margin-top:10px"></div><button class="btn full" id="close" style="margin-top:12px">إغلاق</button>', function(sh, close){
      sh.querySelector("#close").onclick = close;
      draw(sh);
      // Fresh device count from the server.
      api("customers/" + c.id + "/check", "POST", {}).then(function(j){ Object.assign(c, j.customer); draw(sh); drawList(); }).catch(function(){});
    });
}

// A customer's second line (often on another server): its channels give the commentary in the app.
function linkedOf(c){ return c.link_id ? S.data.customers.find(function(x){ return x.id === c.link_id; }) : null; }
function linkSheet(c){
  var cur = linkedOf(c);
  sheet('<h2 style="margin-top:0">🔗 ربط ' + esc(c.name || c.username) + ' بخط ثاني</h2>' +
    '<div class="small muted">إذا العميل عنده خط ثاني (مثلاً بي إن على سيرفر، وسكاي على سيرفر ثاني)، اربطهم هنا. في التطبيق يقدر ياخذ الصورة من قناة والتعليق من قناة في الخط الثاني، وكل خط يستخدم اتصال واحد بس.</div>' +
    (cur ? '<div class="ok" style="margin-top:10px">مربوط الحين بـ <b>' + esc(cur.name || cur.username) + '</b> (' + esc(serverName(cur.server_id)) + ')</div>' : '') +
    '<div style="margin-top:10px"><label>ابحث عن الخط الثاني (اسم أو يوزر)</label><input id="lq" autocapitalize="off"></div>' +
    '<div class="stack" id="lr" style="margin-top:8px;max-height:45vh;overflow:auto"></div>' +
    '<div class="row" style="margin-top:12px">' + (cur ? '<button class="btn red" id="unlink">فك الربط</button>' : '') + '<button class="btn" id="cancel">إغلاق</button></div>', function(sh, close){
      var draw = function(){
        var q = sh.querySelector("#lq").value.trim().toLowerCase();
        var rows = S.data.customers.filter(function(x){
          return x.id !== c.id && (!q || (x.username + " " + x.name).toLowerCase().indexOf(q) >= 0);
        }).sort(function(a, b){ return (a.server_id === c.server_id) - (b.server_id === c.server_id); }).slice(0, 30);
        sh.querySelector("#lr").innerHTML = rows.map(function(x){
          return '<button class="btn full" data-id="' + x.id + '" style="text-align:start">' + esc(x.name || x.username) +
            ' <span class="small muted">· ' + esc(x.username) + ' · 🖥️ ' + esc(serverName(x.server_id)) + '</span></button>';
        }).join("") || '<div class="small muted">ما فيه نتائج.</div>';
        sh.querySelectorAll("#lr button").forEach(function(b){
          b.onclick = function(){
            api("customers/" + c.id + "/link", "POST", { other_id: +b.dataset.id }).then(function(){ close(); toast("انربط الخطين 🔗"); return load(); }).catch(function(e){ toast(e.message); });
          };
        });
      };
      sh.querySelector("#lq").oninput = draw;
      sh.querySelector("#cancel").onclick = close;
      var u = sh.querySelector("#unlink");
      if (u) u.onclick = function(){ api("customers/" + c.id + "/link", "POST", { other_id: null }).then(function(){ close(); toast("انفك الربط"); return load(); }).catch(function(e){ toast(e.message); }); };
      draw();
    });
}

function drawList(){
  var list = document.getElementById("list"), q = S.q.trim().toLowerCase();
  var rows = S.data.customers.filter(function(c){
    if (S.server && String(c.server_id) !== S.server) return false;
    if (S.status && statusOf(c).k !== S.status) return false;
    if (q && (c.username + " " + c.name + " " + c.note).toLowerCase().indexOf(q) < 0) return false;
    return true;
  });
  if (!S.data.servers.length){
    list.innerHTML = '<div class="card muted">ابدأ بإضافة روابط سيرفراتك من تبويب «السيرفرات». بعدها أي عميل يدخل في التطبيق باليوزر والرمز ينضاف هنا تلقائياً.</div>'; return;
  }
  if (!rows.length){ list.innerHTML = '<div class="card muted">' + (S.data.customers.length ? 'ما فيه عملاء بهذا البحث.' : 'ما دخل أي عميل بعد. أي خط تسويه في لوحة الريسيلر، يدخل فيه العميل باليوزر والرمز وينضاف هنا تلقائياً.') + '</div>'; return; }
  var shown = rows.slice(0, 300);
  list.innerHTML = '<div class="small dim">' + rows.length + ' عميل</div>' + shown.map(function(c){
    var st = statusOf(c), e = expOf(c), left = daysLeft(c), who = c.name || c.username;
    return '<div class="card cust k-' + st.k + '" data-id="' + c.id + '"><div class="top"><div class="av">' + esc(who.trim().charAt(0).toUpperCase()) + '</div><div class="nm">' + esc(who) + '<span>' + esc(serverName(c.server_id)) + ' · <bdi>' + esc(c.username) + '</bdi></span></div>' +
      '<span class="chip ' + st.k + '">' + (st.k === "soon" ? "ينتهي قريباً" : st.t) + '</span></div>' +
      '<div class="left"><span>' + (e ? "ينتهي " + esc(e) : c.server_exp === "never" ? "اشتراك بدون انتهاء" : "بدون تاريخ انتهاء") + '</span>' + (left === null ? '' : '<b>' + (left > 0 ? "باقي " + left + " يوم" : left === 0 ? "ينتهي اليوم" : "انتهى قبل " + (-left) + " يوم") + '</b>') + '</div>' +
      lineInfoHtml(c) + (c.note ? '<div class="small muted">📝 ' + esc(c.note) + '</div>' : '') +
      '<div class="acts"><button class="btn sm acc" data-a="copy">📋 نسخ البيانات</button><button class="btn sm" data-a="msg">إرسال</button><button class="btn sm" data-a="more" aria-label="خيارات العميل">⋯</button></div></div>';
  }).join("") + (rows.length > shown.length ? '<div class="small muted">يظهر أول 300 من ' + rows.length + '. استخدم البحث.</div>' : '');
  list.querySelectorAll(".cust button").forEach(function(b){
    b.onclick = function(){ var id = +b.closest(".cust").dataset.id; customerAction(S.data.customers.find(function(x){ return x.id === id; }), b.dataset.a, b); };
  });
}
function customerAction(c, a, b){
  var id = c.id;
  if (a === "more") menuSheet(c.name || c.username, [["edit", "✏️", "تعديل", "الاسم وكلمة المرور والانتهاء"], ["dev", "📱", "الأجهزة", "جودة الاتصال وآخر ظهور"], ["link", "🔗", "ربط بخط ثاني", "الصورة من خط والتعليق من خط"],
    ["toggle", c.enabled ? "⏸️" : "▶️", c.enabled ? "إيقاف الاشتراك" : "تفعيل الاشتراك"], ["del", "🗑️", "حذف العميل"]], function(k){ customerAction(c, k); });
  if (a === "edit") customerSheet(c);
  if (a === "dev") devicesSheet(c);
  if (a === "link") linkSheet(c);
  if (a === "msg") sendToCustomer(c);
  if (a === "copy") copyCustomer(c, b);
  if (a === "toggle") api("customers/" + id, "PUT", Object.assign({}, c, { enabled: !c.enabled })).then(function(){ toast(c.enabled ? "تم الإيقاف" : "تم التفعيل"); return load(); }).catch(function(e){ toast(e.message); });
  if (a === "del" && confirm("حذف " + (c.name || c.username) + "؟\n\nلو دخل التطبيق مرة ثانية ينضاف من جديد. لمنعه استخدم «إيقاف» بدل الحذف.")) api("customers/" + id, "DELETE", {}).then(function(){ toast("تم الحذف"); return load(); }).catch(function(e){ toast(e.message); });
}

/** The referral rewards: the waiting ones with their two choices, then the last given. */
function refList(){
  var R = S.data.referrals || [];
  if (!R.length) return '<div class="small muted">ما فيه إحالات للحين.</div>';
  var nm = function(n, u){ return esc(n || u || "محذوف"); };
  return R.map(function(r){
    var head = '<b>' + nm(r.referrer_name, r.referrer) + '</b> جاب <b>' + nm(r.invited_name, r.invited) + '</b>';
    if (r.status !== "pending") return '<div class="small dim">' + head + ' · ' + (r.status === "days" ? "انعطى " + r.days + " يوم" : r.status === "credit" ? "انعطى " + r.amount + " ريال رصيد" : "ملغاة") + '</div>';
    return '<div class="card stack"><div>' + head + '</div><div class="row" style="gap:8px;flex-wrap:wrap">' +
      '<button class="btn acc" data-r="' + r.id + '" data-as="days"' + (r.days ? '' : ' disabled') + '>🗓️ ' + r.days + ' يوم مجاناً</button>' +
      '<button class="btn acc" data-r="' + r.id + '" data-as="credit"' + (r.amount ? '' : ' disabled') + '>💰 ' + r.amount + ' ريال رصيد</button>' +
      '<button class="btn red" data-r="' + r.id + '" data-as="reject">إلغاء</button></div></div>';
  }).join("");
}
function customerMessage(c){
  var code = S.data.downloader_code;
  return (c.name ? "أهلاً " + c.name + "\n\n" : "") +
    "📺 بيانات اشتراكك في RAJA TV\n" +
    "اسم المستخدم: " + c.username + "\n" +
    "كلمة المرور: " + c.password + "\n" +
    "ينتهي الاشتراك: " + expText(c) + "\n\n" +
    "طريقة التثبيت على التلفزيون:\n" +
    "1- ثبّت تطبيق Downloader من متجر التلفزيون\n" +
    (code ? "2- افتحه واكتب الكود: " + code + "\n" : "2- افتحه واكتب هذا الرابط:\n" + S.data.download + "\n") +
    "3- ثبّت RAJA TV، وادخل باسم المستخدم وكلمة المرور" +
    (c.ref_code ? "\n\n🎁 كود الإحالة حقك: " + c.ref_code + "\nأي أحد يشترك بكودك، تاخذ " + (S.data.ref_pct || 25) + "% من اشتراكه: أيام مجانية أو رصيد يخصم من تجديدك." +
      (c.balance ? "\nرصيدك الحالي: " + c.balance + " ريال" : "") : "");
}
/** Asks the server for the line's expiry date first (a few seconds at most), then the message. */
function freshMessage(c){
  return api("customers/" + c.id + "/check", "POST", {}).then(function(j){
    Object.assign(c, j.customer);
    return customerMessage(c);
  }).catch(function(){ return customerMessage(c); });
}
function copyCustomer(c, btn){
  btn.disabled = true;
  var done = function(){ btn.disabled = false; drawList(); };
  // Safari copies only during the tap: the text is handed over as a promise.
  if (window.ClipboardItem && navigator.clipboard && navigator.clipboard.write){
    var blob = freshMessage(c).then(function(t){ return new Blob([t], { type: "text/plain" }); });
    navigator.clipboard.write([new ClipboardItem({ "text/plain": blob })])
      .then(function(){ toast("تم نسخ بيانات العميل"); })
      .catch(function(){ return freshMessage(c).then(copy); })
      .then(done);
    return;
  }
  freshMessage(c).then(copy).then(done);
}
function customerPlaylist(c){
  var srv=S.data.servers.find(function(x){return String(x.id)===String(c.server_id);});
  if(!srv || !c.username || !c.password)return null;
  try{
    var host=new URL(srv.url);
    if(!["https:","http:"].includes(host.protocol)||host.username||host.password)return null;
    host.search="";host.hash="";
    var base=host.href.replace(/\/+$/,""), url=new URL(base+"/get.php");
    url.search=new URLSearchParams({username:c.username,password:c.password,type:"m3u_plus",output:"m3u8"}).toString();
    return {host:base,url:url.href};
  }catch(e){return null;}
}
function sendToCustomer(c){
  var source=customerPlaylist(c);
  sheet('<h2>إرسال بيانات العميل</h2><div class="stack"><label>هوست الاشتراك<input data-host readonly dir="ltr"></label>'+
    '<label>رابط قائمة القنوات (M3U / HLS)<input data-url readonly dir="ltr"></label><div data-info class="small muted"></div>'+
    '<button class="btn" data-copy>نسخ رابط القائمة</button><label><input type="checkbox" data-include> تضمين الهوست ورابط القائمة في رسالة العميل</label>'+
    '<div class="row"><button class="btn acc" data-send disabled>إرسال البيانات</button><button class="btn" data-close>إغلاق</button></div></div>',function(box,close){
    var include=box.querySelector("[data-include]"), copyLink=box.querySelector("[data-copy]"), send=box.querySelector("[data-send]");
    box.querySelector("[data-host]").value=source?source.host:"";
    box.querySelector("[data-url]").value=source?source.url:"";
    box.querySelector("[data-info]").textContent=source?"الرابط يحتوي على بيانات العميل. التشغيل يعتمد على دعم المزوّد لـ HLS.":"تحقق من هوست السيرفر وبيانات العميل.";
    include.disabled=copyLink.disabled=!source;
    copyLink.onclick=function(){copy(source.url);};
    box.querySelector("[data-close]").onclick=close;
    freshMessage(c).then(function(message){
      send.disabled=false;
      send.onclick=function(){
        var text=message;
        if(include.checked && source)text+="\n\nهوست الاشتراك: "+source.host+"\nرابط قائمة القنوات:\n"+source.url;
        if(navigator.share)navigator.share({text:text}).catch(function(e){if(e.name!=="AbortError")copy(text);});
        else copy(text);
      };
    });
  });
}
function copy(text){
  (navigator.clipboard ? navigator.clipboard.writeText(text) : Promise.reject()).then(function(){ toast("تم النسخ"); }).catch(function(){
    var t = document.createElement("textarea"); t.value = text; document.body.appendChild(t); t.select();
    try { document.execCommand("copy"); toast("تم النسخ"); } catch (e) { toast("ما قدرت أنسخ"); } t.remove();
  });
}

function serverOptions(selected, withEmpty){
  return (withEmpty ? '<option value="">' + withEmpty + '</option>' : '') + S.data.servers.map(function(s){
    return '<option value="' + s.id + '"' + (s.id === selected ? " selected" : "") + '>' + esc(s.name) + ' — ' + esc(s.url) + '</option>'; }).join("");
}

function customerForm(c){
  c = c || { enabled: 1 };
  return '<div class="stack">' +
    '<div><label>السيرفر</label><select name="server_id">' + serverOptions(c.server_id, S.data.servers.length ? "" : "أضف سيرفر أولاً") + '</select></div>' +
    '<div class="grid2"><div><label>اسم المستخدم (نفس الخط في السيرفر)</label><input name="username" dir="ltr" autocapitalize="off" autocorrect="off" spellcheck="false" value="' + esc(c.username) + '"></div>' +
    '<div><label>كلمة المرور</label><input name="password" dir="ltr" autocapitalize="off" autocorrect="off" spellcheck="false" value="' + esc(c.password) + '"></div></div>' +
    '<div class="grid2"><div><label>اسم العميل (اختياري)</label><input name="name" value="' + esc(c.name) + '"></div>' +
    '<div><label>ينتهي في (اختياري)</label><input name="expires" type="date" dir="ltr" value="' + esc(c.expires) + '"></div></div>' +
    '<div><label>ملاحظة (اختياري)</label><input name="note" value="' + esc(c.note) + '"></div>' +
    (c.id ? '' : '<div class="grid2"><div><label>🎁 كود الإحالة (اختياري)</label><input name="ref" dir="ltr" autocapitalize="characters" autocorrect="off" spellcheck="false" placeholder="مثال: K7M2QX"></div>' +
      '<div><label>كم دفع (ريال، اختياري)</label><input name="paid" type="number" inputmode="numeric" min="0" dir="ltr"></div></div>') +
    '<label class="toggle"><input type="checkbox" name="enabled"' + (c.enabled ? " checked" : "") + '> الاشتراك فعّال</label></div>';
}
function readForm(root){
  var o = {};
  root.querySelectorAll("[name]").forEach(function(i){ o[i.name] = i.type === "checkbox" ? i.checked : i.value; });
  if (o.server_id) o.server_id = +o.server_id;
  return o;
}

function sheet(html, onReady){
  var bg = el('<div class="sheet-bg"><div class="sheet">' + html + '</div></div>');
  bg.onclick = function(e){ if (e.target === bg) bg.remove(); };
  document.body.appendChild(bg);
  onReady(bg.querySelector(".sheet"), function(){ bg.remove(); });
}

function customerSheet(c){
  sheet('<h2 style="margin-top:0">تعديل العميل</h2>' + customerForm(c) + '<div id="e" style="margin-top:10px"></div>' +
    '<div class="row" style="margin-top:14px"><button class="btn acc" id="save">حفظ</button><button class="btn" id="cancel">إلغاء</button></div>',
    function(s, close){
      s.querySelector("#cancel").onclick = close;
      s.querySelector("#save").onclick = function(){
        api("customers/" + c.id, "PUT", readForm(s)).then(function(){ close(); toast("تم الحفظ"); return load(); })
          .catch(function(e){ s.querySelector("#e").innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
      };
    });
}

// ------------------------------------------------------------ add
function viewAdd(main){
  var many = S.many ? 1 : 0;
  main.innerHTML = hero("➕", "عميل جديد", "واحد، أو مجموعة دفعة وحدة") +
    '<div class="seg" id="am"><button data-m="0" class="' + (many ? "" : "on") + '">عميل واحد</button><button data-m="1" class="' + (many ? "on" : "") + '">إضافة جماعية</button></div>' +
    '<div class="card" id="one"' + (many ? ' hidden' : '') + '>' + customerForm(null) + '<div id="oe" style="margin-top:10px"></div><button class="btn acc full" id="ogo" style="margin-top:12px">إضافة العميل</button></div>' +
    '<div class="card stack" id="lot"' + (many ? '' : ' hidden') + '>' +
    '<div class="small muted">سطر لكل عميل. الصق رابط الخط كامل (get.php أو m3u فيه username و password) وينضاف السيرفر تلقائياً، ' +
    'أو اكتب <code dir="ltr">user pass</code> واختر السيرفر تحت. تقدر تكتب اسم العميل بعدها في نفس السطر.</div>' +
    '<textarea id="bulk" dir="ltr" placeholder="http://server.com:8080/get.php?username=ali&amp;password=123&amp;type=m3u_plus Ali&#10;ahmed 4567 Ahmed"></textarea>' +
    '<div class="grid2"><div><label>السيرفر للأسطر اللي بدون رابط</label><select id="bs">' + serverOptions(null, "— بدون —") + '</select></div>' +
    '<div><label>ينتهي في (اختياري، للكل)</label><input id="bx" type="date" dir="ltr"></div></div>' +
    '<div id="br"></div><button class="btn acc full" id="bgo">إضافة الكل</button></div>';
  main.querySelectorAll("#am button").forEach(function(b){ b.onclick = function(){ S.many = b.dataset.m === "1"; document.getElementById("one").hidden = S.many; document.getElementById("lot").hidden = !S.many; main.querySelectorAll("#am button").forEach(function(x){ x.classList.toggle("on", x === b); }); }; });
  document.getElementById("bgo").onclick = function(){
    var b = this, r = document.getElementById("br");
    b.disabled = true;
    api("import", "POST", { text: document.getElementById("bulk").value, server_id: +document.getElementById("bs").value || null, expires: document.getElementById("bx").value })
      .then(function(j){
        var html = '<div class="ok">انضاف ' + j.added + ' عميل جديد، وتحدّث ' + j.updated + (j.newServers ? '، وانضاف ' + j.newServers + ' سيرفر جديد' : '') + '.</div>';
        if (j.errorCount) html += '<div class="err" style="margin-top:8px">' + j.errorCount + ' سطر ما انضاف:<br>' + j.errors.map(function(x){ return '<code dir="ltr">' + esc(x.line.slice(0,60)) + '</code> — ' + esc(x.reason); }).join("<br>") + '</div>';
        r.innerHTML = html;
        if (!j.errorCount) document.getElementById("bulk").value = "";
        return api("data").then(function(d){
          S.data = d;
          document.getElementById("hc").textContent = counts();
          var bs = document.getElementById("bs"), keep = +bs.value || null;
          bs.innerHTML = serverOptions(keep, "— بدون —");
          var os = document.querySelector("#one select[name=server_id]"), keep2 = +os.value || null;
          os.innerHTML = serverOptions(keep2, S.data.servers.length ? "" : "أضف سيرفر أولاً");
        });
      }).catch(function(e){ r.innerHTML = '<div class="err">' + esc(e.message) + '</div>'; }).then(function(){ b.disabled = false; });
  };
  document.getElementById("ogo").onclick = function(){
    var one = document.getElementById("one"), c = readForm(one);
    api("customers", "POST", c).then(function(j){
      toast("انضاف العميل");
      return load().then(function(){ S.q = j.customer.username; S.status = S.server = ""; go("customers"); });
    }).catch(function(e){ document.getElementById("oe").innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
  };
}

// ------------------------------------------------------------ servers
function viewServers(main){
  main.innerHTML = hero("🖥️", "السيرفرات", S.data.servers.length + " سيرفر، وعملاؤهم") + help('أضف رابط كل سيرفر عندك (مثل http://server.com:8080). العميل الجديد يكتب اليوزر والرمز فقط، والتطبيق يجرّبها على هذه السيرفرات ويضيفه هنا تلقائياً. ولو المزوّد غيّر الرابط، عدّله هنا مرة وحدة.') +
    '<div class="stack">' + (S.data.servers.length ? S.data.servers.map(function(s){
      return '<div class="card" data-id="' + s.id + '"><div class="top row"><b style="flex:1">' + esc(s.name) + '</b><span class="chip">' + s.count + ' عميل</span></div>' +
        '<div class="kv" style="margin:6px 0 10px"><code>' + esc(s.url) + '</code></div>' +
        (s.whatsapp ? '<div class="small muted" style="margin-bottom:8px">📲 المورد: <span dir="ltr">+' + esc(s.whatsapp) + '</span></div>' : '') +
        '<div class="row"><button class="btn sm" data-a="edit">تعديل</button><button class="btn sm" data-a="list">عرض العملاء</button>' +
        '<button class="btn sm red" data-a="del">حذف</button></div></div>'; }).join("") : '<div class="card muted">ما فيه سيرفرات بعد.</div>') +
    '</div><h2>سيرفر جديد</h2><div class="card stack" id="ns"><div><label>الاسم (مثل: سيرفر اكس)</label><input name="name"></div>' +
    '<div><label>رابط السيرفر</label><input name="url" dir="ltr" placeholder="http://server.com:8080" autocapitalize="off" autocorrect="off"></div>' +
    '<div><label>واتساب المورد (اختياري، لإرسال طلبات العملاء)</label><input name="whatsapp" dir="ltr" inputmode="tel" placeholder="0551234567"></div>' +
    '<div id="se"></div><button class="btn acc full" id="sgo">إضافة السيرفر</button></div>';
  main.querySelectorAll(".card[data-id] button").forEach(function(b){
    b.onclick = function(){
      var id = +b.closest(".card").dataset.id, s = S.data.servers.find(function(x){ return x.id === id; });
      if (b.dataset.a === "list"){ S.server = String(id); S.q = S.status = ""; go("customers"); }
      if (b.dataset.a === "del" && confirm("حذف " + s.name + "؟")) api("servers/" + id, "DELETE", {}).then(function(){ toast("تم الحذف"); return load(); }).catch(function(e){ toast(e.message); });
      if (b.dataset.a === "edit") sheet('<h2 style="margin-top:0">تعديل السيرفر</h2><div class="stack"><div><label>الاسم</label><input name="name" value="' + esc(s.name) + '"></div>' +
        '<div><label>الرابط</label><input name="url" dir="ltr" value="' + esc(s.url) + '"></div>' +
        '<div><label>واتساب المورد</label><input name="whatsapp" dir="ltr" inputmode="tel" value="' + esc(s.whatsapp || "") + '" placeholder="0551234567"></div><div class="small muted">تغيير الرابط ينقل ' + s.count + ' عميل للرابط الجديد.</div><div id="e"></div>' +
        '<div class="row"><button class="btn acc" id="save">حفظ</button><button class="btn" id="cancel">إلغاء</button></div></div>', function(sh, close){
          sh.querySelector("#cancel").onclick = close;
          sh.querySelector("#save").onclick = function(){
            api("servers/" + id, "PUT", readForm(sh)).then(function(){ close(); toast("تم الحفظ"); return load(); })
              .catch(function(e){ sh.querySelector("#e").innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
          };
        });
    };
  });
  document.getElementById("sgo").onclick = function(){
    api("servers", "POST", readForm(document.getElementById("ns"))).then(function(){ toast("انضاف السيرفر"); return load(); })
      .catch(function(e){ document.getElementById("se").innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
  };
}

// ------------------------------------------------------------ settings
// «المزيد»: the servers and every setting as a list.
function viewMore(main){
  var refs = (S.data.referrals || []).filter(function(r){ return r.status === "pending"; }).length, cr = (S.data.crashes || []).length;
  var li = function(to, e, t, sub, k, n){ return '<button class="li" data-go="' + to + '"><i style="--k:' + k + '">' + e + '</i><div>' + t + (sub ? '<small>' + sub + '</small>' : '') + '</div>' + (n ? '<span class="n">' + n + '</span>' : '') + '</button>'; };
  var se = function(k, n){ return li("settings/" + k, SECS[k][0], SECS[k][1], SECS[k][2], SECS[k][3], n); };
  main.innerHTML = '<h2 style="margin-top:4px">الشغل</h2><div class="lst">' + li("servers", "🖥️", "السيرفرات", S.data.servers.length + " سيرفر", "#2F6BFF") + se("prices") + se("ref", refs) + li("unknown", "❓", "أعمال بدون دولة", "حدد دولة المسلسلات العربية الجديدة", "#7A3FF2") + '</div>' +
    '<h2>التطبيق</h2><div class="lst">' + se("dl") + se("rel") + se("crash", cr) + '<a class="li" href="/admin/four"><i style="--k:#0B8A50">🏟️</i><div>ملعب الأربعة<small>القنوات الأربع والمعاينة</small></div></a><a class="li" href="/admin/safe"><i style="--k:#0B8A50">🛡</i><div>مشاهدة نقية<small>مراجعة توقيت المشاهد</small></div></a><a class="li" href="/admin/safe-preview"><i style="--k:#B58D45">▶</i><div>معاينة مشاهدة نقية<small>اختبار التخطي قبل الاعتماد</small></div></a></div>' +
    '<h2>اللوحة</h2><div class="lst">' + se("mv") + se("pf") + '</div><button class="btn red full" id="out" style="margin-top:16px">تسجيل الخروج</button>';
  wireGo(main);
  document.getElementById("out").onclick = function(){ api("logout", "POST", {}).then(start).catch(start); };
}
function viewSettings(main){
  if (!S.sec) return viewMore(main);
  main.innerHTML = hero(SECS[S.sec][0], SECS[S.sec][1], SECS[S.sec][2]) + '<section data-sec="mv"><div class="card stack" id="mv">' +
    '<div class="small muted">ينسخ السيرفرات والعملاء وربط الاشتراكات وكود Downloader من اللوحة القديمة لهذي اللوحة. ما يحذف ولا يغيّر شي موجود هنا، ولو ضغطته مرتين ما يكرر أحد. كلمة السر تستخدم مرة وحدة وما تنحفظ.</div>' +
    '<div><label>رابط اللوحة القديمة</label><input name="url" dir="ltr" value="https://raja-tv.ctcnvzw6kj.workers.dev"></div>' +
    '<div><label>كلمة سر أدمن اللوحة القديمة</label><input type="password" name="password"></div>' +
    '<div id="me"></div><button class="btn acc full" id="mgo">انقل البيانات</button></div>' +
    '</section><section data-sec="rel"><div class="card stack" id="rel"><div class="small muted">جاري التحميل…</div></div>' +
    '</section><section data-sec="crash"><div class="card stack"><div class="small muted">آخر مرات توقف فيها التطبيق عند العملاء، مع سببها (بدون أي بيانات حساب). صوّرها وأرسلها عشان تنحل.</div>' +
    ((S.data.crashes || []).length ? (S.data.crashes || []).slice(0, 5).map(function(c){
      return '<div style="border-top:1px solid var(--line);padding-top:8px"><div class="small">' + esc(new Date(c.at).toLocaleString("ar-SA")) + ' · ' + esc(c.app) + ' · ' + esc(c.device) + '</div>' +
        '<pre dir="ltr" style="white-space:pre-wrap;font-size:11px;max-height:220px;overflow:auto;margin:6px 0 0">' + esc(c.text) + '</pre></div>';
    }).join("") : '<div class="small muted">ما فيه أعطال مسجلة.</div>') + '</div>' +
    '</section><section data-sec="prices"><div class="card stack" id="pr"><div class="small muted">تطلع في بوستر الأسعار بتبويب «دعاية». كل جمعة اختر الباقة اللي عليها العرض.</div>' +
    priceRow("سنة", "year", "offerYear") + priceRow("6 شهور", "half", "offerHalf") + priceRow("3 شهور", "quarter", "offerQuarter") +
    '<div><label>عرض الجمعة على</label><select name="offer"><option value="">بدون عرض</option><option value="year">سنة</option><option value="half">6 شهور</option><option value="quarter">3 شهور</option></select></div>' +
    '<div id="pre"></div><button class="btn acc full" id="pgo2">حفظ الأسعار</button></div>' +
    '</section><section data-sec="dl"><div class="card stack" id="dl"><div class="small muted">الكود اللي يكتبه العميل في تطبيق Downloader. يطلع في رسالة العميل. لو تركته فاضي، يطلع الرابط الكامل بداله.</div>' +
    '<input name="downloader_code" dir="ltr" inputmode="numeric" value="' + esc(S.data.downloader_code) + '"><div id="de"></div><button class="btn acc full" id="dgo">حفظ الكود</button></div>' +
    '<h2>رابط تحميل التطبيق</h2><div class="card stack"><code dir="ltr" style="word-break:break-all">' + esc(S.data.download) + '</code>' +
    '<button class="btn" id="cp">نسخ الرابط</button></div>' +
    '</section><section data-sec="ref"><div class="card stack" id="ref"><div class="small muted">كل عميل له كود يطلع في رسالته. لو عميل جديد اشترك بكوده، صاحب الكود ياخذ نسبة من اشتراك الجديد، وأنت تختار: أيام مجانية (نسبة من مدة اشتراكه) أو رصيد بالريال (نسبة مما دفع). الأيام تنضاف في اللوحة، وجدّد خطه عند المزوّد بنفس المدة.</div>' +
    '<div><label>النسبة %</label><input name="pct" type="number" min="1" max="100" dir="ltr" value="' + (S.data.ref_pct || 25) + '"></div><button class="btn acc full" id="rgo">حفظ النسبة</button>' +
    '<div id="rl">' + refList() + '</div></div>' +
    '</section><section data-sec="pf"><div class="card stack" id="pf"><div><label>الحالية</label><input type="password" name="current"></div>' +
    '<div><label>الجديدة (8 أحرف أو أكثر)</label><input type="password" name="next"></div><div id="pe"></div><button class="btn acc full" id="pgo">تغيير</button></div>' +
    '</section>';
  main.querySelectorAll("section[data-sec]").forEach(function(x){ x.hidden = x.dataset.sec !== S.sec; });
  document.getElementById("cp").onclick = function(){ copy(S.data.download); };
  var P = S.data.prices || {};
  document.querySelectorAll("#pr input").forEach(function(i){ if (P[i.name] != null) i.value = P[i.name]; });
  document.querySelector("#pr select").value = P.offer || "";
  document.getElementById("pgo2").onclick = function(){
    api("prices", "POST", readForm(document.getElementById("pr"))).then(function(r){ S.data.prices = r.prices; A.hour = -1; toast("انحفظت الأسعار"); })
      .catch(function(e){ document.getElementById("pre").innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
  };
  document.getElementById("mgo").onclick = function(){
    var b = this, out = document.getElementById("me");
    b.disabled = true; out.innerHTML = '<div class="small muted">جاري النقل…</div>';
    api("copy-from", "POST", readForm(document.getElementById("mv"))).then(function(r){
      document.querySelector('#mv input[name=password]').value = "";
      out.innerHTML = '<div class="chip ok">✓ تم: ' + r.added + ' عميل جديد، ' + r.kept + ' موجودين من قبل، ' +
        r.newServers + ' سيرفر جديد (من ' + r.customers + ' عميل و' + r.servers + ' سيرفر في القديمة)</div>';
      toast("انتقلت البيانات"); return load();
    }).catch(function(e){ out.innerHTML = '<div class="err">' + esc(e.message) + '</div>'; })
      .then(function(){ b.disabled = false; });
  };
  document.getElementById("rgo").onclick = function(){
    var v = +document.querySelector("#ref input[name=pct]").value;
    api("ref-pct", "POST", { pct: v }).then(function(){ S.data.ref_pct = v; toast("انحفظت النسبة"); }).catch(function(e){ toast(e.message); });
  };
  document.getElementById("rl").onclick = function(e){
    var b = e.target.closest("button[data-r]"); if (!b) return;
    b.disabled = true;
    api("referrals/" + b.dataset.r, "POST", { as: b.dataset.as }).then(function(){
      toast(b.dataset.as === "reject" ? "انلغت المكافأة" : "انعطت المكافأة");
      return api("data").then(function(d){ S.data = d; document.getElementById("rl").innerHTML = refList(); });
    }).catch(function(err){ b.disabled = false; toast(err.message); });
  };
  document.getElementById("dgo").onclick = function(){
    var v = document.querySelector("#dl input").value.trim();
    api("settings", "POST", { downloader_code: v }).then(function(){ S.data.downloader_code = v; toast("انحفظ الكود"); })
      .catch(function(e){ document.getElementById("de").innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
  };
  document.getElementById("pgo").onclick = function(){
    api("password", "POST", readForm(document.getElementById("pf"))).then(function(){ toast("تغيّرت كلمة السر"); go("settings"); })
      .catch(function(e){ document.getElementById("pe").innerHTML = '<div class="err">' + esc(e.message) + '</div>'; });
  };
  if (S.sec === "rel") loadReleases();
}

// The TV's and the phone's updates, each open (gets the newest) or stopped at a version.
function holdHtml(r){
  if (!r.kinds) return "";
  var num = function(v){ return Number(String(v).split(".")[2] || 0); };
  var one = function(k, icon, name){
    var x = r.kinds[k], held = x.held, total = x.apps.reduce(function(a, b){ return a + b.n; }, 0);
    var list = r.list.map(function(v){ return v.version; });
    if (held && list.indexOf(held) < 0) list.push(held);
    list.sort(function(a, b){ return num(b) - num(a); });
    return '<div class="card stack"><div class="row"><b>' + icon + ' ' + name + '</b><span class="sp"></span>' +
      (held ? '<span class="chip off">موقوف على ' + esc(held) + '</span>' : '<span class="chip ok">يوصله آخر تحديث</span>') + '</div>' +
      '<div class="small muted">' + (total ? total + ' جهاز خلال 30 يوم: ' + x.apps.slice(0, 4).map(function(a){ return '<span dir="ltr">' + esc(a.app) + '</span> (' + a.n + ')'; }).join("، ") : "ما فيه أجهزة معروفة للحين") + '</div>' +
      '<div class="row"><select data-pick="' + k + '" style="flex:1">' + list.slice(0, 15).map(function(v){ return '<option' + (v === (held || r.current) ? " selected" : "") + '>' + esc(v) + '</option>'; }).join("") + '</select>' +
      '<button class="btn sm" data-hold="' + k + '" data-at="1">أوقف عليها</button></div>' +
      (held ? '<button class="btn acc full" data-hold="' + k + '">افتح التحديثات ل' + name.replace(/^ا/, "") + '</button>' : "") + '</div>';
  };
  var u = r.kinds.unknown.reduce(function(a, b){ return a + b.n; }, 0);
  return one("tv", "📺", "التلفزيون") + one("phone", "📱", "الجوال") +
    (u ? '<div class="small muted">' + u + ' جهاز على نسخ قديمة ما تقول للوحة إذا هي تلفزيون أو جوال. تتحدد أول ما تتحدث.</div>' : "");
}

// The versions the customers can be sent back to. A rollback rebuilds the old version with a new number,
// so every TV gets it as a normal update (nothing is uninstalled or lost).
function loadReleases(){
  var box = document.getElementById("rel");
  if (!box) return;
  api("releases").then(function(r){
    if (!document.getElementById("rel")) return;
    var h = holdHtml(r) + '<h3>الرجوع لنسخة سابقة</h3><div class="small muted">لو نزل تحديث فيه مشكلة، ارجع لنسخة سابقة: توصل لكل العملاء كتحديث عادي خلال دقائق، بدون حذف ولا فقدان بيانات. أي تحديث جديد بعدها يرجّع آخر نسخة.</div>';
    if (r.run){
      if (r.run.status !== "completed") h += '<div class="chip soon">⏳ جاري الرجوع الحين… (حوالي 5 دقايق)</div>';
      else if (r.run.conclusion === "success") h += '<div class="chip ok">✓ آخر رجوع نجح ووصل للعملاء</div>';
      else h += '<div class="chip off">✗ آخر رجوع ما كمل (' + esc(r.run.conclusion || "") + ')</div>';
    }
    if (!r.ready) h += '<div class="err">زر الرجوع يحتاج مفتاح GitHub (GH_DISPATCH_TOKEN) في إعدادات Cloudflare للوحة.</div>';
    h += '<div class="kv"><span>آخر نسخة منشورة</span><code dir="ltr">' + esc(r.current || "؟") + '</code></div>';
    r.list.slice(0, 10).forEach(function(v){
      var tag = v.version === r.current ? '<span class="chip ok">الحالية</span>' : "";
      if (v.rollbackOf) tag += ' <span class="chip">رجوع لـ ' + esc(v.rollbackOf) + '</span>';
      var btn = (v.version !== r.current && v.canRollback && !v.rollbackOf) ? '<button class="btn sm" data-v="' + esc(v.version) + '">رجوع لها</button>' : "";
      h += '<div class="row"><code dir="ltr">' + esc(v.version) + '</code><span class="small muted">' + esc(v.date) + '</span>' + tag + '<span class="sp"></span>' + btn + '</div>';
    });
    box.innerHTML = h;
    box.querySelectorAll("[data-hold]").forEach(function(b){
      b.onclick = function(){
        var k = b.dataset.hold, stop = b.dataset.at, who = k === "tv" ? "التلفزيون" : "الجوال", v = "";
        if (stop) v = box.querySelector('[data-pick="' + k + '"]').value;
        if (!confirm(stop ? "توقيف تحديثات " + who + " على " + v + "؟\n\nما يوصلهم أي تحديث أحدث منها لين تفتحها." : "فتح تحديثات " + who + "؟\n\nيوصلهم آخر تحديث: " + r.current)) return;
        var body = {};
        body[k] = v;
        b.disabled = true;
        api("hold", "POST", body).then(function(){ toast(stop ? "توقفت تحديثات " + who : "انفتحت تحديثات " + who); loadReleases(); })
          .catch(function(e){ b.disabled = false; toast(e.message); });
      };
    });
    box.querySelectorAll("button[data-v]").forEach(function(b){
      b.onclick = function(){
        var v = b.dataset.v;
        if (!confirm("رجوع كل العملاء للنسخة " + v + "؟\n\nيوصلهم كتحديث عادي خلال دقائق.")) return;
        b.disabled = true;
        api("rollback", "POST", { version: v }).then(function(){
          toast("بدأ الرجوع لـ " + v + ". يجهز خلال 5 دقايق تقريبًا.");
          setTimeout(loadReleases, 4000);
        }).catch(function(e){ b.disabled = false; toast(e.message); });
      };
    });
  }).catch(function(e){
    var b = document.getElementById("rel");
    if (b) b.innerHTML = '<div class="err">' + esc(e.message) + '</div>';
  });
}

var OS_APPROVED_REFERENCES = [{"name": "مباراة القمة", "data": "/offer-art-4k/0.webp?v=studio2"}, {"name": "الأفلام والمسلسلات", "data": "/offer-art-4k/1.webp?v=studio2"}, {"name": "الفورمولا 1", "data": "/offer-art-4k/2.webp?v=studio2"}, {"name": "اليوم الوطني", "data": "/offer-art-4k/3.webp?v=studio2"}, {"name": "رمضان", "data": "/offer-art-4k/4.webp?v=studio2"}, {"name": "توتنهام", "data": "/offer-art-4k/5.webp?v=studio2"}, {"name": "العائلة", "data": "/offer-art-4k/6.webp?v=studio2"}, {"name": "ليلة الديربي", "data": "/offer-art-4k/7.webp?v=studio2"}, {"name": "ليلة السينما", "data": "/offer-art-4k/8.webp?v=studio2"}, {"name": "سهرة المسلسلات", "data": "/offer-art-4k/9.webp?v=studio2"}, {"name": "سباق السرعة", "data": "/offer-art-4k/10.webp?v=studio2"}, {"name": "هوية السعودية", "data": "/offer-art-4k/11.webp?v=studio2"}, {"name": "ليالي رمضان", "data": "/offer-art-4k/12.webp?v=studio2"}, {"name": "ليلة توتنهام", "data": "/offer-art-4k/13.webp?v=studio2"}, {"name": "سهرة العائلة", "data": "/offer-art-4k/14.webp?v=studio2"}, {"name": "ليالي الأبطال", "data": "/offer-art-4k/15.webp?v=studio2"}, {"name": "فرحة العيد", "data": "/offer-art-4k/16.webp?v=studio2"}, {"name": "قمة الدوري السعودي", "data": "/offer-art-4k/17.webp?v=studio2"}];
// ------------------------------------------------------------ «استوديو العروض والخصومات»
// 18 templates (6 layouts in 18 colour schemes), each editable: server and plan, discount 1–88%, title, texts, colours
// and a picture the owner has the right to use. The price after the discount is the server's base price × (1 − %/100),
// to the halala, never typed by hand. Designs, base prices and pictures are saved in the panel. PNG at twice the size.
var OS_T = [
  { n: "ليلة الأبطال", l: 0, bg: "#0B1F3A", a: "#E3B341", i: "#FFFFFF" }, { n: "الكلاسيكي", l: 1, bg: "#F4EFE4", a: "#0B3D2E", i: "#13201A" },
  { n: "ليلة السينما", l: 2, bg: "#3A1219", a: "#F2C879", i: "#FFFFFF" }, { n: "الملعب", l: 3, bg: "#0F3B24", a: "#F2E3A0", i: "#FFFFFF" },
  { n: "الكوبون", l: 4, bg: "#141414", a: "#F5C542", i: "#FFFFFF" }, { n: "تحريري", l: 5, bg: "#F2F2EE", a: "#C8202A", i: "#111111" },
  { n: "الملكي", l: 1, bg: "#14110C", a: "#D9B160", i: "#FFFFFF" }, { n: "الترفيه المنزلي", l: 0, bg: "#073B47", a: "#8FD9D6", i: "#FFFFFF" },
  { n: "الدراما", l: 2, bg: "#1F262E", a: "#D8B27A", i: "#FFFFFF" }, { n: "الصحراء", l: 3, bg: "#A9643F", a: "#FFF0C9", i: "#FFFFFF" },
  { n: "الأحمر", l: 4, bg: "#B3121D", a: "#FFFFFF", i: "#FFFFFF" }, { n: "النعناع", l: 5, bg: "#E8F5EE", a: "#0E7C5A", i: "#0E2A20" },
  { n: "ليل الرياض", l: 0, bg: "#141A3A", a: "#E6B765", i: "#FFFFFF" }, { n: "العائلة", l: 1, bg: "#FBEAF0", a: "#8C2E5A", i: "#2A1020" },
  { n: "البحر", l: 2, bg: "#0E3A5F", a: "#9AD0F5", i: "#FFFFFF" }, { n: "الألعاب", l: 3, bg: "#2B1745", a: "#D7A9FF", i: "#FFFFFF" },
  { n: "رمضان", l: 4, bg: "#0A4448", a: "#E9C77B", i: "#FFFFFF" }, { n: "أبيض وأسود", l: 5, bg: "#FFFFFF", a: "#111111", i: "#111111" }
];
if (window.CanvasRenderingContext2D && !CanvasRenderingContext2D.prototype.roundRect) CanvasRenderingContext2D.prototype.roundRect = function(x, y, w, h, r){ this.moveTo(x + r, y); this.arcTo(x + w, y, x + w, y + h, r); this.arcTo(x + w, y + h, x, y + h, r); this.arcTo(x, y + h, x, y, r); this.arcTo(x, y, x + w, y, r); this.closePath(); };
var OS_PLANS = [["y", "سنة"], ["h", "6 أشهر"], ["q", "3 أشهر"]];
var OS_DEFAULT_PRICES = [{ y: 300, h: 250, q: 120 }, { y: 150, h: 150, q: 80 }, { y: "", h: 100, q: 65 }];
var OS = { loaded: false, designs: [], prices: {}, images: [], imgCache: {}, d: null };
function osNew(){ return { tpl: 0, server: null, plan: "y", pct: 50, size: "story", title: "عرض خاص على اشتراكات RAJA TV", sub: "قنوات · مباريات · أفلام · مسلسلات", cta: "اطلب اشتراكك الآن", note: "", bg: "", a: "", i: "", img: "", approved: -1, font: "kufi", effect: "plain" }; }
// The price after the discount: base × (1 − pct/100), to two decimals.
function osPrice(base, pct){ return Math.round(base * (1 - pct / 100) * 100) / 100; }
function osMoney(n){ return (Math.round(n * 100) / 100).toLocaleString("en-US", { maximumFractionDigits: 2 }); }
function osServers(){
  return (S.data.servers || []).map(function(s, i){
    var p = OS.prices[s.id] || OS_DEFAULT_PRICES[i] || { y: "", h: "", q: "" };
    return { id: s.id, name: s.name, y: p.y, h: p.h, q: p.q };
  });
}
function osBase(d){ var s = osServers().filter(function(x){ return x.id === d.server; })[0]; return s && +s[d.plan] > 0 ? +s[d.plan] : 0; }
function osImg(id){
  if (!id) return Promise.resolve(null);
  if (OS.imgCache[id]) return Promise.resolve(OS.imgCache[id]);
  return new Promise(function(done){ var im = new Image(); im.onload = function(){ OS.imgCache[id] = im; done(im); }; im.onerror = function(){ done(null); }; im.src = "/admin/api/offer-studio/image/" + id; });
}
var OS_REFERENCE_CACHE = {};
function osReference(index){
  if (!(index >= 0 && index < OS_APPROVED_REFERENCES.length)) return Promise.resolve(null);
  if (OS_REFERENCE_CACHE[index]) return OS_REFERENCE_CACHE[index];
  return OS_REFERENCE_CACHE[index] = new Promise(function(resolve){
    var im = new Image(); im.onload = function(){ resolve(im); }; im.onerror = function(){ resolve(null); };
    im.src = OS_APPROVED_REFERENCES[index].data;
  });
}
var OS_MARK = null;
function osMark(){ if (!OS_MARK) OS_MARK = new Promise(function(d){ var i = new Image(); i.onload = function(){ d(i); }; i.onerror = function(){ d(null); }; i.src = "/mark.webp"; }); return OS_MARK; }
var OS_FONTS = [["kufi","Noto Kufi Arabic Black"],["sans","Noto Sans Arabic Black"],["amiri","Amiri Bold"],["system","خط الجهاز"]];
function osFontReady(d){ var key = d.font || "kufi"; if (key === "system" || !document.fonts) return Promise.resolve(); return document.fonts.load('900 48px RAJA-' + key, 'عرض RAJA 123').then(function(f){ if (!f.length) throw Error("تعذر تحميل الخط"); }); }
function osFont(c, px, w){ c.font = (w || "700") + " " + Math.round(px) + "px " + (c.osFontKey && c.osFontKey !== "system" ? "RAJA-" + c.osFontKey + ", " : "") + "Tahoma, sans-serif"; }
function osInk(c,t,x,y,px,color){ c.save(); c.fillStyle=color; if(c.osEffect && c.osEffect !== "plain" && px >= 48){ var g=c.createLinearGradient(0,y-px,0,y); var colors=c.osEffect === "gold" ? ["#fff4c4","#d9a83b","#80521a","#ffe49b"] : ["#ffffff","#b9c3cf","#657080","#f5f8ff"]; colors.forEach(function(v,i){g.addColorStop(i/3,v);}); c.shadowColor="rgba(0,0,0,.8)"; c.shadowBlur=px*.06; c.shadowOffsetY=px*.045; c.fillStyle=g; } c.fillText(t,x,y); c.restore(); }
// Text that shrinks to fit its width.
function osText(c, t, x, y, maxW, px, w, color, align){
  osFont(c, px, w); while (px > 12 && c.measureText(t).width > maxW){ px -= 2; osFont(c, px, w); }
  c.textAlign = align || "center"; osInk(c,t,x,y,px,color); return px;
}
function osCover(c, im, x, y, w, h){
  var s = Math.max(w / im.naturalWidth, h / im.naturalHeight);
  c.save(); c.beginPath(); c.rect(x, y, w, h); c.clip(); c.drawImage(im, x + (w - im.naturalWidth * s) / 2, y + (h - im.naturalHeight * s) / 2, im.naturalWidth * s, im.naturalHeight * s); c.restore();
}
function osBrand(c, mark, x, y, size, color, align){
  var w = mark ? size * (mark.naturalWidth / mark.naturalHeight || 1) : 0;
  var tw; osFont(c, size * 0.55, "800"); c.direction = "ltr"; tw = c.measureText("RAJA TV").width;
  var total = w + (w ? size * 0.2 : 0) + tw, x0 = align === "right" ? x - total : align === "left" ? x : x - total / 2;
  if (mark) c.drawImage(mark, x0, y, w, size);
  c.fillStyle = color; c.textAlign = "left"; c.fillText("RAJA TV", x0 + w + (w ? size * 0.2 : 0), y + size * 0.72); c.direction = "rtl";
}
// The before/after block: the plan, the old price struck through, the new price large.
function osPrices(c, x, y, w, d, T, base, now, dark){
  var plan = OS_PLANS.filter(function(p){ return p[0] === d.plan; })[0][1];
  osText(c, "اشتراك " + plan, x + w / 2, y, w, 44, "800", T.i);
  c.direction = "rtl";
  var before = "قبل: " + osMoney(base) + " ريال"; osFont(c, 40, "500"); var bw = c.measureText(before).width;
  c.fillStyle = dark ? "rgba(255,255,255,.7)" : "rgba(0,0,0,.6)"; c.textAlign = "center"; c.fillText(before, x + w / 2, y + 70);
  c.strokeStyle = T.a; c.lineWidth = 4; c.beginPath(); c.moveTo(x + w / 2 - bw / 2, y + 56); c.lineTo(x + w / 2 + bw / 2, y + 56); c.stroke();
  osText(c, osMoney(now) + " ريال", x + w / 2, y + 180, w, 120, "900", T.a);
}
function osIsDark(hex){ var n = parseInt(hex.slice(1), 16); return ((n >> 16) * 0.299 + (n >> 8 & 255) * 0.587 + (n & 255) * 0.114) < 140; }
function osDraw(cv, d, mark, img, scale){
  var T0 = OS_T[d.tpl] || OS_T[0], T = { bg: d.bg || T0.bg, a: d.a || T0.a, i: d.i || T0.i }, W = 1080, H = d.size === "post" ? 1350 : 1920, k = scale || 1;
  cv.width = Math.round(W * k); cv.height = Math.round(H * k); var c = cv.getContext("2d"); c.setTransform(k, 0, 0, k, 0, 0); c.imageSmoothingEnabled = true; c.imageSmoothingQuality = "high"; c.textBaseline = "alphabetic"; c.direction = "rtl"; c.osFontKey = d.font || "kufi"; c.osEffect = d.effect || "plain";
  var base = osBase(d), now = base ? osPrice(base, d.pct) : 0, dark = osIsDark(T.bg), soft = dark ? "rgba(255,255,255,.12)" : "rgba(0,0,0,.07)", story = H > 1500, L = T0.l;
  c.fillStyle = T.bg; c.fillRect(0, 0, W, H);
  var picBox = function(x, y, w, h){ if (img) osCover(c, img, x, y, w, h); else { c.fillStyle = soft; c.fillRect(x, y, w, h); osText(c, "مكان الصورة", x + w / 2, y + h / 2 + 14, w - 40, 36, "600", dark ? "rgba(255,255,255,.5)" : "rgba(0,0,0,.4)"); } };
  var pctText = function(x, y, size, color){ c.save(); c.direction = "ltr"; osFont(c, size, "900"); c.fillStyle = color; c.textAlign = "center"; osInk(c,d.pct + "%",x,y,size,color); c.restore(); };
  var cta = function(y){ osFont(c, 42, "800"); var w = Math.min(W - 160, c.measureText(d.cta).width + 120); c.fillStyle = T.a; c.beginPath(); c.roundRect(W / 2 - w / 2, y - 64, w, 96, 48); c.fill(); osText(c, d.cta, W / 2, y - 2, w - 60, 42, "800", osIsDark(T.a) ? "#FFFFFF" : "#111111"); };
  var note = function(y){ if (d.note) osText(c, d.note, W / 2, y, W - 160, 32, "500", dark ? "rgba(255,255,255,.75)" : "rgba(0,0,0,.65)"); };
  var gap = story ? 1 : 0.72;
  if (!base){ osBrand(c, mark, W / 2, 120, 90, T.i, "center"); osText(c, "هذا السيرفر ما عنده اشتراك بهذي المدة", W / 2, H / 2, W - 120, 44, "700", T.i); return; }
  if (d.approved >= 0){
    if (!img) { osText(c, "تعذر تحميل خلفية القالب", W/2,H/2,W-100,48,"800",T.i); return; }
    // Keep the entire clean artwork visible; never cover-crop or reuse baked-in ads.
    var f = Math.min(W/img.naturalWidth,H/img.naturalHeight), aw=img.naturalWidth*f, ah=img.naturalHeight*f;
    var ax=(W-aw)/2, ay=(H-ah)/2;
    c.fillStyle=d.bg || "#080d17"; c.fillRect(0,0,W,H);
    if (ah < H-2 || aw < W-2) { c.save(); c.filter="blur(45px)"; osCover(c,img,-60,-60,W+120,H+120); c.restore(); c.fillStyle="rgba(7,12,22,.55)"; c.fillRect(0,0,W,H); }
    c.drawImage(img,ax,ay,aw,ah);
    // Each theme owns its own composition, relative to the actual artwork bounds.
    var layouts=[[.50,.43,.90],[.50,.50,.88],[.50,.20,.88],[.50,.45,.90],[.64,.48,.66],[.50,.24,.88],[.50,.50,.90],[.50,.38,.90],[.50,.48,.88],[.50,.50,.88],[.50,.23,.88],[.50,.43,.90],[.64,.48,.66],[.50,.24,.88],[.50,.50,.90],[.63,.43,.68],[.57,.48,.80],[.50,.38,.90]];
    var q=layouts[d.approved] || layouts[0], x=ax+aw*q[0], y=ay+ah*q[1], bw=aw*q[2], bh=ah*.45;
    var accent=d.a || "#f4c65b", white=d.i || "#ffffff";
    // Compact local contrast plate, not a full-image dark gradient or appended panel.
    c.fillStyle="rgba(7,12,22,.86)"; c.beginPath(); c.roundRect(x-bw/2,y,bw,bh,24); c.fill();
    var textW=bw-44;
    if (d.img) osBrand(c,mark,x,y+bh*.035,Math.min(50,bh*.09),white,"center");
    else osText(c,"RAJA TV",x,y+bh*.105,textW,Math.min(40,bh*.075),"800",accent);
    osText(c,d.title,x,y+bh*.235,textW,Math.min(58,bh*.105),"900",white);
    osText(c,d.sub,x,y+bh*.32,textW,Math.min(32,bh*.065),"600",white);
    pctText(x,y+bh*.52,Math.min(130,bh*.19,bw*.30),accent);
    var plan=OS_PLANS.filter(function(p){return p[0]===d.plan;})[0][1];
    osText(c,"خصم · اشتراك "+plan,x,y+bh*.60,textW,Math.min(34,bh*.07),"800",white);
    var before="قبل: "+osMoney(base)+" ريال", by=y+bh*.69;
    osText(c,before,x,by,textW,Math.min(32,bh*.06),"500",white);
    var tw=c.measureText(before).width; c.strokeStyle=accent; c.lineWidth=3; c.beginPath(); c.moveTo(x-tw/2,by-9);c.lineTo(x+tw/2,by-9);c.stroke();
    osText(c,osMoney(now)+" ريال",x,y+bh*.81,textW,Math.min(86,bh*.13),"900",accent);
    osText(c,d.cta,x,y+bh*.92,textW,Math.min(32,bh*.06),"800",white);
    if(d.note) osText(c,d.note,x,y+bh*.97,textW,Math.min(22,bh*.045),"500",white);
    return;
  }
  if (L === 0){ // side band with the brand, picture and price block
    c.fillStyle = T.a; c.fillRect(W - 120, 0, 120, H);
    osBrand(c, mark, 60, 70, 80, T.i, "left");
    picBox(60, 200, W - 240, story ? 760 : 400);
    var y0 = story ? 1060 : 680;
    osText(c, d.title, W / 2 - 60, y0, W - 280, 52, "800", T.i);
    osText(c, d.sub, W / 2 - 60, y0 + 64, W - 280, 32, "500", dark ? "rgba(255,255,255,.75)" : "rgba(0,0,0,.65)");
    c.fillStyle = soft; c.fillRect(60, y0 + 110, W - 240, story ? 470 : 420);
    pctText(W / 2 - 60, y0 + (story ? 250 : 220), story ? 170 : 120, T.a);
    osPrices(c, 60, y0 + (story ? 330 : 280), W - 240, d, T, base, now, dark);
    if (story){ note(H - 220); cta(H - 90); } else cta(H - 40);
  } else if (L === 1){ // a thin frame, centred, the old and new price side by side
    c.strokeStyle = T.a; c.lineWidth = 4; c.strokeRect(40, 40, W - 80, H - 80); c.lineWidth = 1.5; c.strokeRect(56, 56, W - 112, H - 112);
    osBrand(c, mark, W / 2, 110, 90, T.i, "center");
    osText(c, d.title, W / 2, story ? 330 : 290, W - 200, 56, "800", T.i);
    osText(c, d.sub, W / 2, story ? 395 : 345, W - 200, 32, "500", dark ? "rgba(255,255,255,.75)" : "rgba(0,0,0,.6)");
    if (story) picBox(140, 460, W - 280, 560);
    var py = story ? 1250 : 610;
    osText(c, "خصم", W / 2, py - (story ? 120 : 100), 400, 46, "700", T.i); pctText(W / 2, py + 40, story ? 200 : 180, T.a);
    c.fillStyle = T.a; c.fillRect(W / 2 - 160, py + 80, 320, 4);
    osPrices(c, 120, py + 160, W - 240, d, T, base, now, dark);
    note(H - 230 * gap); cta(H - 120);
  } else if (L === 2){ // picture on the upper part, a solid panel below
    var ph = story ? 980 : 600; picBox(0, 0, W, ph);
    c.fillStyle = T.bg; c.fillRect(0, ph, W, H - ph);
    c.fillStyle = T.a; c.fillRect(0, ph, W, 10);
    osBrand(c, mark, W - 60, ph + 60, 70, T.i, "right");
    c.fillStyle = T.a; c.beginPath(); c.roundRect(60, ph - 90, 300, 160, 20); c.fill(); pctText(210, ph + 30, 110, osIsDark(T.a) ? "#FFFFFF" : "#111111");
    osText(c, d.title, W / 2, ph + 230, W - 140, 54, "800", T.i);
    osText(c, d.sub, W / 2, ph + 290, W - 140, 30, "500", dark ? "rgba(255,255,255,.75)" : "rgba(0,0,0,.6)");
    osPrices(c, 80, ph + 380, W - 160, d, T, base, now, dark);
    if (story) note(H - 220); cta(H - 70);
  } else if (L === 3){ // a diagonal split, picture on one side
    c.fillStyle = T.a; c.beginPath(); c.moveTo(0, H * 0.58); c.lineTo(W, H * 0.42); c.lineTo(W, H); c.lineTo(0, H); c.closePath(); c.fill();
    c.save(); c.beginPath(); c.moveTo(W * 0.42, 0); c.lineTo(W, 0); c.lineTo(W, H * 0.42); c.lineTo(W * 0.42, H * 0.5); c.closePath(); c.clip(); picBox(W * 0.42, 0, W * 0.58, H * 0.5); c.restore();
    osBrand(c, mark, 60, 70, 70, T.i, "left");
    osText(c, "خصم", 250, H * 0.17, 380, 50, "700", T.i); pctText(250, H * 0.17 + (story ? 200 : 160), story ? 200 : 160, T.a);
    osText(c, d.title, 250, H * 0.17 + (story ? 290 : 230), 400, 40, "800", T.i);
    var ink2 = osIsDark(T.a) ? "#FFFFFF" : "#111111";
    var T2 = { bg: T.a, a: ink2, i: ink2 };
    osText(c, d.sub, W / 2, H * 0.6, W - 160, 32, "600", ink2);
    osPrices(c, 100, H * 0.6 + 100, W - 200, d, T2, base, now, osIsDark(T.a));
    if (story) note(H - 230); c.fillStyle = T.bg; osFont(c, 42, "800"); var cw = Math.min(W - 160, c.measureText(d.cta).width + 120); c.beginPath(); c.roundRect(W / 2 - cw / 2, H - 154, cw, 96, 48); c.fill(); osText(c, d.cta, W / 2, H - 92, cw - 60, 42, "800", T.i);
  } else if (L === 4){ // a coupon: a big card with a dashed tear line
    osBrand(c, mark, W / 2, 80, 80, T.i, "center");
    osText(c, d.title, W / 2, 260, W - 160, 52, "800", T.i);
    if (story) picBox(100, 330, W - 200, 520);
    var cy = story ? 920 : 340, ch = story ? 700 : 760;
    c.fillStyle = dark ? "#FFFFFF" : "#111111"; c.beginPath(); c.roundRect(80, cy, W - 160, ch, 30); c.fill();
    c.fillStyle = T.bg; c.beginPath(); c.arc(80, cy + ch * 0.42, 36, 0, 7); c.arc(W - 80, cy + ch * 0.42, 36, 0, 7); c.fill();
    c.setLineDash([16, 14]); c.strokeStyle = T.bg; c.lineWidth = 4; c.beginPath(); c.moveTo(130, cy + ch * 0.42); c.lineTo(W - 130, cy + ch * 0.42); c.stroke(); c.setLineDash([]);
    var ci = dark ? "#111111" : "#FFFFFF", cT = { bg: ci, a: T.a === "#FFFFFF" ? T.bg : T.a, i: ci };
    osText(c, d.sub, W / 2, cy + 80, W - 260, 30, "600", ci); pctText(W / 2, cy + ch * 0.42 - 40, 170, cT.a);
    osPrices(c, 120, cy + ch * 0.42 + 90, W - 240, d, cT, base, now, !dark);
    note(cy + ch + 70); cta(H - 70);
  } else { // editorial: the percentage as huge type, a calm column of text
    c.save(); c.direction = "ltr"; osFont(c, story ? 520 : 420, "900"); c.fillStyle = soft; c.textAlign = "center"; c.fillText(d.pct + "%", W / 2, story ? 760 : 560); c.restore();
    osBrand(c, mark, 80, 70, 70, T.i, "left");
    c.fillStyle = T.a; c.fillRect(W - 300, 100, 220, 8);
    osText(c, d.title, W - 80, story ? 330 : 260, W - 200, 60, "900", T.i, "right");
    osText(c, d.sub, W - 80, story ? 395 : 320, W - 200, 32, "500", dark ? "rgba(255,255,255,.7)" : "rgba(0,0,0,.6)", "right");
    if (story) picBox(80, 480, W - 160, 520);
    pctText(W / 2, story ? 1200 : 640, 150, T.a);
    osPrices(c, 100, story ? 1320 : 750, W - 200, d, T, base, now, dark);
    note(H - 230 * gap); cta(H - 80);
  }
}
function osSave(){ return api("offer-studio", "POST", { designs: OS.designs, prices: OS.prices }); }
function osLoad(){ return api("offer-studio").then(function(r){ OS.designs = r.designs || []; OS.prices = r.prices || {}; OS.images = r.images || []; OS.loaded = true; }); }
function viewDiscountStudio(main){
  if (!OS.loaded){ main.innerHTML = waiting("جاري التحميل…"); osLoad().then(function(){ viewDiscountStudio(main); }).catch(function(e){ main.innerHTML = '<div class="err">' + esc(e.message) + '</div>'; }); return; }
  if (!OS.d){ try { OS.d = JSON.parse(localStorage.getItem("os_current") || "null"); } catch (e) {} OS.d = Object.assign(osNew(), OS.d || {}); }
  var d = OS.d, servers = osServers();
  main.style.minWidth = "0";
  if (!servers.some(function(s){ return s.id === d.server; })) d.server = servers.length ? servers[0].id : null;
  var opt = function(v, t, sel){ return '<option value="' + esc(v) + '"' + (sel ? " selected" : "") + '>' + esc(t) + '</option>'; };
  var canvasCard = '<div class="card stack"><canvas id="osCv" style="display:block;width:100%;max-width:420px;max-height:56vh;object-fit:contain;height:auto;margin:auto;border-radius:16px"></canvas>' +
    '<div id="osCalc" style="font-size:17px;font-weight:700;text-align:center"></div><button class="btn acc full" id="osPng">⬇️ تحميل PNG بدقة 4K</button></div>';
  var step = function(t, open){ return '<details class="fold"' + (open ? ' open' : '') + '><summary>' + t + '</summary><div class="in stack">'; };
  main.innerHTML = hero("🎨", "استوديو العروض", "عدّل تحت، والتصميم يتغير قدامك") + canvasCard + '<div style="height:12px"></div>' + step("1 · السيرفر والخصم", 1) + ('<div class="row" style="gap:8px"><label style="flex:1">السيرفر<select id="osSrv">' + servers.map(function(s){ return opt(s.id, s.name, s.id === d.server); }).join("") + '</select></label>' +
    '<label style="flex:1">المدة<select id="osPlan">' + OS_PLANS.map(function(p){ return opt(p[0], p[1], p[0] === d.plan); }).join("") + '</select></label></div>' +
    '<label>نسبة الخصم (1–88)<div class="row" style="gap:8px;align-items:center"><input id="osPctR" type="range" min="1" max="88" step="1" value="' + d.pct + '" style="flex:1"><input id="osPct" type="number" min="1" max="88" step="1" value="' + d.pct + '" style="width:76px;text-align:center"><b>%</b></div></label>' +
    '') + '</div></details>' + step("2 · اختر التصميم", 1) + ('<b>🎨 18 تصميمًا معتمدًا — إعلانات قابلة للتعديل</b><div class="small muted">اختر قالب، بعدها عدّل العنوان والخصم والألوان.</div><div id="osApproved" style="display:grid;grid-auto-flow:column;grid-auto-columns:150px;gap:10px;overflow-x:auto;padding-bottom:6px"></div>') + ('<b>القالب</b><div id="osGrid" style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:6px"></div>') + '</div></details>' + step("3 · النصوص والألوان والمقاس") + ('' +
    '<label>نوع الخط<select id="osFont">' + OS_FONTS.map(function(f){return opt(f[0],f[1],(d.font || "kufi") === f[0]);}).join("") + '</select></label>' +
    '<label>تأثير الخط<select id="osEffect">' + [["plain","عادي"],["gold","ذهبي معدني"],["silver","فضي معدني"]].map(function(f){return opt(f[0],f[1],d.effect === f[0]);}).join("") + '</select></label>' +
    '<label>العنوان<input id="osTitle" maxlength="70" value="' + esc(d.title) + '"></label><label>السطر الثاني<input id="osSub" maxlength="80" value="' + esc(d.sub) + '"></label>' +
    '<label>ملاحظة (اختياري، مثل مدة العرض)<input id="osNote" maxlength="80" value="' + esc(d.note) + '"></label><label>زر الدعوة<input id="osCta" maxlength="40" value="' + esc(d.cta) + '"></label>' +
    '<div class="row" style="gap:8px"><label style="flex:1">الخلفية<input type="color" id="osBg"></label><label style="flex:1">اللون المميز<input type="color" id="osA"></label><label style="flex:1">النص<input type="color" id="osI"></label></div>' +
    '<button class="btn" id="osColorsReset">↺ ألوان القالب الأصلية</button>' +
    '<label>المقاس<select id="osSize">' + opt("story", "ستوري 1080×1920 (تيك توك، سناب، واتساب)", d.size === "story") + opt("post", "منشور 1080×1350", d.size === "post") + '</select></label>') + '</div></details>' + step("4 · الصورة") + ('<div class="small muted">ارفع صور لاعبين أو أعمال ترفيهية عندك حق استخدامها (ترخيص أو تصميمك). تنحفظ في اللوحة.</div>' +
    '<label style="display:flex;gap:8px;align-items:center;font-size:14px"><input type="checkbox" id="osLic" style="width:22px;height:22px;flex:none;margin:0"> أقرّ أن لدي حق استخدام الصورة في الإعلان</label>' +
    '<div class="row" style="gap:6px"><select id="osKind" style="flex:1">' + opt("player", "صورة لاعب") + opt("show", "عمل ترفيهي") + '</select><button class="btn" id="osUp">📷 رفع صورة</button><input type="file" id="osFile" accept="image/*" style="display:none"></div>' +
    '<div id="osImgs" class="row" style="gap:6px;flex-wrap:wrap"></div>') + '</div></details>' + step("5 · حفظ التصميم والتصاميم المحفوظة") + ('<div class="row" style="gap:6px"><input id="osName" placeholder="اسم التصميم" style="flex:1"><button class="btn" id="osKeep">💾 حفظ التصميم</button></div>' +
    '<div id="osSaved" class="stack"></div>') + '</div></details>' + step("الأسعار الأساسية لكل سيرفر") + ('<div class="small muted">سنة · 6 أشهر · 3 أشهر (فاضي = السيرفر ما عنده هالمدة). تنحفظ في اللوحة.</div>' +
    (servers.length ? servers.map(function(s){ return '<div class="row" style="gap:6px;align-items:center"><span style="flex:1">' + esc(s.name) + '</span>' + OS_PLANS.map(function(p){ return '<input data-osp="' + s.id + ':' + p[0] + '" type="number" min="0" step="0.01" value="' + (s[p[0]] === "" ? "" : s[p[0]]) + '" placeholder="—" style="width:76px;text-align:center">'; }).join("") + '</div>'; }).join("") : '<div class="muted">أضف سيرفر من «السيرفرات» أولاً.</div>') +
    '<button class="btn" id="osPricesSave">💾 حفظ الأسعار</button>') + '</div></details>';
  var $ = function(id){ return document.getElementById(id); };
  var renderVersion = 0;
  var redraw = function(){
    var version = ++renderVersion, snapshot = Object.assign({},d);
    try { localStorage.setItem("os_current", JSON.stringify(d)); } catch (e) {}
    var base = osBase(d), T = OS_T[d.tpl];
    $("osCalc").innerHTML = base ? 'قبل: <s>' + osMoney(base) + '</s> ريال ← بعد خصم ' + d.pct + '%: <b style="color:var(--acc)">' + osMoney(osPrice(base, d.pct)) + ' ريال</b>' : '<span class="muted">هذا السيرفر ما عنده اشتراك بهذي المدة.</span>';
    $("osBg").value = d.bg || T.bg; $("osA").value = d.a || T.a; $("osI").value = d.i || T.i;
    Promise.all([osMark(), d.approved >= 0 && !d.img ? osReference(d.approved) : osImg(d.img), osFontReady(d)]).then(function(r){ if (version === renderVersion && $("osCv")) osDraw($("osCv"), snapshot, r[0], r[1], 0.5); }).catch(function(e){toast(e.message);});
    [].forEach.call($("osGrid").children, function(b, i){ b.style.outline = i === d.tpl ? "3px solid var(--acc)" : "none"; });
  };
  OS_T.forEach(function(t, i){ var b = document.createElement("button"); b.className = "btn"; b.style.cssText = "min-height:64px;padding:6px;font-size:12px;background:" + t.bg + ";color:" + t.i + ";border:2px solid " + t.a;
    b.textContent = (i + 1) + ". " + t.n; b.onclick = function(){ d.tpl = i; d.approved = -1; d.bg = d.a = d.i = ""; redraw(); }; $("osGrid").appendChild(b); });
  OS_APPROVED_REFERENCES.forEach(function(ref, i){
    var card = document.createElement("div"); card.style.cssText = "background:var(--s1);border-radius:16px;padding:8px;text-align:center";
    var pic = document.createElement("img"); pic.src = ref.data; pic.alt = ref.name; pic.loading = "lazy"; pic.style.cssText = "width:100%;height:auto;border-radius:6px;display:block";
    var name = document.createElement("div"); name.textContent = ref.name; name.style.cssText = "font-weight:700;margin:7px 0";
    
    var use = document.createElement("button"); use.className = "btn acc"; use.textContent = "اختيار";
    use.onclick = function(){ d.approved = i; d.img = ""; d.title = "عرض " + ref.name; $("osTitle").value = d.title; redraw(); toast("تم اختيار قالب معتمد — عدّل بياناته ثم صدّر الإعلان النهائي"); };
    card.appendChild(pic);card.appendChild(name);card.appendChild(use); $("osApproved").appendChild(card);
  });
  var imgs = function(){
    $("osImgs").innerHTML = "";
    var none = document.createElement("button"); none.className = "btn" + (d.img ? "" : " acc"); none.textContent = "بدون صورة"; none.onclick = function(){ d.img = ""; imgs(); redraw(); }; $("osImgs").appendChild(none);
    OS.images.forEach(function(m){ var w = document.createElement("div"); w.style.cssText = "position:relative";
      var im = document.createElement("img"); im.src = "/admin/api/offer-studio/image/" + m.id; im.title = (m.kind === "show" ? "عمل ترفيهي" : "لاعب") + (m.name ? " · " + m.name : "");
      im.style.cssText = "width:64px;height:80px;object-fit:cover;border-radius:8px;cursor:pointer;border:3px solid " + (d.img === m.id ? "var(--acc)" : "transparent"); im.onclick = function(){ d.img = m.id; imgs(); redraw(); };
      var x = document.createElement("button"); x.textContent = "×"; x.style.cssText = "position:absolute;top:-6px;left:-6px;width:24px;height:24px;border-radius:12px;border:0;background:#c33;color:#fff";
      x.onclick = function(){ if (!confirm("حذف الصورة من اللوحة؟")) return; api("offer-studio/image/" + m.id, "DELETE", {}).then(function(r){ OS.images = r.images; if (d.img === m.id) d.img = ""; imgs(); redraw(); }).catch(function(e){ toast(e.message); }); };
      w.appendChild(im); w.appendChild(x); $("osImgs").appendChild(w); });
  };
  var saved = function(){
    $("osSaved").innerHTML = OS.designs.length ? '<b>التصاميم المحفوظة</b>' : '<span class="small muted">ما فيه تصاميم محفوظة.</span>';
    OS.designs.forEach(function(x, i){ var r = document.createElement("div"); r.className = "row"; r.style.cssText = "gap:6px;align-items:center";
      var n = document.createElement("span"); n.style.flex = "1"; n.textContent = x.name + " · " + (OS_T[x.d.tpl] || OS_T[0]).n + " · " + x.d.pct + "%";
      var o = document.createElement("button"); o.className = "btn"; o.textContent = "فتح"; o.onclick = function(){ OS.d = Object.assign(osNew(), JSON.parse(JSON.stringify(x.d))); viewDiscountStudio(main); };
      var del = document.createElement("button"); del.className = "btn"; del.textContent = "حذف"; del.onclick = function(){ OS.designs.splice(i, 1); osSave().then(saved).catch(function(e){ toast(e.message); }); };
      r.appendChild(n); r.appendChild(o); r.appendChild(del); $("osSaved").appendChild(r); });
  };
  $("osSrv").onchange = function(){ d.server = +this.value; redraw(); };
  $("osPlan").onchange = function(){ d.plan = this.value; redraw(); };
  var setPct = function(v){ v = Math.round(+v); if (!(v >= 1 && v <= 88)) return; d.pct = v; $("osPct").value = v; $("osPctR").value = v; redraw(); };
  $("osPctR").oninput = function(){ setPct(this.value); }; $("osPct").oninput = function(){ setPct(this.value); }; $("osPct").onchange = function(){ this.value = d.pct; };
  [["osTitle", "title"], ["osSub", "sub"], ["osNote", "note"], ["osCta", "cta"]].forEach(function(q){ $(q[0]).oninput = function(){ d[q[1]] = this.value; redraw(); }; });
  [["osBg", "bg"], ["osA", "a"], ["osI", "i"]].forEach(function(q){ $(q[0]).oninput = function(){ d[q[1]] = this.value; redraw(); }; });
  $("osColorsReset").onclick = function(){ d.bg = d.a = d.i = ""; redraw(); };
  $("osFont").onchange = function(){ d.font = this.value; redraw(); };
  $("osEffect").onchange = function(){ d.effect = this.value; redraw(); };
  $("osSize").onchange = function(){ d.size = this.value; redraw(); };
  document.querySelectorAll("input[data-osp]").forEach(function(inp){ inp.onchange = function(){
    var k = inp.dataset.osp.split(":"), cur = osServers().filter(function(s){ return s.id === +k[0]; })[0];
    OS.prices[k[0]] = OS.prices[k[0]] || { y: cur.y, h: cur.h, q: cur.q }; OS.prices[k[0]][k[1]] = inp.value === "" ? "" : Math.max(0, +inp.value); redraw(); }; });
  $("osPricesSave").onclick = function(){ var b = this; osServers().forEach(function(s){ OS.prices[s.id] = OS.prices[s.id] || { y: s.y, h: s.h, q: s.q }; }); osSave().then(function(){ toast("انحفظت الأسعار"); }).catch(function(e){ toast(e.message); }); };
  $("osUp").onclick = function(){ if (!$("osLic").checked){ toast("أكّد إن عندك حق استخدام الصورة أولاً"); return; } $("osFile").click(); };
  $("osFile").onchange = function(){
    var f = this.files && this.files[0]; this.value = ""; if (!f) return;
    var im = new Image(); im.onload = function(){
      var s = Math.min(1, 1400 / Math.max(im.naturalWidth, im.naturalHeight)), cv = document.createElement("canvas"); cv.width = Math.round(im.naturalWidth * s); cv.height = Math.round(im.naturalHeight * s);
      cv.getContext("2d").drawImage(im, 0, 0, cv.width, cv.height); URL.revokeObjectURL(im.src);
      var data = cv.toDataURL("image/jpeg", 0.86); if (data.length > 880000) data = cv.toDataURL("image/jpeg", 0.7);
      api("offer-studio/image", "POST", { data: data, kind: $("osKind").value, name: f.name, licensed: true }).then(function(r){ OS.images = r.images; d.img = r.id; imgs(); redraw(); toast("انرفعت الصورة"); }).catch(function(e){ toast(e.message); });
    }; im.src = URL.createObjectURL(f);
  };
  $("osPng").onclick = function(){
    if (!osBase(d)){ toast("اختر سيرفر عنده اشتراك بهذي المدة"); return; }
    Promise.all([osMark(), d.approved >= 0 && !d.img ? osReference(d.approved) : osImg(d.img), osFontReady(d)]).then(function(r){ if (d.approved >= 0 && !r[1]) throw Error("تعذر تحميل الخلفية"); var cv = document.createElement("canvas"); osDraw(cv, d, r[0], r[1], d.size === "post" ? 3840 / 1350 : 2);
      cv.toBlob(function(blob){ if (!blob){ toast("تعذر حفظ الصورة"); return; }
        var url = URL.createObjectURL(blob), a = document.createElement("a"); a.href = url; a.download = "RAJA-TV-offer-" + (d.tpl + 1) + "-" + d.pct + "pct.png"; document.body.appendChild(a); a.click(); a.remove();
        setTimeout(function(){ URL.revokeObjectURL(url); }, 20000); }, "image/png"); }).catch(function(e){toast(e.message);});
  };
  $("osKeep").onclick = function(){
    var name = ($("osName").value || "").trim() || (OS_T[d.tpl].n + " " + d.pct + "%");
    OS.designs.unshift({ name: name.slice(0, 40), at: Date.now(), d: JSON.parse(JSON.stringify(d)) }); OS.designs = OS.designs.slice(0, 60);
    osSave().then(function(){ toast("انحفظ التصميم"); saved(); }).catch(function(e){ toast(e.message); });
  };
  imgs(); saved(); redraw();
}

start();
</script>
</body>
</html>`;
