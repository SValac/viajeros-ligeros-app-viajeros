package com.viajerosligeros.viajeros.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineTest {
    @Test
    fun updatedAgoReadsLikeTheCoordinatorApp() {
        val min = 60_000L
        assertEquals("hace un momento", updatedAgo(0, 30_000))
        assertEquals("hace 5 min", updatedAgo(0, 5 * min))
        assertEquals("hace 3 h", updatedAgo(0, 3 * 60 * min))
        assertEquals("hace 1 día", updatedAgo(0, 30 * 60 * min))
        assertEquals("hace 2 días", updatedAgo(0, 48 * 60 * min))
        assertEquals("hace un momento", updatedAgo(10 * min, 0)) // a clock that moved back
    }
}
