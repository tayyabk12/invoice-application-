package com.example.firebase

import android.util.Log
import com.example.viewmodel.DraftLineItem
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiGeneratedCctvQuote(
    val projectSummary: String,
    val recommendedNotes: String,
    val items: List<DraftLineItem>
)

sealed interface GeminiQuoteUiState {
    data object Idle : GeminiQuoteUiState
    data object Loading : GeminiQuoteUiState
    data class Success(val quote: AiGeneratedCctvQuote) : GeminiQuoteUiState
    data class Error(val message: String) : GeminiQuoteUiState
}

sealed interface GeminiAdvisorUiState {
    data object Idle : GeminiAdvisorUiState
    data object Loading : GeminiAdvisorUiState
    data class Streaming(val partialText: String) : GeminiAdvisorUiState
    data class Success(val fullText: String) : GeminiAdvisorUiState
    data class Error(val message: String) : GeminiAdvisorUiState
}

/**
 * Gemini AI Logic service (`Firebase.ai`) using `gemini-3.8-flash` for:
 * 1. Structured JSON CCTV Bill-of-Materials & Sale Invoice line item generation.
 * 2. Streaming CCTV Site Design, Storage Calculator & Warranty Advisor.
 */
class GeminiCctvAssistant {

    private val quoteJsonSchema by lazy {
        val lineItemSchema = Schema.obj(
            properties = mapOf(
                "description" to Schema.string(description = "UPPERCASE CCTV item name matching Indian surveillance invoice style, e.g. SA VISION 5MP IP DOM"),
                "warrantyNote" to Schema.string(description = "UPPERCASE warranty note in parentheses, e.g. (2 YEAR GUARANTEE ONLY INTERNAL ISSUE) or (NO GUARANTEE)"),
                "hsnSac" to Schema.string(description = "4 or 8 digit Indian HSN/SAC code, e.g. 85258900 or 995463"),
                "quantity" to Schema.integer(description = "Integer quantity required for the installation"),
                "unitPriceInr" to Schema.double(description = "Unit price in Indian Rupees (INR), e.g. 2200")
            )
        )
        Schema.obj(
            properties = mapOf(
                "projectSummary" to Schema.string(description = "Short 1-2 sentence summary of the recommended CCTV system"),
                "recommendedNotes" to Schema.string(description = "Installation and warranty terms note for the invoice"),
                "items" to Schema.array(
                    items = lineItemSchema,
                    description = "Itemized CCTV cameras, NVR/DVR, HDD, PoE switch, cable, accessories, and installation charges"
                )
            )
        )
    }

    private val structuredQuoteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quoteJsonSchema
                temperature = 0.3f
            }
        )
    }

    private val advisorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash"
        )
    }

    suspend fun generateStructuredCctvQuote(
        siteRequirement: String,
        catalogContext: String
    ): Result<AiGeneratedCctvQuote> {
        val prompt = """
            You are a senior Indian CCTV & surveillance installation estimator for Sentinel Vision Security Systems.
            Convert the user's site requirement into a complete, realistic Indian Rupee (INR) CCTV Sale Invoice quote.
            
            Prefer matching or adapting equipment and rates from our catalog where appropriate:
            $catalogContext
            
            Formatting rules:
            - All item descriptions must be UPPERCASE (e.g., "SA VISION 5MP IP DOM", "8CH 4K NVR RECORDER", "8 PORT GIGABIT POE SWITCH", "SURVEILLANCE HDD 2TB", "CAT6 COPPER CABLE ROLL", "4X4 PVC JUNCTION BOX", "INSTALLATION & COMMISSIONING").
            - All warrantyNote fields must be UPPERCASE inside parentheses (e.g., "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)", "(3 YEAR MANUFACTURER WARRANTY)", "(NO GUARANTEE)").
            - Include cameras, matching NVR/DVR channel capacity, PoE switch/SMPS, surveillance hard disk, cabling, junction boxes/BNC/RJ45 accessories, and installation labor unless the user asks for specific parts only.
            
            User Site Requirement:
            $siteRequirement
        """.trimIndent()

        return try {
            val responseText = withTimeout(60_000L) {
                val response = structuredQuoteModel.generateContent(prompt)
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Gemini returned an empty quote response.")
            }
            val parsed = parseQuoteJson(responseText)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e("GeminiCctvAssistant", "Structured quote generation timed out", e)
            Result.failure(IllegalStateException("Gemini request timed out after 60s. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("GeminiCctvAssistant", "Structured quote generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamTechnicalAdvice(
        question: String,
        onPartialUpdate: (String) -> Unit
    ): Result<String> {
        val prompt = """
            You are Sentinel Vision's AI CCTV Installation & Warranty Advisor for Indian surveillance integrators.
            Provide concise, practical guidance (camera placement, NVR channel & PoE budget, HDD storage days at H.265, cable runs, or invoice warranty phrasing).
            
            User Question:
            $question
        """.trimIndent()

        return try {
            val fullText = withTimeout(60_000L) {
                val builder = StringBuilder()
                advisorModel.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        builder.append(piece)
                        onPartialUpdate(builder.toString())
                    }
                }
                builder.toString().ifBlank {
                    throw IllegalStateException("Gemini returned an empty response.")
                }
            }
            Result.success(fullText)
        } catch (e: TimeoutCancellationException) {
            Log.e("GeminiCctvAssistant", "Advisor stream timed out", e)
            Result.failure(IllegalStateException("Gemini request timed out after 60s. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("GeminiCctvAssistant", "Advisor stream failed", e)
            Result.failure(e)
        }
    }

    private fun parseQuoteJson(jsonString: String): AiGeneratedCctvQuote {
        val root = JSONObject(jsonString)
        val summary = root.optString("projectSummary", "AI-Generated CCTV Surveillance Package")
        val notes = root.optString(
            "recommendedNotes",
            "50% ADVANCE PAYMENT. WARRANTY COVERS INTERNAL MANUFACTURING DEFECTS ONLY."
        )
        val itemsArray = root.optJSONArray("items")
        val parsedItems = mutableListOf<DraftLineItem>()
        if (itemsArray != null) {
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.optJSONObject(i) ?: continue
                val desc = obj.optString("description", "").trim().uppercase()
                if (desc.isBlank()) continue
                val warrantyRaw = obj.optString("warrantyNote", "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)").trim().uppercase()
                val formattedWarranty = if (warrantyRaw.isNotEmpty() && !warrantyRaw.startsWith("(")) {
                    "($warrantyRaw)"
                } else {
                    warrantyRaw
                }
                val hsn = obj.optString("hsnSac", "85258900").trim()
                val qty = obj.optInt("quantity", 1).coerceAtLeast(1)
                val price = obj.optDouble("unitPriceInr", 1500.0).coerceAtLeast(0.0)
                val cleanPrice = if (price % 1.0 == 0.0) {
                    price.toLong().toString()
                } else {
                    price.toString()
                }
                parsedItems.add(
                    DraftLineItem(
                        uid = System.nanoTime() + i,
                        description = desc,
                        warrantyNote = formattedWarranty,
                        hsnSac = hsn,
                        quantityText = qty.toString(),
                        unitPriceText = cleanPrice
                    )
                )
            }
        }
        if (parsedItems.isEmpty()) {
            throw IllegalStateException("Could not parse any CCTV line items from Gemini response.")
        }
        return AiGeneratedCctvQuote(
            projectSummary = summary,
            recommendedNotes = notes,
            items = parsedItems
        )
    }
}
