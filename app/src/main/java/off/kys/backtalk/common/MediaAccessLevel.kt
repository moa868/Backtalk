package off.kys.backtalk.common

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Represents how much gallery access the user has granted the app.
 */
enum class MediaAccessLevel {
    /** App can read all photos and videos via MediaStore. */
    FULL,

    /** Android 14+ Selected Photos Access (or only one of image/video granted). */
    PARTIAL,

    /** No gallery storage permission granted; user can still use Android's zero-permission Photo Picker. */
    NONE
}

fun Context.getMediaAccessLevel(): MediaAccessLevel {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            val hasImages = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
            val hasVideos = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
            val hasSelected = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ) == PackageManager.PERMISSION_GRANTED

            when {
                hasImages && hasVideos -> MediaAccessLevel.FULL
                hasSelected || hasImages || hasVideos -> MediaAccessLevel.PARTIAL
                else -> MediaAccessLevel.NONE
            }
        }

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val hasImages = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
            val hasVideos = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED

            when {
                hasImages && hasVideos -> MediaAccessLevel.FULL
                hasImages || hasVideos -> MediaAccessLevel.PARTIAL
                else -> MediaAccessLevel.NONE
            }
        }

        else -> {
            val hasStorage = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (hasStorage) MediaAccessLevel.FULL else MediaAccessLevel.NONE
        }
    }
}
