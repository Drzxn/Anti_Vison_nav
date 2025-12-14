package com.visonnav.depth

import android.media.Image
import android.util.Log
import com.google.ar.core.Frame
import com.google.ar.core.exceptions.NotYetAvailableException
import java.nio.ShortBuffer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DepthEstimator @Inject constructor() {

    // Retrieve depth at a specific screen point (normalized 0..1)
    fun getDistance(frame: Frame, x: Float, y: Float, screenWidth: Int, screenHeight: Int): Float? {
        try {
            val depthImage = frame.acquireDepthImage16Bits() // Returns depth in millimeters
            
            // Image coordinates
            val depthWidth = depthImage.width
            val depthHeight = depthImage.height
            
            // Map screen coords to depth image coords
            // NOTE: This assumes full screen AR preview. CameraX preview might differ in aspect ratio.
            // For Phase 1, we assume simple scaling.
            val imageX = (x * depthWidth).toInt().coerceIn(0, depthWidth - 1)
            val imageY = (y * depthHeight).toInt().coerceIn(0, depthHeight - 1)
            
            val planes = depthImage.planes
            if (planes.isEmpty()) {
                depthImage.close()
                return null
            }
            
            val buffer: ShortBuffer = planes[0].buffer.asShortBuffer()
            val index = imageY * depthWidth + imageX
            val depthSample = buffer.get(index)
            
            depthImage.close()
            
            // Convert to meters
            val distanceMeters = (depthSample.toInt() and 0xFFFF) / 1000.0f
            
            // Clamp noisy values (e.g. 0 or too far)
            if (distanceMeters <= 0.0f || distanceMeters > 5.0f) {
                return null
            }
            
            return distanceMeters
            
        } catch (e: NotYetAvailableException) {
            return null
        } catch (e: Exception) {
            Log.e("DepthEstimator", "Error getting depth", e)
            return null
        }
    }
}
