package off.kys.backtalk.presentation.event

import android.net.Uri
import off.kys.backtalk.common.MediaAccessLevel
import off.kys.backtalk.domain.model.MediaItem

sealed interface MediaPickerEvent {
    data class ToggleMediaSelection(val uri: Uri, val type: String) : MediaPickerEvent
    data class SelectFolder(val folderId: String) : MediaPickerEvent
    data class UpdateCaption(val text: String) : MediaPickerEvent
    data object RequestPermissions : MediaPickerEvent
    data class PermissionsResult(
        val cameraGranted: Boolean,
        val accessLevel: MediaAccessLevel
    ) : MediaPickerEvent
    data class SystemPickerSelected(val items: List<MediaItem>) : MediaPickerEvent
    data object ClearSelection : MediaPickerEvent
}
