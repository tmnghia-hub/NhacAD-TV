import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val googleDriveApiKey: String = localProperties.getProperty("googleDrive.apiKey", "")
val googleDriveFolderId: String = localProperties.getProperty("googleDrive.folderId", "")
val githubRepo: String = System.getenv("GITHUB_REPOSITORY")
    ?: localProperties.getProperty("github.repo", "")

val appVersionCode: Int = (project.findProperty("appVersionCode") as? String)?.toIntOrNull() ?: 100
val appVersionName: String = (project.findProperty("appVersionName") as? String) ?: "1.2.100"

android {
    namespace = "com.example.tvmusic"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.tvmusic"
        minSdk = 24
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        ndk {
            abiFilters.addAll(listOf("armeabi-v7a", "arm64-v8a"))
        }

        buildConfigField("String", "GOOGLE_DRIVE_API_KEY", "\"$googleDriveApiKey\"")
        buildConfigField("String", "GOOGLE_DRIVE_FOLDER_ID", "\"$googleDriveFolderId\"")
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")
    }

    signingConfigs {
        getByName("debug") {
            val fixedDebugKeystore = file("debug.keystore")
            if (fixedDebugKeystore.exists()) {
                storeFile = fixedDebugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            // Bản phát hành thật sự dùng build release (R8 + không debuggable). Trước đây CI chỉ build debug nên
            // app chạy ở chế độ debug: không tối ưu mã, Compose chạy chậm rõ rệt trên TV/điện thoại yếu.
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            // Ký bằng keystore cố định của dự án để bản cài đè (và tự cập nhật qua GitHub Release) luôn cùng chữ ký.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    lint {
        // lintVitalRelease chạy tự động khi assembleRelease và rất chậm; CI chỉ cần ra APK.
        checkReleaseBuilds = false
        abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.tv.material)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.extractor)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.common)
    implementation(libs.nextlib.media3ext)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.androidx.datastore.preferences)
    // Cài baseline profile (src/main/baseline-prof.txt) khi APK được cài ngoài Play Store.
    implementation(libs.androidx.profileinstaller)
}
