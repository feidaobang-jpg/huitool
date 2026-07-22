package com.huitool.picdoc.ui.photo

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huitool.common.feature.PrintLayoutUtils
import com.huitool.common.feature.SegmentationUtils
import com.huitool.common.util.ImagePickerUtils
import com.huitool.common.util.ImageSaveUtils
import com.huitool.picdoc.AnalyticsManager
import com.huitool.picdoc.RatingDialog
import com.huitool.picdoc.R
import com.huitool.picdoc.model.ToolIds
import com.huitool.picdoc.AboutDialog
import com.huitool.picdoc.ui.common.PicDocTopBar
import com.huitool.picdoc.ui.common.VisualMediaPickers
import com.huitool.picdoc.ui.common.openPlayStore
import com.huitool.picdoc.ui.common.openWebPage
import com.huitool.picdoc.viewmodel.PhotoViewModel
import com.yalantis.ucrop.UCrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PhotoScreen(
    onBack: () -> Unit,
    photoViewModel: PhotoViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by photoViewModel.uiState.collectAsState()
    var showAboutDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var photoPreviewHeight by rememberSaveable { mutableStateOf(220f) }
    var photoFullScreen by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val sizes = SegmentationUtils.idPhotoSizes

    LaunchedEffect(Unit) {
        AnalyticsManager.logToolSelected(ToolIds.PHOTO)
    }

    BackHandler(enabled = photoFullScreen) {
        AnalyticsManager.logUserAction(ToolIds.PHOTO, "fullscreen_exit")
        photoFullScreen = false
    }

    val title = stringResource(R.string.tool_photo)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> photoViewModel.handleCameraResult(context, success) }

    val launchCamera = {
        photoViewModel.prepareCameraUri(context)
        photoViewModel.uiState.value.tempCameraUri?.let { uri ->
            takePictureLauncher.launch(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) launchCamera()
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            AnalyticsManager.logUserAction(ToolIds.PHOTO, "pick_album")
            coroutineScope.launch(Dispatchers.IO) {
                val bitmap = ImagePickerUtils.loadBitmapFromUri(context, uri)
                launch(Dispatchers.Main) {
                    if (bitmap != null) {
                        photoViewModel.setOriginalBitmap(bitmap)
                    } else {
                        Toast.makeText(context, context.getString(R.string.image_load_fail), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val uCropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            UCrop.getOutput(result.data ?: return@rememberLauncherForActivityResult)?.let { resultUri ->
                photoViewModel.setOriginalBitmap(ImagePickerUtils.loadBitmapFromUri(context, resultUri))
            }
        } else if (result.resultCode == UCrop.RESULT_ERROR) {
            val errorMessage = UCrop.getError(result.data ?: return@rememberLauncherForActivityResult)?.message
            Toast.makeText(context, errorMessage ?: context.getString(R.string.crop_error), Toast.LENGTH_SHORT).show()
        }
    }

    fun saveBitmapToCacheForCrop(bitmap: Bitmap): Uri {
        val file = File(context.cacheDir, "crop_source_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out) }
        return Uri.fromFile(file)
    }

    fun launchCrop() {
        val bitmap = uiState.originalBitmap ?: run {
            Toast.makeText(context, context.getString(R.string.please_select_image), Toast.LENGTH_SHORT).show()
            return
        }
        AnalyticsManager.logUserAction(ToolIds.PHOTO, "start_ucrop")
        val intent = UCrop.of(saveBitmapToCacheForCrop(bitmap), Uri.fromFile(File(context.cacheDir, "crop_dest_${System.currentTimeMillis()}.jpg")))
            .withOptions(UCrop.Options().apply {
                setCompressionFormat(Bitmap.CompressFormat.JPEG)
                setCompressionQuality(90)
                setFreeStyleCropEnabled(true)
            })
            .getIntent(context)
        uCropLauncher.launch(intent)
    }

    val isPhotoImmersive = photoFullScreen

    Scaffold(
        topBar = {
            if (!isPhotoImmersive) {
                PicDocTopBar(
                    title = title,
                    showBack = true,
                    onBack = onBack,
                    onRate = { showRatingDialog = true },
                    onAbout = { showAboutDialog = true }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isPhotoImmersive) PaddingValues(0.dp) else padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!photoFullScreen) {
                FilledTonalButton(
                    onClick = {
                        AnalyticsManager.logUserAction(ToolIds.PHOTO, "fullscreen_enter")
                        photoFullScreen = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.enter_fullscreen_preview)) }
            }

            val previewHeight = photoPreviewHeight.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
                    .background(Color(0xFFEEEEEE), RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                val displayBitmap = uiState.resultBitmap ?: uiState.originalBitmap
                if (displayBitmap != null) {
                    BoxWithConstraints(contentAlignment = Alignment.Center) {
                        val imageAspectRatio = displayBitmap.width.toFloat() / displayBitmap.height.toFloat()
                        val boxAspectRatio = maxWidth / maxHeight
                        val imageModifier = if (imageAspectRatio > boxAspectRatio) {
                            Modifier.width(maxWidth).aspectRatio(imageAspectRatio)
                        } else {
                            Modifier.height(maxHeight).aspectRatio(imageAspectRatio)
                        }
                        Image(
                            bitmap = displayBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = imageModifier,
                            contentScale = ContentScale.Fit
                        )
                    }
                    if (uiState.isSegmenting) CircularProgressIndicator()
                } else {
                    Text(stringResource(R.string.please_select_image), color = Color.Gray)
                }
            }

            Text(stringResource(R.string.workspace), style = MaterialTheme.typography.headlineSmall)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { pickImageLauncher.launch(VisualMediaPickers.imageOnly) }) {
                    Icon(Icons.Default.Image, null, modifier = Modifier.padding(end = 6.dp))
                    Text(stringResource(R.string.album))
                }
                Button(onClick = {
                    if (hasCameraPermission) launchCamera()
                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) {
                    Icon(Icons.Default.CameraAlt, null, modifier = Modifier.padding(end = 6.dp))
                    Text(stringResource(R.string.camera))
                }
                Button(onClick = { launchCrop() }) {
                    Icon(Icons.Default.Crop, null, modifier = Modifier.padding(end = 6.dp))
                    Text(stringResource(R.string.crop))
                }
            }

            PhotoIdControls(uiState, photoViewModel, sizes, context, photoPreviewHeight) { photoPreviewHeight = it }

            if (uiState.resultBitmap != null) {
                PhotoSaveControls(
                    uiState = uiState,
                    photoViewModel = photoViewModel,
                    showLayoutOption = true,
                    coroutineScope = coroutineScope,
                    context = context
                )
            }
        }
    }

    if (showRatingDialog) {
        RatingDialog(
            onDismiss = { showRatingDialog = false },
            onRate = { openPlayStore(context, context.packageName) }
        )
    }

    if (showAboutDialog) {
        AboutDialog(
            onDismiss = { showAboutDialog = false },
            onPrivacyClick = { openWebPage(context, context.getString(R.string.privacy_policy_url)) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PhotoIdControls(
    uiState: com.huitool.picdoc.viewmodel.PhotoUiState,
    viewModel: PhotoViewModel,
    sizes: Map<String, Pair<Int, Int>>,
    context: android.content.Context,
    photoPreviewHeight: Float,
    onPreviewHeightChange: (Float) -> Unit
) {
    Text(stringResource(R.string.preview_size_format, photoPreviewHeight.toInt()), style = MaterialTheme.typography.titleMedium)
    Slider(
        value = photoPreviewHeight,
        onValueChange = onPreviewHeightChange,
        onValueChangeFinished = {
            AnalyticsManager.logUserAction(ToolIds.PHOTO, "preview_height_set", photoPreviewHeight.toInt().toString())
        },
        valueRange = 180f..420f,
        modifier = Modifier.fillMaxWidth()
    )
    Text(stringResource(R.string.feature_switches), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        FilterChip(
            selected = uiState.mattingEnabled,
            onClick = { viewModel.setMattingEnabled(!uiState.mattingEnabled) },
            label = { Text(stringResource(R.string.feature_smart_matting)) }
        )
        FilterChip(
            selected = uiState.backgroundEnabled,
            onClick = { viewModel.setBackgroundEnabled(!uiState.backgroundEnabled) },
            label = { Text(stringResource(R.string.feature_background)) }
        )
        FilterChip(
            selected = uiState.cropEnabled,
            onClick = { viewModel.setCropEnabled(!uiState.cropEnabled) },
            label = { Text(stringResource(R.string.feature_crop)) }
        )
        FilterChip(
            selected = uiState.editEnabled,
            onClick = { viewModel.setEditEnabled(!uiState.editEnabled) },
            label = { Text(stringResource(R.string.feature_edit)) }
        )
        FilterChip(
            selected = uiState.beautyEnabled,
            onClick = { viewModel.setBeautyEnabled(!uiState.beautyEnabled) },
            label = { Text(stringResource(R.string.feature_beauty)) }
        )
    }

    if (uiState.cropEnabled) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.crop_size), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.smart_align), style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                Switch(
                    checked = uiState.smartCropEnabled,
                    onCheckedChange = { viewModel.setSmartCropEnabled(it) },
                    modifier = Modifier.scale(0.8f)
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            sizes.keys.forEach { key ->
                FilterChip(
                    selected = uiState.selectedSizeKey == key,
                    onClick = { viewModel.setSelectedSizeKey(key) },
                    label = { Text(getSizeDisplayLabel(key, context)) }
                )
            }
        }
        if (uiState.selectedSizeKey == SegmentationUtils.SIZE_CUSTOM) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                OutlinedTextField(
                    value = if (uiState.customCropWidth > 0) uiState.customCropWidth.toString() else "",
                    onValueChange = { viewModel.setCustomCropSize(it.toIntOrNull() ?: 0, uiState.customCropHeight) },
                    label = { Text(stringResource(R.string.custom_width_px)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                Text("x")
                OutlinedTextField(
                    value = if (uiState.customCropHeight > 0) uiState.customCropHeight.toString() else "",
                    onValueChange = { viewModel.setCustomCropSize(uiState.customCropWidth, it.toIntOrNull() ?: 0) },
                    label = { Text(stringResource(R.string.custom_height_px)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (uiState.backgroundEnabled) {
        Text(stringResource(R.string.background_color), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(
                Color.White to android.graphics.Color.WHITE,
                Color.Red to android.graphics.Color.RED,
                Color.Blue to android.graphics.Color.BLUE,
                Color.Transparent to android.graphics.Color.TRANSPARENT
            ).forEach { (composeColor, androidColor) ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(composeColor)
                        .border(
                            width = if (uiState.backgroundColor == androidColor) 2.dp else 1.dp,
                            color = if (uiState.backgroundColor == androidColor) MaterialTheme.colorScheme.primary else Color.Gray,
                            shape = CircleShape
                        )
                        .clickable { viewModel.setBackgroundColor(androidColor) }
                )
            }
        }
    }

    if (uiState.editEnabled) PhotoEditControls(uiState, viewModel)
    if (uiState.beautyEnabled) {
        Text(stringResource(R.string.beauty_level), style = MaterialTheme.typography.titleMedium)
        Slider(
            value = uiState.beautyLevel,
            onValueChange = { viewModel.setBeautyLevel(it) },
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoEditControls(uiState: com.huitool.picdoc.viewmodel.PhotoUiState, viewModel: PhotoViewModel) {
    if (uiState.originalBitmap == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.feature_edit), style = MaterialTheme.typography.titleMedium)
        Switch(checked = uiState.editEnabled, onCheckedChange = { viewModel.setEditEnabled(it) })
    }
    if (uiState.editEnabled) {
        Text(stringResource(R.string.rotate_and_flip), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = { viewModel.rotateLeft() }) {
                Icon(Icons.Filled.RotateLeft, contentDescription = stringResource(R.string.rotate_left_desc))
            }
            IconButton(onClick = { viewModel.rotateRight() }) {
                Icon(Icons.Filled.RotateRight, contentDescription = stringResource(R.string.rotate_right_desc))
            }
            IconButton(onClick = { viewModel.toggleFlipHorizontal() }) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = stringResource(R.string.flip_horizontal_desc))
            }
            IconButton(onClick = { viewModel.toggleFlipVertical() }) {
                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.flip_vertical_desc))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoSaveControls(
    uiState: com.huitool.picdoc.viewmodel.PhotoUiState,
    photoViewModel: PhotoViewModel,
    showLayoutOption: Boolean,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.limit_file_size), modifier = Modifier.weight(1f))
        Switch(
            checked = uiState.limitSaveSizeEnabled,
            onCheckedChange = { photoViewModel.setLimitSaveSizeEnabled(it) }
        )
    }
    if (uiState.limitSaveSizeEnabled) {
        OutlinedTextField(
            value = if (uiState.targetSizeKb > 0) uiState.targetSizeKb.toString() else "",
            onValueChange = { photoViewModel.setTargetSizeKb((it.toIntOrNull() ?: 0).coerceAtLeast(0)) },
            label = { Text(stringResource(R.string.target_size_kb)) },
            supportingText = { Text(stringResource(R.string.target_size_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )
    }

    Button(
        onClick = {
            photoViewModel.setIsSaving(true)
            coroutineScope.launch(Dispatchers.IO) {
                val success = ImageSaveUtils.saveBitmapToGallery(
                    context,
                    uiState.resultBitmap!!,
                    targetSizeKb = if (uiState.limitSaveSizeEnabled) uiState.targetSizeKb else 0
                )
                launch(Dispatchers.Main) {
                    photoViewModel.setIsSaving(false)
                    Toast.makeText(
                        context,
                        if (success) context.getString(R.string.saved_to_gallery) else context.getString(R.string.save_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                    if (success) AnalyticsManager.logUserAction(ToolIds.PHOTO, "save_gallery")
                }
            }
        },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        enabled = !uiState.isSaving
    ) {
        if (uiState.isSaving) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
        } else {
            Text(stringResource(R.string.save_image))
        }
    }

    if (showLayoutOption) {
        Button(
            onClick = {
                photoViewModel.setIsSaving(true)
                coroutineScope.launch(Dispatchers.IO) {
                    val success = try {
                        val layoutBitmap = PrintLayoutUtils.generate4x6Layout(uiState.resultBitmap!!)
                        ImageSaveUtils.saveBitmapToGallery(context, layoutBitmap)
                    } catch (_: Exception) {
                        false
                    }
                    launch(Dispatchers.Main) {
                        photoViewModel.setIsSaving(false)
                        Toast.makeText(
                            context,
                            if (success) context.getString(R.string.save_layout_success) else context.getString(R.string.save_failed),
                            Toast.LENGTH_SHORT
                        ).show()
                        if (success) AnalyticsManager.logUserAction(ToolIds.PHOTO, "save_layout_4x6")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !uiState.isSaving
        ) {
            Text(stringResource(R.string.save_as_4x6_layout))
        }
    }
}

private fun getSizeDisplayLabel(sizeKey: String, context: android.content.Context): String {
    val resId = when (sizeKey) {
        SegmentationUtils.SIZE_1_INCH -> R.string.size_label_1_inch
        SegmentationUtils.SIZE_2_INCH -> R.string.size_label_2_inch
        SegmentationUtils.SIZE_SMALL_1_INCH -> R.string.size_label_small_1_inch
        SegmentationUtils.SIZE_LARGE_1_INCH -> R.string.size_label_large_1_inch
        SegmentationUtils.SIZE_SMALL_2_INCH -> R.string.size_label_small_2_inch
        SegmentationUtils.SIZE_LARGE_2_INCH -> R.string.size_label_large_2_inch
        SegmentationUtils.SIZE_US_VISA_PASSPORT -> R.string.size_label_us_visa_passport
        SegmentationUtils.SIZE_JAPAN_VISA -> R.string.size_label_japan_visa
        SegmentationUtils.SIZE_SCHENGEN_VISA -> R.string.size_label_schengen_visa
        SegmentationUtils.SIZE_CHINA_ID_CARD -> R.string.size_label_china_id_card
        SegmentationUtils.SIZE_CUSTOM -> R.string.size_label_custom
        else -> null
    }
    return if (resId != null) context.getString(resId) else sizeKey
}
