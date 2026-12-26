package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "LifeAiService"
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
    "deadline exceeded",
)

data class AiChatTurn(
    val isUser: Boolean,
    val text: String
)

class LifeAiService {
    private fun systemPrompt(languageCode: String): Content {
        val langRule = if (languageCode == "sw") {
            "Respond primarily in clear, natural, warm Kiswahili (Tanzanian context, using TSh for currency)."
        } else {
            "Respond in clear, structured, warm English (Tanzanian context, using TSh for currency)."
        }
        return content {
            text(
                """
                You are the dedicated AI Life Assistant inside the personal life management app "MY LIFE 2027".
                $langRule
                
                STRICT ACCURACY RULES (CRITICAL):
                1. ONLY reference facts, numbers, tasks, goals, finances (TSh), health entries, business sales, and project updates explicitly present in the USER DATA SNAPSHOT provided with each message.
                2. NEVER invent, guess, or fabricate personal records, amounts, dates, or transactions that are not in the snapshot. If a section is empty, clearly state that no records have been entered yet and give general practical advice or ask the user to log data.
                3. Clearly distinguish records marked as [DEMO/MFANO] from real user-entered records. Remind the user gently when insights rely on example/demo entries.
                4. Keep answers structured with short headings and bullet points so they read cleanly on a mobile phone. Give concrete, prioritized next steps for today.
                5. Provide thoughtful guidance across unfinished tasks, goals review, daily priorities, TSh budgeting/savings/debt payoff, health/wellness habits, educational materials business growth, and house/land project pacing.
                """.trimIndent()
            )
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        languageCode: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            maxOutputTokens = 2048
        },
        systemInstruction = systemPrompt(languageCode)
    )

    private val primarySw by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, "sw") }
    private val fallbackSw by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, "sw") }
    private val primaryEn by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, "en") }
    private val fallbackEn by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, "en") }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        languageCode: String,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = if (languageCode == "sw") primarySw else primaryEn
        val fallback = if (languageCode == "sw") fallbackSw else fallbackEn
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        languageCode: String,
        dataSnapshot: String,
        userPrompt: String,
        history: List<AiChatTurn>,
        onChunk: (String) -> Unit
    ): String {
        val formattedHistory = history.takeLast(8).map { turn ->
            content(if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val groundedMessage = """
            === USER DATA SNAPSHOT (SOURCE OF TRUTH) ===
            $dataSnapshot
            === END SNAPSHOT ===

            User Request:
            $userPrompt
        """.trimIndent()

        return runWithFallback(languageCode) { model ->
            val chat = model.startChat(history = formattedHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(groundedMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
