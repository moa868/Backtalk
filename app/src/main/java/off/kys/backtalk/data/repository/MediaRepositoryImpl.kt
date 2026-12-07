package off.kys.backtalk.data.repository

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import off.kys.backtalk.domain.model.MediaItem
import off.kys.backtalk.domain.repository.MediaRepository

class MediaRepositoryImpl(private val context: Context) : MediaRepository {

    override suspend fun fetchGalleryMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<MediaItem>()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.BUCKET_ID,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DURATION,
            MediaStore.Files.FileColumns.MEDIA_TYPE
        )
        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        val queryUri = MediaStore.Files.getContentUri("external")
        val selection =
            "(${MediaStore.Files.FileColumns.MEDIA_TYPE} = ${MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE}) " +
                "OR (${MediaStore.Files.FileColumns.MEDIA_TYPE} = ${MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO}) " +
                "OR (${MediaStore.MediaColumns.MIME_TYPE} = ?)"
        val selectionArgs = arrayOf("image/svg+xml")

        context.contentResolver.query(queryUri, projection, selection, selectionArgs, sortOrder)
            ?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID)
                val bucketNameColumn =
                    cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                val durationColumn = cursor.getColumnIndex(MediaStore.MediaColumns.DURATION)
                val mediaTypeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MEDIA_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val mediaType = if (mediaTypeColumn >= 0) cursor.getInt(mediaTypeColumn) else -1
                    val rawMime = cursor.getString(mimeColumn)
                    val mimeType = when {
                        !rawMime.isNullOrBlank() -> rawMime
                        mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> "video/mp4"
                        else -> "image/jpeg"
                    }
                    val bucketId = cursor.getString(bucketIdColumn)
                    val bucketName = cursor.getString(bucketNameColumn)
                    val duration = if (durationColumn >= 0 && !cursor.isNull(durationColumn)) {
                        cursor.getLong(durationColumn)
                    } else 0L

                    val contentBaseUri = if (mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO) {
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    } else if (mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE) {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    } else {
                        queryUri
                    }
                    val uri = ContentUris.withAppendedId(contentBaseUri, id)
                    items.add(
                        MediaItem(
                            uri = uri,
                            type = mimeType,
                            bucketId = bucketId,
                            bucketName = bucketName,
                            durationMillis = duration
                        )
                    )
                }
            }
        items
    }
}
