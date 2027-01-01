package com.alisalah.player.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.player.player.SleepTimerMode
import kotlin.math.abs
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
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (active) OneUiBlueDark else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (active) OneUiBlueDark.copy(alpha = 0.20f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            color = if (active) OneUiBlueDark else Color.White.copy(alpha = 0.82f),
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

/** زر دائري زجاجي داكن لأزرار المشغّل العلوية. */
@Composable
internal fun PlayerGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 38.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.36f))
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** شريط تقدّم One UI رفيع مع مقبض دائري أبيض. */
@Composable
internal fun OneUiPlayerSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragTargetMs by remember { mutableLongStateOf(0L) }
    val fraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    BoxWithConstraints(
        modifier = modifier
            .height(30.dp)
            .pointerInput(durationMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (durationMs <= 0L) return@awaitEachGesture
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    var target = ((down.position.x.coerceIn(0f, w) / w) * durationMs).toLong()
                    dragTargetMs = target
                    onSeekPreview(target)
                    var dragging = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!dragging && abs(change.position.x - down.position.x) > viewConfiguration.touchSlop) {
                            dragging = true
                        }
                        if (dragging) {
                            target = ((change.position.x.coerceIn(0f, w) / w) * durationMs).toLong()
                            dragTargetMs = target
                            onSeekPreview(target)
                            change.consume()
                        }
                    }
                    onSeekCommit(dragTargetMs)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val thumb = 14.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.26f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(OneUiBlueDark)
        )
        Box(
            modifier = Modifier
                .offset(x = (maxWidth - thumb) * fraction)
                .size(thumb)
                .clip(CircleShape)
                .background(Color.White)
        )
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
            color = Color(0xCC0A0A0A),
            shape = RoundedCornerShape(24.dp)
        ) {
            when (hudKind) {
                "seek" -> Column(
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 13.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        hudText.orEmpty(),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 27.sp
                    )
                    if (!hudSubText.isNullOrEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            hudSubText,
                            color = OneUiBlueDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
                "brightness", "volume" -> Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(OneUiBlueDark.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hudKind == "brightness") {
                                Icons.Default.BrightnessHigh
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            tint = OneUiBlueDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text(
                            if (hudKind == "brightness") "السطوع" else "الصوت",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            hudText.orEmpty(),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp
                        )
                    }
                }
                else -> Text(
                    hudText.orEmpty(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }
    }
}

/** شريط جانبي عمودي (نمط XPlayer): السطوع يسار الشاشة، والصوت يمينها. */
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
                .width(28.dp)
                .background(Color.Black.copy(alpha = 0.64f), RoundedCornerShape(50))
                .padding(vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(100.dp)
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

@Composable
internal fun AbRepeatChip(
    startMs: Long?,
    endMs: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (startMs == null) return
    val text = if (endMs != null) {
        "A–B: ${FormatUtils.formatDuration(startMs)} → ${FormatUtils.formatDuration(endMs)}"
    } else {
        "A: ${FormatUtils.formatDuration(startMs)} • اختر B"
    }
    Surface(
        color = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(50),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            color = OneUiBlueDark,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

/** مؤشر نسخ وتجهيز ملفات الروت الكبيرة داخل المشغّل حتى لا تظهر شاشة سوداء صامتة. */
@Composable
internal fun RootCopyOverlay(
    fileName: String,
    copiedBytes: Long,
    totalBytes: Long,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xEE141418),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth(0.84f)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "جارٍ تجهيز ملف الروت...",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                fileName,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            if (fraction >= 0f) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = OneUiBlueDark,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "${FormatUtils.formatFileSize(copiedBytes)} / ${FormatUtils.formatFileSize(totalBytes)} (${(fraction * 100).toInt()}%)",
                    color = OneUiBlueDark,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            } else {
                androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = OneUiBlueDark,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    FormatUtils.formatFileSize(copiedBytes),
                    color = OneUiBlueDark,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/** شارة تراكمية جانبية عند النقر المزدوج المتكرر للتقديم/الترجيع (+10 / +20 / +30ث). */
@Composable
internal fun CumulativeDoubleTapBadge(
    visible: Boolean,
    seconds: Int,
    forward: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && seconds > 0,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = if (forward) "+${seconds}ث ⏩" else "⏪ -${seconds}ث",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}
