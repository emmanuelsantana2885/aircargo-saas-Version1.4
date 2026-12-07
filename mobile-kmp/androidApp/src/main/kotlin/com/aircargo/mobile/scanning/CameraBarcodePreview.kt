package com.aircargo.mobile.scanning

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aircargo.mobile.R
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage

// `proxy.image` está marcado como experimental por CameraX: se acepta el opt-in de forma explícita.
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun CameraBarcodePreview(onCodeDetected: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentCallback by rememberUpdatedState(onCodeDetected)
    val permissionDeniedMessage = stringResource(R.string.camera_permission_denied)
    val unavailableMessage = stringResource(R.string.camera_unavailable)
    val enableCameraLabel = stringResource(R.string.camera_enable)
    val readErrorMessage = stringResource(R.string.camera_error_read)
    val startErrorMessage = stringResource(R.string.camera_error_start)
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) cameraError = permissionDeniedMessage
    }

    if (!hasCameraPermission) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                cameraError ?: unavailableMessage,
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text(enableCameraLabel)
            }
        }
        return
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
    )
    cameraError?.let {
        Text(
            it,
            modifier = Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.error,
        )
    }

    DisposableEffect(lifecycleOwner, hasCameraPermission) {
        val executor = ContextCompat.getMainExecutor(context)
        val scanner = BarcodeScanning.getClient()
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var cameraProvider: ProcessCameraProvider? = null
        var imageAnalysis: ImageAnalysis? = null
        var processingFrame = false
        var lastCode: String? = null
        var lastCodeAt = 0L
        cameraError = null

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider
                val preview = Preview.Builder().build().apply {
                    setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                imageAnalysis = analysis
                analysis.setAnalyzer(executor) { proxy ->
                    if (processingFrame) {
                        proxy.close()
                    } else {
                        val mediaImage = proxy.image
                        if (mediaImage == null) {
                            proxy.close()
                        } else {
                            processingFrame = true
                            val image = InputImage.fromMediaImage(
                                mediaImage,
                                proxy.imageInfo.rotationDegrees,
                            )
                            scanner.process(image)
                                .addOnSuccessListener { barcodes ->
                                    val value = barcodes.firstNotNullOfOrNull { barcode ->
                                        barcode.rawValue?.trim()?.takeIf(String::isNotEmpty)
                                    }
                                    if (value != null) {
                                        val now = System.currentTimeMillis()
                                        if (value != lastCode || now - lastCodeAt >= SCAN_DEBOUNCE_MILLIS) {
                                            lastCode = value
                                            lastCodeAt = now
                                            currentCallback(value)
                                        }
                                    }
                                }
                                .addOnFailureListener { error ->
                                    cameraError = error.message ?: readErrorMessage
                                }
                                .addOnCompleteListener {
                                    processingFrame = false
                                    proxy.close()
                                }
                        }
                    }
                }
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis,
                )
            } catch (error: Exception) {
                cameraError = error.message ?: startErrorMessage
            }
        }, executor)

        onDispose {
            imageAnalysis?.clearAnalyzer()
            cameraProvider?.unbindAll()
            scanner.close()
        }
    }
}

private const val SCAN_DEBOUNCE_MILLIS = 1_500L