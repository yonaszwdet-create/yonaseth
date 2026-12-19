package et.moti.amharickeyboard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val build: Int, val url: String)

/**
 * Looks for a newer build on the GitHub releases page of this project.
 * Every GitHub build publishes a release called "build-N", and N is also the app's version code.
 */
object UpdateChecker {

    private const val API = "https://api.github.com/repos/yonaszwdet-create/yonaseth/releases/latest"
    private const val CHANNEL = "updates"
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun installedBuild(ctx: Context): Int {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt()
        else @Suppress("DEPRECATION") info.versionCode
    }

    /** Latest published build, or null if it could not be read. Call from a background thread. */
    fun fetchLatest(): UpdateInfo? {
        return try {
            val conn = URL(API).openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            if (conn.responseCode != 200) return null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val build = json.getString("tag_name").removePrefix("build-").toIntOrNull() ?: return null
            val assets = json.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.getString("name").endsWith(".apk")) {
                    return UpdateInfo(build, a.getString("browser_download_url"))
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    fun isNewer(ctx: Context, info: UpdateInfo): Boolean = info.build > installedBuild(ctx)

    /** Downloads the APK into the app's own folder. Call from a background thread. */
    fun download(ctx: Context, info: UpdateInfo, onProgress: (Int) -> Unit): File? {
        return try {
            val dir = File(ctx.getExternalFilesDir(null), "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "AmharicKeyboard-${info.build}.apk")
            val conn = URL(info.url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            val total = conn.contentLength
            conn.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) onProgress((done * 100 / total).toInt())
                    }
                }
            }
            file
        } catch (e: Exception) {
            null
        }
    }

    /** Opens the Android installer. If this app may not install apps yet, opens that setting first. */
    fun install(ctx: Context, file: File) {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** At most once a day: check in the background and show a notification if a newer build exists. */
    fun checkDaily(ctx: Context) {
        val app = ctx.applicationContext
        val prefs = app.getSharedPreferences("update", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("last", 0L) < DAY_MS) return
        prefs.edit().putLong("last", now).apply()
        Thread {
            val latest = fetchLatest() ?: return@Thread
            if (!isNewer(app, latest)) return@Thread
            if (prefs.getInt("notified", 0) == latest.build) return@Thread
            notifyUpdate(app, latest)
            prefs.edit().putInt("notified", latest.build).apply()
        }.start()
    }

    private fun notifyUpdate(ctx: Context, info: UpdateInfo) {
        val nm = NotificationManagerCompat.from(ctx)
        if (!nm.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT)
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, SetupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Amharic Keyboard update")
            .setContentText("A new version (build ${info.build}) is ready. Tap to install.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(1, n)
        } catch (e: SecurityException) {
            // Notification permission was removed: skip.
        }
    }
}
