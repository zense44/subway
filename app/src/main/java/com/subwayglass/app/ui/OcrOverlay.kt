package com.subwayglass.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.subwayglass.app.ui.theme.HudColors
import com.subwayglass.app.util.CaptureFiles

/**
 * 카메라(ACTION_IMAGE_CAPTURE) 또는 갤러리에서 표지판 사진을 받아
 * 번들 한국어 ML Kit OCR 로 출구·노선·환승 안내를 읽어 요약·낭독한다.
 * 사진은 자르거나 압축하지 않고 읽기 전용 URI 를 그대로 사용한다.
 */
@Composable
internal fun OcrOverlay(viewModel: SubwayViewModel, onDismiss: () -> Unit) {
    val ocr by viewModel.ocrUi.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingUri
        if (success && uri != null) {
            viewModel.scanSignImage(uri)
        } else if (!success) {
            permissionMessage = "카메라 촬영이 취소됐어요."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.scanSignImage(uri)
    }

    val launchCamera: () -> Unit = {
        val uri = CaptureFiles.createImageUri(context)
        if (uri != null) {
            pendingUri = uri
            runCatching { cameraLauncher.launch(uri) }
                .onFailure { permissionMessage = "카메라 앱을 열지 못했어요: ${it.message ?: "오류"}" }
        } else {
            permissionMessage = "촬영용 임시 파일을 만들지 못했어요."
        }
        Unit
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionMessage = null
            launchCamera()
        } else {
            permissionMessage = "카메라 권한이 없어요. 권한 설정에서 카메라를 허용해 주세요."
        }
    }

    val onCameraClick: () -> Unit = {
        permissionMessage = null
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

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
                .heightIn(max = 680.dp)
                .clip(shape)
                .background(HudColors.Elev)
                .border(1.dp, HudColors.BorderStrong, shape)
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) { detectTapGestures(onTap = {}) }
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "📷 표지판 읽기",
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
                text = "역 출구·환승 표지판을 찍으면 한국어 OCR로 출구 번호·노선·환승 표시를 읽어 요약하고 음성으로 알려줘요. 사진은 리사이즈·압축하지 않아요.",
                color = HudColors.TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigHudButton(
                    text = "📷 카메라로 찍기",
                    accent = HudColors.Sky,
                    filled = true,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                    onClick = onCameraClick,
                )
                BigHudButton(
                    text = "🖼️ 사진 고르기",
                    accent = HudColors.Sky,
                    filled = false,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                    onClick = { galleryLauncher.launch("image/*") },
                )
            }

            if (permissionMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = permissionMessage.orEmpty(),
                    color = HudColors.Amber,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                )
            }

            if (ocr.isScanning) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "표지판을 읽는 중이에요…",
                    color = HudColors.Sky,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (!ocr.message.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                val msgShape = RoundedCornerShape(10.dp)
                Text(
                    text = ocr.message.orEmpty(),
                    color = if (ocr.isError) HudColors.Danger else HudColors.TextDim,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(msgShape)
                        .background(if (ocr.isError) HudColors.DangerBg else HudColors.Glass)
                        .border(1.dp, if (ocr.isError) HudColors.Danger.copy(alpha = 0.4f) else HudColors.Border, msgShape)
                        .padding(10.dp),
                )
            }

            val summary = ocr.summary
            if (summary != null) {
                Spacer(Modifier.height(10.dp))
                val cardShape = RoundedCornerShape(12.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(HudColors.Glass)
                        .border(1.dp, HudColors.BorderStrong, cardShape)
                        .padding(11.dp),
                ) {
                    Text(
                        text = "읽은 요약",
                        color = HudColors.TextMuted,
                        fontSize = 10.5.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = summary.conciseKorean,
                        color = HudColors.Text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 21.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        summary.exits.forEach { HudBadge(text = "🚪 $it", color = HudColors.Green) }
                        summary.lines.forEach { HudBadge(text = "🚇 $it", color = HudColors.Sky) }
                        if (summary.hasTransferHint) HudBadge(text = "🔄 환승", color = HudColors.Amber)
                        summary.directions.forEach { HudBadge(text = "➡️ $it", color = HudColors.Silver) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            text = "🔊 다시 읽어주기",
                            onClick = { viewModel.speakOcrSummary() },
                            accent = HudColors.Green,
                            filled = true,
                        )
                        HudActionButton(
                            text = "지우기",
                            onClick = { viewModel.clearOcr() },
                            accent = HudColors.Danger,
                        )
                    }
                    if (ocr.lines.isNotEmpty()) {
                        Spacer(Modifier.height(9.dp))
                        Text(
                            text = "인식된 글자",
                            color = HudColors.TextMuted,
                            fontSize = 10.5.sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        ocr.lines.take(10).forEach { line ->
                            Text(
                                text = "· $line",
                                color = HudColors.TextDim,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }
            } else if (!ocr.isScanning && ocr.message.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "아직 읽은 표지판이 없어요. 카메라로 출구·환승 표지판을 찍거나 사진을 골라 주세요.",
                    color = HudColors.TextMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}
