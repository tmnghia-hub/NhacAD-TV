# setup_tvmusic.sh
set -euo pipefail

echo "==> Khoi tao cau truc thu muc du an TV Music..."
mkdir -p .github/workflows
mkdir -p gradle
mkdir -p app/src/main/res/values
mkdir -p app/src/main/res/drawable
mkdir -p app/src/main/java/com/example/tvmusic/domain/model
mkdir -p app/src/main/java/com/example/tvmusic/domain/repository

cat << 'EOF' > .gitignore
*.iml
.gradle/
/local.properties
/.idea/
/captures/
.externalNativeBuild/
.cxx/
**/build/
*.apk
*.aab
*.ap_
*.dex
*.class
*.jks
*.keystore
.DS_Store
EOF

cat << 'EOF' > .github/workflows/android.yml
name: Android TV Build

on:
  push:
    branches: [ main, master ]
  pull_request:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  build:
    name: Build Debug APK
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17

      - name: Set up Gradle 8.13
        uses: gradle/actions/setup-gradle@v6
        with:
          gradle-version: '8.13'

      - name: Configure local.properties
        env:
          JAMENDO_CLIENT_ID: ${{ secrets.JAMENDO_CLIENT_ID }}
        run: |
          if [ -n "$JAMENDO_CLIENT_ID" ]; then
            echo "jamendo.clientId=$JAMENDO_CLIENT_ID" > local.properties
          else
            touch local.properties
          fi

      - name: Assemble Debug APK
        run: |
          if [ -f ./gradlew ]; then
            chmod +x ./gradlew
            ./gradlew assembleDebug --stacktrace
          else
            gradle assembleDebug --stacktrace
          fi

      - name: Upload Debug APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: tvmusic-debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error
EOF

cat << 'EOF' > settings.gradle.kts
pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "TvMusic"
include(":app")
EOF

cat << 'EOF' > gradle.properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
EOF

cat << 'EOF' > local.properties.example
# Dien Client ID lay tu https://developer.jamendo.com/ (bo trong neu khong dung Jamendo)
jamendo.clientId=
EOF

cat << 'EOF' > gradle/libs.versions.toml
[versions]
agp = "8.13.0"
kotlin = "2.2.20"
ksp = "2.2.20-2.0.3"
composeBom = "2026.09.00"
tvMaterial = "1.0.0"
activityCompose = "1.12.2"
coreKtx = "1.17.0"
lifecycle = "2.10.0"
navigationCompose = "2.10.2"
hilt = "2.60.1"
hiltNavigationCompose = "1.4.0"
media3 = "1.11.1"
coil = "3.6.3"
retrofit = "3.0.0"
okhttp = "4.12.0"
kotlinxSerializationJson = "1.11.0"
coroutines = "1.10.2"
datastore = "1.3.0"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }

androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }

androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-foundation = { group = "androidx.compose.foundation", name = "foundation" }
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }

androidx-tv-material = { group = "androidx.tv", name = "tv-material", version.ref = "tvMaterial" }

androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }

hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
androidx-hilt-navigation-compose = { group = "androidx.hilt", name = "hilt-navigation-compose", version.ref = "hiltNavigationCompose" }

androidx-media3-exoplayer = { group = "androidx.media3", name = "media3-exoplayer", version.ref = "media3" }
androidx-media3-exoplayer-hls = { group = "androidx.media3", name = "media3-exoplayer-hls", version.ref = "media3" }
androidx-media3-session = { group = "androidx.media3", name = "media3-session", version.ref = "media3" }
androidx-media3-common = { group = "androidx.media3", name = "media3-common", version.ref = "media3" }

coil-compose = { group = "io.coil-kt.coil3", name = "coil-compose", version.ref = "coil" }
coil-network-okhttp = { group = "io.coil-kt.coil3", name = "coil-network-okhttp", version.ref = "coil" }

retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-converter-kotlinx-serialization = { group = "com.squareup.retrofit2", name = "converter-kotlinx-serialization", version.ref = "retrofit" }
okhttp = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }
okhttp-logging = { group = "com.squareup.okhttp3", name = "logging-interceptor", version.ref = "okhttp" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerializationJson" }

kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-coroutines-guava = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-guava", version.ref = "coroutines" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
hilt-android = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
EOF

cat << 'EOF' > build.gradle.kts
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.ksp) apply false
}
EOF

cat << 'EOF' > app/build.gradle.kts
import java.util.Properties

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
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val jamendoClientId: String = localProperties.getProperty("jamendo.clientId", "")

android {
    namespace = "com.example.tvmusic"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.tvmusic"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("String", "JAMENDO_CLIENT_ID", "\"$jamendoClientId\"")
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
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
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.tv.material)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.common)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx-serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.androidx.datastore.preferences)
}
EOF

cat << 'EOF' > app/proguard-rules.pro
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.tvmusic.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.example.tvmusic.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.tvmusic.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
EOF

cat << 'EOF' > app/src/main/AndroidManifest.xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <uses-feature
        android:name="android.hardware.touchscreen"
        android:required="false" />
    <uses-feature
        android:name="android.software.leanback"
        android:required="true" />

    <application
        android:name=".TvMusicApplication"
        android:allowBackup="true"
        android:banner="@drawable/tv_banner"
        android:icon="@drawable/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.TvMusic"
        android:usesCleartextTraffic="true">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTop"
            android:screenOrientation="landscape">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />

                <category android:name="android.intent.category.LAUNCHER" />
                <category android:name="android.intent.category.LEANBACK_LAUNCHER" />
            </intent-filter>
        </activity>

        <service
            android:name=".player.MusicPlaybackService"
            android:exported="true"
            android:foregroundServiceType="mediaPlayback">
            <intent-filter>
                <action android:name="androidx.media3.session.MediaSessionService" />
                <action android:name="android.intent.action.MEDIA_BUTTON" />
            </intent-filter>
        </service>
    </application>

</manifest>
EOF

cat << 'EOF' > app/src/main/res/values/strings.xml
<resources>
    <string name="app_name">TV Music</string>
</resources>
EOF

cat << 'EOF' > app/src/main/res/values/themes.xml
<resources>
    <style name="Theme.TvMusic" parent="android:Theme.Material.NoTitleBar">
        <item name="android:windowBackground">@android:color/black</item>
    </style>
</resources>
EOF

cat << 'EOF' > app/src/main/res/drawable/tv_banner.xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="320dp"
    android:height="180dp"
    android:viewportWidth="320"
    android:viewportHeight="180">
    <path
        android:fillColor="#111827"
        android:pathData="M0,0h320v180h-320z" />
    <path
        android:fillColor="#1DB954"
        android:pathData="M148,58v46.2c-2.6,-1.4 -5.6,-2.2 -8.8,-2.2 -9.9,0 -18,7.2 -18,16s8.1,16 18,16 18,-7.2 18,-16V78l30,-6v28.2c-2.6,-1.4 -5.6,-2.2 -8.8,-2.2 -9.9,0 -18,7.2 -18,16s8.1,16 18,16 18,-7.2 18,-16V50l-48,8z" />
</vector>
EOF

cat << 'EOF' > app/src/main/res/drawable/ic_launcher.xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#111827"
        android:pathData="M0,0h108v108h-108z" />
    <path
        android:fillColor="#1DB954"
        android:pathData="M45,32v28.4c-1.8,-0.9 -3.8,-1.4 -6,-1.4 -6.6,0 -12,4.9 -12,11s5.4,11 12,11 12,-4.9 12,-11V44l20,-4v18.4c-1.8,-0.9 -3.8,-1.4 -6,-1.4 -6.6,0 -12,4.9 -12,11s5.4,11 12,11 12,-4.9 12,-11V26l-32,6z" />
</vector>
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/TvMusicApplication.kt
package com.example.tvmusic

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import dagger.hilt.android.HiltAndroidApp
import okio.Path.Companion.toOkioPath

@HiltAndroidApp
class TvMusicApplication : Application(), SingletonImageLoader.Factory {

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .crossfade(true)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.20)
                    .build()
            }
            .memoryCacheMaxSizePercentWhileInBackground(0.0)
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("tvmusic_image_cache").toOkioPath())
                    .maxSizeBytes(80L * 1024 * 1024)
                    .build()
            }
            .build()
    }
}
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/domain/model/MusicSource.kt
package com.example.tvmusic.domain.model

enum class MusicSource(val displayName: String) {
    RADIO_BROWSER("Radio trực tuyến"),
    AUDIUS("Audius"),
    JAMENDO("Jamendo"),
    INTERNET_ARCHIVE("Internet Archive")
}
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/domain/model/Track.kt
package com.example.tvmusic.domain.model

data class Track(
    val id: String,
    val sourceId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val streamUrl: String,
    val durationMs: Long,
    val source: MusicSource,
    val isLive: Boolean = false,
    val tags: List<String> = emptyList(),
    val country: String? = null,
    val bitrateKbps: Int? = null,
    val lyrics: String? = null
)
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/domain/model/Album.kt
package com.example.tvmusic.domain.model

data class Album(
    val id: String,
    val sourceId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val source: MusicSource,
    val releaseDate: String? = null,
    val trackCount: Int = 0
)
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/domain/model/HomeSection.kt
package com.example.tvmusic.domain.model

enum class SectionStyle {
    HORIZONTAL_CARDS,
    RADIO_STATION_ROW
}

data class HomeSection(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val source: MusicSource? = null,
    val style: SectionStyle = SectionStyle.HORIZONTAL_CARDS,
    val tracks: List<Track>
)
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/domain/model/PlaybackState.kt
package com.example.tvmusic.domain.model

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class PlaybackState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val errorMessage: String? = null
)
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/domain/model/SearchResult.kt
package com.example.tvmusic.domain.model

data class SearchResult(
    val query: String,
    val radioStations: List<Track> = emptyList(),
    val audiusTracks: List<Track> = emptyList(),
    val jamendoTracks: List<Track> = emptyList(),
    val archiveTracks: List<Track> = emptyList()
) {
    val isEmpty: Boolean
        get() = radioStations.isEmpty() &&
            audiusTracks.isEmpty() &&
            jamendoTracks.isEmpty() &&
            archiveTracks.isEmpty()
}
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/domain/repository/MusicRepository.kt
package com.example.tvmusic.domain.repository

import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    suspend fun getHomeSections(forceRefresh: Boolean = false): Result<List<HomeSection>>
    suspend fun getTracksBySource(source: MusicSource): Result<List<Track>>
    suspend fun searchAll(query: String, sourceFilter: MusicSource? = null): Result<SearchResult>
    suspend fun getJamendoAlbums(limit: Int = 20): Result<List<Album>>
    suspend fun getAlbumTracks(album: Album): Result<List<Track>>
    suspend fun registerRadioClick(stationUuid: String)

    fun observeFavorites(): Flow<List<Track>>
    fun observeFavoriteIds(): Flow<Set<String>>
    suspend fun toggleFavorite(track: Track)

    fun observeRecentTracks(): Flow<List<Track>>
    suspend fun recordPlayHistory(track: Track)
}
EOF

echo "==> Hoan tat giai nen Module 1 + cau hinh GitHub Actions!"