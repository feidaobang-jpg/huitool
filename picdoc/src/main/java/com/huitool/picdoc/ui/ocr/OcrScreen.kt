package com.huitool.picdoc.ui.ocr

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.huitool.picdoc.ui.common.VisualMediaPickers
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huitool.picdoc.AnalyticsManager
import com.huitool.picdoc.RatingDialog
import com.huitool.picdoc.R
import com.huitool.picdoc.model.ToolIds
import com.huitool.picdoc.AboutDialog
import com.huitool.picdoc.ui.common.PicDocTopBar
import com.huitool.picdoc.ui.common.openPlayStore
import com.huitool.picdoc.ui.common.openWebPage
import com.huitool.picdoc.viewmodel.OcrViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OcrScreen(
    onBack: () -> Unit,
    ocrViewModel: OcrViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by ocrViewModel.uiState.collectAsState()
    var showAboutDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AnalyticsManager.logToolSelected(ToolIds.OCR)
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> ocrViewModel.handleCameraResult(context, success) }

    val launchCamera = {
        val uri = ocrViewModel.prepareCameraUri(context)
        takePictureLauncher.launch(uri)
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
            AnalyticsManager.logUserAction(ToolIds.OCR, "pick_album")
            ocrViewModel.loadImageFromUri(context, uri)
        }
    }

    Scaffold(
        topBar = {
            PicDocTopBar(
                title = stringResource(R.string.tool_ocr),
                showBack = true,
                onBack = onBack,
                onRate = { showRatingDialog = true },
                onAbout = { showAboutDialog = true }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(Color(0xFFEEEEEE), RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bitmap = uiState.imageBitmap
                if (bitmap != null) {
                    BoxWithConstraints(contentAlignment = Alignment.Center) {
                        val imageAspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
                        val boxAspectRatio = maxWidth / maxHeight
                        val imageModifier = if (imageAspectRatio > boxAspectRatio) {
                            Modifier.width(maxWidth).aspectRatio(imageAspectRatio)
                        } else {
                            Modifier.height(maxHeight).aspectRatio(imageAspectRatio)
                        }
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = imageModifier,
                            contentScale = ContentScale.Fit
                        )
                    }
                    if (uiState.isOcrProcessing) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Text(
                                stringResource(R.string.ocr_recognizing),
                                modifier = Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                    }
                } else {
                    Text(stringResource(R.string.please_select_image), color = Color.Gray)
                }
            }

            Text(stringResource(R.string.workspace), style = MaterialTheme.typography.headlineSmall)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { pickImageLauncher.launch(VisualMediaPickers.imageOnly) }) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text(stringResource(R.string.album))
                }
                Button(onClick = {
                    if (hasCameraPermission) launchCamera()
                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text(stringResource(R.string.camera))
                }
            }

            uiState.ocrErrorMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            uiState.ocrResult?.let { result ->
                if (!uiState.isOcrProcessing && result.text.isBlank()) {
                    Text(
                        stringResource(R.string.no_text_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                } else if (result.text.isNotBlank() && !result.text.startsWith("Recognition failed")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.ocr_result), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.ocr_stats, result.charCount, result.lineCount, result.blockCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        FilledTonalButton(
                            onClick = { ocrViewModel.copyAll(context) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                            Text(stringResource(R.string.copy_all))
                        }
                    }
                    val consumeAllScroll = remember {
                        object : NestedScrollConnection {
                            override fun onPreScroll(available: Offset, source: NestedScrollSource) = available
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .nestedScroll(consumeAllScroll)
                            .padding(12.dp)
                    ) {
                        SelectionContainer {
                            Text(result.text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { ocrViewModel.exportOcrText(context, "DOCX") },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.extract_to_docx)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { ocrViewModel.exportOcrText(context, "TXT") },
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.extract_plain_text)) }
                        Button(
                            onClick = { ocrViewModel.exportOcrText(context, "DOC") },
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.extract_to_word)) }
                        Button(
                            onClick = { ocrViewModel.exportOcrText(context, "CSV") },
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.extract_to_excel)) }
                    }
                }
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
            onPrivacyClick = {
                openWebPage(context, context.getString(R.string.privacy_policy_url))
            }
        )
    }
}
