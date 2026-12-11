package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "archive_tracks")
data class ArchiveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val sourceUrl: String,
    val downloadableAudioUrl: String,
    val localMediaUri: String,
    val sourceType: String,
    val timestamp: Long = System.currentTimeMillis()
)
