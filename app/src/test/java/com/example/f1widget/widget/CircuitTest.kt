package com.example.f1widget.widget

import com.example.f1widget.data.bundledCalendar
import com.example.f1widget.domain.flagOf
import org.junit.Assert.assertNotNull
import org.junit.Test

class CircuitTest {
    @Test
    fun everyBundledRaceHasATrackAndFlag() {
        bundledCalendar.forEach {
            assertNotNull(it.raceName, trackRes(it))
            assertNotNull(it.raceName, flagOf(it))
        }
    }
}
