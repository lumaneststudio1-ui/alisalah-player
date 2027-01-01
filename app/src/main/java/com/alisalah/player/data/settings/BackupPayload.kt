package com.alisalah.player.data.settings

import com.alisalah.player.data.db.PlaybackHistoryEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * حزمة النسخ الاحتياطي الشامل (الإعدادات + سجل المشاهدة) مع توافق عكسي مع ملفات الإعدادات القديمة.
 */
data class BackupPayload(
    val settings: AppSettings,
    val history: List<PlaybackHistoryEntity> = emptyList(),
    val includesHistory: Boolean = false
) {
    fun toJson(): String {
        val root = JSONObject()
        root.put("backupVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("settings", settings.toJsonObject())
        val historyArr = JSONArray()
        history.forEach { entry ->
            historyArr.put(
                JSONObject().apply {
                    put("uri", entry.uri)
                    put("displayName", entry.displayName)
                    put("folderPath", entry.folderPath)
                    put("positionMs", entry.positionMs)
                    put("durationMs", entry.durationMs)
                    put("watched", entry.watched)
                    put("lastPlayedAt", entry.lastPlayedAt)
                    if (!entry.audioLanguage.isNullOrBlank()) {
                        put("audioLanguage", entry.audioLanguage)
                    }
                    put("playbackSpeed", entry.playbackSpeed.toDouble())
                    put("isAudio", entry.isAudio)
                }
            )
        }
        root.put("history", historyArr)
        return root.toString(2)
    }

    companion object {
        fun fromJson(json: String): BackupPayload {
            val root = JSONObject(json)
            val settingsObj = root.optJSONObject("settings")
            if (settingsObj == null) {
                // توافق عكسي مع ملفات الإعدادات فقط
                return BackupPayload(
                    settings = AppSettings.fromJsonObject(root),
                    history = emptyList(),
                    includesHistory = false
                )
            }
            val settings = AppSettings.fromJsonObject(settingsObj)
            val historyArr = root.optJSONArray("history")
            val history = buildList {
                if (historyArr != null) {
                    for (i in 0 until historyArr.length()) {
                        val obj = historyArr.optJSONObject(i) ?: continue
                        val uri = obj.optString("uri", "")
                        if (uri.isBlank()) continue
                        add(
                            PlaybackHistoryEntity(
                                uri = uri,
                                displayName = obj.optString("displayName", uri.substringAfterLast('/')),
                                folderPath = obj.optString("folderPath", ""),
                                positionMs = obj.optLong("positionMs", 0L).coerceAtLeast(0L),
                                durationMs = obj.optLong("durationMs", 0L).coerceAtLeast(0L),
                                watched = obj.optBoolean("watched", false),
                                lastPlayedAt = obj.optLong("lastPlayedAt", 0L).coerceAtLeast(0L),
                                audioLanguage = obj.optString("audioLanguage", "").takeIf { it.isNotBlank() },
                                playbackSpeed = obj.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.25f, 3.0f),
                                isAudio = obj.optBoolean("isAudio", false)
                            )
                        )
                    }
                }
            }
            return BackupPayload(
                settings = settings,
                history = history,
                includesHistory = historyArr != null
            )
        }
    }
}
