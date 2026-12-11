package com.example.data

enum class SpiritTheme(val id: String) {
    AETHER_WAVE("aether_wave"),
    NEON_CYBER_PULSE("neon_cyber_pulse"),
    GALACTIC_SINGULARITY("galactic_singularity"),
    BIO_ORGANIC_ECHO("bio_organic_echo");

    companion object {
        fun fromId(id: String?): SpiritTheme = entries.find { it.id == id } ?: AETHER_WAVE
    }
}

enum class AppIconStyle(val id: String) {
    AETHER("aether"),
    CYBER("cyber"),
    GALACTIC("galactic"),
    BIO("bio");

    companion object {
        fun fromId(id: String?): AppIconStyle = entries.find { it.id == id } ?: AETHER
    }
}

enum class AppLanguage(val code: String) {
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.find { it.code == code } ?: ARABIC
    }
}

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.find { it.id == id } ?: SYSTEM
    }
}

enum class RefreshRateMode(val id: String, val targetHz: Int) {
    AUTO("auto", 0),
    HZ_120("120hz", 120),
    HZ_60("60hz", 60);

    companion object {
        fun fromId(id: String?): RefreshRateMode = entries.find { it.id == id } ?: AUTO
    }
}

data class UserSettings(
    val spiritTheme: SpiritTheme = SpiritTheme.AETHER_WAVE,
    val appIconStyle: AppIconStyle = AppIconStyle.AETHER,
    val language: AppLanguage = AppLanguage.ARABIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val refreshRateMode: RefreshRateMode = RefreshRateMode.AUTO
)

data class RecognitionResult(
    val title: String,
    val artist: String,
    val albumOrContext: String,
    val platform: String,
    val confidence: Int,
    val detectedLanguage: String,
    val lyricsTranscription: String,
    val isRemixOrEdited: Boolean,
    val editStyleNote: String,
    val youtubeUrl: String,
    val spotifyUrl: String,
    val googleSearchUrl: String,
    val sourceUrl: String = "",
    val downloadableAudioUrl: String = "",
    val localMediaUri: String = "",
    val sourceType: String = "MIC",
    val timestamp: Long = System.currentTimeMillis()
)

data class HardwareDisplayInfo(
    val currentHz: Float = 60f,
    val maxSupportedHz: Float = 60f,
    val supports120Hz: Boolean = false
)

enum class DownloadStatus {
    DOWNLOADING,
    COMPLETED,
    FAILED
}
