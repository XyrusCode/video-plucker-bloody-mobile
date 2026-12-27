package tech.xyruscode.ytplucker.bloody.pluckengine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Foreground service so yt-dlp + ffmpeg keep running when the screen is off or Blood redraws. */
class PluckDownloadService : Service() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var wakeLock: PowerManager.WakeLock? = null
  private var lastShownPercent = -1

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val id = intent?.getStringExtra(EXTRA_ID)
    val url = intent?.getStringExtra(EXTRA_URL)
    val quality = intent?.getStringExtra(EXTRA_QUALITY) ?: "best"
    val dest = intent?.getStringExtra(EXTRA_DEST)
    if (id == null || url == null || dest == null) {
      stopSelf(startId)
      return START_NOT_STICKY
    }

    val channelId = "pluck-downloads"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(channelId, "Downloads", NotificationManager.IMPORTANCE_LOW)
      getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
    val launch = packageManager.getLaunchIntentForPackage(packageName)?.let { pending ->
      PendingIntent.getActivity(this, 0, pending, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
    val initial = NotificationCompat.Builder(this, channelId)
      .setSmallIcon(android.R.drawable.stat_sys_download)
      .setContentTitle("Plucking video")
      .setContentText(id)
      .setOngoing(true)
      .apply { if (launch != null) setContentIntent(launch) }
      .build()

    ServiceCompat.startForeground(
      this,
      NOTIFICATION_ID,
      initial,
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
    )

    val power = getSystemService(Context.POWER_SERVICE) as PowerManager
    wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pluck:download").also { it.acquire(60 * 60 * 1000L) }

    scope.launch {
      try {
        runJob(id, url, quality, dest)
      } finally {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        ServiceCompat.stopForeground(this@PluckDownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
      }
    }
    return START_NOT_STICKY
  }

  private suspend fun runJob(id: String, url: String, quality: String, dest: String) {
    withContext(Dispatchers.IO) {
      try {
        if (url.contains("tiktok.com/photo/")) {
          throw IllegalArgumentException("TikTok photo slideshows are not supported")
        }
        YoutubeDL.getInstance().init(applicationContext)
        FFmpeg.getInstance().init(applicationContext)

        val directory = File(dest)
        if (!directory.exists() && !directory.mkdirs()) {
          throw IllegalStateException("Could not create destination folder")
        }

        val request = YoutubeDLRequest(url)
        if (url.contains("tiktok.com")) {
          request.addOption("--extractor-args", "tiktok:web_fallback=true")
        }
        when (quality) {
          "audio" -> {
            request.addOption("-x")
            request.addOption("--audio-format", "mp3")
          }
          "1080", "720", "480" -> request.addOption(
            "-f",
            "bestvideo[height<=$quality]+bestaudio/best[height<=$quality]/best",
          )
          else -> request.addOption("-f", "bestvideo+bestaudio/best")
        }
        request.addOption("-o", File(directory, "%(title).200B [%(id)s].%(ext)s").absolutePath)
        request.addOption("--no-playlist")

        PluckEngineModule.emit("progress", mapOf("id" to id, "percent" to 0.0, "eta" to 0L, "line" to "Preparing"))

        YoutubeDL.getInstance().execute(request, id) { progress, eta, line ->
          val percent = progress.coerceIn(0.0f, 100.0f)
          PluckEngineModule.emit(
            "progress",
            mapOf("id" to id, "percent" to percent.toDouble(), "eta" to eta, "line" to line),
          )
          val rounded = percent.toInt()
          if (rounded != lastShownPercent) {
            lastShownPercent = rounded
            updateNotification("$rounded% · $line")
          }
        }
        PluckEngineModule.emit("finished", mapOf("id" to id, "dest" to dest))
      } catch (error: Exception) {
        PluckEngineModule.emit("failed", mapOf("id" to id, "message" to (error.message ?: "Download failed")))
      }
    }
  }

  private fun updateNotification(text: String) {
    val channelId = "pluck-downloads"
    val notification: Notification = NotificationCompat.Builder(this, channelId)
      .setSmallIcon(android.R.drawable.stat_sys_download)
      .setContentTitle("Plucking video")
      .setContentText(text)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .build()
    getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }

  companion object {
    const val EXTRA_ID = "id"
    const val EXTRA_URL = "url"
    const val EXTRA_QUALITY = "quality"
    const val EXTRA_DEST = "dest"
    private const val NOTIFICATION_ID = 4219
  }
}
