package com.subwayglass.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.subwayglass.app.permissions.PermissionStatus
import com.subwayglass.app.permissions.PermissionsUiState
import com.subwayglass.app.ui.theme.HudColors

@Composable
private fun rememberPermissionRequester(viewModel: SubwayViewModel): (List<String>) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results: Map<String, Boolean> ->
        val activity = context.findActivity()
        val rationale = results.keys.associateWith { permission ->
            activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
        viewModel.onPermissionResults(results, rationale)
    }
    return remember(launcher, viewModel) {
        { permissions: List<String> ->
            if (permissions.isEmpty()) {
                viewModel.refreshPermissions()
            } else {
                launcher.launch(permissions.toTypedArray())
            }
        }
    }
}

/** 앱 내 권한 설정 전체 화면 (중앙 모달). ON_RESUME 때 MainScreen 이 자동 새로고침한다. */
@Composable
internal fun PermissionsOverlay(viewModel: SubwayViewModel, onDismiss: () -> Unit) {
    val state by viewModel.permissionsState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val request = rememberPermissionRequester(viewModel)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC000000))
                .clickable(onClick = onDismiss),
        )
        val shape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 16.dp)
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .clip(shape)
                .background(HudColors.Elev)
                .border(1.dp, HudColors.BorderStrong, shape)
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) { detectTapGestures(onTap = {}) }
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "🔐 권한 설정",
                    color = HudColors.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "닫기",
                    color = HudColors.TextDim,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = "허용한 뒤 돌아오면 상태가 자동으로 새로고침됩니다. 두 번 거부하거나 '설정에서 허용' 상태가 되면 앱 설정 화면으로 이동해요.",
                color = HudColors.TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
            Spacer(Modifier.height(10.dp))
            PermissionListContent(
                state = state,
                onRequest = request,
                onOpenSettings = { openAppSettings(context) },
                onOpenBatterySettings = { openBatteryOptimizationSettings(context) },
                onRefresh = viewModel::refreshPermissions,
            )
        }
    }
}

@Composable
private fun PermissionListContent(
    state: PermissionsUiState,
    onRequest: (List<String>) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefresh: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        HudBadge(
            text = if (state.hasMissing) "필요 ${state.missingCount}개" else "필수 모두 허용",
            color = if (state.hasMissing) HudColors.Orange else HudColors.Green,
        )
        Spacer(Modifier.width(6.dp))
        val grantedCount = state.entries.count { it.status == PermissionStatus.GRANTED }
        Text(
            text = "허용 $grantedCount / ${state.entries.size} 항목",
            color = HudColors.TextMuted,
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "새로고침",
            color = HudColors.Sky,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onRefresh)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        val canRequestAll = state.runtimePermissionsToRequest.isNotEmpty()
        HudActionButton(
            text = if (canRequestAll) "권한 모두 허용" else "필수 권한 허용됨",
            onClick = { onRequest(state.runtimePermissionsToRequest) },
            enabled = canRequestAll,
            accent = HudColors.Green,
            filled = true,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "한 번에 남은 필수 권한을 요청해요. 개별 허용은 아래 항목의 버튼을 눌러 주세요.",
            color = HudColors.TextMuted,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(9.dp))
    state.entries.forEach { entry ->
        val color = when (entry.status) {
            PermissionStatus.GRANTED -> HudColors.Green
            PermissionStatus.MISSING -> HudColors.Orange
            PermissionStatus.PERMANENTLY_DENIED -> HudColors.Danger
            PermissionStatus.NOT_APPLICABLE -> HudColors.TextMuted
        }
        val shape = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .clip(shape)
                .background(HudColors.Glass)
                .border(1.dp, HudColors.Border, shape)
                .padding(horizontal = 11.dp, vertical = 9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "${entry.icon} ${entry.title}",
                    color = HudColors.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                HudBadge(text = entry.status.label, color = color)
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = entry.description,
                color = HudColors.TextMuted,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            )
            if (entry.status != PermissionStatus.GRANTED && entry.status != PermissionStatus.NOT_APPLICABLE) {
                Spacer(Modifier.height(6.dp))
                when {
                    entry.isBatteryOptimization -> HudActionButton(
                        text = "배터리 최적화 설정 열기",
                        onClick = onOpenBatterySettings,
                        accent = HudColors.Amber,
                    )
                    entry.status == PermissionStatus.PERMANENTLY_DENIED -> HudActionButton(
                        text = "앱 설정에서 허용",
                        onClick = onOpenSettings,
                        accent = HudColors.Danger,
                    )
                    else -> HudActionButton(
                        text = "허용하기",
                        onClick = { onRequest(entry.permissions) },
                        accent = HudColors.Green,
                    )
                }
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current != null) {
        if (current is Activity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}

private fun openAppSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val opened = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.isSuccess
    if (!opened) openAppSettings(context)
}
