package com.raja.sadu

/** A rectangle in the design picture's own pixels (1920×1080). */
class R4(val l: Int, val t: Int, val r: Int, val b: Int) {
    val w get() = r - l
    val h get() = b - t
}

/** Where the match of a football design is drawn on the picture. */
class MatchSpots(
    val homeLogo: R4, val awayLogo: R4, val homeName: R4?, val awayName: R4?, val time: R4,
    val title: R4? = null,               // the competition's name
)

/**
 * A gallery design (clean picture, nothing printed on it): the picture is the home screen; the header, apps,
 * matches and clock are real elements placed over its empty cards and signs.
 */
class Scene(
    val key: String,
    val name: String,
    val kind: Int,                // 0 city, 1 Saturday, 2 Sunday, 3 Champions League nights
    val accent: Int,
    val slots: List<R4>,          // app places, in order
    val nav: String,              // "row" (right = next), "col" (down = next) or "grid"
    val radius: Int,              // corner radius of the app places, picture pixels
    val match: MatchSpots? = null,
    val allSlot: Int = -1,        // a place that always opens «كل التطبيقات»
    val settingsSlot: Int = -1,   // a place that always opens the TV's settings
    val cardColor: Int = 0xE6101214.toInt(),
    val lamps: List<R4> = emptyList(),   // a lantern over each place that lights up when chosen
) {
    fun image(c: android.content.Context): Int = c.resources.getIdentifier("scene_$key", "drawable", c.packageName)
    fun thumb(c: android.content.Context): Int = c.resources.getIdentifier("scene_${key}_t", "drawable", c.packageName)
}

object Scenes {
    private fun r(l: Int, t: Int, rr: Int, b: Int) = R4(l, t, rr, b)
    private fun c(x: Long) = x.toInt()

    val list = listOf(
        Scene("shubra", "الطائف | قصر شبرا وبتلات الورد", 0, c(0xFFF07AB0),
            listOf(r(1195, 390, 1405, 597), r(1000, 250, 1250, 390), r(1350, 250, 1600, 390), r(1000, 610, 1250, 750), r(1350, 610, 1600, 750)),
            "grid", 105),
        Scene("shafa", "الطائف | ورد الشفا", 0, c(0xFFFF5FA8),
            listOf(r(258, 403, 688, 578), r(763, 445, 1125, 587), r(1183, 467, 1483, 595), r(355, 628, 825, 795), r(908, 637, 1283, 787), r(1342, 640, 1662, 773)),
            "grid", 26, allSlot = 4, settingsSlot = 5),
        Scene("okaz", "الطائف | سوق عكاظ بنقوش السدو", 0, c(0xFFFFC870),
            listOf(r(115, 404, 431, 758), r(576, 404, 886, 758), r(1031, 404, 1352, 758), r(1495, 404, 1840, 758)),
            "row", 0, lamps = listOf(r(146, 276, 386, 516), r(611, 265, 851, 505), r(1080, 276, 1320, 516), r(1554, 276, 1794, 516))),
        Scene("masmak", "الرياض | قصر المصمك", 0, c(0xFFF2B640),
            listOf(r(1525, 203, 1875, 387), r(1167, 203, 1508, 387), r(1525, 408, 1875, 595), r(1167, 408, 1508, 595), r(1167, 617, 1508, 797), r(1525, 617, 1875, 797)),
            "grid", 26, allSlot = 5),
        Scene("balad", "جدة | البلد", 0, c(0xFF2EE6C8),
            listOf(r(1542, 142, 1800, 283), r(1513, 275, 1853, 405), r(1537, 437, 1803, 563), r(1530, 580, 1828, 705), r(1537, 733, 1828, 847)),
            "col", 22),
        Scene("hegra", "العلا | الحجر", 0, c(0xFFFFC24A),
            listOf(r(142, 653, 447, 862), r(437, 657, 737, 862), r(733, 620, 1187, 867), r(1197, 657, 1480, 862), r(1475, 657, 1778, 862)),
            "row", 28),
        Scene("dheeayn", "الباحة | ذي عين", 0, c(0xFF5CF25C),
            listOf(r(958, 383, 1175, 500), r(1195, 387, 1380, 497), r(1403, 370, 1600, 488), r(1622, 342, 1845, 483),
                r(797, 558, 967, 663), r(983, 553, 1162, 663), r(1180, 547, 1363, 663), r(1383, 542, 1572, 660), r(1592, 530, 1822, 658),
                r(705, 713, 892, 817), r(908, 708, 1100, 817), r(1120, 708, 1322, 820), r(1345, 705, 1558, 827), r(1580, 708, 1825, 833)),
            "grid", 20),
        Scene("farasan", "فرسان | الجزر", 0, c(0xFF33F0E0),
            listOf(r(172, 412, 355, 522), r(353, 563, 562, 675), r(670, 525, 895, 683), r(1072, 423, 1260, 533), r(1340, 575, 1572, 692)),
            "grid", 22),
        Scene("street", "السبت الممتاز | شارع الجماهير", 1, c(0xFFFFFFFF),
            listOf(r(20, 432, 390, 520), r(440, 606, 700, 686), r(1268, 614, 1500, 700), r(1590, 508, 1855, 600)),
            "row", 10,
            MatchSpots(r(560, 300, 780, 520), r(1160, 300, 1380, 520), null, null, r(830, 360, 1110, 470), title = r(830, 300, 1110, 352))),
        Scene("seats", "السبت الممتاز | مقاعد المدرج", 1, c(0xFF5CF25C),
            listOf(r(137, 745, 555, 903), r(613, 753, 1000, 900), r(1053, 757, 1400, 900), r(1450, 762, 1767, 892)),
            "row", 26,
            MatchSpots(r(1150, 200, 1350, 400), r(570, 200, 770, 400), r(1110, 410, 1390, 470), r(530, 410, 810, 470), r(850, 290, 1070, 380), title = r(850, 220, 1070, 276))),
        Scene("cafe", "الأحد الممتاز | مقهى الديربي", 2, c(0xFFE8343C),
            listOf(r(1270, 290, 1647, 400), r(1270, 417, 1647, 523), r(1270, 540, 1647, 650), r(1270, 663, 1647, 773)),
            "col", 16,
            MatchSpots(r(690, 400, 830, 550), r(930, 400, 1070, 550), r(660, 560, 860, 620), r(900, 560, 1100, 620), r(745, 650, 1015, 740), title = r(700, 290, 1060, 370))),
        Scene("tram", "الأحد الممتاز | ترام المباراة", 2, c(0xFFF2C45A),
            listOf(r(583, 595, 863, 753), r(905, 595, 1147, 758), r(1177, 595, 1400, 758), r(1430, 595, 1650, 758)),
            "row", 22,
            MatchSpots(r(660, 290, 840, 450), r(1110, 290, 1290, 450), r(630, 455, 870, 512), r(1080, 455, 1320, 512), r(885, 390, 1065, 470), title = r(820, 240, 1130, 292))),
        Scene("gate", "ليالي الأبطال | بوابة النجوم", 3, c(0xFF3D8BFF),
            listOf(r(262, 708, 620, 880), r(638, 713, 967, 872), r(993, 713, 1305, 872), r(1330, 713, 1667, 872)),
            "row", 24,
            MatchSpots(r(560, 330, 760, 520), r(1165, 330, 1365, 520), r(540, 525, 780, 580), r(1145, 525, 1390, 580), r(840, 470, 1090, 550), title = r(840, 300, 1090, 350))),
        Scene("hall", "ليالي الأبطال | قاعة الكأس", 3, c(0xFFE8C46A),
            listOf(r(545, 678, 825, 820), r(862, 678, 1142, 820), r(1177, 678, 1455, 820), r(1480, 678, 1767, 820)),
            "row", 12,
            MatchSpots(r(660, 300, 900, 530), r(1270, 300, 1510, 530), r(630, 540, 930, 600), r(1240, 540, 1540, 600), r(960, 470, 1210, 555), title = r(930, 262, 1240, 318))),
    )

    fun of(key: String): Scene? = list.firstOrNull { it.key == key }
}
