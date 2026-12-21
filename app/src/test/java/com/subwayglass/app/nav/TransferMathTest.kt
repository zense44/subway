package com.subwayglass.app.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferMathTest {

    @Test
    fun firstCatchableOffsetNeedsTrainAtOrAfterWalkDone() {
        // 도보 4분(240초), 열차 오프셋 1분·3.5분·6분·9분·12분
        val offsets = listOf(60, 210, 360, 540, 720)
        assertEquals(360, TransferMath.firstCatchableOffsetSec(4, offsets))
        // 정확히 도보가 끝나는 시각(240초)에 오는 열차도 탈 수 있다.
        assertEquals(240, TransferMath.firstCatchableOffsetSec(4, listOf(60, 180, 240, 420)))
        // 도보 13분(780초)이면 마지막 열차(12분=720초)도 놓쳐 첫 탑승 가능 열차가 없다.
        assertNull(TransferMath.firstCatchableOffsetSec(13, offsets))
    }

    @Test
    fun firstCatchableTrainUsesArrivalPlusWalkRule() {
        val arrival = 1_000L
        val trains = listOf(1_060L, 1_230L, 1_400L, 1_600L)
        // readyAt = 1000 + 4*60 = 1240 → 1400초 열차가 첫 탑승 가능
        assertEquals(1_400L, TransferMath.firstCatchableTrain(arrival, 4, trains))
        assertEquals(160, TransferMath.catchableMarginSec(1_400L, arrival, 4))
        assertEquals(2, TransferMath.missedTrainCount(arrival, 4, trains))
    }

    @Test
    fun exactBoundaryIsCatchable() {
        val arrival = 500L
        assertTrue(TransferMath.isCatchable(arrival, 3, 500L + 180L))
        assertFalse(TransferMath.isCatchable(arrival, 3, 500L + 179L))
        assertEquals(680L, TransferMath.firstCatchableTrain(arrival, 3, listOf(600L, 680L)))
    }

    @Test
    fun unsortedOffsetsStillReturnEarliestCatchable() {
        assertEquals(400, TransferMath.firstCatchableOffsetSec(5, listOf(900, 400, 100)))
    }

    @Test
    fun zeroWalkMeansFirstTrainIsCatchable() {
        assertEquals(60, TransferMath.firstCatchableOffsetSec(0, listOf(60, 210, 360)))
    }
}
