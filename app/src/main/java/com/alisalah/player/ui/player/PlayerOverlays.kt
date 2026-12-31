package com.alisalah.player.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.player.player.SleepTimerMode
import com.alisalah.player.player.SleepTimerState
import com.alisalah.player.ui.theme.BrandWhite
import com.alisalah.player.ui.theme.OneUiBlue
import com.alisalah.player.ui.theme.OneUiBlueDark
import com.alisalah.player.ui.theme.OneUiCard
import com.alisalah.player.ui.theme.OneUiPillButton
import com.alisalah.player.ui.util.FormatUtils

@Composable
internal fun PlayerToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(1.dp))
        Text(label, color = Color.White.copy(alpha = 0.88f), fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
internal fun TempSpeedPill(
    visible: Boolean,
    speed: Float,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.78f),
            shape = RoundedCornerShape(50)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.FastForward,
                    contentDescription = null,
                    tint = OneUiBlueDark,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "تسريع مؤقت ${FormatUtils.formatSpeed(speed)}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
internal fun GestureHud(
    visible: Boolean,
    hudKind: String,
    hudText: String?,
    hudSubText: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.78f),
            shape = RoundedCornerShape(22.dp)
        ) {
            when (hudKind) {
                "seek" -> Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        hudText.orEmpty(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp
                    )
                    if (!hudSubText.isNullOrEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            hudSubText,
                            color = OneUiBlueDark,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
                "brightness", "volume" -> Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (hudKind == "brightness") {
                            Icons.Default.BrightnessHigh
                        } else {
                            Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = null,
                        tint = OneUiBlueDark,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (hudKind == "brightness") "السطوع" else "الصوت",
                        color = Color.White,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        hudText.orEmpty(),
                        color = OneUiBlueDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
                else -> Text(
                    hudText.orEmpty(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                )
            }
        }
    }
}

/** شريط جانبي عمودي (نمط XPlayer): الصوت يسار الشاشة، السطوع يمينها. */
@Composable
internal fun GestureSideIndicator(
    visible: Boolean,
    kind: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .width(30.dp)
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(106.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(progress.coerceIn(0f, 1f))
                        .background(OneUiBlueDark)
                )
            }
            Spacer(Modifier.height(8.dp))
            Icon(
                imageVector = if (kind == "brightness") {
                    Icons.Default.BrightnessHigh
                } else {
                    Icons.AutoMirrored.Filled.VolumeUp
                },
                contentDescription = null,
                tint = BrandWhite,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

/** فقاعة المعاينة أسفل الشاشة أثناء السحب الأفقي للتقديم (نمط XPlayer). */
@Composable
internal fun GestureSeekPreview(
    visible: Boolean,
    targetMs: Long,
    durationMs: Long,
    deltaMs: Long,
    frame: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && durationMs > 0L,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val fraction = if (durationMs > 0L) {
            (targetMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
        ) {
            val trackWidth = maxWidth
            val bubbleWidth = 150.dp
            val thumbSize = 12.dp
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .offset(x = (trackWidth - bubbleWidth) * fraction)
                        .width(bubbleWidth)
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.85f))
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (frame != null) {
                        Image(
                            bitmap = frame,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        FormatUtils.formatDuration(targetMs),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        FormatUtils.formatSignedDuration(deltaMs),
                        color = OneUiBlueDark,
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(thumbSize)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.3f))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(fraction)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(OneUiBlueDark)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = (trackWidth - thumbSize) * fraction)
                            .size(thumbSize)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@Composable
internal fun AutoNextCard(
    visible: Boolean,
    seconds: Int,
    nextTitle: String,
    onPlayNow: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        OneUiCard(
            modifier = Modifier.width(268.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
        ) {
            Text(
                "الحلقة التالية خلال $seconds ث...",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                nextTitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                OneUiPillButton(
                    text = "تشغيل الآن",
                    onClick = onPlayNow,
                    modifier = Modifier.weight(1f)
                )
                OneUiPillButton(
                    text = "إلغاء",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    filled = false
                )
            }
        }
    }
}

@Composable
internal fun SkipIntroChip(
    seconds: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OneUiBlue,
        shape = RoundedCornerShape(50),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "تخطي المقدمة +${seconds}ث",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Default.FastForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
internal fun LockedUnlockButton(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onUnlock,
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.72f))
    ) {
        Icon(
            Icons.Default.Lock,
            contentDescription = "فتح القفل",
            tint = BrandWhite,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
internal fun SleepTimerChip(
    state: SleepTimerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when (state.mode) {
        SleepTimerMode.DURATION -> "مؤقت النوم ${FormatUtils.formatDuration(state.remainingMs)}"
        SleepTimerMode.END_OF_ITEM -> "مؤقت النوم: نهاية الحلقة"
        SleepTimerMode.OFF -> return
    }
    Surface(
        color = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(50),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Bedtime,
                contentDescription = null,
                tint = OneUiBlueDark,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}
