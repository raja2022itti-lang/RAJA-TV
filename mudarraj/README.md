# مدرّج: جدول المباريات

تطبيق أندرويد (جوال وتلفزيون) لجدول مباريات 30 يومًا، بكل البطولات اللي يغطيها المصدر.

- الواجهة: `app/src/main/assets/index.html`
- البيانات حقيقية من لوحة RAJA (`/api/schedule`)، وتتجهز كل 6 ساعات (`panel/schedule/build.mjs`) بالأسماء العربية والقنوات الناقلة.
- كل رفع لمجلد `mudarraj/` يبني `Mudarraj.apk` موقّع بمفتاح RAJA (`.github/workflows/mudarraj.yml`).

رابط التحميل الدائم:
`https://github.com/raja2022itti-lang/-Download/releases/download/mudarraj/Mudarraj.apk`
