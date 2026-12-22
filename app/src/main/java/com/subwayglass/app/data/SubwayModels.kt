package com.subwayglass.app.data

/**
 * 수도권 전철 전체 노선과 공식 노선 색상. colorArgb 는 0xAARRGGBB Long 값.
 *
 * 색상값은 코레일 「철도 사인류 설치 기준 매뉴얼」/한국 위키백과 `틀:한국 철도 노선색` 의
 * 공식 색상을 사용한다 (v2.0.0 에서 9호선 #BDB092 등으로 공식값에 맞춰 정정).
 */
enum class SubwayLine(
    val label: String,
    val shortLabel: String,
    val colorArgb: Long,
) {
    LINE1("1호선", "1", 0xFF0052A4),
    LINE2("2호선", "2", 0xFF00A84D),
    LINE3("3호선", "3", 0xFFEF7C1C),
    LINE4("4호선", "4", 0xFF00A5DE),
    LINE5("5호선", "5", 0xFF996CAC),
    LINE6("6호선", "6", 0xFFCD7C2F),
    LINE7("7호선", "7", 0xFF747F00),
    LINE8("8호선", "8", 0xFFE6186C),
    LINE9("9호선", "9", 0xFFBDB092),
    GYEONGUI_JUNGANG("경의중앙선", "경의중앙", 0xFF77C4A3),
    SUIN_BUNDANG("수인분당선", "수인분당", 0xFFF5A200),
    SHINBUNDANG("신분당선", "신분당", 0xFFD4003B),
    GYEONGCHUN("경춘선", "경춘", 0xFF0C8E72),
    AREX("공항철도", "공항", 0xFF0090D2),
    UI_SINSEOL("우이신설선", "우이신설", 0xFFB0CE18),
    SINLIM("신림선", "신림", 0xFF6789CA),
    SEOHAE("서해선", "서해", 0xFF81A914),
    GIMPO_GOLD("김포골드라인", "김포골드", 0xFFA17800),
    INCHEON1("인천1호선", "인천1", 0xFF7CA8D5),
    INCHEON2("인천2호선", "인천2", 0xFFED8B00),
    GTX_A("GTX-A", "GTX-A", 0xFF9A6292),
    UIJEONGBU("의정부경전철", "의정부", 0xFFFDA600),
    YONGIN_EVERLINE("용인에버라인", "에버라인", 0xFF509F22),
    GYEONGGANG("경강선", "경강", 0xFF003DA5),
    ;

    companion object {
        fun fromName(name: String?): SubwayLine? {
            val target = name?.trim() ?: return null
            return entries.firstOrNull {
                it.name == target || it.label == target || it.shortLabel == target
            }
        }
    }
}

/** 내리는 문 방향. */
enum class DoorSide(val label: String) {
    LEFT("왼쪽"),
    RIGHT("오른쪽");

    fun flipped(): DoorSide = if (this == LEFT) RIGHT else LEFT

    companion object {
        fun fromName(name: String?): DoorSide? = entries.firstOrNull { it.name == name }
    }
}

/** 노선 순서상의 역 하나와 다음 역까지 걸리는 시간(초). 마지막 역은 secondsToNext = 0. */
data class LineStation(
    val name: String,
    val secondsToNext: Int,
    /** 노선 순서(앞→뒤) 방향으로 달릴 때 이 역에서 열리는 문. */
    val doorSide: DoorSide = DoorSide.LEFT,
)

/** 실제 경로를 구성하는 정차역 하나. secondsFromPrevious 는 직전 정차역에서 오는 데 걸리는 초. */
data class StationStop(
    val name: String,
    val line: SubwayLine,
    val secondsFromPrevious: Int = 0,
    val doorSide: DoorSide = DoorSide.LEFT,
    val recommendedExit: String? = null,
    val exitHasElevator: Boolean = false,
    val elevatorExit: String? = null,
    val fastTransferCarDoor: String? = null,
    val elevatorCarDoor: String? = null,
)

/** 한 노선 구간(탑승역 → 하차역). */
data class TripLeg(
    val line: SubwayLine,
    val stops: List<StationStop>,
    /** 예: "잠실 방면" */
    val directionLabel: String = "",
    /** 이 구간에 오르기 전 환승 도보 시간(분). 첫 구간은 0. */
    val transferWalkMinutes: Int = 0,
    /** 직전 노선에서 이 노선으로 갈아탈 때 빠른 환승 칸-문 (예: "3-1"). */
    val transferFastCarDoor: String? = null,
    /** 교통약자용 환승 엘리베이터 안내. */
    val transferElevatorGuide: String? = null,
    /** 환승역에 도착한 시점(t=0) 기준 다음 노선 열차들의 도착 오프셋(초). */
    val transferNextTrainOffsetsSec: List<Int> = DEFAULT_TRAIN_OFFSETS_SEC,
) {
    val boardingStation: StationStop get() = stops.first()
    val alightingStation: StationStop get() = stops.last()
    val rideSeconds: Int get() = stops.drop(1).sumOf { it.secondsFromPrevious }
    val stopCount: Int get() = (stops.size - 1).coerceAtLeast(0)

    companion object {
        val DEFAULT_TRAIN_OFFSETS_SEC: List<Int> = listOf(60, 210, 360, 540, 720)
    }
}

/** 예약·연습·실시간 안내에 쓰는 전체 여정 계획. */
data class TripPlan(
    val id: String,
    val title: String,
    val legs: List<TripLeg>,
    val isPractice: Boolean = false,
    val createdAtMs: Long = 0L,
) {
    val originName: String get() = legs.firstOrNull()?.stops?.firstOrNull()?.name ?: ""
    val destinationName: String get() = legs.lastOrNull()?.stops?.lastOrNull()?.name ?: ""
    val totalStops: Int get() = legs.sumOf { it.stopCount }
    val totalRideSeconds: Int get() = legs.sumOf { it.rideSeconds }
    val totalTransferWalkSeconds: Int get() = legs.drop(1).sumOf { it.transferWalkMinutes * 60 }
    val hasTransfer: Boolean get() = legs.size > 1
}

/** 역별 출구·엘리베이터 안내. */
data class StationAccess(
    val name: String,
    val lines: List<SubwayLine>,
    val recommendedExit: String? = null,
    val exitHasElevator: Boolean = false,
    val elevatorExit: String? = null,
    val elevatorCarDoor: String? = null,
)

/** 환승 안내(역, From 노선 → To 노선). */
data class TransferHint(
    val station: String,
    val fromLine: SubwayLine,
    val toLine: SubwayLine,
    val walkMinutes: Int,
    val fastCarDoor: String? = null,
    val elevatorGuide: String? = null,
)

/** 커스텀 경로 만들기용 구간 입력. */
data class LegSpec(
    val line: SubwayLine,
    val fromStation: String,
    val toStation: String,
)

/** 탑승 전 대기열에 붙는 기본 실시간 정보(서울시 API 응답에서 뽑은 값). */
data class LiveArrival(
    val line: SubwayLine?,
    val lineLabel: String,
    val direction: String,
    val trainLineName: String,
    val destination: String,
    val arrivalSeconds: Int,
    val arrivalMessage: String,
    val currentLocation: String,
    val trainNumber: String,
    val stationName: String,
)
