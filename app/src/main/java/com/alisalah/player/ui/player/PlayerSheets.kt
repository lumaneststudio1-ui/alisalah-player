package com.alisalah.player.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.alisalah.player.ui.theme.BrandPlatinum
import com.alisalah.player.ui.theme.BrandWhite
import com.alisalah.player.ui.util.FormatUtils
import kotlin.math.abs

@Composable
internal fun AudioTracksSheetContent(
    audioTracks: List<TrackOption>,
    onSelectAudio: (TrackOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text("مسارات الصوت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (audioTracks.isEmpty()) {
            Text(
                "لا توجد مسارات صوت إضافية",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            audioTracks.forEach { opt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectAudio(opt) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = opt.isSelected, onClick = { onSelectAudio(opt) })
                    Text(opt.label, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpeedSheetContent(currentSpeed: Float, onSpeedChange: (Float) -> Unit) {
    val presets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            "سرعة التشغيل: ${FormatUtils.formatSpeed(currentSpeed)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { p ->
                FilterChip(
                    selected = abs(currentSpeed - p) < 0.03f,
                    onClick = { onSpeedChange(p) },
                    label = { Text(FormatUtils.formatSpeed(p)) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Slider(
            value = currentSpeed,
            onValueChange = onSpeedChange,
            valueRange = 0.25f..3.0f
        )
        Spacer(Modifier.height(18.dp))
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
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("رفع الصوت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "$currentVolumePercent%",
                color = if (currentVolumePercent > 100) BrandWhite else BrandPlatinum,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = currentVolumePercent.toFloat(),
            onValueChange = { onVolumeChange(it.toInt()) },
            valueRange = 0f..settings.volumeBoostMaxPercent.toFloat()
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("معادل الصوت (EQ)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Switch(checked = settings.eqEnabled, onCheckedChange = onToggleEq)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EqPreset.entries.filter { it != EqPreset.CUSTOM }.forEach { preset ->
                FilterChip(
                    selected = settings.eqPreset == preset,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.labelAr) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        labels.forEachIndexed { idx, hz ->
            val currentMb = settings.eqBandsMb.getOrElse(idx) { 0 }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(hz, modifier = Modifier.width(58.dp), style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = currentMb.toFloat().coerceIn(minMb, maxMb),
                    onValueChange = { onBandChange(idx, it.toInt()) },
                    valueRange = minMb..maxMb,
                    enabled = settings.eqEnabled,
                    modifier = Modifier.weight(1f)
                )
                Text("${currentMb / 100}dB", modifier = Modifier.width(46.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(16.dp))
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
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text("مؤقت النوم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        val status = when (state.mode) {
            SleepTimerMode.DURATION -> "يتبقى ${FormatUtils.formatDuration(state.remainingMs)} ثم يتوقف التشغيل تلقائياً"
            SleepTimerMode.END_OF_ITEM -> "سيتوقف التشغيل عند نهاية الحلقة الحالية"
            SleepTimerMode.OFF -> "اختر مدة للإيقاف التلقائي"
        }
        Text(
            status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "إيقاف بعد",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { mins ->
                FilterChip(
                    selected = state.mode == SleepTimerMode.DURATION && state.totalMs == mins * 60_000L,
                    onClick = { onStartMinutes(mins) },
                    label = { Text("$mins دقيقة") }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onEndOfItem, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.mode == SleepTimerMode.END_OF_ITEM) "مُفعّل: عند نهاية الحلقة" else "عند نهاية الحلقة الحالية")
        }
        if (state.isActive) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                Text("إلغاء المؤقت")
            }
        }
        Spacer(Modifier.height(18.dp))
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("معلومات الملف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        if (item == null) {
            Text("لا توجد بيانات")
        } else {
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
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
internal fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            "$label: ",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodySmall
        )
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
