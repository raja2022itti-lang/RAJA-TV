package com.raja.tv.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BaseNameTest {
    @Test fun copyMarksGo() {
        assertEquals("احتمال حب!", NewFeed.baseName("احتمال حب! - مدبلج"))
        assertEquals("في الظل", NewFeed.baseName("في الظل (مترجم)"))
        assertEquals("black clover", NewFeed.baseName("Black Clover - Dubbed"))
        assertEquals("black clover", NewFeed.baseName("Black Clover"))
    }
}
