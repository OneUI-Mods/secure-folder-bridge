package dev.ryuya.securefolderbridge

import android.os.IBinder
import android.os.Process
import dev.ryuya.securefolderbridge.BridgePolicy.WorkState
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** 明示的に許可された root プロセスで、init のマウント名前空間内でのみ実行する。 */
object RootMain {
    private const val PRIVATE = "/data/local/tmp/dev.ryuya.securefolderbridge"
    private const val HELPER_TIMEOUT_MILLIS = 3_000L
    private const val STOP_TIMEOUT_MILLIS = 12_000L

    private fun remoteInterface(service: String, interfaceName: String): Any {
        val manager = Class.forName("android.os.ServiceManager")
        val binder = manager.getMethod("getService", String::class.java).invoke(null, service)
            as? IBinder ?: error("Missing system service: $service")
        return Class.forName("$interfaceName\$Stub")
            .getMethod("asInterface", IBinder::class.java).invoke(null, binder)
            ?: error("Missing interface: $interfaceName")
    }

    private class ProfileGate(private val options: BridgePolicy.Options) {
        private val trust = remoteInterface("trust", "android.app.trust.ITrustManager")
        private val users = remoteInterface("user", "android.os.IUserManager")
        private val power = remoteInterface("power", "android.os.IPowerManager")
        private val interactive = Class.forName("android.os.IPowerManager").getMethod("isInteractive")
        private val locked = Class.forName("android.app.trust.ITrustManager").methods.single {
            it.name == "isDeviceLocked" && it.parameterTypes.all { type -> type == Int::class.javaPrimitiveType }
        }
        private val unlocked = Class.forName("android.os.IUserManager")
            .getMethod("isUserUnlocked", Int::class.javaPrimitiveType)

        private fun isLocked(user: Int): Boolean {
            val arguments = when (locked.parameterCount) {
                1 -> arrayOf<Any>(user)
                2 -> arrayOf<Any>(user, 0)
                else -> error("Unsupported lock service")
            }
            return locked.invoke(trust, *arguments) as? Boolean ?: error("Unknown lock status")
        }

        private fun isUnlocked(user: Int) = unlocked.invoke(users, user) == true

        private fun profileAvailable(user: Int) = isUnlocked(user) && !isLocked(user)

        private val secureStorage = File("/data/media/150")
        private val workStorage = File("/data/media/10")

        fun isDeviceInteractive(): Boolean = interactive.invoke(power) == true

        fun classifyAccess(): BridgePolicy.Access {
            // 消灯中の接続を許可しない場合は、他のサービスやストレージへ問い合わせない。
            val deviceInteractive = options.keepOnScreenOff || isDeviceInteractive()
            if (!deviceInteractive) return BridgePolicy.Access.LOCKED
            val mainUnlocked = isUnlocked(0)
            val mainLocked = mainUnlocked && !options.keepOnScreenOff && isLocked(0)
            val canCheckProfile = mainUnlocked && !mainLocked
            val available = canCheckProfile && profileAvailable(150)
            // プロファイルが開いている間はストレージの列挙を省く。
            val decrypted = canCheckProfile && !available && options.quickConnect &&
                BridgePolicy.isStorageDecrypted(secureStorage)
            return BridgePolicy.classifyAccess(
                deviceInteractive, mainUnlocked, mainLocked, available, decrypted,
                options.quickConnect, options.keepOnScreenOff,
            )
        }

        fun canConnect() = classifyAccess() != BridgePolicy.Access.LOCKED

        fun workState(): WorkState = when {
            !workStorage.isDirectory -> WorkState.MISSING
            profileAvailable(10) || (options.quickConnect && BridgePolicy.isStorageDecrypted(workStorage)) ->
                WorkState.CONNECTED
            else -> WorkState.LOCKED
        }
    }

    private fun startHelper(helper: String, operation: String, user: Int): java.lang.Process {
        val launch = CompletableFuture.supplyAsync {
            ProcessBuilder(helper, operation, user.toString()).redirectErrorStream(true).start()
        }
        try {
            return launch.get(HELPER_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        } catch (failure: Exception) {
            // 解除待ちの後でも起動を無期限に待たず、遅れて起動した子の制御パイプも閉じる。
            launch.thenAcceptAsync(::abortHelper)
            if (failure is TimeoutException) error("Mount helper startup timed out")
            throw failure
        }
    }

    private fun abortHelper(child: java.lang.Process) {
        // 公開済みの場合は切断できるよう、強制終了より先に制御パイプを閉じる。
        try {
            child.outputStream.close()
        } catch (_: IOException) {
            // 既に終了している場合も、終了を確認する。
        }
        if (!child.waitFor(HELPER_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) child.destroyForcibly()
    }

    private fun native(helper: String, operation: String, user: Int = 0): String {
        val child = startHelper(helper, operation, user)
        val result = CommandOutput.collect(child, HELPER_TIMEOUT_MILLIS, 4096)
        val output = result.text.trim()
        check(result.code == 0) { output.ifBlank { "Mount operation failed" } }
        return output
    }

    private fun startKeeper(helper: String, readonly: Boolean, user: Int): java.lang.Process {
        val operation = if (readonly) "keep-mount-ro" else "keep-mount-rw"
        val child = startHelper(helper, operation, user)
        try {
            val first = CompletableFuture.supplyAsync {
                child.inputStream.bufferedReader().readLine()
            }.get(HELPER_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            check(first == "READ_ONLY" || first == "READ_WRITE") { first ?: "Mount helper stopped" }
            return child
        } catch (failure: Throwable) {
            abortHelper(child)
            if (failure is TimeoutException) error("Mount helper startup timed out")
            throw failure
        }
    }

    internal fun stopKeeper(child: java.lang.Process) {
        val result = CommandOutput.collect(child, HELPER_TIMEOUT_MILLIS, 4096)
        check(result.code == 0) {
            result.text.trim().removePrefix("ERROR:").trim().ifBlank {
                "Mount helper did not detach cleanly (exit ${result.code})"
            }
        }
    }

    private fun watchControlPipe(stopped: CountDownLatch, finished: CountDownLatch) {
        Thread({
            try {
                // 制御アプリが終了した場合もパイプの終端で停止を要求する。
                System.`in`.bufferedReader().readLine()
            } finally {
                stopped.countDown()
                // 応答しない Binder 呼び出しがあっても、サービス側の期限より先に子のパイプを閉じる。
                if (!finished.await(STOP_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
                    System.err.println("ERROR: ${BridgeProcess.DISCONNECT_ERROR} Controller shutdown timed out")
                    System.err.flush()
                    kotlin.system.exitProcess(1)
                }
            }
        }, "BridgeControl").apply {
            isDaemon = true
            start()
        }
    }

    /** マウントが変化しない休止中と未作成の間でも、状態が変わるたびに通知する。 */
    internal class WorkMonitor(
        private val attach: () -> Unit,
        private val detach: () -> Unit,
        private val report: (String) -> Unit,
    ) {
        private var current: WorkState? = null

        fun update(next: WorkState) {
            if (current == next) return
            if (current == WorkState.CONNECTED) detach()
            if (next == WorkState.CONNECTED) attach()
            current = next
            report("WORK_${next.name}")
        }
    }

    /** 切り離しが完了するまで、次の接続にロックを渡さない。 */
    internal fun <T> withExclusiveLock(lockFile: File, release: () -> Unit, block: () -> T): T {
        RandomAccessFile(lockFile, "rw").use { file ->
            val lock = file.channel.tryLock() ?: error("Another connection is active")
            lock.use {
                try {
                    return block()
                } finally {
                    release()
                }
            }
        }
    }

    internal fun <T> detachAllKeepers(
        keepers: MutableMap<Int, T>,
        stop: (T) -> Unit,
        onError: (Throwable) -> Unit,
    ): Boolean {
        if (keepers.isEmpty()) return false
        var failed = false
        for (child in keepers.values) {
            try {
                stop(child)
            } catch (error: Throwable) {
                failed = true
                onError(error)
            }
        }
        keepers.clear()
        return failed
    }

    @JvmStatic
    fun main(arguments: Array<String>) {
        var exitCode = 0
        val finished = CountDownLatch(1)
        try {
            check(Process.myUid() == 0) { "Root is required" }
            check(arguments.size in 2..4) { "Expected helper, operation, optional profile and options" }
            val workProfile = arguments.getOrNull(2) == "work"
            check(arguments.size == 2 || arguments[2] in setOf("work", "main")) { "Unknown profile mode" }
            val helper = arguments[0]
            check(File(helper).isFile && File(helper).canExecute()) { "Missing mount helper" }
            val options = BridgePolicy.decode(arguments.getOrNull(3))
            when (val operation = arguments[1]) {
                "check" -> {
                    println(ProfileGate(options).classifyAccess().name)
                    return
                }
                "status" -> {
                    println(native(helper, "status"))
                    return
                }
                "readonly", "readwrite", "await-readonly", "await-readwrite" -> {
                    val stopped = CountDownLatch(1)
                    watchControlPipe(stopped, finished)
                    val gate = ProfileGate(options)
                    val waitForUnlock = operation.startsWith("await-")
                    native(helper, "prepare")
                    val keepers = linkedMapOf<Int, java.lang.Process>()
                    withExclusiveLock(File("$PRIVATE/session.lock"), release = {
                        val hadKeepers = keepers.isNotEmpty()
                        val detachFailed = detachAllKeepers(keepers, ::stopKeeper) { error ->
                            System.err.println("ERROR: ${BridgeProcess.DISCONNECT_ERROR} ${error.message}")
                        }
                        if (detachFailed) exitCode = 1
                        if (hadKeepers && !detachFailed) println("OFF")
                        System.out.flush()
                    }) {
                        if (stopped.count == 0L) return@withExclusiveLock
                        if (!gate.canConnect()) {
                            check(waitForUnlock) { "Unlock the phone and Secure Folder first" }
                            println("WAITING")
                            System.out.flush()
                            val backoff = BridgePolicy.UnlockBackoff()
                            while (!stopped.await(backoff.nextSeconds(), TimeUnit.SECONDS)) {
                                if (gate.canConnect()) break
                            }
                        }
                        if (stopped.count == 0L) return@withExclusiveLock
                        val readonly = operation.endsWith("readonly")
                        keepers[0] = startKeeper(helper, readonly, 0)
                        if (stopped.count == 0L) return@withExclusiveLock
                        val work = if (!workProfile) null else WorkMonitor(
                            attach = { keepers[10] = startKeeper(helper, readonly, 10) },
                            detach = {
                                try {
                                    stopKeeper(checkNotNull(keepers.remove(10)))
                                } catch (failure: Exception) {
                                    error("${BridgeProcess.DISCONNECT_ERROR} ${failure.message}")
                                }
                            },
                            report = {
                                println(it)
                                System.out.flush()
                            },
                        )
                        work?.update(gate.workState())
                        println("CONNECTED")
                        System.out.flush()
                        while (stopped.count != 0L) {
                            // 消灯時に切断する場合は、接続判定でのみ画面状態を問い合わせる。
                            val pollMillis = BridgePolicy.connectedPollMillis(
                                options.keepOnScreenOff,
                                if (options.keepOnScreenOff) gate.isDeviceInteractive() else true,
                            )
                            if (stopped.await(pollMillis, TimeUnit.MILLISECONDS)) break
                            if (!gate.canConnect()) {
                                println("LOCKED")
                                break
                            }
                            check(keepers.values.all { it.isAlive }) { "A mount helper stopped unexpectedly" }
                            work?.update(gate.workState())
                        }
                    }
                }
                else -> error("Unknown operation")
            }
        } catch (error: Throwable) {
            System.err.println("ERROR: " + (error.cause?.message ?: error.message ?: error.javaClass.simpleName))
            exitCode = 1
        } finally {
            System.out.flush()
            System.err.flush()
            finished.countDown()
        }
        kotlin.system.exitProcess(exitCode)
    }
}
