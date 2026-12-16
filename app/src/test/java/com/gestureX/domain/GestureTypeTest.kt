package com.gestureX.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class GestureTypeTest {
    @Test fun exposesSevenGestureTypes() {
        assertEquals(7, GestureType.entries.size)
    }
    @Test fun labelsAreReadable() {
        assertEquals("Single tap", GestureType.SINGLE_TAP.label)
        assertEquals("Swipe right", GestureType.SWIPE_RIGHT.label)
    }
}
