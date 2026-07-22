package com.huitool.picdoc.ui.common

import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts

object VisualMediaPickers {
    val imageOnly: PickVisualMediaRequest
        get() = PickVisualMediaRequest.Builder()
            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
            .setDefaultTab(ActivityResultContracts.PickVisualMedia.DefaultTab.AlbumsTab)
            .build()
}
