package com.golux.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** iOS-inspired palette. Light mode only: background is pure white. Mirrors ios/Golux/DesignSystem/Theme.swift. */
object G {
    val background = Color(0xFFFFFFFF)
    val fill = Color(0xFFF5F5F7)          // secondary surfaces, cards, inputs
    val fillStrong = Color(0xFFE9E9EE)
    val separator = Color(0xFFE5E5EA)
    val label = Color(0xFF111111)
    val secondaryLabel = Color(0xFF8E8E93)
    val tertiaryLabel = Color(0xFFC7C7CC)
    val primary = Color(0xFF111111)       // capsule buttons
    val onPrimary = Color(0xFFFFFFFF)
    val gold = Color(0xFFB8935A)          // brand accent, used sparingly
    val green = Color(0xFF34C759)
    val orange = Color(0xFFFF9500)
    val red = Color(0xFFFF3B30)
    val blue = Color(0xFF007AFF)
    val purple = Color(0xFFAF52DE)

    val cardShape = RoundedCornerShape(22.dp)
    val rowShape = RoundedCornerShape(16.dp)

    val title = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = label)
    val headline = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = label, letterSpacing = (-0.3).sp)
    val body = TextStyle(fontSize = 16.sp, color = label)
    val callout = TextStyle(fontSize = 15.sp, color = label)
    val footnote = TextStyle(fontSize = 13.sp, color = secondaryLabel)
    val caption = TextStyle(fontSize = 11.sp, color = secondaryLabel)
    val number = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, color = label, letterSpacing = (-0.8).sp)
}

@Composable
fun GoluxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = G.primary,
            onPrimary = G.onPrimary,
            background = G.background,
            surface = G.background,
            surfaceVariant = G.fill,
            onSurface = G.label,
            onSurfaceVariant = G.secondaryLabel,
            outline = G.separator,
        ),
        content = content,
    )
}
