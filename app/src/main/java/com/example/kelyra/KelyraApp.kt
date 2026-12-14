package com.example.kelyra

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

class KelyraApp : Application(), ImageLoaderFactory {
    companion object {
        lateinit var instance: KelyraApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        com.example.kelyra.data.repository.KelyraRepository.initialize(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024) // 50MB
                    .build()
            }
            .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            .crossfade(true)
            .build()
    }
}
