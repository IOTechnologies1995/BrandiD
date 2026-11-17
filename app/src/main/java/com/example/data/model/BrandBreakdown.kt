package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray

data class BrandBreakdown(
    val id: Long = 0L,
    val logoDetected: Boolean,
    val confidence: String,
    val companyName: String,
    val tagline: String,
    val industry: String,
    val foundedYear: String,
    val founders: List<String>,
    val headquarters: String,
    val isPubliclyTraded: Boolean,
    val stockSymbol: String,
    val stockExchange: String,
    val ownershipType: String,
    val parentCompany: String,
    val majorOwners: List<String>,
    val ceoOrLeader: String,
    val ownershipSummary: String,
    val overview: String,
    val flagshipProducts: List<String>,
    val officialWebsite: String,
    val whereToFindProducts: List<String>,
    val geographicAvailability: String,
    val keyCompetitors: List<String>,
    val logoTrivia: String,
    val thumbnailPath: String? = null,
    val scannedAtMillis: Long = System.currentTimeMillis(),
    val isBookmarked: Boolean = false
)

@Entity(tableName = "brand_scans")
data class BrandScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val logoDetected: Boolean,
    val confidence: String,
    val companyName: String,
    val tagline: String,
    val industry: String,
    val foundedYear: String,
    val foundersJson: String,
    val headquarters: String,
    val isPubliclyTraded: Boolean,
    val stockSymbol: String,
    val stockExchange: String,
    val ownershipType: String,
    val parentCompany: String,
    val majorOwnersJson: String,
    val ceoOrLeader: String,
    val ownershipSummary: String,
    val overview: String,
    val flagshipProductsJson: String,
    val officialWebsite: String,
    val whereToFindProductsJson: String,
    val geographicAvailability: String,
    val keyCompetitorsJson: String,
    val logoTrivia: String,
    val thumbnailPath: String?,
    val scannedAtMillis: Long,
    val isBookmarked: Boolean
) {
    fun toDomain(): BrandBreakdown = BrandBreakdown(
        id = id,
        logoDetected = logoDetected,
        confidence = confidence,
        companyName = companyName,
        tagline = tagline,
        industry = industry,
        foundedYear = foundedYear,
        founders = jsonToList(foundersJson),
        headquarters = headquarters,
        isPubliclyTraded = isPubliclyTraded,
        stockSymbol = stockSymbol,
        stockExchange = stockExchange,
        ownershipType = ownershipType,
        parentCompany = parentCompany,
        majorOwners = jsonToList(majorOwnersJson),
        ceoOrLeader = ceoOrLeader,
        ownershipSummary = ownershipSummary,
        overview = overview,
        flagshipProducts = jsonToList(flagshipProductsJson),
        officialWebsite = officialWebsite,
        whereToFindProducts = jsonToList(whereToFindProductsJson),
        geographicAvailability = geographicAvailability,
        keyCompetitors = jsonToList(keyCompetitorsJson),
        logoTrivia = logoTrivia,
        thumbnailPath = thumbnailPath,
        scannedAtMillis = scannedAtMillis,
        isBookmarked = isBookmarked
    )

    companion object {
        fun fromDomain(brand: BrandBreakdown): BrandScanEntity = BrandScanEntity(
            id = brand.id,
            logoDetected = brand.logoDetected,
            confidence = brand.confidence,
            companyName = brand.companyName,
            tagline = brand.tagline,
            industry = brand.industry,
            foundedYear = brand.foundedYear,
            foundersJson = listToJson(brand.founders),
            headquarters = brand.headquarters,
            isPubliclyTraded = brand.isPubliclyTraded,
            stockSymbol = brand.stockSymbol,
            stockExchange = brand.stockExchange,
            ownershipType = brand.ownershipType,
            parentCompany = brand.parentCompany,
            majorOwnersJson = listToJson(brand.majorOwners),
            ceoOrLeader = brand.ceoOrLeader,
            ownershipSummary = brand.ownershipSummary,
            overview = brand.overview,
            flagshipProductsJson = listToJson(brand.flagshipProducts),
            officialWebsite = brand.officialWebsite,
            whereToFindProductsJson = listToJson(brand.whereToFindProducts),
            geographicAvailability = brand.geographicAvailability,
            keyCompetitorsJson = listToJson(brand.keyCompetitors),
            logoTrivia = brand.logoTrivia,
            thumbnailPath = brand.thumbnailPath,
            scannedAtMillis = brand.scannedAtMillis,
            isBookmarked = brand.isBookmarked
        )

        private fun listToJson(items: List<String>): String {
            val array = JSONArray()
            items.forEach { array.put(it) }
            return array.toString()
        }

        private fun jsonToList(raw: String): List<String> {
            return try {
                val array = JSONArray(raw)
                (0 until array.length()).mapNotNull { idx ->
                    array.optString(idx).takeIf { it.isNotBlank() }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
