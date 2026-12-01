package com.raja.sadu

/** A rectangle in the design picture's own pixels (1920×1080). */
class R4(val l: Int, val t: Int, val r: Int, val b: Int) {
    val w get() = r - l
    val h get() = b - t
}

/** One app place of a design: [f] the place (a real button), [app] the app the approved design shows there,
 *  [ink] the design's ink/thread/metal colour for names, [dark] whether the place's material is dark. */
class Slot(val app: String, val f: R4, val ink: Int, val dark: Boolean)

/**
 * An approved design. The background is the emptied picture (no symbols, names, selection or clock); every place
 * is a real button that draws its app's symbol in this design's material and the app's name in Arabic and English.
 */
class Scene(val key: String, val name: String, val clock: R4, val clockInk: Int, val emboss: Boolean, val slots: List<Slot>) {
    val allSlot: Int get() = slots.indexOfFirst { it.app == "apps" }
    fun image(c: android.content.Context): Int = c.resources.getIdentifier("scene_$key", "drawable", c.packageName)
    fun thumb(c: android.content.Context): Int = c.resources.getIdentifier("scene_${key}_t", "drawable", c.packageName)
    /** The design's own drawing of an app's mark (RAJA TV, YouTube, Netflix, Shahid, all apps). */
    fun symbol(c: android.content.Context, app: String): Int = c.resources.getIdentifier("s_${key}_$app", "drawable", c.packageName)
    /** A swatch of the design's material, used to draw the marks of other apps. */
    fun texture(c: android.content.Context): Int = c.resources.getIdentifier("t_$key", "drawable", c.packageName)
}

object Scenes {
    const val DEFAULT = "scarf"

    val list = listOf(
        Scene("scarf", "مدرج بلباو", R4(1650, 50, 1890, 154), 0xFFDCDEE0.toInt(), true,
            listOf(
                Slot("raja", R4(190, 710, 530, 1020), 0xFFC5A468.toInt(), true),
                Slot("youtube", R4(540, 710, 820, 1020), 0xFF373742.toInt(), false),
                Slot("netflix", R4(870, 710, 1110, 1020), 0xFFCDC7C6.toInt(), true),
                Slot("shahid", R4(1160, 710, 1450, 1020), 0xFF474752.toInt(), false),
                Slot("apps", R4(1470, 710, 1750, 1020), 0xFFCECED2.toInt(), true),
            )),
        Scene("newspaper", "جريدة الأبطال", R4(1740, 0, 1910, 70), 0xFFDBD6C7.toInt(), false,
            listOf(
                Slot("raja", R4(16, 90, 464, 420), 0xFFC2B8A5.toInt(), true),
                Slot("youtube", R4(16, 430, 464, 680), 0xFFD9D3C5.toInt(), true),
                Slot("netflix", R4(16, 690, 464, 940), 0xFFCDC5B6.toInt(), true),
                Slot("shahid", R4(480, 820, 1200, 1000), 0xFFBFBAB3.toInt(), true),
                Slot("apps", R4(1210, 836, 1890, 1000), 0xFFD2CBBE.toInt(), true),
            )),
        Scene("evening", "جريدة الأبطال | طبعة المساء", R4(1674, 16, 1904, 156), 0xFFD3C7BB.toInt(), false,
            listOf(
                Slot("raja", R4(40, 816, 380, 1070), 0xFF31323F.toInt(), false),
                Slot("youtube", R4(390, 816, 820, 1070), 0xFF463D3B.toInt(), false),
                Slot("netflix", R4(850, 816, 1110, 1070), 0xFF2C2C36.toInt(), false),
                Slot("shahid", R4(1170, 816, 1540, 1070), 0xFF1B1F32.toInt(), false),
                Slot("apps", R4(1580, 816, 1890, 1070), 0xFF2D2D35.toInt(), false),
            )),
        Scene("archive", "أرشيف التتويج", R4(1600, 4, 1910, 140), 0xFF2B2D3A.toInt(), false,
            listOf(
                Slot("raja", R4(1385, 185, 1905, 370), 0xFF2E303B.toInt(), false),
                Slot("youtube", R4(1385, 395, 1905, 545), 0xFF313441.toInt(), false),
                Slot("netflix", R4(1385, 560, 1905, 710), 0xFF2B2E3D.toInt(), false),
                Slot("shahid", R4(1385, 730, 1905, 880), 0xFF323543.toInt(), false),
                Slot("apps", R4(1385, 895, 1905, 1050), 0xFF2E3140.toInt(), false),
            )),
        Scene("morning", "صباح المجد", R4(1600, 0, 1910, 176), 0xFF1E232B.toInt(), false,
            listOf(
                Slot("raja", R4(0, 224, 590, 400), 0xFF212529.toInt(), false),
                Slot("youtube", R4(0, 410, 590, 570), 0xFF1C222D.toInt(), false),
                Slot("netflix", R4(0, 584, 590, 740), 0xFF1B222C.toInt(), false),
                Slot("shahid", R4(0, 756, 590, 910), 0xFF19202A.toInt(), false),
                Slot("apps", R4(0, 920, 590, 1070), 0xFF1C222A.toInt(), false),
            )),
        Scene("film", "عدسة بلباو", R4(1656, 10, 1910, 130), 0xFF242834.toInt(), false,
            listOf(
                Slot("raja", R4(370, 450, 800, 790), 0xFF4C4632.toInt(), false),
                Slot("youtube", R4(810, 450, 1210, 790), 0xFF292F3C.toInt(), false),
                Slot("netflix", R4(1230, 450, 1630, 790), 0xFF272C38.toInt(), false),
                Slot("shahid", R4(530, 780, 1000, 1070), 0xFF2A2D39.toInt(), false),
                Slot("apps", R4(1030, 780, 1520, 1070), 0xFF2D3039.toInt(), false),
            )),
        Scene("tactics", "ورقة المباراة", R4(1560, 0, 1910, 144), 0xFF272E38.toInt(), false,
            listOf(
                Slot("raja", R4(610, 470, 900, 740), 0xFF554C32.toInt(), false),
                Slot("youtube", R4(1120, 480, 1380, 740), 0xFF353840.toInt(), false),
                Slot("netflix", R4(880, 680, 1140, 930), 0xFF2A303B.toInt(), false),
                Slot("shahid", R4(620, 840, 870, 1080), 0xFF31353E.toInt(), false),
                Slot("apps", R4(1130, 840, 1380, 1080), 0xFF393B3F.toInt(), false),
            )),
        Scene("tickets", "ليلة التتويج", R4(1460, 16, 1896, 110), 0xFFBDBCBC.toInt(), false,
            listOf(
                Slot("raja", R4(1500, 830, 1900, 1040), 0xFF827464.toInt(), false),
                Slot("youtube", R4(1140, 830, 1490, 1040), 0xFF6A676C.toInt(), false),
                Slot("netflix", R4(780, 830, 1130, 1040), 0xFF747173.toInt(), false),
                Slot("shahid", R4(410, 830, 770, 1040), 0xFF747072.toInt(), false),
                Slot("apps", R4(40, 830, 390, 1040), 0xFF6C6A6E.toInt(), false),
            )),
        Scene("trophy", "خزانة الكأس", R4(1740, 16, 1910, 96), 0xFFCFCFCF.toInt(), true,
            listOf(
                Slot("raja", R4(610, 320, 1030, 640), 0xFF5B5146.toInt(), false),
                Slot("youtube", R4(1040, 320, 1450, 640), 0xFF4A4848.toInt(), false),
                Slot("netflix", R4(1460, 320, 1840, 640), 0xFF373435.toInt(), false),
                Slot("shahid", R4(870, 630, 1200, 900), 0xFF423F3E.toInt(), false),
                Slot("apps", R4(1270, 630, 1600, 900), 0xFF444041.toInt(), false),
            )),
        Scene("scoreboard", "صافرة النهاية", R4(1656, 10, 1850, 96), 0xFFD2C4A5.toInt(), false,
            listOf(
                Slot("raja", R4(1150, 160, 1880, 270), 0xFFBB934D.toInt(), true),
                Slot("youtube", R4(1150, 280, 1880, 400), 0xFFBA9653.toInt(), true),
                Slot("netflix", R4(1150, 410, 1880, 530), 0xFFBB9853.toInt(), true),
                Slot("shahid", R4(1150, 536, 1880, 656), 0xFFBC9C55.toInt(), true),
                Slot("apps", R4(1150, 664, 1880, 784), 0xFFC09F59.toInt(), true),
            )),
        Scene("tunnel", "نفق بلباو", R4(1700, 10, 1900, 104), 0xFFD0D2D4.toInt(), true,
            listOf(
                Slot("raja", R4(720, 320, 1260, 490), 0xFF363841.toInt(), false),
                Slot("youtube", R4(1300, 380, 1890, 550), 0xFF2D323F.toInt(), false),
                Slot("netflix", R4(720, 540, 1260, 690), 0xFF383A42.toInt(), false),
                Slot("shahid", R4(1300, 610, 1890, 780), 0xFF32353F.toInt(), false),
                Slot("apps", R4(720, 730, 1260, 890), 0xFF35373E.toInt(), false),
            )),
        Scene("locker", "غرفة الأبطال", R4(1720, 24, 1910, 100), 0xFFCCCCCD.toInt(), true,
            listOf(
                Slot("raja", R4(910, 300, 1270, 670), 0xFF9C7945.toInt(), false),
                Slot("youtube", R4(1280, 350, 1550, 620), 0xFF994B46.toInt(), false),
                Slot("netflix", R4(1570, 350, 1880, 620), 0xFF97564F.toInt(), false),
                Slot("shahid", R4(950, 670, 1300, 920), 0xFF72746B.toInt(), false),
                Slot("apps", R4(1330, 660, 1700, 920), 0xFF6B6562.toInt(), false),
            )),
        Scene("parade", "موكب الأبطال", R4(1716, 16, 1910, 104), 0xFFBBB8B3.toInt(), true,
            listOf(
                Slot("raja", R4(236, 480, 620, 760), 0xFFB3935F.toInt(), true),
                Slot("youtube", R4(600, 480, 830, 760), 0xFFCDBBA4.toInt(), true),
                Slot("netflix", R4(900, 480, 1110, 760), 0xFFCBBAA6.toInt(), true),
                Slot("shahid", R4(1180, 480, 1430, 760), 0xFFBBAD9B.toInt(), true),
                Slot("apps", R4(1480, 480, 1720, 760), 0xFFDAC6AD.toInt(), true),
            )),
        Scene("hada", "الهدا | التلفريك", R4(1724, 20, 1900, 100), 0xFFE0DCCA.toInt(), true,
            listOf(
                Slot("youtube", R4(170, 460, 540, 750), 0xFFD47A6C.toInt(), true),
                Slot("netflix", R4(590, 480, 980, 770), 0xFFD17846.toInt(), false),
                Slot("shahid", R4(1030, 510, 1360, 790), 0xFFBBBAA1.toInt(), true),
                Slot("raja", R4(1460, 510, 1750, 800), 0xFFE7CCAA.toInt(), true),
            )),
        Scene("t10", "تذكرة العرض", R4(1790, 40, 1912, 116), 0xFFBCBEC4.toInt(), false,
            listOf(
                Slot("youtube", R4(20, 710, 500, 980), 0xFF403C44.toInt(), false),
                Slot("netflix", R4(510, 710, 990, 980), 0xFF2E3142.toInt(), false),
                Slot("shahid", R4(1000, 710, 1470, 980), 0xFF2D3244.toInt(), false),
                Slot("raja", R4(1480, 710, 1900, 980), 0xFF303346.toInt(), false),
            )),
        Scene("t11", "غرفة التعليق", R4(1790, 40, 1912, 116), 0xFFC2C4C6.toInt(), true,
            listOf(
                Slot("youtube", R4(360, 620, 720, 890), 0xFFD8A263.toInt(), false),
                Slot("netflix", R4(740, 620, 1070, 890), 0xFFB85546.toInt(), false),
                Slot("shahid", R4(1090, 620, 1410, 890), 0xFF625E59.toInt(), false),
                Slot("raja", R4(1430, 620, 1780, 890), 0xFF5D5253.toInt(), false),
            )),
        Scene("t12", "دفتر الكشافين", R4(1790, 30, 1912, 110), 0xFFA4A3A3.toInt(), false,
            listOf(
                Slot("youtube", R4(240, 330, 700, 980), 0xFF565155.toInt(), false),
                Slot("netflix", R4(730, 330, 1090, 990), 0xFF59545A.toInt(), false),
                Slot("shahid", R4(1110, 330, 1380, 980), 0xFF5C5557.toInt(), false),
                Slot("raja", R4(1400, 300, 1860, 950), 0xFF4F494C.toInt(), false),
            )),
        Scene("t13", "جدارية سون", R4(1790, 40, 1912, 120), 0xFFD1D3D8.toInt(), true,
            listOf(
                Slot("youtube", R4(10, 640, 540, 1000), 0xFFCFF031.toInt(), true),
                Slot("netflix", R4(560, 660, 1040, 960), 0xFFD0D0DA.toInt(), true),
                Slot("shahid", R4(1060, 660, 1540, 960), 0xFFDDDDE5.toInt(), true),
                Slot("raja", R4(1560, 640, 1915, 1000), 0xFFDBDFC1.toInt(), true),
            )),
        Scene("t14", "دبابيس الجاكيت", R4(1790, 50, 1912, 120), 0xFFC6C8CF.toInt(), true,
            listOf(
                Slot("youtube", R4(310, 280, 760, 820), 0xFFC29765.toInt(), true),
                Slot("netflix", R4(730, 30, 1280, 500), 0xFFA5513F.toInt(), true),
                Slot("shahid", R4(740, 550, 1200, 1050), 0xFFA8BAB0.toInt(), true),
                Slot("raja", R4(1210, 300, 1680, 830), 0xFFC9C6AB.toInt(), true),
            )),
        Scene("t15", "قصاصات الجماهير", R4(1790, 40, 1912, 120), 0xFFD8D9DC.toInt(), false,
            listOf(
                Slot("youtube", R4(180, 160, 980, 520), 0xFF141611.toInt(), false),
                Slot("netflix", R4(990, 210, 1740, 520), 0xFF151A37.toInt(), false),
                Slot("shahid", R4(150, 530, 880, 900), 0xFF131834.toInt(), false),
                Slot("raja", R4(900, 560, 1780, 900), 0xFF131A30.toInt(), false),
            )),
        Scene("t16", "ركنية الملعب", R4(1790, 20, 1912, 100), 0xFFA2A4A4.toInt(), false,
            listOf(
                Slot("youtube", R4(910, 120, 1500, 240), 0xFFAEAFA7.toInt(), true),
                Slot("netflix", R4(960, 280, 1550, 420), 0xFFACADAB.toInt(), true),
                Slot("shahid", R4(1040, 460, 1560, 620), 0xFF96AEAA.toInt(), true),
                Slot("raja", R4(770, 660, 1830, 900), 0xFFC3B682.toInt(), true),
            )),
        Scene("t17", "ميداليات النهائي", R4(1790, 30, 1912, 100), 0xFFA1A2A3.toInt(), true,
            listOf(
                Slot("youtube", R4(210, 360, 790, 960), 0xFF927F6A.toInt(), true),
                Slot("netflix", R4(690, 180, 1090, 600), 0xFF817469.toInt(), true),
                Slot("shahid", R4(1020, 450, 1470, 940), 0xFF7B726E.toInt(), true),
                Slot("raja", R4(1410, 270, 1800, 660), 0xFF857C79.toInt(), true),
            )),
        Scene("t18", "مظلة المطر", R4(1790, 30, 1912, 100), 0xFFAFAEAF.toInt(), true,
            listOf(
                Slot("youtube", R4(150, 480, 460, 810), 0xFFBBAFAB.toInt(), true),
                Slot("netflix", R4(510, 650, 910, 860), 0xFF820E0D.toInt(), false),
                Slot("shahid", R4(1000, 660, 1380, 880), 0xFF9AADB0.toInt(), true),
                Slot("raja", R4(1440, 480, 1760, 820), 0xFF484444.toInt(), false),
            )),
        Scene("taif_rose", "الطائف | حصاد الورد", R4(1631, 132, 1870, 199), 0xFFF3F3F2.toInt(), true,
            listOf(
                Slot("youtube", R4(924, 207, 1385, 621), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1413, 207, 1762, 616), 0xFFF6F0E4.toInt(), true),
                Slot("raja", R4(823, 583, 1134, 872), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1162, 596, 1574, 872), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1589, 583, 1837, 872), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("taif_hada", "الطائف | تلفريك الهدا", R4(1679, 132, 1905, 194), 0xFFF4F5F8.toInt(), true,
            listOf(
                Slot("youtube", R4(1000, 300, 1302, 584), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1365, 300, 1666, 584), 0xFFF6F0E4.toInt(), true),
                Slot("raja", R4(925, 591, 1176, 848), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1189, 591, 1490, 848), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1503, 591, 1729, 848), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("taif_shubra", "الطائف | قصر شبرا", R4(1656, 133, 1882, 193), 0xFFFAF9F8.toInt(), true,
            listOf(
                Slot("youtube", R4(929, 233, 1330, 560), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1338, 233, 1752, 560), 0xFFF6F0E4.toInt(), true),
                Slot("raja", R4(929, 577, 1200, 861), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1205, 577, 1518, 861), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1531, 577, 1757, 861), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("taif_shafa", "الطائف | الشفا", R4(1654, 138, 1880, 198), 0xFFFAFAFA.toInt(), true,
            listOf(
                Slot("youtube", R4(887, 234, 1289, 560), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1302, 234, 1691, 560), 0xFFF6F0E4.toInt(), true),
                Slot("raja", R4(769, 565, 1101, 854), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1113, 565, 1490, 854), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1498, 565, 1804, 854), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("taif_okaz", "الطائف | سوق عكاظ", R4(1656, 127, 1882, 187), 0xFFF5F5F4.toInt(), true,
            listOf(
                Slot("youtube", R4(1016, 265, 1393, 578), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1393, 265, 1732, 578), 0xFFF6F0E4.toInt(), true),
                Slot("raja", R4(916, 591, 1205, 854), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1205, 591, 1556, 854), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1556, 591, 1769, 854), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("riyadh_mud", "الرياض | الطين النجدي", R4(1739, 140, 1885, 193), 0xFFEBEBEF.toInt(), true,
            listOf(
                Slot("raja", R4(552, 486, 845, 886), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(864, 500, 1120, 886), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1133, 500, 1373, 886), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1387, 513, 1632, 886), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1637, 526, 1885, 886), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("riyadh_glass", "الرياض | الزجاج", R4(1747, 140, 1893, 193), 0xFFF1F2F5.toInt(), true,
            listOf(
                Slot("raja", R4(547, 473, 840, 900), 0xFF281C12.toInt(), false),
                Slot("youtube", R4(861, 486, 1120, 900), 0xFF281C12.toInt(), false),
                Slot("netflix", R4(1139, 494, 1387, 900), 0xFF281C12.toInt(), false),
                Slot("shahid", R4(1400, 505, 1627, 886), 0xFF281C12.toInt(), false),
                Slot("apps", R4(1640, 513, 1867, 886), 0xFF281C12.toInt(), false),
            )),
        Scene("riyadh_wadi", "الرياض | وادي حنيفة", R4(1739, 149, 1885, 202), 0xFFF9F9FB.toInt(), true,
            listOf(
                Slot("raja", R4(499, 490, 819, 904), 0xFF281C12.toInt(), false),
                Slot("youtube", R4(832, 498, 1104, 904), 0xFF281C12.toInt(), false),
                Slot("netflix", R4(1112, 509, 1373, 904), 0xFF281C12.toInt(), false),
                Slot("shahid", R4(1381, 517, 1632, 904), 0xFF281C12.toInt(), false),
                Slot("apps", R4(1637, 525, 1885, 904), 0xFF281C12.toInt(), false),
            )),
        Scene("riyadh_gold", "الرياض | المصمك الذهبي", R4(1746, 148, 1893, 202), 0xFFF5F3F5.toInt(), true,
            listOf(
                Slot("raja", R4(516, 437, 829, 878), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(837, 445, 1110, 878), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1112, 450, 1385, 878), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1385, 450, 1653, 878), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1653, 450, 1915, 878), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("riyadh_metro", "الرياض | المترو", R4(1739, 152, 1885, 205), 0xFFF5F4F6.toInt(), true,
            listOf(
                Slot("raja", R4(525, 493, 853, 920), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(864, 501, 1144, 920), 0xFF281C12.toInt(), false),
                Slot("netflix", R4(1152, 512, 1413, 920), 0xFF281C12.toInt(), false),
                Slot("shahid", R4(1424, 520, 1680, 920), 0xFF281C12.toInt(), false),
                Slot("apps", R4(1685, 533, 1912, 920), 0xFF281C12.toInt(), false),
            )),
        Scene("sharq_ahsa", "الشرقية | الأحساء", R4(1739, 138, 1890, 194), 0xFFFEFEFE.toInt(), true,
            listOf(
                Slot("raja", R4(660, 244, 1038, 617), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1053, 244, 1456, 617), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1466, 244, 1852, 617), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(756, 635, 1411, 899), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1431, 635, 1751, 899), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("sharq_ithra", "الشرقية | إثراء", R4(1753, 137, 1905, 193), 0xFFF7F6F7.toInt(), true,
            listOf(
                Slot("raja", R4(669, 238, 1047, 609), 0xFF281C12.toInt(), false),
                Slot("youtube", R4(1065, 238, 1451, 609), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1471, 238, 1859, 609), 0xFF281C12.toInt(), false),
                Slot("shahid", R4(732, 634, 1413, 904), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1438, 634, 1829, 904), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("sharq_khobar", "الشرقية | الخبر", R4(1751, 141, 1902, 197), 0xFFF9F8F7.toInt(), true,
            listOf(
                Slot("raja", R4(743, 242, 1109, 615), 0xFF281C12.toInt(), false),
                Slot("youtube", R4(1109, 242, 1487, 615), 0xFF281C12.toInt(), false),
                Slot("netflix", R4(1499, 242, 1852, 615), 0xFF281C12.toInt(), false),
                Slot("shahid", R4(756, 627, 1411, 917), 0xFF281C12.toInt(), false),
                Slot("apps", R4(1431, 627, 1751, 917), 0xFF281C12.toInt(), false),
            )),
        Scene("sharq_qatif", "الشرقية | القطيف", R4(1766, 141, 1905, 197), 0xFFFBFBFB.toInt(), true,
            listOf(
                Slot("raja", R4(681, 242, 1060, 616), 0xFF281C12.toInt(), false),
                Slot("youtube", R4(1072, 242, 1451, 616), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1463, 242, 1849, 616), 0xFF281C12.toInt(), false),
                Slot("shahid", R4(764, 628, 1400, 923), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1420, 628, 1766, 923), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("sharq_qara", "الشرقية | جبل قارة", R4(1739, 143, 1895, 201), 0xFFFCFBFA.toInt(), true,
            listOf(
                Slot("raja", R4(693, 247, 1071, 630), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1078, 247, 1474, 630), 0xFF281C12.toInt(), false),
                Slot("netflix", R4(1482, 247, 1877, 630), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(751, 637, 1456, 919), 0xFF281C12.toInt(), false),
                Slot("apps", R4(1461, 637, 1814, 919), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("makkah_wood", "مكة | الرواشين", R4(1725, 146, 1862, 196), 0xFFEEEBE8.toInt(), true,
            listOf(
                Slot("raja", R4(1025, 246, 1412, 566), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1425, 246, 1812, 566), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(988, 584, 1275, 891), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1288, 584, 1575, 891), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1590, 584, 1850, 891), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("makkah_brass", "مكة | الفوانيس النحاسية", R4(1728, 147, 1880, 198), 0xFFF5F3F0.toInt(), true,
            listOf(
                Slot("raja", R4(1009, 193, 1400, 559), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1413, 193, 1842, 559), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(883, 571, 1219, 899), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1229, 571, 1557, 899), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1567, 571, 1905, 899), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("makkah_stone", "مكة | جبال الحجاز", R4(1725, 145, 1862, 195), 0xFFF8F6F2.toInt(), true,
            listOf(
                Slot("raja", R4(938, 215, 1400, 570), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1405, 215, 1862, 570), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(925, 578, 1262, 920), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1275, 578, 1600, 920), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1605, 578, 1895, 920), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("makkah_leather", "مكة | قوافل الجلد", R4(1741, 141, 1880, 192), 0xFFE9E2DB.toInt(), true,
            listOf(
                Slot("raja", R4(896, 224, 1388, 570), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1413, 224, 1867, 570), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(820, 585, 1173, 923), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1186, 585, 1539, 923), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1552, 585, 1892, 923), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("makkah_copper", "مكة | النحاس المخرّم", R4(1725, 136, 1862, 186), 0xFFFDFCFA.toInt(), true,
            listOf(
                Slot("raja", R4(975, 224, 1400, 554), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1412, 224, 1862, 554), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(938, 574, 1238, 916), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1250, 574, 1575, 916), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1580, 574, 1870, 916), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("madinah_wood", "المدينة | الخشب المنقوش", R4(1700, 181, 1900, 251), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(1106, 259, 1442, 569), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1455, 259, 1809, 569), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(1028, 582, 1308, 866), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1326, 582, 1623, 866), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1631, 582, 1868, 866), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("madinah_brass", "المدينة | النحاس", R4(1700, 181, 1900, 251), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(990, 259, 1364, 569), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1395, 259, 1778, 569), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(894, 582, 1209, 885), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1235, 582, 1571, 885), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1592, 582, 1881, 885), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("madinah_rock", "المدينة | جبل أحد", R4(1700, 177, 1900, 247), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(925, 204, 1351, 552), 0xFFF6F0E4.toInt(), true),
                Slot("youtube", R4(1377, 204, 1817, 552), 0xFFF6F0E4.toInt(), true),
                Slot("netflix", R4(835, 565, 1184, 888), 0xFFF6F0E4.toInt(), true),
                Slot("shahid", R4(1209, 565, 1558, 888), 0xFFF6F0E4.toInt(), true),
                Slot("apps", R4(1576, 565, 1881, 888), 0xFFF6F0E4.toInt(), true),
            )),
        Scene("madinah_palm", "المدينة | خوص النخيل", R4(1700, 177, 1900, 247), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(964, 216, 1351, 552), 0xFF281C12.toInt(), false),
                Slot("youtube", R4(1377, 216, 1778, 552), 0xFF281C12.toInt(), false),
                Slot("netflix", R4(951, 565, 1222, 888), 0xFF281C12.toInt(), false),
                Slot("shahid", R4(1235, 565, 1571, 888), 0xFF281C12.toInt(), false),
                Slot("apps", R4(1584, 565, 1855, 888), 0xFF281C12.toInt(), false),
            )),
        Scene("madinah_rail", "المدينة | سكة حديد الحجاز", R4(1700, 176, 1900, 246), 0xFFF5F0E6.toInt(), true,
            listOf(
                Slot("raja", R4(925, 195, 1313, 510), 0xFF281C12.toInt(), false),
                Slot("youtube", R4(1326, 195, 1920, 510), 0xFF281C12.toInt(), false),
                Slot("netflix", R4(757, 557, 1132, 911), 0xFF281C12.toInt(), false),
                Slot("shahid", R4(1145, 557, 1545, 911), 0xFF281C12.toInt(), false),
                Slot("apps", R4(1558, 557, 1907, 911), 0xFF281C12.toInt(), false),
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
            else -> null
        }
    }
}
