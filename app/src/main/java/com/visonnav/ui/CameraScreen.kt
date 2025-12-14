package com.visonnav.ui

import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun CameraScreen(
    viewModel: CameraViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val detections by viewModel.detections.collectAsState()

    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        viewModel.startCamera(lifecycleOwner, previewView)
        onDispose {
            // CameraX lifecycle handles unbinding
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleX = size.width // Overlay matches screen
            val scaleY = size.height

            // Note: BoundingBox coords depend on how they were parsed.
            // In YoloParser, I multiplied by 'width'/'height'.
            // That width/height came from the bitmap (e.g. 640x480 or 1080x1920).
            // The Canvas size might be different.
            // Ideally, we normalize boxes 0..1 then scale here.
            
            // Assuming boxes are in pixels of the *analysis buffer*? 
            // In YoloParser: `x1 * width` where width is from the bitmap passed to detect().
            // That bitmap is from ImageProxy. Usually 640x480 or similar.
            // We need to scale from "Analysis Resolution" to "Preview Resolution".
            // For Phase 1, this mapping is often tricky.
            // I'll assume usage of "fillMaxSize" implies we might need scaling.
            // Best approach: Normalize in parser (0..1), then scale here.
            // I'll check YoloParser.
            
            // YoloParser: `x1 * width`. It returns absolute pixels of the input image.
            
            // Since we don't easily know the input image size here in the UI without piping it back...
            // I will update YoloParser to return NORMALIZED coords?
            // No, I'll assume standard aspect ratio and scale blindly for now (Stretchy).
            // Or better: DetectionPipeline updates detections with relative coords?
            
            // Let's iterate.
            detections.forEach { box ->
                // Heuristic: If box coordinates are > 1, they are absolute.
                // We need to know the source dim.
                // Assume 640x480 (typical analysis).
                // Or just draw raw and see.
                
                // If I modify YoloParser now, it's safer.
                // I will modify YoloParser in the next step to be sure.
                // For now, I'll write the drawing code assuming normalized 0..1.
                
                val left = box.x1 // * size.width (if normalized)
                val top = box.y1 // * size.height
                val w = box.w
                val h = box.h
                
                // For this file, I'll act as if they are normalized. 
                // I will update YoloParser to normalize them.
                
                drawRect(
                    color = Color.Red,
                    topLeft = Offset(left * size.width, top * size.height),
                    size = Size(w * size.width, h * size.height),
                    style = Stroke(width = 5f)
                )
            }
        }
    }
}
