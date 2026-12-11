package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audio_downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val fileName: String,
    val filePath: String,
    val contentUri: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val progress: Int,
    val status: String,
    val sourceUrl: String,
    val errorMessage: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
