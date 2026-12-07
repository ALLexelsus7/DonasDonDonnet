package com.example.donasdondonnet.core.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Bloque 4: toma fotos con CameraX y las guarda en filesDir/photos.
 * Las entrega como URI content:// del FileProvider (sirve para Coil y para compartir la foto).
 *
 * Uso: [bind] al mostrar la vista previa, [takePhoto] al presionar el obturador y [unbind] al cerrar,
 * para liberar la cámara.
 */
class PhotoCaptureManager(private val context: Context) {

    private val authority = "${context.packageName}.fileprovider"
    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    /** Vincula vista previa + captura al ciclo de vida. Usa la cámara trasera si existe. */
    fun bind(lifecycleOwner: LifecycleOwner, previewView: PreviewView, onError: (Throwable) -> Unit) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(1280, 960),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                                ),
                            )
                            .build(),
                    )
                    .build()
                val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                cameraProvider = provider
                imageCapture = capture
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo abrir la cámara", e)
                onError(e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    /** Libera la cámara (llamar al cerrar la vista previa). */
    fun unbind() {
        cameraProvider?.unbindAll()
        cameraProvider = null
        imageCapture = null
    }

    /** Toma la foto y devuelve su URI content://. */
    suspend fun takePhoto(): Result<String> {
        val capture = imageCapture
            ?: return Result.failure(IllegalStateException("La cámara no está lista"))
        val file = File(photosDir(), "IMG_${UUID.randomUUID()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        return suspendCancellableCoroutine { continuation ->
            capture.takePicture(
                options,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        val uri = FileProvider.getUriForFile(context, authority, file).toString()
                        if (continuation.isActive) continuation.resume(Result.success(uri))
                    }

                    override fun onError(exception: ImageCaptureException) {
                        file.delete()
                        if (continuation.isActive) continuation.resume(Result.failure(exception))
                    }
                },
            )
        }
    }

    /** Borra una foto tomada por esta app (por ejemplo, al cambiarla antes de guardar). */
    fun deletePhoto(uri: String?) {
        val parsed = uri?.let(Uri::parse) ?: return
        if (parsed.authority != authority) return
        val name = parsed.lastPathSegment ?: return
        File(photosDir(), name).takeIf { it.exists() }?.delete()
    }

    private fun photosDir(): File = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }

    private companion object {
        const val TAG = "PhotoCaptureManager"
        const val PHOTOS_DIR = "photos" // Debe coincidir con res/xml/file_paths.xml
    }
}
