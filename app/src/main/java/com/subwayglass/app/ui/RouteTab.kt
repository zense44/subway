package com.subwayglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subwayglass.app.data.LegSpec
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.SubwayLine
import com.subwayglass.app.nav.CountdownFormatter
import com.subwayglass.app.ui.theme.HudColors
import com.subwayglass.app.ui.theme.lineColor

@Composable
internal fun RouteTab(viewModel: SubwayViewModel, onStarted: () -> Unit) {
    var selectedLine by remember { mutableStateOf(SubwayLine.LINE7) }
    var fromStation by remember { mutableStateOf("도봉산") }
    var toStation by remember { mutableStateOf("건대입구") }
    val legs = remember { mutableStateListOf<LegSpec>() }

    val names = SeoulSubwayDataset.stationNames(selectedLine)
    val previewLeg = SeoulSubwayDataset.buildLeg(selectedLine, fromStation, toStation)
    val chainOk = legs.isEmpty() || legs.last().toStation == fromStation
    val prevDestination = legs.lastOrNull()?.toStation
    val prevOnLine = prevDestination != null && names.contains(prevDestination)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 14.dp),
    ) {
        item {
            HudSectionCard(
                title = "🧭 커스텀 경로 만들기",
                subtitle = "노선과 출발·도착 역을 고르면 내장 데이터 기준 정거장 수와 소요 시간을 계산해요. 환승 구간을 이어 붙이면 도보 시간과 첫 탑승 가능 열차까지 안내해요.",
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
                            onClick = {
                                selectedLine = line
                                val stationNames = SeoulSubwayDataset.stationNames(line)
                                fromStation = stationNames.first()
                                toStation = stationNames.getOrElse(stationNames.lastIndex) { stationNames.first() }
                            },
                            fontSizeSp = 11.5.sp,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LineBadge(line = selectedLine, short = false, fontSizeSp = 10.5.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(text = "출발역: $fromStation", color = HudColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    names.forEach { station ->
                        HudChip(
                            label = station,
                            selected = station == fromStation,
                            accent = HudColors.Green,
                            onClick = { fromStation = station },
                            fontSizeSp = 11.sp,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(text = "도착역: $toStation", color = HudColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    names.forEach { station ->
                        HudChip(
                            label = station,
                            selected = station == toStation,
                            accent = lineColor(selectedLine),
                            onClick = { toStation = station },
                            fontSizeSp = 11.sp,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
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
                            text = "출발역과 도착역을 서로 다르게 골라 주세요.",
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

                Spacer(Modifier.height(10.dp))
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
                            onClick = { fromStation = prevDestination },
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
                                val specs = legs.toList() + LegSpec(selectedLine, fromStation, toStation)
                                viewModel.startCustomTrip(specs)
                                onStarted()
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

        if (legs.isNotEmpty()) {
            item {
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
                            onClick = {
                                viewModel.startCustomTrip(legs.toList())
                                onStarted()
                            },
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
        }

        item {
            HudSectionCard(
                title = "🗺️ 내장 데이터",
                subtitle = "서울 주요 역 ${SeoulSubwayDataset.allStationNames().size}곳과 1·2·4·7·9호선·공항철도 구간 시간, 출구·빠른 환승·엘리베이터 힌트를 포함해요. 실시간 도착 조회는 홈 탭에서 역 이름을 입력해 확인하세요.",
                accent = HudColors.TextDim,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SeoulSubwayDataset.lines().forEach { line ->
                        LineBadge(line = line, short = false, fontSizeSp = 10.5.sp)
                    }
                }
            }
        }
    }
}
