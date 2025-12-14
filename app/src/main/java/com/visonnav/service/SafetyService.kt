package com.visonnav.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.visonnav.R
import com.visonnav.audio.AudioFeedbackManager
import com.visonnav.camera.CameraManager
import com.visonnav.depth.DepthEstimator
import com.visonnav.hazard.HazardEngine
import com.visonnav.hazard.HazardWarning
import com.visonnav.ml.BoundingBox
import com.visonnav.ml.ObjectDetector
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SafetyService : LifecycleService() {

    @Inject lateinit var cameraManager: CameraManager
    @Inject lateinit var detectionPipeline: DetectionPipeline
    @Inject lateinit var audioManager: AudioFeedbackManager

    companion object {
        var isRunning = false
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundService()
        isRunning = true
        startCameraPipeline()
    }

    private fun startForegroundService() {
        val channelId = "safety_channel"
        val channelName = "Safety Service"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("VisionNav Safety Active")
            .setContentText("Monitoring hazards...")
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
            
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA)
        } else {
            startForeground(1, notification)
        }
    }

    private fun startCameraPipeline() {
        val analyzer = ImageAnalysis.Analyzer { imageProxy ->
            detectionPipeline.processImage(imageProxy)
        }
        cameraManager.startCamera(this, null, analyzer)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        audioManager.shutdown()
    }
}
