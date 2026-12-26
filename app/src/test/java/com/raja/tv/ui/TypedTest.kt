package com.raja.tv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TypedTest {
    @Test
    fun whatAnArabicKeyboardTypesIsWhatTheServerKnows() {
        assertEquals("0123456789", typed("٠١٢٣٤٥٦٧٨٩"))
        assertEquals("abc120", typed(" abc\u200f۱۲۰ "))
        assertEquals("Ab-9_x!", typed("Ab-9_x!"))
    }
}
