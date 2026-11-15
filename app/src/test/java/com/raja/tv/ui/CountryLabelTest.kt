package com.raja.tv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountryLabelTest {
    @Test fun commonCountriesInArabic() {
        assertEquals("تركي", countryLabel("Turkey"))
        assertEquals("تركي", countryLabel("Türkiye".replace("ü", "u")))
        assertEquals("سعودي", countryLabel("Saudi Arabia"))
        assertEquals("كويتي", countryLabel("Kuwait"))
        assertEquals("مصري", countryLabel("Egypt"))
        assertEquals("أمريكي", countryLabel("United States of America, United Kingdom"))
        assertEquals("بريطاني", countryLabel("UK"))
        assertEquals("تركي", countryLabel("تركيا"))
    }

    @Test fun categoriesNamingACountry() {
        assertEquals("تركي", countryKnown("مسلسلات تركية"))
        assertEquals("تركي", countryKnown("الدراما التركية"))
        assertEquals("كوري", countryKnown("Korean Series"))
        assertNull(countryKnown("مسلسلات مشتركة"))
        assertNull(countryKnown("Romance"))
        assertNull(countryKnown("Asian"))
        assertNull(countryKnown("أنمي"))
    }

    @Test fun unknownAsGivenAndNothingWhenEmpty() {
        assertEquals("Iceland", countryLabel("Iceland"))
        assertNull(countryLabel(" , "))
    }
}
