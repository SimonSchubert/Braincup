plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlinx.serialization) apply false
    alias(libs.plugins.spotless) apply false
}

tasks.register<Exec>("checkLocalizations") {
    group = "verification"
    description =
        "Checks that composeResources keys exist for every locale and that UI translations match current English"
    commandLine(
        "python3",
        layout.projectDirectory.file("scripts/check_localizations.py").asFile.absolutePath,
    )
}

// A lesson's prose often repeats the numbers its step declares, and no rule can tell those apart
// from the facts it teaches ("angles on a straight line add to 180"), so they stay in the sentence.
// This says which sentences a step's arithmetic is tied to, before you change it.
tasks.register<Exec>("learnNumberCoupling") {
    group = "verification"
    description =
        "Lists Learn sentences that quote a number their own lesson step declares"
    commandLine(
        "python3",
        layout.projectDirectory.file("scripts/learn_number_coupling.py").asFile.absolutePath,
    )
}

// Translating the app is only half of shipping a language: the Play listing needs its own supply
// folder, copy and screenshots, and none of that is produced by adding values-<locale>/strings.xml.
tasks.register<Exec>("checkStoreListings") {
    group = "verification"
    description =
        "Checks that every supported locale has a complete Play Store listing under fastlane/metadata/android"
    commandLine(
        "python3",
        layout.projectDirectory.file("scripts/check_store_listings.py").asFile.absolutePath,
        "--quiet",
    )
}

// ktor-client-js asks npm for ws 8.20.1, which has security advisories fixed in 8.23.0.
// Dependabot can't bump it: kotlin-js-store/wasm/yarn.lock has no package.json beside it.
plugins.withType<org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnPlugin> {
    the<org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnRootExtension>().resolution("ws", "8.23.0")
}
