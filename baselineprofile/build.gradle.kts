plugins {
    alias(libs.plugins.android.test)
}

// Records the Baseline Profile and measures startup and frame timing on a real device:
//   ./gradlew :baselineprofile:connectedBenchmarkAndroidTest \
//     -Pandroid.testInstrumentationRunnerArguments.class=com.inspiredandroid.braincup.baselineprofile.BaselineProfileGenerator
// then copy the printed *-baseline-prof.txt to androidApp/src/main/baseline-prof.txt.
// Needs Android 13+ (unrooted) and the foss flavor of :androidApp's benchmark build type.
android {
    namespace = "com.inspiredandroid.braincup.baselineprofile"
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()
    // Compose 1.13 AARs require compile SDK 37.1. 37.2 is the current stable platform.
    compileSdkMinor = 2

    defaultConfig {
        // Macrobenchmark needs API 28; generating a profile without root needs 33.
        minSdk = 28
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        missingDimensionStrategy("distribution", "foss")
    }

    buildTypes {
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    targetProjectPath = ":androidApp"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.benchmark.macro.junit4)
}

androidComponents {
    beforeVariants(selector().all()) {
        it.enable = it.buildType == "benchmark"
    }
}
