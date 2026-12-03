package com.raja.lite

import android.content.Context
import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

// Prayer times (Umm al-Qura angles), cities, verses and hadith: the same as RAJA OS Sadu.

object Cities {
    class City(val name: String, val lat: Double, val lng: Double)
    val list = listOf(
        City("الرياض", 24.7136, 46.6753), City("جدة", 21.4858, 39.1925), City("مكة المكرمة", 21.3891, 39.8579),
        City("المدينة المنورة", 24.5247, 39.5692), City("الدمام", 26.4207, 50.0888), City("الخبر", 26.2172, 50.1971),
        City("الأحساء", 25.3833, 49.5864), City("الطائف", 21.2703, 40.4158), City("بريدة", 26.3260, 43.9750),
        City("حائل", 27.5114, 41.7208), City("تبوك", 28.3835, 36.5662), City("أبها", 18.2164, 42.5053),
        City("خميس مشيط", 18.3000, 42.7333), City("جازان", 16.8892, 42.5511), City("نجران", 17.5656, 44.2289),
    )
}

object Prayer {
    val NAMES = arrayOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")

    private fun rad(d: Double) = d * Math.PI / 180.0
    private fun deg(r: Double) = r * 180.0 / Math.PI
    private fun fix(a: Double, b: Double): Double { val x = a - b * floor(a / b); return if (x < 0) x + b else x }

    /** Times of the day as hours of local time (fajr, sunrise, dhuhr, asr, maghrib, isha). */
    fun times(day: Calendar, lat: Double, lng: Double): DoubleArray {
        val tz = day.timeZone.getOffset(day.timeInMillis) / 3600_000.0
        var y = day.get(Calendar.YEAR); var m = day.get(Calendar.MONTH) + 1
        val d = day.get(Calendar.DAY_OF_MONTH)
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0); val b = 2 - a + floor(a / 4.0)
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5 - lng / (15.0 * 24.0)

        fun sun(t: Double): DoubleArray {
            val dd = jd + t - 2451545.0
            val g = fix(357.529 + 0.98560028 * dd, 360.0)
            val q = fix(280.459 + 0.98564736 * dd, 360.0)
            val l = fix(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)), 360.0)
            val e = 23.439 - 0.00000036 * dd
            val ra = fix(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0, 24.0)
            val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
            val eqt = q / 15.0 - ra
            return doubleArrayOf(decl, eqt)
        }
        fun noon(t: Double) = fix(12 - sun(t)[1], 24.0)
        fun angleTime(angle: Double, t: Double, ccw: Boolean): Double {
            val decl = sun(t)[0]
            val n = noon(t)
            val v = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) / (cos(rad(decl)) * cos(rad(lat)))
            val tt = deg(acos(v.coerceIn(-1.0, 1.0))) / 15.0
            return n + if (ccw) -tt else tt
        }
        fun asrTime(t: Double): Double {
            val decl = sun(t)[0]
            val angle = -deg(atan(1.0 / (1.0 + tan(rad(abs(lat - decl))))))
            return angleTime(angle, t, false)
        }
        val adj = tz - lng / 15.0
        val fajr = angleTime(18.5, 5 / 24.0, true) + adj
        val sunrise = angleTime(0.833, 6 / 24.0, true) + adj
        val dhuhr = noon(12 / 24.0) + adj
        val asr = asrTime(13 / 24.0) + adj
        val maghrib = angleTime(0.833, 18 / 24.0, false) + adj
        val isha = maghrib + if (Lite.isRamadan(day.timeInMillis)) 2.0 else 1.5
        return doubleArrayOf(fajr, sunrise, dhuhr, asr, maghrib, isha)
    }

    /** The next prayer after now: name, «٣:١٢ م», minutes left. Sunrise is skipped. */
    fun next(lat: Double, lng: Double): Triple<String, String, Int> {
        val now = Calendar.getInstance()
        val nowH = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0
        val t = times(now, lat, lng)
        for (i in t.indices) {
            if (i == 1) continue
            if (t[i] > nowH) return Triple(NAMES[i], fmt(t[i]), ((t[i] - nowH) * 60).toInt())
        }
        val tomorrow = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val f = times(tomorrow, lat, lng)[0]
        return Triple(NAMES[0], fmt(f), ((24 - nowH + f) * 60).toInt())
    }

    fun fmt(hours: Double): String {
        val total = Math.round(hours * 60).toInt()
        val h = (total / 60) % 24
        val m = total % 60
        val hh = if (h % 12 == 0) 12 else h % 12
        return Lite.ar(hh.toString() + ":" + m.toString().padStart(2, '0')) + if (h < 12) " ص" else " م"
    }
}

object Hadith {
    class Item(val text: String, val source: String)
    val list = listOf(
        Item("الكلمة الطيبة صدقة", "صحيح البخاري ٢٩٨٩"),
        Item("إنما الأعمال بالنيات", "صحيح البخاري ١"),
        Item("الدين النصيحة", "صحيح مسلم ٥٥"),
        Item("من كان يؤمن بالله واليوم الآخر فليقل خيرًا أو ليصمت", "صحيح البخاري ٦٠١٨"),
        Item("لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه", "صحيح البخاري ١٣"),
        Item("المسلم من سلم المسلمون من لسانه ويده", "صحيح البخاري ١٠"),
        Item("الطهور شطر الإيمان", "صحيح مسلم ٢٢٣"),
        Item("من سلك طريقًا يلتمس فيه علمًا سهّل الله له به طريقًا إلى الجنة", "صحيح مسلم ٢٦٩٩"),
        Item("خيركم من تعلّم القرآن وعلّمه", "صحيح البخاري ٥٠٢٧"),
        Item("لا تغضب", "صحيح البخاري ٦١١٦"),
        Item("يسّروا ولا تعسّروا، وبشّروا ولا تنفّروا", "صحيح البخاري ٦٩"),
        Item("من لا يَرحم لا يُرحم", "صحيح البخاري ٥٩٩٧"),
        Item("إن الله لا ينظر إلى صوركم وأموالكم، ولكن ينظر إلى قلوبكم وأعمالكم", "صحيح مسلم ٢٥٦٤"),
        Item("كل معروف صدقة", "صحيح البخاري ٦٠٢١"),
        Item("ليس الشديد بالصُّرَعة، إنما الشديد الذي يملك نفسه عند الغضب", "صحيح البخاري ٦١١٤"),
        Item("أحب الأعمال إلى الله أدومها وإن قلّ", "صحيح البخاري ٦٤٦٤"),
        Item("الحياء من الإيمان", "صحيح البخاري ٢٤"),
        Item("إن الله رفيق يحب الرفق في الأمر كله", "صحيح البخاري ٦٩٢٧"),
        Item("من دلّ على خير فله مثل أجر فاعله", "صحيح مسلم ١٨٩٣"),
        Item("المؤمن للمؤمن كالبنيان يشد بعضه بعضًا", "صحيح البخاري ٤٨١"),
        Item("من يرد الله به خيرًا يفقّهه في الدين", "صحيح البخاري ٧١"),
        Item("لا تحقرنّ من المعروف شيئًا، ولو أن تلقى أخاك بوجه طلق", "صحيح مسلم ٢٦٢٦"),
        Item("ما نقصت صدقة من مال", "صحيح مسلم ٢٥٨٨"),
        Item("إن الصدق يهدي إلى البر، وإن البر يهدي إلى الجنة", "صحيح البخاري ٦٠٩٤"),
        Item("إن الله طيب لا يقبل إلا طيبًا", "صحيح مسلم ١٠١٥"),
        Item("لا يدخل الجنة قاطع", "صحيح مسلم ٢٥٥٦"),
    )

    fun today(): Item {
        val c = Calendar.getInstance()
        return list[(c.get(Calendar.YEAR) * 366 + c.get(Calendar.DAY_OF_YEAR)) % list.size]
    }
}

object Faith {
    @Volatile var leftHome = false

    class Ayah(val text: String, val ref: String)

    // Short verses, plain Arabic text, with the sura and verse number.
    val ayat = listOf(
        Ayah("فإن مع العسر يسرا", "الشرح ٥"),
        Ayah("إن مع العسر يسرا", "الشرح ٦"),
        Ayah("ألا بذكر الله تطمئن القلوب", "الرعد ٢٨"),
        Ayah("وقل رب زدني علما", "طه ١١٤"),
        Ayah("رب اشرح لي صدري", "طه ٢٥"),
        Ayah("إن الله مع الصابرين", "البقرة ١٥٣"),
        Ayah("فاذكروني أذكركم واشكروا لي ولا تكفرون", "البقرة ١٥٢"),
        Ayah("لا يكلف الله نفسا إلا وسعها", "البقرة ٢٨٦"),
        Ayah("وإذا سألك عبادي عني فإني قريب", "البقرة ١٨٦"),
        Ayah("وقولوا للناس حسنا", "البقرة ٨٣"),
        Ayah("وما توفيقي إلا بالله", "هود ٨٨"),
        Ayah("واصبر فإن الله لا يضيع أجر المحسنين", "هود ١١٥"),
        Ayah("ومن يتوكل على الله فهو حسبه", "الطلاق ٣"),
        Ayah("وهو معكم أين ما كنتم", "الحديد ٤"),
        Ayah("إن الله لا يضيع أجر المحسنين", "التوبة ١٢٠"),
        Ayah("ادعوني أستجب لكم", "غافر ٦٠"),
        Ayah("ولسوف يعطيك ربك فترضى", "الضحى ٥"),
        Ayah("قل هو الله أحد", "الإخلاص ١"),
        Ayah("الحمد لله رب العالمين", "الفاتحة ٢"),
        Ayah("وتعاونوا على البر والتقوى", "المائدة ٢"),
        Ayah("والله يحب المحسنين", "آل عمران ١٣٤"),
        Ayah("حسبنا الله ونعم الوكيل", "آل عمران ١٧٣"),
        Ayah("فاصبر صبرا جميلا", "المعارج ٥"),
        Ayah("وأن ليس للإنسان إلا ما سعى", "النجم ٣٩"),
        Ayah("إن أكرمكم عند الله أتقاكم", "الحجرات ١٣"),
        Ayah("وربك الغفور ذو الرحمة", "الكهف ٥٨"),
        Ayah("ورحمتي وسعت كل شيء", "الأعراف ١٥٦"),
        Ayah("والآخرة خير وأبقى", "الأعلى ١٧"),
        Ayah("ففروا إلى الله", "الذاريات ٥٠"),
    )

    private fun p(c: Context) = c.getSharedPreferences("faith", Context.MODE_PRIVATE)

    private fun order(c: Context, key: String, n: Int): List<Int> {
        val saved = p(c).getString(key, "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }
        if (saved.size == n && saved.toSet().size == n) return saved
        val o = (0 until n).shuffled()
        p(c).edit().putString(key, o.joinToString(",")).apply()
        return o
    }

    /** The pair shown now (stays the same while the user reads and moves around). */
    fun current(c: Context): Pair<Ayah, Hadith.Item> {
        val i = p(c).getInt("pos", 0)
        val ao = order(c, "aorder", ayat.size); val ho = order(c, "horder", Hadith.list.size)
        return ayat[ao[i % ayat.size]] to Hadith.list[ho[i % Hadith.list.size]]
    }

    /** Called once each time the user returns home from an app: the next pair; a fresh shuffle after a full round. */
    fun advance(c: Context) {
        val n = p(c).getInt("pos", 0) + 1
        val e = p(c).edit().putInt("pos", n)
        if (n % ayat.size == 0) e.remove("aorder")
        if (n % Hadith.list.size == 0) e.remove("horder")
        e.apply()
    }

    /** Today's five prayers for the chosen city: names, times, and the index of the next one. */
    class Day(val city: String, val names: List<String>, val times: List<String>, val next: Int)

    fun prayers(c: Context): Day {
        val city = Cities.list[Prefs.city(c)]
        val now = Calendar.getInstance()
        val t = Prayer.times(now, city.lat, city.lng)
        val idx = intArrayOf(0, 2, 3, 4, 5)
        val nowH = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0
        val next = idx.indexOfFirst { t[it] > nowH }.let { if (it < 0) 0 else it }
        return Day(city.name, idx.map { Prayer.NAMES[it] }, idx.map { Prayer.fmt(t[it]) }, next)
    }
}
