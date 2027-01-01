package com.alisalah.player.ui.player

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.player.data.settings.PlayerRepeatMode
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.ui.util.FormatUtils
import com.alisalah.player.ui.theme.OneUiBlue
import com.alisalah.player.ui.theme.OneUiBlueDark
import kotlin.math.abs

/**
 * واجهة مخصّصة وأنيقة بأسلوب One UI لتشغيل الملفات الصوتية بدل شاشة الفيديو السوداء.
 */
@Composable
internal fun AudioPlayerView(
    item: MediaItemModel?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    repeatMode: PlayerRepeatMode,
    shuffleEnabled: Boolean,
    hasPrev: Boolean,
    hasNext: Boolean,
    sleepActive: Boolean,
    sleepLabel: String,
    boostOrEqActive: Boolean,
    onBack: () -> Unit,
    onBackground: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenMore: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "audioPulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isPlaying) 1.045f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A1628),
                        Color(0xFF05080F),
                        Color(0xFF000000)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerGlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    onClick = onBack
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "مشغّل الصوت",
                    color = Color.White.copy(alpha = 0.85f),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.weight(1f))
                PlayerGlassIconButton(
                    icon = Icons.Default.Headphones,
                    contentDescription = "تشغيل بالخلفية",
                    onClick = onBackground
                )
            }

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(220.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(48.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                OneUiBlue.copy(alpha = 0.40f),
                                Color(0xFF1A2842),
                                Color(0xFF0D131F)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Audiotrack,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(92.dp)
                )
            }

            Spacer(Modifier.height(30.dp))

            Text(
                text = item?.titleWithoutExt ?: "ملف صوتي",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = item?.folderName ?: "",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.weight(1f))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OneUiPlayerSeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onSeekPreview = onSeekPreview,
                        onSeekCommit = onSeekCommit,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            FormatUtils.formatDuration(positionMs),
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp
                        )
                        Text(
                            FormatUtils.formatDuration(durationMs),
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            Icons.Default.Shuffle,
                            contentDescription = "عشوائي",
                            tint = if (shuffleEnabled) OneUiBlueDark else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = onPrev, enabled = hasPrev) {
                        Icon(
                            Icons.Default.SkipPrevious,
                            contentDescription = "السابق",
                            tint = if (hasPrev) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(OneUiBlue)
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "تشغيل/إيقاف",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    IconButton(onClick = onNext, enabled = hasNext) {
                        Icon(
                            Icons.Default.SkipNext,
                            contentDescription = "التالي",
                            tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(onClick = onToggleRepeat) {
                        Icon(
                            if (repeatMode == PlayerRepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "تكرار",
                            tint = if (repeatMode != PlayerRepeatMode.OFF) OneUiBlueDark else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerToolButton(
                    icon = Icons.Default.Speed,
                    label = FormatUtils.formatSpeed(playbackSpeed),
                    modifier = Modifier.weight(1f),
                    active = abs(playbackSpeed - 1f) > 0.01f,
                    onClick = onOpenSpeed
                )
                PlayerToolButton(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    label = "القائمة",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenQueue
                )
                PlayerToolButton(
                    icon = Icons.Default.GraphicEq,
                    label = "الصوت",
                    modifier = Modifier.weight(1f),
                    active = boostOrEqActive,
                    onClick = onOpenEq
                )
                PlayerToolButton(
                    icon = Icons.Default.Bedtime,
                    label = sleepLabel,
                    modifier = Modifier.weight(1f),
                    active = sleepActive,
                    onClick = onOpenSleep
                )
                PlayerToolButton(
                    icon = Icons.Default.MoreHoriz,
                    label = "المزيد",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenMore
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
