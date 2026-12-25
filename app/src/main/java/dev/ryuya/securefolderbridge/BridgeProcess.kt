package dev.ryuya.securefolderbridge

import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** 起動と終了だけを監視し、接続中や解除待ちには期限を設けない。 */
internal class BridgeProcess(
    private val startupMillis: Long = 20_000,
    private val shutdownMillis: Long = 15_000,
) {
    private val firstResponse = CountDownLatch(1)
    private val ending = CountDownLatch(1)
    private val finished = CountDownLatch(1)
    private val process = CompletableFuture<Process>()
    @Volatile var stopRequested = false
        private set
    @Volatile private var errorLine: String? = null
    private var locked = false
    private var ready = false

    fun requestStop() {
        stopRequested = true
        beginShutdown()
    }

    private fun beginShutdown() {
        ending.countDown()
        firstResponse.countDown()
    }

    fun run(start: () -> Process, onUpdate: (String) -> Unit): String? {
        if (stopRequested) return null
        // 起動やパイプ読み取りが戻らない場合も、直列ワーカーを次の接続に返す。
        val reader = thread(name = "BridgeOutput", isDaemon = true) {
            try {
                val child = start()
                process.complete(child)
                child.inputStream.bufferedReader().useLines { lines ->
                    for (line in lines) {
                        when {
                            line.startsWith("ERROR:") -> {
                                if (errorLine == null || line.startsWith("ERROR: $DISCONNECT_ERROR")) {
                                    errorLine = line.removePrefix("ERROR:").trim()
                                }
                                beginShutdown()
                            }
                            line == "LOCKED" || line == "OFF" -> {
                                if (line == "LOCKED") locked = true
                                beginShutdown()
                            }
                            ending.count == 0L -> continue
                            line == "WAITING" || line == "CONNECTED" -> {
                                ready = true
                                firstResponse.countDown()
                                onUpdate(line)
                            }
                            line.startsWith("WORK_") -> onUpdate(line)
                        }
                    }
                }
            } catch (error: Throwable) {
                if (errorLine == null) errorLine = error.message ?: error.javaClass.simpleName
            } finally {
                beginShutdown()
                finished.countDown()
            }
        }
        var exited = false
        try {
            if (!firstResponse.await(startupMillis, TimeUnit.MILLISECONDS)) {
                return failure("Root process startup timed out")
            }
            ending.await()
            val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(shutdownMillis)
            // 停止が起動に先行した場合も一度だけ送信し、書き込み待ちをメインスレッドに持ち込まない。
            process.thenAcceptAsync { child ->
                try {
                    child.outputStream.use { if (stopRequested) it.write("STOP\n".toByteArray()) }
                } catch (_: java.io.IOException) {
                    // 相手が先に閉じたときも、出力と終了コードで成否を確認する。
                }
            }
            // 出力の終端とプロセス終了に同じ期限を使い、待ち時間の二重計上を防ぐ。
            fun remaining() = (deadline - System.nanoTime()).coerceAtLeast(0L)
            if (!finished.await(remaining(), TimeUnit.NANOSECONDS)) return shutdownTimeout()
            val child = process.getNow(null) ?: return failure(errorLine ?: "Root process failed to start")
            if (!child.waitFor(remaining(), TimeUnit.NANOSECONDS)) return shutdownTimeout()
            exited = true
            val exitCode = child.exitValue()
            errorLine?.let { return failure(if (exitCode == 0) it else "$it (exit $exitCode)") }
            if (exitCode != 0) return failure("Root process ended with exit $exitCode")
            if (!ready && !stopRequested && !locked) return failure("Root process ended before responding")
            return if (locked && !stopRequested) "LOCKED" else null
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
            return failure("Root process monitoring interrupted")
        } finally {
            if (!exited) {
                beginShutdown()
                // 起動自体が期限後に完了した場合にも、その子だけを終了する。
                process.thenAcceptAsync { child ->
                    child.destroyForcibly()
                    child.outputStream.close()
                    child.inputStream.close()
                }
                reader.interrupt()
            }
        }
    }

    private fun shutdownTimeout() =
        failure(listOfNotNull(errorLine, "Root process shutdown timed out").joinToString("\n"))

    private fun failure(message: String): String = when {
        message.startsWith(DISCONNECT_ERROR) -> message
        stopRequested -> "$DISCONNECT_ERROR $message"
        else -> "ERROR: $message"
    }

    companion object {
        const val DISCONNECT_ERROR = "DISCONNECT_ERROR:"
    }
}
