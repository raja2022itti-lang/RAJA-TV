package com.raja.sadu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

val io = Executors.newFixedThreadPool(3)
val uiHandler = Handler(Looper.getMainLooper())

fun httpGet(url: String, timeout: Int = 15000): ByteArray? = try {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = timeout
    c.readTimeout = timeout
    c.instanceFollowRedirects = true
    c.setRequestProperty("User-Agent", "RAJA-OS")
    if (c.responseCode in 200..299) c.inputStream.use { it.readBytes() } else null
} catch (e: Exception) {
    null
}

/** A favourite club: ESPN team id, the name to show, and its logo link. */
data class Club(val id: String, val name: String, val logo: String, val en: String)

/** A match of today's schedule, ready to show. */
class Match(
    val id: String, val home: String, val away: String, val homeLogo: String, val awayLogo: String,
    val comp: String, val code: String, val ko: Long, val live: Boolean, val done: Boolean, val score: String, val tbd: Boolean,
)

/** The next match of a club, ready to show. */
class Fixture(val club: Club, val opponent: String, val competition: String, val ko: Long, val tbd: Boolean, val live: Boolean)

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("raja", Context.MODE_PRIVATE)

    fun clubs(c: Context): List<Club> {
        val a = try { JSONArray(p(c).getString("clubs", "[]")) } catch (e: Exception) { JSONArray() }
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Club(o.optString("i"), o.optString("n"), o.optString("lg"), o.optString("en"))
        }
    }

    fun setClubs(c: Context, list: List<Club>) {
        val a = JSONArray()
        for (k in list.take(4)) a.put(JSONObject().put("i", k.id).put("n", k.name).put("lg", k.logo).put("en", k.en))
        p(c).edit().putString("clubs", a.toString()).apply()
    }

    /** شكل الواجهة (0 = السدو, 1–18). */
    fun theme(c: Context): Int = 0
    fun setTheme(c: Context, id: Int) { p(c).edit().putInt("theme", id).commit() }
    /** توزيع التطبيقات chosen by the user; -1 = the look's own layout. */
    fun layoutChoice(c: Context): Int = 0
    fun setLayoutChoice(c: Context, no: Int) { p(c).edit().putInt("layout2", no).commit() }
    /** The layout actually shown. */
    fun layout(c: Context): Int = layoutChoice(c).let { if (it >= 0) it else theme(c) }
    fun setLayout(c: Context, no: Int) = setLayoutChoice(c, no)

    /** The user's own order of apps (package names). */
    fun order(c: Context): List<String> = p(c).getString("order", "").orEmpty().split(',').filter { it.isNotBlank() }
    fun setOrder(c: Context, list: List<String>) { p(c).edit().putString("order", list.joinToString(",")).commit() }

    /** The gallery design shown as the home screen ("" = the usual looks). */
    /** The chosen design. A design that no longer exists (or none) moves to «مدرج بلباو»; order and settings stay. */
    fun scene(c: Context): String {
        val k = p(c).getString("scene", "").orEmpty()
        if (Scenes.of(k) != null) return k
        p(c).edit().putString("scene", Scenes.DEFAULT).apply()
        return Scenes.DEFAULT
    }
    fun setScene(c: Context, key: String) { p(c).edit().putString("scene", key).commit() }

    /** Screen fitting for this TV: size (0.80–1.00) and shifts in reference pixels; applies to every look. */
    fun calScale(c: Context): Float = p(c).getFloat("calS", 1f)
    fun calX(c: Context): Int = p(c).getInt("calX", 0)
    fun calY(c: Context): Int = p(c).getInt("calY", 0)
    fun setCal(c: Context, s: Float, x: Int, y: Int) { p(c).edit().putFloat("calS", s).putInt("calX", x).putInt("calY", y).commit() }

    fun hideSystem(c: Context): Boolean = p(c).getBoolean("hideSystem", false)
    fun setHideSystem(c: Context, on: Boolean) { p(c).edit().putBoolean("hideSystem", on).commit() }

    fun favourites(c: Context): List<String> =
        p(c).getString("favs", "").orEmpty().split(',').filter { it.isNotBlank() }
    /** Adds or removes an app; true when it is now a favourite. */
    fun toggleFavourite(c: Context, pkg: String): Boolean {
        val list = favourites(c).toMutableList()
        val added = if (list.remove(pkg)) false else { list.add(pkg); true }
        p(c).edit().putString("favs", list.joinToString(",")).commit()
        return added
    }

    fun city(c: Context): Int = p(c).getInt("city", 0).coerceIn(0, Cities.list.size - 1)
    fun setCity(c: Context, i: Int) = p(c).edit().putInt("city", i).apply()
}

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

/** Match schedule (ESPN, refreshed every 6 hours by RAJA's schedule job; Israel's matches are already left out). */
object Schedule {
    private const val URL_ = "https://github.com/raja2022itti-lang/-Download/releases/download/schedule/schedule.json"
    private const val MAX_AGE = 3 * 3600_000L

    @Volatile private var data: JSONObject? = null
    @Volatile private var loadedAt = 0L
    private var teamAr: JSONObject? = null
    private var compAr: JSONObject? = null

    private fun names(c: Context) {
        if (teamAr != null) return
        try {
            val o = JSONObject(c.assets.open("names.json").bufferedReader().readText())
            teamAr = o.getJSONObject("t")
            compAr = o.getJSONObject("c")
        } catch (e: Exception) {
            teamAr = JSONObject(); compAr = JSONObject()
        }
    }

    fun teamName(t: JSONObject): String {
        val n = t.optString("n")
        val ar = teamAr ?: return n
        return ar.optString(n).ifEmpty { ar.optString(t.optString("s")).ifEmpty { n } }
    }

    private fun blocked(m: JSONObject): Boolean {
        val txt = (m.optString("l") + " " + m.optJSONObject("h")?.optString("n") + " " + m.optJSONObject("a")?.optString("n")).lowercase()
        return txt.contains("israel") || txt.startsWith("isr.") || txt.contains("إسرائيل")
    }

    /** Loads the schedule (cache first, then the network when it is older than 3 hours). Call off the main thread. */
    fun load(c: Context, force: Boolean = false): JSONObject? {
        names(c)
        val f = File(c.filesDir, "schedule.json")
        if (data == null && f.exists()) {
            try { data = JSONObject(f.readText()); loadedAt = f.lastModified() } catch (e: Exception) {}
        }
        if (force || data == null || System.currentTimeMillis() - loadedAt > MAX_AGE) {
            val b = httpGet(URL_, 30000)
            if (b != null) {
                try {
                    val o = JSONObject(String(b))
                    data = o
                    loadedAt = System.currentTimeMillis()
                    f.writeBytes(b)
                } catch (e: Exception) {}
            }
        }
        return data
    }

    /** Every club in the schedule, for the search in Settings. */
    fun clubs(c: Context): List<Club> {
        val d = load(c) ?: return emptyList()
        val ms = d.optJSONArray("m") ?: return emptyList()
        val seen = LinkedHashMap<String, Club>()
        for (k in 0 until ms.length()) {
            val m = ms.getJSONObject(k)
            if (blocked(m)) continue
            for (side in arrayOf("h", "a")) {
                val t = m.optJSONObject(side) ?: continue
                val id = t.optString("i")
                if (id.isEmpty() || seen.containsKey(id)) continue
                seen[id] = Club(id, teamName(t), t.optString("lg"), t.optString("n"))
            }
        }
        return seen.values.toList()
    }

    /** The next (or live) match of each club, in the order the clubs were chosen. */
    fun fixtures(c: Context, clubs: List<Club>): List<Fixture> {
        val d = load(c) ?: return emptyList()
        val ms = d.optJSONArray("m") ?: return emptyList()
        val leagues = d.optJSONObject("leagues")
        val now = System.currentTimeMillis()
        val out = ArrayList<Fixture>()
        for (club in clubs) {
            var best: JSONObject? = null
            for (k in 0 until ms.length()) {
                val m = ms.getJSONObject(k)
                val st = m.optString("st")
                if (st == "post" || blocked(m)) continue
                val home = m.optJSONObject("h") ?: continue
                val away = m.optJSONObject("a") ?: continue
                if (home.optString("i") != club.id && away.optString("i") != club.id) continue
                val ko = m.optLong("ko")
                // A match that should be over by now (and was not marked live) gives way to the next one.
                if (st != "in" && ko < now - 150 * 60_000L) continue
                if (best == null || ko < best.optLong("ko")) best = m
            }
            val m = best ?: continue
            val isHome = m.getJSONObject("h").optString("i") == club.id
            val opp = m.getJSONObject(if (isHome) "a" else "h")
            val code = m.optString("l")
            val comp = compAr?.optString(code).orEmpty().ifEmpty { leagues?.optJSONObject(code)?.optString("n").orEmpty().ifEmpty { code } }
            val tbd = m.optString("d").contains("TBD", ignoreCase = true)
            out.add(Fixture(club, teamName(opp), comp, m.optLong("ko"), tbd, m.optString("st") == "in"))
        }
        return out
    }

    private val TOP = listOf(
        "uefa.champions", "ksa.1", "eng.1", "esp.1", "ita.1", "ger.1", "fra.1", "afc.champions", "ksa.kings_cup",
        "uefa.europa", "fifa.cwc", "fifa.worldq.afc", "eng.fa", "esp.copa_del_rey", "uefa.europa.conf", "ksa.2",
    )

    private fun rank(code: String): Int = TOP.indexOf(code).let { if (it < 0) 100 else it }

    /**
     * Matches of today (Saudi time), the most important competitions first. With [days] > 0, the next days
     * are included too (used for the Champions League nights).
     */
    fun today(c: Context, onlyCode: String? = null, days: Int = 0, offset: Int = 0): List<Match> {
        val d = load(c) ?: return emptyList()
        val ms = d.optJSONArray("m") ?: return emptyList()
        val leagues = d.optJSONObject("leagues")
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val start = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis + offset * 86400_000L
        val end = start + (days + 1) * 86400_000L
        val out = ArrayList<Match>()
        for (k in 0 until ms.length()) {
            val m = ms.getJSONObject(k)
            if (blocked(m)) continue
            val ko = m.optLong("ko")
            if (ko < start || ko >= end) continue
            val code = m.optString("l")
            if (onlyCode != null && code != onlyCode) continue
            val h = m.optJSONObject("h") ?: continue
            val a = m.optJSONObject("a") ?: continue
            val st = m.optString("st")
            val comp = compAr?.optString(code).orEmpty().ifEmpty { leagues?.optJSONObject(code)?.optString("n").orEmpty().ifEmpty { code } }
            val score = if (st == "pre") "" else Ui.ar(m.optString("hs")) + " - " + Ui.ar(m.optString("as"))
            out.add(Match(m.optString("id"), teamName(h), teamName(a), h.optString("lg"), a.optString("lg"), comp, code, ko,
                st == "in", st == "post", score, m.optString("d").contains("TBD", ignoreCase = true)))
        }
        return out.sortedWith(compareBy<Match>({ rank(it.code) }, { it.ko }))
    }

    private val EURO = setOf("eng.1", "esp.1", "ita.1", "ger.1", "fra.1", "por.1", "ned.1")

    /**
     * Matches for a gallery design: Saturday or Sunday of the European leagues, Champions League on Tuesday and
     * Wednesday (the next such day, Saudi time), or today's matches for the city designs.
     */
    fun forScene(c: Context, kind: Int): List<Match> {
        if (kind == 0) return today(c)
        val (codes, days) = when (kind) {
            1 -> EURO to setOf(Calendar.SATURDAY)
            2 -> EURO to setOf(Calendar.SUNDAY)
            else -> setOf("uefa.champions") to setOf(Calendar.TUESDAY, Calendar.WEDNESDAY)
        }
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        for (off in 0..7) {
            val day = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_MONTH, off) }
            if (day.get(Calendar.DAY_OF_WEEK) !in days) continue
            val list = today(c, offset = off).filter { it.code in codes }
            if (list.any { !it.done }) return list
        }
        return emptyList()
    }

    /** Arabic search key: no "ال", hamza forms and taa marbuta folded, lower case for Latin names. */
    fun key(s: String): String = s.lowercase()
        .replace(Regex("[أإآ]"), "ا").replace('ة', 'ه').replace('ى', 'ي')
        .replace(Regex("(^|\\s)ال"), "$1").replace(Regex("[^\\p{L}\\p{N} ]"), "").trim()
}

/** Club logos, kept in memory and on disk. */
object Logos {
    private val mem = LruCache<String, Bitmap>(64)
    fun into(v: ImageView, url: String) {
        v.tag = url
        if (url.isEmpty()) return
        mem.get(url)?.let { v.setImageBitmap(it); return }
        io.execute {
            val f = File(v.context.cacheDir, "lg_" + url.hashCode() + ".png")
            val bytes = if (f.exists()) f.readBytes() else httpGet(url)?.also { f.writeBytes(it) }
            val b = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } ?: return@execute
            mem.put(url, b)
            uiHandler.post { if (v.tag == url) v.setImageBitmap(b) }
        }
    }
}

object Dates {
    private val DAYS = arrayOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val HIJRI = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    fun day(c: Calendar): String = DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]

    /** «السبت ١٨ جمادى الآخرة ١٤٤٨ هـ» from the Umm al-Qura calendar. */
    fun hijri(now: Long = System.currentTimeMillis()): String {
        val g = Calendar.getInstance().apply { timeInMillis = now }
        val h = IslamicCalendar(ULocale("ar@calendar=islamic-umalqura"))
        h.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        h.timeInMillis = now
        return day(g) + " " + Ui.ar(h.get(IslamicCalendar.DAY_OF_MONTH)) + " " +
            HIJRI[h.get(IslamicCalendar.MONTH)] + " " + Ui.ar(h.get(IslamicCalendar.YEAR)) + " هـ"
    }

    fun isRamadan(now: Long = System.currentTimeMillis()): Boolean {
        val h = IslamicCalendar(ULocale("ar@calendar=islamic-umalqura"))
        h.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        h.timeInMillis = now
        return h.get(IslamicCalendar.MONTH) == 8
    }

    /** «٨:٤٥» (12-hour) or «٢٠:٤٥», following the TV's setting. */
    fun clock(ctx: Context, c: Calendar = Calendar.getInstance(), western: Boolean = false): String {
        val h = c.get(Calendar.HOUR_OF_DAY)
        val hh = if (android.text.format.DateFormat.is24HourFormat(ctx)) h else (if (h % 12 == 0) 12 else h % 12)
        val t = hh.toString().padStart(if (western) 2 else 1, '0') + ":" + c.get(Calendar.MINUTE).toString().padStart(2, '0')
        return if (western) t else Ui.ar(t)
    }

    private val MONTHS = arrayOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    /** «الأربعاء، 15 يناير» as in the designs. */
    fun gregorian(c: Calendar = Calendar.getInstance()): String =
        day(c) + "، " + c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)]

    /** Saudi time, e.g. «٩:٠٠ م». */
    fun riyadhTime(ms: Long): String {
        val c = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply { timeInMillis = ms }
        val h = c.get(Calendar.HOUR_OF_DAY)
        val hh = if (h % 12 == 0) 12 else h % 12
        return Ui.ar(hh.toString() + ":" + c.get(Calendar.MINUTE).toString().padStart(2, '0')) + if (h < 12) " ص" else " م"
    }

    /** «21:00», Saudi time, as in the designs. */
    fun hhmm(ms: Long): String {
        val c = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply { timeInMillis = ms }
        return c.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0') + ":" + c.get(Calendar.MINUTE).toString().padStart(2, '0')
    }

    /** «اليوم» / «غدًا» / the weekday, by Saudi time. */
    fun riyadhDay(ms: Long): String {
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val c = Calendar.getInstance(tz).apply { timeInMillis = ms }
        val n = Calendar.getInstance(tz)
        val dc = c.get(Calendar.YEAR) * 400 + c.get(Calendar.DAY_OF_YEAR)
        val dn = n.get(Calendar.YEAR) * 400 + n.get(Calendar.DAY_OF_YEAR)
        return when {
            dc == dn -> "اليوم"
            dc == dn + 1 || (c.get(Calendar.DAY_OF_YEAR) == 1 && c.get(Calendar.YEAR) == n.get(Calendar.YEAR) + 1 && n.get(Calendar.MONTH) == 11 && n.get(Calendar.DAY_OF_MONTH) == 31) -> "غدًا"
            else -> day(c) + " " + Ui.ar(c.get(Calendar.DAY_OF_MONTH)) + "/" + Ui.ar(c.get(Calendar.MONTH) + 1)
        }
    }

    fun greeting(): String {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (h in 4..11) "صباح الخير، رجا" else "مساء الخير، رجا"
    }
}

/** Prayer times, Umm al-Qura method: Fajr at 18.5°, Isha 90 minutes after Maghrib (120 in Ramadan). */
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
        val isha = maghrib + if (Dates.isRamadan(day.timeInMillis)) 2.0 else 1.5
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

    private fun fmt(hours: Double): String {
        val total = Math.round(hours * 60).toInt()
        val h = (total / 60) % 24
        val m = total % 60
        val hh = if (h % 12 == 0) 12 else h % 12
        return Ui.ar(hh.toString() + ":" + m.toString().padStart(2, '0')) + if (h < 12) " ص" else " م"
    }
}

/** Current weather from Open-Meteo (no key needed). */
object Weather {
    @Volatile var text = ""
    @Volatile private var at = 0L
    @Volatile private var cityAt = -1

    fun refresh(c: Context) {
        val ci = Prefs.city(c)
        if (ci == cityAt && System.currentTimeMillis() - at < 30 * 60_000L) return
        val city = Cities.list[ci]
        val b = httpGet("https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lng}&current=temperature_2m,weather_code&timezone=auto") ?: return
        try {
            val cur = JSONObject(String(b)).getJSONObject("current")
            val t = Math.round(cur.getDouble("temperature_2m")).toInt()
            text = city.name + " " + Ui.ar(t) + "° " + describe(cur.optInt("weather_code"))
            at = System.currentTimeMillis()
            cityAt = ci
        } catch (e: Exception) {}
    }

    private fun describe(code: Int): String = when (code) {
        0 -> "صحو"
        1, 2 -> "غائم جزئيًا"
        3 -> "غائم"
        45, 48 -> "ضباب"
        in 51..57 -> "رذاذ"
        in 61..67, in 80..82 -> "مطر"
        in 71..77, 85, 86 -> "ثلج"
        in 95..99 -> "عواصف رعدية"
        else -> ""
    }
}

/** Hadith of the day: short authentic hadiths from Sahih al-Bukhari and Sahih Muslim, with the hadith number. */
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
