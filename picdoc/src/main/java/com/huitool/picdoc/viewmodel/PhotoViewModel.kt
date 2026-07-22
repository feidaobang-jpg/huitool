package com.huitool.picdoc.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huitool.common.feature.BeautyUtils
import com.huitool.common.feature.FaceDetectionUtils
import com.huitool.common.feature.SegmentationUtils
import com.huitool.common.util.ImagePickerUtils
import com.huitool.picdoc.AnalyticsManager
import com.huitool.picdoc.model.ToolIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MattingType {
    TRANSPARENT
}

data class PhotoUiState(
    val originalBitmap: Bitmap? = null,
    val segmentedBitmap: Bitmap? = null,
    val resultBitmap: Bitmap? = null,
    val isSegmenting: Boolean = false,
    val mattingEnabled: Boolean = false,
    val mattingType: MattingType = MattingType.TRANSPARENT,
    val backgroundEnabled: Boolean = false,
    val backgroundColor: Int = android.graphics.Color.WHITE,
    val cropEnabled: Boolean = false,
    val selectedSizeKey: String? = null,
    val customCropWidth: Int = 300,
    val customCropHeight: Int = 400,
    val limitSaveSizeEnabled: Boolean = false,
    val targetSizeKb: Int = 0,
    val isSaving: Boolean = false,
    val smartCropEnabled: Boolean = false,
    val editEnabled: Boolean = false,
    val beautyEnabled: Boolean = false,
    val beautyLevel: Float = 0.5f,
    val rotationDeg: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val tempCameraUri: Uri? = null
)

class PhotoViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PhotoUiState())
    val uiState: StateFlow<PhotoUiState> = _uiState.asStateFlow()

    private var segmentJob: Job? = null
    private var pipelineJob: Job? = null

    fun setOriginalBitmap(bitmap: Bitmap?) {
        _uiState.update { it.copy(originalBitmap = bitmap) }
        if (bitmap == null) {
            _uiState.update {
                it.copy(segmentedBitmap = null, resultBitmap = null, isSegmenting = false)
            }
            return
        }
        runSegmentationIfNeeded()
        recomputeResult()
    }

    fun prepareCameraUri(context: Context) {
        val file = java.io.File(context.cacheDir, "temp_camera_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        _uiState.update { it.copy(tempCameraUri = uri) }
    }

    fun handleCameraResult(context: Context, success: Boolean) {
        val uri = _uiState.value.tempCameraUri
        if (success && uri != null) {
            setOriginalBitmap(ImagePickerUtils.loadBitmapFromUri(context, uri))
        }
    }

    fun setMattingEnabled(enabled: Boolean) {
        AnalyticsManager.logFeatureToggle(ToolIds.PHOTO, "matting", enabled)
        _uiState.update {
            it.copy(
                mattingEnabled = enabled,
                segmentedBitmap = if (!enabled) null else it.segmentedBitmap,
                backgroundEnabled = if (!enabled) false else it.backgroundEnabled
            )
        }
        runSegmentationIfNeeded()
        recomputeResult()
    }

    fun setBackgroundEnabled(enabled: Boolean) {
        AnalyticsManager.logFeatureToggle(ToolIds.PHOTO, "background", enabled)
        val needEnableMatting = enabled && !_uiState.value.mattingEnabled
        _uiState.update {
            it.copy(
                backgroundEnabled = enabled,
                mattingType = if (enabled) MattingType.TRANSPARENT else it.mattingType,
                mattingEnabled = if (needEnableMatting) true else it.mattingEnabled
            )
        }
        if (needEnableMatting) runSegmentationIfNeeded() else recomputeResult()
    }

    fun setBackgroundColor(color: Int) {
        AnalyticsManager.logUserAction(ToolIds.PHOTO, "bg_color", backgroundColorLabel(color))
        _uiState.update { it.copy(backgroundColor = color) }
        recomputeResult()
    }

    fun setSmartCropEnabled(enabled: Boolean) {
        AnalyticsManager.logFeatureToggle(ToolIds.PHOTO, "smart_align", enabled)
        _uiState.update { it.copy(smartCropEnabled = enabled) }
        recomputeResult()
    }

    fun setCropEnabled(enabled: Boolean) {
        AnalyticsManager.logFeatureToggle(ToolIds.PHOTO, "crop_mode", enabled)
        _uiState.update { it.copy(cropEnabled = enabled) }
        recomputeResult()
    }

    fun setSelectedSizeKey(key: String?) {
        if (key != null) AnalyticsManager.logUserAction(ToolIds.PHOTO, "select_size", key)
        _uiState.update { it.copy(selectedSizeKey = key) }
        recomputeResult()
    }

    fun setCustomCropSize(width: Int, height: Int) {
        _uiState.update { it.copy(customCropWidth = width, customCropHeight = height) }
        recomputeResult()
    }

    fun setTargetSizeKb(kb: Int) {
        _uiState.update { it.copy(targetSizeKb = kb) }
    }

    fun setLimitSaveSizeEnabled(enabled: Boolean) {
        AnalyticsManager.logFeatureToggle(ToolIds.PHOTO, "limit_save_size", enabled)
        _uiState.update { it.copy(limitSaveSizeEnabled = enabled) }
    }

    fun setIsSaving(saving: Boolean) {
        _uiState.update { it.copy(isSaving = saving) }
    }

    fun setBeautyEnabled(enabled: Boolean) {
        AnalyticsManager.logFeatureToggle(ToolIds.PHOTO, "beauty", enabled)
        _uiState.update { it.copy(beautyEnabled = enabled) }
        recomputeResult()
    }

    fun setBeautyLevel(level: Float) {
        _uiState.update { it.copy(beautyLevel = level) }
        recomputeResult()
    }

    fun setEditEnabled(enabled: Boolean) {
        AnalyticsManager.logFeatureToggle(ToolIds.PHOTO, "basic_edit", enabled)
        _uiState.update { it.copy(editEnabled = enabled) }
        recomputeResult()
    }

    fun rotateLeft() {
        AnalyticsManager.logUserAction(ToolIds.PHOTO, "rotate_left")
        _uiState.update { it.copy(rotationDeg = (it.rotationDeg - 90).mod(360)) }
        recomputeResult()
    }

    fun rotateRight() {
        AnalyticsManager.logUserAction(ToolIds.PHOTO, "rotate_right")
        _uiState.update { it.copy(rotationDeg = (it.rotationDeg + 90).mod(360)) }
        recomputeResult()
    }

    fun toggleFlipHorizontal() {
        AnalyticsManager.logUserAction(ToolIds.PHOTO, "flip_horizontal")
        _uiState.update { it.copy(flipHorizontal = !it.flipHorizontal) }
        recomputeResult()
    }

    fun toggleFlipVertical() {
        AnalyticsManager.logUserAction(ToolIds.PHOTO, "flip_vertical")
        _uiState.update { it.copy(flipVertical = !it.flipVertical) }
        recomputeResult()
    }

    private fun runSegmentationIfNeeded() {
        val state = _uiState.value
        val originalBitmap = state.originalBitmap ?: run {
            _uiState.update { it.copy(segmentedBitmap = null, isSegmenting = false) }
            return
        }
        if (!state.mattingEnabled) {
            _uiState.update { it.copy(segmentedBitmap = null, isSegmenting = false) }
            return
        }
        segmentJob?.cancel()
        segmentJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSegmenting = true) }
            val segmented = SegmentationUtils.segment(originalBitmap)
            _uiState.update { it.copy(segmentedBitmap = segmented, isSegmenting = false) }
            recomputeResult()
        }
    }

    private fun recomputeResult() {
        val state = _uiState.value
        val originalBitmap = state.originalBitmap ?: run {
            _uiState.update { it.copy(resultBitmap = null) }
            return
        }
        pipelineJob?.cancel()
        pipelineJob = viewModelScope.launch(Dispatchers.Default) {
            var temp: Bitmap = originalBitmap
            val maskBitmap = state.segmentedBitmap

            if (state.mattingEnabled && maskBitmap != null) {
                temp = maskBitmap
            }

            if (state.backgroundEnabled && state.mattingEnabled && state.mattingType == MattingType.TRANSPARENT) {
                temp = SegmentationUtils.changeBackground(temp, state.backgroundColor)
            }

            if (state.cropEnabled && state.selectedSizeKey != null) {
                var targetW = 0
                var targetH = 0
                if (state.selectedSizeKey == SegmentationUtils.SIZE_CUSTOM) {
                    if (state.customCropWidth > 0 && state.customCropHeight > 0) {
                        targetW = state.customCropWidth
                        targetH = state.customCropHeight
                    }
                } else {
                    val size = SegmentationUtils.idPhotoSizes[state.selectedSizeKey]
                    if (size != null && size.first > 0 && size.second > 0) {
                        targetW = size.first
                        targetH = size.second
                    }
                }
                if (targetW > 0 && targetH > 0) {
                    temp = if (state.smartCropEnabled) {
                        val faces = FaceDetectionUtils.detectFaces(temp)
                        FaceDetectionUtils.smartCrop(temp, targetW, targetH, faces)
                    } else {
                        SegmentationUtils.cropToSize(temp, targetW, targetH)
                    }
                }
            }

            if (state.beautyEnabled) {
                temp = BeautyUtils.applySmoothFilter(temp, state.beautyLevel)
            }

            if (state.editEnabled) {
                temp = applyEdit(temp, state.rotationDeg.toFloat(), state.flipHorizontal, state.flipVertical)
            }

            _uiState.update { it.copy(resultBitmap = temp) }
        }
    }

    private fun applyEdit(bitmap: Bitmap, rotate: Float, flipH: Boolean, flipV: Boolean): Bitmap {
        if (rotate == 0f && !flipH && !flipV) return bitmap
        val matrix = Matrix()
        matrix.postRotate(rotate)
        matrix.postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun backgroundColorLabel(color: Int): String = when (color) {
        android.graphics.Color.WHITE -> "white"
        android.graphics.Color.RED -> "red"
        android.graphics.Color.BLUE -> "blue"
        android.graphics.Color.TRANSPARENT -> "transparent"
        else -> "other"
    }
}
