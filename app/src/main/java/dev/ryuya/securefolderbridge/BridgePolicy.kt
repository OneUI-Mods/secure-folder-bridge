package dev.ryuya.securefolderbridge

import java.io.File
import java.io.IOException
import java.nio.file.DirectoryIteratorException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path

/** 端末の状態取得と切り離した接続条件。 */
object BridgePolicy {
    const val ACTIVE_POLL_MILLIS = 750L
    const val KEEP_INTERACTIVE_POLL_MILLIS = 5_000L
    const val KEEP_SCREEN_OFF_POLL_MILLIS = 15_000L

    data class Options(val quickConnect: Boolean, val keepOnScreenOff: Boolean)

    enum class Access { AVAILABLE, AVAILABLE_QUICK, LOCKED }

    enum class UnlockAction { NOTIFICATION_ONLY, OPEN_FROM_APP, OPEN_FROM_TILE }

    enum class WorkState { CONNECTED, LOCKED, MISSING }

    /** 消灯時に切断する設定では、ロック検知の間隔を変えない。 */
    fun connectedPollMillis(keepOnScreenOff: Boolean, deviceInteractive: Boolean): Long = when {
        !keepOnScreenOff -> ACTIVE_POLL_MILLIS
        deviceInteractive -> KEEP_INTERACTIVE_POLL_MILLIS
        else -> KEEP_SCREEN_OFF_POLL_MILLIS
    }

    /** 待機を始めるたびに作り直し、長時間の待機でも上限を超えない。 */
    class UnlockBackoff {
        private var seconds = 1L

        fun nextSeconds(): Long {
            val delay = seconds
            seconds = if (delay == 1L) 2L else 5L
            return delay
        }
    }

    fun shouldHandleBoot(bootCount: Int, lastHandled: Int): Boolean =
        bootCount >= 0 && bootCount != lastHandled

    fun unlockAction(autoOpenUnlock: Boolean, automatic: Boolean, fromTile: Boolean): UnlockAction = when {
        !autoOpenUnlock || automatic -> UnlockAction.NOTIFICATION_ONLY
        fromTile -> UnlockAction.OPEN_FROM_TILE
        else -> UnlockAction.OPEN_FROM_APP
    }

    fun encode(options: Options): String =
        "quick=${if (options.quickConnect) 1 else 0},keep=${if (options.keepOnScreenOff) 1 else 0}"

    fun decode(value: String?): Options {
        // 第4引数を渡さない旧クライアントでは従来のロック制限を維持する。
        if (value == null) return Options(false, false)
        val fields = value.split(',')
        require(fields.size == 2 && fields.toSet().size == 2)
        fun flag(name: String): Boolean = when (fields.singleOrNull { it.startsWith("$name=") }) {
            "$name=1" -> true
            "$name=0" -> false
            else -> throw IllegalArgumentException("Invalid bridge option: $name")
        }
        return Options(flag("quick"), flag("keep"))
    }

    private val standardDirectories = setOf(
        "Android", "DCIM", "Download", "Documents", "Pictures", "Music", "Movies", "Alarms", "Notifications",
    )

    /** 先頭だけを調べ、空なら false、列挙できない場合は null を返す。 */
    internal fun hasDirectoryEntries(directory: Path): Boolean? {
        return try {
            if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) return null
            Files.newDirectoryStream(directory).use { it.iterator().hasNext() }
        } catch (_: IOException) {
            null
        } catch (_: DirectoryIteratorException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    /** ルートの全件列挙を避け、読み出せる標準フォルダが一つあれば空でも認める。 */
    fun isStorageDecrypted(directory: File): Boolean {
        val root = directory.toPath()
        if (hasDirectoryEntries(root) != true) return false
        return standardDirectories.any { hasDirectoryEntries(root.resolve(it)) != null }
    }

    fun classifyAccess(
        deviceInteractive: Boolean,
        mainUnlocked: Boolean,
        mainLocked: Boolean,
        secureProfileAvailable: Boolean,
        secureStorageDecrypted: Boolean,
        quickConnect: Boolean,
        keepOnScreenOff: Boolean,
    ): Access = when {
        !mainUnlocked -> Access.LOCKED
        !keepOnScreenOff && (!deviceInteractive || mainLocked) -> Access.LOCKED
        secureProfileAvailable -> Access.AVAILABLE
        quickConnect && secureStorageDecrypted -> Access.AVAILABLE_QUICK
        else -> Access.LOCKED
    }

    fun canConnect(
        deviceInteractive: Boolean,
        mainUnlocked: Boolean,
        mainLocked: Boolean,
        secureProfileAvailable: Boolean,
        secureStorageDecrypted: Boolean,
        quickConnect: Boolean,
        keepOnScreenOff: Boolean,
    ): Boolean = classifyAccess(
        deviceInteractive, mainUnlocked, mainLocked, secureProfileAvailable,
        secureStorageDecrypted, quickConnect, keepOnScreenOff,
    ) != Access.LOCKED

    // 現在の全設定で、接続維持の条件は接続開始の条件と一致する。
    fun canStayConnected(
        deviceInteractive: Boolean,
        mainUnlocked: Boolean,
        mainLocked: Boolean,
        secureProfileAvailable: Boolean,
        secureStorageDecrypted: Boolean,
        quickConnect: Boolean,
        keepOnScreenOff: Boolean,
    ): Boolean = canConnect(
        deviceInteractive, mainUnlocked, mainLocked, secureProfileAvailable,
        secureStorageDecrypted, quickConnect, keepOnScreenOff,
    )
}
