package off.kys.backtalk.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class VideoThumbnailInfo(
    val bitmap: Bitmap?,
    val durationMillis: Long
)

/**
 * Lightweight video utility backed by Android's built-in [MediaMetadataRetriever] with an in-memory
 * LRU thumbnail cache so video grids scroll smoothly without adding heavy video decoder libraries.
 */
object VideoMediaHelper {

    private val videoExtensions = setOf(
        "mp4", "m4v", "mov", "mkv", "webm", "3gp", "3gpp", "avi", "ts", "mpeg", "mpg"
    )

    private val thumbnailCache = object : LruCache<String, VideoThumbnailInfo>(48) {}

    fun isVideoPath(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val cleaned = path.substringBefore('?').substringBefore('#')
        val ext = cleaned.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in videoExtensions
    }

    fun isVideoMimeType(mimeType: String?): Boolean =
        mimeType?.startsWith("video/", ignoreCase = true) == true

    fun formatDuration(durationMillis: Long): String {
        val totalSeconds = (durationMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    suspend fun loadThumbnail(context: Context, source: Any): VideoThumbnailInfo =
        withContext(Dispatchers.IO) {
            val cacheKey = source.toString()
            thumbnailCache.get(cacheKey)?.let { return@withContext it }

            val retriever = MediaMetadataRetriever()
            try {
                when (source) {
                    is Uri -> {
                        if (source.scheme == "file" && source.path != null) {
                            retriever.setDataSource(source.path)
                        } else {
                            retriever.setDataSource(context, source)
                        }
                    }

                    is String -> {
                        if (source.startsWith("content://")) {
                            retriever.setDataSource(context, Uri.parse(source))
                        } else if (source.startsWith("file://")) {
                            retriever.setDataSource(Uri.parse(source).path)
                        } else {
                            retriever.setDataSource(File(source).absolutePath)
                        }
                    }

                    else -> return@withContext VideoThumbnailInfo(null, 0L)
                }

                val duration = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L

                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        0L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        720,
                        720
                    )
                } else {
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }

                val info = VideoThumbnailInfo(bitmap = bitmap, durationMillis = duration)
                thumbnailCache.put(cacheKey, info)
                info
            } catch (_: Exception) {
                VideoThumbnailInfo(bitmap = null, durationMillis = 0L)
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                    // Ignore release failure
                }
            }
        }
}

@Composable
fun rememberVideoThumbnail(source: Any): VideoThumbnailInfo? {
    val context = LocalContext.current
    val info by produceState<VideoThumbnailInfo?>(initialValue = null, key1 = source) {
        value = VideoMediaHelper.loadThumbnail(context, source)
    }
    return info
}
