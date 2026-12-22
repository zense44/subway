package com.subwayglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.subwayglass.app.data.AppSettings
import com.subwayglass.app.data.LiveArrival
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.TripPlan
import com.subwayglass.app.nav.CountdownFormatter
import com.subwayglass.app.ui.theme.HudColors
import com.subwayglass.app.util.Secrets
import kotlin.math.ceil

@Composable
internal fun HomeTab(
    viewModel: SubwayViewModel,
    session: NavSessionUi?,
    settings: AppSettings,
    onOpenOcr: () -> Unit,
    onOpenRouteTab: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 14.dp),
    ) {
        val currentSession = session
        if (currentSession != null) {
            item {
                val practiceControls: (@Composable () -> Unit)? = if (currentSession.isPractice) {
                    { PracticeControls(viewModel = viewModel) }
                } else {
                    null
                }
                NavigationHud(
                    session = currentSession,
                    settings = settings,
                    onSpeakStatus = { viewModel.speakStatusNow() },
                    onOpenOcr = onOpenOcr,
                    onResync = { viewModel.resyncNow() },
                    onBoardNextLeg = { viewModel.boardNextLegNow() },
                    onConfirmArrival = { viewModel.confirmArrival() },
                    onPreviousStation = { viewModel.stepToPreviousStation() },
                    onNextStation = { viewModel.skipToNextStation() },
                    onStop = { viewModel.stopSession() },
                    practiceControls = practiceControls,
                )
            }
        } else {
            item { LiveQueryCard(viewModel = viewModel, settings = settings, onOpenRouteTab = onOpenRouteTab) }
            item { SampleRoutesCard(viewModel = viewModel, onOpenRouteTab = onOpenRouteTab) }
        }
    }
}

@Composable
private fun LiveQueryCard(
    viewModel: SubwayViewModel,
    settings: AppSettings,
    onOpenRouteTab: () -> Unit,
) {
    val live by viewModel.liveQuery.collectAsStateWithLifecycle()
    // 한 역이면 실시간 도착 조회, 두 역('출발 도착')이면 길찾기 탭으로 바로 넘어간다.
    val submit: () -> Unit = {
        if (viewModel.submitLiveQuery()) {
            onOpenRouteTab()
        }
    }
    HudSectionCard(
        title = "🕒 실시간 도착 조회",
        subtitle = "역 이름 1개(예: 도봉산)를 넣으면 실시간 도착을 조회해요. '도봉산 가산디지털단지'처럼 쓰면 바로 길찾기로 넘어가요. API 키가 없거나 연결이 안 되면 예상 안내로 전환해요.",
        accent = HudColors.Sky,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HudField(
                value = live.stationInput,
                onValueChange = { viewModel.setLiveStationInput(it) },
                placeholder = "역 이름 1개, 또는 '출발 도착' 입력",
                imeAction = ImeAction.Search,
                onImeAction = submit,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            HudActionButton(
                text = if (live.isLoading) "조회 중…" else "조회",
                onClick = submit,
                enabled = !live.isLoading,
                accent = HudColors.Sky,
                filled = true,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (Secrets.isConfigured(settings.apiKey)) {
                HudBadge(text = "API 키 ${Secrets.mask(settings.apiKey)}", color = HudColors.Green)
            } else {
                HudBadge(text = "API 키 없음 · 예상 모드", color = HudColors.Amber)
            }
            if (live.isEstimateFallback) {
                Spacer(Modifier.width(6.dp))
                HudBadge(text = "예상", color = HudColors.Amber)
            }
        }
        if (!live.message.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = live.message.orEmpty(),
                color = if (live.isError) HudColors.Danger else HudColors.TextDim,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
            )
        }
        if (live.isEstimateFallback) {
            Spacer(Modifier.height(6.dp))
            EstimatePreview(stationName = live.lastQueriedStation.ifEmpty { live.stationInput.trim() })
        }
        if (live.arrivals.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            live.arrivals.take(8).forEach { arrival ->
                ArrivalRow(arrival = arrival)
            }
        }
    }
}

@Composable
private fun ArrivalRow(arrival: LiveArrival) {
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
        val line = arrival.line
        if (line != null) {
            LineBadge(line = line, short = false)
        } else {
            HudBadge(text = arrival.lineLabel, color = HudColors.Silver)
        }
        Spacer(Modifier.width(7.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = arrival.trainLineName.ifEmpty { arrival.direction },
                color = HudColors.Text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            val detail = listOf(arrival.arrivalMessage, arrival.currentLocation, "${arrival.destination}행")
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            Text(
                text = detail,
                color = HudColors.TextMuted,
                fontSize = 10.5.sp,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = CountdownFormatter.format(arrival.arrivalSeconds),
                color = HudColors.Green,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = "실시간",
                color = HudColors.Green,
                fontSize = 9.5.sp,
            )
        }
    }
}

@Composable
private fun EstimatePreview(stationName: String) {
    if (stationName.isBlank()) return
    val lines = SeoulSubwayDataset.lineNamesFor(stationName)
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.AmberBg)
            .border(1.dp, HudColors.Amber.copy(alpha = 0.4f), shape)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HudBadge(text = "예상", color = HudColors.Amber)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${stationName}역 내장 시간표 기준",
                color = HudColors.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(4.dp))
        if (lines.isEmpty()) {
            Text(
                text = "내장 데이터에 없는 역이에요. 주요 경로는 연습하기에서 미리 체험할 수 있어요.",
                color = HudColors.TextDim,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        } else {
            Text(
                text = "노선: ${lines.joinToString(", ") { it.label }} · 실시간 데이터가 아니라서 배차 간격 기준의 예상 안내만 보여줘요.",
                color = HudColors.TextDim,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun SampleRoutesCard(viewModel: SubwayViewModel, onOpenRouteTab: () -> Unit) {
    val routes = SeoulSubwayDataset.sampleRoutes()
    HudSectionCard(
        title = "🚇 바로 출발",
        subtitle = "도봉산 출발 대표 경로. 출발은 실시간/예상 안내를 시작하고, 연습은 고른 속도로 미리 달려 봐요.",
        accent = HudColors.Green,
    ) {
        routes.forEach { route ->
            SampleRouteRow(
                route = route,
                onStart = { viewModel.startLiveTrip(route) },
                onPractice = {
                    viewModel.selectPracticeRoute(route.id)
                    viewModel.startPractice(route)
                },
            )
            Spacer(Modifier.height(8.dp))
        }
        HudActionButton(
            text = "🧭 길찾기에서 출발·도착 검색",
            onClick = onOpenRouteTab,
            accent = HudColors.Sky,
            fontSizeSp = 12.sp,
        )
    }
}

@Composable
private fun SampleRouteRow(route: TripPlan, onStart: () -> Unit, onPractice: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Glass)
            .border(1.dp, HudColors.Border, shape)
            .padding(10.dp),
    ) {
        Text(
            text = route.title,
            color = HudColors.Text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            route.legs.forEachIndexed { index, leg ->
                LineBadge(line = leg.line, short = true)
                if (index != route.legs.lastIndex) {
                    Text(
                        text = " → ",
                        color = HudColors.TextMuted,
                        fontSize = 11.sp,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${route.totalStops}정거장 · 약 ${estimatedMinutes(route)}분",
                color = HudColors.TextDim,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HudActionButton(
                text = "출발",
                onClick = onStart,
                accent = HudColors.Green,
                filled = true,
                fontSizeSp = 12.sp,
            )
            HudActionButton(
                text = "연습",
                onClick = onPractice,
                accent = HudColors.Sky,
                fontSizeSp = 12.sp,
            )
        }
    }
}

internal fun estimatedMinutes(route: TripPlan): Int {
    val seconds = route.totalRideSeconds + route.totalTransferWalkSeconds
    return ceil(seconds / 60.0).toInt().coerceAtLeast(1)
}

@Composable
internal fun PracticeControls(viewModel: SubwayViewModel) {
    val practice by viewModel.practiceUi.collectAsStateWithLifecycle()
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Glass)
            .border(1.dp, HudColors.Border, shape)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "연습 속도",
                color = HudColors.TextDim,
                fontSize = 11.5.sp,
                modifier = Modifier.width(62.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 5, 15).forEach { speedOption ->
                    HudChip(
                        label = "${speedOption}x",
                        selected = practice.speed == speedOption,
                        accent = HudColors.Sky,
                        onClick = { viewModel.setPracticeSpeed(speedOption) },
                        fontSizeSp = 11.5.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        HudToggleRow(
            title = "연결 끊김 테스트",
            description = "켜면 지금 바로 예상 (연결 끊김) 모드로 전환해 오프라인 안내를 시험해요.",
            checked = practice.offlineTest,
            onCheckedChange = { viewModel.setPracticeOfflineTest(it) },
        )
        Spacer(Modifier.height(4.dp))
        HudActionButton(
            text = "↻ 연습 다시 시작",
            onClick = { viewModel.startPractice() },
            accent = HudColors.Sky,
            fontSizeSp = 12.sp,
        )
    }
}
