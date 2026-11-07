// The app's public page (download, Downloader code, how to install). Placeholders: {{CODE}}, {{VERSION}}.
// Keep it free of backticks and dollar-brace.
export const ICON_PNG_B64 = "iVBORw0KGgoAAAANSUhEUgAAAJAAAACQCAYAAADnRuK4AAAEnUlEQVR4Xu3d4W3UTBSF4WzE7yjFRKIFGqAViqAVGqAFpBQTpYEgBzk4Xnvt8YzvPffO+/z+WJLJu2cMQfkudyd6eHx6O/HlsdPry/Nl539arOkLE0wMLYNqEhDhxNQipKqACCeHmpAOBUQ4OR0J6b70KIgnryNf26KAjvwGiKX0a7zrCit9UeSw50rbXCDi6deer/3NgPa8AHLbamBzgYBbVgPaKg/9uNXCYkDEg7m1Jq4CIh6sWWqDZyBU+RQQ64Mt80ZYIFT5CIj1wV7TVlggVHkPiPVBqbEZFghVCAhVCAhVLjz/oAYLhCpfqn51Eq+/fxz6TB6+/Tz06zLp7go7GstevUXVRUBnR7Omh5jSBuQVTW8xpQtILZy5bKuUJiD1cLKGFD6gaOFkCyn03wNFj2cQ/XMIuUDRDz3Tg3a4BcoaT9Q1ChVQ5nhG0T7HEFdYtENtJcIf+eUXqNd4olxp0gH1HE+UK002IOL5T/ksJANSPjAvqmciF5DqQSlQPBu5gBCLVECK7zA1amckE5DawShTOiuJgJQOJAqVM5MICHG5B6TyTopI4excA/I4gLev3yO2ssrjDKdcA/IyRJQtJC9uAXm/cwZZIvI8S7eAVLBGdVwC8nzHrIm+Rl5n6hKQKtaonHlAXu+UElHXyONszQOKgjXah4A2RF0jK6YBeUxsC5HWyPqMTQOKjjW6RkCFIq2RBbOArKf1bMprZHnWZgFlxBrdEVALPYfEAjWkfK2dhYAa622NTAKyfKhT4b1GVmduElCvelgjAjLgvUZnIiAjWdeIgIxlWyMCcpBpjQjIUYY1IiBn0deI/1+Ys8ufX84fQR0WyFH0eAYskIMM4YxYIGOZ4mGBDGULZ8QVdrKs4ZheYRF+ZP8ZPOOxOnMW6ASe4VjjIbqxnuLhIbqh3sLhIbqRXsMxfYgeWD3UWVKNx/KseYg+QDUcDwRUgHCumf4pzHJaW4sSj/UZs0AbooTjxXSBoiGebeYBWU/sEUM4EePxOFuusImI0XgzXyDVvxOKHo/H+gy6X6Do4XhzWSCVFcoSj9f6dLtAWcJRcHl4fHrz/ECsfgxJVp7rM3C7wkbeBxCZwtm5B4TYJAJSeCdFo3JmEgGp/KksCpV4JJ6BppQORpXaGcksEGKSC0jtHaZE8WzkAuJ5aJliPHLPQDwPxYpHOiCW6B/V5RlJXmEsUYx4Bu7fCyvRy/fN1FdnSn6BelujSPHIPwMtiXbAJSJ+bqGusLksV1rEcMI8RN8S+eBH0T+H0As0FW2NooczShPQSD2kLOGkDUg1pGzhpA9I4XrLGs1Uuitsy9lXXA/RdB3QkqNR9RbLku4WCG2F+lYG9Ny/vjxf9D4sRDC0wwKhCgGhCgGhyntAPAeh1NgMC4QqHwGxQthr2goLhCqfAmKFsGXeCAuEKlcBsUJYs9TG4gIREebWmli9wogIo1st8AyEKjcDYoWw1cDmAm29APLa87Uv+rdA3j+UHDb2hDPaXKCpkhdGTKVf46KABqW/AeI48rUtusLmuNJyOBLOqCqgESHFVBNO04AIKZYW4ZwSEFecppbBzP0F6o+facziT3UAAAAASUVORK5CYII=";

export const SITE = String.raw`<!doctype html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="theme-color" content="#0a0d1f">
<title>RAJA TV</title>
<meta name="description" content="RAJA TV: مشغّل عربي لتلفزيونات أندرويد. ادخل باسم المستخدم وكلمة المرور فقط.">
<meta property="og:title" content="RAJA TV">
<meta property="og:description" content="حمّل RAJA TV على تلفزيونك. كود Downloader: {{CODE}}">
<meta property="og:image" content="/icon.png">
<link rel="icon" href="/icon.png">
<link rel="apple-touch-icon" href="/icon.png">
<style>
:root{--bg:#0a0d1f;--s1:#141a36;--s2:#1e2548;--line:#2a3260;--acc:#00c8aa;--on:#02201b;--t1:#f2f4fa;--t2:#a9b0c8;--t3:#6e7593}
*{box-sizing:border-box}
html,body{margin:0;background:var(--bg);color:var(--t1);font:17px/1.6 -apple-system,"SF Arabic","Segoe UI",Tahoma,sans-serif}
a{color:inherit}
.wrap{max-width:880px;margin:0 auto;padding:0 18px}
.glow{position:absolute;inset:0 0 auto 0;height:520px;background:radial-gradient(60% 70% at 50% 0%,rgba(0,200,170,.22),transparent 70%);pointer-events:none}
header.wrap{position:relative;padding-top:calc(56px + env(safe-area-inset-top));padding-bottom:34px;text-align:center}
.icon{width:104px;height:104px;border-radius:26px;box-shadow:0 18px 50px rgba(0,200,170,.25)}
h1{font-size:44px;line-height:1.1;margin:20px 0 6px;letter-spacing:1px}
h1 b{color:var(--acc)}
.tag{color:var(--t2);font-size:19px;margin:0 auto;max-width:520px}
.cta{display:flex;flex-direction:column;align-items:center;gap:10px;margin-top:28px}
.btn{display:inline-flex;align-items:center;justify-content:center;gap:10px;background:var(--acc);color:var(--on);font-weight:800;font-size:19px;text-decoration:none;border-radius:16px;padding:16px 30px;min-width:260px;box-shadow:0 10px 30px rgba(0,200,170,.3)}
.btn:active{transform:scale(.98)}
.ver{color:var(--t3);font-size:14px}
.code{margin:34px auto 0;max-width:520px;background:var(--s1);border:1px solid var(--line);border-radius:22px;padding:22px;text-align:center}
.code .lbl{color:var(--t2);font-size:15px}
.code .num{font-size:52px;font-weight:800;letter-spacing:6px;color:var(--acc);direction:ltr;font-family:ui-monospace,Menlo,monospace;margin:4px 0}
.code .sub{color:var(--t3);font-size:14px}
.copy{margin-top:10px;background:var(--s2);border:1px solid var(--line);color:var(--t1);border-radius:12px;padding:9px 16px;font:inherit;font-size:15px;font-weight:600;cursor:pointer}
section{padding:40px 0 8px}
h2{font-size:24px;margin:0 0 18px;text-align:center}
.steps{display:grid;gap:12px;counter-reset:s}
.step{display:flex;gap:14px;align-items:flex-start;background:var(--s1);border:1px solid var(--line);border-radius:18px;padding:16px 18px}
.step:before{counter-increment:s;content:counter(s);flex:none;width:34px;height:34px;border-radius:50%;background:var(--acc);color:var(--on);font-weight:800;display:flex;align-items:center;justify-content:center}
.step b{display:block;margin-bottom:2px}
.step span{color:var(--t2);font-size:15px}
.feat{display:grid;grid-template-columns:repeat(2,1fr);gap:12px}
.f{background:var(--s1);border:1px solid var(--line);border-radius:18px;padding:18px}
.f i{font-style:normal;font-size:28px;display:block;margin-bottom:6px}
.f b{display:block}
.f span{color:var(--t2);font-size:14px}
footer.wrap{text-align:center;color:var(--t3);font-size:13px;padding-top:40px;padding-bottom:calc(30px + env(safe-area-inset-bottom))}
@media(min-width:700px){.feat{grid-template-columns:repeat(3,1fr)}h1{font-size:56px}}
</style>
</head>
<body>
<div class="glow"></div>
<header class="wrap">
  <img class="icon" src="/icon.png" alt="RAJA TV">
  <h1>RAJA <b>TV</b></h1>
  <p class="tag">مشغّل عربي لتلفزيونات أندرويد: قنوات، أفلام ومسلسلات بواجهة سهلة بالريموت.</p>
  <div class="cta">
    <a class="btn" href="/app.apk">⬇️ تحميل التطبيق</a>
    <span class="ver">{{VERSION}} · لأجهزة Android TV</span>
  </div>
  <div class="code">
    <div class="lbl">على التلفزيون؟ اكتب هذا الكود في تطبيق Downloader</div>
    <div class="num" id="code">{{CODE}}</div>
    <div class="sub">أو اكتب الرابط: <span dir="ltr" id="short"></span></div>
    <button class="copy" id="cp">نسخ الرابط</button>
  </div>
</header>

<main class="wrap">
  <section>
    <h2>طريقة التثبيت على التلفزيون</h2>
    <div class="steps">
      <div class="step"><div><b>ثبّت تطبيق Downloader</b><span>من متجر Google Play في التلفزيون، ابحث عن Downloader وثبّته.</span></div></div>
      <div class="step"><div><b>اكتب الكود {{CODE}}</b><span>افتح Downloader واكتب الكود في خانة الرابط واضغط Go. لو طلب إذن تثبيت التطبيقات، فعّله.</span></div></div>
      <div class="step"><div><b>ثبّت RAJA TV وادخل</b><span>اضغط Install، وافتح التطبيق، واكتب اسم المستخدم وكلمة المرور اللي وصلتك من المزوّد.</span></div></div>
    </div>
  </section>

  <section>
    <h2>المزايا</h2>
    <div class="feat">
      <div class="f"><i>🔑</i><b>دخول سهل</b><span>اسم المستخدم وكلمة المرور فقط، بدون روابط.</span></div>
      <div class="f"><i>📡</i><b>البث المباشر</b><span>الفئات والمفضلة وتغيير القناة بالأسهم أو بالرقم.</span></div>
      <div class="f"><i>🎬</i><b>أفلام ومسلسلات</b><span>تفاصيل كاملة، مواسم وحلقات، والحلقة التالية تلقائياً.</span></div>
      <div class="f"><i>🗓️</i><b>دليل البرامج</b><span>البرنامج الحالي والقادم لكل قناة.</span></div>
      <div class="f"><i>⏯️</i><b>تابع المشاهدة</b><span>يكمّل من حيث وقفت.</span></div>
      <div class="f"><i>🔊</i><b>الصوت والترجمة</b><span>اختر لغة الصوت والترجمة وحجم الصورة.</span></div>
    </div>
  </section>
</main>

<footer class="wrap">RAJA TV مشغّل وسائط فقط، ولا يوفّر أي قنوات أو محتوى.</footer>

<script>
(function(){
  var link = location.origin + "/app.apk";
  document.getElementById("short").textContent = link.replace(/^https?:\/\//, "");
  document.getElementById("cp").onclick = function(){
    var b = this;
    var ok = function(){ b.textContent = "تم النسخ ✓"; setTimeout(function(){ b.textContent = "نسخ الرابط"; }, 2000); };
    if (navigator.clipboard) navigator.clipboard.writeText(link).then(ok, function(){ prompt("انسخ الرابط", link); });
    else prompt("انسخ الرابط", link);
  };
  if (!document.getElementById("code").textContent.trim()) document.querySelector(".code .lbl").textContent = "على التلفزيون؟ اكتب هذا الرابط في تطبيق Downloader";
})();
</script>
</body>
</html>`;
