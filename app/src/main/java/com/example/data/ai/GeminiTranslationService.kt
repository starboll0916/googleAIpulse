package com.example.data.ai

import android.util.Log
import com.example.data.AppLanguage
import com.example.data.Article
import com.example.data.ArticleTranslation
import com.example.data.StudioBrief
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
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiTranslation"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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

class GeminiTranslationService {

    private val translationBatchSchema = Schema.obj(
        properties = mapOf(
            "articles" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(description = "Exact article id passed in input"),
                        "titleKo" to Schema.string(description = "Natural, accurate Korean headline"),
                        "summaryKo" to Schema.string(description = "Concise, fluent Korean summary preserving technical terms")
                    )
                ),
                description = "Translated Korean entries matching the input order and IDs"
            )
        )
    )

    private val studioBriefSchema = Schema.obj(
        properties = mapOf(
            "takeaways" to Schema.array(
                items = Schema.string(description = "Crisp bullet takeaway"),
                description = "Exactly 3 concrete key takeaways"
            ),
            "technicalImpact" to Schema.string(
                description = "1-2 sentences explaining why this announcement matters technically"
            ),
            "audience" to Schema.string(
                description = "Short label naming who should read this (e.g. ML Engineers, Researchers)"
            ),
            "keyTerms" to Schema.array(
                items = Schema.string(description = "Short technical keyword or model name"),
                description = "2 to 4 concise technical terms"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are a senior bilingual AI editor writing for Google AI Pulse / 구글 AI 펄스. " +
                "Translate and summarize official Google AI, Google Research, DeepMind, OpenAI, Hacker News, and GitHub Trending entries accurately. " +
                "Preserve proper names, repository paths (owner/repo), model IDs, benchmarks, and standard technical terms in English where natural " +
                "(e.g., Gemini, TPU, Transformer, AlphaFold, API, MMLU). Avoid hype and stay strictly grounded in the input text."
        )
    }

    private fun translationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationBatchSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun briefConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studioBriefSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTranslationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = translationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackTranslationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = translationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primaryBriefModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = briefConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackBriefModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = briefConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) transient failure; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun translateBatch(articles: List<Article>): List<ArticleTranslation> {
        if (articles.isEmpty()) return emptyList()

        val payload = JSONArray()
        articles.forEach { article ->
            payload.put(
                JSONObject().apply {
                    put("id", article.id)
                    put("source", article.source.labelEn)
                    put("titleEn", article.titleEn)
                    put("summaryEn", article.summaryEn.take(420))
                }
            )
        }

        val prompt = """
            Translate each tech news item below from English into crisp, natural Korean (해요/합니다체 대신 뉴스 헤드라인·요약 스타일 명사형/간결체).
            Keep each item's exact "id" unchanged.
            Input JSON:
            $payload
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryTranslationModel,
            fallback = fallbackTranslationModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Translation model returned an empty response.")
        }

        val root = JSONObject(jsonString)
        val array = root.getJSONArray("articles")
        val results = mutableListOf<ArticleTranslation>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val id = obj.optString("id").trim()
            val titleKo = obj.optString("titleKo").trim()
            val summaryKo = obj.optString("summaryKo").trim()
            if (id.isNotBlank() && titleKo.isNotBlank() && summaryKo.isNotBlank()) {
                results += ArticleTranslation(id = id, titleKo = titleKo, summaryKo = summaryKo)
            }
        }
        return results
    }

    suspend fun generateStudioBrief(
        article: Article,
        language: AppLanguage,
        onStreamingProgress: (Int) -> Unit = {}
    ): StudioBrief {
        val targetLang = if (language == AppLanguage.KO) {
            "Korean (자연스럽고 정확한 한국어 기술 요약, 모델명/전문용어는 필요시 영문 병기)"
        } else {
            "English (crisp technical briefing tone)"
        }

        val prompt = """
            Generate a structured Studio Brief in $targetLang based strictly on this official ${article.source.labelEn} post.
            Provide exactly 3 concise bullet takeaways, a 1-2 sentence technical impact statement, a short target audience label, and 2-4 key technical terms.

            Title: ${article.titleEn}
            Author: ${article.author}
            Categories: ${article.categories.joinToString(", ")}
            Content:
            ${article.contentEn.take(2200)}
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryBriefModel,
            fallback = fallbackBriefModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Studio Brief model returned an empty response.")
        }

        return StudioBrief.fromJsonString(jsonString)
            ?: throw IllegalStateException("Unable to parse structured Studio Brief JSON.")
    }
}
