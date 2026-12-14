package com.skohscripts.kairos.core.recap

import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.sync.SyncScope
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Mode « Période » du Bilan (docs/spec/bilan.md § Mode « Période ») : vu le samedi 12 décembre 2026. */
class RecapPeriodTest {
    private val today = LocalDate(2026, 12, 12)

    @Test
    fun rollingRangesIncludeToday() {
        assertEquals(LocalDate(2026, 12, 6)..today, RecapPeriod.WEEK.range(today))
        assertEquals(LocalDate(2026, 11, 13)..today, RecapPeriod.MONTH.range(today))
        // Demain, la plage avance d'un jour.
        assertEquals(LocalDate(2026, 12, 7)..LocalDate(2026, 12, 13), RecapPeriod.WEEK.range(LocalDate(2026, 12, 13)))
    }

    @Test
    fun aChosenRangeStaysPut() {
        val custom = RecapPeriod.Custom(LocalDate(2026, 11, 1), LocalDate(2026, 11, 30))
        assertEquals(LocalDate(2026, 11, 1)..LocalDate(2026, 11, 30), custom.range(today))
        assertEquals(custom.range(today), custom.range(LocalDate(2027, 1, 1)))
    }

    @Test
    fun theDefaultWritesNothingAndEveryChoiceRoundTrips() {
        assertNull(RecapPeriod.DEFAULT.encode())
        assertEquals(RecapPeriod.DEFAULT, RecapPeriod.parse(null))
        assertEquals("30", RecapPeriod.MONTH.encode())
        val custom = RecapPeriod.Custom(LocalDate(2026, 11, 1), LocalDate(2026, 11, 30))
        assertEquals("2026-11-01/2026-11-30", custom.encode())
        for (period in listOf(RecapPeriod.WEEK, RecapPeriod.MONTH, custom, RecapPeriod.Custom(today, today))) {
            assertEquals(period, RecapPeriod.parse(period.encode()))
        }
    }

    @Test
    fun anythingUnreadableIsTheDefault() {
        for (value in listOf("", "7", "14", "2026-11-30/2026-11-01", "2026-11-01", "x/y", "2026-11-01/2026-11-30/2026-12-01")) {
            assertEquals(RecapPeriod.DEFAULT, RecapPeriod.parse(value), value)
        }
    }

    @Test
    fun theChoiceStaysOnTheDevice() {
        assertNull(Settings().recapPeriod)
        assertTrue("recapPeriod" in SyncScope.LOCAL_SETTINGS)
    }
}
