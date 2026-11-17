package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BrandBreakdown
import com.example.data.model.BrandScanEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app_name is BrandID`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("BrandID", appName)
    }

    @Test
    fun `brand entity roundtrip preserves lists and stock info`() {
        val domain = BrandBreakdown(
            id = 42L,
            logoDetected = true,
            confidence = "High",
            companyName = "Nike, Inc.",
            tagline = "Just Do It",
            industry = "Athletic Footwear & Apparel",
            foundedYear = "1964 · Eugene, Oregon",
            founders = listOf("Phil Knight", "Bill Bowerman"),
            headquarters = "Beaverton, Oregon, USA",
            isPubliclyTraded = true,
            stockSymbol = "NKE",
            stockExchange = "NYSE",
            ownershipType = "Publicly Traded",
            parentCompany = "Independent",
            majorOwners = listOf("Phil Knight (Travis Knight Trust)", "Vanguard", "BlackRock"),
            ceoOrLeader = "Elliott Hill",
            ownershipSummary = "Publicly listed on the NYSE with controlling Class A voting shares held by the Knight family.",
            overview = "Global athletic footwear, apparel, and equipment leader.",
            flagshipProducts = listOf("Air Jordan", "Air Max", "Pegasus"),
            officialWebsite = "https://www.nike.com",
            whereToFindProducts = listOf("Nike.com", "Nike Retail Stores", "Foot Locker", "Dick's Sporting Goods"),
            geographicAvailability = "Worldwide",
            keyCompetitors = listOf("Adidas", "Puma", "New Balance"),
            logoTrivia = "The Swoosh logo was designed in 1971 by Carolyn Davidson for $35.",
            isBookmarked = true
        )

        val entity = BrandScanEntity.fromDomain(domain)
        val restored = entity.toDomain()

        assertEquals(domain.companyName, restored.companyName)
        assertEquals(domain.stockSymbol, restored.stockSymbol)
        assertEquals(domain.founders, restored.founders)
        assertEquals(domain.whereToFindProducts, restored.whereToFindProducts)
        assertTrue(restored.isBookmarked)
    }
}
