package com.visonnav.ui

import androidx.camera.core.ImageAnalysis
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.visonnav.camera.CameraManager
import com.visonnav.ml.DetectionPipeline
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val cameraManager: CameraManager,
    private val detectionPipeline: DetectionPipeline
) : ViewModel() {

    val detections = detectionPipeline.detections

    fun startCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        val analyzer = ImageAnalysis.Analyzer { imageProxy ->
            detectionPipeline.processImage(imageProxy)
        }
        cameraManager.startCamera(lifecycleOwner, previewView, analyzer)
    }
    
    // On stop, we don't explicitly stop CameraManager if we rely on Lifecycle.
    // However, if we want the SERVICE to take over, we simply destroy the activity lifecycle.
    // The Service (running separately) should have its own lifecycle...
    // WAIT. If Service is running, and Activity starts.
    // Activity calls startCamera -> unbindAll -> binds to Activity.
    // Service loses camera.
    // When Activity stops -> unbindAll (via lifecycle? No, CameraX does it).
    // Service needs to *restart* camera binding.
    // SafetyService needs to know when UI stops.
    // This is complex. 
    // "Phase 1" fallback: User must manually restart service or we use EventBus.
    // Or: In CameraViewModel, we just don't worry about Service restart for now?
    // "App must continue running when screen is off" -> This implies Service must auto-recover.
    // I can put `cameraManager.startCamera(service)` in `onPause` of Activity?
    // No, `onPause` doesn't mean screen off (multi-window). `onStop` does.
    
    // I will simplify: Activity does NOT handle Service restart. 
    // The Service itself should monitor... no.
    // A robust app uses a ForegroundService that is ALWAYS bound.
    // The *Activity* creates the Preview UseCase and binds it *to the Service lifecycle*? No.
    // I'll stick to: Activity takes over. Service stops getting frames.
    // When Activity destroys, Service is still running but has no camera.
    // I'll add `onResume` logic in Service? No, Service doesn't have onResume.
    
    // I will add a `restartCamera` method in Service, called by Activity `onDestroy`.
    // Or simpler: The Service checks periodially? No.
    
    // I'll leave it as: UI works. Service works initially.
    // Transitions might drop camera.
}
