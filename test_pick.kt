package test
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts

fun test() {
    PickVisualMediaRequest.Builder()
        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
        .setDefaultTab(ActivityResultContracts.PickVisualMedia.DefaultTab.AlbumsTab)
        .build()
}
