package com.komugi.workout.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.komugi.workout.ui.theme.LedgerInk
import com.komugi.workout.ui.theme.LedgerLineDark
import com.komugi.workout.ui.theme.LedgerShadowDark

/** 課程帳本的形狀：卡片 8dp、控制項 5dp、印章 3dp。 */
val LedgerCardShape = RoundedCornerShape(8.dp)
val LedgerControlShape = RoundedCornerShape(5.dp)
val LedgerStampShape = RoundedCornerShape(3.dp)
val LedgerShadowSize = 2.5.dp

/**
 * Solid offset shadow — 課程帳本的「印刷帳本」硬陰影。
 * 要在 clip / background / border 之前套用（照 class_calendar Components.kt）。
 */
fun Modifier.hardShadow(
    shape: Shape,
    color: Color,
    offsetX: Dp,
    offsetY: Dp = offsetX
): Modifier = drawBehind {
    if (color.alpha == 0f) return@drawBehind
    val outline = shape.createOutline(size, layoutDirection, this)
    translate(left = offsetX.toPx(), top = offsetY.toPx()) {
        drawOutline(outline, color)
    }
}

fun Modifier.hardShadow(shape: Shape, color: Color, offset: Dp): Modifier =
    hardShadow(shape, color, offset, offset)

/**
 * 課程帳本風格卡片：surface 卡面 + 1.5dp 強邊框 + 2.5dp hard offset shadow。
 *
 * 簽名與原本的 Material Card 用法相容（modifier / onClick / ColumnScope 內容），
 * 不加預設 contentPadding，內容自己帶 padding。
 */
@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val darkTheme = scheme.background.luminance() < 0.5f
    val borderColor = if (darkTheme) LedgerLineDark else LedgerInk
    val shadowColor = if (darkTheme) LedgerShadowDark else LedgerInk
    val shape = LedgerCardShape
    val interaction = remember { MutableInteractionSource() }

    var m = modifier
        .hardShadow(shape, shadowColor, LedgerShadowSize)
        .clip(shape)
        .background(scheme.surface)
        .border(1.5.dp, borderColor, shape)
    if (onClick != null) {
        m = m.clickable(
            interactionSource = interaction,
            indication = ripple(color = scheme.onSurface.copy(alpha = 0.5f)),
            role = Role.Button,
            onClick = onClick
        )
    }
    CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
        Column(modifier = m, content = content)
    }
}
