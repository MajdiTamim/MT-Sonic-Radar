package com.example.ai

import android.util.Log
import com.example.data.AppLanguage
import com.example.data.RecognitionResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.URLEncoder

private const val TAG = "SonicAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class SonicAiEngine {

    private val recognitionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Identified song title, video audio title, or spoken segment title"),
            "artist" to Schema.string(description = "Primary artist, vocalist, creator, or speaker name"),
            "albumOrContext" to Schema.string(description = "Album name, remix edition, or media context"),
            "platform" to Schema.string(description = "Detected origin platform or source type"),
            "confidence" to Schema.integer(description = "Confidence score from 0 to 100"),
            "detectedLanguage" to Schema.string(description = "Primary language detected in the audio or lyrics"),
            "lyricsTranscription" to Schema.string(description = "Full verbatim transcription of sung lyrics or spoken words in their original language"),
            "isRemixOrEdited" to Schema.boolean(description = "True if slowed, reverb, sped-up, remix, mashup, or dubbed"),
            "editStyleNote" to Schema.string(description = "Brief note if slowed+reverb, remix, live, or dubbed; empty if original"),
            "youtubeQuery" to Schema.string(description = "Best YouTube search query for the original track"),
            "spotifyQuery" to Schema.string(description = "Best Spotify search query for the original track")
        ),
        optionalProperties = listOf("editStyleNote", "albumOrContext")
    )

    private fun buildGenerationConfig(level: ThinkingLevel): GenerationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recognitionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeAudioBytes(
        audioBytes: ByteArray,
        mimeType: String,
        sourceType: String,
        sourceLabel: String,
        localMediaUri: String = "",
        uiLanguage: AppLanguage = AppLanguage.ARABIC
    ): RecognitionResult {
        val safeBytes = if (audioBytes.size > 15 * 1024 * 1024) {
            audioBytes.copyOf(15 * 1024 * 1024)
        } else {
            audioBytes
        }

        val langHint = if (uiLanguage == AppLanguage.ARABIC) {
            "Provide albumOrContext and editStyleNote in natural Arabic when descriptive, while keeping song title, artist, and verbatim lyricsTranscription in the original spoken/sung language."
        } else {
            "Provide albumOrContext and editStyleNote in English, while keeping song title, artist, and verbatim lyricsTranscription in the original spoken/sung language."
        }

        val prompt = content {
            inlineData(safeBytes, mimeType)
            text(
                """
                You are MT Sonic Radar's elite audio intelligence and multilingual lyric transcription engine.
                Analyze this audio clip carefully ($sourceLabel):
                1. Identify the exact song, background music, remix, slowed+reverb edit, sped-up TikTok/Reels sound, or dubbed clip.
                2. Transcribe ALL spoken words or sung lyrics verbatim in their original language (supports Arabic, English, French, Spanish, Turkish, Korean, Japanese, Hindi, and all world languages). Do NOT translate lyrics; transcribe them accurately in their native script so the user can recognize or search the exact track.
                3. If no singing/speech is present (instrumental only), clearly describe the instrumental/melody mood in lyricsTranscription and still identify the track if recognizable.
                4. $langHint
                """.trimIndent()
            )
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        return parseRecognitionJson(
            jsonText = jsonText,
            fallbackPlatform = sourceLabel,
            sourceUrl = "",
            downloadableAudioUrl = "",
            localMediaUri = localMediaUri,
            sourceType = sourceType
        )
    }

    suspend fun analyzeMediaUrl(
        url: String,
        scrapedTitle: String?,
        scrapedAuthor: String?,
        scrapedDescription: String?,
        musicBrainzHint: String?,
        platform: String,
        downloadableAudioUrl: String,
        uiLanguage: AppLanguage
    ): RecognitionResult {
        val langHint = if (uiLanguage == AppLanguage.ARABIC) {
            "Write albumOrContext and editStyleNote in natural Arabic where appropriate, keeping original song titles, artists, and lyrics in their native script."
        } else {
            "Write albumOrContext and editStyleNote in English where appropriate, keeping original song titles, artists, and lyrics in their native script."
        }

        val prompt = """
            You are MT Sonic Radar's universal media link analyzer & audio intelligence engine.
            Analyze the following media link and extracted metadata to identify the song, audio track, creator, or dubbed clip:
            - URL: $url
            - Detected Platform: $platform
            - Extracted Page/oEmbed Title: ${scrapedTitle.orEmpty().ifBlank { "Unknown" }}
            - Extracted Creator/Channel: ${scrapedAuthor.orEmpty().ifBlank { "Unknown" }}
            - Extracted Description/Tags: ${scrapedDescription.orEmpty().take(900).ifBlank { "None" }}
            - MusicBrainz Reference: ${musicBrainzHint.orEmpty().ifBlank { "None" }}

            Instructions:
            1. Extract the true track title and artist (strip hashtags, "official video", "slowed + reverb", etc. into editStyleNote if it is an edit, while keeping the clean song title & artist).
            2. In lyricsTranscription, provide the signature chorus/key lyrics or spoken theme associated with this exact track/clip in its original language, or clearly state if metadata alone is insufficient to quote verbatim lyrics without the audio stream.
            3. $langHint
        """.trimIndent()

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        return parseRecognitionJson(
            jsonText = jsonText,
            fallbackPlatform = platform,
            sourceUrl = url,
            downloadableAudioUrl = downloadableAudioUrl,
            localMediaUri = "",
            sourceType = "URL"
        )
    }

    private fun parseRecognitionJson(
        jsonText: String,
        fallbackPlatform: String,
        sourceUrl: String,
        downloadableAudioUrl: String,
        localMediaUri: String,
        sourceType: String
    ): RecognitionResult {
        val json = JSONObject(jsonText)
        val title = json.optString("title", "Unknown Track").ifBlank { "Unknown Track" }
        val artist = json.optString("artist", "Unknown Artist").ifBlank { "Unknown Artist" }
        val albumOrContext = json.optString("albumOrContext", "")
        val platform = json.optString("platform", fallbackPlatform).ifBlank { fallbackPlatform }
        val confidence = json.optInt("confidence", 75).coerceIn(0, 100)
        val detectedLanguage = json.optString("detectedLanguage", "Multi-Language")
        val lyrics = json.optString("lyricsTranscription", "")
        val isRemix = json.optBoolean("isRemixOrEdited", false)
        val editStyleNote = json.optString("editStyleNote", "")
        val ytQuery = json.optString("youtubeQuery", "$title $artist").ifBlank { "$title $artist" }
        val spQuery = json.optString("spotifyQuery", "$title $artist").ifBlank { "$title $artist" }

        val encodedYt = URLEncoder.encode(ytQuery, "UTF-8")
        val encodedSp = URLEncoder.encode(spQuery, "UTF-8")
        val encodedGoogle = URLEncoder.encode("$title $artist lyrics", "UTF-8")

        return RecognitionResult(
            title = title,
            artist = artist,
            albumOrContext = albumOrContext,
            platform = platform,
            confidence = confidence,
            detectedLanguage = detectedLanguage,
            lyricsTranscription = lyrics,
            isRemixOrEdited = isRemix,
            editStyleNote = editStyleNote,
            youtubeUrl = "https://www.youtube.com/results?search_query=$encodedYt",
            spotifyUrl = "https://open.spotify.com/search/$encodedSp",
            googleSearchUrl = "https://www.google.com/search?q=$encodedGoogle",
            sourceUrl = sourceUrl,
            downloadableAudioUrl = downloadableAudioUrl,
            localMediaUri = localMediaUri,
            sourceType = sourceType
        )
    }
}
