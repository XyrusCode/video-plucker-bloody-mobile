package tech.xyruscode.ytplucker.bloody

import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

/** Bridge between Blood's v.call / v.listen and the upstream youtubedl-android engine. */
class PluckEngineModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("PluckEngine")

    Events("progress", "finished", "failed")

    Constant("ENGINE_VERSION") { "youtubedl-android 0.18.1" }

    OnCreate { instance = this }
    OnDestroy { instance = null }

    AsyncFunction("prepare") Coroutine {
      withContext(Dispatchers.IO) {
        val context = requireNotNull(appContext.reactContext) { "Android context is unavailable" }
        YoutubeDL.getInstance().init(context)
        FFmpeg.getInstance().init(context)
        "ready"
      }
    }

    AsyncFunction("analyze") Coroutine { url: String ->
      withContext(Dispatchers.IO) {
        val context = requireNotNull(appContext.reactContext) { "Android context is unavailable" }
        YoutubeDL.getInstance().init(context)
        val info = YoutubeDL.getInstance().getInfo(url)
        YoutubeDL.objectMapper.writeValueAsString(info)
      }
    }

    AsyncFunction("start") Coroutine { id: String, url: String, quality: String, dest: String ->
      val context = requireNotNull(appContext.reactContext) { "Android context is unavailable" }
      val intent = Intent(context, PluckDownloadService::class.java).apply {
        putExtra(PluckDownloadService.EXTRA_ID, id)
        putExtra(PluckDownloadService.EXTRA_URL, url)
        putExtra(PluckDownloadService.EXTRA_QUALITY, quality)
        putExtra(PluckDownloadService.EXTRA_DEST, dest)
      }
      context.startForegroundService(intent)
      "started"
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
          mapOf(
            "name" to file.name,
            "size" to file.length(),
            "modified" to file.lastModified(),
          )
        )
      }
      out.toString()
    }
  }

  companion object {
    private var instance: PluckEngineModule? = null

    /** Called from the foreground service on its worker thread; marshalled to the main thread. */
    fun emit(event: String, payload: Map<String, Any?>) {
      Handler(Looper.getMainLooper()).post {
        instance?.sendEvent(event, payload)
      }
    }
  }
}
