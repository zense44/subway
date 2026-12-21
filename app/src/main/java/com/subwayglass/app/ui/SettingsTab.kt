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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.subwayglass.app.data.AppSettings
import com.subwayglass.app.nav.FontScale
import com.subwayglass.app.ui.theme.HudColors
import com.subwayglass.app.util.Secrets

@Composable
internal fun SettingsTab(
    viewModel: SubwayViewModel,
    settings: AppSettings,
    onOpenPermissions: () -> Unit,
) {
    val permissions by viewModel.permissionsState.collectAsStateWithLifecycle()
    val adaptiveVolume by viewModel.adaptiveVolumeState.collectAsStateWithLifecycle()
    var apiKeyInput by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 14.dp),
    ) {
        item {
            HudSectionCard(
                title = "🔠 글자 크기",
                subtitle = "모든 안내 화면의 글자 크기를 한 번에 바꿔요. 운전·보행 중에도 큰 글자가 잘 보여요.",
                accent = HudColors.Text,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FontScale.entries.forEach { scale ->
                        HudChip(
                            label = scale.label,
                            selected = settings.fontScale == scale,
                            accent = HudColors.Green,
                            onClick = { viewModel.setFontScale(scale) },
                            fontSizeSp = 12.sp,
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
                val shape = RoundedCornerShape(10.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(HudColors.Glass)
                        .border(1.dp, HudColors.Border, shape)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "미리보기 · ${settings.fontScale.label} (${settings.fontScale.factor}x)",
                        color = HudColors.TextMuted,
                        fontSize = 10.5.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "창동역까지 2정거장, 약 4분 남았어요.",
                        color = HudColors.Text,
                        fontSize = settings.fontScale.scaled(16f).sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = settings.fontScale.scaled(22f).sp,
                    )
                    Text(
                        text = "내리는 문은 오른쪽입니다.",
                        color = HudColors.Green,
                        fontSize = settings.fontScale.scaled(14f).sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = settings.fontScale.scaled(20f).sp,
                    )
                }
            }
        }

        item {
            HudSectionCard(
                title = "🔊 음성 안내",
                subtitle = "오픈이어 스피커로 하차 임박·도착 안내를 읽어 줘요.",
                accent = HudColors.Text,
            ) {
                HudToggleRow(
                    title = "음성 안내 켜기",
                    description = "1정거장 전 준비 안내, 도착 '내리세요!' 안내, 몇 정거장? 상태 읽기를 사용해요.",
                    checked = settings.ttsEnabled,
                    onCheckedChange = { viewModel.setTtsEnabled(it) },
                )
                Spacer(Modifier.height(8.dp))
                Text(text = "말하기 속도", color = HudColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppSettings.SPEECH_RATE_OPTIONS.forEach { rate ->
                        HudChip(
                            label = String.format(java.util.Locale.US, "%.1fx", rate),
                            selected = kotlin.math.abs(settings.speechRate - rate) < 0.01f,
                            accent = HudColors.Green,
                            onClick = { viewModel.setSpeechRate(rate) },
                            fontSizeSp = 11.5.sp,
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
                HudActionButton(
                    text = "🔈 음성 테스트",
                    onClick = { viewModel.testVoice() },
                    accent = HudColors.Green,
                    filled = true,
                )
            }
        }

        item {
            HudSectionCard(
                title = "🎚️ 적응형 주변 소음 볼륨",
                subtitle = "기본 꺼짐. 켜면 주변 소음에 맞춰 미디어 볼륨을 20%~85% 안에서 조금씩 조절하고, 끄면 원래 볼륨으로 되돌려요.",
                accent = HudColors.Text,
            ) {
                HudToggleRow(
                    title = "적응형 볼륨 켜기",
                    description = if (adaptiveVolume.permissionGranted) {
                        "켜짐 상태: ${adaptiveVolume.message}"
                    } else {
                        "마이크 권한이 필요해요. 권한 설정에서 마이크를 허용해 주세요."
                    },
                    checked = settings.adaptiveVolumeEnabled,
                    onCheckedChange = { viewModel.setAdaptiveVolumeEnabled(it) },
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HudBadge(
                        text = "현재 미디어 볼륨 ${adaptiveVolume.currentPercent}%",
                        color = HudColors.Sky,
                    )
                    Spacer(Modifier.width(6.dp))
                    val db = adaptiveVolume.lastAmbientDb
                    if (db != null && settings.adaptiveVolumeEnabled) {
                        HudBadge(
                            text = "주변 소음 ${db.toInt()}dB",
                            color = HudColors.Amber,
                        )
                    }
                }
            }
        }

        item {
            HudSectionCard(
                title = "🚇 안내 옵션",
                subtitle = "이동 중 화면과 동선 안내 방식을 정해요.",
                accent = HudColors.Text,
            ) {
                HudToggleRow(
                    title = "안내 중 화면 켜 두기",
                    description = "여정이 진행되는 동안 화면이 꺼지지 않아요 (FLAG_KEEP_SCREEN_ON).",
                    checked = settings.keepScreenOn,
                    onCheckedChange = { viewModel.setKeepScreenOn(it) },
                )
                Spacer(Modifier.height(4.dp))
                HudToggleRow(
                    title = "♿ 교통약자 동선 우선",
                    description = "엘리베이터 칸·출구와 환승 엘리베이터 안내를 크게 보여 줘요.",
                    checked = settings.accessibilityElevatorFirst,
                    onCheckedChange = { viewModel.setAccessibilityElevatorFirst(it) },
                )
            }
        }

        item {
            HudSectionCard(
                title = "🛰️ 서울시 실시간 도착 API 키",
                subtitle = "서울 열린데이터광장의 '실시간 지하철 도착 정보' 인증키를 넣으면 실시간 도착 카운트다운을 써요. 키가 없거나 연결이 끊기면 자동으로 예상 모드로 바꿔요.",
                accent = HudColors.Text,
            ) {
                HudField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    placeholder = "서울시 API 키 입력",
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (Secrets.isConfigured(settings.apiKey)) {
                        HudBadge(text = "저장됨 ${Secrets.mask(settings.apiKey)}", color = HudColors.Green)
                    } else {
                        HudBadge(text = "저장된 키 없음 · 예상 모드", color = HudColors.Amber)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HudActionButton(
                        text = "저장",
                        onClick = { viewModel.saveApiKey(apiKeyInput) },
                        accent = HudColors.Green,
                        filled = true,
                    )
                    HudActionButton(
                        text = "키 지우기",
                        onClick = {
                            apiKeyInput = ""
                            viewModel.clearApiKey()
                        },
                        accent = HudColors.Danger,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "키는 이 폰의 앱 저장소에만 들어가고 코드·서버로 보내지 않아요. 화면과 안내에는 마스킹된 끝 4자리만 표시돼요.",
                    color = HudColors.TextMuted,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                )
            }
        }

        item {
            HudSectionCard(
                title = "🔐 권한 설정",
                subtitle = if (permissions.hasMissing) {
                    "지금 필요한 권한 ${permissions.missingCount}개가 있어요. 알림·카메라·마이크·블루투스·배터리 최적화 상태를 확인하세요."
                } else {
                    "필수 권한이 모두 허용됐어요. 언제든 권한 설정 화면에서 다시 확인할 수 있어요."
                },
                accent = HudColors.Text,
            ) {
                BigHudButton(
                    text = if (permissions.hasMissing) "🔐 권한 설정 열기 (${permissions.missingCount}개 필요)" else "🔐 권한 설정 열기",
                    accent = if (permissions.hasMissing) HudColors.Orange else HudColors.Green,
                    filled = true,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenPermissions,
                )
            }
        }

        item {
            HudSectionCard(
                title = "ℹ️ 앱 정보",
                subtitle = "지하철 글래스 1.0.0 · com.subwayglass.app · 삼성 × 젠틀몬스터 인텔리전트 아이웨어(GGS001)는 화면이 없는 오픈이어 오디오 안경이라 폰 화면 HUD + 음성·진동으로 안내해요.",
                accent = HudColors.TextDim,
            ) {
                Text(
                    text = "실시간 도착 정보는 서울 열린데이터광장 API를 사용해요. 내장 출구·빠른 환승·엘리베이터·구간 소요시간은 연습과 예상 안내용 샘플 데이터라 실제 역 안내판과 다를 수 있어요.",
                    color = HudColors.TextMuted,
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}
