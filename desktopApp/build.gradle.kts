import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.conveyor)
}

version = libs.versions.app.versionName.get()

compose.desktop {
    application {
        mainClass = "com.eeseka.nimbat.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.eeseka.nimbat"
            packageVersion = libs.versions.app.versionName.get()

            macOS {
                infoPlist {
                    extraKeysRawXml = """
                        <key>NSMicrophoneUsageDescription</key>
                        <string>Nimbat listens for sound too high to hear, so your devices can sense each other and your hand.</string>
                    """.trimIndent()
                }
            }
        }
    }
}

dependencies {
    implementation(projects.shared)
    implementation(projects.core)
    implementation(projects.feature.guard)

    implementation(libs.bundles.koin.common)

    implementation(compose.desktop.currentOs)
    implementation(libs.compose.components.resources)
    implementation(libs.kotlinx.coroutines.swing)
}