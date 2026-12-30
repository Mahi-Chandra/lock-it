package com.lockit.core.data.apps

import android.graphics.Bitmap
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private const val MAX_CACHED_ICONS = 150
private const val DEFAULT_ICON_PX = 128

@Singleton
class AppIconCache
@Inject
constructor(private val installedAppsSource: InstalledAppsSource) {
    private val cache = LruCache<String, Bitmap>(MAX_CACHED_ICONS)

    fun getCached(packageName: String): Bitmap? = cache.get(packageName)

    suspend fun getOrLoad(packageName: String, sizePx: Int = DEFAULT_ICON_PX): Bitmap? {
        cache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(packageName)?.let { return@withContext it }
            val bitmap = installedAppsSource.loadAppIcon(packageName)?.toBitmap(sizePx, sizePx)
            if (bitmap != null) {
                cache.put(packageName, bitmap)
            }
            bitmap
        }
    }

    fun evict(packageName: String) {
        cache.remove(packageName)
    }
}
