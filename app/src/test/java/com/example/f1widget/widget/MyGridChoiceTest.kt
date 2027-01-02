package com.example.f1widget.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MyGridChoiceTest {
    @Test
    fun keepsEachHalfSeparate() {
        assertEquals("hamilton" to "ferrari", myGridChoice(myGridChoiceOf("hamilton", "ferrari")))
        assertEquals(null to "ferrari", myGridChoice(myGridChoiceOf(null, "ferrari")))
        assertEquals("hamilton" to null, myGridChoice(myGridChoiceOf("hamilton", null)))
        assertEquals(null to null, myGridChoice(null))
        assertNull(myGridChoiceOf(null, null))
    }
}
