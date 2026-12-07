package com.example.donasdondonnet.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.donasdondonnet.R
import com.example.donasdondonnet.core.camera.PhotoCaptureManager
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private enum class CameraPermission { UNKNOWN, GRANTED, DENIED }

/**
 * Cámara a pantalla completa para tomar una foto (producto nuevo o evidencia de entrega).
 * Pide el permiso de cámara; si se rechaza explica para qué es y ofrece abrir Ajustes.
 * Libera la cámara al cerrarse.
 *
 * @param onPhotoTaken recibe la URI content:// de la foto guardada.
 */
@Composable
fun CameraCaptureDialog(
    title: String,
    onPhotoTaken: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    photoCaptureManager: PhotoCaptureManager = koinInject(),
) {
    val context = LocalContext.current
    var permission by remember {
        mutableStateOf(
            if (photoCaptureManager.hasCameraPermission()) CameraPermission.GRANTED else CameraPermission.UNKNOWN,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permission = if (granted) CameraPermission.GRANTED else CameraPermission.DENIED
    }

    LaunchedEffect(Unit) {
        if (permission == CameraPermission.UNKNOWN) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Si el usuario regresa de Ajustes con el permiso activado, abrimos la cámara.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (permission == CameraPermission.DENIED && photoCaptureManager.hasCameraPermission()) {
            permission = CameraPermission.GRANTED
        }
    }

    when (permission) {
        CameraPermission.GRANTED -> CameraPreviewDialog(
            title = title,
            photoCaptureManager = photoCaptureManager,
            onPhotoTaken = onPhotoTaken,
            onDismiss = onDismiss,
            modifier = modifier,
        )

        CameraPermission.DENIED -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = stringResource(R.string.camera_permission_title)) },
            text = { Text(text = stringResource(R.string.camera_permission_rationale)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                ) {
                    Text(text = stringResource(R.string.camera_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.camera_cancel))
                }
            },
        )

        CameraPermission.UNKNOWN -> Unit // Esperando la respuesta del diálogo del sistema.
    }
}

@Composable
private fun CameraPreviewDialog(
    title: String,
    photoCaptureManager: PhotoCaptureManager,
    onPhotoTaken: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var isCapturing by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }

    DisposableEffect(lifecycleOwner) {
        photoCaptureManager.bind(lifecycleOwner, previewView) { hasError = true }
        onDispose { photoCaptureManager.unbind() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.scrim,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )

                // Encabezado sobre una "píldora" con fondo propio para que se lea sobre cualquier imagen.
                Surface(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(end = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.camera_close_cd),
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 32.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (hasError) {
                        Text(
                            text = stringResource(R.string.camera_error),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                    FilledIconButton(
                        onClick = {
                            if (isCapturing) return@FilledIconButton
                            isCapturing = true
                            hasError = false
                            scope.launch {
                                photoCaptureManager.takePhoto()
                                    .onSuccess { uri -> onPhotoTaken(uri) }
                                    .onFailure { hasError = true }
                                isCapturing = false
                            }
                        },
                        enabled = !isCapturing,
                        modifier = Modifier.size(76.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 3.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = stringResource(R.string.camera_capture_cd),
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
