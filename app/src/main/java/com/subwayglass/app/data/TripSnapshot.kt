package com.subwayglass.app.data

import com.subwayglass.app.nav.DataMode
import com.subwayglass.app.nav.NavPhase
import com.subwayglass.app.util.MiniJson
import com.subwayglass.app.util.jsonArray
import com.subwayglass.app.util.jsonBool
import com.subwayglass.app.util.jsonInt
import com.subwayglass.app.util.jsonLong
import com.subwayglass.app.util.jsonObject
import com.subwayglass.app.util.jsonString

/**
 * 진행 중인 여정의 로컬 스냅샷.
 * 노선·정차역·구간 초·환승 도보·출구/문·마지막 실시간 동기화 시각을 함께 저장해
 * 데이터가 끊겨도 `예상 (연결 끊김)` 모드로 이어서 안내할 수 있게 한다.
 */
data class TripSnapshot(
    val plan: TripPlan,
    val legIndex: Int = 0,
    val stopIndex: Int = 0,
    val segmentElapsedSec: Int = 0,
    val waitRemainingSec: Int = 0,
    val transferElapsedSec: Int = 0,
    val totalElapsedSec: Int = 0,
    val phase: NavPhase = NavPhase.WAITING_TRAIN,
    val mode: DataMode = DataMode.ESTIMATE,
    val lastSyncedAtMs: Long = 0L,
    val savedAtMs: Long = 0L,
)

/** 순수 Kotlin JSON 직렬화/역직렬화 (org.json 미사용 → JVM 단위 테스트 가능). */
object TripSnapshotCodec {

    fun encode(snapshot: TripSnapshot): String = MiniJson.stringify(
        mapOf(
            "version" to 1,
            "plan" to encodePlan(snapshot.plan),
            "legIndex" to snapshot.legIndex,
            "stopIndex" to snapshot.stopIndex,
            "segmentElapsedSec" to snapshot.segmentElapsedSec,
            "waitRemainingSec" to snapshot.waitRemainingSec,
            "transferElapsedSec" to snapshot.transferElapsedSec,
            "totalElapsedSec" to snapshot.totalElapsedSec,
            "phase" to snapshot.phase.name,
            "mode" to snapshot.mode.name,
            "lastSyncedAtMs" to snapshot.lastSyncedAtMs,
            "savedAtMs" to snapshot.savedAtMs,
        ),
    )

    fun decode(json: String): TripSnapshot? {
        val root = MiniJson.parseOrNull(json) as? Map<*, *> ?: return null
        val planMap = root.jsonObject("plan") ?: return null
        val plan = decodePlan(planMap) ?: return null
        val phase = runCatching { NavPhase.valueOf(root.jsonString("phase", NavPhase.WAITING_TRAIN.name)) }
            .getOrDefault(NavPhase.WAITING_TRAIN)
        val mode = runCatching { DataMode.valueOf(root.jsonString("mode", DataMode.ESTIMATE.name)) }
            .getOrDefault(DataMode.ESTIMATE)
        return TripSnapshot(
            plan = plan,
            legIndex = root.jsonInt("legIndex", 0).coerceAtLeast(0),
            stopIndex = root.jsonInt("stopIndex", 0).coerceAtLeast(0),
            segmentElapsedSec = root.jsonInt("segmentElapsedSec", 0).coerceAtLeast(0),
            waitRemainingSec = root.jsonInt("waitRemainingSec", 0).coerceAtLeast(0),
            transferElapsedSec = root.jsonInt("transferElapsedSec", 0).coerceAtLeast(0),
            totalElapsedSec = root.jsonInt("totalElapsedSec", 0).coerceAtLeast(0),
            phase = phase,
            mode = mode,
            lastSyncedAtMs = root.jsonLong("lastSyncedAtMs", 0L),
            savedAtMs = root.jsonLong("savedAtMs", 0L),
        )
    }

    fun encodePlan(plan: TripPlan): Map<String, Any?> = mapOf(
        "id" to plan.id,
        "title" to plan.title,
        "isPractice" to plan.isPractice,
        "createdAtMs" to plan.createdAtMs,
        "legs" to plan.legs.map { leg ->
            mapOf(
                "line" to leg.line.name,
                "directionLabel" to leg.directionLabel,
                "transferWalkMinutes" to leg.transferWalkMinutes,
                "transferFastCarDoor" to leg.transferFastCarDoor,
                "transferElevatorGuide" to leg.transferElevatorGuide,
                "transferNextTrainOffsetsSec" to leg.transferNextTrainOffsetsSec,
                "stops" to leg.stops.map { stop ->
                    mapOf(
                        "name" to stop.name,
                        "line" to stop.line.name,
                        "secondsFromPrevious" to stop.secondsFromPrevious,
                        "doorSide" to stop.doorSide.name,
                        "recommendedExit" to stop.recommendedExit,
                        "exitHasElevator" to stop.exitHasElevator,
                        "elevatorExit" to stop.elevatorExit,
                        "fastTransferCarDoor" to stop.fastTransferCarDoor,
                        "elevatorCarDoor" to stop.elevatorCarDoor,
                    )
                },
            )
        },
    )

    fun decodePlan(map: Map<*, *>): TripPlan? {
        val rawLegs = map.jsonArray("legs") ?: return null
        val legs = rawLegs.mapNotNull { item ->
            val legMap = item as? Map<*, *> ?: return@mapNotNull null
            val line = SubwayLine.fromName(legMap.jsonString("line")) ?: return@mapNotNull null
            val rawStops = legMap.jsonArray("stops") ?: return@mapNotNull null
            val stops = rawStops.mapNotNull { stopItem ->
                val stopMap = stopItem as? Map<*, *> ?: return@mapNotNull null
                val name = stopMap.jsonString("name")
                if (name.isEmpty()) return@mapNotNull null
                val stopLine = SubwayLine.fromName(stopMap.jsonString("line")) ?: line
                val door = DoorSide.fromName(stopMap.jsonString("doorSide")) ?: DoorSide.LEFT
                StationStop(
                    name = name,
                    line = stopLine,
                    secondsFromPrevious = stopMap.jsonInt("secondsFromPrevious", 0).coerceAtLeast(0),
                    doorSide = door,
                    recommendedExit = stopMap["recommendedExit"] as? String,
                    exitHasElevator = stopMap.jsonBool("exitHasElevator", false),
                    elevatorExit = stopMap["elevatorExit"] as? String,
                    fastTransferCarDoor = stopMap["fastTransferCarDoor"] as? String,
                    elevatorCarDoor = stopMap["elevatorCarDoor"] as? String,
                )
            }
            if (stops.isEmpty()) return@mapNotNull null
            val offsets = legMap.jsonArray("transferNextTrainOffsetsSec")
                ?.mapNotNull { (it as? Number)?.toInt() }
                ?.ifEmpty { null }
                ?: TripLeg.DEFAULT_TRAIN_OFFSETS_SEC
            TripLeg(
                line = line,
                stops = stops,
                directionLabel = legMap.jsonString("directionLabel"),
                transferWalkMinutes = legMap.jsonInt("transferWalkMinutes", 0).coerceAtLeast(0),
                transferFastCarDoor = legMap["transferFastCarDoor"] as? String,
                transferElevatorGuide = legMap["transferElevatorGuide"] as? String,
                transferNextTrainOffsetsSec = offsets,
            )
        }
        if (legs.isEmpty()) return null
        return TripPlan(
            id = map.jsonString("id"),
            title = map.jsonString("title"),
            legs = legs,
            isPractice = map.jsonBool("isPractice", false),
            createdAtMs = map.jsonLong("createdAtMs", 0L),
        )
    }
}

/** 진행 중 여정 1건을 KeyValueStore(SharedPreferences)에 저장/복원. */
class ActiveTripStore(private val store: com.subwayglass.app.util.KeyValueStore) {

    fun save(snapshot: TripSnapshot) {
        store.putString(KEY, TripSnapshotCodec.encode(snapshot))
    }

    fun load(): TripSnapshot? = store.getString(KEY)?.let { TripSnapshotCodec.decode(it) }

    fun clear() {
        store.remove(KEY)
    }

    companion object {
        const val KEY = "active_trip_snapshot_json"
    }
}
