package com.spatialgarden.yaya.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class GardenRecordCodecTest {

    @Test
    fun roundTripPreservesAllFields() {
        val cases = listOf(
            GardenRecord(0, 0, 0),
            GardenRecord(1, 3, 4),
            GardenRecord(12, 2, 7),
        )
        for (record in cases) {
            assertEquals(record, GardenRecordCodec.decode(GardenRecordCodec.encode(record)))
        }
    }

    @Test
    fun decodeFaultMatrixFallsBackToDefaultWithoutThrowing() {
        val broken = listOf(
            null, "", "   ", ";", "v=2;wins=1;sprouts=2;wave=3",
            "wins=1;sprouts=2;wave=3", "v=1;wins=x;sprouts=2;wave=3",
            "v=1;wins=-1;sprouts=2;wave=3", "v=1;wins=1;sprouts=2",
            "v=1;wins=1;sprouts=2;wave=-3", "garbage;;=;=",
        )
        for (raw in broken) {
            assertEquals(GardenRecord(), GardenRecordCodec.decode(raw))
        }
    }

    @Test
    fun decodeRejectsNonNumericAndUnknownVersion() {
        assertEquals(GardenRecord(), GardenRecordCodec.decode("v=0;wins=1;sprouts=2;wave=3"))
        assertEquals(GardenRecord(), GardenRecordCodec.decode("v=1;wins=1.5;sprouts=2;wave=3"))
    }

    @Test
    fun decodeIgnoresUnknownExtraKeys() {
        assertEquals(
            GardenRecord(1, 2, 3),
            GardenRecordCodec.decode("v=1;wins=1;sprouts=2;wave=3;extra=9"),
        )
    }
}
