package dev.ryuya.securefolderbridge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** 本体の初回解除後に暗号化された設定を読み込む。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        BridgeService.refreshTile(context)
        val bootCount = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)
        val history = context.createDeviceProtectedStorageContext()
            .getSharedPreferences("boot_history", Context.MODE_PRIVATE)
        if (!BridgePolicy.shouldHandleBoot(bootCount, history.getInt("last_boot", -1))) return
        // 強制停止解除時の再配信に備え、設定がオフでも今回の起動を記録する。
        if (!history.edit().putInt("last_boot", bootCount).commit()) return
        val settings = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (!settings.getBoolean("auto_boot", true)) return
        // 通知の許可は次に画面を開いたときに案内し、ここから画面は起動しない。
        try {
            context.startForegroundService(
                Intent(context, BridgeService::class.java).setAction(BridgeService.AUTO_START),
            )
        } catch (error: Exception) {
            BridgeService.reportStartFailure(context, error)
        }
    }
}
