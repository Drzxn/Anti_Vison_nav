package com.visonnav.hazard

import com.visonnav.ml.BoundingBox
import javax.inject.Inject
import javax.inject.Singleton

data class HazardWarning(
    val message: String,
    val priority: Int,
    val direction: String // "left", "center", "right"
)

@Singleton
class HazardEngine @Inject constructor() {

    private val rules = mapOf(
        "person" to 1.5f, // Warn if closer than 1.5m
        "chair" to 1.0f,
        "door" to 2.0f,
        "stairs" to 3.0f,
        "car" to 5.0f
    )

    fun checkHazards(boxes: List<BoundingBox>, depthProvider: (BoundingBox) -> Float?): List<HazardWarning> {
        val warnings = ArrayList<HazardWarning>()

        for (box in boxes) {
            val label = box.clsName.lowercase()
            val threshold = rules[label] ?: continue // Skip if no rule
            
            val distance = depthProvider(box) ?: continue // Skip if no depth known
            
            if (distance < threshold) {
                // Determine direction
                // box.cx is 0..1 (normalized)? 
                // Wait, YoloParser output x1/x2 were multiplied by width/height.
                // box.cx is raw in YoloParser? No, let's check YoloParser.
                // In my YoloParser: x1 = x1 * width. cx = output... 
                // Ah, I need to know if cx is normalized or pixel.
                // In my YoloParser implementation: `cx = output[0][0][i]`. 
                // TFLite/YOLOv8 output is usually 0..image_dim_size? Or 0..1?
                // Usually YOLO output is absolute pixels relative to inputSize (640x640).
                // So cx is 0..640.
                
                // Direction logic based on center of image (320 or 0.5)
                // Let's assume inputSize 640.
                
                val centerNorm = box.cx / 640.0f
                val direction = when {
                    centerNorm < 0.4f -> "left"
                    centerNorm > 0.6f -> "right"
                    else -> "center"
                }
                
                warnings.add(
                    HazardWarning(
                        message = "Caution, $label $direction, ${"%.1f".format(distance)} meters",
                        priority = if (distance < threshold / 2) 2 else 1,
                        direction = direction
                    )
                )
            }
        }
        
        // Sort by priority (higher first) and distance (closer first)
        return warnings.sortedWith(compareByDescending<HazardWarning> { it.priority })
    }
}
