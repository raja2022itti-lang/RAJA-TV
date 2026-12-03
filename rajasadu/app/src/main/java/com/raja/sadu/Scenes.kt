package com.raja.sadu

/** A rectangle in the design picture's own pixels (1920×1080). */
class R4(val l: Int, val t: Int, val r: Int, val b: Int) {
    val w get() = r - l
    val h get() = b - t
}

/** One app place of a design: [f] the place (a real button), [app] the app the approved design shows there,
 *  [ink] the design's ink/thread/metal colour for names, [dark] whether the place's material is dark. */
class Slot(val app: String, val f: R4, val ink: Int, val dark: Boolean, val tone: Int = 0)

/**
 * An approved design. The background is the emptied picture (no symbols, names, selection or clock); every place
 * is a real button that draws its app's symbol in this design's material and the app's name in Arabic and English.
 */
/** Where a design shows the verse, the hadith and the prayer times (when it has its own places for them). */
/** A drawn menu item or icon of the design made into a working button (home, apps, live, search, settings, wifi). */
class Hot(val action: String, val r: R4)

class FaithSpot(val ayah: R4, val hadith: R4, val prayers: R4, val darkText: Boolean)

class Scene(val key: String, val name: String, val clock: R4, val clockInk: Int, val emboss: Boolean, val slots: List<Slot>,
            val faith: FaithSpot? = null, val dates: Boolean = false, val free: Boolean = false, val group: String = "") {
    val allSlot: Int get() = slots.indexOfFirst { it.app == "apps" }
    fun image(c: android.content.Context): Int = c.resources.getIdentifier("scene_$key", "drawable", c.packageName)
    fun thumb(c: android.content.Context): Int = c.resources.getIdentifier("scene_${key}_t", "drawable", c.packageName)
    /** The design's own drawing of an app's mark (RAJA TV, YouTube, Netflix, Shahid, all apps). */
    fun symbol(c: android.content.Context, app: String, at: Slot? = null): Int {
        val src = slots.firstOrNull { it.app == app }
        // On scarves and umbrellas the cloth alternates: the mark is re-threaded in the colour that shows on this cloth.
        if (at != null && src != null && at.tone != 0 && src.tone != 0 && at.tone != src.tone) {
            val inv = c.resources.getIdentifier("s_${key}_${app}_inv", "drawable", c.packageName)
            if (inv != 0) return inv
        }
        return c.resources.getIdentifier("s_${key}_$app", "drawable", c.packageName)
    }
    /** The approved design as it was drawn, for the preview in the list of designs. */
    fun preview(c: android.content.Context): Int = if (Cup.active(this)) previewThumb(c) else if (group.isNotEmpty()) image(c) else c.resources.getIdentifier("p_$key", "drawable", c.packageName)
    fun previewThumb(c: android.content.Context): Int = c.resources.getIdentifier("pt_$key", "drawable", c.packageName)
    /** A swatch of the design's material, used to draw the marks of other apps. */
    fun texture(c: android.content.Context): Int = c.resources.getIdentifier("t_$key", "drawable", c.packageName)
}

object Scenes {
    const val DEFAULT = "riyadh_shabab"

    val list = listOf(
        // New designs (Dec 2026): the places are empty tiles; each takes the app at its spot in the user's own order.
        Scene("riyadh_shabab", "الرياض | ملعب الشباب", R4(1250, 20, 1490, 96), 0xFFF6F7F9.toInt(), true,
            listOf(
                Slot("", R4(1560, 734, 1866, 1039), 0xFFEDE6DA.toInt(), true),
                Slot("", R4(1183, 734, 1489, 1039), 0xFFEDE6DA.toInt(), true),
                Slot("", R4(811, 735, 1116, 1039), 0xFFEDE6DA.toInt(), true),
                Slot("", R4(436, 734, 741, 1039), 0xFFEDE6DA.toInt(), true),
                Slot("apps", R4(57, 734, 362, 1039), 0xFFEDE6DA.toInt(), true),
            ), free = true),
        Scene("taif_road", "الطائف | طريق الهدا", R4(1736, 16, 1904, 92), 0xFF262626.toInt(), true,
            listOf(
                Slot("", R4(1518, 690, 1823, 1007), 0xFF2A2A2A.toInt(), false),
                Slot("", R4(1164, 690, 1462, 1007), 0xFF2A2A2A.toInt(), false),
                Slot("", R4(814, 690, 1109, 1007), 0xFF2A2A2A.toInt(), false),
                Slot("", R4(466, 690, 762, 1007), 0xFF2A2A2A.toInt(), false),
                Slot("apps", R4(107, 690, 413, 1007), 0xFF2A2A2A.toInt(), false),
            ), free = true),
    ) + Cup.scenes + Matchday.scenes

    /** The design's own drawn menus and icons, as working buttons. */
    val hot: Map<String, List<Hot>> = mapOf(
        "riyadh_shabab" to listOf(Hot("search", R4(1510, 12, 1594, 100)), Hot("notify", R4(1606, 12, 1690, 100)), Hot("settings", R4(1702, 12, 1786, 100)), Hot("wifi", R4(1798, 12, 1882, 100))),
        "taif_road" to listOf(Hot("search", R4(1378, 14, 1458, 94)), Hot("notify", R4(1474, 14, 1554, 94)), Hot("settings", R4(1564, 14, 1644, 94)), Hot("wifi", R4(1654, 14, 1734, 94))),
    )

    fun of(key: String): Scene? = list.firstOrNull { it.key == key }

    /** Which of the design's own marks belongs to an installed app (by package name). */
    fun symbolOf(pkg: String): String? {
        val p = pkg.lowercase()
        return when {
            p == "com.raja.tv" || (p.startsWith("com.raja.") && p != "com.raja.sadu" && p.contains("tv")) -> "raja"
            p == "com.google.android.youtube.tv" || p == "com.google.android.youtube" || p == "com.google.android.youtube.googletv" -> "youtube"
            p.startsWith("com.netflix.") -> "netflix"
            p.contains("shahid") -> "shahid"
            p.contains("downloader") -> "downloader"
            else -> null
        }
    }
}
