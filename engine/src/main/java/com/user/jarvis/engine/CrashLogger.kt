package com.user.jarvis.engine

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {

    private var logFile: File? = null

    fun init(context: Context) {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "logs")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        logFile = File(dir, "jarvis_crash.log")
    }

    fun log(tag: String, throwable: Throwable? = null) {
        val target = logFile ?: return
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
            .format(Date())

        val entry = buildString {
            append("[$timestamp] $tag\n")
            if (throwable != null) {
                append(throwable.stackTraceToString())
                append("\n")
            }
            append("----------------------------------------\n")
        }

        try {
            target.appendText(entry)
        } catch (_: Exception) {
        }
    }
}
