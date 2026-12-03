package com.raja.sadu

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.raja.sadu.MainActivity.App

/**
 * An approved design as the home screen. The emptied picture fills the screen; each place is a real button that
 * shows its app's mark in the design's material and the app's name in Arabic (first line) and English (second).
 * Places never move: the arrows only move the frame; the apps that do not fit open from «كل التطبيقات».
 */
class SceneView(
    private val a: MainActivity,
    private val s: Scene,
    private val apps: List<App>,
    matches: List<Match>,
) : FrameLayout(a) {

    private val W = 1920f * Ui.s
    private val k = W / 1920f
    private val clockText = Ui.text(a, 44f, s.clockInk, bold = true)
    private val GOLD = Color.rgb(0xFF, 0xC9, 0x4A)
    private val dateText = Ui.text(a, 26f, s.clockInk, bold = true)
    private val hijriText = Ui.text(a, 26f, s.clockInk, bold = true)
    private val prayerRow = LinearLayout(a)

    private fun px(v: Int) = (v * k).toInt()

    private var look: Look? = null
    private var shownNext = -2
    private var prayGrid = 0
    private var collecting: MutableList<View>? = null
    private val faithViews = ArrayList<View>()

    private fun put(v: View, r: R4) {
        addView(v, LayoutParams(px(r.w), px(r.h)).apply { leftMargin = px(r.l); topMargin = px(r.t) })
        collecting?.add(v)
    }

    /** A new verse and hadith (after coming back home), without rebuilding the screen. */
    fun refreshFaith() {
        faithViews.forEach { removeView(it) }; faithViews.clear()
        prayerRow.removeAllViews(); shownNext = -2
        collecting = faithViews; addFaith(); collecting = null
        // keep the places above the strip for the remote
        faithViews.forEach { it.isFocusable = false }
    }

    init {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        contentDescription = "scene:" + s.key
        addView(ImageView(a).apply { setImageResource(s.image(a)); scaleType = ImageView.ScaleType.FIT_XY },
            LayoutParams(W.toInt(), (1080 * k).toInt()))
        val cup = Cup.active(s)
        val style = if(cup) a.getSharedPreferences("scene_styles",0).getInt(s.key,Cup.defaultStyle(s)).coerceIn(0,11) else 0
        if(cup) {
            val peak=Cup.peak(s,matches)
            val shades=if(peak!=null) intArrayOf(Cup.color(peak.away),0x22000000,Cup.color(peak.home)) else intArrayOf(0x77000000,0x22000000)
            put(View(a).apply { background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,shades) }, R4(0,0,1920,1080))
            if(peak!=null) {
                put(View(a).apply { background=Ui.box(0xDB151A20.toInt(),18f) },R4(86,220,734,495))
                val title=if(Dates.riyadhDay(peak.ko)==Dates.riyadhDay(System.currentTimeMillis())) "قمة اليوم" else "القمة القادمة"
                put(Ui.text(a,28f,Color.WHITE,true).apply{text=title+"  ·  "+MatchUi.timeText(peak);gravity=Gravity.CENTER},R4(90,220,730,278))
                listOf(peak.away to peak.awayLogo,peak.home to peak.homeLogo).forEachIndexed { index, team ->
                    val x=120+index*295
                    put(MatchUi.logo(a,team.second,110).apply{background=Ui.box(0xFFEFEEE9.toInt(),60f);setPadding(px(12),px(12),px(12),px(12))},R4(x+75,285,x+185,395))
                    put(Ui.text(a,30f,Color.WHITE,true).apply{text=team.first;gravity=Gravity.CENTER;maxLines=2},R4(x,397,x+260,486))
                }
            }
        }
        clockText.gravity = Gravity.CENTER
        clockText.maxLines = 1
        clockText.setShadowLayer(6f, 0f, 2f, Color.argb(0xA0, 0, 0, 0))
        if (android.os.Build.VERSION.SDK_INT >= 26) clockText.setAutoSizeTextTypeUniformWithConfiguration(14, 60, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        put(clockText, R4(s.clock.l, s.clock.t, s.clock.r, s.clock.t + minOf(s.clock.h, 90)))
        if (!s.dates && s.clock.h > 100) put(dateText.apply { gravity = Gravity.CENTER; maxLines = 1; setShadowLayer(4f, 0f, 2f, Color.argb(0x90, 0, 0, 0)) },
            R4(s.clock.l, s.clock.t + 86, s.clock.r, s.clock.b))
        if (s.dates) {
            put(dateText.apply { gravity = Gravity.CENTER; maxLines = 1 }, R4(s.clock.l - 120, s.clock.b, s.clock.r, s.clock.b + 44))
            put(hijriText.apply { gravity = Gravity.CENTER; maxLines = 1 }, R4(s.clock.l - 120, s.clock.b + 44, s.clock.r, s.clock.b + 88))
        }
        val cupActions=listOf("search" to R.drawable.ic_search,"notify" to R.drawable.ic_bell,"settings" to R.drawable.ic_settings,"wifi" to R.drawable.ic_wifi)
        val hot = if(cup) cupActions.mapIndexed { i, action ->
            val x=1310+i*74
            val rect=R4(x,27,x+68,95)
            put(ImageView(a).apply {
                setImageResource(action.second);setColorFilter(Color.WHITE)
                setPadding(px(13),px(13),px(13),px(13));background=Ui.box(0x99141920.toInt(),16f)
            },rect)
            Hot(action.first,rect)
        } else Scenes.hot[s.key].orEmpty()
        hot.forEach { h ->
            put(View(a).apply {
                focusable(); tag = "hot:" + h.action + ":" + h.r.l; contentDescription = "hot:" + h.action
                setOnFocusChangeListener { v, has -> v.foreground = if (has) frame(14f) else null }
                setOnClickListener { hotAction(h.action) }
            }, h.r)
        }
        val topIcons = hot.filter { it.r.t < 140 }
        val leftEdge = (topIcons.map { it.r.l } + s.clock.l).minOrNull() ?: s.clock.l
        val gs = 70
        if (hot.none { it.action == "settings" }) put(ImageView(a).apply {
            setImageDrawable(a.getDrawable(R.drawable.ic_settings)?.mutate()?.apply { setTint(s.clockInk) })
            setPadding(Ui.px(14), Ui.px(14), Ui.px(14), Ui.px(14))
            tag = "nav:settings"; contentDescription = "الإعدادات"
            focusable()
            setOnFocusChangeListener { v, has -> v.foreground = if (has) frame(35f) else null }
            setOnClickListener { a.startActivity(Intent(a, SettingsActivity::class.java)) }
        }, R4(leftEdge - gs - 24, s.clock.t + 10, leftEdge - 24, s.clock.t + 10 + gs))
        if (s.allSlot < 0) put(Ui.text(a, 28f, Color.WHITE, bold = true).apply {
            text = "كل التطبيقات"; gravity = Gravity.CENTER; tag = "nav:all"; contentDescription = "كل التطبيقات"
            background = Ui.box(Color.argb(0x8C, 0, 0, 0), 30f)
            focusable()
            setOnFocusChangeListener { v, has -> v.foreground = if (has) frame(30f) else null }
            setOnClickListener { a.openAllApps() }
        }, R4(leftEdge - gs - 24 - 270, s.clock.t + 12, leftEdge - gs - 40, s.clock.t + 72))
        collecting = faithViews; addFaith(); collecting = null
        // The design is shown exactly as drawn: each drawn place is a real button that opens the app it shows.
        val names = mapOf("raja" to "رجا تيفي", "youtube" to "يوتيوب", "netflix" to "نتفليكس", "shahid" to "شاهد", "downloader" to "داونلودر")
        // Designs with empty tiles: each tile takes the next app of the user's own order (all apps stays last).
        val freeApps = if (s.free) apps.iterator() else null
        val custom = s.group.isNotEmpty()
        val cloth = custom && a.getSharedPreferences("scene_styles", 0).getInt(s.key, 0) == 1
        if (!cup && custom && s.group != "city") {
            val upcoming = matches.filter { !it.done }.sortedWith(compareByDescending<Match> { it.live }.thenBy { it.ko })
            val favourites = Prefs.clubs(a).map { Schedule.key(it.name) }.toSet()
            val first = upcoming.firstOrNull()
            val day = first?.let { Dates.riyadhDay(it.ko) }
            val dayMatches = upcoming.filter { Dates.riyadhDay(it.ko) == day }
            val peak = dayMatches.firstOrNull { it.live } ?: dayMatches.firstOrNull {
                Schedule.key(it.home) in favourites || Schedule.key(it.away) in favourites
            } ?: first
            if (peak != null) {
                put(MatchUi.logo(a, peak.homeLogo, 160), R4(330,190,530,390))
                put(MatchUi.logo(a, peak.awayLogo, 160), R4(1390,190,1590,390))
                put(Ui.text(a, 38f, Color.WHITE, bold = true).apply {
                    text = "قمة اليوم\n" + peak.home + "  ×  " + peak.away + "\n" + MatchUi.timeText(peak)
                    gravity = Gravity.CENTER
                    background = Ui.box(0xCC151820.toInt(), 18f)
                }, R4(560,170,1360,410))
            }
            dayMatches.take(3).forEachIndexed { i, m ->
                val y = 728 + i * 104
                put(MatchUi.card(a,m,1780,100), R4(70,y,1850,y+100))
            }
            if (upcoming.isEmpty()) put(Ui.text(a,32f,Color.WHITE).apply {
                text = "لا تتوفر مباريات قادمة"; gravity = Gravity.CENTER
                background = Ui.box(0xDD181B22.toInt(), 12f)
            }, R4(70,760,1850,860))
        }
        s.slots.forEach { sl ->
            val f = FrameLayout(a)
            put(f, sl.f)
            if(cup) f.setBackgroundResource(a.resources.getIdentifier("cup_tile_$style","drawable",a.packageName))
            else if (custom) {
                f.setBackgroundResource(if (cloth) R.drawable.patch_surface else R.drawable.ticket_surface)
            }
            f.focusable()
            f.setOnFocusChangeListener { v, has -> v.foreground = if (has) selection(sl) else null }
            if (freeApps != null && sl.app != "apps") {
                val app = if (freeApps.hasNext()) freeApps.next() else null
                if (app == null) { f.isFocusable = false; f.isClickable = false; return@forEach }
                val sym = Scenes.symbolOf(app.pkg)
                val tile = if (sym != null) a.resources.getIdentifier("s_${s.key}_$sym", "drawable", a.packageName) else 0
                if (tile != 0) f.addView(ImageView(a).apply { setImageResource(tile); scaleType = ImageView.ScaleType.FIT_XY }, LayoutParams(Ui.MATCH, Ui.MATCH))
                else if(cup) Cup.tile(a,f,style,sym,app,Names.ar(app.pkg, app.label),app.en ?: app.label)
                else if (custom) {
                    val row = LinearLayout(a).apply { gravity = Gravity.CENTER; setPadding(px(18),0,px(18),0) }
                    row.addView(ImageView(a).apply {
                        val shape = Material.markShape(a, sym, app.icon, px(70))
                        if (shape != null) setImageBitmap(Material.render(a, s, "tile:" + (sym ?: app.pkg) + ":" + cloth, shape, cloth))
                        else setImageDrawable(app.icon)
                    }, LinearLayout.LayoutParams(px(70),px(70)))
                    row.addView(Ui.text(a,30f,if (cloth) Color.WHITE else Color.BLACK,bold = true).apply {
                        text = Names.ar(app.pkg, app.label)
                        maxLines = 2; gravity = Gravity.CENTER
                    },LinearLayout.LayoutParams(0,Ui.MATCH,1f))
                    f.addView(row,LayoutParams(Ui.MATCH,Ui.MATCH))
                } else fill(f, sl, sym, app, Names.ar(app.pkg, app.label), app.en)
                f.tag = "app:" + app.pkg; f.contentDescription = app.label
                f.setOnClickListener { a.press(app) }   // opens it, or swaps places while arranging
                f.setOnKeyListener { v, code, e -> atEdge(v, code, e) || Layouts.favHandle(a, v, code, e, app) }
                return@forEach
            }
            if (freeApps != null) {
                val tile = a.resources.getIdentifier("s_${s.key}_apps", "drawable", a.packageName)
                if (tile != 0) f.addView(ImageView(a).apply { setImageResource(tile); scaleType = ImageView.ScaleType.FIT_XY }, LayoutParams(Ui.MATCH, Ui.MATCH))
            }
            if (sl.app == "apps") {
                if(cup) Cup.tile(a,f,style,"apps",null,"التطبيقات","Apps")
                f.tag = "nav:all"; f.contentDescription = "كل التطبيقات"
                f.setOnClickListener { a.openAllApps() }
                f.setOnKeyListener { v, code, e -> atEdge(v, code, e) }
            } else {
                val app = apps.firstOrNull { Scenes.symbolOf(it.pkg) == sl.app }
                f.tag = "app:" + (app?.pkg ?: sl.app); f.contentDescription = app?.label ?: names[sl.app] ?: sl.app
                f.setOnClickListener {
                    if (app != null) MainActivity.openApp(a, app.pkg, app.label)
                    else android.widget.Toast.makeText(a, "«" + (names[sl.app] ?: sl.app) + "» غير مثبّت على التلفزيون", android.widget.Toast.LENGTH_SHORT).show()
                }
                f.setOnKeyListener { v, code, e -> atEdge(v, code, e) || (app != null && Layouts.favHandle(a, v, code, e, app)) }
            }
        }
        tick()
    }

    private fun View.focusable() { isFocusable = true; isFocusableInTouchMode = true; isClickable = true }

    private fun hotAction(act: String) {
        when (act) {
            "home" -> getFocusables(View.FOCUS_FORWARD).firstOrNull { (it.tag as? String)?.startsWith("app:") == true }?.requestFocus()
            "apps" -> a.openAllApps()
            "notify" -> try { a.startActivity(Intent("com.android.tv.action.OPEN_NOTIFICATIONS_PANEL").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) {
                try { a.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) } catch (e2: Exception) { a.startActivity(Intent(a, SettingsActivity::class.java)) } }
            "live" -> a.openRajaTv()
            "settings" -> a.startActivity(Intent(a, SettingsActivity::class.java))
            "wifi" -> try { a.startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) } catch (e: Exception) { a.startActivity(Intent(a, SettingsActivity::class.java)) }
            "search" -> try { a.startActivity(Intent("android.search.action.GLOBAL_SEARCH").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) {
                try { a.startActivity(Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e2: Exception) { a.openAllApps() } }
        }
    }

    fun tick() {
        clockText.text = Dates.hhmm(System.currentTimeMillis())
        if (s.dates || s.clock.h > 100) dateText.text = Dates.gregorian()
        if (s.dates) hijriText.text = Dates.hijri()
        fillPrayers()
    }

    /** The mark (top, or start for wide places) and the two names (Arabic, then English), both made of the design's
     *  own material: cut, punched, stitched, printed or painted into the place. */
    private fun fill(f: FrameLayout, sl: Slot, sym: String?, app: App?, ar: String?, en: String?) {
        val fw = px(sl.f.w); val fh = px(sl.f.h)
        val wide = fw > fh * 1.9f
        val padV = (fh * 0.07f).toInt(); val padH = (fw * 0.07f).toInt()
        val iw = fw - 2 * padH; val ih = fh - 2 * padV
        val markSize: Int; val nameW: Int; val nameH: Int
        if (wide) { markSize = (ih * 0.86f).toInt(); nameW = iw - markSize - Ui.px(16); nameH = (ih * 0.8f).toInt() }
        else { markSize = minOf((iw * 0.8f).toInt(), (ih * 0.56f).toInt()); nameW = iw; nameH = (ih * 0.40f).toInt() }
        val shape = Material.markShape(a, sym, app?.icon, markSize) ?: Material.nameShape(a, s, (app?.label ?: "?").trim().take(1), null, markSize, markSize)
        val mark = ImageView(a).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageBitmap(Material.render(a, s, "m:" + (sym ?: app?.pkg ?: "?"), shape, sl.dark)) }
        val names = ImageView(a).apply { scaleType = ImageView.ScaleType.FIT_CENTER
            setImageBitmap(Material.render(a, s, "n:" + (ar ?: "") + "|" + (en ?: ""), Material.nameShape(a, s, ar, en, nameW.coerceAtLeast(40), nameH.coerceAtLeast(30)), sl.dark)) }
        val box = LinearLayout(a).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.CENTER; setPadding(padH, padV, padH, padV)
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        if (wide) {
            box.addView(mark, LinearLayout.LayoutParams(markSize, markSize))
            box.addView(names, LinearLayout.LayoutParams(nameW, nameH).apply { marginStart = Ui.px(16) })
        } else {
            box.addView(mark, LinearLayout.LayoutParams(Ui.MATCH, markSize))
            box.addView(names, LinearLayout.LayoutParams(Ui.MATCH, nameH).apply { topMargin = (ih * 0.03f).toInt() })
        }
        f.addView(box, LayoutParams(Ui.MATCH, Ui.MATCH))
    }

    /** When no picture of the app can be loaded: a readable letter from its name. */
    private fun letter(name: String, sl: Slot): Drawable = object : Drawable() {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
        override fun draw(c: Canvas) {
            val r = bounds; val sz = minOf(r.width(), r.height()).toFloat()
            p.color = if (sl.dark) Color.rgb(0xFA, 0xF4, 0xE6) else Color.rgb(0x16, 0x12, 0x10)
            p.textSize = sz * 0.7f
            c.drawText(name.trim().take(1), r.exactCenterX(), r.exactCenterY() + sz * 0.25f, p)
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** The design's own way of showing the chosen place (as drawn in the approved design), moving with the remote:
     *  the gold ticket edge of ليلة التتويج, the glow around the locker patch, the gold ring on the trophy plaque… */
    private class SelStyle(val color: Int, val oval: Boolean, val round: Float, val glow: Boolean, val width: Float)

    private fun selStyle(): SelStyle = if (s.group.isNotEmpty()) SelStyle(GOLD, false, 0.10f, true, 7f) else when (s.key) {
        "tickets" -> SelStyle(0xFFF0C25A.toInt(), false, 0.05f, true, 6f)
        "scarf", "parade", "t16" -> SelStyle(0xFFF2C14E.toInt(), false, 0.08f, true, 6f)
        "locker" -> SelStyle(0xFFF5C04A.toInt(), false, 0.18f, true, 7f)
        "trophy", "tactics", "t17" -> SelStyle(0xFFE9C36A.toInt(), true, 0f, true, 6f)
        "scoreboard" -> SelStyle(0xFFFFC34A.toInt(), false, 0.14f, true, 5f)
        "t11", "hada", "t18" -> SelStyle(0xFFFFDFA0.toInt(), false, 0.12f, true, 6f)
        "t14", "t13", "t15" -> SelStyle(0xFFC8F53A.toInt(), false, 0.16f, true, 7f)
        "sukoon" -> SelStyle(0xFFF6F6F6.toInt(), false, 0.06f, false, 5f)
        "newspaper", "evening", "archive", "morning", "film", "t10", "t12" -> SelStyle(0xFFD9A93A.toInt(), false, 0.04f, false, 6f)
        else -> {
            val t = Material.tone(a, s)
            val c = if (lumOf(t) < 170) mixC(t, Color.WHITE, 0.55f) else mixC(t, Color.rgb(0xFF, 0xD2, 0x60), 0.5f)
            SelStyle(c, false, 0.12f, true, 6f)
        }
    }

    private val sel by lazy { selStyle() }

    private fun selection(sl: Slot): Drawable = object : Drawable() {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        override fun draw(c: Canvas) {
            val r = RectF(bounds); val rad = minOf(r.width(), r.height()) * sel.round
            r.inset(sel.width * Ui.s, sel.width * Ui.s)
            if (sel.glow) {
                p.color = sel.color
                for ((w, al) in listOf(4.2f to 0x22, 3f to 0x38, 2f to 0x55)) {
                    p.alpha = al; p.strokeWidth = sel.width * w * Ui.s
                    if (sel.oval) c.drawOval(r, p) else c.drawRoundRect(r, rad, rad, p)
                }
            }
            p.alpha = 255; p.color = sel.color; p.strokeWidth = sel.width * Ui.s
            if (sel.oval) c.drawOval(r, p) else c.drawRoundRect(r, rad, rad, p)
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** The selection on small buttons (drawn menus, settings): a thin line in the design's selection colour. */
    private fun frame(radius: Float): Drawable = object : Drawable() {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        override fun draw(c: Canvas) {
            val r = RectF(bounds); val rad = radius * Ui.s
            r.inset(3f * Ui.s, 3f * Ui.s)
            p.color = sel.color; p.strokeWidth = 4f * Ui.s; c.drawRoundRect(r, rad, rad, p)
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** At the last place in a direction the selection simply stays; nothing moves, scrolls or slides. */
    private fun atEdge(v: View, code: Int, e: KeyEvent): Boolean {
        if (e.action != KeyEvent.ACTION_DOWN) return false
        val dir = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> View.FOCUS_LEFT; KeyEvent.KEYCODE_DPAD_RIGHT -> View.FOCUS_RIGHT
            KeyEvent.KEYCODE_DPAD_UP -> View.FOCUS_UP; KeyEvent.KEYCODE_DPAD_DOWN -> View.FOCUS_DOWN
            else -> return false
        }
        val next = v.focusSearch(dir) ?: return true
        var p: android.view.ViewParent? = next.parent
        while (p != null) { if (p === this) return false; p = p.parent }
        return true
    }

    // ---------- verse, hadith and prayer times (shared by every design, dressed in each design's material) ----------

    private class Look(val bg: Drawable?, val ink: Int, val sub: Int, val accent: Int, val onAccent: Int, val font: Typeface)

    private fun lumOf(c: Int) = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
    private fun mixC(c: Int, t: Int, f: Float) = Color.rgb((Color.red(c) * (1 - f) + Color.red(t) * f).toInt(),
        (Color.green(c) * (1 - f) + Color.green(t) * f).toInt(), (Color.blue(c) * (1 - f) + Color.blue(t) * f).toInt())

    /** The panel is a piece of the design's own material: a carved/metal plate, a stitched cloth, a printed paper box
     *  or a glass pane; letters are in the design's ink. */
    private fun lookFor(): Look {
        val st = Material.style(s.key)
        val tone = Material.tone(a, s)
        val texRes = s.texture(a)
        val tex = if (texRes != 0) android.graphics.BitmapFactory.decodeResource(a.resources, texRes) else null
        val font = Material.font(a, s)
        return when (st) {
            Material.Style.INK -> {
                val paper = Color.rgb(0xEF, 0xE7, 0xD6); val ink = mixC(tone, Color.BLACK, if (lumOf(tone) > 110) 0.75f else 0.2f)
                Look(frameBox(paper, ink, double = true, dashed = false, tex = null), ink, mixC(ink, paper, 0.3f), ink, paper, font)
            }
            Material.Style.THREAD -> {
                val cloth = mixC(tone, Color.BLACK, 0.55f); val thread = mixC(tone, Color.WHITE, 0.75f)
                Look(frameBox(Color.argb(0xEE, Color.red(cloth), Color.green(cloth), Color.blue(cloth)), thread, double = false, dashed = true, tex = null),
                    thread, mixC(thread, cloth, 0.25f), thread, cloth, font)
            }
            Material.Style.PAINT -> {
                val glass = Color.argb(0xC8, 0x0C, 0x10, 0x1C); val ink = Color.rgb(0xFA, 0xF6, 0xEC)
                val acc = if (lumOf(tone) < 140) mixC(tone, Color.WHITE, 0.4f) else tone
                Look(frameBox(glass, acc, double = false, dashed = false, tex = null), ink, mixC(ink, acc, 0.5f), acc,
                    if (lumOf(acc) > 140) Color.rgb(0x14, 0x10, 0x0A) else Color.WHITE, Ui.arabic(a, true))
            }
            else -> {
                // CARVED or PERFORATED: a plate of the material itself, letters cut into it
                val light = lumOf(tone) > 135
                val ink = if (light) mixC(tone, Color.BLACK, 0.72f) else mixC(tone, Color.WHITE, 0.8f)
                Look(frameBox(tone, mixC(tone, Color.BLACK, 0.45f), double = false, dashed = false, tex = tex), ink, mixC(ink, tone, 0.25f), ink, tone, font)
            }
        }
    }

    private fun frameBox(fill: Int, line: Int, double: Boolean, dashed: Boolean, tex: android.graphics.Bitmap?): Drawable = object : Drawable() {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val r = RectF(bounds); val rad = 20f * Ui.s
            p.style = Paint.Style.FILL; p.pathEffect = null
            if (tex != null) { p.shader = android.graphics.BitmapShader(tex, android.graphics.Shader.TileMode.MIRROR, android.graphics.Shader.TileMode.MIRROR); p.alpha = 245 }
            else { p.shader = null; p.color = fill }
            c.drawRoundRect(r, rad, rad, p); p.shader = null; p.alpha = 255
            p.style = Paint.Style.STROKE
            if (tex != null) {
                // bevel: dark upper-left, lit lower-right
                p.strokeWidth = 4f * Ui.s; p.color = Color.argb(0x90, 0, 0, 0); r.inset(2f * Ui.s, 2f * Ui.s); c.drawRoundRect(r, rad, rad, p)
                p.strokeWidth = 2f * Ui.s; p.color = Color.argb(0x70, 0xFF, 0xF0, 0xD0); r.inset(4f * Ui.s, 4f * Ui.s); c.drawRoundRect(r, rad, rad, p)
                return
            }
            p.color = line
            if (dashed) { p.strokeWidth = 3f * Ui.s; p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f * Ui.s, 7f * Ui.s), 0f); r.inset(9f * Ui.s, 9f * Ui.s) }
            else { p.strokeWidth = 3f * Ui.s; r.inset(3f * Ui.s, 3f * Ui.s) }
            c.drawRoundRect(r, rad, rad, p)
            if (double) { p.strokeWidth = 1.5f * Ui.s; r.inset(7f * Ui.s, 7f * Ui.s); c.drawRoundRect(r, rad, rad, p) }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** The verse, the hadith and today's prayers as a slim strip in the design's own colours, laid where the design
     *  is quiet (its bottom or top edge), never over an app place; سكون الهدا has its own places for them. */
    private fun addFaith() {
        if (!Cup.active(s) && s.group.isNotEmpty() && s.group != "city") return
        val (ay, hd) = Faith.current(a)
        if (s.faith != null) {
            val spot = s.faith
            val lk = Look(null, Color.rgb(0x16, 0x16, 0x16), Color.rgb(0x3A, 0x3A, 0x3A), Color.rgb(0x26, 0x26, 0x26), Color.WHITE, Material.kufi(a))
            look = lk
            fun block(title: String, body: String, src: String, r: R4, tag: String) {
                val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; contentDescription = tag }
                col.addView(line(title, 30, lk.sub, 0.7f, lk.font)); col.addView(line(body, 56, lk.ink, 1.7f, Material.amiri(a)))
                col.addView(line(src, 28, lk.sub, 0.7f, lk.font))
                put(col, r)
            }
            block("آية قرآنية", "﴿" + ay.text + "﴾", ay.ref, spot.ayah, "ayah:" + ay.text)
            block("حديث نبوي", "«" + hd.text + "»", hd.source, spot.hadith, "hadith:" + hd.text)
            prayerRow.apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER_VERTICAL }
            put(prayerRow, spot.prayers)
            fillPrayers()
            return
        }
        val tone = Material.tone(a, s)
        val dark = mixC(tone, Color.BLACK, 0.7f)
        val acc = if (lumOf(tone) < 150) mixC(tone, Color.WHITE, 0.5f) else tone
        look = Look(null, Color.rgb(0xFB, 0xF7, 0xEE), mixC(Color.rgb(0xFB, 0xF7, 0xEE), acc, 0.45f), acc,
            if (lumOf(acc) > 140) Color.rgb(0x14, 0x10, 0x0A) else Color.WHITE, Material.font(a, s))
        val r = stripSpot()
        if (r.h > 300) { panels(ay, hd); return }
        val atTop = r.t < 540
        // a soft shade of the design's own dark tone, fading into the picture (no boxes)
        put(View(a).apply { background = android.graphics.drawable.GradientDrawable(
            if (atTop) android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM else android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(Color.argb(0xB4, Color.red(dark), Color.green(dark), Color.blue(dark)), Color.argb(0x70, Color.red(dark), Color.green(dark), Color.blue(dark)), 0)) },
            R4(r.l - 40, if (atTop) r.t - 10 else r.t - 40, r.r + 40, if (atTop) r.b + 40 else r.b + 10))
        val lk = look!!
        val h1 = (r.h * 0.55f).toInt()
        val words = LinearLayout(a).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER_VERTICAL }
        words.addView(line("﴿" + ay.text + "﴾  " + ay.ref, 34, lk.ink, 1f, Material.amiri(a)).apply { contentDescription = "ayah:" + ay.text; maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, Ui.MATCH, 1f) })
        words.addView(View(a).apply { setBackgroundColor(Color.argb(0x80, Color.red(lk.accent), Color.green(lk.accent), Color.blue(lk.accent))) },
            LinearLayout.LayoutParams(Ui.px(2), (h1 * 0.6f).toInt()).apply { marginStart = Ui.px(16); marginEnd = Ui.px(16) })
        words.addView(line("«" + hd.text + "»  " + hd.source, 30, lk.ink, 1f, Material.amiri(a)).apply { contentDescription = "hadith:" + hd.text; maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, Ui.MATCH, 1f) })
        put(words, R4(r.l, if (atTop) r.t else r.b - h1, r.r, if (atTop) r.t + h1 else r.b))
        prayerRow.apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER }
        put(prayerRow, R4(r.l + r.w / 8, if (atTop) r.t + h1 else r.t, r.r - r.w / 8, if (atTop) r.b else r.b - h1))
        fillPrayers()
    }

    /** Crowded designs: the two largest quiet areas left by the app places (found on a grid), one for the verse and
     *  the hadith, one for the prayers; each on a soft rounded shade of the design's own dark tone. */
    private fun panels(ay: Faith.Ayah, hd: Hadith.Item) {
        val lk = look!!
        val cell = 12; val gw = 1920 / cell; val gh = 1080 / cell
        val occ = Array(gh) { BooleanArray(gw) }
        fun block(r: R4, pad: Int) {
            for (y in maxOf(0, (r.t - pad) / cell) until minOf(gh, (r.b + pad + cell - 1) / cell))
                for (x in maxOf(0, (r.l - pad) / cell) until minOf(gw, (r.r + pad + cell - 1) / cell)) occ[y][x] = true
        }
        s.slots.forEach { block(it.f, 6) }
        Scenes.hot[s.key].orEmpty().forEach { block(it.r, 6) }
        block(s.clock, 12)
        block(R4(0, 0, 1920, 24), 0); block(R4(0, 1056, 1920, 1080), 0); block(R4(0, 0, 24, 1080), 0); block(R4(1896, 0, 1920, 1080), 0)
        fun best(ok: (Int, Int) -> Boolean, score: (Int, Int) -> Long): R4? {
            val hgt = IntArray(gw); var bestR: R4? = null; var bestS = 0L
            for (y in 0 until gh) {
                for (x in 0 until gw) hgt[x] = if (occ[y][x]) 0 else hgt[x] + 1
                val st = ArrayDeque<Int>()
                for (x in 0..gw) {
                    val h = if (x == gw) 0 else hgt[x]
                    while (st.isNotEmpty() && hgt[st.last()] >= h) {
                        val top = st.removeLast(); val hh = hgt[top]
                        val left = if (st.isEmpty()) 0 else st.last() + 1
                        val w = (x - left) * cell; val hp = hh * cell
                        if (ok(w, hp)) { val r = R4(left * cell, (y + 1 - hh) * cell, x * cell, (y + 1) * cell)
                            // areas along the screen's edge first: the middle of a design is its identity
                            val edge = r.l <= 40 || r.r >= 1880 || r.t <= 40 || r.b >= 1040
                            val sc = score(w, hp) * (if (edge) 10 else 5)
                            if (sc > bestS) { bestS = sc; bestR = r } }
                    }
                    st.addLast(x)
                }
            }
            return bestR
        }
        fun shrink(r: R4, maxW: Int, maxH: Int): R4 {   // keep panels modest and centred in their area
            val w = minOf(r.w, maxW); val h = minOf(r.h, maxH)
            val l = r.l + (r.w - w) / 2; val t = r.t + (r.h - h) / 2
            return R4(l + 8, t + 8, l + w - 8, t + h - 8)
        }
        val wordsArea = best({ w, h -> w >= 380 && h >= 150 }) { w, h -> minOf(w, 3 * h).toLong() * minOf(h, 330) } ?: R4(70, 200, 520, 900)
        var words = shrink(wordsArea, 900, 340)
        block(words, 16)
        val prayArea = best({ w, h -> (w >= 620 && h >= 150) || (w >= 200 && h >= 330) }) { w, h -> minOf(w, 5 * h).toLong() * minOf(h, 200) }
        var pray: R4
        if (prayArea != null) pray = if (prayArea.w >= 620 && prayArea.h >= 150) shrink(prayArea, 1100, 180) else shrink(prayArea, 320, 440)
        else { words = shrink(wordsArea, 900, 560); val cut = words.b - (if (words.w >= 620) 170 else 330).coerceAtMost(words.h / 2); pray = R4(words.l, cut, words.r, words.b); words = R4(words.l, words.t, words.r, cut) }
        val tone = Material.tone(a, s); val dark = mixC(tone, Color.BLACK, 0.7f)
        val shade = Color.argb(0xA8, Color.red(dark), Color.green(dark), Color.blue(dark))
        val together = prayArea == null
        put(View(a).apply { background = Ui.box(shade, 26f) }, if (together) R4(words.l, words.t, words.r, pray.b) else words)
        if (!together) put(View(a).apply { background = Ui.box(shade, 26f) }, pray)
        val side = words.w >= words.h * 2.6f
        val box = LinearLayout(a).apply { orientation = if (side) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL; gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(Ui.px(18), Ui.px(12), Ui.px(18), Ui.px(12)) }
        fun part(body: String, ref: String, tag: String) = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(line(body, 34, lk.ink, 1.6f, Material.amiri(a)).apply { contentDescription = tag })
            addView(line(ref, 22, lk.sub, 0.45f, lk.font)) }
        box.addView(part("﴿" + ay.text + "﴾", ay.ref, "ayah:" + ay.text), if (side) LinearLayout.LayoutParams(0, Ui.MATCH, 1f) else LinearLayout.LayoutParams(Ui.MATCH, 0, 1f))
        box.addView(View(a).apply { setBackgroundColor(Color.argb(0x70, Color.red(lk.accent), Color.green(lk.accent), Color.blue(lk.accent))) },
            if (side) LinearLayout.LayoutParams(Ui.px(2), Ui.MATCH).apply { marginStart = Ui.px(14); marginEnd = Ui.px(14); topMargin = Ui.px(10); bottomMargin = Ui.px(10) }
            else LinearLayout.LayoutParams(Ui.MATCH, Ui.px(2)).apply { topMargin = Ui.px(6); bottomMargin = Ui.px(6); marginStart = Ui.px(40); marginEnd = Ui.px(40) })
        box.addView(part("«" + hd.text + "»", hd.source, "hadith:" + hd.text), if (side) LinearLayout.LayoutParams(0, Ui.MATCH, 1f) else LinearLayout.LayoutParams(Ui.MATCH, 0, 1f))
        put(box, words)
        prayGrid = when { pray.w >= 1050 && pray.h < 150 -> 1; pray.w < 620 -> 6; else -> 2 }
        prayerRow.apply { orientation = if (prayGrid == 1) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL; gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(Ui.px(12), Ui.px(8), Ui.px(12), Ui.px(8)) }
        put(prayerRow, pray)
        fillPrayers()
    }

    /** A quiet edge of the design: the bottom (or top) band that no app place touches. */
    private fun stripSpot(): R4 {
        if (Cup.active(s)) return R4(80,530,1840,700)
        val hgt = 118
        fun free(r: R4) = s.slots.none { it.f.l < r.r && it.f.r > r.l && it.f.t < r.b && it.f.b > r.t } &&
            Scenes.hot[s.key].orEmpty().none { it.r.l < r.r && it.r.r > r.l && it.r.t < r.b && it.r.b > r.t }
        val bottom = R4(90, 1080 - 48 - hgt, 1830, 1080 - 48)
        if (free(bottom)) return bottom
        val top = R4(90, s.clock.b + 14, 1830, s.clock.b + 14 + hgt)
        if (free(top)) return top
        // otherwise the widest free band between the top and the places
        val minT = s.slots.minOf { it.f.t }
        if (minT - (s.clock.b + 14) >= 90) return R4(90, s.clock.b + 10, 1830, minOf(minT - 8, s.clock.b + 10 + hgt))
        val l = s.slots.minOf { it.f.l }; val r = s.slots.maxOf { it.f.r }
        return if (l - 90 >= 1920 - 90 - r) R4(70, 200, maxOf(300, l - 24), 900) else R4(minOf(1620, r + 24), 200, 1850, 900)
    }

    private fun line(t: String, sp: Int, color: Int, w: Float, tf: Typeface): TextView = Ui.text(a, sp.toFloat(), color, bold = true).apply {
        text = t; gravity = Gravity.CENTER; maxLines = 3; textDirection = View.TEXT_DIRECTION_RTL; typeface = tf
        if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(12, sp, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        // letters cut into the plate: a thin lit lip under light-on-dark letters, a soft shade under dark ones
        if (lumOf(color) > 140) setShadowLayer(2f, 0f, 2f, Color.argb(0xC0, 0, 0, 0)) else setShadowLayer(1.5f, 0f, 1.5f, Color.argb(0x90, 0xFF, 0xFF, 0xFF))
        layoutParams = LinearLayout.LayoutParams(Ui.MATCH, 0, w)
    }


    /** The five prayers of the chosen city in one line; the next one carries a fixed mark in the design's accent. */
    private fun fillPrayers() {
        val lk = look ?: return
        val d = Faith.prayers(a)
        if (d.next == shownNext && prayerRow.childCount > 0) return
        shownNext = d.next
        prayerRow.removeAllViews()
        val big = s.faith != null
        val cells = ArrayList<TextView>()
        cells.add(Ui.text(a, if (big) 30f else 24f, lk.ink, bold = true).apply {
            text = "مواقيت الصلاة • " + d.city; gravity = Gravity.CENTER; maxLines = 1; typeface = lk.font
            if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(12, if (big) 30 else 24, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            if (lumOf(lk.ink) > 140) setShadowLayer(3f, 0f, 2f, Color.argb(0xC0, 0, 0, 0))
        })
        d.names.forEachIndexed { i, n ->
            val next = i == d.next
            cells.add(Ui.text(a, if (big) 32f else 26f, if (next) lk.onAccent else lk.ink, bold = true).apply {
                text = n + "  " + d.times[i]; gravity = Gravity.CENTER; maxLines = 1; typeface = lk.font; includeFontPadding = false
                contentDescription = (if (next) "next:" else "prayer:") + n + " " + d.times[i]
                setPadding(Ui.px(14), 0, Ui.px(14), 0)
                if (next) background = Ui.box(lk.accent, 30f) else if (lumOf(lk.ink) > 140) setShadowLayer(3f, 0f, 2f, Color.argb(0xC0, 0, 0, 0))
                if (android.os.Build.VERSION.SDK_INT >= 26) setAutoSizeTextTypeUniformWithConfiguration(12, if (big) 32 else 26, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            })
        }
        if (prayGrid == 2) {   // two rows of three: the title and the first two prayers, then the last three
            for (row in 0..1) {
                val ln = LinearLayout(a).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER }
                for (c in cells.subList(row * 3, row * 3 + 3)) ln.addView(c, LinearLayout.LayoutParams(0, Ui.MATCH, 1f).apply { marginStart = Ui.px(4); marginEnd = Ui.px(4); topMargin = Ui.px(4); bottomMargin = Ui.px(4) })
                prayerRow.addView(ln, LinearLayout.LayoutParams(Ui.MATCH, 0, 1f))
            }
            return
        }
        cells.forEachIndexed { i, t ->
            if (prayerRow.orientation == LinearLayout.VERTICAL) prayerRow.addView(t, LinearLayout.LayoutParams(Ui.MATCH, 0, 1f).apply { topMargin = Ui.px(3) })
            // one line: every cell gets its share of the width and shrinks its text to fit, so the last prayer is never cut
            else if (i == 0) prayerRow.addView(t, LinearLayout.LayoutParams(0, Ui.MATCH, 1.5f).apply { marginEnd = Ui.px(12) })
            else prayerRow.addView(t, LinearLayout.LayoutParams(0, if (big) Ui.MATCH else Ui.px(44), 1f).apply { marginStart = Ui.px(6) })
        }
    }

    /** The largest free area of the design (above, below, beside the app places), split into verse, hadith, prayers. */
    private fun autoSpot(): FaithSpot {
        val l = s.slots.minOf { it.f.l }; val t = s.slots.minOf { it.f.t }
        val r = s.slots.maxOf { it.f.r }; val b = s.slots.maxOf { it.f.b }
        val top = minOf(1080, s.clock.b + 12)
        val cands = listOf(
            R4(64, top, 1856, t - 16), R4(64, b + 14, 1856, 1040),
            R4(64, top, l - 16, 1040), R4(r + 16, top, 1856, 1040),
        ).filter { it.w >= 420 && it.h >= 150 }
        val c = cands.maxByOrNull { minOf(it.w, it.h * 3).toLong() * it.h } ?: R4(64, top, 1856, minOf(1040, top + 220))
        return if (c.w >= c.h * 2.2f) {
            // wide: verse and hadith side by side, prayers below
            val mid = c.t + (c.h * 0.6f).toInt(); val half = c.l + c.w / 2
            FaithSpot(R4(half + 6, c.t, c.r, mid - 6), R4(c.l, c.t, half - 6, mid - 6), R4(c.l, mid + 4, c.r, c.b), false)
        } else {
            val h3 = c.h / 3
            FaithSpot(R4(c.l, c.t, c.r, c.t + h3 - 6), R4(c.l, c.t + h3, c.r, c.t + 2 * h3 - 6), R4(c.l, c.t + 2 * h3, c.r, c.b), false)
        }
    }
}
