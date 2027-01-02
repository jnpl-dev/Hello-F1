package com.example.f1widget.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamPaletteTest {

    @Test
    fun mapsKnownConstructorPalettesAndCodes() {
        val ferrari = teamPalette("ferrari")
        assertEquals(0xFFE80020.toInt(), ferrari.primary)
        assertEquals("FER", teamCode("ferrari"))
        assertEquals("RBR", teamCode("red_bull"))
        assertEquals("CAD", teamCode("cadillac"))
    }

    @Test
    fun driverAccentOverridesTeamTint() {
        val hamilton = driverPalette("hamilton", "ferrari")
        assertEquals(0xFFFFD700.toInt(), hamilton.tint)
        assertEquals(0xFFE80020.toInt(), hamilton.primary)
        val unknown = driverPalette("nobody", "unknown")
        assertEquals(Pal.Blue, unknown.primary)
        assertEquals(Pal.LightBlue, unknown.tint)
    }

    @Test
    fun fallbackPaletteAndCodeUseDefaults() {
        val unknown = teamPalette("unknown")
        assertEquals(Pal.Blue, unknown.primary)
        assertEquals(Pal.Gold, unknown.secondary)
        assertEquals("TMT", teamCode("unknown"))
        assertEquals("ZZZ", teamCode("unknown", "zzz racing"))
    }

    @Test
    fun lightPrimariesUseDeepGradientStart() {
        val mercedes = teamPalette("mercedes")
        assertEquals(mercedes.deep, heroColor(mercedes))
        val ferrari = teamPalette("ferrari")
        assertEquals(ferrari.primary, heroColor(ferrari))
        assertTrue(heroColor(teamPalette("cadillac")) != teamPalette("cadillac").primary)
    }
}
