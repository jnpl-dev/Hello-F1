import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.f1widget"
    buildFeatures { compose = true }
    compileSdk = 36

    val keys = rootProject.file("keystore.properties")
    if (keys.exists()) {
        val props = Properties().apply { keys.inputStream().use(::load) }
        signingConfigs.create("publicRelease") {
            storeFile = file(props.getProperty("storeFile"))
            storePassword = props.getProperty("storePassword")
            keyAlias = props.getProperty("keyAlias")
            keyPassword = props.getProperty("keyPassword")
        }
    }

    defaultConfig {
        applicationId = "com.example.f1widget"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
    }

    // Same code; the editions differ only in fonts and artwork (src/personal, src/public).
    flavorDimensions += "edition"
    productFlavors {
        // Local only: official artwork, debug-signed so it updates the installed app.
        create("personal") {
            dimension = "edition"
            versionName = "1.1.0"
            signingConfig = signingConfigs.getByName("debug")
        }
        create("public") {
            dimension = "edition"
            applicationId = "io.github.jnpldev.p1"
            versionCode = 1
            versionName = "1.0.0"
            signingConfig = signingConfigs.findByName("publicRelease")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
