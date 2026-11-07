package com.raja.tv.ui

import androidx.compose.ui.unit.LayoutDirection
import com.raja.tv.data.newestFirst
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class I18nTest {
    private val arabic = Regex("[\\u0600-\\u06FF]")
    private val slot = Regex("%[sd]")

    /** Texts that are the same word in both languages, or name the other language on purpose. */
    private val sameInBoth = setOf(S.OtherLanguage)

    @After
    fun backToArabic() = Lang.set("ar")

    @Test
    fun everyTextHasBothLanguages() {
        for (s in S.entries) {
            assertTrue("$s: Arabic is empty", s.ar.isNotBlank())
            assertTrue("$s: English is empty", s.en.isNotBlank())
            if (s !in sameInBoth) {
                assertTrue("$s: Arabic text has no Arabic letters: ${s.ar}", arabic.containsMatchIn(s.ar))
                assertFalse("$s: English text has Arabic letters: ${s.en}", arabic.containsMatchIn(s.en))
            }
        }
    }

    @Test
    fun fillInSlotsMatchInBothLanguages() {
        for (s in S.entries) {
            val a = slot.findAll(s.ar).map { it.value }.toList()
            val e = slot.findAll(s.en).map { it.value }.toList()
            assertEquals("$s: the two languages take different values", a, e)
            val args = a.map { if (it == "%d") 7 else "x" }.toTypedArray()
            for (code in listOf("ar", "en")) {
                Lang.set(code)
                val out = s.f(*args)
                assertFalse("$s ($code) left a slot unfilled: $out", slot.containsMatchIn(out))
            }
        }
    }

    @Test
    fun switchingLanguageSwitchesTextAndDirection() {
        Lang.set("ar")
        assertEquals("تسجيل الدخول", S.SignIn.t)
        assertEquals(LayoutDirection.Rtl, Lang.direction)
        Lang.set("en")
        assertEquals("Sign in", S.SignIn.t)
        assertEquals(LayoutDirection.Ltr, Lang.direction)
        assertEquals("Season 2", S.SeasonN.f(2))
        Lang.set("fr") // anything else falls back to Arabic
        assertEquals("ar", Lang.code)
    }

    @Test
    fun arabicNumbersStayWesternDigits() {
        Lang.set("ar")
        assertEquals("الموسم 12", S.SeasonN.f(12))
        assertEquals("12", String.format(Lang.locale, "%d", 12))
    }

    @Test
    fun appPlaceholderCategoryIsTranslated() {
        Lang.set("en")
        assertEquals("No category", catLabel("بدون فئة"))
        assertEquals("أخبار", catLabel("أخبار")) // the subscription's own names stay as they are
    }

    @Test
    fun latestUsesDatesOnlyWhenTheSourceHasThem() {
        val dated = listOf("a" to 5L, "b" to 9L, "c" to 1L)
        val (list, byDate) = newestFirst(dated, { it.second }, 2)
        assertTrue(byDate)
        assertEquals(listOf("b", "a"), list.map { it.first })

        val undated = listOf("a" to 0L, "b" to 0L, "c" to 0L)
        val (list2, byDate2) = newestFirst(undated, { it.second }, 2)
        assertFalse(byDate2)
        assertEquals(listOf("a", "b"), list2.map { it.first })
    }

    @Test
    fun timeLeftOfTheProgrammeOnNow() {
        Lang.set("ar")
        val now = 1_000_000L
        assertEquals("باقي 25 د", leftText(now + 25 * 60_000L, now))
        assertEquals("باقي 1 س 25 د", leftText(now + 85 * 60_000L, now))
        assertEquals("باقي 1 د", leftText(now + 10_000L, now))
        Lang.set("en")
        assertEquals("25 min left", leftText(now + 25 * 60_000L - 30_000L, now))
    }

    @Test
    fun localeIsKnown() {
        Lang.set("en")
        assertEquals(Locale.ENGLISH, Lang.locale)
    }
}
