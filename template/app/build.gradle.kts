import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Written by the build server for every app (applicationId, version, and which SDKs to compile in).
val w2a = Properties().apply {
    val f = file("webtoapp.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun flag(name: String) = w2a.getProperty(name, "false").trim().equals("true", ignoreCase = true)

val withAds = flag("ads")
val hasGoogleServices = file("google-services.json").exists()
val withPush = flag("push") && hasGoogleServices
val withAnalytics = flag("analytics") && hasGoogleServices
val withCrashlytics = flag("crashlytics") && hasGoogleServices
val withFirebase = withPush || withAnalytics || withCrashlytics

if (withFirebase) apply(plugin = "com.google.gms.google-services")
if (withCrashlytics) apply(plugin = "com.google.firebase.crashlytics")

android {
    namespace = "app.webtoapp.template"
    compileSdk = 35

    defaultConfig {
        applicationId = w2a.getProperty("applicationId", "app.webtoapp.template")
        minSdk = 24
        targetSdk = 35
        versionCode = w2a.getProperty("versionCode", "1").toInt()
        versionName = w2a.getProperty("versionName", "1.0.0")
    }

    // Same class names in both variants of each pair, so main code never needs reflection.
    sourceSets["main"].java.srcDirs(if (withAds) "src/ads/java" else "src/noads/java")
    sourceSets["main"].java.srcDirs(if (withPush) "src/push/java" else "src/nopush/java")
    if (withAds) sourceSets["main"].res.srcDirs("src/ads/res")

    signingConfigs {
        create("release") {
            // Supplied through env vars by the build server, never written to disk in the project.
            val store = System.getenv("W2A_STORE_FILE")
            if (!store.isNullOrBlank()) {
                storeFile = file(store)
                storePassword = System.getenv("W2A_STORE_PASSWORD")
                keyAlias = System.getenv("W2A_KEY_ALIAS")
                keyPassword = System.getenv("W2A_KEY_PASSWORD")
                storeType = "pkcs12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val release = signingConfigs.getByName("release")
            if (release.storeFile != null) signingConfig = release
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { buildConfig = false }
    lint { checkReleaseBuilds = false; abortOnError = false }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.drawerlayout:drawerlayout:1.2.0")
    implementation("androidx.webkit:webkit:1.12.1")

    if (withAds) {
        implementation("com.google.android.gms:play-services-ads:23.6.0")
        implementation("com.google.android.ump:user-messaging-platform:3.1.0")
    }
    if (withFirebase) {
        implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
        if (withPush) implementation("com.google.firebase:firebase-messaging")
        if (withAnalytics) implementation("com.google.firebase:firebase-analytics")
        if (withCrashlytics) implementation("com.google.firebase:firebase-crashlytics")
    }
}
