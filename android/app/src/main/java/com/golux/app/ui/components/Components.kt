package com.golux.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.golux.app.R
import com.golux.app.core.OrderStatus
import com.golux.app.core.Verification
import com.golux.app.ui.theme.G

// ---------------------------------------------------------------------------------------------
// Top bar — every page title sits at the very top, centered (iOS inline navigation bar).
// ---------------------------------------------------------------------------------------------

@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().background(G.background).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp)) {
            if (onBack != null) {
                CircleIconButton(
                    Icons.AutoMirrored.Rounded.ArrowBackIos, onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart), size = 36.dp, iconSize = 16.dp,
                )
            }
            Text(
                title, style = G.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 56.dp),
            )
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp), content = trailing)
        }
        HorizontalDivider(thickness = 0.5.dp, color = G.separator)
    }
}

// ---------------------------------------------------------------------------------------------
// Buttons — capsule wherever possible, circle for icon-only actions.
// ---------------------------------------------------------------------------------------------

enum class CapsuleStyle { Primary, Secondary, Destructive, Outline }

@Composable
fun CapsuleButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: CapsuleStyle = CapsuleStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 52.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val (bg, fg) = when (style) {
        CapsuleStyle.Primary -> G.primary to G.onPrimary
        CapsuleStyle.Secondary -> G.fill to G.label
        CapsuleStyle.Destructive -> G.red.copy(alpha = 0.1f) to G.red
        CapsuleStyle.Outline -> G.background to G.label
    }
    Row(
        modifier
            .height(height)
            .scale(if (pressed) 0.97f else 1f)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(bg)
            .then(if (style == CapsuleStyle.Outline) Modifier.border(1.dp, G.separator, CircleShape) else Modifier)
            .clickable(interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = fg, fontSize = if (height < 44.dp) 14.sp else 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    background: Color = G.fill,
    tint: Color = G.label,
    badge: Int = 0,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(modifier.size(size)) {
        Box(
            Modifier
                .size(size)
                .scale(if (pressed) 0.92f else 1f)
                .clip(CircleShape)
                .background(background)
                .clickable(interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize)) }
        if (badge > 0) Box(Modifier.align(Alignment.TopEnd).size(10.dp).clip(CircleShape).background(G.red))
    }
}

/** Icon in a circle with a label underneath (service shortcuts). */
@Composable
fun CircleAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(60.dp).clip(CircleShape).background(G.fill), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = G.label, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(8.dp))
        FitText(label, G.footnote.copy(color = G.label, textAlign = TextAlign.Center), minSize = 9.sp)
    }
}

// ---------------------------------------------------------------------------------------------
// Surfaces
// ---------------------------------------------------------------------------------------------

@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(18.dp),
    color: Color = G.fill,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(G.cardShape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = G.headline, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, style = G.footnote, modifier = Modifier.clip(CircleShape).clickable(onClick = onAction).padding(8.dp))
        }
    }
}

/** Grouped list container (iOS inset-grouped style). */
@Composable
fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(G.cardShape).background(G.fill), content = content)
}

@Composable
fun GroupRow(
    title: String,
    icon: ImageVector? = null,
    value: String? = null,
    showDivider: Boolean = true,
    titleColor: Color = G.label,
    onClick: (() -> Unit)? = null,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(G.background), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = titleColor, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(12.dp))
            }
            Text(title, style = G.body.copy(color = titleColor), modifier = Modifier.weight(1f))
            if (value != null) Text(value, style = G.callout.copy(color = G.secondaryLabel))
            if (onClick != null) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = G.tertiaryLabel)
        }
        if (showDivider) HorizontalDivider(Modifier.padding(start = if (icon != null) 58.dp else 16.dp), 0.5.dp, G.separator)
    }
}

// ---------------------------------------------------------------------------------------------
// Small pieces
// ---------------------------------------------------------------------------------------------

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = modifier.clip(CircleShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

fun OrderStatus.color() = when (this) {
    OrderStatus.PENDING -> G.orange
    OrderStatus.ACCEPTED -> G.blue
    OrderStatus.ARRIVED -> G.purple
    OrderStatus.ONGOING -> G.gold
    OrderStatus.COMPLETED -> G.green
    OrderStatus.CANCELLED -> G.secondaryLabel
}

@Composable
fun StatusPill(status: OrderStatus) = Pill(stringResource(status.title), status.color())

@Composable
fun VerificationPill(v: Verification) = when (v) {
    Verification.PENDING -> Pill(stringResource(R.string.review_pending), G.orange)
    Verification.VERIFIED -> Pill(stringResource(R.string.verified), G.green)
    Verification.REJECTED -> Pill(stringResource(R.string.rejected), G.red)
}

/** Monospaced Golux ID with tap-to-copy. */
@Composable
fun IdChip(id: String, modifier: Modifier = Modifier, light: Boolean = false) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val copied = stringResource(R.string.copied)
    Row(
        modifier.clip(CircleShape).background(if (light) Color.White.copy(alpha = 0.15f) else G.fill)
            .clickable {
                clipboard.setText(AnnotatedString(id))
                Toast.makeText(context, "$copied · $id", Toast.LENGTH_SHORT).show()
            }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(id, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = if (light) Color.White else G.label)
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(12.dp), tint = if (light) Color.White.copy(0.7f) else G.secondaryLabel)
    }
}

@Composable
fun Avatar(name: String, size: Dp = 44.dp, background: Color = G.fillStrong) {
    val initials = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(Modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Text(initials, fontSize = (size.value * 0.36f).sp, fontWeight = FontWeight.SemiBold, color = G.label)
    }
}

/** iOS segmented control, capsule shaped. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(CircleShape).background(G.fill).padding(3.dp)) {
        options.forEachIndexed { i, label ->
            val bg by animateColorAsState(if (i == selected) G.background else Color.Transparent, label = "seg")
            Box(
                Modifier.weight(1f).height(34.dp).clip(CircleShape).background(bg)
                    .clickable(remember { MutableInteractionSource() }, null) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                FitText(
                    label, TextStyle(
                        fontSize = 13.sp, fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (i == selected) G.label else G.secondaryLabel, textAlign = TextAlign.Center,
                    ),
                    Modifier.padding(horizontal = 4.dp), minSize = 9.sp,
                )
            }
        }
    }
}

/** Capsule search field. */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(G.fill).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = G.secondaryLabel, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = G.callout.copy(color = G.secondaryLabel))
            BasicTextField(value, onChange, singleLine = true, textStyle = G.callout, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, accent: Color = G.label) {
    Column(modifier.clip(G.cardShape).background(G.fill).padding(16.dp)) {
        FitText(label, G.footnote, minSize = 10.sp)
        Spacer(Modifier.height(6.dp))
        FitText(value, TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = (-0.4).sp), minSize = 12.sp)
    }
}

@Composable
fun EmptyState(text: String = stringResource(R.string.no_data)) {
    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Text(text, style = G.footnote)
    }
}

@Composable
fun KeyValue(key: String, value: String, mono: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Text(key, style = G.callout.copy(color = G.secondaryLabel), modifier = Modifier.width(110.dp))
        Text(
            value, style = G.callout.copy(fontFamily = if (mono) FontFamily.Monospace else null),
            textAlign = TextAlign.End, modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Single-line text that shrinks (down to [minSize]) instead of being cut off — keeps long Malay
 * labels readable on small phones.
 */
@Composable
fun FitText(text: String, style: TextStyle, modifier: Modifier = Modifier, minSize: TextUnit = 10.sp) {
    BasicText(
        text, modifier, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = minSize, maxFontSize = style.fontSize, stepSize = 0.5.sp),
    )
}

// ---------------------------------------------------------------------------------------------
// Forms
// ---------------------------------------------------------------------------------------------

/** Labelled capsule text field (single line) or rounded box ([lines] > 1). */
@Composable
fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    error: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    lines: Int = 1,
    prefix: String? = null,
    background: Color = G.fill,
) {
    Column(modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) {
            Text(label, style = G.caption)
            Spacer(Modifier.height(6.dp))
        }
        val shape = if (lines > 1) RoundedCornerShape(18.dp) else CircleShape
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (lines > 1) (lines * 22 + 24).dp else 48.dp).clip(shape).background(background)
                .then(if (error != null) Modifier.border(1.dp, G.red, shape) else Modifier)
                .padding(horizontal = 18.dp, vertical = if (lines > 1) 12.dp else 0.dp),
            verticalAlignment = if (lines > 1) Alignment.Top else Alignment.CenterVertically,
        ) {
            if (prefix != null) {
                Text(prefix, style = G.body.copy(fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.width(10.dp))
            }
            Box(Modifier.weight(1f), contentAlignment = if (lines > 1) Alignment.TopStart else Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, style = G.body.copy(color = G.tertiaryLabel), maxLines = lines, overflow = TextOverflow.Ellipsis)
                BasicTextField(
                    value, onChange, singleLine = lines == 1, minLines = lines, textStyle = G.body,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboard), modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (error != null) Text(error, style = G.caption.copy(color = G.red), modifier = Modifier.padding(start = 18.dp, top = 4.dp))
    }
}

/** Capsule chip used for single / multiple choice (cancel reasons, review tags, audiences). */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(CircleShape).background(if (selected) G.primary else G.fill)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = G.callout.copy(color = if (selected) G.onPrimary else G.label, fontWeight = FontWeight.Medium), maxLines = 1) }
}

/** Five stars; tappable when [onRate] is given. */
@Composable
fun StarRating(stars: Int, modifier: Modifier = Modifier, size: Dp = 18.dp, onRate: ((Int) -> Unit)? = null) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (onRate != null) 8.dp else 2.dp)) {
        (1..5).forEach { i ->
            Icon(
                if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline, null,
                tint = if (i <= stars) G.gold else G.tertiaryLabel,
                modifier = Modifier.size(size).then(if (onRate != null) Modifier.clip(CircleShape).clickable { onRate(i) } else Modifier),
            )
        }
    }
}

/** Simple capsule bar chart (last N days, today highlighted). Labels sit under each bar. */
@Composable
fun BarChart(values: List<Double>, labels: List<String>, modifier: Modifier = Modifier, height: Dp = 140.dp) {
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    Row(modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                val last = i == values.lastIndex
                Box(
                    Modifier.width(14.dp)
                        .height(((height.value - 24) * (v / max)).coerceAtLeast(6.0).dp)
                        .clip(CircleShape).background(if (last) G.gold else G.fillStrong),
                )
                Spacer(Modifier.height(6.dp))
                Text(labels.getOrElse(i) { "" }, style = G.caption.copy(color = if (last) G.label else G.secondaryLabel), maxLines = 1)
            }
        }
    }
}
