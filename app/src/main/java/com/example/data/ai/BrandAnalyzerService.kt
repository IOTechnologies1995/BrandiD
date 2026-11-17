package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.BrandBreakdown
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class BrandAnalyzerService {

    private val brandSchema = Schema.obj(
        properties = mapOf(
            "logoDetected" to Schema.boolean(
                description = "True if a recognizable company, brand, or product logo is identified; false otherwise."
            ),
            "confidence" to Schema.string(
                description = "Confidence level: High, Medium, or Low."
            ),
            "companyName" to Schema.string(
                description = "Official name of the company or brand."
            ),
            "tagline" to Schema.string(
                description = "Concise one-line positioning statement or slogan."
            ),
            "industry" to Schema.string(
                description = "Primary industry or sector."
            ),
            "foundedYear" to Schema.string(
                description = "Founding year and location if known (e.g., 1976 · Los Altos, CA)."
            ),
            "founders" to Schema.array(
                items = Schema.string(),
                description = "Company founders."
            ),
            "headquarters" to Schema.string(
                description = "Current headquarters city and country."
            ),
            "isPubliclyTraded" to Schema.boolean(
                description = "True if publicly traded."
            ),
            "stockSymbol" to Schema.string(
                description = "Ticker symbol (e.g., AAPL) or Private."
            ),
            "stockExchange" to Schema.string(
                description = "Exchange (e.g., NASDAQ, NYSE) or Private Company."
            ),
            "ownershipType" to Schema.string(
                description = "Publicly Traded, Privately Held, Subsidiary, or Non-Profit."
            ),
            "parentCompany" to Schema.string(
                description = "Parent company if subsidiary, else Independent."
            ),
            "majorOwners" to Schema.array(
                items = Schema.string(),
                description = "Key owners, parent groups, or largest shareholders."
            ),
            "ceoOrLeader" to Schema.string(
                description = "Current CEO or executive leader."
            ),
            "ownershipSummary" to Schema.string(
                description = "1-2 sentence explanation of who owns and controls the company."
            ),
            "overview" to Schema.string(
                description = "2-3 sentence summary of the company's history and business model."
            ),
            "flagshipProducts" to Schema.array(
                items = Schema.string(),
                description = "3-5 flagship products or services."
            ),
            "officialWebsite" to Schema.string(
                description = "Official website URL starting with https://."
            ),
            "whereToFindProducts" to Schema.array(
                items = Schema.string(),
                description = "3-5 specific retailers, marketplaces, or stores where their products are sold."
            ),
            "geographicAvailability" to Schema.string(
                description = "Regions where products are available."
            ),
            "keyCompetitors" to Schema.array(
                items = Schema.string(),
                description = "2-4 primary competitors."
            ),
            "logoTrivia" to Schema.string(
                description = "1 interesting fact about the logo or company origin."
            )
        ),
        optionalProperties = listOf(
            "tagline",
            "founders",
            "majorOwners",
            "officialWebsite",
            "geographicAvailability",
            "keyCompetitors",
            "logoTrivia"
        )
    )

    private val primaryStructuredConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = brandSchema
            temperature = 0.2f
            maxOutputTokens = 1400
            thinkingConfig = thinkingConfig {
                thinkingLevel = ThinkingLevel.LOW
            }
        }
    }

    private val fallbackStructuredConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = brandSchema
            temperature = 0.2f
            maxOutputTokens = 1400
        }
    }

    private val primaryStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = primaryStructuredConfig,
            requestOptions = RequestOptions(timeoutInMillis = 40_000L)
        )
    }

    private val fastFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = fallbackStructuredConfig,
            requestOptions = RequestOptions(timeoutInMillis = 30_000L)
        )
    }

    private val followUpModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.35f
                maxOutputTokens = 512
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            requestOptions = RequestOptions(timeoutInMillis = 35_000L)
        )
    }

    private val followUpFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                temperature = 0.35f
                maxOutputTokens = 512
            },
            requestOptions = RequestOptions(timeoutInMillis = 25_000L)
        )
    }

    suspend fun analyzeLogoBitmap(
        bitmap: Bitmap,
        onStatus: (String) -> Unit = {}
    ): BrandBreakdown {
        val prompt = """
            Identify any company, brand, or product logo/wordmark in this image.
            Return a concise, accurate JSON breakdown: founding year/place, stock ticker & exchange (or private), ownership & parent company, CEO, company overview, flagship products, official website, where consumers can find/buy their products, competitors, and logo trivia.
            If no brand or logo is visible, set logoDetected to false and explain briefly in overview.
        """.trimIndent()

        val inputContent = withContext(Dispatchers.Default) {
            content {
                image(bitmap)
                text(prompt)
            }
        }

        return runStructuredWithFallback(
            onStatus = onStatus,
            primaryCall = { streamStructured(primaryStructuredModel, inputContent, onStatus) },
            fallbackCall = { streamStructured(fastFallbackModel, inputContent, onStatus) }
        )
    }

    suspend fun analyzeCompanyByName(
        companyQuery: String,
        onStatus: (String) -> Unit = {}
    ): BrandBreakdown {
        val prompt = """
            Identify the company or brand "$companyQuery" and return an accurate JSON breakdown: founding year/place, stock ticker & exchange (or private), ownership & parent company, CEO, company overview, flagship products, official website, where consumers can find/buy their products, competitors, and logo trivia.
            Set logoDetected to true if "$companyQuery" is a real brand or company; otherwise false.
        """.trimIndent()

        val inputContent = content { text(prompt) }

        return runStructuredWithFallback(
            onStatus = onStatus,
            primaryCall = { streamStructured(primaryStructuredModel, inputContent, onStatus) },
            fallbackCall = { streamStructured(fastFallbackModel, inputContent, onStatus) }
        )
    }

    suspend fun askFollowUpQuestion(brand: BrandBreakdown, question: String): String {
        val prompt = """
            You are BrandID, a concise corporate intelligence analyst.
            Company: ${brand.companyName} (${brand.industry}, Stock: ${brand.stockExchange} ${brand.stockSymbol}, Founded: ${brand.foundedYear}).
            Answer clearly in 2-4 plain-text sentences without markdown:
            $question
        """.trimIndent()

        return try {
            val response = withTimeout(35_000L) {
                followUpModel.generateContent(prompt)
            }
            response.text?.trim()?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Model returned an empty answer.")
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Log.w(TAG, "Primary follow-up timed out, retrying with flash-lite", e)
            runFollowUpFallback(prompt)
        } catch (e: RequestTimeoutException) {
            Log.w(TAG, "Primary follow-up HTTP timeout, retrying with flash-lite", e)
            runFollowUpFallback(prompt)
        } catch (e: Exception) {
            Log.e(TAG, "Follow-up query failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Failed to answer question.", e)
        }
    }

    private suspend fun runFollowUpFallback(prompt: String): String {
        return try {
            val response = withTimeout(25_000L) {
                followUpFallbackModel.generateContent(prompt)
            }
            response.text?.trim()?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Model returned an empty answer.")
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Request timed out. Please check your connection and try again.", e)
        } catch (e: RequestTimeoutException) {
            throw IllegalStateException("Request timed out. Please check your connection and try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException(e.localizedMessage ?: "Failed to answer question.", e)
        }
    }

    private suspend fun runStructuredWithFallback(
        onStatus: (String) -> Unit,
        primaryCall: suspend () -> String,
        fallbackCall: suspend () -> String
    ): BrandBreakdown {
        try {
            val rawJson = withTimeout(40_000L) { primaryCall() }
            return parseBrandJson(rawJson)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Log.w(TAG, "Primary model timed out after 40s, falling back to gemini-3.5-flash-lite", e)
        } catch (e: RequestTimeoutException) {
            Log.w(TAG, "Primary model HTTP timed out, falling back to gemini-3.5-flash-lite", e)
        } catch (e: Exception) {
            Log.e(TAG, "Brand analysis failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Brand recognition failed.", e)
        }

        // Fast fallback attempt
        return try {
            onStatus("Switching to fast analyzer…")
            val rawJson = withTimeout(30_000L) { fallbackCall() }
            parseBrandJson(rawJson)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Fallback brand analysis timed out", e)
            throw IllegalStateException("Analysis timed out. Please check your internet connection and try again.", e)
        } catch (e: RequestTimeoutException) {
            Log.e(TAG, "Fallback brand analysis HTTP timed out", e)
            throw IllegalStateException("Analysis timed out. Please check your internet connection and try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback brand analysis failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Brand recognition failed.", e)
        }
    }

    private suspend fun streamStructured(
        model: GenerativeModel,
        inputContent: Content,
        onStatus: (String) -> Unit
    ): String {
        val builder = StringBuilder()
        var receivedFirstChunk = false
        model.generateContentStream(inputContent).collect { chunk ->
            val piece = chunk.text.orEmpty()
            if (piece.isNotEmpty()) {
                if (!receivedFirstChunk) {
                    receivedFirstChunk = true
                    onStatus("Receiving corporate dossier…")
                }
                builder.append(piece)
            }
        }
        val result = builder.toString().trim()
        if (result.isEmpty()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return result
    }

    private fun parseBrandJson(rawJson: String): BrandBreakdown {
        val json = JSONObject(rawJson)
        return BrandBreakdown(
            logoDetected = json.optBoolean("logoDetected", true),
            confidence = json.optString("confidence", "Medium").ifBlank { "Medium" },
            companyName = json.optString("companyName", "Unknown Brand").ifBlank { "Unknown Brand" },
            tagline = json.optString("tagline", ""),
            industry = json.optString("industry", "General"),
            foundedYear = json.optString("foundedYear", "Unknown"),
            founders = json.optStringList("founders"),
            headquarters = json.optString("headquarters", "Unknown"),
            isPubliclyTraded = json.optBoolean("isPubliclyTraded", false),
            stockSymbol = json.optString("stockSymbol", "N/A"),
            stockExchange = json.optString("stockExchange", "Private"),
            ownershipType = json.optString("ownershipType", "Unknown"),
            parentCompany = json.optString("parentCompany", "Independent"),
            majorOwners = json.optStringList("majorOwners"),
            ceoOrLeader = json.optString("ceoOrLeader", "Unknown"),
            ownershipSummary = json.optString("ownershipSummary", ""),
            overview = json.optString("overview", ""),
            flagshipProducts = json.optStringList("flagshipProducts"),
            officialWebsite = json.optString("officialWebsite", ""),
            whereToFindProducts = json.optStringList("whereToFindProducts"),
            geographicAvailability = json.optString("geographicAvailability", "Global"),
            keyCompetitors = json.optStringList("keyCompetitors"),
            logoTrivia = json.optString("logoTrivia", "")
        )
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optString(index).trim().takeIf { it.isNotBlank() }
        }
    }

    companion object {
        private const val TAG = "BrandAnalyzerService"
    }
}
