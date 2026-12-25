package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SoraFontFamily
import com.example.ui.theme.StreamXTheme

enum class IslandKind { INFO, OK, ERROR }

data class IslandToast(
    val message: String,
    val kind: IslandKind = IslandKind.INFO,
    val id: Long = System.nanoTime(),
)

/**
 * Animated ambient aurora backdrop echoing StreamX's Liquid Glass aesthetic.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = StreamXTheme.colors
    val bg = MaterialTheme.colorScheme.background

    Box(modifier = modifier.fillMaxSize().background(bg)) {
        if (ext.showAurora) {
            val transition = rememberInfiniteTransition(label = "aurora")
            val shift by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 16000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "aurora_shift",
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ext.auroraA, Color.Transparent),
                        center = Offset(w * (0.14f + 0.08f * shift), h * (0.06f + 0.04f * shift)),
                        radius = w * 0.85f,
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * (0.14f + 0.08f * shift), h * (0.06f + 0.04f * shift)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ext.auroraB, Color.Transparent),
                        center = Offset(w * (0.92f - 0.1f * shift), h * (0.22f + 0.06f * shift)),
                        radius = w * 0.72f,
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * (0.92f - 0.1f * shift), h * (0.22f + 0.06f * shift)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ext.auroraC, Color.Transparent),
                        center = Offset(w * (0.62f - 0.12f * shift), h * 0.92f),
                        radius = w * 0.78f,
                    ),
                    radius = w * 0.78f,
                    center = Offset(w * (0.62f - 0.12f * shift), h * 0.92f),
                )
            }
        }
        content()
    }
}

/**
 * Custom StreamX brand mark drawn cleanly with Compose Canvas.
 */
@Composable
fun StreamXLogoMark(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.27f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(ext.crimsonHi, ext.crimsonDeep),
                start = Offset.Zero,
                end = Offset(w, h),
            ),
            cornerRadius = CornerRadius(corner, corner),
        )
        val path = Path().apply {
            moveTo(w * 0.39f, h * 0.28f)
            lineTo(w * 0.39f, h * 0.72f)
            lineTo(w * 0.73f, h * 0.50f)
            close()
        }
        drawPath(path = path, color = Color.White)
    }
}

@Composable
fun StreamXWordmark(modifier: Modifier = Modifier) {
    val ext = StreamXTheme.colors
    val onBg = MaterialTheme.colorScheme.onBackground
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = onBg)) { append("STREAM") }
            withStyle(SpanStyle(color = ext.crimson)) { append("X") }
        },
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 19.sp,
        letterSpacing = 2.2.sp,
        modifier = modifier,
    )
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderWidth: Dp = 0.8.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = StreamXTheme.colors
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(ext.glassFill, ext.glassFill.copy(alpha = ext.glassFill.alpha * 0.45f)),
                ),
            )
            .border(width = borderWidth, color = ext.glassBorder, shape = shape),
        content = content,
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
) {
    val ext = StreamXTheme.colors
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_x",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(ext.shimmerBase, ext.shimmerHighlight, ext.shimmerBase),
                    start = Offset(x, 0f),
                    end = Offset(x + 320f, 120f),
                ),
            ),
    )
}

@Composable
fun LiveDot(
    color: Color = StreamXTheme.colors.liveGreen,
    size: Dp = 7.dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "live_dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "live_alpha",
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha)),
    )
}

@Composable
fun StreamXBadge(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = StreamXTheme.colors.glassFill,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    borderColor: Color = StreamXTheme.colors.glassBorder,
    leadingDotColor: Color? = null,
    leadingIcon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .border(0.7.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (leadingDotColor != null) {
            LiveDot(color = leadingDotColor, size = 6.dp)
        }
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val ext = StreamXTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ext.crimson),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                )
            }
        }
    }
}

@Composable
fun StateNoticeBox(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    retryLabel: String = "Retry",
    onRetry: (() -> Unit)? = null,
) {
    val ext = StreamXTheme.colors
    val tint = if (isError) MaterialTheme.colorScheme.error else ext.crimsonHi
    val bg = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.08f) else ext.glassFill
    val border = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.32f) else ext.glassBorder

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(20.dp))
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("retry_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(retryLabel)
            }
        }
    }
}

/**
 * Floating Dynamic Island style notification pill at the top center.
 */
@Composable
fun DynamicIslandOverlay(
    toast: IslandToast?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(tween(180)) +
                slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { -it } +
                scaleIn(initialScale = 0.72f),
            exit = fadeOut(tween(180)) +
                slideOutVertically(tween(220)) { -it } +
                scaleOut(targetScale = 0.8f),
        ) {
            val current = toast ?: return@AnimatedVisibility
            val dotColor = when (current.kind) {
                IslandKind.OK -> ext.liveGreen
                IslandKind.ERROR -> MaterialTheme.colorScheme.error
                IslandKind.INFO -> ext.infoBlue
            }
            val icon = when (current.kind) {
                IslandKind.OK -> Icons.Rounded.CheckCircle
                IslandKind.ERROR -> Icons.Rounded.ErrorOutline
                IslandKind.INFO -> Icons.Rounded.Info
            }
            Surface(
                color = Color(0xEE0B0B12),
                contentColor = Color.White,
                shape = CircleShape,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .border(0.75.dp, Color(0x33FFFFFF), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Floating translucent pill bottom navigation bar respecting system nav bar insets.
 */
@Composable
fun FloatingGlassBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val ext = StreamXTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(33.dp))
                .background(ext.navBarBg)
                .border(0.9.dp, ext.glassBorder, RoundedCornerShape(33.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            content = content,
        )
    }
}

@Composable
fun FloatingGlassNavItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    selectedIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = StreamXTheme.colors
    val activeBg = if (selected) {
        if (ext.isLight) ext.crimson.copy(alpha = 0.14f) else Color(0x2BFFFFFF)
    } else {
        Color.Transparent
    }
    val fgColor = if (selected) {
        if (ext.isLight) ext.crimson else Color.White
    } else {
        ext.mutedText
    }
    val iconColor = if (selected) {
        if (ext.isLight) ext.crimson else MaterialTheme.colorScheme.primary
    } else {
        ext.mutedText
    }

    Column(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(26.dp))
            .background(activeBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .height(52.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else icon,
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
