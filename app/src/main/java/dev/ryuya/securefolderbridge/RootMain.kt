package dev.ryuya.securefolderbridge

import android.os.IBinder
import android.os.Process
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** 明示的に許可された root プロセスで、init のマウント名前空間内でのみ実行する。 */
object RootMain {
    private const val PRIVATE = "/data/local/tmp/dev.ryuya.securefolderbridge"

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

        private inline fun <T> evaluate(
            decide: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> T,
        ): T {
            val deviceInteractive = options.keepOnScreenOff || interactive.invoke(power) == true
            val mainUnlocked = isUnlocked(0)
            val available = mainUnlocked && profileAvailable(150)
            // プロファイルが開いている間はストレージの列挙を省く。
            val decrypted = mainUnlocked && !available && options.quickConnect &&
                BridgePolicy.isStorageDecrypted(secureStorage)
            val mainLocked = !options.keepOnScreenOff && isLocked(0)
            return decide(
                deviceInteractive, mainUnlocked, mainLocked, available, decrypted,
                options.quickConnect, options.keepOnScreenOff,
            )
        }

        fun classifyAccess() = evaluate(BridgePolicy::classifyAccess)

        fun canConnect() = evaluate(BridgePolicy::canConnect)

        fun canStayConnected() = evaluate(BridgePolicy::canStayConnected)

        fun workExists(): Boolean = workStorage.isDirectory

        fun workAvailable(): Boolean = workExists() && (
            profileAvailable(10) || (options.quickConnect && BridgePolicy.isStorageDecrypted(workStorage))
        )
    }

    private fun native(helper: String, operation: String, user: Int = 0): String {
        val child = ProcessBuilder(helper, operation, user.toString()).redirectErrorStream(true).start()
        val output = child.inputStream.bufferedReader().readText().trim()
        check(child.waitFor() == 0) { output.ifBlank { "Mount operation failed" } }
        return output
    }

    private fun startKeeper(helper: String, readonly: Boolean, user: Int): java.lang.Process {
        val operation = if (readonly) "keep-mount-ro" else "keep-mount-rw"
        val child = ProcessBuilder(helper, operation, user.toString()).redirectErrorStream(true).start()
        try {
            val first = child.inputStream.bufferedReader().readLine()
            check(first == "READ_ONLY" || first == "READ_WRITE") { first ?: "Mount helper stopped" }
            return child
        } catch (error: Throwable) {
            child.outputStream.close()
            child.waitFor(5, TimeUnit.SECONDS)
            throw error
        }
    }

    private fun stopKeeper(child: java.lang.Process) {
        child.outputStream.close()
        check(child.waitFor(5, TimeUnit.SECONDS) && child.exitValue() == 0) {
            "Mount helper did not detach cleanly"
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
        try {
            check(Process.myUid() == 0) { "Root is required" }
            check(arguments.size in 2..4) { "Expected helper, operation, optional profile and options" }
            val workProfile = arguments.getOrNull(2) == "work"
            check(arguments.size == 2 || arguments[2] in setOf("work", "main")) { "Unknown profile mode" }
            val helper = arguments[0]
            check(File(helper).isFile && File(helper).canExecute()) { "Missing mount helper" }
            val gate = ProfileGate(BridgePolicy.decode(arguments.getOrNull(3)))
            when (val operation = arguments[1]) {
                "check" -> {
                    println(gate.classifyAccess().name)
                    return
                }
                "status" -> {
                    println(native(helper, "status"))
                    return
                }
                "readonly", "readwrite", "await-readonly", "await-readwrite" -> {
                    val waitForUnlock = operation.startsWith("await-")
                    native(helper, "status") // root 所有の制御ディレクトリを作成して検証する。
                    val keepers = linkedMapOf<Int, java.lang.Process>()
                    withExclusiveLock(File("$PRIVATE/session.lock"), release = {
                        val hadKeepers = keepers.isNotEmpty()
                        val detachFailed = detachAllKeepers(keepers, ::stopKeeper) { error ->
                            System.err.println("ERROR: Could not detach folder: ${error.message}")
                        }
                        if (detachFailed) exitCode = 1
                        if (hadKeepers) println("OFF")
                        System.out.flush()
                    }) {
                        val stopped = CountDownLatch(1)
                        val input = Thread({
                            try {
                                // 制御アプリの終了時にもこのパイプが閉じる。
                                System.`in`.bufferedReader().readLine()
                            } finally {
                                stopped.countDown()
                            }
                        }, "BridgeControl").apply { isDaemon = true }
                        input.start()
                        if (!gate.canConnect()) {
                            check(waitForUnlock) { "Unlock the phone and Secure Folder first" }
                            println("WAITING")
                            System.out.flush()
                            while (!stopped.await(1, TimeUnit.SECONDS)) {
                                if (gate.canConnect()) break
                            }
                        }
                        if (stopped.count == 0L) return@withExclusiveLock
                        val readonly = operation.endsWith("readonly")
                        keepers[0] = startKeeper(helper, readonly, 0)
                        if (workProfile && gate.workAvailable()) {
                            keepers[10] = startKeeper(helper, readonly, 10)
                            println("WORK_CONNECTED")
                        } else if (workProfile) {
                            println(if (gate.workExists()) "WORK_LOCKED" else "WORK_MISSING")
                        }
                        println("CONNECTED")
                        System.out.flush()
                        while (!stopped.await(750, TimeUnit.MILLISECONDS)) {
                            if (!gate.canStayConnected()) {
                                println("LOCKED")
                                break
                            }
                            check(keepers.values.all { it.isAlive }) { "A mount helper stopped unexpectedly" }
                            if (workProfile) {
                                val workAvailable = gate.workAvailable()
                                if (workAvailable && !keepers.containsKey(10)) {
                                    keepers[10] = startKeeper(helper, readonly, 10)
                                    println("WORK_CONNECTED")
                                    System.out.flush()
                                } else if (!workAvailable && keepers.containsKey(10)) {
                                    val workKeeper = keepers.remove(10)
                                    if (workKeeper != null) stopKeeper(workKeeper)
                                    println(if (gate.workExists()) "WORK_LOCKED" else "WORK_MISSING")
                                    System.out.flush()
                                }
                            }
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
        }
        kotlin.system.exitProcess(exitCode)
    }
}
