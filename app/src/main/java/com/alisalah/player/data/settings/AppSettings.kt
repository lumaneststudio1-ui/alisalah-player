package com.alisalah.player.data.settings

import org.json.JSONArray
import org.json.JSONObject

enum class ResizeModeSetting(val labelAr: String) {
    FIT("ملاءمة"),
    FILL("ملء الشاشة"),
    ZOOM("تكبير وقص")
}

enum class OrientationSetting(val labelAr: String) {
    AUTO("تلقائي"),
    LANDSCAPE("أفقي"),
    PORTRAIT("عمودي"),
    SENSOR_LANDSCAPE("أفقي (مستشعر)")
}

enum class DecoderMode(val labelAr: String) {
    AUTO("تلقائي (HW + FFmpeg)"),
    PREFER_HW("عتاد فقط (HW)"),
    PREFER_FFMPEG("تفضيل FFmpeg (SW)")
}

enum class EqPreset(val labelAr: String, val bandsMb: List<Int>) {
    NORMAL("عادي", listOf(0, 0, 0, 0, 0)),
    BASS("تضخيم الباس", listOf(600, 400, 0, 0, 100)),
    VOICE("وضوح الصوت", listOf(-200, 100, 500, 400, -100)),
    TREBLE("حاد / نقي", listOf(-100, 0, 100, 450, 600)),
    CINEMA("سينما", listOf(450, 200, -100, 250, 400)),
    CUSTOM("مخصص", listOf(0, 0, 0, 0, 0))
}

enum class SortField(val labelAr: String) {
    NAME("الاسم"),
    DATE("التاريخ"),
    SIZE("الحجم"),
    DURATION("المدة")
}

enum class LibraryTab(val labelAr: String) {
    SERIES("المسلسلات"),
    FOLDERS("المجلدات"),
    VIDEOS("الكل"),
    AUDIO("الصوتيات")
}

data class AppSettings(
    // Playback
    val autoResume: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val longPressSpeed: Float = 2.0f,
    val autoPlayNext: Boolean = true,
    val skipIntroSeconds: Int = 85,
    val doubleTapSeekSeconds: Int = 10,
    val rememberSpeedPerFile: Boolean = false,
    val autoPipOnExit: Boolean = true,
    val backgroundPlayOnHome: Boolean = false,

    // Video
    val defaultResizeMode: ResizeModeSetting = ResizeModeSetting.FIT,
    val orientationMode: OrientationSetting = OrientationSetting.AUTO,
    val decoderMode: DecoderMode = DecoderMode.AUTO,
    val keepScreenOn: Boolean = true,

    // Audio
    val volumeBoostMaxPercent: Int = 200,
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.NORMAL,
    val eqBandsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val rememberBoostVolume: Boolean = false,
    val lastVolumePercent: Int = 100,

    // Subtitles
    val subtitleEnabled: Boolean = true,
    val subtitleFontSizeSp: Float = 22f,
    val subtitleTextColor: Long = 0xFFFFFFFFL,
    val subtitleBgOpacity: Int = 45,
    val subtitleBottomPaddingDp: Int = 36,
    val subtitleBold: Boolean = true,
    val subtitleShadow: Boolean = true,
    val subtitleRtlFix: Boolean = true,
    val subtitleAutoLoadExternal: Boolean = true,

    // Gestures
    val gestureBrightness: Boolean = true,
    val gestureVolume: Boolean = true,
    val gestureSeek: Boolean = true,
    val gestureDoubleTap: Boolean = true,
    val gestureLongPressSpeed: Boolean = true,
    val gesturePinchZoom: Boolean = true,
    val seekSensitivity: Int = 2, // 1=بطيء، 2=متوسط، 3=سريع

    // Library
    val hiddenFolders: Set<String> = emptySet(),
    val sortField: SortField = SortField.NAME,
    val sortAscending: Boolean = true,
    val autoGroupSeries: Boolean = true,
    val minVideoDurationSec: Int = 0,
    val defaultTab: LibraryTab = LibraryTab.SERIES,

    // Appearance
    val amoledDark: Boolean = true,
    val showThumbnails: Boolean = true,
    val showWatchedBadge: Boolean = true,
    val showResolutionBadge: Boolean = true,
    val showFileExtension: Boolean = false
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("version", 1)
        obj.put("autoResume", autoResume)
        obj.put("defaultSpeed", defaultSpeed.toDouble())
        obj.put("longPressSpeed", longPressSpeed.toDouble())
        obj.put("autoPlayNext", autoPlayNext)
        obj.put("skipIntroSeconds", skipIntroSeconds)
        obj.put("doubleTapSeekSeconds", doubleTapSeekSeconds)
        obj.put("rememberSpeedPerFile", rememberSpeedPerFile)
        obj.put("autoPipOnExit", autoPipOnExit)
        obj.put("backgroundPlayOnHome", backgroundPlayOnHome)

        obj.put("defaultResizeMode", defaultResizeMode.name)
        obj.put("orientationMode", orientationMode.name)
        obj.put("decoderMode", decoderMode.name)
        obj.put("keepScreenOn", keepScreenOn)

        obj.put("volumeBoostMaxPercent", volumeBoostMaxPercent)
        obj.put("eqEnabled", eqEnabled)
        obj.put("eqPreset", eqPreset.name)
        obj.put("eqBandsMb", JSONArray(eqBandsMb))
        obj.put("rememberBoostVolume", rememberBoostVolume)
        obj.put("lastVolumePercent", lastVolumePercent)

        obj.put("subtitleEnabled", subtitleEnabled)
        obj.put("subtitleFontSizeSp", subtitleFontSizeSp.toDouble())
        obj.put("subtitleTextColor", subtitleTextColor)
        obj.put("subtitleBgOpacity", subtitleBgOpacity)
        obj.put("subtitleBottomPaddingDp", subtitleBottomPaddingDp)
        obj.put("subtitleBold", subtitleBold)
        obj.put("subtitleShadow", subtitleShadow)
        obj.put("subtitleRtlFix", subtitleRtlFix)
        obj.put("subtitleAutoLoadExternal", subtitleAutoLoadExternal)

        obj.put("gestureBrightness", gestureBrightness)
        obj.put("gestureVolume", gestureVolume)
        obj.put("gestureSeek", gestureSeek)
        obj.put("gestureDoubleTap", gestureDoubleTap)
        obj.put("gestureLongPressSpeed", gestureLongPressSpeed)
        obj.put("gesturePinchZoom", gesturePinchZoom)
        obj.put("seekSensitivity", seekSensitivity)

        obj.put("hiddenFolders", JSONArray(hiddenFolders.toList()))
        obj.put("sortField", sortField.name)
        obj.put("sortAscending", sortAscending)
        obj.put("autoGroupSeries", autoGroupSeries)
        obj.put("minVideoDurationSec", minVideoDurationSec)
        obj.put("defaultTab", defaultTab.name)

        obj.put("amoledDark", amoledDark)
        obj.put("showThumbnails", showThumbnails)
        obj.put("showWatchedBadge", showWatchedBadge)
        obj.put("showResolutionBadge", showResolutionBadge)
        obj.put("showFileExtension", showFileExtension)
        return obj.toString(2)
    }

    companion object {
        fun fromJson(json: String): AppSettings {
            val obj = JSONObject(json)
            val bandsArr = obj.optJSONArray("eqBandsMb")
            val bands = if (bandsArr != null && bandsArr.length() == 5) {
                List(5) { idx -> bandsArr.optInt(idx, 0).coerceIn(-1500, 1500) }
            } else {
                listOf(0, 0, 0, 0, 0)
            }
            val hiddenArr = obj.optJSONArray("hiddenFolders")
            val hidden = buildSet {
                if (hiddenArr != null) {
                    for (i in 0 until hiddenArr.length()) {
                        val path = hiddenArr.optString(i, "")
                        if (path.isNotBlank()) add(path)
                    }
                }
            }
            return AppSettings(
                autoResume = obj.optBoolean("autoResume", true),
                defaultSpeed = obj.optDouble("defaultSpeed", 1.0).toFloat().coerceIn(0.25f, 3.0f),
                longPressSpeed = obj.optDouble("longPressSpeed", 2.0).toFloat().coerceIn(1.25f, 3.0f),
                autoPlayNext = obj.optBoolean("autoPlayNext", true),
                skipIntroSeconds = obj.optInt("skipIntroSeconds", 85).coerceIn(5, 300),
                doubleTapSeekSeconds = obj.optInt("doubleTapSeekSeconds", 10).coerceIn(3, 60),
                rememberSpeedPerFile = obj.optBoolean("rememberSpeedPerFile", false),
                autoPipOnExit = obj.optBoolean("autoPipOnExit", true),
                backgroundPlayOnHome = obj.optBoolean("backgroundPlayOnHome", false),

                defaultResizeMode = enumOrDefault(obj.optString("defaultResizeMode"), ResizeModeSetting.FIT),
                orientationMode = enumOrDefault(obj.optString("orientationMode"), OrientationSetting.AUTO),
                decoderMode = enumOrDefault(obj.optString("decoderMode"), DecoderMode.AUTO),
                keepScreenOn = obj.optBoolean("keepScreenOn", true),

                volumeBoostMaxPercent = obj.optInt("volumeBoostMaxPercent", 200).coerceIn(100, 200),
                eqEnabled = obj.optBoolean("eqEnabled", false),
                eqPreset = enumOrDefault(obj.optString("eqPreset"), EqPreset.NORMAL),
                eqBandsMb = bands,
                rememberBoostVolume = obj.optBoolean("rememberBoostVolume", false),
                lastVolumePercent = obj.optInt("lastVolumePercent", 100).coerceIn(0, 200),

                subtitleEnabled = obj.optBoolean("subtitleEnabled", true),
                subtitleFontSizeSp = obj.optDouble("subtitleFontSizeSp", 22.0).toFloat().coerceIn(12f, 40f),
                subtitleTextColor = obj.optLong("subtitleTextColor", 0xFFFFFFFFL),
                subtitleBgOpacity = obj.optInt("subtitleBgOpacity", 45).coerceIn(0, 100),
                subtitleBottomPaddingDp = obj.optInt("subtitleBottomPaddingDp", 36).coerceIn(8, 120),
                subtitleBold = obj.optBoolean("subtitleBold", true),
                subtitleShadow = obj.optBoolean("subtitleShadow", true),
                subtitleRtlFix = obj.optBoolean("subtitleRtlFix", true),
                subtitleAutoLoadExternal = obj.optBoolean("subtitleAutoLoadExternal", true),

                gestureBrightness = obj.optBoolean("gestureBrightness", true),
                gestureVolume = obj.optBoolean("gestureVolume", true),
                gestureSeek = obj.optBoolean("gestureSeek", true),
                gestureDoubleTap = obj.optBoolean("gestureDoubleTap", true),
                gestureLongPressSpeed = obj.optBoolean("gestureLongPressSpeed", true),
                gesturePinchZoom = obj.optBoolean("gesturePinchZoom", true),
                seekSensitivity = obj.optInt("seekSensitivity", 2).coerceIn(1, 3),

                hiddenFolders = hidden,
                sortField = enumOrDefault(obj.optString("sortField"), SortField.NAME),
                sortAscending = obj.optBoolean("sortAscending", true),
                autoGroupSeries = obj.optBoolean("autoGroupSeries", true),
                minVideoDurationSec = obj.optInt("minVideoDurationSec", 0).coerceIn(0, 300),
                defaultTab = enumOrDefault(obj.optString("defaultTab"), LibraryTab.SERIES),

                amoledDark = obj.optBoolean("amoledDark", true),
                showThumbnails = obj.optBoolean("showThumbnails", true),
                showWatchedBadge = obj.optBoolean("showWatchedBadge", true),
                showResolutionBadge = obj.optBoolean("showResolutionBadge", true),
                showFileExtension = obj.optBoolean("showFileExtension", false)
            )
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T {
            return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
        }
    }
}
