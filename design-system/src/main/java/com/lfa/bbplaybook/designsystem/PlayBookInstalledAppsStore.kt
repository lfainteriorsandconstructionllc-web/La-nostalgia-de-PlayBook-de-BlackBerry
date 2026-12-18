package com.lfa.bbplaybook.designsystem

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class PlayBookDeviceApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isGoogle: Boolean,
    val isMedia: Boolean,
    val isGame: Boolean
)

object PlayBookInstalledAppsStore {
    private val _apps = MutableStateFlow<List<PlayBookDeviceApp>>(emptyList())
    val apps: StateFlow<List<PlayBookDeviceApp>> = _apps.asStateFlow()

    @Volatile
    private var loadedOnce = false

    suspend fun loadIfNeeded(context: Context, forceRefresh: Boolean = false) {
        if (loadedOnce && !forceRefresh && _apps.value.isNotEmpty()) return
        val appContext = context.applicationContext
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val pm = appContext.packageManager
                val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolveInfos = pm.queryIntentActivities(queryIntent, 0)
                val seen = HashSet<String>()
                val list = ArrayList<PlayBookDeviceApp>(resolveInfos.size)

                for (ri in resolveInfos) {
                    val ai = ri.activityInfo ?: continue
                    val pkg = ai.packageName ?: continue
                    val act = ai.name ?: continue
                    if (pkg == appContext.packageName) continue
                    val key = "$pkg/$act"
                    if (!seen.add(key)) continue

                    val label = runCatching { ri.loadLabel(pm)?.toString() }.getOrNull()
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: pkg.substringAfterLast('.')

                    val iconBmp = runCatching {
                        ri.loadIcon(pm)?.toSafeImageBitmap(128)
                    }.getOrNull()

                    val lowerPkg = pkg.lowercase()
                    val lowerLabel = label.lowercase()
                    val appCategory = ai.applicationInfo?.category ?: ApplicationInfo.CATEGORY_UNDEFINED

                    val isGoogle = lowerPkg.startsWith("com.google.") ||
                        lowerPkg == "com.android.vending" ||
                        lowerPkg == "com.android.chrome"

                    val isGame = appCategory == ApplicationInfo.CATEGORY_GAME ||
                        lowerPkg.contains("game") ||
                        lowerLabel.contains("game")

                    val isMedia = appCategory == ApplicationInfo.CATEGORY_AUDIO ||
                        appCategory == ApplicationInfo.CATEGORY_VIDEO ||
                        appCategory == ApplicationInfo.CATEGORY_IMAGE ||
                        lowerPkg.contains("music") ||
                        lowerPkg.contains("youtube") ||
                        lowerPkg.contains("spotify") ||
                        lowerPkg.contains("netflix") ||
                        lowerPkg.contains("photos") ||
                        lowerPkg.contains("gallery") ||
                        lowerPkg.contains("video") ||
                        lowerPkg.contains("camera")

                    list.add(
                        PlayBookDeviceApp(
                            packageName = pkg,
                            activityName = act,
                            label = label,
                            icon = iconBmp,
                            isGoogle = isGoogle,
                            isMedia = isMedia,
                            isGame = isGame
                        )
                    )
                }

                list.sortedBy { it.label.lowercase() }
            }.getOrDefault(emptyList())
        }
        _apps.value = result
        loadedOnce = true
    }

    private fun Drawable.toSafeImageBitmap(targetSizePx: Int): ImageBitmap {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            if (bitmap.width <= targetSizePx && bitmap.height <= targetSizePx) {
                return bitmap.asImageBitmap()
            }
        }
        val bmp = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, targetSizePx, targetSizePx)
        draw(canvas)
        return bmp.asImageBitmap()
    }
}
