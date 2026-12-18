package com.example.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class PingResult(
    val samplesMs: List<Int?>,
    val avgMs: Int,
    val minMs: Int,
    val maxMs: Int,
    val jitterMs: Int,
    val packetLossPct: Int,
    val targetHost: String,
    val reachable: Boolean,
    val errorMessage: String? = null,
)

object PingProbeEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(3500, TimeUnit.MILLISECONDS)
        .readTimeout(3500, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .build()

    private val targets = listOf(
        "https://www.google.com/generate_204" to "google.com",
        "https://1.1.1.1/cdn-cgi/trace" to "1.1.1.1",
    )

    suspend fun runProbe(
        sampleCount: Int = 5,
        onProgress: (List<Int?>) -> Unit = {},
    ): PingResult = withContext(Dispatchers.IO) {
        val (url, host) = targets.first()
        val samples = mutableListOf<Int?>()
        var lastError: String? = null

        repeat(sampleCount) { idx ->
            val requestUrl = if (idx == 0) url else targets[0].first
            val startNs = System.nanoTime()
            val sample = runCatching {
                val req = Request.Builder().url(requestUrl).head().build()
                client.newCall(req).execute().use { response ->
                    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                    if (response.code in 200..399) elapsedMs else null
                }
            }.getOrElse { err ->
                lastError = err.message ?: "Request failed"
                null
            }
            samples.add(sample)
            withContext(Dispatchers.Main) {
                onProgress(samples.toList())
            }
            if (idx < sampleCount - 1) delay(220)
        }

        val ok = samples.filterNotNull()
        if (ok.isEmpty()) {
            return@withContext PingResult(
                samplesMs = samples,
                avgMs = 0,
                minMs = 0,
                maxMs = 0,
                jitterMs = 0,
                packetLossPct = 100,
                targetHost = host,
                reachable = false,
                errorMessage = lastError ?: "Offline or host unreachable",
            )
        }

        val diffs = ok.zipWithNext { a, b -> abs(a - b) }
        val jitter = if (diffs.isEmpty()) 0 else diffs.average().toInt()
        val lossPct = (((sampleCount - ok.size).toFloat() / sampleCount.toFloat()) * 100f).toInt()

        PingResult(
            samplesMs = samples,
            avgMs = ok.average().toInt(),
            minMs = ok.minOrNull() ?: 0,
            maxMs = ok.maxOrNull() ?: 0,
            jitterMs = jitter,
            packetLossPct = lossPct,
            targetHost = host,
            reachable = true,
        )
    }
}
