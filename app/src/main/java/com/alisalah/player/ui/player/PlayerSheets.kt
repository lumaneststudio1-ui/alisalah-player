package com.alisalah.player.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.player.data.settings.AppSettings
import com.alisalah.player.data.settings.DecoderMode
import com.alisalah.player.data.settings.EqPreset
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.TrackOption
import com.alisalah.player.player.PlayerHolder
import com.alisalah.player.player.SleepTimerMode
import com.alisalah.player.player.SleepTimerState
import com.alisalah.player.ui.theme.OneUiCard
import com.alisalah.player.ui.theme.OneUiChip
import com.alisalah.player.ui.theme.OneUiPillButton
import com.alisalah.player.ui.theme.OneUiSwitch
import com.alisalah.player.ui.util.FormatUtils
import kotlin.math.abs

@Composable
private fun SheetHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(bottom = 14.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OneUiSheetSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
            disabledThumbColor = MaterialTheme.colorScheme.outline,
            disabledActiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            disabledInactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    )
}

@Composable
internal fun AudioTracksSheetContent(
    audioTracks: List<TrackOption>,
    onSelectAudio: (TrackOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SheetHeader("مسارات الصوت")
        if (audioTracks.isEmpty()) {
            Text(
                "لا توجد مسارات صوت إضافية",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        } else {
            audioTracks.forEach { opt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (opt.isSelected) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent
                        )
                        .clickable { onSelectAudio(opt) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = opt.isSelected,
                        onClick = { onSelectAudio(opt) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary,
                            unselectedColor = MaterialTheme.colorScheme.outline
                        )
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        opt.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (opt.isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpeedSheetContent(currentSpeed: Float, onSpeedChange: (Float) -> Unit) {
    val presets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        SheetHeader(
            title = "سرعة التشغيل",
            subtitle = "السرعة الحالية: ${FormatUtils.formatSpeed(currentSpeed)}"
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { p ->
                OneUiChip(
                    label = FormatUtils.formatSpeed(p),
                    selected = abs(currentSpeed - p) < 0.03f,
                    onClick = { onSpeedChange(p) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        OneUiSheetSlider(
            value = currentSpeed,
            onValueChange = onSpeedChange,
            valueRange = 0.25f..3.0f,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AudioEqSheetContent(
    settings: AppSettings,
    currentVolumePercent: Int,
    onVolumeChange: (Int) -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit
) {
    val labels = remember { PlayerHolder.audioEffects.getBandLabelsHz() }
    val range = remember { PlayerHolder.audioEffects.getBandLevelRange() }
    val minMb = range.first.toFloat()
    val maxMb = range.second.toFloat()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        SheetHeader("الصوت والمعادل")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "رفع الصوت",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (currentVolumePercent > 100) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    "$currentVolumePercent%",
                    color = if (currentVolumePercent > 100) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        OneUiSheetSlider(
            value = currentVolumePercent.toFloat(),
            onValueChange = { onVolumeChange(it.toInt()) },
            valueRange = 0f..settings.volumeBoostMaxPercent.toFloat(),
            modifier = Modifier.fillMaxWidth()
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "معادل الصوت (EQ)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            OneUiSwitch(checked = settings.eqEnabled, onCheckedChange = onToggleEq)
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EqPreset.entries.filter { it != EqPreset.CUSTOM }.forEach { preset ->
                OneUiChip(
                    label = preset.labelAr,
                    selected = settings.eqPreset == preset,
                    onClick = { onSelectPreset(preset) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        labels.forEachIndexed { idx, hz ->
            val currentMb = settings.eqBandsMb.getOrElse(idx) { 0 }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    hz,
                    modifier = Modifier.width(58.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OneUiSheetSlider(
                    value = currentMb.toFloat().coerceIn(minMb, maxMb),
                    onValueChange = { onBandChange(idx, it.toInt()) },
                    valueRange = minMb..maxMb,
                    enabled = settings.eqEnabled,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${currentMb / 100}dB",
                    modifier = Modifier.width(46.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SleepTimerSheetContent(
    state: SleepTimerState,
    onStartMinutes: (Int) -> Unit,
    onEndOfItem: () -> Unit,
    onCancel: () -> Unit
) {
    val presets = listOf(10, 15, 30, 45, 60, 90)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        val status = when (state.mode) {
            SleepTimerMode.DURATION -> "يتبقى ${FormatUtils.formatDuration(state.remainingMs)} ثم يتوقف التشغيل تلقائياً"
            SleepTimerMode.END_OF_ITEM -> "سيتوقف التشغيل عند نهاية الحلقة الحالية"
            SleepTimerMode.OFF -> "اختر مدة للإيقاف التلقائي"
        }
        SheetHeader(title = "مؤقت النوم", subtitle = status)
        Text(
            "إيقاف بعد",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { mins ->
                OneUiChip(
                    label = "$mins دقيقة",
                    selected = state.mode == SleepTimerMode.DURATION && state.totalMs == mins * 60_000L,
                    onClick = { onStartMinutes(mins) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        OneUiPillButton(
            text = if (state.mode == SleepTimerMode.END_OF_ITEM) "مُفعّل: عند نهاية الحلقة" else "عند نهاية الحلقة الحالية",
            onClick = onEndOfItem,
            modifier = Modifier.fillMaxWidth(),
            filled = state.mode == SleepTimerMode.END_OF_ITEM
        )
        if (state.isActive) {
            Spacer(Modifier.height(10.dp))
            OneUiPillButton(
                text = "إلغاء المؤقت",
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                filled = false
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun FileInfoSheetContent(
    item: MediaItemModel?,
    durationMs: Long,
    decoderMode: DecoderMode
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        SheetHeader("معلومات الملف")
        if (item == null) {
            Text(
                "لا توجد بيانات",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        } else {
            OneUiCard(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoLine("الاسم", item.displayName)
                    InfoLine("المجلد", item.folderPath)
                    InfoLine("المدة", FormatUtils.formatDuration(durationMs.coerceAtLeast(item.durationMs)))
                    InfoLine("الحجم", FormatUtils.formatFileSize(item.sizeBytes))
                    if (!item.isAudio && item.width > 0) {
                        InfoLine("الدقة", "${item.width} × ${item.height} (${item.resolutionLabel ?: ""})")
                    }
                    InfoLine("النوع", item.mimeType)
                    InfoLine("المحرّك", decoderMode.labelAr)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            "$label: ",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(68.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
