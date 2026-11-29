package com.raja.sadu

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.raja.sadu.MainActivity.App
import kotlin.math.abs

/** The 11 app layouts of Settings → المظهر → توزيع التطبيقات (0 is the original row). */
object Layouts {
    class Option(val no: Int, val name: String, val desc: String)

    val options = listOf(Option(0, "السدو", "صف تطبيقاتي مع زر كل التطبيقات"))

    fun thumb(no: Int): Int = R.drawable.layout_00

    fun label(no: Int): String = Ui.ar(no.toString().padStart(2, '0')) + " · " + (options.firstOrNull { it.no == no }?.name ?: "")

    /** Builds the apps area for a layout. The returned view carries contentDescription "layout:NN". */
    fun build(a: MainActivity, no: Int, apps: List<App>, today: List<Match>): View {
        val v: View = row(a, apps, 8, 380, 170, title = "تطبيقاتي")
        // A plain holder carries the layout's name, so a layout can use its own descriptions freely.
        return FrameLayout(a).apply {
            contentDescription = "layout:" + no.toString().padStart(2, '0')
            clipChildren = false
            clipToPadding = false
            addView(v, FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        }
    }

    // ---------- building blocks ----------

    fun vbox(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false }
    fun hbox(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; clipChildren = false; clipToPadding = false }

    fun hscroll(c: Context, child: View): View = HRow(c, child).apply {
        setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
    }

    fun lp(w: Int, h: Int, start: Int = 0, top: Int = 0) =
        LinearLayout.LayoutParams(w, h).apply { marginStart = start; topMargin = top }

    fun featuredApp(apps: List<App>): App? = apps.firstOrNull { it.pkg == "com.raja.tv" } ?: apps.firstOrNull()

    /** A remote-friendly app card: banner when the app has one, else its icon and name. */
    fun tile(a: MainActivity, app: App, big: Boolean = false, withName: Boolean = false, small: Boolean = false): View {
        val box = FrameLayout(a).apply {
            tag = "app:" + app.pkg
            contentDescription = app.label
        }
        Ui.card(box)
        val inner = vbox(a).apply { gravity = Gravity.CENTER; setPadding(Ui.px(18), Ui.px(14), Ui.px(18), Ui.px(14)) }
        if (app.banner != null) {
            inner.addView(ImageView(a).apply { setImageDrawable(app.banner); scaleType = ImageView.ScaleType.FIT_CENTER },
                LinearLayout.LayoutParams(Ui.MATCH, 0, 1f))
        } else {
            val s = if (big) 150 else if (small) 56 else 72
            inner.addView(ImageView(a).apply { setImageDrawable(app.icon) }, LinearLayout.LayoutParams(Ui.px(s), Ui.px(s)))
        }
        if ((app.banner == null && !small) || withName) {
            inner.addView(Ui.text(a, if (big) 44f else 30f, Ui.TEXT, bold = true).apply {
                text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER
                setPadding(0, Ui.px(10), 0, 0)
            }, LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP))
        }
        if (big && app.pkg == "com.raja.tv") {
            inner.addView(Ui.text(a, 30f, Ui.TEXT_SOFT).apply { text = "قنوات مباشرة ومحتوى مختار"; gravity = Gravity.CENTER })
        }
        box.addView(inner, FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH))
        box.setOnClickListener { a.press(app) }
        favKey(a, box, app)
        return box
    }

    private val held = HashSet<View>()

    /** Holding OK on an app adds it to (or removes it from) the favourites; a short press still opens it. */
    fun favKey(a: MainActivity, v: View, app: App) {
        v.setOnKeyListener { view, code, e -> favHandle(a, view, code, e, app) }
    }

    fun favHandle(a: MainActivity, view: View, code: Int, e: KeyEvent, app: App): Boolean {
        val ok = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER
        return when {
            !ok -> false
            e.action == KeyEvent.ACTION_DOWN && e.repeatCount >= 1 && !held.contains(view) -> {
                held.add(view); view.isPressed = false; a.toggleFavourite(app); true
            }
            e.action == KeyEvent.ACTION_DOWN && held.contains(view) -> true
            e.action == KeyEvent.ACTION_UP && held.remove(view) -> { view.isPressed = false; true }
            else -> false
        }
    }

    fun allTile(a: MainActivity, title: String = "كل التطبيقات"): View {
        val box = vbox(a).apply {
            gravity = Gravity.CENTER
            tag = "nav:all"
            contentDescription = title
            addView(Ui.icon(a, R.drawable.ic_grid, 54))
            addView(Ui.text(a, 30f, Ui.TEXT, bold = true).apply { text = title; setPadding(0, Ui.px(10), 0, 0); gravity = Gravity.CENTER })
            setOnClickListener { a.openAllApps() }
        }
        Ui.card(box)
        return box
    }

    fun empty(a: MainActivity, text: String): View = Ui.text(a, 32f, Ui.TEXT_SOFT).apply {
        this.text = text; setPadding(Ui.px(10), Ui.px(30), Ui.px(10), Ui.px(30))
    }

    // ---------- 00 / 01: one row ----------

    fun row(a: MainActivity, apps: List<App>, max: Int, w: Int, h: Int, title: String?): View {
        val col = vbox(a)
        if (title != null) col.addView(Ui.section(a, title))
        val r = hbox(a)
        val shown = apps.take(max)
        shown.forEachIndexed { i, app -> r.addView(tile(a, app), lp(Ui.px(w), Ui.px(h), if (i == 0) 0 else Ui.px(26))) }
        r.addView(allTile(a), lp(Ui.px(if (w > 320) 280 else w), Ui.px(h), if (shown.isEmpty()) 0 else Ui.px(26)))
        if (title == null) r.setPadding(0, Ui.px(70), 0, Ui.px(40))
        col.addView(hscroll(a, r))
        return col
    }

    // ---------- 02: two-row grid ----------

    // ---------- 03: list on the right, preview on the left ----------

    // ---------- 04: featured RAJA TV and four cards ----------

    // ---------- 05: bar at the bottom ----------

    // ---------- 06: favourites, then every app ----------

    // ---------- 07: stage ----------

    /** The chosen app in the middle; neighbours smaller and turned. Left/right move, OK opens. */

    // ---------- 08: mosaic ----------

    // ---------- 09: side list ----------

    fun sideList(a: MainActivity, apps: List<App>): View {
        val wrap = hbox(a).apply { setPadding(Ui.px(14), Ui.px(24), Ui.px(14), Ui.px(14)) }
        val list = vbox(a).apply { setPadding(Ui.px(12), Ui.px(12), Ui.px(12), Ui.px(12)) }
        for ((i, app) in apps.withIndex()) {
            val item = hbox(a).apply {
                gravity = Gravity.CENTER_VERTICAL
                tag = "app:" + app.pkg
                contentDescription = app.label
                setPadding(Ui.px(20), 0, Ui.px(20), 0)
                setOnClickListener { a.press(app) }
                favKey(a, this, app)
            }
            Ui.card(item, 16f)
            item.addView(ImageView(a).apply { setImageDrawable(app.icon) }, lp(Ui.px(48), Ui.px(48)))
            item.addView(Ui.text(a, 32f, Ui.TEXT, bold = true).apply {
                text = app.label; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPaddingRelative(Ui.px(18), 0, 0, 0)
            })
            list.addView(item, lp(Ui.px(470), Ui.px(70), 0, if (i == 0) 0 else Ui.px(10)))
        }
        if (apps.isEmpty()) list.addView(empty(a, "ما فيه تطبيقات مثبتة"))
        val scroll = ScrollView(a).apply { isVerticalScrollBarEnabled = false; clipChildren = false; isFocusable = false; addView(list) }
        wrap.addView(scroll, lp(Ui.px(500), Ui.px(600)))
        wrap.addView(welcome(a), LinearLayout.LayoutParams(0, Ui.px(600), 1f))
        return wrap
    }

    fun welcome(a: MainActivity): View = vbox(a).apply {
        gravity = Gravity.CENTER
        addView(Ui.text(a, 48f, Ui.TEXT, bold = true).apply { text = "مرحبًا بك في"; gravity = Gravity.CENTER })
        addView(Ui.text(a, 84f, Ui.TEXT).apply { text = "RAJA OS"; typeface = Ui.latin(a); gravity = Gravity.CENTER })
        addView(View(a).apply { setBackgroundColor(Ui.GOLD) }, LinearLayout.LayoutParams(Ui.px(90), Ui.px(4)).apply { topMargin = Ui.px(16); bottomMargin = Ui.px(16) })
        addView(Ui.text(a, 34f, Ui.TEXT_SOFT).apply { text = "منصة التلفزيون الذكية للسعودية"; gravity = Gravity.CENTER })
    }

    // ---------- 10: sections by category ----------

    private val CAT_NAMES = arrayOf("التلفزيون والبث المباشر", "الموسيقى والصوتيات", "المسلسلات والأفلام", "تطبيقات أخرى")
    private val CAT_ICONS = intArrayOf(R.drawable.ic_hdmi, R.drawable.ic_bell, R.drawable.ic_grid, R.drawable.ic_settings)

    fun category(c: Context, pkg: String): Int {
        val p = pkg.lowercase()
        if (Regex("kids|cartoon|spacetoon|jeem|baraem|toon").containsMatchIn(p)) return 5
        if (Regex("bein|ssc|sport|dazn|kooora|yallakora|alkass").containsMatchIn(p)) return 4
        if (Regex("spotify|music|anghami|deezer|soundcloud|audio|podcast|radio|tidal").containsMatchIn(p)) return 1
        if (Regex("netflix|shahid|disney|amazon|prime|osn|starz|hbo|\\.max|atve|crunchyroll|plex|vod|tod|watchit|weyyak|viu").containsMatchIn(p)) return 2
        if (Regex("raja\\.tv|youtube|iptv|live|stc|jawwy|twitch|ssc|bein|\\.tv$|\\.tv\\.|tv\\.").containsMatchIn(p)) return 0
        if (Build.VERSION.SDK_INT >= 26) {
            val cat = try { c.packageManager.getApplicationInfo(pkg, 0).category } catch (e: Exception) { -1 }
            if (cat == ApplicationInfo.CATEGORY_AUDIO) return 1
            if (cat == ApplicationInfo.CATEGORY_VIDEO) return 2
        }
        return 3
    }

    // ---------- 11: circles ----------

}
