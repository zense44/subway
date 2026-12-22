package com.subwayglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.subwayglass.app.data.AppSettings
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.TripPlan
import com.subwayglass.app.ui.theme.HudColors

@Composable
internal fun PracticeTab(
    viewModel: SubwayViewModel,
    session: NavSessionUi?,
    settings: AppSettings,
    onOpenOcr: () -> Unit,
) {
    val practice by viewModel.practiceUi.collectAsStateWithLifecycle()
    val routes = SeoulSubwayDataset.sampleRoutes()
    val practiceSession = session?.takeIf { it.isPractice }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 14.dp),
    ) {
        if (practiceSession != null) {
            item {
                NavigationHud(
                    session = practiceSession,
                    settings = settings,
                    onSpeakStatus = { viewModel.speakStatusNow() },
                    onOpenOcr = onOpenOcr,
                    onResync = { viewModel.resyncNow() },
                    onBoardNextLeg = { viewModel.boardNextLegNow() },
                    onConfirmArrival = { viewModel.confirmArrival() },
                    onPreviousStation = { viewModel.stepToPreviousStation() },
                    onNextStation = { viewModel.skipToNextStation() },
                    onStop = { viewModel.stopSession() },
                    practiceControls = { PracticeControls(viewModel = viewModel) },
                )
            }
        }

        item {
            HudSectionCard(
                title = "🎮 연습하기",
                subtitle = "실제로 타지 않고 서울 지하철 여정 전체를 그대로 체험해요. 카운트다운·테두리 점멸·진동·환승 계산·음성 안내·연결 끊김 전환이 실전과 같은 상태 머신으로 돌아가요.",
                accent = HudColors.Sky,
            ) {
                routes.forEach { route ->
                    PracticeRouteRow(
                        route = route,
                        selected = practice.selectedRouteId == route.id,
                        onClick = { viewModel.selectPracticeRoute(route.id) },
                    )
                    Spacer(Modifier.height(7.dp))
                }
            }
        }

        item {
            HudSectionCard(
                title = "⚙️ 연습 설정",
                subtitle = "속도는 연습 중에도 바꿀 수 있어요. 15x 로 두면 도봉산 → 잠실 전체를 약 3분 만에 체험해요.",
                accent = HudColors.Sky,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "속도",
                        color = HudColors.TextDim,
                        fontSize = 12.sp,
                        modifier = Modifier.width(52.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 5, 15).forEach { speedOption ->
                            HudChip(
                                label = "${speedOption}x",
                                selected = practice.speed == speedOption,
                                accent = HudColors.Sky,
                                onClick = { viewModel.setPracticeSpeed(speedOption) },
                                fontSizeSp = 12.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                HudToggleRow(
                    title = "연결 끊김 테스트",
                    description = "연습 중 데이터가 끊긴 상황을 켜고 끄며 예상 (연결 끊김) 배지와 이어지는 카운트다운을 확인해요.",
                    checked = practice.offlineTest,
                    onCheckedChange = { viewModel.setPracticeOfflineTest(it) },
                )
                Spacer(Modifier.height(10.dp))
                BigHudButton(
                    text = if (practiceSession != null) "↻ 이 경로로 연습 다시 시작" else "▶ 연습 시작",
                    accent = HudColors.Sky,
                    filled = true,
                    fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.startPractice() },
                )
                if (practiceSession != null) {
                    Spacer(Modifier.height(8.dp))
                    HudActionButton(
                        text = "⏹ 연습 종료",
                        onClick = { viewModel.stopSession() },
                        accent = HudColors.Danger,
                        fontSizeSp = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PracticeRouteRow(route: TripPlan, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val accent = HudColors.Sky
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.12f) else HudColors.Glass)
            .border(1.dp, if (selected) accent.copy(alpha = 0.7f) else HudColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = route.title,
                color = HudColors.Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                HudBadge(text = "선택됨", color = accent)
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            route.legs.forEachIndexed { index, leg ->
                LineBadge(line = leg.line, short = false, fontSizeSp = 10.sp)
                if (index != route.legs.lastIndex) {
                    Text(text = " → ", color = HudColors.TextMuted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${route.totalStops}정거장 · 약 ${estimatedMinutes(route)}분",
                color = HudColors.TextDim,
                fontSize = 10.5.sp,
            )
        }
    }
}
