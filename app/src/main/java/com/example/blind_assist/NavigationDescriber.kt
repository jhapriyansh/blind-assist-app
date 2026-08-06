package com.example.blind_assist

import android.graphics.BitmapFactory
import android.graphics.Rect
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File

/**
 * Runs ML Kit Object Detection (for position) + Image Labeling (for richer
 * label vocabulary) + Text Recognition, and produces a short, navigation-
 * oriented spoken description.
 *
 * Object Detection gives bounding boxes (used for left/ahead/right), but its
 * label vocabulary is coarse (e.g. "Home good", "Fashion good"). Image
 * Labeling has a richer vocabulary but no bounding boxes. We use Object
 * Detection purely for position + a generic "object" mention, and Image
 * Labeling for the descriptive label list.
 */
object NavigationDescriber {
    private const val TAG = "NavDescriber"
    private const val CONFIDENCE_THRESHOLD = 0.65f

    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder()
            .setConfidenceThreshold(CONFIDENCE_THRESHOLD)
            .build()
    )

    private val objectDetector = ObjectDetection.getClient(
        ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
            .enableMultipleObjects()
            .build()
    )

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Processes [file] and invokes [onResult] with a natural-language,
     * navigation-focused description. Caller should invoke off the main thread.
     */
    fun describe(file: File, onResult: (String) -> Unit) {
        try {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            if (bitmap == null) {
                Log.e(TAG, "Failed to decode bitmap: ${file.absolutePath}")
                onResult("Could not read the image.")
                return
            }
            val image = InputImage.fromBitmap(bitmap, 0)
            val width = bitmap.width

            var labels: List<String>? = null
            var objectBoxes: List<Rect>? = null
            var text: String? = null

            fun maybeFinish() {
                if (labels != null && objectBoxes != null && text != null) {
                    val sentence = buildSentence(labels!!, objectBoxes!!, text!!, width)
                    onResult(sentence)
                }
            }

            labeler.process(image)
                .addOnSuccessListener { result ->
                    labels = result.map { it.text }
                    maybeFinish()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Labeling failed", e)
                    labels = emptyList()
                    maybeFinish()
                }

            objectDetector.process(image)
                .addOnSuccessListener { detected ->
                    objectBoxes = detected.map { it.boundingBox }
                    maybeFinish()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Object detection failed", e)
                    objectBoxes = emptyList()
                    maybeFinish()
                }

            textRecognizer.process(image)
                .addOnSuccessListener { visionText ->
                    text = visionText.text.trim()
                    maybeFinish()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Text recognition failed", e)
                    text = ""
                    maybeFinish()
                }
        } catch (e: Exception) {
            Log.e(TAG, "describe() error", e)
            onResult("Error analyzing image.")
        }
    }

    private fun buildSentence(
        labels: List<String>,
        objectBoxes: List<Rect>,
        text: String,
        imageWidth: Int
    ): String {
        val parts = mutableListOf<String>()

        // 1. Detected text first — signs, exits, warnings are safety-critical.
        if (text.isNotBlank()) {
            val cleanText = text.replace("\n", " ").trim().take(120)
            parts.add("A sign says '$cleanText'.")
        }

        // 2. Positional cues from Object Detection bounding boxes.
        if (objectBoxes.isNotEmpty()) {
            val positions = objectBoxes.take(3).map { positionOf(it, imageWidth) }
            val positionSummary = when {
                positions.size == 1 -> "There is an object ${positions[0]}."
                else -> "There are objects " + joinNatural(positions) + "."
            }
            parts.add(positionSummary)
        }

        // 3. Descriptive labels from Image Labeling (no position, just context).
        if (labels.isNotEmpty()) {
            val topLabels = labels.take(5)
            parts.add("I see " + joinNatural(topLabels) + ".")
        }

        if (parts.isEmpty()) {
            return "Nothing clearly recognizable in view."
        }
        return parts.joinToString(" ")
    }

    /** Classifies a bounding box's horizontal center into left / ahead / right thirds. */
    private fun positionOf(box: Rect, imageWidth: Int): String {
        val center = box.centerX()
        val third = imageWidth / 3
        return when {
            center < third -> "on your left"
            center > 2 * third -> "on your right"
            else -> "ahead"
        }
    }

    private fun joinNatural(items: List<String>): String {
        return when (items.size) {
            0 -> ""
            1 -> items[0]
            2 -> "${items[0]} and ${items[1]}"
            else -> items.dropLast(1).joinToString(", ") + ", and " + items.last()
        }
    }
}