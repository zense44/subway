package com.subwayglass.app.data

import java.util.PriorityQueue

/** 길찾기 결과 종류. */
enum class RoutePreference(val label: String) {
    FASTEST("최소 시간"),
    MIN_TRANSFER("최소 환승"),
}

/** 추천 경로의 한 구간(한 노선 탑승). */
data class RouteLeg(
    val line: SubwayLine,
    val fromStation: String,
    val toStation: String,
    /** 탑승역~하차역 정차역 id 목록(양 끝 포함). */
    val stops: List<String>,
    val rideSeconds: Int,
    val directionLabel: String,
    /** 주의 안내(예: 평일 1일 2회 구간, 같은 1호선 열차 변경). 없으면 null. */
    val note: String? = null,
) {
    val stopCount: Int get() = (stops.size - 1).coerceAtLeast(0)
    val spec: LegSpec get() = LegSpec(line, fromStation, toStation)
}

/** 출발→도착 추천 경로 한 개(최소 시간 또는 최소 환승). */
data class RouteOption(
    val preference: RoutePreference,
    val legs: List<RouteLeg>,
    val transferWalkSeconds: Int,
    val rideSeconds: Int,
) {
    val transferCount: Int get() = (legs.size - 1).coerceAtLeast(0)
    val totalStops: Int get() = legs.sumOf { it.stopCount }
    val totalSeconds: Int
        get() = rideSeconds + transferWalkSeconds + transferCount * SubwayRouter.TRANSFER_WAIT_SEC
    val totalMinutes: Int get() = ((totalSeconds + 59) / 60).coerceAtLeast(1)
    val specs: List<LegSpec> get() = legs.map { it.spec }
    val signature: String
        get() = legs.joinToString(">") { "${it.line.name}:${it.fromStation}:${it.toStation}" }
}

/** 길찾기 결과: 항상 최소 시간 경로가 있고, 최소 환승 경로가 다르면 함께 갖는다. */
data class RoutePlan(
    val fromStation: String,
    val toStation: String,
    val fastest: RouteOption,
    val minTransfer: RouteOption,
) {
    /** 최소 환승이 최소 시간과 다른 경로일 때만 둘 다 돌려준다. */
    val alternatives: List<RouteOption>
        get() = if (minTransfer.signature != fastest.signature) listOf(fastest, minTransfer) else listOf(fastest)
}

/**
 * 수도권 전철 전체 네트워크 길찾기 — (역, 노선) 상태 위의 Dijkstra.
 *
 * 어떤 출발역 → 도착역이든 환승 0·1·2·3회 이상 자유롭게 계산하고,
 * `최소 시간`(구간 시간 + 환승 도보 + 환승당 평균 대기 2분)과
 * `최소 환승`(환승 횟수 우선, 같으면 시간)을 각각 구한다.
 *
 * 하루 몇 회만 다니는 구간(경춘선 광운대, 수인분당선 청량리)은 노선 소속은 유지하되
 * 탐색 비용에 큰 대기 페널티를 넣어, 일반 열차로 가는 경로가 먼저 추천되게 한다.
 * 1호선 광명·서동탄 셔틀과 구로 경인↔경부는 같은 1호선이라도 열차를 바꿔야 하므로
 * 구간을 나눠 표시한다.
 */
object SubwayRouter {

    /** 환승 1회당 평균 대기 시간으로 잡는 값(초). */
    const val TRANSFER_WAIT_SEC = 120

    private const val MIN_TRANSFER_BIG = 1_000_000L
    private const val SAME_LINE_CHANGE_NOTE = "같은 1호선 갈아타기(열차 변경)"

    private data class State(val station: String, val line: SubwayLine)

    private data class Incoming(
        val prev: State,
        val isTransfer: Boolean,
        val seconds: Int,
        val restrictedNote: String?,
    )

    private data class QueueNode(val state: State, val cost: Long) : Comparable<QueueNode> {
        override fun compareTo(other: QueueNode): Int = cost.compareTo(other.cost)
    }

    /** 출발역 → 도착역 추천 경로. 같은 역이거나 없는 역이면 null. */
    fun plan(fromStation: String, toStation: String): RoutePlan? {
        val from = SeoulSubwayDataset.resolveStationId(fromStation) ?: return null
        val to = SeoulSubwayDataset.resolveStationId(toStation) ?: return null
        if (from == to) return null
        val fastest = find(from, to, minimizeTransfers = false) ?: return null
        val minTransfer = find(from, to, minimizeTransfers = true) ?: fastest
        return RoutePlan(from, to, fastest, minTransfer)
    }

    private fun find(from: String, to: String, minimizeTransfers: Boolean): RouteOption? {
        val startLines = SeoulSubwayDataset.lineNamesFor(from)
        if (startLines.isEmpty()) return null

        val dist = HashMap<State, Long>()
        val incoming = HashMap<State, Incoming>()
        val queue = PriorityQueue<QueueNode>()

        for (line in startLines) {
            val s = State(from, line)
            dist[s] = 0L
            queue.add(QueueNode(s, 0L))
        }

        var goal: State? = null
        while (queue.isNotEmpty()) {
            val node = queue.poll()
            val state = node.state
            if (node.cost > (dist[state] ?: Long.MAX_VALUE)) continue
            if (state.station == to) {
                goal = state
                break
            }

            // 같은 노선 안에서 한 역 이동
            for ((nextStation, seconds) in SeoulSubwayDataset.neighborsOf(state.line, state.station)) {
                val restricted = SeoulSubwayDataset.restrictedInfo(state.line, state.station, nextStation)
                val penalty = restricted?.penaltySeconds ?: 0
                val next = State(nextStation, state.line)
                val nextCost = node.cost + seconds + penalty
                if (nextCost < (dist[next] ?: Long.MAX_VALUE)) {
                    dist[next] = nextCost
                    incoming[next] = Incoming(
                        prev = state,
                        isTransfer = false,
                        seconds = seconds,
                        restrictedNote = restricted?.note,
                    )
                    queue.add(QueueNode(next, nextCost))
                }
            }

            // 같은 역에서 다른 노선으로 환승
            for (nextLine in SeoulSubwayDataset.lineNamesFor(state.station)) {
                if (nextLine == state.line) continue
                val walk = SeoulSubwayDataset.transferSeconds(state.station, state.line, nextLine) ?: continue
                val next = State(state.station, nextLine)
                val nextCost = if (minimizeTransfers) {
                    node.cost + MIN_TRANSFER_BIG + walk
                } else {
                    node.cost + walk + TRANSFER_WAIT_SEC
                }
                if (nextCost < (dist[next] ?: Long.MAX_VALUE)) {
                    dist[next] = nextCost
                    incoming[next] = Incoming(
                        prev = state,
                        isTransfer = true,
                        seconds = walk,
                        restrictedNote = null,
                    )
                    queue.add(QueueNode(next, nextCost))
                }
            }
        }

        val end = goal ?: return null

        // 경로 역추적
        val statesRev = ArrayList<State>()
        val incomingRev = ArrayList<Incoming>()
        var cursor: State? = end
        while (cursor != null) {
            statesRev.add(cursor)
            val inc = incoming[cursor] ?: break
            incomingRev.add(inc)
            cursor = inc.prev
        }
        statesRev.reverse()
        incomingRev.reverse()
        if (statesRev.isEmpty()) return null

        // 상태 나열을 구간(leg)으로 합치기
        val legs = ArrayList<RouteLeg>()
        var currentLine = statesRev[0].line
        var legStart = statesRev[0].station
        val stops = ArrayList<String>()
        stops.add(statesRev[0].station)
        var rideSeconds = 0
        var legNote: String? = null
        var walkTotal = 0

        for (i in incomingRev.indices) {
            val inc = incomingRev[i]
            val target = statesRev[i + 1]
            if (inc.isTransfer) {
                walkTotal += inc.seconds
                legs.add(
                    RouteLeg(
                        line = currentLine,
                        fromStation = legStart,
                        toStation = inc.prev.station,
                        stops = stops.toList(),
                        rideSeconds = rideSeconds,
                        directionLabel = "${inc.prev.station} 방면",
                        note = legNote,
                    ),
                )
                currentLine = target.line
                legStart = target.station
                stops.clear()
                stops.add(target.station)
                rideSeconds = 0
                legNote = null
            } else {
                stops.add(target.station)
                rideSeconds += inc.seconds
                if (inc.restrictedNote != null) legNote = inc.restrictedNote
            }
        }
        legs.add(
            RouteLeg(
                line = currentLine,
                fromStation = legStart,
                toStation = statesRev.last().station,
                stops = stops.toList(),
                rideSeconds = rideSeconds,
                directionLabel = "${statesRev.last().station} 방면",
                note = legNote,
            ),
        )

        // 1호선 같은 노선 안에서 열차를 바꿔야 하는 지점(광명·서동탄 셔틀, 구로 경인↔경부) 분할
        val finalLegs = ArrayList<RouteLeg>()
        for (leg in legs) {
            if (leg.line != SubwayLine.LINE1 || leg.stops.size < 3) {
                finalLegs.add(leg)
                continue
            }
            val cuts = ArrayList<Int>()
            for (i in 1 until leg.stops.size - 1) {
                if (isLine1TrainChange(leg.stops[i], leg.stops[i - 1], leg.stops[i + 1])) cuts.add(i)
            }
            if (cuts.isEmpty()) {
                finalLegs.add(leg)
                continue
            }
            val bounds: List<Int> = cuts + (leg.stops.size - 1)
            var startIdx = 0
            var partNo = 0
            for (endIdx in bounds) {
                val seg = leg.stops.subList(startIdx, endIdx + 1).toList()
                val isLast = endIdx == leg.stops.size - 1
                val partNote = when {
                    partNo == 0 && isLast -> leg.note
                    partNo == 0 -> leg.note ?: SAME_LINE_CHANGE_NOTE
                    else -> SAME_LINE_CHANGE_NOTE
                }
                finalLegs.add(
                    leg.copy(
                        fromStation = seg.first(),
                        toStation = seg.last(),
                        stops = seg,
                        rideSeconds = segmentSeconds(seg),
                        directionLabel = "${seg.last()} 방면",
                        note = partNote,
                    ),
                )
                startIdx = endIdx
                partNo++
            }
        }

        return RouteOption(
            preference = if (minimizeTransfers) RoutePreference.MIN_TRANSFER else RoutePreference.FASTEST,
            legs = finalLegs,
            transferWalkSeconds = walkTotal,
            rideSeconds = finalLegs.sumOf { it.rideSeconds },
        )
    }

    private fun isLine1TrainChange(junction: String, prev: String, next: String): Boolean = when (junction) {
        // 경인선(구일 방면)과 경부선(가산디지털단지 방면)은 구로에서 열차를 바꿔야 한다.
        "구로" -> (prev == "구일" && next == "가산디지털단지") || (prev == "가산디지털단지" && next == "구일")
        // 광명 셔틀은 금천구청 착발
        "금천구청" -> prev == "광명" || next == "광명"
        // 서동탄 셔틀은 병점 착발
        "병점" -> prev == "서동탄" || next == "서동탄"
        else -> false
    }

    private fun segmentSeconds(stops: List<String>): Int {
        var total = 0
        for (i in 0 until stops.size - 1) {
            total += SeoulSubwayDataset.neighborsOf(SubwayLine.LINE1, stops[i])
                .firstOrNull { it.first == stops[i + 1] }?.second ?: 0
        }
        return total
    }
}
