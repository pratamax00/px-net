package com.pratamax.pxnet.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.BuildConfig
import com.pratamax.pxnet.core.updater.ReleaseInfo
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxStr

@Composable
fun PxMonogramCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 62f
        val sy = size.height / 44f
        fun px(x: Float) = (x - 23f) * sx
        fun py(y: Float) = (y - 32f) * sy

        val pPath = Path().apply {
            fillType = PathFillType.EvenOdd
            moveTo(px(24f), py(33f))
            lineTo(px(44f), py(33f))
            cubicTo(px(51.5f), py(33f), px(55f), py(37.5f), px(55f), py(44.5f))
            cubicTo(px(55f), py(51.5f), px(51.5f), py(56f), px(44f), py(56f))
            lineTo(px(33f), py(56f))
            lineTo(px(33f), py(75f))
            lineTo(px(24f), py(75f))
            close()

            moveTo(px(33f), py(40.5f))
            lineTo(px(42.5f), py(40.5f))
            cubicTo(px(45.5f), py(40.5f), px(46.8f), py(42f), px(46.8f), py(44.5f))
            cubicTo(px(46.8f), py(47f), px(45.5f), py(48.5f), px(42.5f), py(48.5f))
            lineTo(px(33f), py(48.5f))
            close()
        }
        val xMain = Path().apply {
            moveTo(px(55f), py(33f))
            lineTo(px(64.5f), py(33f))
            lineTo(px(84f), py(75f))
            lineTo(px(74.5f), py(75f))
            close()
        }
        val xTopWing = Path().apply {
            moveTo(px(74.5f), py(33f))
            lineTo(px(84f), py(33f))
            lineTo(px(75.8f), py(50.6f))
            lineTo(px(71.1f), py(40.3f))
            close()
        }
        val xBotWing = Path().apply {
            moveTo(px(63.2f), py(57.4f))
            lineTo(px(67.9f), py(67.7f))
            lineTo(px(64.5f), py(75f))
            lineTo(px(55f), py(75f))
            close()
        }
        drawPath(pPath, color = Color.White)
        drawPath(xMain, color = Color.White)
        drawPath(xTopWing, color = Color(0xFFD4D4D8))
        drawPath(xBotWing, color = Color(0xFFD4D4D8))
    }
}

/**
 * 1:1 Compact Header Logo per PX Suite BRAND-GUIDELINES.md (42dp x 42dp, radius 11dp).
 */
@Composable
fun PxCompactLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color.Black)
            .border(1.dp, Color(0xFF262626), RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PxMonogramCanvas(modifier = Modifier.size(width = 25.dp, height = 18.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "NET",
                fontSize = 5.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.0.sp,
                color = Color(0xFFD4D4D8)
            )
        }
    }
}

/**
 * 1:1 Splash Screen per PX Suite BRAND-GUIDELINES.md (92dp x 92dp, radius 22dp).
 */
@Composable
fun PxSplashScreen() {
    val s = PxStr.current
    val infiniteTransition = rememberInfiniteTransition(label = "splash_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .padding(horizontal = 32.dp, vertical = 48.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black)
                    .border(1.dp, Color(0xFF262626), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    PxMonogramCanvas(modifier = Modifier.size(width = 56.dp, height = 40.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "NET",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.6.sp,
                        color = Color(0xFFD4D4D8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "PX-NET",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = PxColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = s.splashSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = PxColors.TextMuted
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = PxColors.Primary,
                trackColor = PxColors.SurfaceElevated,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = s.splashLoading,
                style = MaterialTheme.typography.labelMedium,
                color = PxColors.TextMuted
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = PxColors.TextMuted
            )
        }
    }
}

/**
 * Anti-overlap in-app update banner placed inline below header.
 */
@Composable
fun FloatingUpdateBanner(
    release: ReleaseInfo,
    isDownloading: Boolean,
    downloadProgress: Float,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = PxStr.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = PxColors.Surface,
        border = BorderStroke(1.dp, PxColors.RunningBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${s.updateAvailablePrefix} ${release.tagName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = PxColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = release.changelog,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PxColors.TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (isDownloading) {
                    CircularProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = PxColors.RunningGreen,
                        trackColor = PxColors.SurfaceElevated
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PxColors.Primary,
                            modifier = Modifier.clickable(onClick = onUpdateClick)
                        ) {
                            Text(
                                text = s.updateNow,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PxColors.OnPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = PxColors.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PxCard(
    modifier: Modifier = Modifier,
    borderColor: Color = PxColors.Border,
    padding: Dp = 14.dp,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = PxColors.Surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}

@Composable
fun PxSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = PxColors.TextMuted,
        letterSpacing = 0.6.sp,
        modifier = modifier.padding(bottom = 8.dp)
    )
}
