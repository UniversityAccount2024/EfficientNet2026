package com.example.efficientnet2026

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifier
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifierResult
import com.google.mediapipe.framework.image.BitmapImageBuilder

class ImageClassifierHelper(
    private val context: Context,
    private val modelAssetPath: String = "efficientnet-lite0-int8.tflite",
    private val scoreThreshold: Float = 0.25f,
    private val maxResults: Int = 3
) {

    private val classifier: ImageClassifier by lazy {

        // BaseOptions: tells MediaPipe which model to load
        val base = BaseOptions.builder()
            .setModelAssetPath(modelAssetPath)
            .build()

        // ImageClassifier options
        val options = ImageClassifier.ImageClassifierOptions.builder()
            .setBaseOptions(base)
            .setRunningMode(RunningMode.IMAGE)
            .setScoreThreshold(scoreThreshold)
            .setMaxResults(maxResults)
            .build()

        // THIS is the correct API for version 0.10.x
        ImageClassifier.createFromOptions(context, options)
    }

    fun classify(bitmap: Bitmap): ImageClassifierResult {
        val mpImage = BitmapImageBuilder(bitmap).build()
        return classifier.classify(mpImage)
    }
}
