package com.subwayglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.StationSearchHit
import com.subwayglass.app.data.SubwayLine
import com.subwayglass.app.ui.theme.HudColors

/**
 * 역 검색 시트 — 역 이름 또는 한글 초성(예: `도봉`, `ㅊㄷ`, `검단`, `인천공항`, `동탄`)으로 찾아 고른다.
 * 결과 한 줄에는 그 역을 지나는 **모든 노선 배지(공식 색상)** 가 함께 표시된다.
 *
 * @param allowedLines null 이면 수도권 전 노선에서 찾고, 값을 주면 그 노선이 지나는 역만 보여 준다.
 */
@Composable
internal fun SearchableStationPicker(
    title: String,
    allowedLines: Set<SubwayLine>? = null,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val results: List<StationSearchHit> = remember(query, allowedLines) {
        SeoulSubwayDataset.searchStations(
            query = query,
            allowedLines = allowedLines,
            limit = if (query.isBlank()) 1000 else 80,
        )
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
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .clip(shape)
                .background(HudColors.Elev)
                .border(1.dp, HudColors.BorderStrong, shape)
                .pointerInput(Unit) { detectTapGestures(onTap = {}) }
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = HudColors.Text,
                    fontSize = 17.sp,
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
            Spacer(Modifier.height(6.dp))
            HudField(
                value = query,
                onValueChange = { query = it },
                placeholder = "역 이름 또는 초성 (예: 도봉, ㅊㄷ, 검단, 인천공항)",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = "이름 일부나 초성(자음만)으로 찾아요 · 예: ㅊㄷ→창동, ㄱㄴ→강남, ㅅㅇ→서울역 · 배지에 지나는 모든 호선 표시",
                color = HudColors.TextMuted,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            )
            Spacer(Modifier.height(7.dp))
            if (results.isEmpty()) {
                Text(
                    text = "검색 결과가 없어요. 역 이름 일부 또는 초성(ㄱㄴㄷ…)을 입력해 보세요.",
                    color = HudColors.Amber,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            } else {
                Text(
                    text = "${results.size}개 역",
                    color = HudColors.TextMuted,
                    fontSize = 10.5.sp,
                )
                Spacer(Modifier.height(4.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(results, key = { it.stationId }) { hit ->
                        StationPickerRow(hit = hit, onClick = { onPick(hit.stationId) })
                    }
                }
            }
        }
    }
}

@Composable
private fun StationPickerRow(hit: StationSearchHit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Glass)
            .border(1.dp, HudColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = hit.name,
                color = HudColors.Text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (hit.lines.size > 1) {
                Text(
                    text = "환승 ${hit.lines.size}개 노선",
                    color = HudColors.TextMuted,
                    fontSize = 10.sp,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            hit.lines.forEach { line ->
                LineBadge(line = line, short = true, fontSizeSp = 9.5.sp)
            }
        }
    }
}
