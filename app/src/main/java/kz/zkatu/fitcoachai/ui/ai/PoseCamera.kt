package kz.zkatu.fitcoachai.ui.ai

import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kz.zkatu.fitcoachai.ai.PoseFrame
import kz.zkatu.fitcoachai.ai.PoseLandmarkPoint
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Owns the CameraX and ML Kit lifecycle for the composable camera surface. */
class PoseCameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val useFrontCamera: Boolean,
    private val onFrame: (PoseFrame) -> Unit,
    private val onError: (String) -> Unit
) {
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build()
    )
    private var provider: ProcessCameraProvider? = null

    fun start() {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                provider = future.get().also { cameraProvider ->
                    cameraProvider.unbindAll()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .setTargetResolution(Size(1280, 720))
                        .build()
                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val rotation = imageProxy.imageInfo.rotationDegrees
                        val image = InputImage.fromMediaImage(mediaImage, rotation)
                        detector.process(image)
                            .addOnSuccessListener { pose ->
                                val rotated = rotation == 90 || rotation == 270
                                onFrame(
                                    PoseFrame(
                                        imageWidth = if (rotated) imageProxy.height else imageProxy.width,
                                        imageHeight = if (rotated) imageProxy.width else imageProxy.height,
                                        isFrontCamera = useFrontCamera,
                                        landmarks = pose.allPoseLandmarks.map { landmark ->
                                            PoseLandmarkPoint(
                                                type = landmark.landmarkType,
                                                x = landmark.position.x,
                                                y = landmark.position.y,
                                                confidence = landmark.inFrameLikelihood
                                            )
                                        }
                                    )
                                )
                            }
                            .addOnFailureListener { error -> onError(error.localizedMessage ?: "Не удалось обработать кадр") }
                            .addOnCompleteListener { imageProxy.close() }
                    }
                    previewView.scaleType = PreviewView.ScaleType.FIT_CENTER
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }
            } catch (error: Exception) {
                onError(error.localizedMessage ?: "Камера недоступна")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        provider?.unbindAll()
        detector.close()
        cameraExecutor.shutdown()
    }
}
