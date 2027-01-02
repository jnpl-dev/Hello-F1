package com.example.f1widget

import org.junit.Assert.assertEquals
import org.junit.Test

class AppTabTest {
    @Test
    fun parsesTapTargetsAndFallsBackToHome() {
        assertEquals(AppTab.FAVOURITES, appTab("FAVOURITES"))
        assertEquals(AppTab.HOME, appTab(null))
        assertEquals(AppTab.HOME, appTab("nope"))
    }
}
