package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.data.ai.BrandAnalyzerService
import com.example.data.local.BrandScanDao
import com.example.data.model.BrandBreakdown
import com.example.data.model.BrandScanEntity
import com.example.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class BrandRepository(
    private val context: Context,
    private val dao: BrandScanDao,
    private val analyzer: BrandAnalyzerService
) {

    fun observeAllScans(): Flow<List<BrandBreakdown>> {
        return dao.observeAllScans().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    fun observeScanById(id: Long): Flow<BrandBreakdown?> {
        return dao.observeScanById(id).map { it?.toDomain() }
    }

    suspend fun scanLogoBitmap(
        bitmap: Bitmap,
        onStatus: (String) -> Unit = {}
    ): BrandBreakdown {
        val normalized = withContext(Dispatchers.Default) {
            ImageUtils.scaleDownBitmap(bitmap, 768)
        }
        val analyzed = analyzer.analyzeLogoBitmap(normalized, onStatus)
        if (!analyzed.logoDetected) {
            return analyzed
        }
        val thumbPath = withContext(Dispatchers.IO) {
            ImageUtils.saveScanThumbnail(context, normalized)
        }
        val withMeta = analyzed.copy(
            thumbnailPath = thumbPath,
            scannedAtMillis = System.currentTimeMillis()
        )
        val newId = dao.insertScan(BrandScanEntity.fromDomain(withMeta))
        return withMeta.copy(id = newId)
    }

    suspend fun lookupCompanyByName(
        query: String,
        onStatus: (String) -> Unit = {}
    ): BrandBreakdown {
        val analyzed = analyzer.analyzeCompanyByName(query.trim(), onStatus)
        if (!analyzed.logoDetected) {
            return analyzed
        }
        val withMeta = analyzed.copy(scannedAtMillis = System.currentTimeMillis())
        val newId = dao.insertScan(BrandScanEntity.fromDomain(withMeta))
        return withMeta.copy(id = newId)
    }

    suspend fun askFollowUp(brand: BrandBreakdown, question: String): String {
        return analyzer.askFollowUpQuestion(brand, question)
    }

    suspend fun toggleBookmark(id: Long, currentlyBookmarked: Boolean) {
        dao.updateBookmarked(id, !currentlyBookmarked)
    }

    suspend fun deleteScan(id: Long) {
        val existing = dao.getScanById(id)
        if (existing != null) {
            withContext(Dispatchers.IO) {
                ImageUtils.deleteThumbnail(existing.thumbnailPath)
            }
            dao.deleteScanById(id)
        }
    }
}
