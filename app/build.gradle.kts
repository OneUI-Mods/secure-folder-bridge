import java.util.Properties

plugins { id("com.android.application") }

val signingProperties =
    Properties().apply {
        providers.environmentVariable("SFB_SIGNING_PROPERTIES").orNull?.let {
            file(it).reader(Charsets.UTF_8).use { reader -> load(reader) }
        }
    }

android {
    namespace = "dev.ryuya.securefolderbridge"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"
    ndkVersion = "30.0.16248370"
    defaultConfig {
        applicationId = "dev.ryuya.securefolderbridge"
        minSdk = 36
        targetSdk = 37
        versionCode = 19
        versionName = "0.2.17"
        ndk { abiFilters += "arm64-v8a" }
    }
    androidResources {
        // 対応ロケール全12言語（en/de/es/fr/ja/ko/pt-rBR/zh-rCN/zh-rTW/ru/in/tr）を APK に収録する
        localeFilters +=
            listOf("en", "de", "es", "fr", "ja", "ko", "pt-rBR", "zh-rCN", "zh-rTW", "ru", "in", "tr")
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    signingConfigs {
        configureEach { enableV1Signing = false }
        if (!signingProperties.isEmpty)
            create("distribution") {
                storeFile = file(signingProperties.getProperty("storeFile"))
                storePassword = signingProperties.getProperty("storePassword")
                keyAlias = signingProperties.getProperty("keyAlias")
                keyPassword = signingProperties.getProperty("keyPassword")
            }
    }
    buildTypes {
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            vcsInfo { include = false }
            signingConfig = signingConfigs.findByName("distribution")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    packaging {
        jniLibs { useLegacyPackaging = true }
        resources {
            // 実行時に不要なメタファイルのみ除外（assets/ および META-INF/services/ は保持）
            excludes +=
                listOf(
                    "DebugProbesKt.bin",
                    "kotlin/**",
                    "META-INF/*.version",
                    "META-INF/androidx/**",
                    "META-INF/LICENSE*",
                    "META-INF/NOTICE*",
                    "META-INF/*.kotlin_module",
                    "META-INF/AL2.0",
                    "META-INF/LGPL2.1",
                )
        }
    }
    lint { abortOnError = true }
}

dependencies { implementation("com.google.android.material:material:1.14.0") }

val nativeOutput = layout.buildDirectory.dir("generated/nativeLibs")

android.sourceSets.getByName("main").jniLibs.directories.add(nativeOutput.get().asFile.absolutePath)

val buildNative =
    tasks.register<Exec>("buildNative") {
        inputs.file(rootProject.file("native/mount_bridge.c"))
        outputs.dir(nativeOutput)
        doFirst {
            val sdk = androidComponents.sdkComponents.sdkDirectory.get().asFile
            val output = nativeOutput.get().asFile.resolve("arm64-v8a")
            output.mkdirs()
            val host =
                if (System.getProperty("os.name").startsWith("Mac")) "darwin-x86_64"
                else "linux-x86_64"
            commandLine(
                sdk.resolve(
                    "ndk/30.0.16248370/toolchains/llvm/prebuilt/$host/bin/aarch64-linux-android31-clang",
                ),
                "-O2",
                "-Wall",
                "-Wextra",
                "-Werror",
                "-fstack-protector-strong",
                "-D_FORTIFY_SOURCE=2",
                "-Wl,-z,relro,-z,now",
                rootProject.file("native/mount_bridge.c"),
                "-o",
                output.resolve("libfolder_mount.so"),
            )
        }
    }

tasks.named("preBuild").configure { dependsOn(buildNative) }

dependencies { testImplementation("junit:junit:4.13.2") }
