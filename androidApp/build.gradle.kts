plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.inspiredandroid.braincup.app"
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()
    // Compose 1.13 AARs require compile SDK 37.1. 37.2 is the current stable platform.
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.inspiredandroid.braincup"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionCode =
            libs.versions.android.versionCode
                .get()
                .toInt()
        versionName = libs.versions.appVersion.get()
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("playStore") {
            dimension = "distribution"
        }
        create("foss") {
            dimension = "distribution"
            isDefault = true
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        create("release") {
            val envKeystore = System.getenv("KEYSTORE_FILE")
            val keystoreFile =
                if (envKeystore != null) {
                    file(envKeystore)
                } else {
                    rootProject.layout.projectDirectory
                        .file("keystore.jks")
                        .asFile
                }
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val hasReleaseKeystore =
                System.getenv("KEYSTORE_FILE") != null ||
                    rootProject.layout.projectDirectory
                        .file("keystore.jks")
                        .asFile
                        .exists()
            signingConfig =
                if (hasReleaseKeystore) {
                    signingConfigs.getByName("release")
                } else {
                    signingConfigs.getByName("debug")
                }
        }
        // Release code and resources, debug-signed and unobfuscated, for :baselineprofile to start
        // and measure. The profile it records uses source names; R8 renames them for release.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            proguardFiles("benchmark-rules.pro")
        }
    }
    lint {
        abortOnError = true
        // :composeApp lints itself, so pulling its sources in here would report every finding twice.
        checkDependencies = false
        // Release builds skip lintVital; CI runs `lint` explicitly instead of paying for it twice.
        checkReleaseBuilds = false
        lintConfig = rootProject.layout.projectDirectory.file("lint.xml").asFile
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.compose.runtime)
    implementation(libs.kotlinx.coroutines.core)
    // Installs src/main/baseline-prof.txt on installs that do not come from Play (F-Droid, GitHub).
    implementation(libs.androidx.profileinstaller)
    "playStoreImplementation"(libs.play.review)
    "playStoreImplementation"(libs.play.games)
    lintChecks(libs.compose.lint.checks)
}
