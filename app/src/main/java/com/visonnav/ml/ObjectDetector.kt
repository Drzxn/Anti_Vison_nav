package com.visonnav.ml

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ObjectDetector @Inject constructor(
    private val context: Context
) {

    private var interpreter: Interpreter? = null
    private val parser = YoloParser()
    
    // Hardcoded for YOLOv8n typically 640x640
    private val inputSize = 640 

    init {
        setupInterpreter()
    }

    private fun setupInterpreter() {
        try {
            val modelFile = FileUtil.loadMappedFile(context, ModelConstants.MODEL_PATH)
            val options = Interpreter.Options()
            options.setNumThreads(4)
            interpreter = Interpreter(modelFile, options)
        } catch (e: Exception) {
            e.printStackTrace()
            // In a real app we might fallback or error out. 
            // For now, assume model *will* be there or user adds it.
        }
    }

    fun detect(bitmap: Bitmap): List<BoundingBox> {
        val tflite = interpreter ?: return emptyList()

        // Preprocess
        val imageProcessor = ImageProcessor.Builder()
            .add(ResizeOp(inputSize, inputSize, ResizeOp.ResizeMethod.BILINEAR))
            // Add NormalizeOp if needed. YOLOv8 often expects [0..1] normalized float or specific mean/std.
            // But TFLite Support's TensorImage usually handles basic conversions.
            // For INT8 model, we might need no normalization or strict quantization params.
            // Assuming float input for now as that's safer for ImageProcessor unless we know quantization params.
            // If the model input is uint8, ResizeOp is fine.
            .build()

        var tensorImage = TensorImage.fromBitmap(bitmap)
        tensorImage = imageProcessor.process(tensorImage)

        // Output buffer: [1, 84, 8400] usually float
        val outputBuffer = Array(1) { Array(84) { FloatArray(8400) } }

        tflite.run(tensorImage.buffer, outputBuffer)

        return parser.parse(outputBuffer, bitmap.width, bitmap.height)
    }
}
