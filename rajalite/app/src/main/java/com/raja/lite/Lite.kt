package com.raja.lite

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import android.util.TypedValue
import android.widget.TextView
import java.util.concurrent.Executors

val io: java.util.concurrent.ExecutorService = java.util.concurrent.ThreadPoolExecutor(2, 2, 20, java.util.concurrent.TimeUnit.SECONDS, java.util.concurrent.LinkedBlockingQueue<Runnable>()).apply { allowCoreThreadTimeOut(true) }

/** Small shared helpers: Arabic digits, sizes in design pixels (1920 wide), text and rounded boxes. */
object Lite {
    private const val AR = "٠١٢٣٤٥٦٧٨٩"
    fun ar(s: String): String = buildString { for (ch in s) append(if (ch in '0'..'9') AR[ch - '0'] else ch) }
    fun ar(n: Int) = ar(n.toString())

    var s = 1f
    fun init(c: Context) { s = c.resources.displayMetrics.widthPixels / 1920f }
    fun px(v: Int): Int = Math.round(v * s)
    fun px(v: Float): Float = v * s

    fun text(c: Context, size: Float, color: Int, bold: Boolean = false, serif: Boolean = false) = TextView(c).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size))
        setTextColor(color)
        typeface = Typeface.create(if (serif) "serif" else "sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        includeFontPadding = false
    }
    fun box(color: Int, radius: Float, stroke: Int = 0, strokeW: Float = 0f) = GradientDrawable().apply {
        setColor(color); cornerRadius = px(radius)
        if (strokeW > 0) setStroke(px(strokeW).toInt().coerceAtLeast(1), stroke)
    }

    fun isRamadan(now: Long = System.currentTimeMillis()): Boolean = hijri(now).get(IslamicCalendar.MONTH) == 8
    private fun hijri(now: Long) = IslamicCalendar(ULocale("ar@calendar=islamic-umalqura")).apply {
        calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA; timeInMillis = now
    }
    private val HMONTHS = arrayOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
    fun hijriText(now: Long = System.currentTimeMillis()): String {
        val h = hijri(now)
        return ar(h.get(IslamicCalendar.DAY_OF_MONTH)) + " " + HMONTHS[h.get(IslamicCalendar.MONTH)] + " " + ar(h.get(IslamicCalendar.YEAR)) + " هـ"
    }

    val WHITE = Color.WHITE
    val SOFT = Color.argb(0xB0, 255, 255, 255)
    val FAINT = Color.argb(0x70, 255, 255, 255)
}

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("lite", Context.MODE_PRIVATE)
    fun city(c: Context): Int = p(c).getInt("city", 1).coerceIn(0, Cities.list.size - 1)   // جدة
    fun setCity(c: Context, i: Int) = p(c).edit().putInt("city", i).apply()

    fun order(c: Context): List<String> = p(c).getString("order", "").orEmpty().split(',').filter { it.isNotEmpty() }
    fun setOrder(c: Context, l: List<String>) = p(c).edit().putString("order", l.joinToString(",")).apply()

    /** Factory apps to stop; null until the user (or the first run) has chosen. */
    fun stopList(c: Context): Set<String>? = p(c).getString("stop", null)?.split(',')?.filter { it.isNotEmpty() }?.toSet()
    fun setStopList(c: Context, s: Set<String>) = p(c).edit().putString("stop", s.joinToString(",")).apply()
    fun autoStop(c: Context) = p(c).getBoolean("auto", true)
    fun setAutoStop(c: Context, on: Boolean) = p(c).edit().putBoolean("auto", on).apply()
    fun lastStop(c: Context) = p(c).getLong("laststop", 0L)
    fun setLastStop(c: Context, t: Long, n: Int) = p(c).edit().putLong("laststop", t).putInt("laststopn", n).apply()
    fun lastStopCount(c: Context) = p(c).getInt("laststopn", 0)
    /** Apps RAJA OS Lite turned off, so «رجّع الكل» knows what to turn back on. */
    fun disabled(c: Context): Set<String> = p(c).getString("disabled", "").orEmpty().split(',').filter { it.isNotEmpty() }.toSet()
    fun addDisabled(c: Context, pkg: String) = p(c).edit().putString("disabled", (disabled(c) + pkg).joinToString(",")).apply()
    fun removeDisabled(c: Context, pkg: String) = p(c).edit().putString("disabled", (disabled(c) - pkg).joinToString(",")).apply()
    fun adBlock(c: Context) = p(c).getBoolean("adblock", false)
    fun setAdBlock(c: Context, on: Boolean) = p(c).edit().putBoolean("adblock", on).apply()
}
