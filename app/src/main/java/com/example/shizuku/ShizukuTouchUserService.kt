package com.example.shizuku

import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.concurrent.thread
import kotlin.system.exitProcess

/**
 * Shizuku UserService running in shell UID (2000) process — NO root required.
 *
 * Strictly READ-ONLY: only executes `getevent -pl` to locate the touchscreen node
 * and `getevent -l <device>` to passively stream raw multi-touch down events.
 * Never injects touches, never writes to game files, and never reads game memory.
 */
class ShizukuTouchUserService : ITouchEventService.Stub() {

    @Volatile
    private var isListening = false

    @Volatile
    private var activeProcess: Process? = null

    override fun detectTouchDevice(): String {
        return try {
            val proc = ProcessBuilder("getevent", "-pl")
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader().use { it.readText() }
            proc.waitFor()
            val info = TouchEventParser.parseTouchDevice(output)
            if (info != null) {
                "${info.devicePath}|${info.minX}|${info.maxX}|${info.minY}|${info.maxY}"
            } else {
                ""
            }
        } catch (t: Throwable) {
            "ERR|${t.message ?: "getevent failed"}"
        }
    }

    override fun startListening(
        devicePath: String,
        minX: Int,
        maxX: Int,
        minY: Int,
        maxY: Int,
        callback: ITouchEventCallback?
    ) {
        stopListening()
        if (devicePath.isBlank() || !devicePath.startsWith("/dev/input/")) {
            callback?.onError("Invalid touchscreen path: $devicePath")
            return
        }
        isListening = true
        val parser = TouchEventParser(minX, maxX, minY, maxY)

        thread(name = "ClawLabGetEvent", isDaemon = true) {
            try {
                val proc = ProcessBuilder("getevent", "-l", devicePath)
                    .redirectErrorStream(true)
                    .start()
                activeProcess = proc
                val reader = BufferedReader(InputStreamReader(proc.inputStream))
                while (isListening) {
                    val line = reader.readLine() ?: break
                    val taps = parser.feedLine(line)
                    if (taps.isNotEmpty()) {
                        val now = System.currentTimeMillis()
                        for (tap in taps) {
                            callback?.onTapDown(tap.normalizedX, tap.normalizedY, now)
                        }
                    }
                }
            } catch (t: Throwable) {
                if (isListening) {
                    runCatching { callback?.onError(t.message ?: "Stream stopped") }
                }
            } finally {
                isListening = false
                runCatching { activeProcess?.destroy() }
                activeProcess = null
            }
        }
    }

    override fun stopListening() {
        isListening = false
        runCatching { activeProcess?.destroy() }
        activeProcess = null
    }

    override fun destroy() {
        stopListening()
        exitProcess(0)
    }
}
