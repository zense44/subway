package com.subwayglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subwayglass.app.data.LegSpec
import com.subwayglass.app.data.RouteOption
import com.subwayglass.app.data.RoutePreference
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.SubwayLine
import com.subwayglass.app.data.SubwayRouter
import com.subwayglass.app.nav.CountdownFormatter
import com.subwayglass.app.ui.theme.HudColors
import com.subwayglass.app.ui.theme.lineColor

private enum class RouteMode { AUTO, DIRECT }

private enum class PickerTarget { FROM, TO, DIRECT_FROM, DIRECT_TO }

private val QUICK_EXAMPLES: List<Pair<String, String>> = listOf(
    "도봉산" to "강남",
    "연천" to "서울역",
    "별내" to "잠실",
    "검단호수공원" to "강남",
    "운정중앙" to "서울역",
    "수서" to "동탄",
    "김포공항" to "인천공항1터미널",
    "관악산" to "신림",
    "사당" to "판교",
    "인천" to "수원",
    "춘천" to "청량리",
)

@Composable
internal fun RouteTab(viewModel: SubwayViewModel, onStarted: () -> Unit) {
    var mode by remember { mutableStateOf(RouteMode.AUTO) }

    // 자동 길찾기 상태
    var fromStation by remember { mutableStateOf("도봉산") }
    var toStation by remember { mutableStateOf("강남") }
    val plan = remember(fromStation, toStation) {
        if (fromStation == toStation) null else SubwayRouter.plan(fromStation, toStation)
    }

    // 직접 구간 만들기 상태 (v1.0.0 커스텀 경로 만들기 유지)
    var directLine by remember { mutableStateOf(SubwayLine.LINE7) }
    var directFrom by remember { mutableStateOf("도봉산") }
    var directTo by remember { mutableStateOf("건대입구") }
    val legs = remember { mutableStateListOf<LegSpec>() }

    var pickerTarget by remember { mutableStateOf<PickerTarget?>(null) }

    fun startOption(option: RouteOption, practice: Boolean) {
        val trip = SeoulSubwayDataset.buildTrip(
            id = "route-${System.currentTimeMillis()}",
            title = "${fromStation} → ${toStation}",
            specs = option.specs,
            isPractice = practice,
        ) ?: return
        if (practice) {
            viewModel.startPractice(trip)
        } else {
            viewModel.startLiveTrip(trip)
        }
        onStarted()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 14.dp),
        ) {
            item {
                HudSectionCard(
                    title = "🧭 수도권 전 노선 길찾기",
                    subtitle = "출발역·도착역을 이름이나 초성(ㅊㄷ·ㄱㄴ)으로 검색하면 24개 노선 전체에서 최소 시간·최소 환승 경로를 찾아요. 역 이름 아래 배지는 그 역을 지나는 모든 노선이에요.",
                    accent = HudColors.Sky,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudChip(
                            label = "🧭 자동 길찾기",
                            selected = mode == RouteMode.AUTO,
                            accent = HudColors.Sky,
                            onClick = { mode = RouteMode.AUTO },
                            fontSizeSp = 11.5.sp,
                        )
                        HudChip(
                            label = "🛠️ 직접 구간 만들기",
                            selected = mode == RouteMode.DIRECT,
                            accent = HudColors.Sky,
                            onClick = { mode = RouteMode.DIRECT },
                            fontSizeSp = 11.5.sp,
                        )
                    }

                    if (mode == RouteMode.AUTO) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StationSelectorBox(
                                label = "출발역",
                                station = fromStation,
                                accent = HudColors.Green,
                                modifier = Modifier.weight(1f),
                                onClick = { pickerTarget = PickerTarget.FROM },
                            )
                            Spacer(Modifier.width(5.dp))
                            HudActionButton(
                                text = "⇄",
                                onClick = {
                                    val tmp = fromStation
                                    fromStation = toStation
                                    toStation = tmp
                                },
                                accent = HudColors.Sky,
                                fontSizeSp = 14.sp,
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        StationSelectorBox(
                            label = "도착역",
                            station = toStation,
                            accent = HudColors.Sky,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { pickerTarget = PickerTarget.TO },
                        )
                        Spacer(Modifier.height(9.dp))
                        Text(
                            text = "빠른 예시",
                            color = HudColors.TextMuted,
                            fontSize = 10.5.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            QUICK_EXAMPLES.forEach { (from, to) ->
                                HudChip(
                                    label = "$from→$to",
                                    selected = fromStation == from && toStation == to,
                                    accent = HudColors.Green,
                                    onClick = {
                                        fromStation = from
                                        toStation = to
                                    },
                                    fontSizeSp = 10.5.sp,
                                )
                            }
                        }
                    }
                }
            }

            if (mode == RouteMode.AUTO) {
                if (fromStation == toStation) {
                    item {
                        HudSectionCard(
                            title = "출발역과 도착역을 골라 주세요",
                            subtitle = "서로 다른 두 역을 고르면 경로를 계산해요.",
                            accent = HudColors.Amber,
                        ) {}
                    }
                } else if (plan == null) {
                    item {
                        HudSectionCard(
                            title = "경로를 찾지 못했어요",
                            subtitle = "두 역이 내장 노선 그래프로 이어져 있는지 확인해 주세요.",
                            accent = HudColors.Amber,
                        ) {}
                    }
                } else {
                    items(plan.alternatives.size) { index ->
                        val option = plan.alternatives[index]
                        val isFastest = option.preference == RoutePreference.FASTEST
                        RouteOptionCard(
                            option = option,
                            isFastest = isFastest,
                            fastest = plan.fastest,
                            onStart = { startOption(option, practice = false) },
                            onPractice = { startOption(option, practice = true) },
                        )
                    }
                }

                item {
                    HudSectionCard(
                        title = "🗂️ 내장 데이터 범위",
                        subtitle = "24개 노선 · ${SeoulSubwayDataset.stationCount()}개 역 · 2026-12 공공데이터 기준(서울교통공사 시각표·서울 열린데이터광장·국토교통부 표준데이터, 노선도 교차검증). GTX-A는 운정중앙~서울역 / 수서~동탄 두 구간으로 분리 운행 중이고, 경춘선 광운대(평일 1일 2회)·수인분당선 청량리(평일 9회)는 배차가 길어요. 출구·엘리베이터·문 방향·빠른 환승 힌트는 v1.0.0 주요 역만 수기 데이터이고 나머지 역은 기본값(1번 출구·왼쪽)이에요.",
                        accent = HudColors.TextDim,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            SeoulSubwayDataset.lines().forEach { line ->
                                LineBadge(line = line, short = false, fontSizeSp = 9.5.sp)
                            }
                        }
                    }
                }
            } else {
                item {
                    DirectBuilderCard(
                        selectedLine = directLine,
                        onSelectLine = { line ->
                            directLine = line
                            val names = SeoulSubwayDataset.stationNames(line)
                            if (names.isNotEmpty()) {
                                directFrom = names.first()
                                directTo = names.last()
                            }
                        },
                        fromStation = directFrom,
                        toStation = directTo,
                        onPickFrom = { pickerTarget = PickerTarget.DIRECT_FROM },
                        onPickTo = { pickerTarget = PickerTarget.DIRECT_TO },
                        onUsePrevDestination = { prev -> directFrom = prev },
                        legs = legs,
                        onStartSpecs = { specs ->
                            viewModel.startCustomTrip(specs)
                            onStarted()
                        },
                    )
                }
                if (legs.isNotEmpty()) {
                    item {
                        AddedLegsCard(
                            legs = legs,
                            onStartSpecs = { specs ->
                                viewModel.startCustomTrip(specs)
                                onStarted()
                            },
                        )
                    }
                }
            }
        }

        val target = pickerTarget
        if (target != null) {
            SearchableStationPicker(
                title = when (target) {
                    PickerTarget.FROM -> "출발역 선택"
                    PickerTarget.TO -> "도착역 선택"
                    PickerTarget.DIRECT_FROM -> "구간 출발역 선택 (${directLine.label})"
                    PickerTarget.DIRECT_TO -> "구간 도착역 선택 (${directLine.label})"
                },
                allowedLines = when (target) {
                    PickerTarget.DIRECT_FROM, PickerTarget.DIRECT_TO -> setOf(directLine)
                    else -> null
                },
                onPick = { picked ->
                    when (target) {
                        PickerTarget.FROM -> fromStation = picked
                        PickerTarget.TO -> toStation = picked
                        PickerTarget.DIRECT_FROM -> directFrom = picked
                        PickerTarget.DIRECT_TO -> directTo = picked
                    }
                    pickerTarget = null
                },
                onDismiss = { pickerTarget = null },
            )
        }
    }
}

@Composable
private fun StationSelectorBox(
    label: String,
    station: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(HudColors.Glass)
            .border(1.dp, accent.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Text(text = "$label · 눌러서 검색", color = HudColors.TextMuted, fontSize = 10.sp)
        Spacer(Modifier.height(3.dp))
        Text(
            text = station,
            color = HudColors.Text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SeoulSubwayDataset.lineNamesFor(station).forEach { line ->
                LineBadge(line = line, short = true, fontSizeSp = 9.5.sp)
            }
        }
    }
}

@Composable
private fun RouteOptionCard(
    option: RouteOption,
    isFastest: Boolean,
    fastest: RouteOption,
    onStart: () -> Unit,
    onPractice: () -> Unit,
) {
    val accent = if (isFastest) HudColors.Green else HudColors.Sky
    val title = when (option.preference) {
        RoutePreference.FASTEST -> "⚡ 최소 시간 경로"
        RoutePreference.MIN_TRANSFER -> "🔁 최소 환승 경로"
    }
    val diffText = if (!isFastest) {
        if (option.transferCount < fastest.transferCount) {
            "최소 시간 경로보다 환승 ${fastest.transferCount - option.transferCount}회 적음"
        } else {
            "환승은 같고 시간이 조금 더 걸려요"
        }
    } else if (fastest.signature != option.signature) {
        "가장 빠른 경로예요"
    } else {
        "최소 시간이면서 환승도 가장 적어요"
    }

    HudSectionCard(
        title = title,
        subtitle = "약 ${option.totalMinutes}분 · ${option.totalStops}정거장 · 환승 ${option.transferCount}회 · $diffText",
        accent = accent,
    ) {
        option.legs.forEachIndexed { idx, leg ->
            Row(verticalAlignment = Alignment.Top) {
                LineBadge(line = leg.line, short = false, fontSizeSp = 9.5.sp)
                Spacer(Modifier.width(7.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${leg.fromStation} → ${leg.toStation}",
                        color = HudColors.Text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${leg.stopCount}정거장 · ${CountdownFormatter.formatKoreanApprox(leg.rideSeconds)} · ${leg.directionLabel}",
                        color = HudColors.TextDim,
                        fontSize = 10.5.sp,
                    )
                    if (!leg.note.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "⚠️ ${leg.note}",
                            color = HudColors.Amber,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                        )
                    }
                }
            }
            if (idx < option.legs.lastIndex) {
                val next = option.legs[idx + 1]
                val walkSec = SeoulSubwayDataset.transferSeconds(leg.toStation, leg.line, next.line) ?: 240
                val hint = SeoulSubwayDataset.transferHint(leg.toStation, leg.line, next.line)
                val transferText = if (leg.line == next.line) {
                    "↻ ${leg.toStation}에서 같은 호선 열차 변경"
                } else {
                    val walkMin = ((walkSec + 30) / 60).coerceAtLeast(1)
                    val fast = hint?.fastCarDoor?.let { " · 빠른 환승 $it" }.orEmpty()
                    "↪ ${leg.toStation} 환승 · 도보 ${walkMin}분$fast"
                }
                Text(
                    text = transferText,
                    color = HudColors.Amber,
                    fontSize = 10.5.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 5.dp, bottom = 6.dp),
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigHudButton(
                text = "🚇 이 경로로 바로 출발",
                accent = accent,
                filled = true,
                fontSize = 12.5.sp,
                heightDp = 44,
                modifier = Modifier.weight(1f),
                onClick = onStart,
            )
            HudActionButton(
                text = "▶ 연습",
                onClick = onPractice,
                accent = HudColors.Sky,
                fontSizeSp = 12.sp,
            )
        }
    }
}

@Composable
private fun DirectBuilderCard(
    selectedLine: SubwayLine,
    onSelectLine: (SubwayLine) -> Unit,
    fromStation: String,
    toStation: String,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    onUsePrevDestination: (String) -> Unit,
    legs: MutableList<LegSpec>,
    onStartSpecs: (List<LegSpec>) -> Unit,
) {
    val previewLeg = SeoulSubwayDataset.buildLeg(selectedLine, fromStation, toStation)
    val chainOk = legs.isEmpty() || legs.last().toStation == fromStation
    val prevDestination = legs.lastOrNull()?.toStation
    val lineNames = SeoulSubwayDataset.stationNames(selectedLine)
    val prevOnLine = prevDestination != null && lineNames.contains(prevDestination)

    HudSectionCard(
        title = "🛠️ 직접 구간 만들기",
        subtitle = "노선을 고르고 출발·도착 역을 검색해 구간을 이어 붙여요. 환승 구간을 추가하면 도보 시간과 첫 탑승 가능 열차까지 안내해요.",
        accent = HudColors.Sky,
    ) {
        Text(text = "노선", color = HudColors.TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SeoulSubwayDataset.lines().forEach { line ->
                HudChip(
                    label = line.label,
                    selected = selectedLine == line,
                    accent = lineColor(line),
                    onClick = { onSelectLine(line) },
                    fontSizeSp = 11.sp,
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StationSelectorBox(
                label = "구간 출발역",
                station = fromStation,
                accent = HudColors.Green,
                modifier = Modifier.weight(1f),
                onClick = onPickFrom,
            )
            Spacer(Modifier.width(5.dp))
            StationSelectorBox(
                label = "구간 도착역",
                station = toStation,
                accent = lineColor(selectedLine),
                modifier = Modifier.weight(1f),
                onClick = onPickTo,
            )
        }
        Spacer(Modifier.height(9.dp))

        val previewShape = RoundedCornerShape(10.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(previewShape)
                .background(HudColors.Glass)
                .border(1.dp, HudColors.Border, previewShape)
                .padding(10.dp),
        ) {
            if (previewLeg == null) {
                Text(
                    text = "출발역과 도착역을 서로 다르게 골라 주세요. (${selectedLine.label} 안의 역)",
                    color = HudColors.Amber,
                    fontSize = 12.sp,
                )
            } else {
                Text(
                    text = "${previewLeg.boardingStation.name} → ${previewLeg.alightingStation.name}",
                    color = HudColors.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${previewLeg.stopCount}정거장 · 구간 ${CountdownFormatter.formatKoreanExact(previewLeg.rideSeconds)} · ${previewLeg.directionLabel}",
                    color = HudColors.TextDim,
                    fontSize = 11.5.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "내리는 문: ${previewLeg.alightingStation.doorSide.label} · 추천 출구: ${previewLeg.alightingStation.recommendedExit ?: "-"}",
                    color = HudColors.TextMuted,
                    fontSize = 11.sp,
                )
            }
        }

        Spacer(Modifier.height(9.dp))
        if (!chainOk && prevDestination != null) {
            Text(
                text = "이어 붙이려면 이전 구간 도착역($prevDestination)에서 다음 구간이 시작돼야 해요.",
                color = HudColors.Amber,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
            Spacer(Modifier.height(5.dp))
            if (prevOnLine) {
                HudActionButton(
                    text = "출발역을 $prevDestination(으)로 맞추기",
                    onClick = { prevDestination?.let(onUsePrevDestination) },
                    accent = HudColors.Amber,
                    fontSizeSp = 11.5.sp,
                )
                Spacer(Modifier.height(6.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HudActionButton(
                text = "＋ 구간 추가",
                onClick = {
                    if (previewLeg != null && chainOk) {
                        legs.add(LegSpec(selectedLine, fromStation, toStation))
                    }
                },
                enabled = previewLeg != null && chainOk,
                accent = HudColors.Sky,
                fontSizeSp = 12.sp,
            )
            HudActionButton(
                text = "🚇 이 구간으로 바로 출발",
                onClick = {
                    if (previewLeg != null && chainOk) {
                        onStartSpecs(legs.toList() + LegSpec(selectedLine, fromStation, toStation))
                    }
                },
                enabled = previewLeg != null && chainOk,
                accent = HudColors.Green,
                filled = true,
                fontSizeSp = 12.sp,
            )
        }
    }
}

@Composable
private fun AddedLegsCard(
    legs: MutableList<LegSpec>,
    onStartSpecs: (List<LegSpec>) -> Unit,
) {
    HudSectionCard(
        title = "추가한 구간 ${legs.size}개",
        subtitle = "모두 이어지면 한 번에 출발할 수 있어요.",
        accent = HudColors.Text,
    ) {
        legs.forEachIndexed { index, leg ->
            val shape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(shape)
                    .background(HudColors.Glass)
                    .border(1.dp, HudColors.Border, shape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LineBadge(line = leg.line, short = false, fontSizeSp = 10.sp)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "${leg.fromStation} → ${leg.toStation}",
                    color = HudColors.Text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "삭제",
                    color = HudColors.Danger,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { legs.removeAt(index) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigHudButton(
                text = "🚇 ${legs.size}구간 출발",
                accent = HudColors.Green,
                filled = true,
                fontSize = 12.5.sp,
                heightDp = 44,
                modifier = Modifier.weight(1f),
                onClick = { onStartSpecs(legs.toList()) },
            )
            HudActionButton(
                text = "🧹 비우기",
                onClick = { legs.clear() },
                accent = HudColors.Danger,
                fontSizeSp = 12.sp,
            )
        }
    }
}

