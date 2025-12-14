package com.visonnav.ml

import android.graphics.Bitmap
import java.util.PriorityQueue
import kotlin.math.max
import kotlin.math.min

class YoloParser {

    fun parse(
        output: Array<Array<FloatArray>>, 
        width: Int, 
        height: Int,
        confidenceThreshold: Float = 0.5f,
        iouThreshold: Float = 0.5f
    ): List<BoundingBox> {
        // Output shape is [1, 84, 8400] for YOLOv8 usually?
        // Actually, TFLite metadata might say differently.
        // Assuming [1, 4 + classes, anchors] -> [1, 84, 8400]
        // We need to transpose if the output is in that format, or iterate accordingly.
        // Often simpler to treat as flat if possible, but it's multidim array.

        // Check dimensions
        if (output.isEmpty()) return emptyList()
        
        // Let's handle the [1, 84, 8400] case common in YOLOv8
        // dim 1: 84 rows (4 coords + 80 classes)
        // dim 2: 8400 columns (anchors)

        val rows = output[0].size // 84
        val cols = output[0][0].size // 8400

        // If shape is [1, 8400, 84] it is easier, but usually it's [1, 84, 8400] in raw export
        
        val boxes = ArrayList<BoundingBox>()

        // Iterate over anchors
        for (i in 0 until cols) {
            // Find max class score
            var maxScore = 0f
            var maxClass = -1

            // Classes start at index 4
            for (c in 4 until rows) {
                val score = output[0][c][i]
                if (score > maxScore) {
                    maxScore = score
                    maxClass = c - 4
                }
            }

            if (maxScore > confidenceThreshold) {
                val cx = output[0][0][i]
                val cy = output[0][1][i]
                val w = output[0][2][i]
                val h = output[0][3][i]

                // YOLOv8n TFLite usually outputs coords in 0..640 (input size)
                val inputDim = 640.0f
                
                val x1 = (cx - w / 2) / inputDim
                val y1 = (cy - h / 2) / inputDim
                val x2 = (cx + w / 2) / inputDim
                val y2 = (cy + h / 2) / inputDim
                
                val cNorm = cx / inputDim
                val cyNorm = cy / inputDim
                val wNorm = w / inputDim
                val hNorm = h / inputDim

                boxes.add(
                    BoundingBox(
                        x1 = x1,
                        y1 = y1,
                        x2 = x2,
                        y2 = y2,
                        cx = cNorm,
                        cy = cyNorm,
                        w = wNorm,
                        h = hNorm,
                        cnf = maxScore,
                        cls = maxClass,
                        clsName = ModelConstants.LABELS.getOrElse(maxClass) { "Unknown" }
                    )
                )
            }
        }

        return nms(boxes, iouThreshold)
    }

    private fun nms(boxes: List<BoundingBox>, threshold: Float): List<BoundingBox> {
        val sortedBoxes = boxes.sortedByDescending { it.cnf }
        val finalBoxes = ArrayList<BoundingBox>()

        for (box in sortedBoxes) {
            var keep = true
            for (existing in finalBoxes) {
                if (iou(box, existing) > threshold) {
                    keep = false
                    break
                }
            }
            if (keep) {
                finalBoxes.add(box)
            }
        }
        return finalBoxes
    }

    private fun iou(b1: BoundingBox, b2: BoundingBox): Float {
        val xA = max(b1.x1, b2.x1)
        val yA = max(b1.y1, b2.y1)
        val xB = min(b1.x2, b2.x2)
        val yB = min(b1.y2, b2.y2)

        val interArea = max(0f, xB - xA) * max(0f, yB - yA)
        val boxAArea = (b1.x2 - b1.x1) * (b1.y2 - b1.y1)
        val boxBArea = (b2.x2 - b2.x1) * (b2.y2 - b2.y1)

        return interArea / (boxAArea + boxBArea - interArea)
    }
}
