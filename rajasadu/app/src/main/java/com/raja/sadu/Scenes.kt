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
class FaithSpot(val ayah: R4, val hadith: R4, val prayers: R4, val darkText: Boolean)

class Scene(val key: String, val name: String, val clock: R4, val clockInk: Int, val emboss: Boolean, val slots: List<Slot>,
            val faith: FaithSpot? = null, val dates: Boolean = false) {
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
    fun preview(c: android.content.Context): Int = c.resources.getIdentifier("p_$key", "drawable", c.packageName)
    fun previewThumb(c: android.content.Context): Int = c.resources.getIdentifier("pt_$key", "drawable", c.packageName)
    /** A swatch of the design's material, used to draw the marks of other apps. */
    fun texture(c: android.content.Context): Int = c.resources.getIdentifier("t_$key", "drawable", c.packageName)
}

object Scenes {
    const val DEFAULT = "scarf"

    val list = listOf(
        Scene("sukoon", "الطائف | سكون الهدا", R4(1560, 34, 1890, 124), 0xFF1C1C1C.toInt(), true,
            listOf(
                Slot("raja", R4(1525, 772, 1874, 1039), 0xFFF4F4F4.toInt(), true),
                Slot("youtube", R4(1152, 772, 1515, 1039), 0xFFF4F4F4.toInt(), true),
                Slot("shahid", R4(786, 772, 1146, 1039), 0xFFF4F4F4.toInt(), true),
                Slot("downloader", R4(419, 772, 780, 1039), 0xFFF4F4F4.toInt(), true),
                Slot("apps", R4(46, 772, 407, 1039), 0xFFF4F4F4.toInt(), true),
            ),
            faith = FaithSpot(R4(1060, 150, 1860, 450), R4(240, 150, 1020, 440), R4(150, 640, 1860, 744), darkText = true),
            dates = true),
        Scene("scarf", "مدرج بلباو", R4(1650, 50, 1890, 154), 0xFFDCDEE0.toInt(), true,
            listOf(
                Slot("raja", R4(190, 710, 530, 1020), 0xFFC5A468.toInt(), true, 2),
                Slot("youtube", R4(540, 710, 820, 1020), 0xFF373742.toInt(), false, 1),
                Slot("netflix", R4(870, 710, 1110, 1020), 0xFFCDC7C6.toInt(), true, 2),
                Slot("shahid", R4(1160, 710, 1450, 1020), 0xFF474752.toInt(), false, 1),
                Slot("apps", R4(1470, 710, 1750, 1020), 0xFFCECED2.toInt(), true, 2),
            )),
        Scene("newspaper", "جريدة الأبطال", R4(1740, 0, 1910, 70), 0xFFDBD6C7.toInt(), false,
            listOf(
                Slot("raja", R4(16, 90, 464, 420), 0xFFC2B8A5.toInt(), true, 0),
                Slot("youtube", R4(16, 430, 464, 680), 0xFFD9D3C5.toInt(), true, 0),
                Slot("netflix", R4(16, 690, 464, 940), 0xFFCDC5B6.toInt(), true, 0),
                Slot("shahid", R4(480, 820, 1200, 1000), 0xFFBFBAB3.toInt(), true, 0),
                Slot("apps", R4(1210, 836, 1890, 1000), 0xFFD2CBBE.toInt(), true, 0),
            )),
        Scene("evening", "جريدة الأبطال | طبعة المساء", R4(1674, 16, 1904, 156), 0xFFD3C7BB.toInt(), false,
            listOf(
                Slot("raja", R4(40, 816, 380, 1070), 0xFF31323F.toInt(), false, 0),
                Slot("youtube", R4(390, 816, 820, 1070), 0xFF463D3B.toInt(), false, 0),
                Slot("netflix", R4(850, 816, 1110, 1070), 0xFF2C2C36.toInt(), false, 0),
                Slot("shahid", R4(1170, 816, 1540, 1070), 0xFF1B1F32.toInt(), false, 0),
                Slot("apps", R4(1580, 816, 1890, 1070), 0xFF2D2D35.toInt(), false, 0),
            )),
        Scene("archive", "أرشيف التتويج", R4(1600, 4, 1910, 140), 0xFF2B2D3A.toInt(), false,
            listOf(
                Slot("raja", R4(1385, 185, 1905, 370), 0xFF2E303B.toInt(), false, 0),
                Slot("youtube", R4(1385, 395, 1905, 545), 0xFF313441.toInt(), false, 0),
                Slot("netflix", R4(1385, 560, 1905, 710), 0xFF2B2E3D.toInt(), false, 0),
                Slot("shahid", R4(1385, 730, 1905, 880), 0xFF323543.toInt(), false, 0),
                Slot("apps", R4(1385, 895, 1905, 1050), 0xFF2E3140.toInt(), false, 0),
            )),
        Scene("morning", "صباح المجد", R4(1600, 0, 1910, 176), 0xFF1E232B.toInt(), false,
            listOf(
                Slot("raja", R4(0, 224, 590, 400), 0xFF212529.toInt(), false, 0),
                Slot("youtube", R4(0, 410, 590, 570), 0xFF1C222D.toInt(), false, 0),
                Slot("netflix", R4(0, 584, 590, 740), 0xFF1B222C.toInt(), false, 0),
                Slot("shahid", R4(0, 756, 590, 910), 0xFF19202A.toInt(), false, 0),
                Slot("apps", R4(0, 920, 590, 1070), 0xFF1C222A.toInt(), false, 0),
            )),
        Scene("film", "عدسة بلباو", R4(1656, 10, 1910, 130), 0xFF242834.toInt(), false,
            listOf(
                Slot("raja", R4(370, 450, 800, 790), 0xFF4C4632.toInt(), false, 0),
                Slot("youtube", R4(810, 450, 1210, 790), 0xFF292F3C.toInt(), false, 0),
                Slot("netflix", R4(1230, 450, 1630, 790), 0xFF272C38.toInt(), false, 0),
                Slot("shahid", R4(530, 780, 1000, 1070), 0xFF2A2D39.toInt(), false, 0),
                Slot("apps", R4(1030, 780, 1520, 1070), 0xFF2D3039.toInt(), false, 0),
            )),
        Scene("tactics", "ورقة المباراة", R4(1560, 0, 1910, 144), 0xFF272E38.toInt(), false,
            listOf(
                Slot("raja", R4(610, 470, 900, 740), 0xFF554C32.toInt(), false, 0),
                Slot("youtube", R4(1120, 480, 1380, 740), 0xFF353840.toInt(), false, 0),
                Slot("netflix", R4(880, 680, 1140, 930), 0xFF2A303B.toInt(), false, 0),
                Slot("shahid", R4(620, 840, 870, 1080), 0xFF31353E.toInt(), false, 0),
                Slot("apps", R4(1130, 840, 1380, 1080), 0xFF393B3F.toInt(), false, 0),
            )),
        Scene("tickets", "ليلة التتويج", R4(1460, 16, 1896, 110), 0xFFBDBCBC.toInt(), false,
            listOf(
                Slot("raja", R4(1500, 830, 1900, 1040), 0xFF827464.toInt(), false, 0),
                Slot("youtube", R4(1140, 830, 1490, 1040), 0xFF6A676C.toInt(), false, 0),
                Slot("netflix", R4(780, 830, 1130, 1040), 0xFF747173.toInt(), false, 0),
                Slot("shahid", R4(410, 830, 770, 1040), 0xFF747072.toInt(), false, 0),
                Slot("apps", R4(40, 830, 390, 1040), 0xFF6C6A6E.toInt(), false, 0),
            )),
        Scene("trophy", "خزانة الكأس", R4(1740, 16, 1910, 96), 0xFFCFCFCF.toInt(), true,
            listOf(
                Slot("raja", R4(610, 320, 1030, 640), 0xFF5B5146.toInt(), false, 0),
                Slot("youtube", R4(1040, 320, 1450, 640), 0xFF4A4848.toInt(), false, 0),
                Slot("netflix", R4(1460, 320, 1840, 640), 0xFF373435.toInt(), false, 0),
                Slot("shahid", R4(870, 630, 1200, 900), 0xFF423F3E.toInt(), false, 0),
                Slot("apps", R4(1270, 630, 1600, 900), 0xFF444041.toInt(), false, 0),
            )),
        Scene("scoreboard", "صافرة النهاية", R4(1656, 10, 1850, 96), 0xFFD2C4A5.toInt(), false,
            listOf(
                Slot("raja", R4(1150, 160, 1880, 270), 0xFFBB934D.toInt(), true, 0),
                Slot("youtube", R4(1150, 280, 1880, 400), 0xFFBA9653.toInt(), true, 0),
                Slot("netflix", R4(1150, 410, 1880, 530), 0xFFBB9853.toInt(), true, 0),
                Slot("shahid", R4(1150, 536, 1880, 656), 0xFFBC9C55.toInt(), true, 0),
                Slot("apps", R4(1150, 664, 1880, 784), 0xFFC09F59.toInt(), true, 0),
            )),
        Scene("tunnel", "نفق بلباو", R4(1700, 10, 1900, 104), 0xFFD0D2D4.toInt(), true,
            listOf(
                Slot("raja", R4(720, 320, 1260, 490), 0xFF363841.toInt(), false, 0),
                Slot("youtube", R4(1300, 380, 1890, 550), 0xFF2D323F.toInt(), false, 0),
                Slot("netflix", R4(720, 540, 1260, 690), 0xFF383A42.toInt(), false, 0),
                Slot("shahid", R4(1300, 610, 1890, 780), 0xFF32353F.toInt(), false, 0),
                Slot("apps", R4(720, 730, 1260, 890), 0xFF35373E.toInt(), false, 0),
            )),
        Scene("locker", "غرفة الأبطال", R4(1720, 24, 1910, 100), 0xFFCCCCCD.toInt(), true,
            listOf(
                Slot("raja", R4(910, 300, 1270, 670), 0xFF9C7945.toInt(), false, 0),
                Slot("youtube", R4(1280, 350, 1550, 620), 0xFF994B46.toInt(), false, 0),
                Slot("netflix", R4(1570, 350, 1880, 620), 0xFF97564F.toInt(), false, 0),
                Slot("shahid", R4(950, 670, 1300, 920), 0xFF72746B.toInt(), false, 0),
                Slot("apps", R4(1330, 660, 1700, 920), 0xFF6B6562.toInt(), false, 0),
            )),
        Scene("parade", "موكب الأبطال", R4(1716, 16, 1910, 104), 0xFFBBB8B3.toInt(), true,
            listOf(
                Slot("raja", R4(236, 480, 620, 760), 0xFFB3935F.toInt(), true, 0),
                Slot("youtube", R4(600, 480, 830, 760), 0xFFCDBBA4.toInt(), true, 0),
                Slot("netflix", R4(900, 480, 1110, 760), 0xFFCBBAA6.toInt(), true, 0),
                Slot("shahid", R4(1180, 480, 1430, 760), 0xFFBBAD9B.toInt(), true, 0),
                Slot("apps", R4(1480, 480, 1720, 760), 0xFFDAC6AD.toInt(), true, 0),
            )),
        Scene("hada", "الهدا | التلفريك", R4(1724, 20, 1900, 100), 0xFFE0DCCA.toInt(), true,
            listOf(
                Slot("youtube", R4(170, 460, 540, 750), 0xFFD47A6C.toInt(), true, 0),
                Slot("netflix", R4(590, 480, 980, 770), 0xFFD17846.toInt(), false, 0),
                Slot("shahid", R4(1030, 510, 1360, 790), 0xFFBBBAA1.toInt(), true, 0),
                Slot("raja", R4(1460, 510, 1750, 800), 0xFFE7CCAA.toInt(), true, 0),
            )),
        Scene("t10", "تذكرة العرض", R4(1790, 40, 1912, 116), 0xFFBCBEC4.toInt(), false,
            listOf(
                Slot("youtube", R4(20, 710, 500, 980), 0xFF403C44.toInt(), false, 0),
                Slot("netflix", R4(510, 710, 990, 980), 0xFF2E3142.toInt(), false, 0),
                Slot("shahid", R4(1000, 710, 1470, 980), 0xFF2D3244.toInt(), false, 0),
                Slot("raja", R4(1480, 710, 1900, 980), 0xFF303346.toInt(), false, 0),
            )),
        Scene("t11", "غرفة التعليق", R4(1790, 40, 1912, 116), 0xFFC2C4C6.toInt(), true,
            listOf(
                Slot("youtube", R4(360, 620, 720, 890), 0xFFD8A263.toInt(), false, 0),
                Slot("netflix", R4(740, 620, 1070, 890), 0xFFB85546.toInt(), false, 0),
                Slot("shahid", R4(1090, 620, 1410, 890), 0xFF625E59.toInt(), false, 0),
                Slot("raja", R4(1430, 620, 1780, 890), 0xFF5D5253.toInt(), false, 0),
            )),
        Scene("t12", "دفتر الكشافين", R4(1790, 30, 1912, 110), 0xFFA4A3A3.toInt(), false,
            listOf(
                Slot("youtube", R4(240, 330, 700, 980), 0xFF565155.toInt(), false, 0),
                Slot("netflix", R4(730, 330, 1090, 990), 0xFF59545A.toInt(), false, 0),
                Slot("shahid", R4(1110, 330, 1380, 980), 0xFF5C5557.toInt(), false, 0),
                Slot("raja", R4(1400, 300, 1860, 950), 0xFF4F494C.toInt(), false, 0),
            )),
        Scene("t13", "جدارية سون", R4(1790, 40, 1912, 120), 0xFFD1D3D8.toInt(), true,
            listOf(
                Slot("youtube", R4(10, 640, 540, 1000), 0xFFCFF031.toInt(), true, 0),
                Slot("netflix", R4(560, 660, 1040, 960), 0xFFD0D0DA.toInt(), true, 0),
                Slot("shahid", R4(1060, 660, 1540, 960), 0xFFDDDDE5.toInt(), true, 0),
                Slot("raja", R4(1560, 640, 1915, 1000), 0xFFDBDFC1.toInt(), true, 0),
            )),
        Scene("t14", "دبابيس الجاكيت", R4(1790, 50, 1912, 120), 0xFFC6C8CF.toInt(), true,
            listOf(
                Slot("youtube", R4(310, 280, 760, 820), 0xFFC29765.toInt(), true, 0),
                Slot("netflix", R4(730, 30, 1280, 500), 0xFFA5513F.toInt(), true, 0),
                Slot("shahid", R4(740, 550, 1200, 1050), 0xFFA8BAB0.toInt(), true, 0),
                Slot("raja", R4(1210, 300, 1680, 830), 0xFFC9C6AB.toInt(), true, 0),
            )),
        Scene("t15", "قصاصات الجماهير", R4(1790, 40, 1912, 120), 0xFFD8D9DC.toInt(), false,
            listOf(
                Slot("youtube", R4(180, 160, 980, 520), 0xFF141611.toInt(), false, 0),
                Slot("netflix", R4(990, 210, 1740, 520), 0xFF151A37.toInt(), false, 0),
                Slot("shahid", R4(150, 530, 880, 900), 0xFF131834.toInt(), false, 0),
                Slot("raja", R4(900, 560, 1780, 900), 0xFF131A30.toInt(), false, 0),
            )),
        Scene("t16", "ركنية الملعب", R4(1790, 20, 1912, 100), 0xFFA2A4A4.toInt(), false,
            listOf(
                Slot("youtube", R4(910, 120, 1500, 240), 0xFFAEAFA7.toInt(), true, 0),
                Slot("netflix", R4(960, 280, 1550, 420), 0xFFACADAB.toInt(), true, 0),
                Slot("shahid", R4(1040, 460, 1560, 620), 0xFF96AEAA.toInt(), true, 0),
                Slot("raja", R4(770, 660, 1830, 900), 0xFFC3B682.toInt(), true, 0),
            )),
        Scene("t17", "ميداليات النهائي", R4(1790, 30, 1912, 100), 0xFFA1A2A3.toInt(), true,
            listOf(
                Slot("youtube", R4(210, 360, 790, 960), 0xFF927F6A.toInt(), true, 0),
                Slot("netflix", R4(690, 180, 1090, 600), 0xFF817469.toInt(), true, 0),
                Slot("shahid", R4(1020, 450, 1470, 940), 0xFF7B726E.toInt(), true, 0),
                Slot("raja", R4(1410, 270, 1800, 660), 0xFF857C79.toInt(), true, 0),
            )),
        Scene("t18", "مظلة المطر", R4(1790, 30, 1912, 100), 0xFFAFAEAF.toInt(), true,
            listOf(
                Slot("youtube", R4(150, 480, 460, 810), 0xFFBBAFAB.toInt(), true, 2),
                Slot("netflix", R4(510, 650, 910, 860), 0xFF820E0D.toInt(), false, 1),
                Slot("shahid", R4(1000, 660, 1380, 880), 0xFF9AADB0.toInt(), true, 2),
                Slot("raja", R4(1440, 480, 1760, 820), 0xFF484444.toInt(), false, 1),
            )),
        Scene("taif_rose", "الطائف | حصاد الورد", R4(1584, 7, 1896, 95), 0xFFF1F0EF.toInt(), false,
            listOf(
                Slot("youtube", R4(658, 105, 1262, 647), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1298, 105, 1755, 640), 0xFFF6F0E4.toInt(), true, 0),
                Slot("raja", R4(527, 597, 934, 975), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(970, 614, 1508, 975), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1528, 597, 1853, 975), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("taif_hada", "الطائف | تلفريك الهدا", R4(1615, 7, 1910, 89), 0xFFF0F2F6.toInt(), false,
            listOf(
                Slot("youtube", R4(729, 227, 1123, 597), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1205, 227, 1599, 597), 0xFFF6F0E4.toInt(), true, 0),
                Slot("raja", R4(630, 607, 958, 942), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(975, 607, 1369, 942), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1385, 607, 1681, 942), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("taif_shubra", "الطائف | قصر شبرا", R4(1601, 10, 1896, 88), 0xFFF8F7F6.toInt(), true,
            listOf(
                Slot("youtube", R4(652, 141, 1176, 566), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1186, 141, 1726, 566), 0xFFF6F0E4.toInt(), true, 0),
                Slot("raja", R4(652, 589, 1006, 959), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(1012, 589, 1421, 959), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1438, 589, 1732, 959), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("taif_shafa", "الطائف | الشفا", R4(1602, 16, 1896, 95), 0xFFF7F8F7.toInt(), true,
            listOf(
                Slot("youtube", R4(603, 141, 1127, 566), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1143, 141, 1651, 566), 0xFFF6F0E4.toInt(), true, 0),
                Slot("raja", R4(450, 573, 882, 949), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(898, 573, 1389, 949), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1399, 573, 1798, 949), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("taif_okaz", "الطائف | سوق عكاظ", R4(1604, 6, 1896, 84), 0xFFF4F3F2.toInt(), true,
            listOf(
                Slot("youtube", R4(777, 185, 1263, 590), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1263, 185, 1701, 590), 0xFFF6F0E4.toInt(), true, 0),
                Slot("raja", R4(647, 606, 1020, 947), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(1020, 606, 1474, 947), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1474, 606, 1750, 947), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("riyadh_mud", "الرياض | الطين النجدي", R4(1703, 14, 1896, 84), 0xFFE7E7EC.toInt(), true,
            listOf(
                Slot("raja", R4(143, 470, 529, 996), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(553, 487, 890, 996), 0xFF281C12.toInt(), false, 0),
                Slot("netflix", R4(907, 487, 1223, 996), 0xFF281C12.toInt(), false, 0),
                Slot("shahid", R4(1240, 505, 1563, 996), 0xFF281C12.toInt(), false, 0),
                Slot("apps", R4(1570, 522, 1896, 996), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("riyadh_glass", "الرياض | الزجاج", R4(1713, 14, 1906, 84), 0xFFEEEEF3.toInt(), true,
            listOf(
                Slot("raja", R4(135, 452, 521, 1013), 0xFF281C12.toInt(), false, 0),
                Slot("youtube", R4(549, 470, 889, 1013), 0xFF281C12.toInt(), false, 0),
                Slot("netflix", R4(913, 480, 1239, 1013), 0xFF281C12.toInt(), false, 0),
                Slot("shahid", R4(1257, 494, 1555, 996), 0xFF281C12.toInt(), false, 0),
                Slot("apps", R4(1572, 505, 1871, 996), 0xFF281C12.toInt(), false, 0),
            )),
        Scene("riyadh_wadi", "الرياض | وادي حنيفة", R4(1701, 21, 1896, 92), 0xFFF6F7F9.toInt(), true,
            listOf(
                Slot("raja", R4(55, 474, 480, 1023), 0xFF281C12.toInt(), false, 0),
                Slot("youtube", R4(498, 485, 859, 1023), 0xFF281C12.toInt(), false, 0),
                Slot("netflix", R4(869, 499, 1216, 1023), 0xFF281C12.toInt(), false, 0),
                Slot("shahid", R4(1227, 510, 1560, 1023), 0xFF281C12.toInt(), false, 0),
                Slot("apps", R4(1567, 521, 1896, 1023), 0xFF281C12.toInt(), false, 0),
            )),
        Scene("riyadh_gold", "الرياض | المصمك الذهبي", R4(1711, 21, 1906, 92), 0xFFF2EFF2.toInt(), true,
            listOf(
                Slot("raja", R4(82, 404, 496, 988), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(507, 414, 868, 988), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(872, 421, 1233, 988), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(1233, 421, 1587, 988), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1587, 421, 1934, 988), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("riyadh_metro", "الرياض | المترو", R4(1699, 21, 1895, 93), 0xFFF1F0F3.toInt(), true,
            listOf(
                Slot("raja", R4(77, 478, 515, 1048), 0xFF281C12.toInt(), false, 0),
                Slot("youtube", R4(529, 488, 904, 1048), 0xFF281C12.toInt(), false, 0),
                Slot("netflix", R4(914, 503, 1264, 1048), 0xFF281C12.toInt(), false, 0),
                Slot("shahid", R4(1278, 513, 1620, 1048), 0xFF281C12.toInt(), false, 0),
                Slot("apps", R4(1627, 531, 1930, 1048), 0xFF281C12.toInt(), false, 0),
            )),
        Scene("sharq_ahsa", "الشرقية | الأحساء", R4(1699, 16, 1896, 89), 0xFFFCFDFD.toInt(), true,
            listOf(
                Slot("raja", R4(294, 154, 787, 640), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(806, 154, 1332, 640), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1345, 154, 1847, 640), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(419, 663, 1272, 1008), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1299, 663, 1716, 1008), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("sharq_ithra", "الشرقية | إثراء", R4(1714, 16, 1911, 89), 0xFFF3F2F4.toInt(), true,
            listOf(
                Slot("raja", R4(302, 148, 794, 630), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(817, 148, 1320, 630), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1346, 148, 1851, 630), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(384, 663, 1270, 1014), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1303, 663, 1812, 1014), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("sharq_khobar", "الشرقية | الخبر", R4(1711, 23, 1907, 95), 0xFFF6F4F4.toInt(), true,
            listOf(
                Slot("raja", R4(402, 154, 876, 638), 0xFF281C12.toInt(), false, 0),
                Slot("youtube", R4(876, 154, 1367, 638), 0xFF281C12.toInt(), false, 0),
                Slot("netflix", R4(1383, 154, 1842, 638), 0xFF281C12.toInt(), false, 0),
                Slot("shahid", R4(418, 655, 1269, 1031), 0xFF281C12.toInt(), false, 0),
                Slot("apps", R4(1295, 655, 1711, 1031), 0xFF281C12.toInt(), false, 0),
            )),
        Scene("sharq_qatif", "الشرقية | القطيف", R4(1730, 23, 1910, 95), 0xFFF8F9F9.toInt(), true,
            listOf(
                Slot("raja", R4(323, 154, 814, 638), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(830, 154, 1321, 638), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1337, 154, 1838, 638), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(431, 655, 1256, 1037), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1282, 655, 1730, 1037), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("sharq_qara", "الشرقية | جبل قارة", R4(1696, 29, 1897, 104), 0xFFFAF8F6.toInt(), true,
            listOf(
                Slot("raja", R4(350, 162, 837, 655), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(846, 162, 1356, 655), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(1365, 162, 1874, 655), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(425, 665, 1333, 1028), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1339, 665, 1793, 1028), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("makkah_wood", "مكة | الرواشين", R4(1715, 23, 1896, 89), 0xFFEAE6E3.toInt(), true,
            listOf(
                Slot("raja", R4(796, 154, 1305, 574), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(1321, 154, 1830, 574), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(747, 597, 1124, 1001), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(1141, 597, 1518, 1001), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1538, 597, 1879, 1001), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("makkah_brass", "مكة | الفوانيس النحاسية", R4(1681, 30, 1878, 95), 0xFFF3F1EC.toInt(), true,
            listOf(
                Slot("raja", R4(745, 89, 1254, 565), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(1270, 89, 1829, 565), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(581, 581, 1018, 1008), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(1031, 581, 1458, 1008), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1471, 581, 1911, 1008), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("makkah_stone", "مكة | جبال الحجاز", R4(1674, 23, 1854, 88), 0xFFF5F3EE.toInt(), true,
            listOf(
                Slot("raja", R4(643, 115, 1249, 579), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(1255, 115, 1854, 579), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(627, 589, 1069, 1037), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(1085, 589, 1511, 1037), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1517, 589, 1897, 1037), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("makkah_leather", "مكة | قوافل الجلد", R4(1699, 23, 1879, 88), 0xFFE6DFD8.toInt(), true,
            listOf(
                Slot("raja", R4(603, 131, 1241, 579), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(1274, 131, 1863, 579), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(505, 599, 963, 1037), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(979, 599, 1438, 1037), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1454, 599, 1896, 1037), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("makkah_copper", "مكة | النحاس المخرّم", R4(1708, 16, 1886, 81), 0xFFFCFAF7.toInt(), true,
            listOf(
                Slot("raja", R4(735, 130, 1286, 558), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(1303, 130, 1886, 558), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(686, 584, 1076, 1028), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(1092, 584, 1514, 1028), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1520, 584, 1896, 1028), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("madinah_wood", "المدينة | الخشب المنقوش", R4(1700, 24, 1900, 94), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(762, 123, 1262, 584), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(1281, 123, 1807, 584), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(647, 603, 1062, 1026), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(1089, 603, 1531, 1026), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1542, 603, 1896, 1026), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("madinah_brass", "المدينة | النحاس", R4(1700, 24, 1900, 94), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(570, 123, 1127, 584), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(1173, 123, 1742, 584), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(428, 603, 897, 1053), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(935, 603, 1435, 1053), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1465, 603, 1896, 1053), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("madinah_rock", "المدينة | جبل أحد", R4(1700, 24, 1900, 94), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(489, 46, 1116, 559), 0xFFF6F0E4.toInt(), true, 0),
                Slot("youtube", R4(1154, 46, 1801, 559), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(355, 578, 869, 1053), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(907, 578, 1420, 1053), 0xFFF6F0E4.toInt(), true, 0),
                Slot("apps", R4(1447, 578, 1896, 1053), 0xFFF6F0E4.toInt(), true, 0),
            )),
        Scene("madinah_palm", "المدينة | خوص النخيل", R4(1700, 24, 1900, 94), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(584, 65, 1154, 559), 0xFF281C12.toInt(), false, 0),
                Slot("youtube", R4(1192, 65, 1782, 559), 0xFF281C12.toInt(), false, 0),
                Slot("netflix", R4(565, 578, 964, 1053), 0xFF281C12.toInt(), false, 0),
                Slot("shahid", R4(983, 578, 1477, 1053), 0xFF281C12.toInt(), false, 0),
                Slot("apps", R4(1496, 578, 1896, 1053), 0xFF281C12.toInt(), false, 0),
            )),
        Scene("madinah_rail", "المدينة | سكة حديد الحجاز", R4(1700, 24, 1900, 94), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(484, 34, 1052, 496), 0xFF281C12.toInt(), false, 0),
                Slot("youtube", R4(1071, 34, 1943, 496), 0xFFF6F0E4.toInt(), true, 0),
                Slot("netflix", R4(238, 565, 787, 1084), 0xFFF6F0E4.toInt(), true, 0),
                Slot("shahid", R4(806, 565, 1393, 1084), 0xFF281C12.toInt(), false, 0),
                Slot("apps", R4(1412, 565, 1924, 1084), 0xFFF6F0E4.toInt(), true, 0),
            )),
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
