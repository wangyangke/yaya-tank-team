package com.spatialgarden.yaya.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GardenRecordTest {
    @Test
    fun wonAccumulatesWinsAndKeepsBestSproutsAndWave() {
        var record = GardenRecord()
        record = record.onWon(3, 4)
        assertEquals(1, record.wins)
        assertEquals(3, record.bestSprouts)
        assertEquals(4, record.bestWave)

        record = record.onWon(2, 4)
        assertEquals(2, record.wins)
        assertEquals(3, record.bestSprouts)
        assertEquals(4, record.bestWave)
    }

    @Test
    fun lostAdvancesBestWaveAndMaxesSproutsWithoutAddingWin() {
        var record = GardenRecord(wins = 1, bestSprouts = 3, bestWave = 4)
        record = record.onLost(2, 2)
        assertEquals(1, record.wins)
        assertEquals(3, record.bestSprouts)
        assertEquals(4, record.bestWave)

        record = record.onLost(3, 5)
        assertEquals(1, record.wins)
        assertEquals(3, record.bestSprouts)
        assertEquals(5, record.bestWave)
    }

    @Test
    fun emptyRecordFlagReflectsNoSettlement() {
        assertTrue(GardenRecord().isEmpty)
        assertFalse(GardenRecord(wins = 1).isEmpty)
    }
}
