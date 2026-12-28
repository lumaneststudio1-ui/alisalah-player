package com.alisalah.player.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alisalah.player.BuildConfig
import com.alisalah.player.data.settings.AppSettings
import com.alisalah.player.data.settings.DecoderMode
import com.alisalah.player.data.settings.EqPreset
import com.alisalah.player.data.settings.OrientationSetting
import com.alisalah.player.data.settings.ResizeModeSetting
import com.alisalah.player.ui.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Result<AppSettings>,
    onResetSettings: () -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showHiddenDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "تم تصدير الإعدادات بنجاح", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "فشل التصدير", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
            }.onSuccess { text ->
                onImportJson(text)
                    .onSuccess { Toast.makeText(context, "تم استيراد الإعدادات بنجاح", Toast.LENGTH_SHORT).show() }
                    .onFailure { Toast.makeText(context, "ملف الإعدادات غير صالح", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    val subtitleColors = listOf(
        0xFFFFFFFFL to Color(0xFFFFFFFF),
        0xFFFFEB3BL to Color(0xFFFFEB3B),
        0xFF22D3EEL to Color(0xFF22D3EE),
        0xFF34D399L to Color(0xFF34D399)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = { Text("الإعدادات", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(2.dp)) }

            item {
                SettingsSection("التشغيل والمسلسلات", Icons.Default.PlayCircle) {
                    SwitchRow("استئناف تلقائي من آخر نقطة", settings.autoResume) {
                        onUpdate { s -> s.copy(autoResume = it) }
                    }
                    SwitchRow("تشغيل الحلقة التالية تلقائياً", settings.autoPlayNext) {
                        onUpdate { s -> s.copy(autoPlayNext = it) }
                    }
                    SwitchRow("دخول PiP تلقائي عند الخروج", settings.autoPipOnExit) {
                        onUpdate { s -> s.copy(autoPipOnExit = it) }
                    }
                    SwitchRow("إكمال الصوت بالخلفية عند الخروج", settings.backgroundPlayOnHome) {
                        onUpdate { s -> s.copy(backgroundPlayOnHome = it) }
                    }
                    SliderRow(
                        title = "مدة تخطي المقدمة",
                        valueText = "${settings.skipIntroSeconds} ثانية",
                        value = settings.skipIntroSeconds.toFloat(),
                        range = 15f..180f,
                        steps = 32
                    ) { onUpdate { s -> s.copy(skipIntroSeconds = it.toInt()) } }
                    SliderRow(
                        title = "التقديم/الترجيع بالنقر المزدوج",
                        valueText = "${settings.doubleTapSeekSeconds} ثانية",
                        value = settings.doubleTapSeekSeconds.toFloat(),
                        range = 5f..30f,
                        steps = 4
                    ) { onUpdate { s -> s.copy(doubleTapSeekSeconds = it.toInt()) } }
                    SliderRow(
                        title = "السرعة الافتراضية",
                        valueText = FormatUtils.formatSpeed(settings.defaultSpeed),
                        value = settings.defaultSpeed,
                        range = 0.5f..2.5f,
                        steps = 7
                    ) { onUpdate { s -> s.copy(defaultSpeed = it) } }
                    SliderRow(
                        title = "سرعة الضغط المطوّل",
                        valueText = FormatUtils.formatSpeed(settings.longPressSpeed),
                        value = settings.longPressSpeed,
                        range = 1.5f..3.0f,
                        steps = 5
                    ) { onUpdate { s -> s.copy(longPressSpeed = it) } }
                }
            }

            item {
                SettingsSection("الفيديو والمحرّك", Icons.Default.VideoSettings) {
                    ChoiceChipRow(
                        title = "وضع المحرّك (Decoder)",
                        options = DecoderMode.entries,
                        selected = settings.decoderMode,
                        label = { it.labelAr }
                    ) { onUpdate { s -> s.copy(decoderMode = it) } }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ChoiceChipRow(
                        title = "أبعاد العرض الافتراضية",
                        options = ResizeModeSetting.entries,
                        selected = settings.defaultResizeMode,
                        label = { it.labelAr }
                    ) { onUpdate { s -> s.copy(defaultResizeMode = it) } }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ChoiceChipRow(
                        title = "اتجاه الشاشة",
                        options = OrientationSetting.entries,
                        selected = settings.orientationMode,
                        label = { it.labelAr }
                    ) { onUpdate { s -> s.copy(orientationMode = it) } }
                    SwitchRow("إبقاء الشاشة مضاءة أثناء العرض", settings.keepScreenOn) {
                        onUpdate { s -> s.copy(keepScreenOn = it) }
                    }
                }
            }

            item {
                SettingsSection("الصوت والمعادل (EQ)", Icons.Default.Audiotrack) {
                    ChoiceChipRow(
                        title = "سقف رفع الصوت",
                        options = listOf(100, 150, 200),
                        selected = settings.volumeBoostMaxPercent,
                        label = { "$it%" }
                    ) { onUpdate { s -> s.copy(volumeBoostMaxPercent = it) } }
                    SwitchRow("تذكّر مستوى رفع الصوت", settings.rememberBoostVolume) {
                        onUpdate { s -> s.copy(rememberBoostVolume = it) }
                    }
                    SwitchRow("تفعيل معادل الصوت (EQ)", settings.eqEnabled) {
                        onUpdate { s -> s.copy(eqEnabled = it) }
                    }
                    ChoiceChipRow(
                        title = "نمط الصوت المسبق",
                        options = EqPreset.entries.filter { it != EqPreset.CUSTOM },
                        selected = settings.eqPreset,
                        label = { it.labelAr }
                    ) { preset ->
                        onUpdate { s -> s.copy(eqPreset = preset, eqBandsMb = preset.bandsMb) }
                    }
                }
            }

            item {
                SettingsSection("الترجمة العربية", Icons.Default.Subtitles) {
                    SwitchRow("تفعيل الترجمة افتراضياً", settings.subtitleEnabled) {
                        onUpdate { s -> s.copy(subtitleEnabled = it) }
                    }
                    SwitchRow("تحميل ملف الترجمة بجانب الفيديو تلقائياً", settings.subtitleAutoLoadExternal) {
                        onUpdate { s -> s.copy(subtitleAutoLoadExternal = it) }
                    }
                    SwitchRow("خط عريض", settings.subtitleBold) {
                        onUpdate { s -> s.copy(subtitleBold = it) }
                    }
                    SwitchRow("ظل خلف الحروف", settings.subtitleShadow) {
                        onUpdate { s -> s.copy(subtitleShadow = it) }
                    }
                    SliderRow(
                        title = "حجم الخط",
                        valueText = "${settings.subtitleFontSizeSp.toInt()} sp",
                        value = settings.subtitleFontSizeSp,
                        range = 14f..36f,
                        steps = 21
                    ) { onUpdate { s -> s.copy(subtitleFontSizeSp = it) } }
                    SliderRow(
                        title = "شفافية خلفية الترجمة",
                        valueText = "${settings.subtitleBgOpacity}%",
                        value = settings.subtitleBgOpacity.toFloat(),
                        range = 0f..100f,
                        steps = 19
                    ) { onUpdate { s -> s.copy(subtitleBgOpacity = it.toInt()) } }
                    SliderRow(
                        title = "الارتفاع من أسفل الشاشة",
                        valueText = "${settings.subtitleBottomPaddingDp} dp",
                        value = settings.subtitleBottomPaddingDp.toFloat(),
                        range = 8f..100f,
                        steps = 22
                    ) { onUpdate { s -> s.copy(subtitleBottomPaddingDp = it.toInt()) } }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("لون النص", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            subtitleColors.forEach { (hex, color) ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .clickable { onUpdate { s -> s.copy(subtitleTextColor = hex) } }
                                ) {
                                    if (settings.subtitleTextColor == hex) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.7f))
                                                .align(Alignment.Center)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection("إيماءات MX Player", Icons.Default.TouchApp) {
                    SwitchRow("السحب يسار للسطوع", settings.gestureBrightness) {
                        onUpdate { s -> s.copy(gestureBrightness = it) }
                    }
                    SwitchRow("السحب يمين للصوت ورفعه", settings.gestureVolume) {
                        onUpdate { s -> s.copy(gestureVolume = it) }
                    }
                    SwitchRow("السحب الأفقي للتقديم والترجيع", settings.gestureSeek) {
                        onUpdate { s -> s.copy(gestureSeek = it) }
                    }
                    SwitchRow("النقر المزدوج للتقديم/الترجيع والإيقاف", settings.gestureDoubleTap) {
                        onUpdate { s -> s.copy(gestureDoubleTap = it) }
                    }
                    SwitchRow("الضغط المطوّل لتسريع التشغيل", settings.gestureLongPressSpeed) {
                        onUpdate { s -> s.copy(gestureLongPressSpeed = it) }
                    }
                    SwitchRow("القرص للتكبير والملاءمة", settings.gesturePinchZoom) {
                        onUpdate { s -> s.copy(gesturePinchZoom = it) }
                    }
                    ChoiceChipRow(
                        title = "حساسية السحب للتقديم",
                        options = listOf(1, 2, 3),
                        selected = settings.seekSensitivity,
                        label = {
                            when (it) {
                                1 -> "هادئ"
                                3 -> "سريع"
                                else -> "متوسط"
                            }
                        }
                    ) { onUpdate { s -> s.copy(seekSensitivity = it) } }
                }
            }

            item {
                SettingsSection("المكتبة والمظهر", Icons.Default.Palette) {
                    SwitchRow("وضع AMOLED أسود نقي", settings.amoledDark) {
                        onUpdate { s -> s.copy(amoledDark = it) }
                    }
                    SwitchRow("تجميع المسلسلات تلقائياً", settings.autoGroupSeries) {
                        onUpdate { s -> s.copy(autoGroupSeries = it) }
                    }
                    SwitchRow("عرض الصور المصغرة", settings.showThumbnails) {
                        onUpdate { s -> s.copy(showThumbnails = it) }
                    }
                    SwitchRow("عرض شارة «مشاهَد»", settings.showWatchedBadge) {
                        onUpdate { s -> s.copy(showWatchedBadge = it) }
                    }
                    SwitchRow("عرض شارة الدقة (1080p / 4K)", settings.showResolutionBadge) {
                        onUpdate { s -> s.copy(showResolutionBadge = it) }
                    }
                    SwitchRow("إظهار امتداد الملف (.mkv/.mp4)", settings.showFileExtension) {
                        onUpdate { s -> s.copy(showFileExtension = it) }
                    }
                    ActionRow(
                        title = "المجلدات المخفية",
                        subtitle = "${settings.hiddenFolders.size} مجلد مخفي",
                        icon = Icons.Default.FolderOff
                    ) { showHiddenDialog = true }
                }
            }

            item {
                SettingsSection("النسخ الاحتياطي والبيانات", Icons.Default.Backup) {
                    ActionRow(
                        title = "تصدير الإعدادات (JSON)",
                        subtitle = "حفظ جميع التخصيصات في ملف",
                        icon = Icons.Default.Backup
                    ) { exportLauncher.launch("alisalah-player-settings.json") }
                    ActionRow(
                        title = "استيراد الإعدادات (JSON)",
                        subtitle = "استعادة إعداداتك من ملف محفوظ",
                        icon = Icons.Default.Backup
                    ) { importLauncher.launch(arrayOf("application/json", "text/*")) }
                    ActionRow(
                        title = "مسح سجل المشاهدة",
                        subtitle = "حذف نقاط التوقف وعلامات المشاهدة",
                        icon = Icons.Default.DeleteSweep
                    ) { showClearHistoryConfirm = true }
                    ActionRow(
                        title = "إعادة ضبط الإعدادات الافتراضية",
                        subtitle = "إرجاع كل الخيارات لحالتها الأصلية",
                        icon = Icons.Default.RestartAlt
                    ) { showResetConfirm = true }
                    ActionRow(
                        title = "حول التطبيق",
                        subtitle = "مشغّلي v${BuildConfig.VERSION_NAME} • Media3 + FFmpeg (arm64-v8a)",
                        icon = Icons.Default.Info
                    ) { }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showHiddenDialog) {
        AlertDialog(
            onDismissRequest = { showHiddenDialog = false },
            title = { Text("المجلدات المخفية") },
            text = {
                if (settings.hiddenFolders.isEmpty()) {
                    Text("لا توجد مجلدات مخفية حالياً.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        settings.hiddenFolders.forEach { path ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    path.substringAfterLast('/').ifBlank { path },
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    onUpdate { s -> s.copy(hiddenFolders = s.hiddenFolders - path) }
                                }) {
                                    Text("إظهار")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("إعادة ضبط الإعدادات؟") },
            text = { Text("سيتم إرجاع كل الإعدادات إلى القيم الافتراضية.") },
            confirmButton = {
                TextButton(onClick = {
                    onResetSettings()
                    showResetConfirm = false
                    Toast.makeText(context, "تمت إعادة الضبط", Toast.LENGTH_SHORT).show()
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("مسح سجل المشاهدة؟") },
            text = { Text("سيتم حذف جميع نقاط التوقف وعلامات المشاهدة نهائياً.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showClearHistoryConfirm = false
                    Toast.makeText(context, "تم مسح السجل", Toast.LENGTH_SHORT).show()
                }) { Text("مسح") }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChipRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option), maxLines = 1) }
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
