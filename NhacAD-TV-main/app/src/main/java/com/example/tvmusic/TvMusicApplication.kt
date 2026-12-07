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
