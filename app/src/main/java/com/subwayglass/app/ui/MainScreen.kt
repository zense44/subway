package com.subwayglass.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.subwayglass.app.nav.NavPhase
import com.subwayglass.app.ui.theme.HudColors
import kotlinx.coroutines.delay

private enum class MainTab(val label: String, val icon: String) {
    HOME("길잡이", "🚇"),
    PRACTICE("연습하기", "🎮"),
    ROUTE("길찾기", "🧭"),
    SETTINGS("설정", "⚙️"),
}

@Composable
fun MainScreen(viewModel: SubwayViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionsState.collectAsStateWithLifecycle()
    val session by viewModel.navSession.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(MainTab.HOME) }
    var showPermissions by remember { mutableStateOf(false) }
    var showOcr by remember { mutableStateOf(false) }

    // 권한 상태는 앱으로 돌아올 때(ON_RESUME)마다 자동 새로고침한다.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 안내 중 화면 꺼짐 방지 (FLAG_KEEP_SCREEN_ON).
    val activeSession = session
    val keepAwake = settings.keepScreenOn &&
        activeSession != null &&
        activeSession.snapshot.phase != NavPhase.COMPLETED
    val view = LocalView.current
    DisposableEffect(keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(notice?.id) {
        if (notice != null) {
            delay(5000L)
            viewModel.dismissNotice()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HudColors.Ground),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Header(
                permissionsMissing = permissions.hasMissing,
                missingCount = permissions.missingCount,
                onOpenPermissions = { showPermissions = true },
            )
            val currentNotice = notice
            if (currentNotice != null) {
                Spacer(Modifier.height(6.dp))
                NoticeBar(notice = currentNotice, onDismiss = viewModel::dismissNotice)
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (tab) {
                    MainTab.HOME -> HomeTab(
                        viewModel = viewModel,
                        session = session,
                        settings = settings,
                        onOpenOcr = { showOcr = true },
                        onOpenRouteTab = { tab = MainTab.ROUTE },
                    )
                    MainTab.PRACTICE -> PracticeTab(
                        viewModel = viewModel,
                        session = session,
                        settings = settings,
                        onOpenOcr = { showOcr = true },
                    )
                    MainTab.ROUTE -> RouteTab(
                        viewModel = viewModel,
                        onStarted = { tab = MainTab.HOME },
                    )
                    MainTab.SETTINGS -> SettingsTab(
                        viewModel = viewModel,
                        settings = settings,
                        onOpenPermissions = { showPermissions = true },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            BottomNav(current = tab, onSelect = { tab = it })
            Spacer(Modifier.height(6.dp))
        }

        if (showPermissions) {
            PermissionsOverlay(viewModel = viewModel, onDismiss = { showPermissions = false })
        }
        if (showOcr) {
            OcrOverlay(viewModel = viewModel, onDismiss = { showOcr = false })
        }

        // 1정거장 전 주황 테두리 점멸 · 도착 시 빨강↔초록 테두리 플래시 (폰 화면 가장자리)
        if (activeSession != null &&
            (activeSession.snapshot.phase == NavPhase.ONE_STOP_BEFORE || activeSession.snapshot.phase == NavPhase.ARRIVED)
        ) {
            val alertTransition = rememberInfiniteTransition(label = "screenAlertBorder")
            val alertAlpha by alertTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "screenAlertBorderAlpha",
            )
            val screenBorderColor = if (activeSession.snapshot.phase == NavPhase.ONE_STOP_BEFORE) {
                HudColors.Amber.copy(alpha = alertAlpha)
            } else {
                lerp(HudColors.Danger, HudColors.Green, alertAlpha)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(6.dp, screenBorderColor),
            )
        }
    }
}

@Composable
private fun Header(
    permissionsMissing: Boolean,
    missingCount: Int,
    onOpenPermissions: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "🚇 지하철 글래스",
                color = HudColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = "삼성 × 젠틀몬스터 인텔리전트 아이웨어 · 폰 HUD 길잡이",
                color = HudColors.TextMuted,
                fontSize = 10.5.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        val badgeColor = if (permissionsMissing) HudColors.Orange else HudColors.Green
        val badgeText = if (permissionsMissing) "🔐 권한 필요 $missingCount" else "🔐 권한 OK"
        val shape = RoundedCornerShape(999.dp)
        Box(
            modifier = Modifier
                .clip(shape)
                .background(badgeColor.copy(alpha = 0.14f))
                .border(1.dp, badgeColor.copy(alpha = 0.5f), shape)
                .clickable(onClick = onOpenPermissions)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = badgeText,
                color = badgeColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NoticeBar(notice: Notice, onDismiss: () -> Unit) {
    val color = if (notice.isError) HudColors.Danger else HudColors.Amber
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.5f), shape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = notice.text,
            color = HudColors.Text,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "닫기",
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun BottomNav(current: MainTab, onSelect: (MainTab) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Elev)
            .border(1.dp, HudColors.Border, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MainTab.entries.forEach { item ->
            val selected = item == current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) HudColors.TabActive else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = item.icon, fontSize = 16.sp)
                Text(
                    text = item.label,
                    color = if (selected) HudColors.Green else HudColors.TextMuted,
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}
