package com.raja.sadu

/** A rectangle in the design picture's own pixels (1672×941). */
class R4(val l: Int, val t: Int, val r: Int, val b: Int) {
    val w get() = r - l
    val h get() = b - t
}

/** Where the match of a football scene is drawn on the picture. */
class MatchSpots(
    val homeLogo: R4, val awayLogo: R4, val homeName: R4?, val awayName: R4?, val time: R4,
    val homeExtra: List<R4> = emptyList(), val awayExtra: List<R4> = emptyList(),   // other printed crests of the example teams
    val plain: List<R4> = emptyList(),   // printed words of the example teams, covered
    val title: R4? = null,               // replaced by the competition's name
)

/**
 * A design from the gallery: the picture itself is the home screen; the apps, clock, sections and matches are
 * real elements placed exactly over the picture's own cards, so each shows once.
 */
class Scene(
    val key: String,
    val name: String,
    val kind: Int,                // 0 city, 1 Saturday, 2 Sunday, 3 Champions League nights
    val accent: Int,
    val slots: List<R4>,          // app places, in order
    val nav: String,              // "row" (right = next), "col" (down = next) or "grid"
    val radius: Int,              // corner radius of the app cards, picture pixels
    val clock: R4,
    val bar: R4,
    val tabs: List<Pair<R4, String>>,
    val match: MatchSpots? = null,
    val allSlot: Int = -1,        // a place that always opens «كل التطبيقات»
    val settingsSlot: Int = -1,   // a place that always opens the TV's settings
    val cardColor: Int = 0xF0101214.toInt(),
) {
    fun image(c: android.content.Context): Int = c.resources.getIdentifier("scene_$key", "drawable", c.packageName)
    fun thumb(c: android.content.Context): Int = c.resources.getIdentifier("scene_${key}_t", "drawable", c.packageName)
}

object Scenes {
    private fun r(l: Int, t: Int, rr: Int, b: Int) = R4(l, t, rr, b)
    private fun c(x: Long) = x.toInt()

    val list = listOf(
        Scene("shubra", "الطائف | قصر شبرا وبتلات الورد", 0, c(0xFFF07AB0),
            listOf(r(1036, 336, 1230, 526), r(858, 232, 1104, 322), r(1186, 232, 1414, 322), r(866, 516, 1094, 612), r(1186, 516, 1414, 612)),
            "grid", 96, r(1520, 22, 1652, 74), r(40, 820, 1632, 898),
            listOf(r(1295, 25, 1477, 77) to "home", r(1098, 25, 1252, 77) to "apps", r(918, 25, 1040, 77) to "live", r(728, 25, 848, 77) to "sports")),
        Scene("shafa", "الطائف | ورد الشفا", 0, c(0xFFFF5FA8),
            listOf(r(225, 350, 602, 502), r(664, 386, 978, 516), r(1030, 404, 1292, 522), r(308, 550, 716, 706), r(788, 556, 1116, 690), r(1168, 558, 1446, 682)),
            "grid", 22, r(1075, 10, 1225, 62), r(20, 828, 1652, 908),
            listOf(r(1414, 12, 1557, 62) to "home", r(1280, 12, 1395, 62) to "apps"),
            allSlot = 4, settingsSlot = 5),
        Scene("okaz", "الطائف | سوق عكاظ", 0, c(0xFFF2C14A),
            listOf(r(150, 376, 482, 546), r(570, 414, 826, 552), r(1018, 420, 1262, 546), r(1338, 404, 1622, 542)),
            "row", 24, r(1065, 8, 1185, 62), r(20, 812, 1652, 908),
            listOf(r(1468, 12, 1652, 60) to "home", r(1240, 12, 1425, 60) to "apps")),
        Scene("masmak", "الرياض | قصر المصمك", 0, c(0xFFF2B640),
            listOf(r(1330, 178, 1634, 340), r(1016, 178, 1315, 338), r(1330, 357, 1632, 518), r(1016, 357, 1315, 518), r(1016, 538, 1315, 695), r(1330, 538, 1632, 695)),
            "grid", 22, r(1470, 30, 1590, 85), r(30, 782, 1642, 900),
            listOf(r(1225, 35, 1410, 88) to "home", r(1000, 35, 1190, 88) to "apps", r(810, 35, 955, 88) to "live", r(605, 35, 760, 88) to "sports"),
            allSlot = 5),
        Scene("jeddah", "جدة | البلد", 0, c(0xFF2EE6C8),
            listOf(r(1345, 128, 1566, 246), r(1322, 244, 1612, 378), r(1340, 386, 1568, 490), r(1333, 508, 1594, 606), r(1340, 640, 1586, 736)),
            "col", 20, r(1432, 18, 1560, 82), r(22, 802, 1648, 910),
            listOf(r(1148, 22, 1310, 80) to "home", r(975, 22, 1115, 80) to "apps", r(822, 22, 912, 80) to "live", r(658, 22, 768, 80) to "sports")),
        Scene("ula", "العلا | الحجر", 0, c(0xFFFFC24A),
            listOf(r(125, 575, 386, 750), r(386, 575, 640, 750), r(640, 540, 1032, 756), r(1032, 575, 1290, 750), r(1286, 575, 1550, 750)),
            "row", 26, r(1478, 20, 1595, 70), r(45, 810, 1626, 910),
            listOf(r(1240, 22, 1402, 70) to "home", r(1092, 22, 1220, 70) to "apps", r(968, 22, 1050, 70) to "live", r(828, 22, 925, 70) to "sports")),
        Scene("baha", "الباحة | ذي عين", 0, c(0xFF5CF25C),
            listOf(r(838, 332, 1020, 442), r(1040, 336, 1200, 436), r(1218, 320, 1390, 428), r(1412, 300, 1607, 420),
                r(693, 488, 842, 578), r(857, 484, 1012, 578), r(1030, 478, 1188, 578), r(1205, 472, 1367, 578), r(1385, 462, 1588, 575),
                r(617, 625, 773, 715), r(790, 620, 958, 713), r(975, 617, 1153, 713), r(1170, 617, 1355, 715), r(1378, 617, 1590, 725)),
            "grid", 18, r(1380, 14, 1500, 78), r(35, 795, 1640, 895),
            listOf(r(1105, 18, 1258, 74) to "home", r(940, 18, 1070, 74) to "apps", r(808, 18, 882, 74) to "live", r(650, 18, 750, 74) to "sports")),
        Scene("farasan", "فرسان | الجزر", 0, c(0xFF33F0E0),
            listOf(r(150, 358, 312, 456), r(308, 492, 492, 590), r(583, 456, 778, 592), r(935, 370, 1098, 466), r(1168, 502, 1370, 604)),
            "grid", 20, r(1380, 10, 1505, 76), r(28, 748, 1645, 895),
            listOf(r(1085, 22, 1252, 78) to "home", r(895, 22, 1035, 78) to "apps", r(745, 22, 835, 78) to "live", r(570, 22, 675, 78) to "sports")),
        Scene("street", "السبت الممتاز | شارع الجماهير", 1, c(0xFFFFFFFF),
            listOf(r(40, 480, 345, 602), r(398, 558, 612, 652), r(1098, 574, 1340, 662), r(1352, 452, 1626, 606)),
            "row", 10, r(1490, 12, 1600, 72), r(58, 808, 1606, 906),
            listOf(r(1140, 18, 1302, 66) to "home", r(1012, 18, 1108, 66) to "live", r(872, 18, 972, 66) to "sports", r(752, 18, 832, 66) to "apps"),
            MatchSpots(r(432, 226, 666, 490), r(966, 226, 1244, 490), null, null, r(696, 344, 954, 472), listOf(r(328, 230, 460, 484)), listOf(r(1234, 230, 1346, 484)))),
        Scene("seats", "السبت الممتاز | مقاعد المدرج", 1, c(0xFF5CF25C),
            listOf(r(118, 648, 490, 790), r(540, 655, 876, 790), r(925, 660, 1216, 790), r(1260, 655, 1532, 790)),
            "row", 24, r(1520, 14, 1634, 80), r(30, 843, 1646, 912),
            listOf(r(1175, 22, 1332, 70) to "home", r(1040, 22, 1135, 70) to "live", r(835, 22, 970, 70) to "apps", r(675, 22, 790, 70) to "sports", r(490, 22, 620, 70) to "settings"),
            MatchSpots(r(970, 212, 1140, 446), r(512, 242, 718, 446), r(968, 452, 1152, 502), r(536, 452, 718, 502), r(764, 312, 926, 424), listOf(r(1562, 368, 1642, 522), r(596, 496, 684, 574)), listOf(r(160, 404, 316, 586), r(912, 586, 968, 642)))),
        Scene("cafe", "الأحد الممتاز | مقهى الديربي", 2, c(0xFFE8343C),
            listOf(r(1108, 255, 1436, 346), r(1108, 362, 1436, 456), r(1108, 470, 1436, 566), r(1108, 580, 1436, 676)),
            "col", 14, r(1540, 18, 1648, 68), r(25, 818, 1648, 912),
            listOf(r(1450, 22, 1500, 66) to "settings", r(1300, 22, 1350, 66) to "apps"),
            MatchSpots(r(594, 388, 694, 532), r(832, 398, 958, 522), r(588, 530, 704, 578), r(852, 530, 940, 578), r(728, 600, 892, 668), listOf(r(318, 256, 406, 432)), listOf(r(406, 256, 500, 412)), listOf(r(142, 382, 262, 488)), r(630, 296, 910, 368))),
        Scene("tram", "الأحد الممتاز | ترام المباراة", 2, c(0xFFF2C45A),
            listOf(r(505, 515, 756, 662), r(787, 525, 1002, 662), r(1025, 525, 1224, 662), r(1245, 525, 1434, 662)),
            "row", 18, r(1530, 10, 1640, 80), r(60, 836, 1596, 902),
            listOf(r(518, 18, 706, 68) to "home", r(752, 18, 898, 68) to "apps", r(955, 18, 1075, 68) to "live", r(1135, 18, 1285, 68) to "settings"),
            MatchSpots(r(598, 254, 728, 370), r(1026, 286, 1124, 408), r(604, 378, 724, 420), r(996, 406, 1164, 444), r(792, 374, 968, 438), listOf(r(76, 476, 140, 562)), emptyList(), listOf(r(1206, 692, 1390, 722)))),
        Scene("uclgate", "ليالي الأبطال | بوابة النجوم", 3, c(0xFF3D8BFF),
            listOf(r(228, 615, 542, 770), r(555, 622, 844, 762), r(863, 622, 1142, 762), r(1160, 622, 1452, 762)),
            "row", 22, r(1500, 26, 1640, 100), r(30, 818, 1646, 906),
            listOf(r(404, 36, 586, 94) to "home", r(596, 36, 742, 94) to "live", r(760, 36, 940, 94) to "sports", r(950, 36, 1110, 94) to "apps", r(1120, 36, 1292, 94) to "settings"),
            MatchSpots(r(520, 270, 656, 418), r(1024, 270, 1166, 418), r(498, 442, 684, 490), r(1014, 442, 1180, 490), r(736, 446, 932, 510))),
        Scene("uclhall", "ليالي الأبطال | قاعة الكأس", 3, c(0xFFE8C46A),
            listOf(r(475, 594, 720, 738), r(752, 598, 996, 738), r(1025, 598, 1270, 738), r(1290, 598, 1550, 738)),
            "row", 12, r(1530, 24, 1640, 82), r(35, 818, 1522, 894),
            listOf(r(1168, 28, 1298, 78) to "home", r(1052, 28, 1138, 78) to "live", r(908, 28, 1002, 78) to "sports", r(758, 28, 858, 78) to "apps", r(602, 28, 712, 78) to "settings"),
            MatchSpots(r(604, 244, 794, 444), r(1112, 244, 1262, 444), r(604, 448, 794, 494), r(1092, 448, 1300, 494), r(826, 452, 1060, 524))),
    )

    fun of(key: String): Scene? = list.firstOrNull { it.key == key }
}
