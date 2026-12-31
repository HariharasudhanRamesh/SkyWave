package com.example.data

import com.example.model.StreamDiagnosticEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Bounded in-memory ring buffer tracking stream resolution probes, HTTP codes,
 * fallback hops, and playback outcomes for instant diagnostics inside Settings & error banners.
 */
object StreamDiagnosticsLog {
    private const val MAX_ENTRIES = 60

    @Volatile
    var disabled: Boolean = false

    private val _entries = MutableStateFlow<List<StreamDiagnosticEntry>>(emptyList())
    val entries: StateFlow<List<StreamDiagnosticEntry>> = _entries.asStateFlow()

    fun record(
        trackId: String,
        trackTitle: String,
        stage: String,
        source: String,
        httpCode: Int? = null,
        detail: String,
        isSuccess: Boolean
    ) {
        if (disabled) return
        val entry = StreamDiagnosticEntry(
            timestampMs = System.currentTimeMillis(),
            trackId = trackId,
            trackTitle = trackTitle,
            stage = stage,
            source = source,
            httpCode = httpCode,
            detail = detail,
            isSuccess = isSuccess
        )
        _entries.update { current ->
            (listOf(entry) + current).take(MAX_ENTRIES)
        }
    }

    fun clear() {
        _entries.value = emptyList()
    }

    fun exportReport(): String {
        val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        val rows = _entries.value
        if (rows.isEmpty()) return "SkyWave Diagnostics Report\nNo stream events recorded yet."
        return buildString {
            appendLine("SkyWave Stream Diagnostics Report")
            appendLine("Entries: ${rows.size}")
            appendLine("---------------------------------")
            rows.forEach { e ->
                val tag = if (e.isSuccess) "OK" else "ERR"
                val code = e.httpCode?.let { " [HTTP $it]" }.orEmpty()
                appendLine("[${fmt.format(Date(e.timestampMs))}] $tag ${e.stage} | ${e.source}$code | ${e.trackTitle.ifBlank { e.trackId }} -> ${e.detail}")
            }
        }
    }
}
