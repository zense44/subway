package com.subwayglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subwayglass.app.data.SubwayLine
import com.subwayglass.app.ui.theme.HudColors
import com.subwayglass.app.ui.theme.lineColor

/** 지하철 글래스 공용 HUD 위젯. 글자 크기(scale)를 인자로 받아 모든 탭에서 배율을 적용한다. */

@Composable
internal fun HudSectionCard(
    title: String,
    subtitle: String? = null,
    accent: Color = HudColors.Text,
    titleSizeSp: TextUnit = 15.sp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HudColors.Elev)
            .border(1.dp, HudColors.BorderStrong, shape)
            .padding(13.dp),
    ) {
        Text(
            text = title,
            color = accent,
            fontSize = titleSizeSp,
            fontWeight = FontWeight.Bold,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = HudColors.TextMuted,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
internal fun HudField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(10.dp)
    val focusManager = LocalFocusManager.current
    val submit: () -> Unit = {
        focusManager.clearFocus()
        onImeAction?.invoke()
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(HudColors.Glass)
            .border(1.dp, HudColors.Border, shape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onDone = { submit() },
                onGo = { submit() },
                onSearch = { submit() },
                onSend = { submit() },
            ),
            visualTransformation = visualTransformation,
            textStyle = TextStyle(
                color = if (enabled) HudColors.Text else HudColors.TextMuted,
                fontSize = 13.sp,
            ),
            cursorBrush = SolidColor(HudColors.Green),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            color = HudColors.TextMuted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
internal fun HudChip(
    label: String,
    selected: Boolean,
    accent: Color = HudColors.Green,
    onClick: () -> Unit,
    fontSizeSp: TextUnit = 12.sp,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .border(1.dp, if (selected) accent.copy(alpha = 0.6f) else HudColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (selected) accent else HudColors.TextDim,
            fontSize = fontSizeSp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
internal fun HudActionButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    accent: Color = HudColors.Green,
    filled: Boolean = false,
    fontSizeSp: TextUnit = 12.5.sp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    val background = when {
        !enabled -> HudColors.Glass
        filled -> accent
        else -> HudColors.Elev
    }
    val foreground = when {
        !enabled -> HudColors.TextMuted
        filled -> HudColors.Ink
        else -> accent
    }
    val borderColor = when {
        !enabled -> HudColors.Border
        filled -> accent
        else -> accent.copy(alpha = 0.5f)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = fontSizeSp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun HudBadge(text: String, color: Color, fontSizeSp: TextUnit = 10.5.sp) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = fontSizeSp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun HudSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = HudColors.Ink,
            checkedTrackColor = HudColors.Green,
            checkedBorderColor = HudColors.Green,
            uncheckedThumbColor = HudColors.TextDim,
            uncheckedTrackColor = HudColors.Glass,
            uncheckedBorderColor = HudColors.BorderStrong,
        ),
    )
}

@Composable
internal fun HudToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = HudColors.Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                color = HudColors.TextMuted,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        HudSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** 노선 색상 배지 (예: `7` 또는 `7호선`). */
@Composable
internal fun LineBadge(line: SubwayLine, short: Boolean = true, fontSizeSp: TextUnit = 10.5.sp) {
    val color = lineColor(line)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = if (short) line.shortLabel else line.label,
            color = Color.White,
            fontSize = fontSizeSp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
