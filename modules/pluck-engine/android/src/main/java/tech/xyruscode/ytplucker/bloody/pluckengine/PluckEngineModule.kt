package tech.xyruscode.ytplucker.bloody.pluckengine

import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import expo.modules.kotlin.Promise
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Bridge between Blood's v.call / v.listen and the vendored youtubedl-android engine.
 *
 * The APK carries only the loader stubs plus the arm64-v8a payload zips as uncompressed
 * native libs (releases.xyruscode.com is currently serving 404s, so first-launch fetching
 * is off). `prepare` hands those payload files to the vendored init, which unzips them
 * into app data once, reporting progress as `progress` events with id "engine".
 */
class PluckEngineModule : Module() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun definition() = ModuleDefinition {
    Name("PluckEngine")

    Events("progress", "finished", "failed")

    Constant("ENGINE_VERSION") { "youtubedl-android 0.18.1 (vendored)" }

    OnCreate { instance = this@PluckEngineModule }
    OnDestroy { scope.cancel() }

    AsyncFunction("prepare") { promise: Promise ->
      scope.launch {
        try {
          withContext(Dispatchers.IO) {
            val context = requireNotNull(appContext.reactContext) { "Android context is unavailable" }
            val binDir = File(context.applicationInfo.nativeLibraryDir)
            val python = File(binDir, "libpython.zip.so")
            val ffmpeg = File(binDir, "libffmpeg.zip.so")
            if (!python.isFile || !ffmpeg.isFile) {
              throw IllegalStateException("Engine payload missing: this build supports arm64-v8a devices only")
            }
            progress(0.0, "Unpacking yt-dlp")
            YoutubeDL.getInstance().init(context, python, ffmpeg) { fraction ->
              progress(fraction.toDouble() * 60.0, "Unpacking yt-dlp")
            }
            FFmpeg.getInstance().init(ffmpeg, FFmpeg.packageDir(context.noBackupFilesDir)) { fraction ->
              progress(60.0 + fraction.toDouble() * 40.0, "Unpacking ffmpeg")
            }
            progress(100.0, "Engine ready")
            runCatching { YoutubeDL.getInstance().updateYoutubeDL(context) }
          }
          promise.resolve("ready")
        } catch (error: Throwable) {
          promise.reject("PREPARE_FAILED", error.message ?: "Engine failed to prepare", error)
        }
      }
    }

    AsyncFunction("analyze") { url: String, promise: Promise ->
      scope.launch {
        try {
          val body = withContext(Dispatchers.IO) {
            val context = requireNotNull(appContext.reactContext) { "Android context is unavailable" }
            YoutubeDL.getInstance().getInfo(url)
            JSONObject().apply {
              val info = YoutubeDL.getInstance().getInfo(url)
              put("title", info.title ?: "Video")
              put("uploader", info.uploader ?: JSONObject.NULL)
              put("duration", info.duration)
              put("thumbnail", info.thumbnail ?: JSONObject.NULL)
              put("webpage_url", info.webpageUrl ?: url)
              put("ext", info.ext ?: JSONObject.NULL)
              put("width", info.width)
              put("height", info.height)
            }.toString()
          }
          promise.resolve(body)
        } catch (error: Throwable) {
          promise.reject("ANALYZE_FAILED", error.message ?: "Could not read this link", error)
        }
      }
    }

    AsyncFunction("start") { id: String, url: String, quality: String, dest: String, promise: Promise ->
      val context = requireNotNull(appContext.reactContext) { "Android context is unavailable" }
      val intent = Intent(context, PluckDownloadService::class.java).apply {
        putExtra(PluckDownloadService.EXTRA_ID, id)
        putExtra(PluckDownloadService.EXTRA_URL, url)
        putExtra(PluckDownloadService.EXTRA_QUALITY, quality)
        putExtra(PluckDownloadService.EXTRA_DEST, dest)
      }
      context.startForegroundService(intent)
      promise.resolve("started")
    }

    Function("cancel") { id: String ->
      YoutubeDL.getInstance().destroyProcessById(id)
      emit("failed", mapOf("id" to id, "message" to "Cancelled"))
      true
    }

    Function("listFiles") { dest: String ->
      val dir = File(dest)
      val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
      val out = JSONArray()
      for (file in files.sortedByDescending { it.lastModified() }) {
        out.put(
          JSONObject().apply {
            put("name", file.name)
            put("size", file.length())
            put("modified", file.lastModified())
          }
        )
      }
      out.toString()
    }
  }

  private fun progress(percent: Double, line: String) {
    emit("progress", mapOf("id" to "engine", "percent" to percent, "eta" to 0L, "line" to line))
  }

  companion object {
    private var instance: PluckEngineModule? = null

    /** Called from worker threads; marshalled to the main thread. */
    fun emit(event: String, payload: Map<String, Any?>) {
      Handler(Looper.getMainLooper()).post {
        instance?.sendEvent(event, payload)
      }
    }
  }
}
