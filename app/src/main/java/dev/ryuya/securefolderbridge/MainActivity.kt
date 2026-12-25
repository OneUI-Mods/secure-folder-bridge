package dev.ryuya.securefolderbridge

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.widget.CompoundButton
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dev.ryuya.securefolderbridge.databinding.ActivityMainBinding
import dev.ryuya.securefolderbridge.databinding.ViewDestinationBinding
import java.util.concurrent.Executors

internal fun Context.notificationsGranted() =
    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** 画面を閉じてもサービスが独立して接続を管理する。 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val worker = Executors.newSingleThreadExecutor()
    private val settings get() = getSharedPreferences("settings", MODE_PRIVATE)
    private var refreshing = false
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        renderNotificationGuide()
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = render()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (isMaterialYouEnabled(this)) DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        insertMaterialYouCard(binding.versionFooter)
        binding.root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, 0)
            binding.contentScroll.setPadding(0, 0, 0, bars.bottom)
            insets
        }
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.language -> startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.parse("package:$packageName")))
                R.id.licenses -> startActivity(Intent(this, LicensesActivity::class.java))
                R.id.about -> MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.about)
                    .setMessage(getString(R.string.about_body, BuildConfig.VERSION_NAME))
                    .setPositiveButton(R.string.close, null).show()
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
        binding.versionFooter.text = getString(R.string.version_footer, BuildConfig.VERSION_NAME)
        configureDestination(binding.mainDestination, 0, R.string.main_profile, R.drawable.ic_phone, R.string.copy_main_path)
        configureDestination(binding.workDestination, 10, R.string.work_profile, R.drawable.ic_work, R.string.copy_work_path)
        binding.connectionSwitch.isSaveEnabled = false
        binding.connectionSwitch.setOnCheckedChangeListener { _, enabled ->
            if (!refreshing) {
                when {
                    !enabled -> startService(Intent(this, BridgeService::class.java).setAction(BridgeService.STOP))
                    settings.getBoolean("confirm_connect", false) -> confirmConnection()
                    else -> startConnection()
                }
            }
        }
        fun bindOption(switch: CompoundButton, key: String) {
            switch.isSaveEnabled = false
            switch.setOnCheckedChangeListener { _, enabled ->
                if (!refreshing) {
                    settings.edit { putBoolean(key, enabled) }
                    render()
                }
            }
        }
        bindOption(binding.readOnlySwitch, "readonly")
        bindOption(binding.workProfileSwitch, "work_profile")
        bindOption(binding.quickConnectSwitch, "quick_connect")
        bindOption(binding.keepOnScreenOffSwitch, "keep_on_screen_off")
        bindOption(binding.confirmConnectSwitch, "confirm_connect")
        bindOption(binding.autoOpenUnlockSwitch, "auto_open_unlock")
        binding.checkAccess.setOnClickListener { checkAccess() }
        binding.allowNotifications.setOnClickListener { requestNotificationPermission(openSettings = true) }
        binding.autoBootSwitch.isSaveEnabled = false
        binding.autoBootSwitch.setOnCheckedChangeListener { _, enabled ->
            if (!refreshing) {
                settings.edit { putBoolean("auto_boot", enabled) }
                if (enabled) {
                    renderNotificationGuide()
                    requestNotificationPermission()
                } else if (BridgeService.waitingAfterBoot(this)) {
                    startService(Intent(this, BridgeService::class.java).setAction(BridgeService.STOP))
                }
            }
        }
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        // 更新前の画面状態が残っていても、復元中は操作として扱わない。
        refreshing = true
        super.onRestoreInstanceState(savedInstanceState)
        render()
    }

    private fun configureDestination(row: ViewDestinationBinding, user: Int, name: Int, icon: Int, description: Int) {
        val path = "/storage/emulated/$user/SecureFolder"
        row.profileName.setText(name)
        row.profileIcon.setImageResource(icon)
        row.folderPath.text = path
        row.copyPath.contentDescription = getString(description)
        row.copyPath.setOnClickListener {
            getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(getString(name), path))
        }
    }

    private fun render() {
        val state = BridgeService.currentState(this)
        val quick = settings.getBoolean("quick_connect", true)
        val keep = settings.getBoolean("keep_on_screen_off", true)
        val connected = state == "CONNECTED"
        val connecting = state == "CONNECTING"
        val waiting = state == "WAITING"
        val active = BridgeService.isActive(state)
        val readonly = settings.getBoolean("readonly", false)
        val work = settings.getBoolean("work_profile", true)
        val workState = if (connected && work) settings.getString("work_state", null) else null
        val workExists = when (workState) {
            "WORK_CONNECTED", "WORK_LOCKED" -> true
            "WORK_MISSING" -> false
            else -> runCatching {
                val workUser = UserHandle.getUserHandleForUid(10 * 100_000)
                getSystemService(UserManager::class.java).userProfiles.contains(workUser)
            }.getOrDefault(false)
        }
        val disconnectError = state.startsWith(BridgeProcess.DISCONNECT_ERROR)
        val error = disconnectError || state.startsWith("ERROR:")
        refreshing = true
        binding.connectionSwitch.isChecked = active
        binding.connectionSwitch.isEnabled = !connecting
        binding.readOnlySwitch.isChecked = readonly
        binding.workProfileSwitch.isChecked = work && workExists
        binding.autoBootSwitch.isChecked = settings.getBoolean("auto_boot", true)
        binding.quickConnectSwitch.isChecked = quick
        binding.keepOnScreenOffSwitch.isChecked = keep
        binding.confirmConnectSwitch.isChecked = settings.getBoolean("confirm_connect", false)
        binding.autoOpenUnlockSwitch.isChecked = settings.getBoolean("auto_open_unlock", false)
        binding.quickConnectSwitch.isEnabled = !active
        binding.keepOnScreenOffSwitch.isEnabled = !active
        binding.behaviorDescription.setText(when {
            quick && keep -> R.string.behavior_quick_keep
            quick -> R.string.behavior_quick
            keep -> R.string.behavior_keep
            else -> R.string.behavior_description
        })
        binding.readOnlySwitch.isEnabled = !active
        binding.workProfileSwitch.isEnabled = !active && workExists
        binding.workProfileDescription.setText(if (workExists) R.string.work_description else R.string.work_missing_summary)
        binding.workDestination.copyPath.isEnabled = workExists
        binding.workDestination.folderPath.text = if (workExists) "/storage/emulated/10/SecureFolder" else getString(R.string.work_missing_summary)
        binding.optionsLockedHint.visibility = if (active) View.VISIBLE else View.GONE
        binding.connectingProgress.visibility = if (connecting) View.VISIBLE else View.GONE
        binding.accessMode.setText(if (readonly) R.string.read_only else R.string.read_write)
        binding.accessMode.setChipIconResource(if (readonly) R.drawable.ic_lock else R.drawable.ic_edit)
        binding.connectionStatus.setText(when {
            connected -> R.string.connected
            connecting -> R.string.connecting
            waiting -> R.string.waiting_unlock
            disconnectError -> R.string.disconnect_error
            error -> R.string.connection_error
            else -> R.string.disconnected
        })
        binding.connectionSummary.setText(when {
            connected -> R.string.connected_summary
            connecting -> R.string.connecting_summary
            waiting -> R.string.waiting_unlock_summary
            disconnectError -> R.string.disconnect_error_summary
            error -> R.string.error_summary
            state == "LOCKED" -> R.string.locked_summary
            else -> R.string.disconnected_summary
        })
        binding.connectionCard.setCardBackgroundColor(MaterialColors.getColor(binding.root,
            if (connected) com.google.android.material.R.attr.colorSecondaryContainer
            else com.google.android.material.R.attr.colorSurfaceContainerHigh))
        binding.errorCard.visibility = if (error) View.VISIBLE else View.GONE
        binding.errorDetails.text = if (error) state.substringAfter(':').trim() else ""
        binding.mainDestination.profileStatus.setText(when {
            connected -> R.string.connected
            connecting -> R.string.connecting
            waiting -> R.string.waiting_unlock
            disconnectError -> R.string.disconnect_error
            else -> R.string.disconnected
        })
        binding.workDestination.profileStatus.setText(when {
            !workExists -> R.string.work_missing
            !work -> R.string.disabled
            disconnectError -> R.string.disconnect_error
            connecting -> R.string.connecting
            !connected -> R.string.disconnected
            workState == "WORK_CONNECTED" -> R.string.connected
            else -> R.string.work_paused
        })
        refreshing = false
    }

    private fun renderNotificationGuide() {
        val visibility = if (notificationsGranted()) View.GONE else View.VISIBLE
        if (binding.notificationGuide.visibility != visibility) {
            binding.notificationGuide.visibility = visibility
            BridgeService.refreshTile(this)
        }
    }

    private fun requestNotificationPermission(openSettings: Boolean = false) {
        if (notificationsGranted()) return
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (settings.getBoolean("notification_requested", false) && !shouldShowRequestPermissionRationale(permission)) {
            // 再要求できない場合は、案内のボタンを押したときだけ設定画面へ進む。
            if (openSettings) {
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            }
            return
        }
        settings.edit { putBoolean("notification_requested", true) }
        notificationPermission.launch(permission)
    }

    private fun startConnection() {
        try {
            startForegroundService(Intent(this, BridgeService::class.java).setAction(BridgeService.QUICK_CONNECT))
        } catch (error: Exception) {
            BridgeService.reportStartFailure(this, error)
            return
        }
        requestNotificationPermission()
    }

    private fun confirmConnection() {
        render() // 確認が済むまでは実際の接続状態を表示する。
        val access = getString(if (binding.workProfileSwitch.isChecked) R.string.confirm_both else R.string.confirm_main)
        val mode = getString(if (binding.readOnlySwitch.isChecked) R.string.confirm_read_only else R.string.confirm_read_write)
        MaterialAlertDialogBuilder(this).setTitle(R.string.confirm_title)
            .setMessage("$access\n\n$mode")
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.connect) { _, _ -> startConnection() }.show()
    }

    private fun checkAccess() {
        binding.checkAccess.isEnabled = false
        binding.checkAccess.setText(R.string.checking)
        worker.execute {
            val result = runCatching { RootShell.check(this) }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                binding.checkAccess.isEnabled = true
                binding.checkAccess.setText(R.string.check_access)
                val message = result.fold(
                    { response ->
                        getString(when (response.lineSequence().last()) {
                            "AVAILABLE" -> R.string.access_ready
                            "AVAILABLE_QUICK" -> R.string.access_ready_quick
                            else -> R.string.access_locked
                        })
                    },
                    { it.message ?: getString(R.string.error_summary) },
                )
                MaterialAlertDialogBuilder(this).setTitle(R.string.access_title)
                    .setMessage(message)
                    .setPositiveButton(R.string.close, null)
                    .show()
                    .findViewById<android.widget.TextView>(android.R.id.message)
                    ?.apply {
                        setTextIsSelectable(true)
                        setLineSpacing(4 * resources.displayMetrics.density, 1f)
                    }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(receiver, IntentFilter(BridgeService.ACTION_STATE), RECEIVER_NOT_EXPORTED)
        render()
    }

    override fun onResume() {
        super.onResume()
        renderNotificationGuide()
    }

    override fun onStop() {
        unregisterReceiver(receiver)
        super.onStop()
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
