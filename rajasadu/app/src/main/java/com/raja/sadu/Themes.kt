package com.raja.sadu

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * A look (شكل الواجهة): background, colours and the remote's selection frame. Independent of the app layout
 * (توزيع التطبيقات); each look has its own layout as the default.
 */
class Theme(
    val id: Int,
    val city: String,
    val sub: String,
    val bg: Int,          // 0 = the Sadu weave
    val accent: Int,
    val card: Int,
    val line: Int,
    val radius: Float,
    val frame: Float,     // selection frame width
    val veil: Float,
)

object Themes {
    private fun c(hex: Long) = hex.toInt()

    val list = listOf(
        Theme(0, "السدو", "الهوية الأصلية", 0, c(0xFFE6C06E), c(0xEB0E261B), c(0x40E6C06E), 24f, 5f, 0.42f),
        Theme(1, "الطائف", "مدينة الورد", R.drawable.bg_taif, c(0xFFF39AC4), c(0xE63A0E26), c(0x55F39AC4), 22f, 5f, 0.30f),
        Theme(2, "الدرعية", "طين وتاريخ", R.drawable.bg_diriyah, c(0xFFF0A24A), c(0xE6402614), c(0x55F0A24A), 6f, 5f, 0.30f),
        Theme(3, "أبها", "ضباب وجبال", R.drawable.bg_abha, c(0xFF7EE08A), c(0xE6163024), c(0x557EE08A), 20f, 5f, 0.25f),
        Theme(4, "الرياض", "العاصمة", R.drawable.bg_riyadh, c(0xFF4BE07A), c(0xE60A1426), c(0x554BE07A), 12f, 5f, 0.25f),
        Theme(5, "المدينة المنورة", "سكينة وضياء", R.drawable.bg_madinah, c(0xFF5FD38A), c(0xE60E2A20), c(0x555FD38A), 16f, 5f, 0.28f),
        Theme(6, "الأحساء", "واحة النخيل", R.drawable.bg_ahsa, c(0xFF8CE85A), c(0xE6122410), c(0x558CE85A), 14f, 5f, 0.28f),
        Theme(7, "العلا", "تاريخ وطبيعة", R.drawable.bg_ula, c(0xFFF2C25A), c(0xE6301810), c(0x55F2C25A), 18f, 5f, 0.28f),
        Theme(8, "حائل", "جبال أجا", R.drawable.bg_hail, c(0xFF5FE3D6), c(0xE62A1426), c(0x55C79BF2), 16f, 5f, 0.30f),
        Theme(9, "نجران", "أصالة الجنوب", R.drawable.bg_najran, c(0xFFF2C766), c(0xE6301C14), c(0x55F2C766), 14f, 5f, 0.30f),
        Theme(10, "تبوك", "صخور حسمى", R.drawable.bg_tabuk, c(0xFFFFC94A), c(0xE6281A10), c(0x55FFC94A), 16f, 5f, 0.30f),
        Theme(11, "الباحة", "غابات جبلية", R.drawable.bg_baha, c(0xFFF2C766), c(0xE6142218), c(0x55F2C766), 22f, 5f, 0.28f),
        Theme(12, "الطائف", "بتلات الورد", R.drawable.bg_taif, c(0xFFFFD27A), c(0xE6501434), c(0x55F39AC4), 40f, 5f, 0.25f),
        Theme(13, "أبها", "المدرّجات", R.drawable.bg_abha, c(0xFF6CF07A), c(0xE6182A1A), c(0x556CF07A), 14f, 5f, 0.25f),
        Theme(14, "العلا", "ممر الصخور", R.drawable.bg_ula, c(0xFFFFB24A), c(0xE6201410), c(0x55FFB24A), 16f, 5f, 0.25f),
        Theme(15, "جزر فرسان", "الجزر", R.drawable.bg_farasan, c(0xFF5FF0E0), c(0xE60A2A30), c(0x555FF0E0), 18f, 5f, 0.18f),
        Theme(16, "السبت الممتاز", "أجواء نهارية", R.drawable.bg_saturday, c(0xFFFFFFFF), c(0xE60C2E16), c(0x66FFFFFF), 6f, 4f, 0.30f),
        Theme(17, "الأحد الممتاز", "أمسيات الأحد", R.drawable.bg_sunday, c(0xFFFFB45A), c(0xE60C1430), c(0x55FFB45A), 14f, 5f, 0.20f),
        Theme(18, "ليالي دوري الأبطال", "ليلة الأبطال", R.drawable.bg_ucl, c(0xFFD6DEEA), c(0xE6081436), c(0x66D6DEEA), 16f, 5f, 0.18f),
    )

    /** The landmark photo of a city look (WebP in the app, so it shows without internet). */
    private val PHOTO = mapOf(
        1 to "taif", 2 to "diriyah", 3 to "abha", 4 to "riyadh", 5 to "madinah", 6 to "ahsa", 7 to "ula", 8 to "hail",
        9 to "najran", 10 to "tabuk", 11 to "baha", 12 to "taif", 13 to "abha", 14 to "ula", 15 to "farasan",
    )

    private fun photo(c: Context, id: Int): Int {
        val key = PHOTO[id] ?: return 0
        return c.resources.getIdentifier("photo_$key", "drawable", c.packageName)
    }

    fun of(id: Int): Theme = list.firstOrNull { it.id == id } ?: list[0]

    fun label(id: Int): String {
        val t = of(id)
        return Ui.ar(id.toString().padStart(2, '0')) + " · " + t.city + (if (id in 12..15) " | " + t.sub else "")
    }

    fun thumb(id: Int): Int = when (id) {
        1 -> R.drawable.design_01; 2 -> R.drawable.design_02; 3 -> R.drawable.design_03; 4 -> R.drawable.design_04
        5 -> R.drawable.design_05; 6 -> R.drawable.design_06; 7 -> R.drawable.design_07; 8 -> R.drawable.design_08
        9 -> R.drawable.design_09; 10 -> R.drawable.design_10; 11 -> R.drawable.design_11; 12 -> R.drawable.design_12
        13 -> R.drawable.design_13; 14 -> R.drawable.design_14; 15 -> R.drawable.design_15; 16 -> R.drawable.design_16
        17 -> R.drawable.design_17; 18 -> R.drawable.design_18
        else -> R.drawable.layout_00
    }

    /** The look's background, filling the screen (centre crop) under a dark veil for readable text. */
    fun background(c: Context, t: Theme): Drawable {
        if (t.bg == 0) return Ui.sadu(c, t.veil)
        val ph = photo(c, t.id)
        val b = BitmapFactory.decodeResource(c.resources, if (ph != 0) ph else t.bg)
        // With a landmark photo, darken only where the text and icons sit (top band and the lower rows).
        val photoMode = ph != 0
        return object : Drawable() {
            val p = Paint(Paint.FILTER_BITMAP_FLAG)
            val veil = Paint().apply { color = Color.argb(((if (photoMode) 0.06f else t.veil) * 255).toInt(), 0, 0, 0) }
            val top = Paint()
            val low = Paint()
            val src = Rect()
            val dst = RectF()
            override fun draw(canvas: Canvas) {
                val bw = b.width.toFloat(); val bh = b.height.toFloat()
                val r = bounds
                val s = maxOf(r.width() / bw, r.height() / bh)
                val sw = (r.width() / s).toInt(); val sh = (r.height() / s).toInt()
                src.set(((bw - sw) / 2).toInt(), ((bh - sh) / 2).toInt(), ((bw + sw) / 2).toInt(), ((bh + sh) / 2).toInt())
                dst.set(r)
                canvas.drawBitmap(b, src, dst, p)
                canvas.drawRect(r, veil)
                if (photoMode && t.id == 2) {
                    // Diriyah: the landmark shows through a mud arch on the left; the rest is earth-toned.
                    val w = r.width().toFloat(); val h = r.height().toFloat()
                    val arch = android.graphics.Path().apply {
                        val l = w * 0.03f; val rr = w * 0.44f; val top = h * 0.2f; val bot = h * 0.93f
                        moveTo(l, bot); lineTo(l, top + (rr - l) / 2); arcTo(RectF(l, top, rr, top + (rr - l)), 180f, 180f); lineTo(rr, bot); close()
                    }
                    val mask = android.graphics.Path().apply { addRect(RectF(r), android.graphics.Path.Direction.CW); addPath(arch); fillType = android.graphics.Path.FillType.EVEN_ODD }
                    canvas.drawPath(mask, Paint().apply { color = Color.argb(0xE8, 0x5A, 0x32, 0x18) })
                    canvas.drawPath(arch, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = w * 0.012f; color = Color.argb(0xFF, 0x9A, 0x62, 0x34) })
                }
                if (photoMode) {
                    val h = r.height().toFloat()
                    top.shader = android.graphics.LinearGradient(0f, 0f, 0f, h * 0.36f, Color.argb(0xC0, 0, 0, 0), Color.TRANSPARENT, android.graphics.Shader.TileMode.CLAMP)
                    canvas.drawRect(r.left.toFloat(), 0f, r.right.toFloat(), h * 0.36f, top)
                    low.shader = android.graphics.LinearGradient(0f, h * 0.5f, 0f, h, Color.TRANSPARENT, Color.argb(0xB0, 0, 0, 0), android.graphics.Shader.TileMode.CLAMP)
                    canvas.drawRect(r.left.toFloat(), h * 0.5f, r.right.toFloat(), h.toFloat(), low)
                }
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.OPAQUE
        }
    }
}
