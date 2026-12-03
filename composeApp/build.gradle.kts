import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.spotless)
}

kotlin {
    applyDefaultHierarchyTemplate()
    android {
        namespace = "com.inspiredandroid.braincup"
        // Compose 1.13 AARs require compile SDK 37.1. 37.2 is the current stable platform.
        compileSdk {
            version =
                release(
                    libs.versions.android.compileSdk
                        .get()
                        .toInt(),
                ) { minorApiLevel = 2 }
        }
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        androidResources {
            enable = true
        }
        // The Android target's lint covers commonMain and nonIosMain as well, which is where
        // nearly all the Compose code lives. CI gates on this, so leftover issues must fail the
        // build rather than scroll past in the log.
        lint {
            abortOnError = true
            lintConfig =
                rootProject.layout.projectDirectory
                    .file("lint.xml")
                    .asFile
        }
        withHostTest {}
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm("desktop")

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "composeApp"
        browser {
            val rootDirPath = rootProject.layout.projectDirectory.asFile.path
            val projectDirPath = layout.projectDirectory.asFile.path
            commonWebpackConfig {
                outputFileName = "composeApp.js"
                // composeApp.js is only the loader glue; the app itself lives in the .wasm files,
                // which carry their own source map. Mapping the glue added a 1.5 MB composeApp.js.map
                // to every Pages deploy that nothing ever fetches.
                sourceMaps = false
                devServer =
                    (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                        static(rootDirPath)
                        static(projectDirPath)
                    }
            }
        }
        binaries.executable()
    }

    sourceSets {
        val desktopMain = getByName("desktopMain")
        val nonIosMain = create("nonIosMain") { dependsOn(commonMain.get()) }
        androidMain.get().dependsOn(nonIosMain)
        desktopMain.dependsOn(nonIosMain)
        wasmJsMain.get().dependsOn(nonIosMain)

        androidMain.dependencies {
            implementation(libs.ktor.client.android)
            // Required for interactive device previews in the IDE.
            implementation(libs.compose.ui.tooling)
        }
        nonIosMain.dependencies {
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.navigationevent.compose)
            implementation(libs.compose.components.resources)
            // Full multiplatform @Preview (device frames, showSystemUi, multipreview).
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.collections.immutable)
            implementation(libs.multiplatform.settings)
            implementation(libs.multiplatform.settings.no.arg)
            // MapSettings for UserStorage.forPreview() (Compose previews + shared test helpers).
            implementation(libs.multiplatform.settings.test)
            implementation(libs.navigation.compose)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.cio)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.multiplatform.settings.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// Compose compiler metrics and reports, opt-in via -Pbraincup.composeReports.
// Unset destinations emit no compiler argument at all, so a normal build is untouched.
//
// Three things that are easy to get wrong, all observed rather than assumed:
//
// 1. The property alone does NOT make the compile task out of date - these options are not
//    tracked as task inputs - so the run needs --rerun-tasks or it reports UP-TO-DATE and
//    writes nothing.
// 2. The plugin appends a <target>/<compilation> subdirectory to metricsDestination but NOT to
//    reportsDestination, so a run covering two targets overwrites its own .txt reports.
//    Compile one target per invocation.
// 3. The Android task is compileAndroidMain, not compileKotlinAndroid: AGP's KMP library
//    plugin renames it.
//
//   ./gradlew :composeApp:compileAndroidMain             -Pbraincup.composeReports=on --rerun-tasks
//   ./gradlew :composeApp:compileKotlinIosSimulatorArm64 -Pbraincup.composeReports=on --rerun-tasks
//
// Use the -module.json as a regression guard: skippableComposables and memoizedLambdas should
// not fall, and knownUnstableArguments should not rise, relative to totalComposables.
composeCompiler {
    val reportsRequested = providers.gradleProperty("braincup.composeReports")
    metricsDestination.set(reportsRequested.flatMap { layout.buildDirectory.dir("compose-metrics") })
    reportsDestination.set(reportsRequested.flatMap { layout.buildDirectory.dir("compose-reports") })
}

compose.desktop {
    application {
        mainClass = "com.inspiredandroid.braincup.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "Braincup"
            packageVersion = libs.versions.appVersion.get()

            macOS {
                iconFile.set(project.file("icon.icns"))
            }
            windows {
                iconFile.set(project.file("icon.ico"))
            }
            linux {
                iconFile.set(project.file("icon.png"))
                modules("jdk.security.auth")
            }
        }
    }
}

spotless {
    kotlin {
        target("src/**/*.kt")
        ktlint("1.8.0").editorConfigOverride(
            mapOf(
                "ktlint_standard_no-wildcard-imports" to "disabled",
                "ktlint_standard_function-naming" to "disabled",
                "ktlint_standard_property-naming" to "disabled",
            ),
        )
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint("1.8.0")
    }
}

tasks.register("updateIosVersion") {
    description = "Updates iOS version in Config.xcconfig from libs.versions.toml"
    group = "build"

    val version = libs.versions.appVersion.get()
    val configFile =
        rootProject.layout.projectDirectory
            .file("iosApp/Configuration/Config.xcconfig")
            .asFile

    inputs.property("version", version)
    outputs.file(configFile)

    doLast {
        if (configFile.exists()) {
            val content = configFile.readText()
            val updatedContent =
                content.replace(
                    Regex("MARKETING_VERSION=.*"),
                    "MARKETING_VERSION=$version",
                )
            configFile.writeText(updatedContent)
            println("Updated iOS MARKETING_VERSION to $version")
        }
    }
}

tasks.matching { it.name.startsWith("compileKotlinIos") }.configureEach {
    dependsOn("updateIosVersion")
}

// The standalone com.android.lint plugin adds `lintJvm`, whose only extra reach is
// src/desktopMain/kotlin - the Android target's lint already covers everything shared. Only the
// handful of iOS and wasmJs actuals stay unlinted, and none of them build UI.
lint {
    abortOnError = true
    lintConfig =
        rootProject.layout.projectDirectory
            .file("lint.xml")
            .asFile
}

dependencies {
    lintChecks(libs.compose.lint.checks)
}
