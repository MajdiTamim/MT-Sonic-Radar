package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit

data class ScrapedMediaInfo(
    val platform: String,
    val title: String?,
    val author: String?,
    val description: String?,
    val musicBrainzHint: String?,
    val directAudioUrl: String
)

data class SavedAudioOutput(
    val fileName: String,
    val filePath: String,
    val contentUri: String,
    val mimeType: String,
    val sizeBytes: Long
)

class MediaIntelligenceService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun detectPlatform(url: String): String {
        val lower = url.lowercase()
        return when {
            "youtube.com" in lower || "youtu.be" in lower -> "YouTube"
            "tiktok.com" in lower -> "TikTok"
            "instagram.com" in lower -> "Instagram Reels"
            "twitter.com" in lower || "x.com" in lower -> "X / Twitter"
            "facebook.com" in lower || "fb.watch" in lower -> "Facebook"
            "soundcloud.com" in lower -> "SoundCloud"
            "spotify.com" in lower -> "Spotify"
            lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".wav") ||
                lower.endsWith(".aac") || lower.endsWith(".ogg") -> "Direct Audio"
            else -> "Web Media"
        }
    }

    suspend fun inspectUrlMetadata(rawUrl: String): ScrapedMediaInfo = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        val platform = detectPlatform(url)
        var title: String? = null
        var author: String? = null
        var description: String? = null
        var directAudioUrl = ""

        if (isDirectMediaExtension(url)) {
            directAudioUrl = url
        }

        // 1. Try noembed oEmbed API for rich social metadata (YouTube, TikTok, SoundCloud, etc.)
        try {
            val encoded = URLEncoder.encode(url, "UTF-8")
            val oembedReq = Request.Builder()
                .url("https://noembed.com/embed?url=$encoded")
                .header("User-Agent", "MTSonicRadar/1.0")
                .build()
            client.newCall(oembedReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        if (!json.has("error")) {
                            title = json.optString("title").takeIf { it.isNotBlank() }
                            author = json.optString("author_name").takeIf { it.isNotBlank() }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 2. Inspect target URL headers or OpenGraph HTML tags
        if (directAudioUrl.isBlank()) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/125.0 Mobile Safari/537.36"
                    )
                    .build()
                client.newCall(req).execute().use { resp ->
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    if (contentType.startsWith("audio/")) {
                        directAudioUrl = resp.request.url.toString()
                    } else if (contentType.contains("text/html")) {
                        val html = resp.body?.string()?.take(65_000).orEmpty()
                        if (title.isNullOrBlank()) {
                            title = extractMetaContent(html, "og:title")
                                ?: extractHtmlTitle(html)
                        }
                        if (description.isNullOrBlank()) {
                            description = extractMetaContent(html, "og:description")
                                ?: extractMetaContent(html, "description")
                        }
                        val ogAudio = extractMetaContent(html, "og:audio")
                            ?: extractMetaContent(html, "og:audio:secure_url")
                            ?: extractDirectAudioFromHtml(html)
                        if (!ogAudio.isNullOrBlank() && ogAudio.startsWith("http")) {
                            directAudioUrl = ogAudio
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 3. Query MusicBrainz if we found a title
        var mbHint: String? = null
        if (!title.isNullOrBlank()) {
            mbHint = queryMusicBrainz(title!!, author)
        }

        ScrapedMediaInfo(
            platform = platform,
            title = title,
            author = author,
            description = description,
            musicBrainzHint = mbHint,
            directAudioUrl = directAudioUrl
        )
    }

    private fun queryMusicBrainz(title: String, author: String?): String? {
        return try {
            val cleanQuery = if (!author.isNullOrBlank()) "$title $author" else title
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            val req = Request.Builder()
                .url("https://musicbrainz.org/ws/2/recording/?query=$encoded&fmt=json&limit=2")
                .header("User-Agent", "MTSonicRadar/1.0 (contact@mtproducts.local)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val recordings = json.optJSONArray("recordings") ?: return null
                if (recordings.length() == 0) return null
                val first = recordings.getJSONObject(0)
                val recTitle = first.optString("title")
                val credits = first.optJSONArray("artist-credit")
                val artistName = if (credits != null && credits.length() > 0) {
                    credits.getJSONObject(0).optString("name")
                } else ""
                val releases = first.optJSONArray("releases")
                val releaseTitle = if (releases != null && releases.length() > 0) {
                    releases.getJSONObject(0).optString("title")
                } else ""
                "$recTitle - $artistName ($releaseTitle)".trim()
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun extractAudioSnippetForAi(uri: Uri): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val displayName = queryFileName(uri).lowercase()

        // If already a compact audio file under 12 MB, send directly
        val directBytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val maxRead = 12 * 1024 * 1024
            val buffer = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0
            while (total < maxRead) {
                val read = input.read(buffer)
                if (read == -1) break
                val take = read.coerceAtMost(maxRead - total)
                out.write(buffer, 0, take)
                total += take
            }
            out.toByteArray()
        } ?: throw IllegalStateException("Unable to read selected file.")

        val isAudioMime = mime.startsWith("audio/") ||
            displayName.endsWith(".mp3") || displayName.endsWith(".m4a") ||
            displayName.endsWith(".wav") || displayName.endsWith(".ogg") ||
            displayName.endsWith(".aac")

        if (isAudioMime && directBytes.size <= 11 * 1024 * 1024) {
            val resolvedMime = when {
                mime.startsWith("audio/") -> mime
                displayName.endsWith(".mp3") -> "audio/mp3"
                displayName.endsWith(".wav") -> "audio/wav"
                displayName.endsWith(".ogg") -> "audio/ogg"
                else -> "audio/mp4"
            }
            return@withContext directBytes to resolvedMime
        }

        // Otherwise extract audio track to temporary .m4a using MediaExtractor + MediaMuxer
        val tempFile = File(context.cacheDir, "ai_snippet_${System.currentTimeMillis()}.m4a")
        try {
            extractAudioTrackToFile(uri, tempFile, maxDurationUs = 45_000_000L) {}
            val bytes = tempFile.readBytes()
            bytes to "audio/mp4"
        } finally {
            tempFile.delete()
        }
    }

    suspend fun extractLocalUriToDownloads(
        uri: Uri,
        desiredTitle: String,
        onProgress: suspend (Int) -> Unit
    ): SavedAudioOutput = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(desiredTitle)
        val mime = context.contentResolver.getType(uri).orEmpty()
        val origName = queryFileName(uri)

        val tempFile = File(context.cacheDir, "extract_${System.currentTimeMillis()}.m4a")
        val finalName: String
        val finalMime: String

        if (mime.startsWith("audio/mpeg") || origName.endsWith(".mp3", ignoreCase = true)) {
            finalName = "$safeName.mp3"
            finalMime = "audio/mpeg"
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buf = ByteArray(8192)
                    var copied = 0L
                    val total = queryFileSize(uri).coerceAtLeast(1L)
                    while (true) {
                        val r = input.read(buf)
                        if (r == -1) break
                        output.write(buf, 0, r)
                        copied += r
                        onProgress(((copied * 100) / total).toInt().coerceIn(5, 95))
                    }
                }
            } ?: throw IllegalStateException("Could not open selected audio file.")
        } else {
            finalName = "$safeName.m4a"
            finalMime = "audio/mp4"
            extractAudioTrackToFile(uri, tempFile, maxDurationUs = Long.MAX_VALUE, onProgress = onProgress)
        }

        val saved = persistTempFileToDeviceDownloads(tempFile, finalName, finalMime)
        tempFile.delete()
        onProgress(100)
        saved
    }

    suspend fun downloadRemoteAudioStream(
        audioUrl: String,
        desiredTitle: String,
        onProgress: suspend (Int) -> Unit
    ): SavedAudioOutput = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(audioUrl)
            .header("User-Agent", "MTSonicRadar/1.0")
            .build()

        val tempFile = File(context.cacheDir, "dl_${System.currentTimeMillis()}.tmp")
        var resolvedMime = "audio/mpeg"
        var ext = "mp3"

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} downloading audio stream.")
            }
            val ct = resp.header("Content-Type").orEmpty().lowercase()
            if (ct.contains("mp4") || ct.contains("aac") || audioUrl.contains(".m4a", ignoreCase = true)) {
                resolvedMime = "audio/mp4"
                ext = "m4a"
            } else if (ct.contains("wav") || audioUrl.contains(".wav", ignoreCase = true)) {
                resolvedMime = "audio/wav"
                ext = "wav"
            } else if (ct.contains("ogg") || audioUrl.contains(".ogg", ignoreCase = true)) {
                resolvedMime = "audio/ogg"
                ext = "ogg"
            }

            val body = resp.body ?: throw IllegalStateException("Empty download body.")
            val total = body.contentLength().coerceAtLeast(1L)
            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buf = ByteArray(8192)
                    var downloaded = 0L
                    var lastPct = -1
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val pct = if (body.contentLength() > 0) {
                            ((downloaded * 100) / total).toInt().coerceIn(1, 95)
                        } else 50
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(pct)
                        }
                    }
                }
            }
        }

        val finalName = "${sanitizeFileName(desiredTitle)}.$ext"
        val saved = persistTempFileToDeviceDownloads(tempFile, finalName, resolvedMime)
        tempFile.delete()
        onProgress(100)
        saved
    }

    suspend fun saveWavBytesToDownloads(
        wavBytes: ByteArray,
        desiredTitle: String
    ): SavedAudioOutput = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "mic_${System.currentTimeMillis()}.wav")
        tempFile.writeBytes(wavBytes)
        val finalName = "${sanitizeFileName(desiredTitle)}.wav"
        val saved = persistTempFileToDeviceDownloads(tempFile, finalName, "audio/wav")
        tempFile.delete()
        saved
    }

    private suspend fun extractAudioTrackToFile(
        uri: Uri,
        destFile: File,
        maxDurationUs: Long,
        onProgress: suspend (Int) -> Unit
    ) {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)

        var audioTrackIndex = -1
        var audioFormat: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                audioTrackIndex = i
                audioFormat = format
                break
            }
        }

        if (audioTrackIndex == -1 || audioFormat == null) {
            extractor.release()
            throw IllegalStateException("No audio track found in the selected media file.")
        }

        val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
            audioFormat.getLong(MediaFormat.KEY_DURATION)
        } else 0L

        extractor.selectTrack(audioTrackIndex)
        val muxer = MediaMuxer(destFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val muxerTrackIndex = muxer.addTrack(audioFormat)
        muxer.start()

        val maxBufferSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
            audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(65536)
        } else 256 * 1024

        val buffer = ByteBuffer.allocate(maxBufferSize)
        val bufferInfo = android.media.MediaCodec.BufferInfo()
        var lastPct = -1

        try {
            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > maxDurationUs) break

                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = sampleTime
                bufferInfo.flags = extractor.sampleFlags
                muxer.writeSampleData(muxerTrackIndex, buffer, bufferInfo)
                extractor.advance()

                if (durationUs > 0) {
                    val pct = ((sampleTime * 100) / durationUs).toInt().coerceIn(5, 95)
                    if (pct != lastPct) {
                        lastPct = pct
                        onProgress(pct)
                    }
                }
            }
        } finally {
            try {
                muxer.stop()
            } catch (_: Exception) {
            }
            muxer.release()
            extractor.release()
        }
    }

    private fun persistTempFileToDeviceDownloads(
        tempFile: File,
        fileName: String,
        mimeType: String
    ): SavedAudioOutput {
        val sizeBytes = tempFile.length()

        // Always save an app-scoped copy for guaranteed FileProvider playback/sharing
        val appDownloadsDir = File(context.filesDir, "downloads").apply { mkdirs() }
        val internalCopy = File(appDownloadsDir, fileName)
        tempFile.copyTo(internalCopy, overwrite = true)

        var publicUriString = ""
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MT Sonic Radar")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        tempFile.inputStream().use { it.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                    publicUriString = itemUri.toString()
                }
            } catch (_: Exception) {
            }
        }

        return SavedAudioOutput(
            fileName = fileName,
            filePath = internalCopy.absolutePath,
            contentUri = publicUriString,
            mimeType = mimeType,
            sizeBytes = sizeBytes
        )
    }

    fun queryFileName(uri: Uri): String {
        var result = "media_audio"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    result = cursor.getString(idx) ?: result
                }
            }
        }
        return result
    }

    private fun queryFileSize(uri: Uri): Long {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0) return cursor.getLong(idx)
            }
        }
        return 0L
    }

    fun clearAppCache(): Double {
        var freedBytes = 0L
        freedBytes += deleteDirContents(context.cacheDir)
        freedBytes += deleteDirContents(context.codeCacheDir)
        return freedBytes / (1024.0 * 1024.0)
    }

    private fun deleteDirContents(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var bytes = 0L
        dir.listFiles()?.forEach { child ->
            bytes += if (child.isDirectory) {
                val sub = deleteDirContents(child)
                child.delete()
                sub
            } else {
                val len = child.length()
                if (child.delete()) len else 0L
            }
        }
        return bytes
    }

    private fun isDirectMediaExtension(url: String): Boolean {
        val clean = url.substringBefore("?").lowercase()
        return clean.endsWith(".mp3") || clean.endsWith(".m4a") || clean.endsWith(".wav") ||
            clean.endsWith(".aac") || clean.endsWith(".ogg") || clean.endsWith(".mp4")
    }

    private fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(48)
        return if (cleaned.isBlank()) "MT_Radar_${System.currentTimeMillis()}" else cleaned
    }

    private fun extractMetaContent(html: String, propertyName: String): String? {
        val regex = Regex(
            """<meta[^>]+(?:property|name)=["']${Regex.escape(propertyName)}["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        return regex.find(html)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun extractHtmlTitle(html: String): String? {
        val regex = Regex("""<title[^>]*>([^<]+)</title>""", RegexOption.IGNORE_CASE)
        return regex.find(html)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun extractDirectAudioFromHtml(html: String): String? {
        val regex = Regex("""https?://[^\s"'<>]+?\.(?:mp3|m4a|aac|wav)(?:\?[^\s"'<>]*)?""", RegexOption.IGNORE_CASE)
        return regex.find(html)?.value
    }
}
