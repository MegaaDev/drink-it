package com.drinkcheck

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.drinkcheck.models.FrameState
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlin.math.acos
import kotlin.math.pow
import kotlin.math.sqrt

class PoseAnalyzer(
    private val onResult: (FrameState?) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = PoseDetectorOptions.Builder()
        .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
        .build()

    private val poseDetector = PoseDetection.getClient(options)

    private var previousWristY: Float? = null
    private var frameIndex = 0

    override fun analyze(imageProxy: ImageProxy) {
        frameIndex += 1
        if (frameIndex % 2 != 0) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        poseDetector.process(image)
            .addOnSuccessListener { pose ->
                val nose = pose.getPoseLandmark(PoseLandmark.NOSE)
                val leftWrist = pose.getPoseLandmark(PoseLandmark.LEFT_WRIST)
                val leftElbow = pose.getPoseLandmark(PoseLandmark.LEFT_ELBOW)
                val leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER)
                val rightWrist = pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST)
                val rightElbow = pose.getPoseLandmark(PoseLandmark.RIGHT_ELBOW)
                val rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER)

                if (nose == null || leftWrist == null || leftElbow == null || leftShoulder == null ||
                    rightWrist == null || rightElbow == null || rightShoulder == null
                ) {
                    onResult(null)
                    return@addOnSuccessListener
                }

                val imageWidth = imageProxy.width.toFloat().coerceAtLeast(1f)
                val imageHeight = imageProxy.height.toFloat().coerceAtLeast(1f)
                val diagonal = sqrt(imageWidth * imageWidth + imageHeight * imageHeight)

                val leftDist = distance(leftWrist.position.x, leftWrist.position.y, nose.position.x, nose.position.y) / diagonal
                val rightDist = distance(rightWrist.position.x, rightWrist.position.y, nose.position.x, nose.position.y) / diagonal

                val useLeft = leftDist <= rightDist
                val wrist = if (useLeft) leftWrist else rightWrist
                val elbow = if (useLeft) leftElbow else rightElbow
                val shoulder = if (useLeft) leftShoulder else rightShoulder

                val dist = if (useLeft) leftDist else rightDist
                val angle = elbowAngle(
                    shoulder.position.x, shoulder.position.y,
                    elbow.position.x, elbow.position.y,
                    wrist.position.x, wrist.position.y
                )

                val currentWristY = wrist.position.y / imageHeight
                val velocity = (previousWristY ?: currentWristY) - currentWristY
                previousWristY = currentWristY

                onResult(FrameState(dist = dist, angle = angle, velocity = velocity))
            }
            .addOnFailureListener {
                onResult(null)
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    fun close() {
        poseDetector.close()
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
    }

    private fun elbowAngle(sx: Float, sy: Float, ex: Float, ey: Float, wx: Float, wy: Float): Float {
        val v1x = sx - ex
        val v1y = sy - ey
        val v2x = wx - ex
        val v2y = wy - ey

        val dot = (v1x * v2x + v1y * v2y).toDouble()
        val mag1 = sqrt((v1x * v1x + v1y * v1y).toDouble())
        val mag2 = sqrt((v2x * v2x + v2y * v2y).toDouble())
        if (mag1 == 0.0 || mag2 == 0.0) return 180f

        val cos = (dot / (mag1 * mag2)).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cos)).toFloat()
    }
}
