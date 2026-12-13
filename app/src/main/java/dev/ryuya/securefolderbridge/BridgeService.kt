package dev.ryuya.securefolderbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.IBinder
import android.service.quicksettings.TileService
import androidx.core.content.edit
import dev.ryuya.securefolderbridge.BridgePolicy.UnlockAction
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

class BridgeService : Service() {
    private val worker = Executors.newSingleThreadExecutor()
    @Volatile private var process: java.lang.Process? = null
    private val settings get() = getSharedPreferences("settings", MODE_PRIVATE)
    private var starting = false
    private lateinit var openApp: PendingIntent
    private var notification: Notification.Builder? = null
    @Volatile private var stopRequested = false
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (settings.getBoolean("keep_on_screen_off", true)) return
            // 起動時の待機中はまだ共有していないため、消灯しても解除を待ち続ける。
            if (automatic && currentState(this@BridgeService) == "WAITING") return
            disconnect()
        }
    }

    override fun onCreate() {
        super.onCreate()
        running = true
        registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            disconnect()
            return START_NOT_STICKY
        }
        if (starting) return START_NOT_STICKY
        starting = true
        val notifications = getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(NotificationChannel("bridge", getString(R.string.connection_title), NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 1, Intent(this, javaClass).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        openApp = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val builder = Notification.Builder(this, "bridge")
            .setSmallIcon(R.drawable.ic_bridge).setContentTitle(getString(R.string.app_name))
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentText(getString(R.string.connecting)).setContentIntent(openApp)
            .addAction(Notification.Action.Builder(null, getString(R.string.disconnect), stop).build())
        notification = builder
        startForeground(1, builder.build())
        automatic = intent?.action == AUTO_START
        val fromTile = intent?.getBooleanExtra(FROM_TILE, false) == true
        settings.edit { putString("work_state", "WAITING") }
        update("CONNECTING")
        val readonly = settings.getBoolean("readonly", false)
        worker.execute {
            try {
                if (stopRequested) return@execute
                val mode = if (readonly) "await-readonly" else "await-readwrite"
                val child = RootShell.start(this, mode)
                process = child
                if (stopRequested) disconnect()
                var prompted = false
                child.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        if (stopRequested) return@forEach
                        when {
                            line == "CONNECTED" -> update("CONNECTED")
                            line == "LOCKED" -> update("LOCKED")
                            line == "WAITING" && !prompted -> {
                                prompted = true
                                waitForUnlock(fromTile)
                            }
                            line in setOf("WORK_CONNECTED", "WORK_LOCKED", "WORK_MISSING") -> {
                                settings.edit { putString("work_state", line) }
                                sendBroadcast(Intent(ACTION_STATE).setPackage(packageName))
                            }
                            line.startsWith("ERROR:") -> update(line)
                        }
                    }
                }
                val result = child.waitFor()
                val state = settings.getString("state", "")
                if (!stopRequested && result != 0 && isActive(state)) {
                    update("ERROR: Root connection ended (exit $result). Check KernelSU permission.")
                }
            } catch (error: Throwable) {
                update("ERROR: ${error.message ?: error.javaClass.simpleName}")
            } finally {
                // 読み取り中に例外が起きた場合も制御パイプを閉じてマウントを解放する。
                runCatching { process?.outputStream?.close() }
                process = null
                val current = settings.getString("state", "")
                if (isActive(current)) update("OFF")
                refreshTile(this)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun waitForUnlock(fromTile: Boolean) {
        val launch = runCatching {
            packageManager.getLaunchIntentForPackage("com.samsung.knox.securefolder")
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull()
        val unlock = launch?.let {
            runCatching { PendingIntent.getActivity(this, 2, it, PendingIntent.FLAG_IMMUTABLE) }.getOrNull()
        }
        if (stopRequested) return
        val autoOpenUnlock = settings.getBoolean("auto_open_unlock", false)
        val action = BridgePolicy.unlockAction(autoOpenUnlock, automatic, fromTile)
        // 待機状態をタイルに通知する前に、必要な場合だけ起動先を渡す。
        if (action == UnlockAction.OPEN_FROM_TILE) tileUnlock.set(unlock)
        update("WAITING", unlock)
        if (action == UnlockAction.OPEN_FROM_APP && launch != null && !stopRequested) {
            runCatching { startActivity(launch) }
        }
    }

    private fun update(state: String, unlock: PendingIntent? = null) {
        if (state != "WAITING") tileUnlock.set(null)
        settings.edit { putString("state", state) }
        refreshTile(this)
        notification?.let { builder ->
            val message = when (state) {
                "WAITING" -> getString(R.string.unlock_notification)
                "CONNECTING" -> getString(R.string.connecting)
                else -> "/storage/emulated/0/SecureFolder"
            }
            builder.setContentIntent(unlock ?: openApp).setContentText(message)
            runCatching { getSystemService(NotificationManager::class.java).notify(1, builder.build()) }
        }
        sendBroadcast(Intent(ACTION_STATE).setPackage(packageName))
    }

    private fun disconnect() {
        stopRequested = true
        tileUnlock.set(null)
        val current = process
        if (current == null) {
            if (!starting) stopSelf()
            return
        }
        try {
            current.outputStream.write("STOP\n".toByteArray())
            current.outputStream.flush()
            current.outputStream.close()
        } catch (_: Exception) {
            runCatching { current.outputStream.close() }
        }
    }

    override fun onDestroy() {
        running = false
        automatic = false
        unregisterReceiver(screenOff)
        disconnect()
        worker.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        @Volatile private var running = false
        @Volatile private var automatic = false
        fun waitingAfterBoot(context: Context) = automatic && currentState(context) == "WAITING"

        private val tileUnlock = AtomicReference<PendingIntent?>()
        fun takeTileUnlock(): PendingIntent? = tileUnlock.getAndSet(null)

        fun isActive(state: String?) = state == "CONNECTED" || state == "CONNECTING" || state == "WAITING"

        fun currentState(context: Context): String {
            val saved = context.getSharedPreferences("settings", MODE_PRIVATE).getString("state", "OFF") ?: "OFF"
            return if (!running && isActive(saved)) "OFF" else saved
        }

        fun reportStartFailure(context: Context, error: Exception) {
            context.getSharedPreferences("settings", MODE_PRIVATE).edit {
                putString("state", "ERROR: ${error.message ?: error.javaClass.simpleName}")
            }
            context.sendBroadcast(Intent(ACTION_STATE).setPackage(context.packageName))
            refreshTile(context)
        }

        fun refreshTile(context: Context) {
            runCatching {
                TileService.requestListeningState(context, ComponentName(context, BridgeTileService::class.java))
            }
        }

        const val STOP = "STOP"
        const val QUICK_CONNECT = "QUICK_CONNECT"
        const val FROM_TILE = "from_tile"
        const val ACTION_STATE = "dev.ryuya.securefolderbridge.STATE"
        const val AUTO_START = "AUTO_START"
    }
}
