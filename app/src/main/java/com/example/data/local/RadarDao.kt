package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RadarDao {
    @Query("SELECT * FROM archive_tracks ORDER BY timestamp DESC")
    fun observeArchive(): Flow<List<ArchiveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArchive(item: ArchiveEntity): Long

    @Query("DELETE FROM archive_tracks WHERE id = :id")
    suspend fun deleteArchiveById(id: Long)

    @Query("DELETE FROM archive_tracks")
    suspend fun clearArchive()

    @Query("SELECT * FROM audio_downloads ORDER BY timestamp DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(item: DownloadEntity): Long

    @Query("UPDATE audio_downloads SET progress = :progress, status = :status, fileSizeBytes = :size, filePath = :filePath, contentUri = :contentUri, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateDownloadProgress(
        id: Long,
        progress: Int,
        status: String,
        size: Long,
        filePath: String,
        contentUri: String,
        errorMessage: String
    )

    @Query("DELETE FROM audio_downloads WHERE id = :id")
    suspend fun deleteDownloadById(id: Long)
}
