package com.example.f1widget.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetImagesTest {

    @Test
    fun mapsDriverAliasesToHelmetAssets() {
        assertEquals("verstappen", driverAssetKey("max_verstappen"))
        assertEquals("verstappen", driverAssetKey("verstappen"))
        assertEquals("hamilton", driverAssetKey("hamilton"))
        assertNotNull(helmetRes("max_verstappen"))
        assertNull(helmetRes("arvid_lindblad"))
        assertNull(helmetRes(null))
    }

    @Test
    fun mapsConstructorAliasesToWatermarkAndCarAssets() {
        assertEquals("redbullracing", teamAssetKey("red_bull"))
        assertEquals("racingbulls", teamAssetKey("rb"))
        assertEquals("astonmartin", teamAssetKey("aston_martin"))
        assertNotNull(teamWatermarkRes("red_bull"))
        assertNotNull(teamCarRes("rb"))
        assertNull(teamWatermarkRes("unknown"))
        assertNull(teamCarRes(null))
    }
}
