package com.grabprep.app

import com.grabprep.app.data.PantryRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PantryNameTest {
    @Test
    fun trimsAndCollapsesWhitespace() {
        assertEquals("Green beans", PantryRepository.normalizeName("  Green   beans "))
    }

    @Test
    fun blankNameIsRejected() {
        assertNull(PantryRepository.normalizeName("   "))
    }
}
