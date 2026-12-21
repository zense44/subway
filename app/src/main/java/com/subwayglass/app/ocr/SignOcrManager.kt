package com.subwayglass.app.ocr

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface SignOcrOutcome {
    data class Success(
        val rawText: String,
        val lines: List<String>,
        val summary: SignSummary,
    ) : SignOcrOutcome

    data class Error(val message: String) : SignOcrOutcome
}

/**
 * 지하철 출구·환승 표지판 OCR.
 *
 * 번들된 한국어 ML Kit 인식기(`com.google.mlkit:text-recognition-korean:16.0.1`)를 쓴다.
 * 사진을 리사이즈하거나 압축하지 않는다 — [InputImage.fromFilePath] 로 원본 URI 를
 * 읽기 전용으로 열어 글자만 추출한다 (Bitmap.compress 미사용).
 */
class SignOcrManager(context: Context) {
    private val appContext: Context = context.applicationContext
    private var recognizerInstance: TextRecognizer? = null

    private fun recognizer(): TextRecognizer {
        val existing = recognizerInstance
        if (existing != null) return existing
        val created = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        recognizerInstance = created
        return created
    }

    suspend fun scanFromUri(uri: Uri): SignOcrOutcome {
        val image = try {
            withContext(Dispatchers.IO) { InputImage.fromFilePath(appContext, uri) }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (t: Throwable) {
            return SignOcrOutcome.Error("사진을 읽지 못했어요: ${t.message ?: t.javaClass.simpleName}")
        }
        return try {
            val recognized = recognizer().process(image).awaitResult()
            val fullText = recognized.text.trim()
            val lines = recognized.textBlocks
                .flatMap { block -> block.lines.map { line -> line.text.trim() } }
                .filter { it.isNotEmpty() }
            val combined = fullText.ifEmpty { lines.joinToString("\n") }
            if (combined.isEmpty()) {
                SignOcrOutcome.Error("사진에서 글자를 찾지 못했어요. 표지판을 크게 찍어 다시 시도해 주세요.")
            } else {
                SignOcrOutcome.Success(
                    rawText = combined,
                    lines = lines,
                    summary = SignSummaryExtractor.extract(combined),
                )
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (t: Throwable) {
            SignOcrOutcome.Error("표지판 인식 중 오류: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    fun close() {
        runCatching { recognizerInstance?.close() }
        recognizerInstance = null
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { value: T ->
            if (cont.isActive) cont.resume(value)
        }
        addOnFailureListener { error ->
            if (cont.isActive) cont.resumeWithException(error)
        }
    }
}
