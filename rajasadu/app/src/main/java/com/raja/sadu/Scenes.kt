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
            val faith: FaithSpot? = null, val dates: Boolean = false, val free: Boolean = false) {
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
            faith = FaithSpot(R4(1060, 232, 1860, 480), R4(240, 200, 1020, 470), R4(150, 640, 1860, 744), darkText = true),
            dates = true),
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
        Scene("scarf", "مدرج بلباو", R4(1650, 50, 1890, 154), 0xFFDCDEE0.toInt(), true,
            listOf(
                Slot("raja", R4(162, 685, 557, 1044), 0xFFC5A468.toInt(), true, 2),
                Slot("youtube", R4(563, 751, 806, 976), 0xFF373742.toInt(), false, 1),
                Slot("netflix", R4(889, 739, 1108, 977), 0xFFCDC7C6.toInt(), true, 2),
                Slot("shahid", R4(1170, 775, 1444, 1029), 0xFF474752.toInt(), false, 1),
                Slot("apps", R4(1482, 750, 1747, 975), 0xFFCECED2.toInt(), true, 2),
            )),
        Scene("newspaper", "جريدة الأبطال", R4(1740, 0, 1910, 70), 0xFFDBD6C7.toInt(), false,
            listOf(
                Slot("raja", R4(23, 87, 489, 443), 0xFFC2B8A5.toInt(), true, 0),
                Slot("youtube", R4(33, 420, 466, 685), 0xFFD9D3C5.toInt(), true, 0),
                Slot("netflix", R4(46, 674, 464, 938), 0xFFCDC5B6.toInt(), true, 0),
                Slot("shahid", R4(447, 822, 1220, 1001), 0xFFBFBAB3.toInt(), true, 0),
                Slot("apps", R4(1241, 842, 1870, 1006), 0xFFD2CBBE.toInt(), true, 0),
            )),
        Scene("evening", "جريدة الأبطال | طبعة المساء", R4(1674, 16, 1904, 156), 0xFFD3C7BB.toInt(), false,
            listOf(
                Slot("raja", R4(44, 811, 373, 1059), 0xFF31323F.toInt(), false, 0),
                Slot("youtube", R4(385, 838, 823, 1076), 0xFF463D3B.toInt(), false, 0),
                Slot("netflix", R4(849, 816, 1107, 1056), 0xFF2C2C36.toInt(), false, 0),
                Slot("shahid", R4(1183, 848, 1535, 1048), 0xFF1B1F32.toInt(), false, 0),
                Slot("apps", R4(1579, 823, 1885, 1064), 0xFF2D2D35.toInt(), false, 0),
            )),
        Scene("archive", "أرشيف التتويج", R4(1600, 4, 1910, 140), 0xFF2B2D3A.toInt(), false,
            listOf(
                Slot("raja", R4(1367, 177, 1916, 372), 0xFF2E303B.toInt(), false, 0),
                Slot("youtube", R4(1385, 397, 1916, 546), 0xFF313441.toInt(), false, 0),
                Slot("netflix", R4(1385, 553, 1913, 721), 0xFF2B2E3D.toInt(), false, 0),
                Slot("shahid", R4(1385, 738, 1912, 889), 0xFF323543.toInt(), false, 0),
                Slot("apps", R4(1404, 905, 1916, 1050), 0xFF2E3140.toInt(), false, 0),
            )),
        Scene("morning", "صباح المجد", R4(1600, 0, 1910, 176), 0xFF1E232B.toInt(), false,
            listOf(
                Slot("raja", R4(4, 229, 605, 412), 0xFF212529.toInt(), false, 0),
                Slot("youtube", R4(9, 413, 582, 581), 0xFF1C222D.toInt(), false, 0),
                Slot("netflix", R4(16, 586, 565, 744), 0xFF1B222C.toInt(), false, 0),
                Slot("shahid", R4(10, 753, 585, 917), 0xFF19202A.toInt(), false, 0),
                Slot("apps", R4(12, 917, 599, 1068), 0xFF1C222A.toInt(), false, 0),
            )),
        Scene("film", "عدسة بلباو", R4(1656, 10, 1910, 130), 0xFF242834.toInt(), false,
            listOf(
                Slot("raja", R4(379, 457, 790, 780), 0xFF4C4632.toInt(), false, 0),
                Slot("youtube", R4(856, 478, 1170, 728), 0xFF292F3C.toInt(), false, 0),
                Slot("netflix", R4(1288, 467, 1584, 731), 0xFF272C38.toInt(), false, 0),
                Slot("shahid", R4(609, 803, 919, 1042), 0xFF2A2D39.toInt(), false, 0),
                Slot("apps", R4(1083, 802, 1473, 1053), 0xFF2D3039.toInt(), false, 0),
            )),
        Scene("tactics", "ورقة المباراة", R4(1560, 0, 1910, 144), 0xFF272E38.toInt(), false,
            listOf(
                Slot("raja", R4(606, 449, 890, 747), 0xFF554C32.toInt(), false, 0),
                Slot("youtube", R4(1142, 499, 1354, 708), 0xFF353840.toInt(), false, 0),
                Slot("netflix", R4(925, 683, 1087, 890), 0xFF2A303B.toInt(), false, 0),
                Slot("shahid", R4(660, 861, 839, 1041), 0xFF31353E.toInt(), false, 0),
                Slot("apps", R4(1151, 850, 1370, 1049), 0xFF393B3F.toInt(), false, 0),
            )),
        Scene("tickets", "ليلة التتويج", R4(1460, 16, 1896, 110), 0xFFBDBCBC.toInt(), false,
            listOf(
                Slot("raja", R4(1468, 813, 1916, 1056), 0xFF827464.toInt(), false, 0),
                Slot("youtube", R4(1123, 839, 1517, 1047), 0xFF6A676C.toInt(), false, 0),
                Slot("netflix", R4(771, 850, 1135, 1045), 0xFF747173.toInt(), false, 0),
                Slot("shahid", R4(403, 840, 797, 1053), 0xFF747072.toInt(), false, 0),
                Slot("apps", R4(12, 844, 415, 1053), 0xFF6C6A6E.toInt(), false, 0),
            )),
        Scene("trophy", "خزانة الكأس", R4(1740, 16, 1910, 96), 0xFFCFCFCF.toInt(), true,
            listOf(
                Slot("raja", R4(622, 325, 1036, 642), 0xFF5B5146.toInt(), false, 0),
                Slot("youtube", R4(1131, 371, 1351, 590), 0xFF4A4848.toInt(), false, 0),
                Slot("netflix", R4(1545, 365, 1782, 591), 0xFF373435.toInt(), false, 0),
                Slot("shahid", R4(870, 643, 1195, 866), 0xFF423F3E.toInt(), false, 0),
                Slot("apps", R4(1338, 661, 1605, 870), 0xFF444041.toInt(), false, 0),
            )),
        Scene("scoreboard", "صافرة النهاية", R4(1656, 10, 1850, 96), 0xFFD2C4A5.toInt(), false,
            listOf(
                Slot("raja", R4(1091, 151, 1916, 278), 0xFFBB934D.toInt(), true, 0),
                Slot("youtube", R4(1106, 270, 1738, 409), 0xFFBA9653.toInt(), true, 0),
                Slot("netflix", R4(1182, 400, 1672, 539), 0xFFBB9853.toInt(), true, 0),
                Slot("shahid", R4(1175, 528, 1664, 665), 0xFFBC9C55.toInt(), true, 0),
                Slot("apps", R4(1188, 655, 1760, 783), 0xFFC09F59.toInt(), true, 0),
            )),
        Scene("tunnel", "نفق بلباو", R4(1700, 10, 1900, 104), 0xFFD0D2D4.toInt(), true,
            listOf(
                Slot("raja", R4(687, 315, 1211, 495), 0xFF363841.toInt(), false, 0),
                Slot("youtube", R4(1301, 392, 1834, 547), 0xFF2D323F.toInt(), false, 0),
                Slot("netflix", R4(742, 530, 1187, 673), 0xFF383A42.toInt(), false, 0),
                Slot("shahid", R4(1280, 602, 1882, 774), 0xFF32353F.toInt(), false, 0),
                Slot("apps", R4(688, 718, 1221, 885), 0xFF35373E.toInt(), false, 0),
            )),
        Scene("locker", "غرفة الأبطال", R4(1720, 24, 1910, 100), 0xFFCCCCCD.toInt(), true,
            listOf(
                Slot("raja", R4(891, 286, 1293, 682), 0xFF9C7945.toInt(), false, 0),
                Slot("youtube", R4(1297, 366, 1527, 601), 0xFF994B46.toInt(), false, 0),
                Slot("netflix", R4(1620, 330, 1839, 608), 0xFF97564F.toInt(), false, 0),
                Slot("shahid", R4(968, 724, 1293, 840), 0xFF72746B.toInt(), false, 0),
                Slot("apps", R4(1365, 670, 1671, 912), 0xFF6B6562.toInt(), false, 0),
            )),
        Scene("parade", "موكب الأبطال", R4(1716, 16, 1910, 104), 0xFFBBB8B3.toInt(), true,
            listOf(
                Slot("raja", R4(221, 463, 603, 772), 0xFFB3935F.toInt(), true, 0),
                Slot("youtube", R4(611, 513, 824, 755), 0xFFCDBBA4.toInt(), true, 0),
                Slot("netflix", R4(884, 510, 1123, 755), 0xFFCBBAA6.toInt(), true, 0),
                Slot("shahid", R4(1186, 518, 1420, 752), 0xFFBBAD9B.toInt(), true, 0),
                Slot("apps", R4(1486, 516, 1726, 756), 0xFFDAC6AD.toInt(), true, 0),
            )),
        Scene("hada", "الهدا | التلفريك", R4(1724, 20, 1900, 100), 0xFFE0DCCA.toInt(), true,
            listOf(
                Slot("youtube", R4(207, 585, 564, 676), 0xFFD47A6C.toInt(), true, 0),
                Slot("netflix", R4(566, 457, 995, 786), 0xFFD17846.toInt(), false, 0),
                Slot("shahid", R4(1091, 599, 1335, 798), 0xFFBBBAA1.toInt(), true, 0),
                Slot("raja", R4(1540, 601, 1740, 756), 0xFFE7CCAA.toInt(), true, 0),
            )),
        Scene("t10", "تذكرة العرض", R4(1790, 40, 1912, 116), 0xFFBCBEC4.toInt(), false,
            listOf(
                Slot("youtube", R4(34, 708, 521, 973), 0xFF403C44.toInt(), false, 0),
                Slot("netflix", R4(574, 714, 942, 907), 0xFF2E3142.toInt(), false, 0),
                Slot("shahid", R4(1088, 694, 1369, 926), 0xFF2D3244.toInt(), false, 0),
                Slot("raja", R4(1554, 720, 1825, 950), 0xFF303346.toInt(), false, 0),
            )),
        Scene("t11", "غرفة التعليق", R4(1790, 40, 1912, 116), 0xFFC2C4C6.toInt(), true,
            listOf(
                Slot("youtube", R4(331, 598, 748, 911), 0xFFD8A263.toInt(), false, 0),
                Slot("netflix", R4(716, 600, 1061, 890), 0xFFB85546.toInt(), false, 0),
                Slot("shahid", R4(1065, 606, 1416, 874), 0xFF625E59.toInt(), false, 0),
                Slot("raja", R4(1402, 608, 1798, 892), 0xFF5D5253.toInt(), false, 0),
            )),
        Scene("t12", "دفتر الكشافين", R4(1790, 30, 1912, 110), 0xFFA4A3A3.toInt(), false,
            listOf(
                Slot("youtube", R4(229, 315, 710, 994), 0xFF565155.toInt(), false, 0),
                Slot("netflix", R4(722, 315, 1097, 1004), 0xFF59545A.toInt(), false, 0),
                Slot("shahid", R4(1103, 315, 1386, 994), 0xFF5C5557.toInt(), false, 0),
                Slot("raja", R4(1389, 285, 1870, 964), 0xFF4F494C.toInt(), false, 0),
            )),
        Scene("t13", "جدارية سون", R4(1790, 40, 1912, 120), 0xFFD1D3D8.toInt(), true,
            listOf(
                Slot("youtube", R4(4, 632, 552, 1007), 0xFFCFF031.toInt(), true, 0),
                Slot("netflix", R4(549, 653, 1050, 966), 0xFFD0D0DA.toInt(), true, 0),
                Slot("shahid", R4(1049, 653, 1550, 966), 0xFFDDDDE5.toInt(), true, 0),
                Slot("raja", R4(1551, 632, 1916, 1007), 0xFFDBDFC1.toInt(), true, 0),
            )),
        Scene("t14", "دبابيس الجاكيت", R4(1790, 50, 1912, 120), 0xFFC6C8CF.toInt(), true,
            listOf(
                Slot("youtube", R4(299, 268, 770, 831), 0xFFC29765.toInt(), true, 0),
                Slot("netflix", R4(717, 19, 1292, 510), 0xFFA5513F.toInt(), true, 0),
                Slot("shahid", R4(729, 539, 1210, 1061), 0xFFA8BAB0.toInt(), true, 0),
                Slot("raja", R4(1199, 287, 1690, 842), 0xFFC9C6AB.toInt(), true, 0),
            )),
        Scene("t15", "قصاصات الجماهير", R4(1790, 40, 1912, 120), 0xFFD8D9DC.toInt(), false,
            listOf(
                Slot("youtube", R4(162, 152, 997, 527), 0xFF141611.toInt(), false, 0),
                Slot("netflix", R4(972, 202, 1757, 527), 0xFF151A37.toInt(), false, 0),
                Slot("shahid", R4(133, 521, 896, 908), 0xFF131834.toInt(), false, 0),
                Slot("raja", R4(880, 552, 1799, 907), 0xFF131A30.toInt(), false, 0),
            )),
        Scene("t16", "ركنية الملعب", R4(1790, 20, 1912, 100), 0xFFA2A4A4.toInt(), false,
            listOf(
                Slot("youtube", R4(876, 126, 1530, 237), 0xFFAEAFA7.toInt(), true, 0),
                Slot("netflix", R4(937, 283, 1573, 419), 0xFFACADAB.toInt(), true, 0),
                Slot("shahid", R4(1023, 450, 1591, 632), 0xFF96AEAA.toInt(), true, 0),
                Slot("raja", R4(689, 640, 1875, 919), 0xFFC3B682.toInt(), true, 0),
            )),
        Scene("t17", "ميداليات النهائي", R4(1790, 30, 1912, 100), 0xFFA1A2A3.toInt(), true,
            listOf(
                Slot("youtube", R4(163, 312, 836, 1008), 0xFF927F6A.toInt(), true, 0),
                Slot("netflix", R4(658, 146, 1122, 633), 0xFF817469.toInt(), true, 0),
                Slot("shahid", R4(984, 411, 1506, 969), 0xFF7B726E.toInt(), true, 0),
                Slot("raja", R4(1380, 246, 1810, 690), 0xFF857C79.toInt(), true, 0),
            )),
        Scene("t18", "مظلة المطر", R4(1790, 30, 1912, 100), 0xFFAFAEAF.toInt(), true,
            listOf(
                Slot("youtube", R4(154, 479, 464, 815), 0xFFBBAFAB.toInt(), true, 2),
                Slot("netflix", R4(505, 656, 922, 856), 0xFF820E0D.toInt(), false, 1),
                Slot("shahid", R4(985, 645, 1408, 879), 0xFF9AADB0.toInt(), true, 2),
                Slot("raja", R4(1414, 452, 1785, 847), 0xFF484444.toInt(), false, 1),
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

    /** The design's own drawn menus and icons, as working buttons. */
    val hot: Map<String, List<Hot>> = mapOf(
        "riyadh_shabab" to listOf(Hot("search", R4(1510, 12, 1594, 100)), Hot("notify", R4(1606, 12, 1690, 100)), Hot("settings", R4(1702, 12, 1786, 100)), Hot("wifi", R4(1798, 12, 1882, 100))),
        "taif_road" to listOf(Hot("search", R4(1378, 14, 1458, 94)), Hot("notify", R4(1474, 14, 1554, 94)), Hot("settings", R4(1564, 14, 1644, 94)), Hot("wifi", R4(1654, 14, 1734, 94))),
        "riyadh_mud" to listOf(Hot("search", R4(1247, 7, 1331, 91)), Hot("notify", R4(1352, 7, 1436, 91)), Hot("settings", R4(1464, 7, 1548, 91)), Hot("wifi", R4(1569, 7, 1661, 91))),
        "riyadh_glass" to listOf(Hot("search", R4(1246, 7, 1330, 91)), Hot("notify", R4(1351, 7, 1435, 91)), Hot("settings", R4(1463, 7, 1547, 91)), Hot("wifi", R4(1568, 7, 1660, 91))),
        "riyadh_wadi" to listOf(Hot("search", R4(1241, 7, 1326, 92)), Hot("notify", R4(1347, 7, 1432, 92)), Hot("settings", R4(1460, 7, 1545, 92)), Hot("wifi", R4(1566, 7, 1658, 92))),
        "riyadh_gold" to listOf(Hot("search", R4(1247, 7, 1332, 92)), Hot("notify", R4(1353, 7, 1438, 92)), Hot("settings", R4(1466, 7, 1551, 92)), Hot("wifi", R4(1572, 7, 1664, 92))),
        "riyadh_metro" to listOf(Hot("search", R4(1235, 7, 1320, 92)), Hot("notify", R4(1342, 7, 1427, 92)), Hot("settings", R4(1456, 7, 1541, 92)), Hot("wifi", R4(1563, 7, 1655, 92))),
        "sharq_ahsa" to listOf(Hot("settings", R4(327, 3, 543, 108)), Hot("live", R4(556, 3, 740, 108)), Hot("apps", R4(753, 3, 1003, 108)), Hot("home", R4(1016, 3, 1279, 108)), Hot("search", R4(1413, 3, 1508, 108)), Hot("settings", R4(1528, 3, 1633, 108))),
        "sharq_ithra" to listOf(Hot("settings", R4(325, 3, 541, 108)), Hot("live", R4(554, 3, 738, 108)), Hot("apps", R4(751, 3, 1001, 108)), Hot("home", R4(1014, 3, 1277, 108)), Hot("search", R4(1411, 3, 1506, 108)), Hot("settings", R4(1526, 3, 1631, 108))),
        "sharq_khobar" to listOf(Hot("settings", R4(326, 3, 542, 108)), Hot("live", R4(555, 3, 738, 108)), Hot("apps", R4(751, 3, 1000, 108)), Hot("home", R4(1013, 3, 1275, 108)), Hot("search", R4(1409, 3, 1504, 108)), Hot("settings", R4(1524, 3, 1628, 108))),
        "sharq_qatif" to listOf(Hot("settings", R4(329, 3, 545, 108)), Hot("live", R4(558, 3, 741, 108)), Hot("apps", R4(754, 3, 1003, 108)), Hot("home", R4(1016, 3, 1278, 108)), Hot("search", R4(1412, 3, 1507, 108)), Hot("settings", R4(1527, 3, 1631, 108))),
        "sharq_qara" to listOf(Hot("settings", R4(340, 3, 554, 107)), Hot("live", R4(567, 3, 749, 107)), Hot("apps", R4(762, 3, 1008, 107)), Hot("home", R4(1021, 3, 1280, 107)), Hot("search", R4(1413, 3, 1508, 107)), Hot("settings", R4(1527, 3, 1631, 107))),
        "makkah_wood" to listOf(Hot("wifi", R4(1452, 16, 1557, 108)), Hot("settings", R4(1567, 16, 1682, 108))),
        "makkah_brass" to listOf(Hot("wifi", R4(1434, 16, 1539, 108)), Hot("settings", R4(1549, 16, 1664, 108))),
        "makkah_stone" to listOf(Hot("wifi", R4(1412, 16, 1517, 108)), Hot("settings", R4(1527, 16, 1641, 108))),
        "makkah_leather" to listOf(Hot("wifi", R4(1437, 16, 1542, 108)), Hot("settings", R4(1552, 16, 1666, 108))),
        "makkah_copper" to listOf(Hot("wifi", R4(1448, 16, 1552, 107)), Hot("settings", R4(1562, 16, 1675, 107))),
        "locker" to listOf(Hot("wifi", R4(1600, 26, 1700, 96))),
        "scoreboard" to listOf(Hot("settings", R4(380, 940, 596, 1050)), Hot("search", R4(724, 940, 916, 1050)), Hot("apps", R4(1048, 940, 1264, 1050)), Hot("home", R4(1344, 940, 1644, 1050))),
        "trophy" to listOf(Hot("search", R4(650, 895, 940, 1005)), Hot("apps", R4(945, 895, 1235, 1005)), Hot("apps", R4(1240, 895, 1530, 1005)), Hot("settings", R4(1535, 895, 1825, 1005))),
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
