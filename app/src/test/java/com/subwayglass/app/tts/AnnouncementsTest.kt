package com.subwayglass.app.tts

import com.subwayglass.app.data.SubwayLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnouncementsTest {

    @Test
    fun oneStopAndArrivalAnnouncements() {
        assertEquals("다음 역은 창동역입니다. 내릴 준비 하세요.", Announcements.oneStopBefore("창동"))
        assertEquals("창동역에 도착했습니다. 내리세요!", Announcements.arrived("창동"))
        // 이미 '역'으로 끝나는 이름은 중복으로 붙이지 않는다.
        assertEquals("서울역에 도착했습니다. 내리세요!", Announcements.arrived("서울역"))
    }

    @Test
    fun transferParticleMatchesLineName() {
        assertEquals("7호선으로", Announcements.lineWithRo(SubwayLine.LINE7))
        assertEquals("공항철도로", Announcements.lineWithRo(SubwayLine.AREX))
        assertEquals("건대입구역에 도착했습니다. 2호선으로 갈아타세요.", Announcements.transferArrived("건대입구", SubwayLine.LINE2))
    }

    @Test
    fun ocrAndCompletionAnnouncements() {
        assertEquals("표지판을 읽었어요. 3번 출구, 7호선 표지판이에요.", Announcements.ocrResult("3번 출구, 7호선 표지판이에요."))
        assertTrue(Announcements.completed().contains("여정이 끝났습니다"))
        assertTrue(Announcements.offlineSwitched().contains("예상"))
    }

    @Test
    fun manualStationJumpAnnouncements() {
        assertEquals(
            "지금 도봉역입니다. 다음 역은 방학역입니다.",
            Announcements.jumpedTo("도봉", "방학"),
        )
        assertEquals("지금 창동역입니다.", Announcements.jumpedTo("창동", null))
        assertEquals(
            "도봉역으로 되돌렸습니다. 다음 역은 방학역입니다.",
            Announcements.steppedBackTo("도봉역", "방학"),
        )
    }
}
