package com.zelagentic.studio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ZelColors.Border,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = ZelColors.Surface,
        shadowElevation = 12.dp,
        tonalElevation = 2.dp,
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(borderColor, borderColor.copy(alpha = 0.08f)))
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(listOf(Color(0x26FFFFFF), Color(0x08FFFFFF)))
                )
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun GlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = ZelColors.Emerald
) {
    val shape = RoundedCornerShape(14.dp)
    val tint = if (enabled) accent else ZelColors.TextMuted
    Box(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 14.dp else 0.dp,
                shape = shape,
                ambientColor = tint,
                spotColor = tint
            )
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(tint.copy(alpha = if (enabled) 0.95f else 0.25f), tint.copy(alpha = if (enabled) 0.65f else 0.15f))
                )
            )
            .border(1.dp, tint.copy(alpha = 0.8f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) Color(0xFF00110A) else ZelColors.TextMuted,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier.padding(top = 14.dp, bottom = 6.dp),
        color = ZelColors.Emerald,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp,
        style = MaterialTheme.typography.labelSmall
    )
}

@Composable
fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier,
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(12.dp),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZelColors.Emerald,
            unfocusedBorderColor = ZelColors.Border,
            focusedLabelColor = ZelColors.Emerald,
            unfocusedLabelColor = ZelColors.TextMuted,
            cursorColor = ZelColors.Emerald,
            focusedTextColor = ZelColors.TextPrimary,
            unfocusedTextColor = ZelColors.TextPrimary
        )
    )
}

@Composable
fun ZelChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = ZelColors.Emerald
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.25f) else Color.Transparent)
            .border(1.dp, accent.copy(alpha = if (selected) 0.9f else 0.3f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) accent else ZelColors.TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
