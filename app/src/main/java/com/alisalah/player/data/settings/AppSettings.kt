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

enum class SystemBarsMode(val labelAr: String) {
    ALWAYS_VISIBLE("ظاهرة دائماً"),
    WITH_CONTROLS("تختفي مع الأزرار"),
    ALWAYS_HIDDEN("إخفاء كامل")
}

enum class PlayerRepeatMode(val labelAr: String) {
    OFF("إيقاف"),
    ONE("الحلقة الحالية"),
    ALL("الكل")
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

enum class ThemeMode(val labelAr: String) {
    LIGHT("فاتح"),
    DARK("داكن"),
    SYSTEM("حسب النظام")
}

data class AppSettings(
    // Playback
    val autoResume: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val longPressSpeed: Float = 2.0f,
    val autoPlayNext: Boolean = true,
    val skipIntroSeconds: Int = 85,
    val seriesSkipIntroSeconds: Map<String, Int> = emptyMap(),
    val doubleTapSeekSeconds: Int = 10,
    val rememberSpeedPerFile: Boolean = false,
    val autoPipOnExit: Boolean = false,
    val backgroundPlayOnHome: Boolean = true,
    val sleepFadeOutEnabled: Boolean = true,
    val repeatMode: PlayerRepeatMode = PlayerRepeatMode.OFF,
    val shuffleEnabled: Boolean = false,

    // Video
    val defaultResizeMode: ResizeModeSetting = ResizeModeSetting.FIT,
    val orientationMode: OrientationSetting = OrientationSetting.AUTO,
    val systemBarsMode: SystemBarsMode = SystemBarsMode.WITH_CONTROLS,
    val decoderMode: DecoderMode = DecoderMode.AUTO,
    val keepScreenOn: Boolean = true,

    // Audio
    val volumeBoostMaxPercent: Int = 200,
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.NORMAL,
    val eqBandsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val rememberBoostVolume: Boolean = false,
    val lastVolumePercent: Int = 100,
    val audioDelayMs: Int = 0,

    // Gestures
    val gestureBrightness: Boolean = true,
    val gestureVolume: Boolean = true,
    val gestureSeek: Boolean = true,
    val gestureDoubleTap: Boolean = true,
    val gestureLongPressSpeed: Boolean = true,
    val gesturePinchZoom: Boolean = true,

    // Library
    val hiddenFolders: Set<String> = emptySet(),
    val lockedFolders: Set<String> = emptySet(),
    val sortField: SortField = SortField.NAME,
    val sortAscending: Boolean = true,
    val autoGroupSeries: Boolean = true,
    val minVideoDurationSec: Int = 0,
    val defaultTab: LibraryTab = LibraryTab.SERIES,

    // Root (optional)
    val rootEnabled: Boolean = false,
    val customRootFolders: Set<String> = emptySet(),

    // Appearance
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val amoledDark: Boolean = true,
    val showThumbnails: Boolean = true,
    val showWatchedBadge: Boolean = true,
    val showResolutionBadge: Boolean = true,
    val showFileExtension: Boolean = false
) {
    fun effectiveSkipIntroSeconds(seriesKey: String?): Int {
        if (!seriesKey.isNullOrBlank()) {
            seriesSkipIntroSeconds[seriesKey]?.let { return it.coerceIn(0, 300) }
        }
        return skipIntroSeconds.coerceIn(0, 300)
    }

    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("version", 6)
        obj.put("autoResume", autoResume)
        obj.put("defaultSpeed", defaultSpeed.toDouble())
        obj.put("longPressSpeed", longPressSpeed.toDouble())
        obj.put("autoPlayNext", autoPlayNext)
        obj.put("skipIntroSeconds", skipIntroSeconds)
        val seriesSkipObj = JSONObject()
        seriesSkipIntroSeconds.forEach { (k, v) ->
            if (k.isNotBlank()) seriesSkipObj.put(k, v.coerceIn(0, 300))
        }
        obj.put("seriesSkipIntroSeconds", seriesSkipObj)
        obj.put("doubleTapSeekSeconds", doubleTapSeekSeconds)
        obj.put("rememberSpeedPerFile", rememberSpeedPerFile)
        obj.put("autoPipOnExit", autoPipOnExit)
        obj.put("backgroundPlayOnHome", backgroundPlayOnHome)
        obj.put("sleepFadeOutEnabled", sleepFadeOutEnabled)
        obj.put("repeatMode", repeatMode.name)
        obj.put("shuffleEnabled", shuffleEnabled)

        obj.put("defaultResizeMode", defaultResizeMode.name)
        obj.put("orientationMode", orientationMode.name)
        obj.put("systemBarsMode", systemBarsMode.name)
        obj.put("decoderMode", decoderMode.name)
        obj.put("keepScreenOn", keepScreenOn)

        obj.put("volumeBoostMaxPercent", volumeBoostMaxPercent)
        obj.put("eqEnabled", eqEnabled)
        obj.put("eqPreset", eqPreset.name)
        obj.put("eqBandsMb", JSONArray(eqBandsMb))
        obj.put("rememberBoostVolume", rememberBoostVolume)
        obj.put("lastVolumePercent", lastVolumePercent)
        obj.put("audioDelayMs", audioDelayMs)

        obj.put("gestureBrightness", gestureBrightness)
        obj.put("gestureVolume", gestureVolume)
        obj.put("gestureSeek", gestureSeek)
        obj.put("gestureDoubleTap", gestureDoubleTap)
        obj.put("gestureLongPressSpeed", gestureLongPressSpeed)
        obj.put("gesturePinchZoom", gesturePinchZoom)

        obj.put("hiddenFolders", JSONArray(hiddenFolders.toList()))
        obj.put("lockedFolders", JSONArray(lockedFolders.toList()))
        obj.put("sortField", sortField.name)
        obj.put("sortAscending", sortAscending)
        obj.put("autoGroupSeries", autoGroupSeries)
        obj.put("minVideoDurationSec", minVideoDurationSec)
        obj.put("defaultTab", defaultTab.name)
        obj.put("rootEnabled", rootEnabled)
        obj.put("customRootFolders", JSONArray(customRootFolders.toList()))

        obj.put("themeMode", themeMode.name)
        obj.put("amoledDark", amoledDark)
        obj.put("showThumbnails", showThumbnails)
        obj.put("showWatchedBadge", showWatchedBadge)
        obj.put("showResolutionBadge", showResolutionBadge)
        obj.put("showFileExtension", showFileExtension)
        return obj
    }

    fun toJson(): String = toJsonObject().toString(2)

    companion object {
        fun fromJson(json: String): AppSettings = fromJsonObject(JSONObject(json))

        fun fromJsonObject(obj: JSONObject): AppSettings {
            val version = obj.optInt("version", 1)
            val isPreBackgroundDefault = version < 5
            val isPreWithControlsDefault = version < 6
            val bandsArr = obj.optJSONArray("eqBandsMb")
            val bands = if (bandsArr != null && bandsArr.length() == 5) {
                List(5) { idx -> bandsArr.optInt(idx, 0).coerceIn(-1500, 1500) }
            } else {
                listOf(0, 0, 0, 0, 0)
            }
            val hidden = readStringSet(obj.optJSONArray("hiddenFolders"))
            val locked = readStringSet(obj.optJSONArray("lockedFolders"))
            val customRoots = readStringSet(obj.optJSONArray("customRootFolders"))
            val seriesSkipObj = obj.optJSONObject("seriesSkipIntroSeconds")
            val seriesSkip = buildMap {
                if (seriesSkipObj != null) {
                    val keys = seriesSkipObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        if (k.isNotBlank()) {
                            put(k, seriesSkipObj.optInt(k, 85).coerceIn(0, 300))
                        }
                    }
                }
            }
            return AppSettings(
                autoResume = obj.optBoolean("autoResume", true),
                defaultSpeed = obj.optDouble("defaultSpeed", 1.0).toFloat().coerceIn(0.25f, 3.0f),
                longPressSpeed = obj.optDouble("longPressSpeed", 2.0).toFloat().coerceIn(1.25f, 3.0f),
                autoPlayNext = obj.optBoolean("autoPlayNext", true),
                skipIntroSeconds = obj.optInt("skipIntroSeconds", 85).coerceIn(0, 300),
                seriesSkipIntroSeconds = seriesSkip,
                doubleTapSeekSeconds = obj.optInt("doubleTapSeekSeconds", 10).coerceIn(3, 60),
                rememberSpeedPerFile = obj.optBoolean("rememberSpeedPerFile", false),
                autoPipOnExit = if (isPreBackgroundDefault) false else obj.optBoolean("autoPipOnExit", false),
                backgroundPlayOnHome = if (isPreBackgroundDefault) true else obj.optBoolean("backgroundPlayOnHome", true),
                sleepFadeOutEnabled = obj.optBoolean("sleepFadeOutEnabled", true),
                repeatMode = enumOrDefault(obj.optString("repeatMode"), PlayerRepeatMode.OFF),
                shuffleEnabled = obj.optBoolean("shuffleEnabled", false),

                defaultResizeMode = enumOrDefault(obj.optString("defaultResizeMode"), ResizeModeSetting.FIT),
                orientationMode = enumOrDefault(obj.optString("orientationMode"), OrientationSetting.AUTO),
                systemBarsMode = if (isPreWithControlsDefault) {
                    SystemBarsMode.WITH_CONTROLS
                } else {
                    enumOrDefault(obj.optString("systemBarsMode"), SystemBarsMode.WITH_CONTROLS)
                },
                decoderMode = enumOrDefault(obj.optString("decoderMode"), DecoderMode.AUTO),
                keepScreenOn = obj.optBoolean("keepScreenOn", true),

                volumeBoostMaxPercent = obj.optInt("volumeBoostMaxPercent", 200).coerceIn(100, 200),
                eqEnabled = obj.optBoolean("eqEnabled", false),
                eqPreset = enumOrDefault(obj.optString("eqPreset"), EqPreset.NORMAL),
                eqBandsMb = bands,
                rememberBoostVolume = obj.optBoolean("rememberBoostVolume", false),
                lastVolumePercent = obj.optInt("lastVolumePercent", 100).coerceIn(0, 200),
                audioDelayMs = obj.optInt("audioDelayMs", 0).coerceIn(0, 2000),

                gestureBrightness = obj.optBoolean("gestureBrightness", true),
                gestureVolume = obj.optBoolean("gestureVolume", true),
                gestureSeek = obj.optBoolean("gestureSeek", true),
                gestureDoubleTap = obj.optBoolean("gestureDoubleTap", true),
                gestureLongPressSpeed = obj.optBoolean("gestureLongPressSpeed", true),
                gesturePinchZoom = obj.optBoolean("gesturePinchZoom", true),

                hiddenFolders = hidden,
                lockedFolders = locked,
                sortField = enumOrDefault(obj.optString("sortField"), SortField.NAME),
                sortAscending = obj.optBoolean("sortAscending", true),
                autoGroupSeries = obj.optBoolean("autoGroupSeries", true),
                minVideoDurationSec = obj.optInt("minVideoDurationSec", 0).coerceIn(0, 300),
                defaultTab = enumOrDefault(obj.optString("defaultTab"), LibraryTab.SERIES),
                rootEnabled = obj.optBoolean("rootEnabled", false),
                customRootFolders = customRoots,

                themeMode = enumOrDefault(obj.optString("themeMode"), ThemeMode.LIGHT),
                amoledDark = obj.optBoolean("amoledDark", true),
                showThumbnails = obj.optBoolean("showThumbnails", true),
                showWatchedBadge = obj.optBoolean("showWatchedBadge", true),
                showResolutionBadge = obj.optBoolean("showResolutionBadge", true),
                showFileExtension = obj.optBoolean("showFileExtension", false)
            )
        }

        private fun readStringSet(arr: JSONArray?): Set<String> = buildSet {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val path = arr.optString(i, "")
                    if (path.isNotBlank()) add(path)
                }
            }
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T {
            return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
        }
    }
}
