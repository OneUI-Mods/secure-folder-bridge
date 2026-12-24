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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.service.quicksettings.TileService
import androidx.core.content.edit
import dev.ryuya.securefolderbridge.BridgePolicy.UnlockAction
import dev.ryuya.securefolderbridge.BridgeSessionTracker.FinishDecision
import dev.ryuya.securefolderbridge.BridgeSessionTracker.Session
import dev.ryuya.securefolderbridge.BridgeSessionTracker.StartDecision
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

class BridgeService : Service() {
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessions = BridgeSessionTracker()
    private val settings get() = getSharedPreferences("settings", MODE_PRIVATE)
    private var destroyed = false
    private var notificationState = "CONNECTING"
    private var notificationUnlock: PendingIntent? = null

    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (settings.getBoolean("keep_on_screen_off", true)) return
            // 起動時の待機中はまだ共有していないため、消灯しても解除を待ち続ける。
            if (automatic && currentState(this@BridgeService) == "WAITING") return
            tileUnlock.set(null)
            sessions.requestDisconnect()?.let { signalStop(it) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        running = true
        registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            if (!sessions.hasActiveSession()) stopSelfResult(startId)
            return START_NOT_STICKY
        }

        val isStop = intent.action == STOP
        if (!isStop) ensureNotificationChannel()
        when (val decision = sessions.onStartCommand(startId, isStop, automatic = intent.action == AUTO_START)) {
            is StartDecision.StopIdle -> {
                tileUnlock.set(null)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelfResult(decision.startId)
            }
            is StartDecision.StopActive -> {
                tileUnlock.set(null)
                signalStop(decision.session)
            }
            StartDecision.AlreadyRunning -> {
                // 開始要求が重複しても、現在の通知でフォアグラウンド化を行う。
                startForeground(NOTIFICATION_ID, buildNotification(notificationState, notificationUnlock))
            }
            is StartDecision.StartNew -> {
                val session = decision.session
                automatic = session.automatic
                notificationState = "CONNECTING"
                notificationUnlock = null
                tileUnlock.set(null)
                startForeground(NOTIFICATION_ID, buildNotification("CONNECTING", null))
                settings.edit {
                    putString("work_state", "WAITING")
                    putString("state", "CONNECTING")
                }
                refreshTileAndBroadcastState()
                val fromTile = intent.getBooleanExtra(FROM_TILE, false)
                val readonly = settings.getBoolean("readonly", false)
                worker.execute { runSession(session, fromTile, readonly) }
            }
        }
        return START_NOT_STICKY
    }

    private fun ensureNotificationChannel() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.connection_title), NotificationManager.IMPORTANCE_LOW),
        )
    }

    private fun buildNotification(state: String, unlock: PendingIntent? = null): Notification {
        val stop = PendingIntent.getService(
            this, 1, Intent(this, javaClass).setAction(STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val message = when (state) {
            "WAITING" -> getString(R.string.unlock_notification)
            "CONNECTING" -> getString(R.string.connecting)
            else -> "/storage/emulated/0/SecureFolder"
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bridge)
            .setContentTitle(getString(R.string.app_name))
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentText(message)
            .setContentIntent(unlock ?: openApp)
            .addAction(Notification.Action.Builder(null, getString(R.string.disconnect), stop).build())
            .build()
    }

    private fun runSession(session: Session, fromTile: Boolean, readonly: Boolean) {
        var terminalState: String? = null
        try {
            if (session.stopRequested) return
            val mode = if (readonly) "await-readonly" else "await-readwrite"
            val child = RootShell.start(this, mode)
            session.process = child
            if (session.stopRequested) signalStop(session)
            try {
                terminalState = readSessionOutput(session, child, fromTile)
            } finally {
                // 読み取りに失敗しても制御パイプを閉じ、次の接続を始める前に子プロセスの終了を待つ。
                runCatching { child.outputStream.close() }
                val result = child.waitFor()
                if (result != 0 && terminalState == null) {
                    terminalState = "ERROR: Root connection ended (exit $result). Check KernelSU permission."
                }
            }
        } catch (error: Throwable) {
            terminalState = "ERROR: ${error.message ?: error.javaClass.simpleName}"
        } finally {
            session.process = null
            mainHandler.post {
                val finalState = if (session.stopRequested) null else terminalState
                finishSessionOnMain(session, finalState)
            }
        }
    }

    private fun readSessionOutput(session: Session, child: java.lang.Process, fromTile: Boolean): String? {
        var terminalState: String? = null
        var prompted = false
        child.inputStream.bufferedReader().useLines { lines ->
            for (line in lines) {
                if (session.stopRequested) continue
                when (line) {
                    "CONNECTED" -> postIfActive(session) { updateOnMain("CONNECTED") }
                    "WAITING" -> if (!prompted) {
                        prompted = true
                        waitForUnlock(session, fromTile)
                    }
                    "WORK_CONNECTED", "WORK_LOCKED", "WORK_MISSING" -> postIfActive(session) {
                        settings.edit { putString("work_state", line) }
                        sendBroadcast(Intent(ACTION_STATE).setPackage(packageName))
                    }
                    "LOCKED" -> terminalState = line
                    else -> if (line.startsWith("ERROR:")) terminalState = line
                }
            }
        }
        return terminalState
    }

    private fun postIfActive(session: Session, update: () -> Unit) {
        mainHandler.post {
            if (destroyed || !sessions.isActiveSession(session) || session.stopRequested) return@post
            update()
        }
    }

    private fun waitForUnlock(session: Session, fromTile: Boolean) {
        val launch = runCatching {
            packageManager.getLaunchIntentForPackage("com.samsung.knox.securefolder")
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull()
        val unlock = launch?.let {
            runCatching { PendingIntent.getActivity(this, 2, it, PendingIntent.FLAG_IMMUTABLE) }.getOrNull()
        }
        postIfActive(session) {
            val autoOpenUnlock = settings.getBoolean("auto_open_unlock", false)
            val action = BridgePolicy.unlockAction(autoOpenUnlock, session.automatic, fromTile)
            // 待機状態をタイルに通知する前に、必要な場合だけ起動先を渡す。
            if (action == UnlockAction.OPEN_FROM_TILE) tileUnlock.set(unlock)
            updateOnMain("WAITING", unlock)
            if (action == UnlockAction.OPEN_FROM_APP && launch != null) {
                runCatching { startActivity(launch) }
            }
        }
    }

    private fun updateOnMain(state: String, unlock: PendingIntent? = null) {
        notificationState = state
        notificationUnlock = unlock
        if (state != "WAITING") tileUnlock.set(null)
        settings.edit { putString("state", state) }
        runCatching {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(state, unlock))
        }
        refreshTileAndBroadcastState()
    }

    private fun finishSessionOnMain(session: Session, terminalState: String?) {
        if (destroyed) return
        val decision = sessions.onSessionFinished(session) as? FinishDecision.StopService ?: return
        automatic = false
        tileUnlock.set(null)
        notificationUnlock = null
        if (terminalState != null || isActive(settings.getString("state", ""))) {
            settings.edit { putString("state", terminalState ?: "OFF") }
        }
        // 終了通知を受けた画面やタイルがすぐに再接続できるように、先に停止処理を済ませる。
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelfResult(decision.startId)
        refreshTileAndBroadcastState()
    }

    private fun refreshTileAndBroadcastState() {
        refreshTile(this)
        sendBroadcast(Intent(ACTION_STATE).setPackage(packageName))
    }

    private fun signalStop(session: Session) {
        session.stopRequested = true
        val current = session.process ?: return
        try {
            current.outputStream.write("STOP\n".toByteArray())
            current.outputStream.flush()
            current.outputStream.close()
        } catch (_: Exception) {
            runCatching { current.outputStream.close() }
        }
    }

    override fun onDestroy() {
        destroyed = true
        running = false
        automatic = false
        tileUnlock.set(null)
        unregisterReceiver(screenOff)
        sessions.requestDisconnect()?.let { signalStop(it) }
        worker.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "bridge"
        private const val NOTIFICATION_ID = 1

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
