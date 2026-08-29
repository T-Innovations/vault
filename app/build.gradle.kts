import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // Reads app/google-services.json and emits the default_web_client_id string
    // resource + Firebase config used by Google Sign-In and Firestore.
    alias(libs.plugins.google.services)
}

// Release signing is configured from a gitignored keystore.properties at the
// repo root (storeFile / storePassword / keyAlias / keyPassword). If it's
// absent (CI / fresh clone), release builds are left unsigned rather than failing.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) FileInputStream(keystorePropertiesFile).use { load(it) }
}

android {
    namespace = "com.tinnovations.vault"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.tinnovations.vault"
        minSdk = 24                 // Android 7.0 — covers ~98% of active devices
        targetSdk = 36              // Android 16 — required by Play target-API policy (deadline 31 Aug 2026)
        versionCode = 4             // v1.2.1 — target-SDK 36 compliance release (vc3 = v1.2 already consumed on Play)
        versionName = "1.2.1"

        // English-only resources keep the APK lean until other languages are
        // explicitly translated.
        resourceConfigurations += listOf("en")
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "NONE"
            }
        }
        debug {
            isMinifyEnabled = false
            // No applicationIdSuffix: the debug build shares applicationId
            // com.tinnovations.vault so it matches the single Firebase app and
            // google-services.json client. (Re-add a suffix only if you also
            // register a com.tinnovations.vault.debug app in Firebase.)
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = false
    }
    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/DEPENDENCIES",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "/kotlin/**",
                "**/*.kotlin_metadata"
            )
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        disable += setOf("MissingTranslation")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.google.material)

    // ── Online play (v1.2) ──────────────────────────────────────────────────
    // Firebase Authentication (Google Sign-In) + Cloud Firestore back the
    // online duel modes, in-duel chat, and the global oz leaderboard. The
    // BoM keeps the individual library versions in lock-step.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.play.services.auth)
    implementation(libs.kotlinx.coroutines.play.services)

    // Unit tests for the pure-Kotlin game logic (JVM, no Android/Firebase).
    testImplementation(libs.junit)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
