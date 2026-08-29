// Top-level build file. The actual configuration lives in app/build.gradle.kts.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // Online play (v1.2): processes google-services.json into BuildConfig /
    // string resources for Firebase. Applied in :app.
    alias(libs.plugins.google.services) apply false
}
