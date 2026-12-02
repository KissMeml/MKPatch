package top.mkpatch.manager

import android.content.Context
import android.os.Build
import top.mkpatch.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 捕获管理器进程的未处理异常，写一份可分享的崩溃报告。
 *
 * 只保留最近一次崩溃，避免占空间；真正的进程终止仍交给原来的 handler。
 */
object CrashCapture {

    private const val DIR = "crash"
    private const val FILE = "last-crash.txt"
    private const val MAX_CHARS = 256 * 1024

    data class Record(val text: String, val time: Long)

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { write(app, thread, throwable) }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    fun read(context: Context): Record? {
        val file = file(context)
        if (!file.isFile) return null
        return runCatching { Record(file.readText(), file.lastModified()) }.getOrNull()
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    fun file(context: Context): File = File(context.filesDir, "$DIR/$FILE")

    private fun write(context: Context, thread: Thread, throwable: Throwable) {
        val report = buildString {
            appendLine("MKPatch crash report")
            appendLine("time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
            appendLine("version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("sdk: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
            appendLine("device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("thread: ${thread.name}")
            appendLine()
            val writer = StringWriter()
            throwable.printStackTrace(PrintWriter(writer))
            append(writer.toString())
        }.take(MAX_CHARS)

        val dest = file(context)
        val dir = dest.parentFile ?: return
        if (!dir.isDirectory && !dir.mkdirs()) return
        val tmp = File(dir, "$FILE.tmp")
        tmp.writeText(report)
        if (!tmp.renameTo(dest)) {
            dest.writeText(report)
            tmp.delete()
        }
    }
}
