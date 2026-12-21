package com.subwayglass.app.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PermissionStatus(val label: String) {
    GRANTED("허용됨"),
    MISSING("허용 필요"),
    NOT_APPLICABLE("해당 없음"),
    PERMANENTLY_DENIED("설정에서 허용"),
}

data class PermissionEntry(
    val id: String,
    val icon: String,
    val title: String,
    val description: String,
    val permissions: List<String>,
    val status: PermissionStatus,
    val isBatteryOptimization: Boolean = false,
)

data class PermissionsUiState(
    val entries: List<PermissionEntry> = emptyList(),
    val runtimePermissionsToRequest: List<String> = emptyList(),
    val missingCount: Int = 0,
    val allGranted: Boolean = true,
) {
    val hasMissing: Boolean get() = missingCount > 0
}

/**
 * 앱 내 권한 관리자.
 *
 * 알림·카메라·마이크·블루투스·배터리 최적화 상태를 API 레벨에 맞게 실시간 점검하고,
 * 두 번 거부해 `설정에서 허용` 상태가 된 권한은 앱 설정 화면으로 안내한다.
 */
class PermissionsManager(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(buildState())
    val state: StateFlow<PermissionsUiState> = _state.asStateFlow()

    fun refresh() {
        _state.value = buildState()
    }

    fun onPermissionResults(
        results: Map<String, Boolean>,
        shouldShowRationale: Map<String, Boolean>,
    ) {
        val editor = prefs.edit()
        results.forEach { (permission, granted) ->
            if (granted) {
                editor.putBoolean(permanentKey(permission), false)
            } else {
                val showRationale = shouldShowRationale[permission] ?: true
                if (!showRationale) {
                    editor.putBoolean(permanentKey(permission), true)
                }
            }
        }
        editor.apply()
        refresh()
    }

    fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    fun isIgnoringBatteryOptimizations(): Boolean = runCatching {
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) ?: false
    }.getOrDefault(false)

    private fun runtimePermissionsFor(id: String): List<String> = when (id) {
        ID_NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        }
        ID_CAMERA -> listOf(Manifest.permission.CAMERA)
        ID_MICROPHONE -> listOf(Manifest.permission.RECORD_AUDIO)
        ID_BLUETOOTH -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            emptyList()
        }
        else -> emptyList()
    }

    private fun buildState(): PermissionsUiState {
        val entries = mutableListOf<PermissionEntry>()
        val requestable = mutableListOf<String>()
        var missingCount = 0

        fun addRuntimeEntry(
            id: String,
            icon: String,
            title: String,
            description: String,
        ) {
            val permissions = runtimePermissionsFor(id)
            val status: PermissionStatus = when {
                permissions.isEmpty() -> PermissionStatus.NOT_APPLICABLE
                permissions.all { isGranted(it) } -> PermissionStatus.GRANTED
                else -> {
                    val missing = permissions.filter { !isGranted(it) }
                    missingCount += 1
                    val permanent = missing.any { prefs.getBoolean(permanentKey(it), false) }
                    if (permanent) {
                        PermissionStatus.PERMANENTLY_DENIED
                    } else {
                        requestable += missing
                        PermissionStatus.MISSING
                    }
                }
            }
            entries += PermissionEntry(
                id = id,
                icon = icon,
                title = title,
                description = description,
                permissions = permissions,
                status = status,
            )
        }

        addRuntimeEntry(
            id = ID_NOTIFICATIONS,
            icon = "🔔",
            title = "알림",
            description = "하차 임박·도착 알림 권한이에요 (Android 13+ POST_NOTIFICATIONS). 지금은 화면 테두리 플래시·진동·음성으로 안내해요.",
        )
        addRuntimeEntry(
            id = ID_CAMERA,
            icon = "📷",
            title = "카메라",
            description = "역 출구·환승 표지판을 찍어 읽어요 (CAMERA)",
        )
        addRuntimeEntry(
            id = ID_MICROPHONE,
            icon = "🎙️",
            title = "마이크",
            description = "적응형 주변 소음 볼륨을 켰을 때만 주변 소음을 측정해요 (선택 · RECORD_AUDIO)",
        )
        addRuntimeEntry(
            id = ID_BLUETOOTH,
            icon = "🕶️",
            title = "근처 기기 / 블루투스",
            description = "안경 연결 상태를 확인할 때 쓰는 선택 권한이에요 (Android 12+ BLUETOOTH_CONNECT). A2DP 오디오 재생 자체에는 필요 없어요.",
        )

        val batteryIgnored = isIgnoringBatteryOptimizations()
        entries += PermissionEntry(
            id = ID_BATTERY,
            icon = "🔋",
            title = "배터리 최적화 예외",
            description = "긴 이동 중에도 안내가 끊기지 않도록 설정에서 예외로 둡니다 (권장).",
            permissions = emptyList(),
            status = if (batteryIgnored) PermissionStatus.GRANTED else PermissionStatus.MISSING,
            isBatteryOptimization = true,
        )

        return PermissionsUiState(
            entries = entries,
            runtimePermissionsToRequest = requestable.distinct(),
            missingCount = missingCount,
            allGranted = missingCount == 0,
        )
    }

    private fun permanentKey(permission: String): String = "permanent_denied_$permission"

    companion object {
        private const val PREFS_NAME = "subway_glass_permissions"

        const val ID_NOTIFICATIONS = "notifications"
        const val ID_CAMERA = "camera"
        const val ID_MICROPHONE = "microphone"
        const val ID_BLUETOOTH = "bluetooth"
        const val ID_BATTERY = "battery"
    }
}
