package dev.ryuya.securefolderbridge

internal data class LicenseEntry(
    val id: String,
    val title: String,
    val license: String,
    val body: String,
    val version: String = "",
    val projectUrl: String? = null,
) {
    val isApp get() = id == "project"

    fun matches(query: String): Boolean =
        listOf(title, id, license, version).any { it.contains(query.trim(), ignoreCase = true) }
}

internal fun parseLicenses(app: String, read: (String) -> String): List<LicenseEntry> {
    val apache = read("APACHE-2.0.txt")
    return listOf(
        LicenseEntry(
            "project", app, "MIT", read("MIT.txt"),
            projectUrl = "https://github.com/OneUI-Mods/secure-folder-bridge",
        ),
        LicenseEntry(
            "com.google.android.material:material", "Material Components", "Apache-2.0", apache,
            projectUrl = "https://github.com/material-components/material-components-android",
        ),
        LicenseEntry(
            "androidx", "AndroidX", "Apache-2.0", apache,
            projectUrl = "https://android.googlesource.com/platform/frameworks/support/",
        ),
        LicenseEntry(
            "org.jetbrains.kotlin:kotlin-stdlib", "Kotlin", "Apache-2.0", apache,
            projectUrl = "https://github.com/JetBrains/kotlin",
        ),
    )
}
