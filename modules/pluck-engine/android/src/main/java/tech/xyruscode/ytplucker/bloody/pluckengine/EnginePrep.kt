package tech.xyruscode.ytplucker.bloody.pluckengine

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import java.io.File

/**
 * Resolves the bundled arm64-v8a payloads and unpacks them exactly once.
 *
 * The payloads ship as uncompressed native libs so `extractNativeLibs` puts them next to
 * the loader stubs in nativeLibraryDir; the vendored init takes the files from there and
 * unzips them into app data behind PayloadMarker, so both the module and the foreground
 * service can call [ensure] safely.
 */
object EnginePrep {
    fun payloads(context: Context): Pair<File, File> {
        val binDir = File(context.applicationInfo.nativeLibraryDir)
        val python = File(binDir, "libpython.zip.so")
        val ffmpeg = File(binDir, "libffmpeg.zip.so")
        if (!python.isFile || !ffmpeg.isFile) {
            throw IllegalStateException("Engine payload missing: this build supports arm64-v8a devices only")
        }
        return python to ffmpeg
    }

    /** 0..100 percent with a status line, or null for silent preparation. */
    fun ensure(context: Context, onProgress: ((Double, String) -> Unit)? = null) {
        val (python, ffmpeg) = payloads(context)
        onProgress?.invoke(0.0, "Unpacking yt-dlp")
        YoutubeDL.getInstance().init(context, python, ffmpeg) { fraction ->
            onProgress?.invoke(fraction.toDouble() * 60.0, "Unpacking yt-dlp")
        }
        FFmpeg.getInstance().init(ffmpeg, FFmpeg.packageDir(context.noBackupFilesDir)) { fraction ->
            onProgress?.invoke(60.0 + fraction.toDouble() * 40.0, "Unpacking ffmpeg")
        }
    }
}
