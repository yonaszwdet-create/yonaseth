package et.yoni.amharickeyboard

import android.content.Context
import java.io.File

data class UpdateInfo(val build: Int, val url: String)

/**
 * Google Play build: no self-update. Google Play updates the app, and Play policy does not allow
 * an app to download or install its own updates. Same API as the direct build, all no-ops.
 */
object UpdateChecker {

    fun installedBuild(ctx: Context): Int {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt()
        else @Suppress("DEPRECATION") info.versionCode
    }

    fun fetchLatest(): UpdateInfo? = null
    fun isNewer(ctx: Context, info: UpdateInfo): Boolean = false
    fun download(ctx: Context, info: UpdateInfo, onProgress: (Int) -> Unit): File? = null
    fun install(ctx: Context, file: File) {}
    fun checkDaily(ctx: Context) {}
}
