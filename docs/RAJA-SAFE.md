# RAJA Safe | مشاهدة نقية — experimental v0.1
Base: RAJA-TV `2e1274ed7da204ffda429c63336ed0190b5c1de0` (v1.0.117 repository). Official distribution may include the optional experimental player; original playback is the default. Owner must approve each authorized title/cut. No automatic catalogue filtering.

## المشاهدة على التلفزيون
- من فيديو فيلم/حلقة، افتح إعدادات المشغل (Menu / Info، أو سهم أعلى مرتين) ثم مشاهدة نقية (تجريبية).
- معرّف العمل والمدة بالمللي ثانية تظهر في نفس القائمة، للتأكد من ضبط الخريطة على النسخة المقصودة.
- عندما يُفعّل الوضع، يتوقف الفيديو ويُطلب ملف التوقيت من اللوحة. النسخة غير المراجعة، المصدر المختلف، اختلاف المدة أو انقطاع التحقق توقف وضع التنقية بدل الرجوع خفية إلى المشاهدة الأصلية.
- عند التخطي يقدّم المشغل الموضع مباشرة، مع كتم مؤقت وتغطية الصورة إلى أن تُعرض لقطة جديدة. قد تظهر تغطية سوداء قصيرة بسبب زمن التخطي. يستخدم اتصال بث واحد، لا نسخة إضافية.
- بدء المشاهدة التالية داخل نفس المشغل يتطلب خريطة مراجعة لنفس الحلقة. إيقاف الوضع صراحة يعيد المشاهدة الأصلية؛ الوضع اختياري وليس قفلًا أبويًا دائمًا.

## لوحة التحكم
`/admin/safe`، أو إعدادات اللوحة ← التطبيق ← مشاهدة نقية. لا يحتاج تغيير الحسابات.
1. حدد سيرفر الحلقة، المعرف المعروض (`ep:...` أو `movie:...`)، مدة النسخة ووصف النسخة.
2. أضف نطاقات التوقيت بالثواني، أو استورد ملف المرشحات JSON من محرك التحليل.
3. احفظ كمسودة؛ راجع الحلقة كاملة ومطابقة المصدر وتوقيت كل نطاق. عند تغيير المصدر أو الإصدار ألغِ الإتاحة أولاً وأعد المراجعة.
4. تأكد من تصريح استخدام المصدر ثم اعتمد. لا تُرسل مسودات للعملاء. يمكنك إيقاف الإتاحة بإعادة حفظ مسودة أو حذف الخريطة.

## محرك اقتراح المقاطع
ليس جزءًا من Worker؛ يُشغَّل على خادم تحليل مستقل بملفات محلية مصرح بها، ولا يرفع الفيديو إلى طرف آخر. يعتمد حاليًا على مصنف NSFW بصري محلي (https://huggingface.co/Falconsai/nsfw_image_detection) لعزل **مرشحات** محتوى البالغين، وملف SRT اختياري مع قائمة كلمات يحددها المحرر. لا يُحدد الأحكام الدينية من تلقاء نفسه، ولا يتعرف بدقة على كل أنواع المشاهد، ولا يعالج مسارات صوتية بلا ترجمة. يحتاج مراجعة كاملة؛ لا يعتمد النتائج تلقائياً. الفئة الافتراضية للمقترحات البصرية sexual لأغراض المراجعة، وليست تشخيصًا مضمونًا.

```bash
python -m venv .venv
source .venv/bin/activate
pip install torch transformers pillow
# FFmpeg وffprobe مطلوبان في النظام.
python panel/tools/safe_analyze.py sample-authorized.mp4 --authorized \
  --server-id 1 --key ep:123 --version 'review-cut-A' \
  --fps 2 --threshold .6 --output review.json
# اختياري: --srt source.srt --keywords reviewer-keywords.txt
```
استورد review.json كمسودة في اللوحة. الأرقام السابقة أمثلة فقط ولا تخص Game of Thrones. لا يوجد ملف أو خريطة حقيقية لمسلسل Game of Thrones في الحزمة.

## الحدود الأمنية والتقنية
- تعتمد هوية النسخة على السيرفر المحقق ومعرّف البث ومدة النسخة (سماح 250ms)، ووصف المراجعة. هذا لا يكشف كل تبديل لنسخة أخرى مساوية في المدة أو تعديل المصدر بعد النشر. يحتاج إصدار إنتاج إلى بصمة محتوى موثوقة وسياسة إبطال عند تغيّر المادة.
- التنفيذ التجريبي يستخدم Android Media3 وقراءة الموضع كل 50ms، مع هامش قبل المقطع وبعده وتغطية مؤقتة. لا ضمان لتنقية كل إطار عند تأخر الخيط أو فك الترميز. يتطلب اختبارًا فعليًا على أجهزة TV ومصادر قابلة للتقديم قبل الوعد بمشاهدة آمنة.
- يتخطى كل نطاق معتمد (بما فيه الألفاظ) بدلاً من كتمها وحدها، حتى لا يظهر اللفظ من الترجمة. لم ننفذ اختيار الفئات لكل عميل أو فلترة البث المباشر أو النسخ المجمعة أو الضبط الدائم.
- لا ينقل محتوى محميًا، أو يفتح خدمة غير مرخصة، أو يغير التطبيق المنشور. خرائط المشاهد نصية منفصلة.
- السجلات الجديدة في قاعدة اللوحة تضبط حسب السيرفر؛ قراءة الخريطة مشروطة بمستخدم مفعل وغير منتهي، وتعديلها محصور في جلسة المدير. لا تخزن روابط فيديو أو بيانات عملاء داخل الخرائط.

## Tests and handoff
```bash
cd panel && npm test
cd tools && python -m unittest -v test_safe_analyze
cd ../.. && RAJA_EXPERIMENTAL=1 RAJA_TEST_NAME=safe ./gradlew :app:assembleDebug :app:testDebugUnitTest
```
Tested: 2 new endpoint tests (access, draft, publishing, revocation, server isolation, malformed time bounds), existing panel tests (19), 2 Python candidate/merging tests, 2 Kotlin/JVM interval tests.
Full Android build and actual playback must be verified; local Gradle initially failed resolving com.android.application 8.7.3. Vision inference with actual footage has not been tested or run. Test workflow must use a local/staging panel and an authorized media sample; do not upload the debug APK as a production update. First validate timeline, seek behavior (including resume/skip at start and tail), correct frame/audio, speed, unsupported cut, server errors and next-episode safety. Preserve production app and server.

