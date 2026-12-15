// SUNAA desktop (Windows first): a Compose Desktop window over the shared JVM parts
// (:api-spotify + :host-cdp). This module is new and standalone: no Android module
// depends on it, and it changes nothing in :app, so the Android build is unaffected.
//
//   ./gradlew :desktop:run                                   # run from source
//   ./gradlew :desktop:packageDistributionForCurrentOS       # Windows installer (.exe/.msi)
//   ./gradlew :desktop:createDistributable                   # portable app folder
//
// The Web Player page runs in a Chrome window the app starts itself (see ChromeLauncher);
// the signed-in session lives in a SUNAA-owned Chrome profile under %LOCALAPPDATA%\SUNAA.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(17)
}

// No `application` plugin here: Compose Desktop's application{} DSL below owns the
// `run` task and packaging, and a second run task would collide with it.
dependencies {
    implementation(project(":api"))
    implementation(project(":api-spotify"))
    implementation(project(":host-cdp"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.ui)
    implementation(compose.foundation)
    implementation(libs.coroutines.swing)
    implementation(libs.okhttp)
}

compose.desktop {
    application {
        mainClass = "com.iamyuvraj0.sunaa.desktop.MainKt"
        nativeDistributions {
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg,
            )
            packageName = "SUNAA"
            packageVersion = "3.0.0"
            description = "SUNAA music player (GPL-3.0, based on Myspoti)"
            vendor = "SUNAA"
            windows {
                dirChooser = true
                perUserInstall = true
                shortcut = true
            }
            linux {
                packageName = "sunaa"
                shortcut = true
            }
            macOS {
                bundleID = "com.iamyuvraj0.vela.desktop"
            }
        }
    }
}
