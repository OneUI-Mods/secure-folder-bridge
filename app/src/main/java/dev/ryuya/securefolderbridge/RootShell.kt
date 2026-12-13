package dev.ryuya.securefolderbridge

import android.content.Context
import java.io.File

object RootShell {
    private fun quote(value: String) = "'" + value.replace("'", "'\\''") + "'"

    fun start(context: Context, operation: String): java.lang.Process {
        require(
            operation in
                setOf(
                    "check",
                    "status",
                    "readonly",
                    "readwrite",
                    "await-readonly",
                    "await-readwrite",
                ),
        )
        val apk = context.applicationInfo.sourceDir
        val helper =
            File(context.applicationInfo.nativeLibraryDir, "libfolder_mount.so").absolutePath
        val settings = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val profile = if (settings.getBoolean("work_profile", true)) "work" else "main"
        val options = BridgePolicy.Options(
            settings.getBoolean("quick_connect", true),
            settings.getBoolean("keep_on_screen_off", true),
        )
        val command =
            "CLASSPATH=${quote(apk)} exec /system/bin/app_process /system/bin " +
                "dev.ryuya.securefolderbridge.RootMain ${quote(helper)} ${quote(operation)} " +
                "$profile ${quote(BridgePolicy.encode(options))}"
        return ProcessBuilder("su", "-M", "-c", command).redirectErrorStream(true).start()
    }

    fun check(context: Context): String {
        val child = start(context, "check")
        val result = CommandOutput.collect(child, 15_000, 16_384)
        val output = result.text.trim()
        check(result.code == 0) { output.ifBlank { "Root access was not granted" } }
        return output
    }
}
