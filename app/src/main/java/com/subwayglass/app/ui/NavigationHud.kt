package com.subwayglass.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subwayglass.app.data.AppSettings
import com.subwayglass.app.data.DoorSide
import com.subwayglass.app.data.SubwayLine
import com.subwayglass.app.nav.CountdownFormatter
import com.subwayglass.app.nav.DataMode
import com.subwayglass.app.nav.NavPhase
import com.subwayglass.app.nav.NavSnapshot
import com.subwayglass.app.nav.StatusReadout
import com.subwayglass.app.ui.theme.HudColors
import com.subwayglass.app.ui.theme.lineColor

/**
 * 진행 중 여정 HUD.
 * - 큰 카운트다운(초 단위) · 남은 정거장 · 노선 스트립
 * - 1정거장 전 주황 테두리 점멸, 도착 시 `내리세요!` 카드 플래시
 * - 환승 도보·첫 탑승 가능 열차, 내리는 문·빠른 환승·출구·엘리베이터
 * - `몇 정거장?` 큰 버튼, 표지판 OCR 버튼
 */
@Composable
internal fun NavigationHud(
    session: NavSessionUi,
    settings: AppSettings,
    onSpeakStatus: () -> Unit,
    onOpenOcr: () -> Unit,
    onResync: () -> Unit,
    onBoardNextLeg: () -> Unit,
    onConfirmArrival: () -> Unit,
    onPreviousStation: () -> Unit,
    onNextStation: () -> Unit,
    onStop: () -> Unit,
    practiceControls: (@Composable () -> Unit)? = null,
) {
    val snapshot = session.snapshot
    val fs = settings.fontScale
    val sz: (Float) -> TextUnit = { base -> fs.scaled(base).sp }

    val pulseTransition = rememberInfiniteTransition(label = "subwayAlertPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "subwayAlertPulseAlpha",
    )

    val alerting = snapshot.phase == NavPhase.ONE_STOP_BEFORE || snapshot.phase == NavPhase.ARRIVED
    val borderColor = when (snapshot.phase) {
        NavPhase.ONE_STOP_BEFORE -> HudColors.Amber.copy(alpha = pulseAlpha)
        NavPhase.ARRIVED -> lerp(HudColors.Danger, HudColors.Green, pulseAlpha)
        else -> if (snapshot.mode == DataMode.LIVE) HudColors.Green.copy(alpha = 0.35f) else HudColors.Border
    }
    val borderWidth = if (alerting) 5.dp else 1.dp
    val frameShape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(frameShape)
            .border(borderWidth, borderColor, frameShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ModeRow(session = session, sz = sz, onResync = onResync)
        CountdownCard(session = session, sz = sz)
        if (snapshot.phase != NavPhase.COMPLETED) {
            StationJumpRow(
                snapshot = snapshot,
                sz = sz,
                onPreviousStation = onPreviousStation,
                onNextStation = onNextStation,
            )
        }
        when (snapshot.phase) {
            NavPhase.ONE_STOP_BEFORE -> OneStopBanner(snapshot = snapshot, pulseAlpha = pulseAlpha, sz = sz)
            NavPhase.ARRIVED -> ArrivedCard(
                snapshot = snapshot,
                pulseAlpha = pulseAlpha,
                sz = sz,
                onConfirmArrival = onConfirmArrival,
            )
            NavPhase.TRANSFER -> TransferCard(
                snapshot = snapshot,
                accessibilityFirst = settings.accessibilityElevatorFirst,
                sz = sz,
                isPractice = session.isPractice,
                onBoardNextLeg = onBoardNextLeg,
            )
            NavPhase.COMPLETED -> CompletedCard(
                snapshot = snapshot,
                sz = sz,
                onStop = onStop,
            )
            else -> Unit
        }
        if (snapshot.phase != NavPhase.COMPLETED) {
            StationStripCard(snapshot = snapshot, session = session, sz = sz)
            if (snapshot.phase != NavPhase.ARRIVED) {
                GuidanceCards(snapshot = snapshot, settings = settings, sz = sz)
            }
        }
        ActionButtons(
            sz = sz,
            onSpeakStatus = onSpeakStatus,
            onOpenOcr = onOpenOcr,
            onStop = onStop,
        )
        if (practiceControls != null) practiceControls()
    }
}

@Composable
private fun ModeRow(session: NavSessionUi, sz: (Float) -> TextUnit, onResync: () -> Unit) {
    val snapshot = session.snapshot
    val modeColor = when (snapshot.mode) {
        DataMode.LIVE -> HudColors.Green
        DataMode.ESTIMATE -> HudColors.Amber
        DataMode.OFFLINE -> HudColors.Orange
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HudBadge(text = snapshot.mode.badge, color = modeColor, fontSizeSp = sz(11f))
            Spacer(Modifier.width(6.dp))
            if (session.isPractice) {
                HudBadge(text = "연습 ${session.speed}x", color = HudColors.Sky, fontSizeSp = sz(10.5f))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = snapshot.trip.title,
                color = HudColors.Text,
                fontSize = sz(12.5f),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            HudActionButton(
                text = "🔄 동기화",
                onClick = onResync,
                accent = if (snapshot.mode == DataMode.LIVE) HudColors.Green else HudColors.Amber,
                filled = snapshot.mode != DataMode.LIVE,
                fontSizeSp = sz(11.5f),
            )
        }
        Spacer(Modifier.height(4.dp))
        val syncText = if (session.lastSyncedAtMs > 0L) {
            "마지막 실시간 동기화 ${CountdownFormatter.formatClock(session.lastSyncedAtMs)}"
        } else {
            "실시간 데이터 미연결 · 내장 구간 시간 기준"
        }
        Text(
            text = syncText,
            color = HudColors.TextMuted,
            fontSize = sz(10f),
        )
    }
}

@Composable
private fun CountdownCard(session: NavSessionUi, sz: (Float) -> TextUnit) {
    val snapshot = session.snapshot
    val shape = RoundedCornerShape(16.dp)
    val countdownColor = when (snapshot.phase) {
        NavPhase.ONE_STOP_BEFORE -> HudColors.Amber
        NavPhase.ARRIVED -> HudColors.Green
        NavPhase.TRANSFER -> HudColors.Sky
        NavPhase.COMPLETED -> HudColors.TextDim
        else -> if (snapshot.mode == DataMode.LIVE) HudColors.Green else HudColors.Text
    }
    val label = when (snapshot.phase) {
        NavPhase.WAITING_TRAIN -> "열차 도착까지"
        NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> "내릴 역까지"
        NavPhase.TRANSFER -> "첫 탑승 열차까지"
        NavPhase.ARRIVED -> "도착"
        NavPhase.COMPLETED -> "여정 완료"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Elev)
            .border(1.dp, HudColors.BorderStrong, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LineBadge(line = snapshot.legLine, short = false, fontSizeSp = sz(11f))
            Spacer(Modifier.width(6.dp))
            Text(
                text = snapshot.legDirectionLabel,
                color = HudColors.TextDim,
                fontSize = sz(12f),
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(text = label, color = HudColors.TextDim, fontSize = sz(12f))
        Text(
            text = CountdownFormatter.format(snapshot.countdownSec),
            color = countdownColor,
            fontSize = sz(58f),
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
        )
        val positionLine = when (snapshot.phase) {
            NavPhase.WAITING_TRAIN ->
                "탑승: ${StatusReadout.stationWithYeok(snapshot.currentStationName)} · ${snapshot.legLine.label}"
            NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> {
                val next = snapshot.nextStopName
                if (next != null && next == snapshot.alightStationName) {
                    "내릴 역: ${StatusReadout.stationWithYeok(next)}"
                } else {
                    "다음 역: ${next?.let { StatusReadout.stationWithYeok(it) } ?: "-"}"
                }
            }
            NavPhase.TRANSFER -> "${StatusReadout.stationWithYeok(snapshot.alightStationName)} 환승"
            NavPhase.ARRIVED -> "${StatusReadout.stationWithYeok(snapshot.alightStationName)} 도착"
            NavPhase.COMPLETED -> "${snapshot.trip.originName} → ${snapshot.trip.destinationName}"
        }
        Text(
            text = positionLine,
            color = HudColors.Text,
            fontSize = sz(13.5f),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        if (snapshot.phase != NavPhase.COMPLETED && snapshot.phase != NavPhase.ARRIVED) {
            Spacer(Modifier.height(3.dp))
            val etaClock = CountdownFormatter.formatClock(
                session.nowEpochMs + snapshot.totalRemainingSec * 1000L,
            )
            Text(
                text = "도착 예정 $etaClock · 총 남은 ${CountdownFormatter.formatKoreanApprox(snapshot.totalRemainingSec)}",
                color = HudColors.TextMuted,
                fontSize = sz(10.5f),
            )
        }
    }
}

@Composable
private fun StationJumpRow(
    snapshot: NavSnapshot,
    sz: (Float) -> TextUnit,
    onPreviousStation: () -> Unit,
    onNextStation: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BigHudButton(
                text = "◀ 이전 역",
                accent = HudColors.Sky,
                filled = false,
                fontSize = sz(15f),
                heightDp = 58,
                enabled = snapshot.canStepPrevious,
                modifier = Modifier.weight(1f),
                onClick = onPreviousStation,
            )
            BigHudButton(
                text = "다음 역 ▶",
                accent = HudColors.Amber,
                filled = false,
                fontSize = sz(15f),
                heightDp = 58,
                enabled = snapshot.canSkipNext,
                modifier = Modifier.weight(1f),
                onClick = onNextStation,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = when {
                !snapshot.canStepPrevious && !snapshot.canSkipNext -> "현재 위치가 마지막 역이에요"
                snapshot.phase == NavPhase.TRANSFER -> "역이 실제 열차와 다르면 눌러서 맞춰요 · 다음 구간은 환승 카드에서 탑승"
                snapshot.phase == NavPhase.ARRIVED -> "역이 실제 열차와 다르면 ◀ 이전 역으로 돌아갈 수 있어요"
                else -> "표시된 역이 실제 열차와 다르면 눌러서 바로 맞춰요"
            },
            color = HudColors.TextMuted,
            fontSize = sz(10f),
        )
    }
}

@Composable
private fun OneStopBanner(snapshot: NavSnapshot, pulseAlpha: Float, sz: (Float) -> TextUnit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Amber.copy(alpha = 0.10f + 0.16f * pulseAlpha))
            .border(2.dp, HudColors.Amber.copy(alpha = pulseAlpha), shape)
            .padding(12.dp),
    ) {
        Text(
            text = "🔔 내릴 준비 하세요!",
            color = HudColors.Amber,
            fontSize = sz(20f),
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "다음 역은 ${StatusReadout.stationWithYeok(snapshot.alightStationName)}입니다. " +
                "내리는 문: ${snapshot.alightDoorSide.label}",
            color = HudColors.Text,
            fontSize = sz(13f),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ArrivedCard(
    snapshot: NavSnapshot,
    pulseAlpha: Float,
    sz: (Float) -> TextUnit,
    onConfirmArrival: () -> Unit,
) {
    val flash = lerp(HudColors.Danger, HudColors.Green, pulseAlpha)
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(flash.copy(alpha = 0.20f + 0.10f * pulseAlpha))
            .border(3.dp, flash, shape)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "내리세요!",
            color = Color.White,
            fontSize = sz(38f),
            fontWeight = FontWeight.Black,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        val exitPart = snapshot.alightExit?.let { " · $it" } ?: ""
        Text(
            text = "${StatusReadout.stationWithYeok(snapshot.alightStationName)} 도착$exitPart",
            color = HudColors.Text,
            fontSize = sz(15f),
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        HudActionButton(
            text = "도착 확인",
            onClick = onConfirmArrival,
            accent = HudColors.Green,
            filled = true,
            fontSizeSp = sz(14f),
        )
    }
}

@Composable
private fun TransferCard(
    snapshot: NavSnapshot,
    accessibilityFirst: Boolean,
    sz: (Float) -> TextUnit,
    isPractice: Boolean,
    onBoardNextLeg: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val nextLine = snapshot.nextLine
    val walkMin = snapshot.transferWalkSec / 60
    val catchMin = (snapshot.firstCatchableOffsetSec ?: 0) / 60
    val marginText = snapshot.transferCatchMarginSec?.let { " · 여유 ${it / 60}분" } ?: ""
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.SkyBg)
            .border(2.dp, HudColors.Sky.copy(alpha = 0.75f), shape)
            .padding(12.dp),
    ) {
        Text(
            text = "🔄 ${StatusReadout.stationWithYeok(snapshot.alightStationName)} 환승",
            color = HudColors.Sky,
            fontSize = sz(17f),
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.height(6.dp))
        if (nextLine != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LineBadge(line = nextLine, short = false, fontSizeSp = sz(11f))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = snapshot.nextDirectionLabel.orEmpty(),
                    color = HudColors.Text,
                    fontSize = sz(13f),
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(5.dp))
        }
        Text(
            text = "도보 ${walkMin}분 · 남은 도보 ${CountdownFormatter.format(snapshot.transferWalkRemainingSec)}",
            color = HudColors.Text,
            fontSize = sz(12.5f),
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "첫 탑승 가능 열차: ${catchMin}분 후$marginText",
            color = HudColors.Text,
            fontSize = sz(12.5f),
            fontWeight = FontWeight.SemiBold,
        )
        val doorParts = buildList {
            if (snapshot.fastTransferCarDoor != null) add("빠른 환승 ${snapshot.fastTransferCarDoor}")
            if (snapshot.nextTransferFastCarDoor != null) add("환승 칸 ${snapshot.nextTransferFastCarDoor}")
            if (snapshot.alightExit != null) add("도착 출구 ${snapshot.alightExit}")
        }
        if (doorParts.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = doorParts.joinToString(" · "),
                color = HudColors.TextDim,
                fontSize = sz(11.5f),
            )
        }
        if (accessibilityFirst) {
            val lift = snapshot.nextTransferElevatorGuide ?: snapshot.alightElevatorExit
            if (!lift.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "♿ $lift",
                    color = HudColors.Green,
                    fontSize = sz(11.5f),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (isPractice) {
            Text(
                text = "연습 모드: 도보 시간이 지나면 첫 탑승 가능 열차에 자동으로 올라타요.",
                color = HudColors.TextMuted,
                fontSize = sz(10.5f),
            )
        } else {
            HudActionButton(
                text = "환승 완료 · 탑승",
                onClick = onBoardNextLeg,
                accent = HudColors.Sky,
                filled = true,
                fontSizeSp = sz(13f),
            )
        }
    }
}

@Composable
private fun CompletedCard(snapshot: NavSnapshot, sz: (Float) -> TextUnit, onStop: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.GreenBg)
            .border(2.dp, HudColors.Green.copy(alpha = 0.7f), shape)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "🎉 도착! 여정을 마쳤어요",
            color = HudColors.Green,
            fontSize = sz(20f),
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.height(4.dp))
        val exitPart = snapshot.alightExit?.let { " · $it" } ?: ""
        Text(
            text = "${StatusReadout.stationWithYeok(snapshot.alightStationName)}$exitPart",
            color = HudColors.Text,
            fontSize = sz(13f),
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        BigHudButton(
            text = "새 여정 시작",
            accent = HudColors.Green,
            filled = true,
            fontSize = sz(13.5f),
            heightDp = 44,
            modifier = Modifier.fillMaxWidth(),
            onClick = onStop,
        )
    }
}

@Composable
private fun StationStripCard(snapshot: NavSnapshot, session: NavSessionUi, sz: (Float) -> TextUnit) {
    val shape = RoundedCornerShape(16.dp)
    val leg = snapshot.trip.legs[snapshot.legIndex.coerceIn(0, snapshot.trip.legs.lastIndex)]
    val stops = leg.stops
    val currentIndex = when (snapshot.phase) {
        NavPhase.WAITING_TRAIN -> 0
        NavPhase.TRANSFER, NavPhase.ARRIVED, NavPhase.COMPLETED -> stops.lastIndex
        else -> snapshot.stopIndex.coerceIn(0, stops.lastIndex)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Elev)
            .border(1.dp, HudColors.BorderStrong, shape)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${snapshot.remainingStops}정거장 남음",
                    color = HudColors.Text,
                    fontSize = sz(22f),
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = "${leg.boardingStation.name} → ${leg.alightingStation.name} · ${leg.directionLabel}",
                    color = HudColors.TextDim,
                    fontSize = sz(11f),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                LineBadge(line = leg.line, short = false, fontSizeSp = sz(11f))
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "이 구간 ${CountdownFormatter.formatKoreanApprox(snapshot.legRemainingSec)}",
                    color = HudColors.TextMuted,
                    fontSize = sz(10f),
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.Top,
        ) {
            stops.forEachIndexed { index, stop ->
                val passed = index < currentIndex
                val isCurrent = index == currentIndex
                val isAlight = index == stops.lastIndex
                val dotColor = when {
                    isAlight -> lineColor(leg.line)
                    isCurrent -> HudColors.Green
                    passed -> HudColors.TextMuted.copy(alpha = 0.45f)
                    else -> HudColors.BorderStrong
                }
                val nameColor = when {
                    isCurrent || isAlight -> HudColors.Text
                    passed -> HudColors.TextMuted
                    else -> HudColors.TextDim
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(62.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent || isAlight) 14.dp else 9.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stop.name,
                        color = nameColor,
                        fontSize = sz(10.5f),
                        fontWeight = if (isCurrent || isAlight) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                    if (isCurrent) {
                        Text(
                            text = "현재",
                            color = HudColors.Green,
                            fontSize = sz(9f),
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else if (isAlight) {
                        Text(
                            text = if (leg === snapshot.trip.legs.last()) "도착" else "환승",
                            color = lineColor(leg.line),
                            fontSize = sz(9f),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (index != stops.lastIndex) {
                    Text(
                        text = "›",
                        color = HudColors.TextMuted,
                        fontSize = sz(14f),
                        modifier = Modifier.padding(top = 0.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        val nowPart = CountdownFormatter.format(snapshot.countdownSec)
        Text(
            text = "큰 카운트다운 $nowPart · ${session.snapshot.mode.badge}",
            color = HudColors.TextMuted,
            fontSize = sz(10f),
        )
    }
}

@Composable
private fun GuidanceCards(snapshot: NavSnapshot, settings: AppSettings, sz: (Float) -> TextUnit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Elev)
            .border(1.dp, HudColors.BorderStrong, shape)
            .padding(12.dp),
    ) {
        Text(text = "🚪 하차 안내", color = HudColors.Text, fontSize = sz(14f), fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        InfoLine(label = "내리는 문", value = snapshot.alightDoorSide.label, valueColor = HudColors.Green, sz = sz)
        InfoLine(
            label = "추천 출구",
            value = snapshot.alightExit ?: "역 안내판 확인",
            valueColor = HudColors.Text,
            sz = sz,
        )
        if (!snapshot.fastTransferCarDoor.isNullOrBlank()) {
            InfoLine(
                label = "빠른 환승",
                value = snapshot.fastTransferCarDoor,
                valueColor = HudColors.Amber,
                sz = sz,
            )
        }
        InfoLine(
            label = "다음 역",
            value = snapshot.nextStopName?.let { StatusReadout.stationWithYeok(it) } ?: "-",
            valueColor = HudColors.TextDim,
            sz = sz,
        )
        if (settings.accessibilityElevatorFirst) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "♿ 교통약자 동선 우선",
                color = HudColors.Sky,
                fontSize = sz(13f),
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            InfoLine(
                label = "엘리베이터 출구",
                value = snapshot.alightElevatorExit ?: "역 안내 필요",
                valueColor = HudColors.Text,
                sz = sz,
            )
            InfoLine(
                label = "엘리베이터 칸",
                value = snapshot.alightElevatorCarDoor ?: "역 안내 필요",
                valueColor = HudColors.Text,
                sz = sz,
            )
            if (!snapshot.nextTransferElevatorGuide.isNullOrBlank()) {
                InfoLine(
                    label = "환승 엘리베이터",
                    value = snapshot.nextTransferElevatorGuide,
                    valueColor = HudColors.Sky,
                    sz = sz,
                )
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, valueColor: Color, sz: (Float) -> TextUnit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = HudColors.TextMuted,
            fontSize = sz(11.5f),
            modifier = Modifier.width(96.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = sz(13f),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ActionButtons(
    sz: (Float) -> TextUnit,
    onSpeakStatus: () -> Unit,
    onOpenOcr: () -> Unit,
    onStop: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigHudButton(
                text = "🗣️ 몇 정거장?",
                accent = HudColors.Green,
                filled = true,
                fontSize = sz(14f),
                modifier = Modifier.weight(1f),
                onClick = onSpeakStatus,
            )
            BigHudButton(
                text = "📷 표지판 읽기",
                accent = HudColors.Sky,
                filled = false,
                fontSize = sz(14f),
                modifier = Modifier.weight(1f),
                onClick = onOpenOcr,
            )
        }
        BigHudButton(
            text = "⏹ 여정 종료",
            accent = HudColors.Danger,
            filled = false,
            fontSize = sz(12.5f),
            modifier = Modifier.fillMaxWidth(),
            onClick = onStop,
        )
    }
}

@Composable
internal fun BigHudButton(
    text: String,
    accent: Color,
    filled: Boolean,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    heightDp: Int = 52,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val effectiveAccent = if (enabled) accent else HudColors.TextMuted.copy(alpha = 0.45f)
    val background = when {
        !enabled -> HudColors.Elev.copy(alpha = 0.55f)
        filled -> accent
        else -> HudColors.Elev
    }
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, effectiveAccent.copy(alpha = if (enabled) 0.75f else 0.35f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = when {
                !enabled -> HudColors.TextMuted.copy(alpha = 0.55f)
                filled -> HudColors.Ink
                else -> accent
            },
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** 하차 문 방향을 색과 함께 간단히 보여 줄 때 쓰는 보조 색. */
internal fun doorColor(side: DoorSide): Color =
    if (side == DoorSide.LEFT) HudColors.Sky else HudColors.Green

/** 노선 배지 색상 빠른 접근 (다른 화면용). */
internal fun subwayLineColor(line: SubwayLine): Color = lineColor(line)
