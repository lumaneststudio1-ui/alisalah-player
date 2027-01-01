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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.alisalah.player.data.settings.LibraryTab
import com.alisalah.player.data.settings.OrientationSetting
import com.alisalah.player.data.settings.PlayerRepeatMode
import com.alisalah.player.data.settings.ResizeModeSetting
import com.alisalah.player.data.settings.SystemBarsMode
import com.alisalah.player.data.settings.ThemeMode
import com.alisalah.player.root.RootMediaCache
import com.alisalah.player.root.RootShell
import com.alisalah.player.ui.theme.LocalOneUiDark
import com.alisalah.player.ui.theme.OneUiCard
import com.alisalah.player.ui.theme.OneUiChip
import com.alisalah.player.ui.theme.OneUiCircularIconButton
import com.alisalah.player.ui.theme.OneUiIconBadge
import com.alisalah.player.ui.theme.OneUiPositive
import com.alisalah.player.ui.theme.OneUiSectionLabel
import com.alisalah.player.ui.theme.OneUiSettingsDivider
import com.alisalah.player.ui.theme.OneUiSwitch
import com.alisalah.player.ui.theme.oneUiBadgeColors
import com.alisalah.player.ui.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Result<Int>,
    onResetSettings: () -> Unit,
    onClearHistory: () -> Unit,
    onRemoveFolderLock: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showHiddenDialog by remember { mutableStateOf(false) }
    var showLockedDialog by remember { mutableStateOf(false) }
    var showCustomRootDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var rootBusy by remember { mutableStateOf(false) }
    var rootCacheBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(settings.rootEnabled) {
        rootCacheBytes = withContext(Dispatchers.IO) {
            RootMediaCache.cacheSizeBytes(context)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    Toast.makeText(context, "تم تصدير الإعدادات وسجل المشاهدة بنجاح", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "فشل التصدير", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: ""
                    }
                }.onSuccess { text ->
                    onImportBackupJson(text)
                        .onSuccess { count ->
                            val msg = if (count > 0) "تم استيراد الإعدادات و$count سجل مشاهدة"
                            else "تم استيراد الإعدادات بنجاح"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                        .onFailure {
                            Toast.makeText(context, "ملف النسخة الاحتياطية غير صالح", Toast.LENGTH_SHORT).show()
                        }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OneUiCircularIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        onClick = onBack
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(
                        "الإعدادات",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                SettingsSection("المظهر", Icons.Default.Palette) {
                    ChoiceChipRow(
                        title = "مظهر التطبيق",
                        subtitle = "واجهة One UI — فاتح أو داكن أو حسب النظام",
                        options = ThemeMode.entries,
                        selected = settings.themeMode,
                        label = { it.labelAr }
                    ) { mode -> onUpdate { s -> s.copy(themeMode = mode) } }
                    SwitchRow(
                        title = "أسود OLED حقيقي (AMOLED)",
                        subtitle = "خلفية سوداء نقية في الوضع الداكن لتوفير البطارية",
                        checked = settings.amoledDark,
                        showBadge = false,
                        showDivider = false
                    ) { onUpdate { s -> s.copy(amoledDark = it) } }
                }
            }

            item {
                SettingsSection("المكتبة والعرض", Icons.Default.Folder) {
                    ChoiceChipRow(
                        title = "التبويب الافتراضي عند الفتح",
                        options = LibraryTab.entries,
                        selected = settings.defaultTab,
                        label = { it.labelAr }
                    ) { tab -> onUpdate { s -> s.copy(defaultTab = tab) } }
                    SliderRow(
                        title = "إخفاء الفيديوهات القصيرة",
                        valueText = if (settings.minVideoDurationSec == 0) "إظهار الكل" else "أقل من ${settings.minVideoDurationSec}ث",
                        value = settings.minVideoDurationSec.toFloat(),
                        range = 0f..120f,
                        steps = 23
                    ) { v -> onUpdate { s -> s.copy(minVideoDurationSec = ((v / 5f).toInt() * 5).coerceIn(0, 300)) } }
                    SwitchRow(
                        title = "تجميع المسلسلات تلقائياً",
                        icon = Icons.Default.PlayCircle,
                        badgeKey = "blue",
                        checked = settings.autoGroupSeries
                    ) { onUpdate { s -> s.copy(autoGroupSeries = it) } }
                    SwitchRow(
                        title = "عرض الصور المصغرة",
                        icon = Icons.Default.Folder,
                        badgeKey = "orange",
                        checked = settings.showThumbnails
                    ) { onUpdate { s -> s.copy(showThumbnails = it) } }
                    SwitchRow(
                        title = "عرض شارة «مشاهَد»",
                        icon = Icons.Default.CheckCircle,
                        badgeKey = "green",
                        checked = settings.showWatchedBadge
                    ) { onUpdate { s -> s.copy(showWatchedBadge = it) } }
                    SwitchRow(
                        title = "عرض شارة الدقة (1080p / 4K)",
                        icon = Icons.Default.VideoSettings,
                        badgeKey = "violet",
                        checked = settings.showResolutionBadge
                    ) { onUpdate { s -> s.copy(showResolutionBadge = it) } }
                    SwitchRow(
                        title = "إظهار امتداد الملف (.mkv/.mp4)",
                        icon = Icons.Default.Info,
                        badgeKey = "teal",
                        checked = settings.showFileExtension
                    ) { onUpdate { s -> s.copy(showFileExtension = it) } }
                    ActionRow(
                        title = "المجلدات المخفية",
                        subtitle = "${settings.hiddenFolders.size} مجلد مخفي",
                        icon = Icons.Default.FolderOff,
                        badgeKey = "red"
                    ) { showHiddenDialog = true }
                    ActionRow(
                        title = "المجلدات المحمية",
                        subtitle = "${settings.lockedFolders.size} مجلد محمي (بصمة / رمز الجهاز)",
                        icon = Icons.Default.Lock,
                        badgeKey = "red",
                        showDivider = false
                    ) { showLockedDialog = true }
                }
            }

            item {
                SettingsSection("التشغيل والمسلسلات", Icons.Default.PlayCircle) {
                    SwitchRow(
                        title = "استئناف تلقائي من آخر نقطة",
                        checked = settings.autoResume,
                        showBadge = false
                    ) { onUpdate { s -> s.copy(autoResume = it) } }
                    SwitchRow(
                        title = "تشغيل الحلقة التالية تلقائياً",
                        checked = settings.autoPlayNext,
                        showBadge = false
                    ) { onUpdate { s -> s.copy(autoPlayNext = it) } }
                    SwitchRow(
                        title = "تذكّر السرعة لكل ملف",
                        checked = settings.rememberSpeedPerFile,
                        showBadge = false
                    ) { onUpdate { s -> s.copy(rememberSpeedPerFile = it) } }
                    SwitchRow(
                        title = "خفت الصوت التدريجي مع مؤقت النوم",
                        subtitle = "خفض الصوت بهدوء آخر 30 ثانية قبل الإيقاف",
                        checked = settings.sleepFadeOutEnabled,
                        showBadge = false
                    ) { onUpdate { s -> s.copy(sleepFadeOutEnabled = it) } }
                    ChoiceChipRow(
                        title = "وضع التكرار الافتراضي",
                        options = PlayerRepeatMode.entries,
                        selected = settings.repeatMode,
                        label = { it.labelAr }
                    ) { mode -> onUpdate { s -> s.copy(repeatMode = mode) } }
                    SwitchRow(
                        title = "استمرار التشغيل بالخلفية عند الرجوع أو الخروج",
                        subtitle = "يبقى الفيديو أو الصوت شغّالاً عند الرجوع للمكتبة أو الخروج أو إطفاء الشاشة",
                        checked = settings.backgroundPlayOnHome,
                        showBadge = false
                    ) { onUpdate { s -> s.copy(backgroundPlayOnHome = it) } }
                    SwitchRow(
                        title = "دخول PiP تلقائي عند الخروج (بدل الخلفية)",
                        subtitle = "يُفعّل تلقائياً فقط عند إيقاف التشغيل بالخلفية؛ زر PiP داخل المشغّل يعمل دائماً",
                        checked = settings.autoPipOnExit,
                        showBadge = false
                    ) { onUpdate { s -> s.copy(autoPipOnExit = it) } }
                    SliderRow(
                        title = "مدة تخطي المقدمة الافتراضية",
                        valueText = "${settings.skipIntroSeconds} ثانية",
                        value = settings.skipIntroSeconds.toFloat(),
                        range = 0f..180f,
                        steps = 35
                    ) { onUpdate { s -> s.copy(skipIntroSeconds = ((it / 5f).toInt() * 5).coerceIn(0, 180)) } }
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
                        steps = 5,
                        showDivider = false
                    ) { onUpdate { s -> s.copy(longPressSpeed = it) } }
                }
            }

            item {
                SettingsSection("الفيديو والمحرّك", Icons.Default.VideoSettings) {
                    ChoiceChipRow(
                        title = "شريط الحالة وأزرار التنقل في المشغّل",
                        subtitle = "ظهور الستارة وأزرار التنقل وتناسق أبعاد الفيديو مع شاشة الهاتف",
                        options = SystemBarsMode.entries,
                        selected = settings.systemBarsMode,
                        label = { it.labelAr }
                    ) { mode -> onUpdate { s -> s.copy(systemBarsMode = mode) } }
                    ChoiceChipRow(
                        title = "وضع المحرّك (Decoder)",
                        options = DecoderMode.entries,
                        selected = settings.decoderMode,
                        label = { it.labelAr }
                    ) { onUpdate { s -> s.copy(decoderMode = it) } }
                    ChoiceChipRow(
                        title = "أبعاد العرض الافتراضية",
                        options = ResizeModeSetting.entries,
                        selected = settings.defaultResizeMode,
                        label = { it.labelAr }
                    ) { onUpdate { s -> s.copy(defaultResizeMode = it) } }
                    ChoiceChipRow(
                        title = "اتجاه الشاشة",
                        options = OrientationSetting.entries,
                        selected = settings.orientationMode,
                        label = { it.labelAr }
                    ) { onUpdate { s -> s.copy(orientationMode = it) } }
                    SwitchRow(
                        title = "إبقاء الشاشة مضاءة أثناء العرض",
                        checked = settings.keepScreenOn,
                        showBadge = false,
                        showDivider = false
                    ) { onUpdate { s -> s.copy(keepScreenOn = it) } }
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
                    SliderRow(
                        title = "تأخير الصوت (المزامنة)",
                        valueText = "${settings.audioDelayMs} مللي ث",
                        value = settings.audioDelayMs.toFloat(),
                        range = 0f..2000f,
                        steps = 39
                    ) { v -> onUpdate { s -> s.copy(audioDelayMs = ((v / 50f).toInt() * 50).coerceIn(0, 2000)) } }
                    SwitchRow(
                        title = "تذكّر مستوى رفع الصوت",
                        badgeKey = "orange",
                        checked = settings.rememberBoostVolume
                    ) { onUpdate { s -> s.copy(rememberBoostVolume = it) } }
                    SwitchRow(
                        title = "تفعيل معادل الصوت (EQ)",
                        badgeKey = "orange",
                        checked = settings.eqEnabled
                    ) { onUpdate { s -> s.copy(eqEnabled = it) } }
                    ChoiceChipRow(
                        title = "نمط الصوت المسبق",
                        options = EqPreset.entries.filter { it != EqPreset.CUSTOM },
                        selected = settings.eqPreset,
                        label = { it.labelAr },
                        showDivider = false
                    ) { preset ->
                        onUpdate { s -> s.copy(eqPreset = preset, eqBandsMb = preset.bandsMb) }
                    }
                }
            }

            item {
                SettingsSection("التحكم بالإيماءات", Icons.Default.TouchApp) {
                    SwitchRow(
                        title = "السحب يسار للسطوع",
                        checked = settings.gestureBrightness
                    ) { onUpdate { s -> s.copy(gestureBrightness = it) } }
                    SwitchRow(
                        title = "السحب يمين للصوت ورفعه",
                        checked = settings.gestureVolume
                    ) { onUpdate { s -> s.copy(gestureVolume = it) } }
                    SwitchRow(
                        title = "السحب الأفقي للتقديم والترجيع",
                        checked = settings.gestureSeek
                    ) { onUpdate { s -> s.copy(gestureSeek = it) } }
                    SwitchRow(
                        title = "النقر المزدوج التراكمي للتقديم/الترجيع",
                        checked = settings.gestureDoubleTap
                    ) { onUpdate { s -> s.copy(gestureDoubleTap = it) } }
                    SwitchRow(
                        title = "الضغط المطوّل لتسريع التشغيل",
                        checked = settings.gestureLongPressSpeed
                    ) { onUpdate { s -> s.copy(gestureLongPressSpeed = it) } }
                    SwitchRow(
                        title = "القرص للتكبير والملاءمة",
                        checked = settings.gesturePinchZoom,
                        showDivider = false
                    ) { onUpdate { s -> s.copy(gesturePinchZoom = it) } }
                }
            }

            item {
                SettingsSection("وضع الروت (اختياري)", Icons.Default.Security) {
                    SwitchRow(
                        title = if (rootBusy) "جارٍ التحقق من صلاحية الروت..." else "تفعيل وضع الروت",
                        subtitle = "قراءة Android/data وobb والمجلدات المخفية وتشغيلها وحذفها وإعادة تسميتها",
                        icon = Icons.Default.Security,
                        badgeKey = "red",
                        checked = settings.rootEnabled,
                        onCheckedChange = { enable ->
                            if (!rootBusy) {
                                if (!enable) {
                                    onUpdate { it.copy(rootEnabled = false) }
                                    Toast.makeText(context, "تم إيقاف وضع الروت", Toast.LENGTH_SHORT).show()
                                } else {
                                    rootBusy = true
                                    scope.launch {
                                        val granted = RootShell.requestRoot()
                                        rootBusy = false
                                        if (granted) {
                                            onUpdate { it.copy(rootEnabled = true) }
                                            Toast.makeText(context, "تم تفعيل وضع الروت", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "تعذّر الحصول على صلاحية الروت — سيبقى الوضع العادي",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            }
                        }
                    )
                    ActionRow(
                        title = "مجلدات روت إضافية",
                        subtitle = "${settings.customRootFolders.size} مجلد مخصص",
                        icon = Icons.Default.Folder,
                        badgeKey = "teal"
                    ) { showCustomRootDialog = true }
                    ActionRow(
                        title = "مسح كاش الروت",
                        subtitle = "الحجم الحالي: ${FormatUtils.formatFileSize(rootCacheBytes)}",
                        icon = Icons.Default.DeleteSweep,
                        badgeKey = "orange",
                        showDivider = false
                    ) {
                        scope.launch {
                            val freed = RootMediaCache.clearCache(context)
                            rootCacheBytes = 0L
                            Toast.makeText(
                                context,
                                "تم تحرير ${FormatUtils.formatFileSize(freed)} من كاش الروت",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    if (settings.rootEnabled) {
                        val okColor = if (LocalOneUiDark.current) Color(0xFF4CC26A) else OneUiPositive
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(okColor.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = okColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "وضع الروت مُفعّل ويعمل",
                                style = MaterialTheme.typography.bodySmall,
                                color = okColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        "يتطلب صلاحية Root من KernelSU. وعند رفضها يعمل التطبيق تلقائياً بالوضع العادي دون أي مشاكل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
                    )
                }
            }

            item {
                SettingsSection("النسخ الاحتياطي والبيانات", Icons.Default.Backup) {
                    ActionRow(
                        title = "تصدير الإعدادات وسجل المشاهدة (JSON)",
                        subtitle = "حفظ الإعدادات ونقاط التوقف وعلامات المشاهدة",
                        icon = Icons.Default.Backup,
                        badgeKey = "blue"
                    ) { exportLauncher.launch("alisalah-player-backup.json") }
                    ActionRow(
                        title = "استيراد نسخة احتياطية (JSON)",
                        subtitle = "استعادة الإعدادات وسجل المشاهدة (أو ملف إعدادات قديم)",
                        icon = Icons.Default.Backup,
                        badgeKey = "teal"
                    ) { importLauncher.launch(arrayOf("application/json", "text/*")) }
                    ActionRow(
                        title = "مسح سجل المشاهدة",
                        subtitle = "حذف نقاط التوقف وعلامات المشاهدة",
                        icon = Icons.Default.DeleteSweep,
                        badgeKey = "orange"
                    ) { showClearHistoryConfirm = true }
                    ActionRow(
                        title = "إعادة ضبط الإعدادات الافتراضية",
                        subtitle = "إرجاع كل الخيارات لحالتها الأصلية",
                        icon = Icons.Default.RestartAlt,
                        badgeKey = "red"
                    ) { showResetConfirm = true }
                    ActionRow(
                        title = "حول التطبيق",
                        subtitle = "مشغّلي v${BuildConfig.VERSION_NAME} • Media3 + FFmpeg + HLS (arm64-v8a)",
                        icon = Icons.Default.Info,
                        badgeKey = "violet",
                        showDivider = false
                    ) { }
                }
            }
        }
    }

    if (showHiddenDialog) {
        AlertDialog(
            onDismissRequest = { showHiddenDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("المجلدات المخفية", fontWeight = FontWeight.Bold) },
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
                                    Text("إظهار", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenDialog = false }) {
                    Text("إغلاق", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showLockedDialog) {
        AlertDialog(
            onDismissRequest = { showLockedDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("المجلدات المحمية", fontWeight = FontWeight.Bold) },
            text = {
                if (settings.lockedFolders.isEmpty()) {
                    Text("لا توجد مجلدات محمية. افتح تبويب «المجلدات» في المكتبة، اضغط على قائمة المجلد ثم «قفل المجلد».")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        settings.lockedFolders.forEach { path ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    path.substringAfterLast('/').ifBlank { path },
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                TextButton(onClick = { onRemoveFolderLock(path) }) {
                                    Text("إلغاء الحماية", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLockedDialog = false }) {
                    Text("إغلاق", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showCustomRootDialog) {
        var newPath by remember { mutableStateOf("/storage/emulated/0/") }
        AlertDialog(
            onDismissRequest = { showCustomRootDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("مجلدات روت إضافية", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newPath,
                            onValueChange = { newPath = it },
                            label = { Text("مسار المجلد") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val clean = newPath.trim().trimEnd('/')
                            if (clean.startsWith("/")) {
                                onUpdate { s -> s.copy(customRootFolders = s.customRootFolders + clean) }
                                newPath = "/storage/emulated/0/"
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "إضافة", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (settings.customRootFolders.isEmpty()) {
                        Text(
                            "أضف أي مسار يبدأ بـ / لفحصه تلقائياً عند تفعيل وضع الروت.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        settings.customRootFolders.forEach { folder ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(folder, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = {
                                    onUpdate { s -> s.copy(customRootFolders = s.customRootFolders - folder) }
                                }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomRootDialog = false }) {
                    Text("إغلاق", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showResetConfirm) {
        OneUiConfirmDialog(
            title = "إعادة ضبط الإعدادات؟",
            text = "سيتم إرجاع كل الإعدادات إلى القيم الافتراضية.",
            confirmLabel = "تأكيد",
            onConfirm = {
                onResetSettings()
                showResetConfirm = false
                Toast.makeText(context, "تمت إعادة الضبط", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showClearHistoryConfirm) {
        OneUiConfirmDialog(
            title = "مسح سجل المشاهدة؟",
            text = "سيتم حذف جميع نقاط التوقف وعلامات المشاهدة نهائياً.",
            confirmLabel = "مسح",
            confirmColor = MaterialTheme.colorScheme.error,
            onConfirm = {
                onClearHistory()
                showClearHistoryConfirm = false
                Toast.makeText(context, "تم مسح السجل", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showClearHistoryConfirm = false }
        )
    }
}

@Composable
private fun OneUiConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    confirmColor: Color = MaterialTheme.colorScheme.primary,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = confirmColor, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        OneUiSectionLabel(text = title, icon = icon)
        OneUiCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 4.dp), content = content)
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    icon: ImageVector? = null,
    subtitle: String? = null,
    badgeKey: String = "blue",
    showBadge: Boolean = true,
    showDivider: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val badge = oneUiBadgeColors(badgeKey)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBadge && icon != null) {
            OneUiIconBadge(
                icon = icon,
                tint = badge.tint,
                background = badge.background,
                size = 42.dp,
                iconSize = 21.dp,
                corner = 14.dp
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        OneUiSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
    if (showDivider) {
        OneUiSettingsDivider(startPadding = if (showBadge && icon != null) 74.dp else 18.dp)
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    showDivider: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            )
        )
    }
    if (showDivider) OneUiSettingsDivider(startPadding = 18.dp)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChipRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    subtitle: String? = null,
    showDivider: Boolean = true,
    onSelect: (T) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                OneUiChip(
                    label = label(option),
                    selected = option == selected,
                    onClick = { onSelect(option) }
                )
            }
        }
    }
    if (showDivider) OneUiSettingsDivider(startPadding = 18.dp)
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeKey: String = "blue",
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    val badge = oneUiBadgeColors(badgeKey)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OneUiIconBadge(
            icon = icon,
            tint = badge.tint,
            background = badge.background,
            size = 42.dp,
            iconSize = 21.dp,
            corner = 14.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.Default.ChevronLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
    if (showDivider) OneUiSettingsDivider()
}
