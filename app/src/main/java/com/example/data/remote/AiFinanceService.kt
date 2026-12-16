package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.ParsedTransactionDraft
import com.example.data.model.TxType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiFinanceService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiFinanceService {

    private val transactionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short merchant or transaction title"),
            "txType" to Schema.enumeration(
                values = listOf("EXPENSE", "INCOME", "TRANSFER", "REIMBURSEMENT"),
                description = "Transaction type"
            ),
            "amount" to Schema.double(description = "Total transaction amount as positive number"),
            "adminFee" to Schema.double(description = "Optional admin, service, or transfer fee; 0.0 if none"),
            "categoryName" to Schema.string(description = "Best matching category name from the provided list"),
            "walletHint" to Schema.string(description = "Best matching wallet or card name mentioned, or empty string"),
            "note" to Schema.string(description = "Concise item breakdown or notes"),
            "isReimbursable" to Schema.boolean(description = "True if the transaction is marked for reimbursement")
        ),
        optionalProperties = listOf("adminFee", "walletHint", "note", "isReimbursable")
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = transactionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun parseChatTransaction(
        userText: String,
        availableCategories: List<String>,
        availableWallets: List<String>,
        currencyCode: String
    ): Result<ParsedTransactionDraft> {
        return try {
            val prompt = """
                Extract a personal finance transaction from the user message below.
                The message may be in English, Indonesian, or another language.
                Handle shorthand amounts accurately (e.g. "25k" or "25rb" = 25000, "1.5jt" = 1500000).
                User message: "$userText"
                Default currency: $currencyCode
                Available categories: ${availableCategories.joinToString(", ")}
                Available wallets: ${availableWallets.joinToString(", ")}
                Pick the closest category from the available categories list.
                Pick the closest wallet name into walletHint if mentioned, otherwise leave empty.
                Set txType to EXPENSE, INCOME, TRANSFER, or REIMBURSEMENT.
                Ensure amount is a positive number. Put any fee, tax, or tip mentioned separately into adminFee if appropriate, otherwise 0.0.
            """.trimIndent()

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Model returned an empty response."))
            }
            Result.success(parseDraftJson(jsonString, availableCategories))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat parsing timed out", e)
            Result.failure(Exception("AI parsing timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat parsing failed", e)
            Result.failure(e)
        }
    }

    suspend fun scanReceiptBitmap(
        bitmap: Bitmap,
        availableCategories: List<String>,
        availableWallets: List<String>,
        currencyCode: String
    ): Result<ParsedTransactionDraft> {
        return try {
            val scaled = prepareBitmapForInference(bitmap, maxDim = 1024)
            val prompt = content {
                image(scaled)
                text(
                    """
                    Analyze this receipt photo (in any language) and extract the transaction details.
                    Default currency: $currencyCode
                    Available categories: ${availableCategories.joinToString(", ")}
                    Available wallets: ${availableWallets.joinToString(", ")}
                    Set title to the merchant or store name.
                    Set amount to the final total paid on the receipt as a plain positive number.
                    If a service fee, admin fee, tax, or tip is shown separately from subtotal, put it in adminFee (else 0.0).
                    Summarize purchased items and receipt date in note.
                    Pick the best category from the available categories list.
                    """.trimIndent()
                )
            }

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Model returned an empty receipt analysis."))
            }
            Result.success(parseDraftJson(jsonString, availableCategories))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Receipt scan timed out", e)
            Result.failure(Exception("Receipt scan timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Receipt scan failed", e)
            Result.failure(e)
        }
    }

    private fun parseDraftJson(jsonString: String, categories: List<String>): ParsedTransactionDraft {
        val trimmed = jsonString.trim()
        val json = try {
            JSONObject(trimmed)
        } catch (_: Exception) {
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            if (start >= 0 && end > start) {
                JSONObject(trimmed.substring(start, end + 1))
            } else {
                throw IllegalStateException("Invalid JSON format from AI response")
            }
        }
        val title = json.optString("title", "Transaction").ifBlank { "Transaction" }
        val txTypeRaw = json.optString("txType", "EXPENSE")
        val txType = enumValues<TxType>().firstOrNull { it.name.equals(txTypeRaw, ignoreCase = true) }
            ?: TxType.EXPENSE
        val amount = json.optDouble("amount", 0.0).let { if (it.isNaN() || it <= 0.0) 1.0 else it }
        val adminFee = json.optDouble("adminFee", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
        val rawCategory = json.optString("categoryName", "")
        val matchedCategory = categories.firstOrNull { it.equals(rawCategory, ignoreCase = true) }
            ?: categories.firstOrNull()
            ?: "Food & Drink"
        val walletHint = json.optString("walletHint", "")
        val note = json.optString("note", "")
        val isReimbursable = json.optBoolean("isReimbursable", txType == TxType.REIMBURSEMENT)

        return ParsedTransactionDraft(
            title = title,
            txType = txType,
            amount = amount,
            adminFee = adminFee,
            categoryName = matchedCategory,
            walletHint = walletHint,
            note = note,
            isReimbursable = isReimbursable
        )
    }

    private fun prepareBitmapForInference(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val scaled = if (width <= maxDim && height <= maxDim) {
            bitmap
        } else {
            val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
            val newW = (width * ratio).toInt().coerceAtLeast(1)
            val newH = (height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, newW, newH, true)
        }
        return if (scaled.config == Bitmap.Config.ARGB_8888) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.ARGB_8888, false)
        }
    }
}
