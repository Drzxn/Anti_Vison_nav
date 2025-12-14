package com.visonnav.ml

import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.ImageProxy
import com.visonnav.audio.AudioFeedbackManager
import com.visonnav.depth.DepthEstimator
import com.visonnav.hazard.HazardEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DetectionPipeline @Inject constructor(
    private val objectDetector: ObjectDetector,
    private val hazardEngine: HazardEngine,
    private val depthEstimator: DepthEstimator,
    private val audioManager: AudioFeedbackManager
) {

    private val _detections = MutableStateFlow<List<BoundingBox>>(emptyList())
    val detections: StateFlow<List<BoundingBox>> = _detections
    
    // Scope for background work (hazards/audio)
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun processImage(imageProxy: ImageProxy) {
        val bitmap = imageProxy.toBitmap()
        if (bitmap != null) {
            
            // 1. Detect
            val boxes = objectDetector.detect(bitmap)
            
            // 2. Update UI State
            scope.launch {
                _detections.emit(boxes)
                
                // 3. Hazards (Background friendly check)
                // TODO: If ARCore is available in UI, we might get depth.
                // Here we just check without depth or use box size heuristics.
                // Since DepthEstimator currently requires AR Frame, and we don't have it here...
                // We pass a dummy provider or try to integrate heuristics later.
                
                val warnings = hazardEngine.checkHazards(boxes) { box ->
                    // Fallback depth based on "known" object width?
                    // Approx: distance = (focal_len * real_width) / pixel_width
                    // Assume focal length ~ 1.2 * image_width (standard mobile)
                    // Real width: Person ~ 0.5m.
                    
                    val estimatedFocal = bitmap.width * 1.2f 
                    val realWidth = 0.5f // meters
                    val pixelWidth = box.w * bitmap.width
                    
                    if (pixelWidth > 0) {
                         (estimatedFocal * realWidth) / pixelWidth
                    } else {
                        null
                    }
                }
                
                if (warnings.isNotEmpty()) {
                    audioManager.speak(warnings[0].message)
                }
            }
        }
        imageProxy.close()
    }
}
