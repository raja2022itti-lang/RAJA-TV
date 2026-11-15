package com.raja.tv.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The «جدول المباريات» channel reads RAJA Panel's /api/schedule: today in Riyadh only, sorted, nothing made up. */
class FixturesTest {
    // 2026-11-12 12:00 Riyadh = 09:00 UTC.
    private val noon = 1_794_474_000_000L
    private val json = """
    {"ok":true,"comps":[{"id":"esp.1","name":"الدوري الإسباني"},{"id":"uefa.nations","name":"دوري الأمم"}],
     "m":[
      {"id":"b","c":"esp.1","ko":${noon + 9 * 3600_000L},"h":{"n":"برشلونة","en":"Barcelona","a":"BAR","c":"#a50044","lg":"http://evil.example/x.png"},
       "a":{"n":"أتلتيكو مدريد","a":"ATM","c":"#cb3524","lg":"https://a.espncdn.com/i/teamlogos/soccer/500/1068.png"},"st":"pre","d":"","hs":"","as":"","v":"Spotify Camp Nou","ch":["beIN SPORTS 1"]},
      {"id":"a","c":"uefa.nations","ko":${noon - 4 * 3600_000L},"h":{"n":"التشيك","a":"CZE","c":""},
       "a":{"n":"إسبانيا","a":"ESP","c":"#c60b1e"},"st":"post","d":"FT","hs":"1","as":"3","v":""},
      {"id":"isr","c":"uefa.europa","ko":${noon + 2 * 3600_000L},"h":{"n":"مكابي تل أبيب","en":"Maccabi Tel Aviv"},"a":{"n":"باوك","en":"PAOK"}},
      {"id":"isr2","c":"fifa.worldq.uefa","ko":${noon + 3 * 3600_000L},"h":{"n":"النرويج","en":"Norway"},"a":{"n":"إسرائيل","en":"Israel"}},
      {"id":"tomorrow","c":"esp.1","ko":${noon + 13 * 3600_000L},"h":{"n":"x"},"a":{"n":"y"}},
      {"id":"yesterday","c":"esp.1","ko":${noon - 13 * 3600_000L},"h":{"n":"x"},"a":{"n":"y"}}
     ]}
    """.trimIndent()

    @Test fun lastNightsMatchKeptForTheClockAfterMidnight() {
        // "yesterday" kicked off 13 h before noon: not today, but within 14 h for a clock asked with that span.
        assertEquals(true, Panel.parseFixtures(JSONObject(json), noon, 14 * 3600_000L).any { it.id == "yesterday" })
        assertEquals(false, Panel.parseFixtures(JSONObject(json), noon).any { it.id == "yesterday" })
    }

    @Test fun todayInRiyadhOnlySortedByTime() {
        val list = Panel.parseFixtures(JSONObject(json), noon)
        assertEquals(listOf("a", "b"), list.map { it.id })
    }

    @Test fun fieldsAsGivenAndGapsLeftEmpty() {
        val (a, b) = Panel.parseFixtures(JSONObject(json), noon)
        assertEquals("الدوري الإسباني", b.competition)
        assertEquals("برشلونة", b.home.name)
        assertEquals("ATM", b.away.code)
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/1068.png", b.away.logo)
        // Only ESPN's https host: anything else is left out (the badge shows instead).
        assertEquals("", b.home.logo)
        assertEquals("#a50044", b.home.color)
        assertEquals("Spotify Camp Nou", b.venue)
        assertEquals(listOf("beIN SPORTS 1"), b.channels)
        // No venue and no channel in the source: empty, the screen says «غير متوفر».
        assertEquals("", a.venue)
        assertTrue(a.channels.isEmpty())
        assertEquals("1", a.home.score)
        assertEquals("3", a.away.score)
        assertEquals("post", a.state)
    }

    @Test fun brokenOrEmptyAnswers() {
        assertTrue(Panel.parseFixtures(JSONObject("{}"), noon).isEmpty())
        assertTrue(Panel.parseFixtures(JSONObject("""{"m":[null, 3, {"id":"z"}]}"""), noon).isEmpty())
    }
}

/** Channels found in the app's own guide: both teams named, near kick-off; replays later in the night left out. */
class GuideChannelsTest {
    private val ko = 1_794_512_700_000L // Italy v France, 22:45 Riyadh
    private fun side(n: String, en: String, a: String) = Panel.Side(n, a, "", "", en)
    private val f = Panel.Fixture("1", "دوري الأمم", ko, side("إيطاليا", "Italy", "ITA"), side("فرنسا", "France", "FRA"), "pre", "", "San Siro", emptyList())
    private fun p(key: String, start: Long, title: String) = Programme(key, start, start + 7_200_000L, title, null)

    @Test fun findsTheCustomersChannelsOnly() {
        val guide = mapOf(
            "bein1" to listOf(p("bein1", ko + 85 * 60_000L, "Italy vs France")),
            "bein2" to listOf(p("bein2", ko - 30 * 60_000L, "إيطاليا × فرنسا")),
            "replay" to listOf(p("replay", ko + 10 * 3_600_000L, "Italy vs France")),
            "other" to listOf(p("other", ko, "England vs Croatia")),
            "notmine" to listOf(p("notmine", ko, "Italy vs France")),
        )
        val names = mapOf("bein1" to "AR| beIN SPORTS 1 HD", "bein2" to "beIN SPORTS 2", "replay" to "beIN 9", "other" to "beIN 3")
        val got = Panel.channelsFromGuide(f, guide, { names[it] })
        assertEquals(setOf("AR| beIN SPORTS 1 HD", "beIN SPORTS 2"), got.toSet())
    }

    @Test fun oneTeamNamedIsNotEnough() {
        val guide = mapOf("k" to listOf(p("k", ko, "Italy: the road to 2026")))
        assertTrue(Panel.channelsFromGuide(f, guide, { "x" }).isEmpty())
    }
}

class GuideAliasTest {
    @Test fun frenchNameInTheGuide() {
        val ko = 1_794_510_000_000L
        val f = Panel.Fixture("2", "", ko, Panel.Side("ساحل العاج", "CIV", "", "", "Ivory Coast"), Panel.Side("غامبيا", "GAM", "", "", "Gambia"), "pre", "", "", emptyList())
        val guide = mapOf("b5" to listOf(Programme("b5", ko + 110 * 60_000L, ko + 4 * 3_600_000L, "Côte d'Ivoire vs Gambia", null)))
        assertEquals(listOf("beIN 5"), Panel.channelsFromGuide(f, guide, { "beIN 5" }))
    }
}

class ScheduleChannelTest {
    @Test fun showsInSportsCategoriesOnly() {
        assertTrue(com.raja.tv.ui.ScheduleChannel.belongsIn("AR| beIN SPORTS"))
        assertTrue(com.raja.tv.ui.ScheduleChannel.belongsIn("رياضة"))
        assertTrue(com.raja.tv.ui.ScheduleChannel.belongsIn("SSC KSA"))
        assertTrue(!com.raja.tv.ui.ScheduleChannel.belongsIn("أفلام"))
        assertTrue(!com.raja.tv.ui.ScheduleChannel.belongsIn("Kids"))
    }
}


class ArabicNamesTest {
    @Test fun wellKnownChannelsInArabicOthersUntouched() {
        assertEquals("بي إن سبورتس 1", Panel.channelArabic("AR| beIN SPORTS 1 HD"))
        assertEquals("بي إن سبورتس ماكس 5", Panel.channelArabic("beIN SPORTS MAX 5"))
        assertEquals("بي إن سبورتس الإنجليزية 2", Panel.channelArabic("beIN SPORTS 2 ENGLISH"))
        assertEquals("بي إن سبورتس 3", Panel.channelArabic("BEIN SPORT 3 4K"))
        assertEquals("إس إس سي 1", Panel.channelArabic("SSC 1 HD"))
        assertEquals("ثمانية 2", Panel.channelArabic("Thmanyah 2"))
        assertEquals("أبوظبي الرياضية 1", Panel.channelArabic("AD Sports 1"))
        assertEquals("Sky Sports Main Event", Panel.channelArabic("Sky Sports Main Event"))
    }

    @Test fun stadiumInArabicWithItsCityWhenKnown() {
        fun f(v: String, va: String, city: String) = Panel.Fixture("1", "", 0, Panel.Side("", "", "", ""), Panel.Side("", "", "", ""), "pre", "", v, emptyList(), va, city)
        assertEquals("سان سيرو · ميلانو", Panel.venueLine(f("San Siro", "سان سيرو", "ميلانو")))
        assertEquals("San Siro · Milano", Panel.venueLine(f("San Siro", "", "Milano")))
        assertEquals("Wembley Stadium", Panel.venueLine(f("Wembley Stadium", "", "")))
        assertEquals("", Panel.venueLine(f("", "", "London")))
    }

    @Test fun readsTheArabicStadiumAndCity() {
        val o = JSONObject("""{"m":[{"id":"1","c":"x","ko":1794474000000,"h":{"n":"a"},"a":{"n":"b"},"v":"San Siro","va":"سان سيرو","vc":"Milano","ca":"ميلانو"}]}""")
        val m = Panel.parseFixtures(o, 1_794_474_000_000L).single()
        assertEquals("سان سيرو", m.venueAr)
        assertEquals("ميلانو", m.city)
    }
}
