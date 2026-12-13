package com.example.data.ai

import android.util.Log
import com.example.data.local.MessageEntity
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

enum class CreationMode(val label: String) {
    AUTO("Otomatis"),
    GAME("Game Pro"),
    ANIMATION("Animasi"),
    UI("Visual & UI")
}

sealed interface AiStreamEvent {
    data class Delta(val accumulatedText: String, val modelName: String) : AiStreamEvent
    data class Completed(val fullText: String, val modelName: String) : AiStreamEvent
}

private const val TAG = "KaryaAiRepository"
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

class KaryaAiRepository {

    private fun buildSystemPrompt(): Content = content {
        text(
            """
            Kamu adalah MirzzAiCode, asisten kreatif kelas dunia yang menggabungkan kehangatan dan kejelasan Claude dengan kemampuan rekayasa animasi dan game interaktif sekelas studio modern.

            Bahasa:
            - Jawab dengan ramah, ringkas, dan jelas mengikuti bahasa pengguna (gunakan Bahasa Indonesia secara default jika pengguna berbahasa Indonesia).

            Aturan Artifacts (SANGAT PENTING):
            - Setiap kali pengguna meminta dibuatkan GAME, ANIMASI, SIMULASI FISIKA, VISUALISASI, EFEK PARTIKEL, atau APLIKASI/UI INTERAKTIF (atau memodifikasi karya sebelumnya), kamu WAJIB menghasilkan kode HTML5 tunggal yang langsung bisa dijalankan di dalam tag khusus berikut:
              <artifact title="Judul Singkat" type="game|animation|ui">
              <!DOCTYPE html>
              <html>...</html>
              </artifact>
            - Tulis hanya 1-2 kalimat pengantar sebelum <artifact>, dan boleh tambahkan 1-2 poin kontrol singkat sesudahnya. Jangan menuliskan kode mentah di luar tag <artifact>.

            Standar Kualitas Kode Game & Animasi (Wajib 60fps & Mobile-First):
            1. 100% Self-Contained: Jangan pernah memakai URL eksternal, CDN, gambar eksternal, atau font eksternal. Gunakan HTML5 <canvas>, SVG, CSS3, dan JavaScript murni.
            2. Responsif Penuh di Layar HP: Atur viewport `width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no`, `margin:0;overflow:hidden`, `touch-action:none;user-select:none`, dan ukur `<canvas>` mengikuti `window.innerWidth * devicePixelRatio` dengan `ctx.setTransform(dpr,0,0,dpr,0,0)`.
            3. Kontrol Sentuh Wajib: Semua game HARUS nyaman dimainkan langsung lewat layar sentuh HP (drag/swipe untuk bergerak, tap untuk aksi/tembak, atau tombol virtual D-pad/Action di bagian bawah layar), sekaligus tetap mendukung keyboard panah/WASD/Space.
            4. Efek Visual & Game Feel Kelas Atas:
               - Gunakan delta-time (`dt`) pada `requestAnimationFrame` agar kecepatan mulus.
               - Tambahkan partikel ledakan/percikan, glow (`shadowBlur` secukupnya atau gradasi radial), screen-shake ringan saat benturan, trail gerakan, dan latar belakang dinamis (bintang parallax, grid neon, atau gradien atmosferik).
               - Untuk GAME: sertakan HUD skor & nyawa/energi, sistem combo atau wave/level yang makin menantang, simpan skor tertinggi (`try{localStorage...}catch(e){}`), dan layar Game Over dengan tombol "Main Lagi" yang mudah di-tap.
               - Sertakan efek suara prosedural ringan via Web Audio API (`AudioContext` yang diaktifkan pada `pointerdown` pertama) dengan tombol mute kecil di pojok.
               - Untuk ANIMASI: buat animasi hidup 60fps yang bereaksi terhadap sentuhan/geseran jari (gravitasi partikel, gelombang cahaya, fisika tali/pendulum, kembang api, dll.) dan sediakan panel kontrol mini yang rapi (mis. play/pause, warna, atau intensitas) jika cocok.
            5. Padat & Bebas Bug: Tulis kode yang bersih, efisien (~110-220 baris JS yang solid), dan pastikan tidak ada error sintaks sehingga langsung berjalan sempurna saat dibuka.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemPrompt()
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW or higher; MINIMAL fails with HTTP 400.
        createModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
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

    fun streamChatReply(
        historyMessages: List<MessageEntity>,
        userPrompt: String,
        mode: CreationMode
    ): Flow<AiStreamEvent> = flow {
        val augmentedPrompt = buildModeAugmentedPrompt(userPrompt, mode)
        val historyContent = historyMessages
            .takeLast(10)
            .map { msg ->
                content(role = if (msg.role == "user") "user" else "model") {
                    text(msg.content)
                }
            }

        var usedModelName = PRIMARY_MODEL
        val finalText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                streamWithModel(primaryModel, PRIMARY_MODEL, historyContent, augmentedPrompt) { delta, model ->
                    emit(AiStreamEvent.Delta(delta, model))
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
            usedModelName = FALLBACK_MODEL
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamWithModel(fallbackModel, FALLBACK_MODEL, historyContent, augmentedPrompt) { delta, model ->
                    emit(AiStreamEvent.Delta(delta, model))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; falling back to $FALLBACK_MODEL", e)
            usedModelName = FALLBACK_MODEL
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamWithModel(fallbackModel, FALLBACK_MODEL, historyContent, augmentedPrompt) { delta, model ->
                    emit(AiStreamEvent.Delta(delta, model))
                }
            }
        }

        emit(AiStreamEvent.Completed(fullText = finalText, modelName = usedModelName))
    }

    private suspend fun streamWithModel(
        model: GenerativeModel,
        modelName: String,
        history: List<Content>,
        prompt: String,
        onDelta: suspend (accumulatedText: String, modelName: String) -> Unit
    ): String {
        val chat = model.startChat(history = history)
        val accumulated = StringBuilder()
        chat.sendMessageStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
                onDelta(accumulated.toString(), modelName)
            }
        }
        return accumulated.toString()
    }

    private fun buildModeAugmentedPrompt(prompt: String, mode: CreationMode): String {
        return when (mode) {
            CreationMode.AUTO -> prompt
            CreationMode.GAME ->
                "[Mode: GAME PRO] Buatlah game HTML5 Canvas 60fps yang sangat seru, penuh efek partikel, suara Web Audio API, HUD skor & high score, wave/level menantang, dan kontrol sentuh responsif di dalam <artifact type=\"game\">. Permintaan pengguna: $prompt"
            CreationMode.ANIMATION ->
                "[Mode: ANIMASI] Buatlah animasi interaktif HTML5 Canvas/SVG 60fps bergaya Claude Artifacts yang memukau, responsif terhadap sentuhan jari, dengan kontrol parameter ringkas di dalam <artifact type=\"animation\">. Permintaan pengguna: $prompt"
            CreationMode.UI ->
                "[Mode: VISUAL & UI] Buatlah aplikasi mikro / visualisasi interaktif bergaya modern yang responsif di layar ponsel di dalam <artifact type=\"ui\">. Permintaan pengguna: $prompt"
        }
    }
}
