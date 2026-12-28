# Keep Media3 FFmpeg JNI extension renderer class loaded reflectively by DefaultRenderersFactory
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class org.jellyfin.media3.decoder.ffmpeg.** { *; }
-dontwarn androidx.media3.decoder.ffmpeg.**
-dontwarn org.jellyfin.media3.decoder.ffmpeg.**

# Keep Room entities/DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
