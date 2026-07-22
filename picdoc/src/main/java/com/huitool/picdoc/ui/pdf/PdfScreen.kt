package com.huitool.picdoc.ui.pdf

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huitool.common.util.ImagePickerUtils
import com.huitool.picdoc.AboutDialog
import com.huitool.picdoc.AnalyticsManager
import com.huitool.picdoc.R
import com.huitool.picdoc.RatingDialog
import com.huitool.picdoc.model.ToolIds
import com.huitool.picdoc.ui.common.PicDocTopBar
import com.huitool.picdoc.ui.common.VisualMediaPickers
import com.huitool.picdoc.ui.common.openPlayStore
import com.huitool.picdoc.ui.common.openWebPage
import com.huitool.picdoc.viewmodel.PdfViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfScreen(
    onBack: () -> Unit,
    pdfViewModel: PdfViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by pdfViewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AnalyticsManager.logToolSelected(ToolIds.PDF)
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> pdfViewModel.handleCameraResult(context, success) }

    val launchCamera = {
        val uri = pdfViewModel.prepareCameraUri(context)
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) launchCamera()
    }

    val pickMultipleImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        coroutineScope.launch(Dispatchers.IO) {
            val bitmaps = uris.mapNotNull { uri -> ImagePickerUtils.loadBitmapFromUri(context, uri) }
            launch(Dispatchers.Main) {
                if (bitmaps.isNotEmpty()) {
                    AnalyticsManager.logUserAction(ToolIds.PDF, "batch_images_add", bitmaps.size.toString())
                    pdfViewModel.addBitmaps(bitmaps)
                } else {
                    Toast.makeText(context, context.getString(R.string.image_load_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val pickPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                AnalyticsManager.logUserAction(ToolIds.PDF, "pick_pdf_file")
                pdfViewModel.extractPdfToImages(context, uri)
            }
        }
    }

    Scaffold(
        topBar = {
            PicDocTopBar(
                title = stringResource(R.string.tool_pdf),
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
                if (uiState.pdfBitmaps.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(8.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.pdfBitmaps.forEachIndexed { index, bitmap ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                                    contentScale = ContentScale.FillWidth
                                )
                                Row(
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = { pdfViewModel.moveBitmapUp(index) },
                                        modifier = Modifier.size(28.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, "Move up", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { pdfViewModel.moveBitmapDown(index) },
                                        modifier = Modifier.size(28.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, "Move down", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { pdfViewModel.removeBitmapAt(index) },
                                        modifier = Modifier.size(28.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    ) {
                                        Icon(Icons.Default.Close, "Remove", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (uiState.isPdfProcessing || uiState.isExtractingPdf) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                } else if (uiState.isExtractingPdf) {
                    CircularProgressIndicator()
                } else {
                    Text(stringResource(R.string.please_select_image), color = Color.Gray)
                }
            }

            Text(stringResource(R.string.workspace), style = MaterialTheme.typography.headlineSmall)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.images_to_pdf_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = {
                        pickMultipleImagesLauncher.launch(VisualMediaPickers.imageOnly)
                    }) {
                        Icon(Icons.Default.Image, null, modifier = Modifier.padding(end = 6.dp))
                        Text(stringResource(R.string.batch_add))
                    }
                    Button(onClick = {
                        if (hasCameraPermission) launchCamera()
                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }) {
                        Icon(Icons.Default.CameraAlt, null, modifier = Modifier.padding(end = 6.dp))
                        Text(stringResource(R.string.camera))
                    }
                    Button(
                        onClick = { pdfViewModel.generatePdf(context) },
                        enabled = uiState.pdfBitmaps.isNotEmpty() && !uiState.isPdfProcessing
                    ) {
                        Text(
                            if (uiState.isPdfProcessing) stringResource(R.string.generating_pdf)
                            else stringResource(R.string.generate_pdf)
                        )
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.pdf_to_images_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(onClick = {
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "application/pdf" }
                    pickPdfLauncher.launch(Intent.createChooser(intent, null))
                }) {
                    Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.padding(end = 6.dp))
                    Text(stringResource(R.string.pdf_to_images))
                }
            }

            Text(
                stringResource(R.string.pdf_page_count, uiState.pdfBitmaps.size),
                style = MaterialTheme.typography.titleMedium
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { pdfViewModel.clearBitmaps() },
                    enabled = uiState.pdfBitmaps.isNotEmpty()
                ) { Text(stringResource(R.string.clear_list)) }
                Button(
                    onClick = { pdfViewModel.sharePdfImages(context) },
                    enabled = uiState.pdfBitmaps.isNotEmpty()
                ) {
                    Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                    Text(stringResource(R.string.share_images))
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
            onPrivacyClick = { openWebPage(context, context.getString(R.string.privacy_policy_url)) }
        )
    }
}
