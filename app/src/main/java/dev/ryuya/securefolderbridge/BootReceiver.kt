package dev.ryuya.securefolderbridge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 本体の初回解除後に暗号化された設定を読み込む。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val settings = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        BridgeService.refreshTile(context)
        if (!settings.getBoolean("auto_boot", true)) return
        try {
            context.startForegroundService(
                Intent(context, BridgeService::class.java).setAction(BridgeService.AUTO_START),
            )
        } catch (error: Exception) {
            BridgeService.reportStartFailure(context, error)
        }
    }
}
