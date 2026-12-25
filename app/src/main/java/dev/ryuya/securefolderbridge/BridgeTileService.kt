package dev.ryuya.securefolderbridge

import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class BridgeTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val state = BridgeService.currentState(this)
        val tile = qsTile ?: return
        // システムが単色に着色しても矢印が残るよう、背景を透過した図柄を使う。
        tile.icon = Icon.createWithResource(this, R.drawable.ic_bridge_tile)
        tile.state = if (BridgeService.isActive(state)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = getString(when {
            state.startsWith(BridgeProcess.DISCONNECT_ERROR) -> R.string.disconnect_error
            state == "CONNECTED" -> R.string.connected
            state == "CONNECTING" -> R.string.connecting
            state == "WAITING" && !notificationsGranted() -> R.string.tile_waiting_no_notifications
            state == "WAITING" -> R.string.tile_waiting
            else -> R.string.disconnected
        })
        // タイルからの操作で実際に解除が必要になったときだけパネルを閉じる。
        if (state == "WAITING") {
            BridgeService.takeTileUnlock()?.let { unlock ->
                try {
                    startActivityAndCollapse(unlock)
                } catch (_: RuntimeException) {
                    // 解除画面を開けなくてもタイルの待機表示は更新する。
                }
            }
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val service = Intent(this, BridgeService::class.java)
        if (BridgeService.isActive(BridgeService.currentState(this))) {
            startService(service.setAction(BridgeService.STOP))
        } else {
            try {
                startForegroundService(service.setAction(BridgeService.QUICK_CONNECT).putExtra(BridgeService.FROM_TILE, true))
            } catch (error: Exception) {
                BridgeService.reportStartFailure(this, error)
            }
        }
    }
}
