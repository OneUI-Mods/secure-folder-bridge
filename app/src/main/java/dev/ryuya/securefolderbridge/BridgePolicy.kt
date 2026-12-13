package dev.ryuya.securefolderbridge

import java.io.File
import java.nio.file.Files

/** 端末の状態取得と切り離した接続条件。 */
object BridgePolicy {
    data class Options(val quickConnect: Boolean, val keepOnScreenOff: Boolean)

    enum class Access { AVAILABLE, AVAILABLE_QUICK, LOCKED }

    enum class UnlockAction { NOTIFICATION_ONLY, OPEN_FROM_APP, OPEN_FROM_TILE }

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

    /** 暗号化された名前だけが見える場合や鍵が失われた場合は接続しない。 */
    fun isStorageDecrypted(directory: File): Boolean {
        return try {
            if (!directory.isDirectory || Files.isSymbolicLink(directory.toPath())) return false
            val names = directory.list() ?: return false
            standardDirectories.any { name ->
                if (name !in names) return@any false
                val child = File(directory, name)
                !Files.isSymbolicLink(child.toPath()) && child.isDirectory && child.list() != null
            }
        } catch (_: SecurityException) {
            false
        }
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
