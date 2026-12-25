package com.melody.downloader.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.melody.downloader.ui.theme.LocalMelodyColors
import com.melody.downloader.ui.theme.MelodyIcons
import com.melody.downloader.ui.theme.horizontalCutoutPadding
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Matching Option 6 — Still Water Ripple badge used in the header and Quick-Share pop-up.
 */
@Composable
fun RippleLogoBadge(
    modifier: Modifier = Modifier,
    sizeDp: Int = 56
) {
    Surface(
        shape = RoundedCornerShape((sizeDp * 0.3f).dp),
        color = Color.Transparent,
        shadowElevation = if (sizeDp >= 44) 10.dp else 4.dp,
        modifier = modifier.size(sizeDp.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF5CC2FF), Color(0xFF2E8FF2), Color(0xFF1E65D0))
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f
                listOf(0.38f to 0.36f, 0.60f to 0.24f, 0.82f to 0.14f).forEach { (factor, alpha) ->
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = r * factor,
                        center = c,
                        style = Stroke(width = (sizeDp * 0.025f).dp.toPx().coerceAtLeast(1f))
                    )
                }
            }
            Icon(
                imageVector = MelodyIcons.MusicNote,
                contentDescription = "Melody logo",
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.56f).dp)
            )
        }
    }
}

/**
 * Design Option B: Vibrant curved electric-to-sky blue hero header with subtle
 * soundwave bars, Option 6 ripple logo badge, and overlapping URL pill bar.
 * Adapts cleanly for portrait and landscape + display cutouts.
 */
@Composable
fun WaveHeader(
    urlText: String,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onSubmitUrl: () -> Unit,
    animatedWave: Boolean,
    compactLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodyColors.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val headerBodyHeight = if (compactLandscape) 124.dp else 172.dp
    val totalHeight = statusBarTop + headerBodyHeight

    val wavePhase = if (animatedWave) {
        val transition = rememberInfiniteTransition(label = "wave")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        phase
    } else {
        0.6f
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Curved Gradient Background + Soundwave Silhouette
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            val w = size.width
            val h = size.height
            val curveDrop = if (compactLandscape) 24.dp.toPx() else 32.dp.toPx()

            val headerPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - curveDrop)
                quadraticTo(w * 0.5f, h + 12.dp.toPx(), 0f, h - curveDrop)
                close()
            }

            drawPath(
                path = headerPath,
                brush = Brush.linearGradient(
                    colors = listOf(colors.vibrant, colors.primary),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // Playful right-aligned soundwave equalizer silhouette
            val barCount = if (compactLandscape) 30 else 24
            val barWidth = 4.dp.toPx()
            val gap = 4.dp.toPx()
            val totalWidth = barCount * (barWidth + gap)
            val startX = w - totalWidth + 14.dp.toPx()
            val centerY = statusBarTop.toPx() + headerBodyHeight.toPx() * 0.42f

            for (i in 0 until barCount) {
                val normalized = i.toFloat() / (barCount - 1)
                val envelope = sin(normalized * PI).toFloat()
                val ripple = 0.52f + 0.48f * abs(sin(wavePhase + i * 0.48f))
                val maxBar = if (compactLandscape) 42.dp.toPx() else 62.dp.toPx()
                val barHeight = 10.dp.toPx() + maxBar * envelope * ripple
                val x = startX + i * (barWidth + gap)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f + 0.12f * envelope),
                    topLeft = Offset(x, centerY - barHeight / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        // Foreground Branding Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = statusBarTop + if (compactLandscape) 10.dp else 20.dp,
                    start = 20.dp,
                    end = 20.dp
                )
                .horizontalCutoutPadding()
        ) {
            RippleLogoBadge(sizeDp = if (compactLandscape) 46 else 58)

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = "Melody",
                    color = Color.White,
                    fontSize = if (compactLandscape) 24.sp else 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                    lineHeight = if (compactLandscape) 26.sp else 32.sp
                )
                Text(
                    text = "MP3/MP4 Downloader",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = if (compactLandscape) 12.5.sp else 14.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.1.sp
                )
            }
        }

        // Floating Overlapping Pill URL Input Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .offset(y = 22.dp)
                .padding(horizontal = 18.dp)
                .horizontalCutoutPadding(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(32.dp),
                        ambientColor = colors.primary.copy(alpha = 0.25f),
                        spotColor = colors.primary.copy(alpha = 0.28f)
                    ),
                shape = RoundedCornerShape(32.dp),
                color = colors.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = MelodyIcons.Link,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(21.dp)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (urlText.isEmpty()) {
                            Text(
                                text = "Paste YouTube link here…",
                                color = colors.inkMuted,
                                fontSize = 15.sp,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = urlText,
                            onValueChange = onUrlChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.inkPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = { onSubmitUrl() }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (urlText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.softTint)
                                .clickable(onClick = onClearClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear URL",
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onPasteClick,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            text = "Paste",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
