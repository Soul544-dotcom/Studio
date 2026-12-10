package com.zelagentic.studio.data

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

data class LogEntry(
    val timestamp: Long,
    val level: String,
    val tag: String,
    val method: String,
    val message: String,
    val exceptionType: String,
    val stackTrace: String
)

object ZelLogger {
    val entries = MutableStateFlow<List<LogEntry>>(emptyList())
    private const val MAX_ENTRIES = 400

    private fun add(level: String, tag: String, method: String, message: String, throwable: Throwable?) {
        val entry = LogEntry(
            timestamp = System.currentTimeMillis(),
            level = level,
            tag = tag,
            method = method,
            message = message,
            exceptionType = throwable?.javaClass?.name ?: "",
            stackTrace = throwable?.stackTraceToString() ?: ""
        )
        entries.update { current -> (current + entry).takeLast(MAX_ENTRIES) }
    }

    fun error(tag: String, method: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, "[$method] $message", throwable)
        add("ERROR", tag, method, message, throwable)
    }

    fun warn(tag: String, method: String, message: String) {
        Log.w(tag, "[$method] $message")
        add("WARN", tag, method, message, null)
    }

    fun info(tag: String, method: String, message: String) {
        Log.i(tag, "[$method] $message")
        add("INFO", tag, method, message, null)
    }

    fun clear() {
        entries.value = emptyList()
    }
}
