package com.raja.sadu

/** A rectangle in the design picture's own pixels (1920×1080). */
class R4(val l: Int, val t: Int, val r: Int, val b: Int) {
    val w get() = r - l
    val h get() = b - t
}

/**
 * One app place of a design. [f] is the place itself (the button, its edge lights up when chosen), [b] the area
 * where the app's symbol and name are drawn, [app] the app the approved design shows there. [ink] is the design's
 * own ink/thread/metal colour at that place; [tone] 1 = light cloth, 2 = dark cloth (for designs that alternate).
 */
class Slot(val app: String, val f: R4, val b: R4, val ink: Int, val tone: Int, val darkBg: Boolean)

/**
 * A design (approved pair: the original is the reference, the emptied picture is the background). The app
 * symbols are cut from the original, so each app keeps the design's own material: ink on newsprint, embroidery on
 * the scarf, engraving on metal. Other apps show their real icon on a local plate.
 */
class Scene(val key: String, val name: String, val nav: String, val clock: R4, val clockInk: Int, val slots: List<Slot>) {
    val kind: Int get() = 0
    val allSlot: Int get() = slots.indexOfFirst { it.app == "apps" }
    fun image(c: android.content.Context): Int = c.resources.getIdentifier("scene_$key", "drawable", c.packageName)
    fun thumb(c: android.content.Context): Int = c.resources.getIdentifier("scene_${key}_t", "drawable", c.packageName)

    /** The design's own symbol for an app, fitted to the cloth/paper tone of the place it is shown in. */
    fun glyph(c: android.content.Context, app: String, at: Slot): Int {
        val src = slots.firstOrNull { it.app == app } ?: return 0
        val inv = at.tone != 0 && src.tone != 0 && at.tone != src.tone
        val n = "g_${key}_$app" + if (inv) "_inv" else ""
        return c.resources.getIdentifier(n, "drawable", c.packageName).takeIf { it != 0 }
            ?: c.resources.getIdentifier("g_${key}_$app", "drawable", c.packageName)
    }
}

object Scenes {
    const val DEFAULT = "scarf"

    val list = listOf(
        Scene("scarf", "مدرج بلباو", "row", R4(1650, 50, 1890, 154), 0xFFDCDEE0.toInt(),
            listOf(
                Slot("raja", R4(190, 710, 530, 1020), R4(190, 710, 530, 1020), 0xFFC5A468.toInt(), 2, true),
                Slot("youtube", R4(540, 710, 820, 1020), R4(580, 767, 790, 961), 0xFF373742.toInt(), 1, false),
                Slot("netflix", R4(870, 710, 1110, 1020), R4(905, 756, 1093, 961), 0xFFCDC7C6.toInt(), 2, true),
                Slot("shahid", R4(1160, 710, 1450, 1020), R4(1189, 793, 1426, 1012), 0xFF474752.toInt(), 1, false),
                Slot("apps", R4(1470, 710, 1750, 1020), R4(1501, 766, 1729, 960), 0xFFCECED2.toInt(), 2, true),
            )),
        Scene("newspaper", "جريدة الأبطال", "grid", R4(1740, 0, 1910, 70), 0xFFDBD6C7.toInt(),
            listOf(
                Slot("raja", R4(16, 90, 464, 420), R4(56, 112, 457, 419), 0xFFC2B8A5.toInt(), 0, true),
                Slot("youtube", R4(16, 430, 464, 680), R4(63, 439, 437, 667), 0xFFD9D3C5.toInt(), 0, true),
                Slot("netflix", R4(16, 690, 464, 940), R4(75, 693, 436, 920), 0xFFCDC5B6.toInt(), 0, true),
                Slot("shahid", R4(480, 820, 1200, 1000), R4(501, 835, 1167, 989), 0xFFBFBAB3.toInt(), 0, true),
                Slot("apps", R4(1210, 836, 1890, 1000), R4(1285, 854, 1827, 995), 0xFFD2CBBE.toInt(), 0, true),
            )),
        Scene("evening", "جريدة الأبطال | طبعة المساء", "row", R4(1674, 16, 1904, 156), 0xFFD3C7BB.toInt(),
            listOf(
                Slot("raja", R4(40, 816, 380, 1070), R4(67, 829, 351, 1042), 0xFF31323F.toInt(), 0, false),
                Slot("youtube", R4(390, 816, 820, 1070), R4(416, 856, 793, 1070), 0xFF463D3B.toInt(), 0, false),
                Slot("netflix", R4(850, 816, 1110, 1070), R4(867, 833, 1090, 1040), 0xFF2C2C36.toInt(), 0, false),
                Slot("shahid", R4(1170, 816, 1540, 1070), R4(1208, 862, 1511, 1035), 0xFF1B1F32.toInt(), 0, false),
                Slot("apps", R4(1580, 816, 1890, 1070), R4(1601, 840, 1864, 1048), 0xFF2D2D35.toInt(), 0, false),
            )),
        Scene("archive", "أرشيف التتويج", "col", R4(1600, 4, 1910, 140), 0xFF2B2D3A.toInt(),
            listOf(
                Slot("raja", R4(1385, 185, 1905, 370), R4(1406, 191, 1882, 359), 0xFF2E303B.toInt(), 0, false),
                Slot("youtube", R4(1385, 395, 1905, 545), R4(1422, 408, 1884, 536), 0xFF313441.toInt(), 0, false),
                Slot("netflix", R4(1385, 560, 1905, 710), R4(1422, 565, 1877, 710), 0xFF2B2E3D.toInt(), 0, false),
                Slot("shahid", R4(1385, 730, 1905, 880), R4(1422, 749, 1876, 879), 0xFF323543.toInt(), 0, false),
                Slot("apps", R4(1385, 895, 1905, 1050), R4(1441, 915, 1894, 1040), 0xFF2E3140.toInt(), 0, false),
            )),
        Scene("morning", "صباح المجد", "col", R4(1600, 0, 1910, 176), 0xFF1E232B.toInt(),
            listOf(
                Slot("raja", R4(0, 224, 590, 400), R4(29, 242, 563, 400), 0xFF212529.toInt(), 0, false),
                Slot("youtube", R4(0, 410, 590, 570), R4(49, 425, 543, 570), 0xFF1C222D.toInt(), 0, false),
                Slot("netflix", R4(0, 584, 590, 740), R4(54, 597, 528, 734), 0xFF1B222C.toInt(), 0, false),
                Slot("shahid", R4(0, 756, 590, 910), R4(50, 765, 546, 906), 0xFF19202A.toInt(), 0, false),
                Slot("apps", R4(0, 920, 590, 1070), R4(53, 928, 559, 1058), 0xFF1C222A.toInt(), 0, false),
            )),
        Scene("film", "عدسة بلباو", "grid", R4(1656, 10, 1910, 130), 0xFF242834.toInt(),
            listOf(
                Slot("raja", R4(370, 450, 800, 790), R4(408, 480, 762, 758), 0xFF4C4632.toInt(), 0, false),
                Slot("youtube", R4(810, 450, 1210, 790), R4(878, 496, 1149, 711), 0xFF292F3C.toInt(), 0, false),
                Slot("netflix", R4(1230, 450, 1630, 790), R4(1309, 486, 1564, 713), 0xFF272C38.toInt(), 0, false),
                Slot("shahid", R4(530, 780, 1000, 1070), R4(631, 820, 898, 1026), 0xFF2A2D39.toInt(), 0, false),
                Slot("apps", R4(1030, 780, 1520, 1070), R4(1110, 820, 1447, 1036), 0xFF2D3039.toInt(), 0, false),
            )),
        Scene("tactics", "ورقة المباراة", "grid", R4(1560, 0, 1910, 144), 0xFF272E38.toInt(),
            listOf(
                Slot("raja", R4(610, 470, 900, 740), R4(626, 470, 871, 727), 0xFF554C32.toInt(), 0, false),
                Slot("youtube", R4(1120, 480, 1380, 740), R4(1157, 514, 1340, 694), 0xFF353840.toInt(), 0, false),
                Slot("netflix", R4(880, 680, 1140, 930), R4(937, 698, 1076, 876), 0xFF2A303B.toInt(), 0, false),
                Slot("shahid", R4(620, 840, 870, 1080), R4(673, 874, 827, 1029), 0xFF31353E.toInt(), 0, false),
                Slot("apps", R4(1130, 840, 1380, 1080), R4(1167, 864, 1355, 1036), 0xFF393B3F.toInt(), 0, false),
            )),
        Scene("tickets", "ليلة التتويج", "rtl", R4(1460, 16, 1896, 110), 0xFFBDBCBC.toInt(),
            listOf(
                Slot("raja", R4(1500, 830, 1900, 1040), R4(1500, 830, 1900, 1040), 0xFF827464.toInt(), 0, false),
                Slot("youtube", R4(1140, 830, 1490, 1040), R4(1151, 854, 1490, 1033), 0xFF6A676C.toInt(), 0, false),
                Slot("netflix", R4(780, 830, 1130, 1040), R4(797, 864, 1110, 1032), 0xFF747173.toInt(), 0, false),
                Slot("shahid", R4(410, 830, 770, 1040), R4(431, 855, 770, 1039), 0xFF747072.toInt(), 0, false),
                Slot("apps", R4(40, 830, 390, 1040), R4(40, 859, 388, 1039), 0xFF6C6A6E.toInt(), 0, false),
            )),
        Scene("trophy", "خزانة الكأس", "grid", R4(1740, 16, 1910, 96), 0xFFCFCFCF.toInt(),
            listOf(
                Slot("raja", R4(610, 320, 1030, 640), R4(651, 347, 1008, 621), 0xFF5B5146.toInt(), 0, false),
                Slot("youtube", R4(1040, 320, 1450, 640), R4(1147, 387, 1336, 575), 0xFF4A4848.toInt(), 0, false),
                Slot("netflix", R4(1460, 320, 1840, 640), R4(1562, 381, 1766, 576), 0xFF373435.toInt(), 0, false),
                Slot("shahid", R4(870, 630, 1200, 900), R4(893, 659, 1173, 851), 0xFF423F3E.toInt(), 0, false),
                Slot("apps", R4(1270, 630, 1600, 900), R4(1357, 676, 1587, 856), 0xFF444041.toInt(), 0, false),
            )),
        Scene("scoreboard", "صافرة النهاية", "col", R4(1656, 10, 1850, 96), 0xFFD2C4A5.toInt(),
            listOf(
                Slot("raja", R4(1150, 160, 1880, 270), R4(1150, 160, 1880, 270), 0xFFBB934D.toInt(), 0, true),
                Slot("youtube", R4(1150, 280, 1880, 400), R4(1150, 280, 1695, 400), 0xFFBA9653.toInt(), 0, true),
                Slot("netflix", R4(1150, 410, 1880, 530), R4(1216, 410, 1639, 530), 0xFFBB9853.toInt(), 0, true),
                Slot("shahid", R4(1150, 536, 1880, 656), R4(1209, 538, 1631, 656), 0xFFBC9C55.toInt(), 0, true),
                Slot("apps", R4(1150, 664, 1880, 784), R4(1228, 664, 1721, 775), 0xFFC09F59.toInt(), 0, true),
            )),
        Scene("tunnel", "نفق بلباو", "grid", R4(1700, 10, 1900, 104), 0xFFD0D2D4.toInt(),
            listOf(
                Slot("raja", R4(720, 320, 1260, 490), R4(724, 328, 1175, 483), 0xFF363841.toInt(), 0, false),
                Slot("youtube", R4(1300, 380, 1890, 550), R4(1338, 403, 1798, 537), 0xFF2D323F.toInt(), 0, false),
                Slot("netflix", R4(720, 540, 1260, 690), R4(773, 540, 1157, 664), 0xFF383A42.toInt(), 0, false),
                Slot("shahid", R4(1300, 610, 1890, 780), R4(1322, 614, 1841, 763), 0xFF32353F.toInt(), 0, false),
                Slot("apps", R4(720, 730, 1260, 890), R4(725, 730, 1185, 874), 0xFF35373E.toInt(), 0, false),
            )),
        Scene("locker", "غرفة الأبطال", "grid", R4(1720, 24, 1910, 100), 0xFFCCCCCD.toInt(),
            listOf(
                Slot("raja", R4(910, 300, 1270, 670), R4(919, 314, 1266, 655), 0xFF9C7945.toInt(), 0, false),
                Slot("youtube", R4(1280, 350, 1550, 620), R4(1313, 383, 1512, 585), 0xFF994B46.toInt(), 0, false),
                Slot("netflix", R4(1570, 350, 1880, 620), R4(1636, 350, 1824, 589), 0xFF97564F.toInt(), 0, false),
                Slot("shahid", R4(950, 670, 1300, 920), R4(991, 732, 1271, 832), 0xFF72746B.toInt(), 0, false),
                Slot("apps", R4(1330, 660, 1700, 920), R4(1387, 687, 1650, 896), 0xFF6B6562.toInt(), 0, false),
            )),
        Scene("parade", "موكب الأبطال", "row", R4(1716, 16, 1910, 104), 0xFFBBB8B3.toInt(),
            listOf(
                Slot("raja", R4(236, 480, 620, 760), R4(248, 485, 577, 751), 0xFFB3935F.toInt(), 0, true),
                Slot("youtube", R4(600, 480, 830, 760), R4(626, 530, 810, 739), 0xFFCDBBA4.toInt(), 0, true),
                Slot("netflix", R4(900, 480, 1110, 760), R4(901, 527, 1107, 739), 0xFFCBBAA6.toInt(), 0, true),
                Slot("shahid", R4(1180, 480, 1430, 760), R4(1203, 535, 1404, 736), 0xFFBBAD9B.toInt(), 0, true),
                Slot("apps", R4(1480, 480, 1720, 760), R4(1503, 533, 1710, 740), 0xFFDAC6AD.toInt(), 0, true),
            )),
        Scene("hada", "الهدا | التلفريك", "row", R4(1724, 20, 1900, 100), 0xFFE0DCCA.toInt(),
            listOf(
                Slot("youtube", R4(170, 460, 540, 750), R4(232, 592, 540, 670), 0xFFD47A6C.toInt(), 0, true),
                Slot("netflix", R4(590, 480, 980, 770), R4(596, 480, 966, 764), 0xFFD17846.toInt(), 0, false),
                Slot("shahid", R4(1030, 510, 1360, 790), R4(1108, 613, 1319, 785), 0xFFBBBAA1.toInt(), 0, true),
                Slot("raja", R4(1460, 510, 1750, 800), R4(1554, 612, 1727, 746), 0xFFE7CCAA.toInt(), 0, true),
            )),
        Scene("t10", "تذكرة العرض", "row", R4(1790, 40, 1912, 116), 0xFFBCBEC4.toInt(),
            listOf(
                Slot("youtube", R4(20, 710, 500, 980), R4(68, 727, 488, 955), 0xFF403C44.toInt(), 0, false),
                Slot("netflix", R4(510, 710, 990, 980), R4(600, 728, 917, 894), 0xFF2E3142.toInt(), 0, false),
                Slot("shahid", R4(1000, 710, 1470, 980), R4(1108, 710, 1350, 910), 0xFF2D3244.toInt(), 0, false),
                Slot("raja", R4(1480, 710, 1900, 980), R4(1573, 736, 1807, 935), 0xFF303346.toInt(), 0, false),
            )),
        Scene("t11", "غرفة التعليق", "row", R4(1790, 40, 1912, 116), 0xFFC2C4C6.toInt(),
            listOf(
                Slot("youtube", R4(360, 620, 720, 890), R4(360, 620, 720, 890), 0xFFD8A263.toInt(), 0, false),
                Slot("netflix", R4(740, 620, 1070, 890), R4(740, 620, 1038, 870), 0xFFB85546.toInt(), 0, false),
                Slot("shahid", R4(1090, 620, 1410, 890), R4(1090, 625, 1392, 856), 0xFF625E59.toInt(), 0, false),
                Slot("raja", R4(1430, 620, 1780, 890), R4(1430, 628, 1771, 873), 0xFF5D5253.toInt(), 0, false),
            )),
        Scene("t12", "دفتر الكشافين", "row", R4(1790, 30, 1912, 110), 0xFFA4A3A3.toInt(),
            listOf(
                Slot("youtube", R4(240, 330, 700, 980), R4(263, 362, 677, 948), 0xFF565155.toInt(), 0, false),
                Slot("netflix", R4(730, 330, 1090, 990), R4(748, 363, 1072, 957), 0xFF59545A.toInt(), 0, false),
                Slot("shahid", R4(1110, 330, 1380, 980), R4(1123, 362, 1367, 948), 0xFF5C5557.toInt(), 0, false),
                Slot("raja", R4(1400, 300, 1860, 950), R4(1423, 332, 1837, 918), 0xFF4F494C.toInt(), 0, false),
            )),
        Scene("t13", "جدارية سون", "row", R4(1790, 40, 1912, 120), 0xFFD1D3D8.toInt(),
            listOf(
                Slot("youtube", R4(10, 640, 540, 1000), R4(36, 658, 514, 982), 0xFFCFF031.toInt(), 0, true),
                Slot("netflix", R4(560, 660, 1040, 960), R4(584, 675, 1016, 945), 0xFFD0D0DA.toInt(), 0, true),
                Slot("shahid", R4(1060, 660, 1540, 960), R4(1084, 675, 1516, 945), 0xFFDDDDE5.toInt(), 0, true),
                Slot("raja", R4(1560, 640, 1915, 1000), R4(1577, 658, 1898, 982), 0xFFDBDFC1.toInt(), 0, true),
            )),
        Scene("t14", "دبابيس الجاكيت", "grid", R4(1790, 50, 1912, 120), 0xFFC6C8CF.toInt(),
            listOf(
                Slot("youtube", R4(310, 280, 760, 820), R4(332, 307, 738, 793), 0xFFC29765.toInt(), 0, true),
                Slot("netflix", R4(730, 30, 1280, 500), R4(757, 53, 1253, 477), 0xFFA5513F.toInt(), 0, true),
                Slot("shahid", R4(740, 550, 1200, 1050), R4(763, 575, 1177, 1025), 0xFFA8BAB0.toInt(), 0, true),
                Slot("raja", R4(1210, 300, 1680, 830), R4(1233, 326, 1657, 804), 0xFFC9C6AB.toInt(), 0, true),
            )),
        Scene("t15", "قصاصات الجماهير", "grid", R4(1790, 40, 1912, 120), 0xFFD8D9DC.toInt(),
            listOf(
                Slot("youtube", R4(180, 160, 980, 520), R4(220, 178, 940, 502), 0xFF141611.toInt(), 0, false),
                Slot("netflix", R4(990, 210, 1740, 520), R4(1027, 225, 1703, 505), 0xFF151A37.toInt(), 0, false),
                Slot("shahid", R4(150, 530, 880, 900), R4(186, 548, 844, 882), 0xFF131834.toInt(), 0, false),
                Slot("raja", R4(900, 560, 1780, 900), R4(944, 577, 1736, 883), 0xFF131A30.toInt(), 0, false),
            )),
        Scene("t16", "ركنية الملعب", "grid", R4(1790, 20, 1912, 100), 0xFFA2A4A4.toInt(),
            listOf(
                Slot("youtube", R4(910, 120, 1500, 240), R4(922, 134, 1485, 230), 0xFFAEAFA7.toInt(), 0, true),
                Slot("netflix", R4(960, 280, 1550, 420), R4(981, 293, 1530, 410), 0xFFACADAB.toInt(), 0, true),
                Slot("shahid", R4(1040, 460, 1560, 620), R4(1063, 463, 1552, 620), 0xFF96AEAA.toInt(), 0, true),
                Slot("raja", R4(770, 660, 1830, 900), R4(771, 660, 1794, 900), 0xFFC3B682.toInt(), 0, true),
            )),
        Scene("t17", "ميداليات النهائي", "grid", R4(1790, 30, 1912, 100), 0xFFA1A2A3.toInt(),
            listOf(
                Slot("youtube", R4(210, 360, 790, 960), R4(210, 360, 790, 960), 0xFF927F6A.toInt(), 0, true),
                Slot("netflix", R4(690, 180, 1090, 600), R4(690, 180, 1090, 600), 0xFF817469.toInt(), 0, true),
                Slot("shahid", R4(1020, 450, 1470, 940), R4(1020, 450, 1470, 931), 0xFF7B726E.toInt(), 0, true),
                Slot("raja", R4(1410, 270, 1800, 660), R4(1410, 277, 1781, 660), 0xFF857C79.toInt(), 0, false),
            )),
        Scene("t18", "مظلة المطر", "grid", R4(1790, 30, 1912, 100), 0xFFAFAEAF.toInt(),
            listOf(
                Slot("youtube", R4(150, 480, 460, 810), R4(176, 503, 443, 792), 0xFFBBAFAB.toInt(), 2, true),
                Slot("netflix", R4(510, 650, 910, 860), R4(534, 670, 894, 843), 0xFF820E0D.toInt(), 1, false),
                Slot("shahid", R4(1000, 660, 1380, 880), R4(1015, 662, 1379, 863), 0xFF9AADB0.toInt(), 2, true),
                Slot("raja", R4(1440, 480, 1760, 820), R4(1440, 480, 1760, 820), 0xFF484444.toInt(), 1, false),
            )),
    )

    fun of(key: String): Scene? = list.firstOrNull { it.key == key }

    /** Which of the design's symbols belongs to an installed app (by package name). */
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
