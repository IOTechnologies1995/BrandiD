package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.BrandScanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BrandScanDao {

    @Query("SELECT * FROM brand_scans ORDER BY scannedAtMillis DESC")
    fun observeAllScans(): Flow<List<BrandScanEntity>>

    @Query("SELECT * FROM brand_scans WHERE id = :id LIMIT 1")
    fun observeScanById(id: Long): Flow<BrandScanEntity?>

    @Query("SELECT * FROM brand_scans WHERE id = :id LIMIT 1")
    suspend fun getScanById(id: Long): BrandScanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(entity: BrandScanEntity): Long

    @Query("UPDATE brand_scans SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun updateBookmarked(id: Long, bookmarked: Boolean)

    @Query("DELETE FROM brand_scans WHERE id = :id")
    suspend fun deleteScanById(id: Long)
}
