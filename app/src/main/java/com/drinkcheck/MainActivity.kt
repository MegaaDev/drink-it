package com.drinkcheck

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var statusText: TextView
    private lateinit var debugText: TextView
    private lateinit var testNowButton: Button

    private lateinit var cameraManager: CameraManager
    private val detector = DrinkingDetector()

    private var testModeActive = false
    private var testDetected = false
    private var testTimer: CountDownTimer? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) startCameraFlow() else showCameraDenied()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.previewView)
        statusText = findViewById(R.id.statusText)
        debugText = findViewById(R.id.debugText)
        testNowButton = findViewById(R.id.testNowButton)

        cameraManager = CameraManager(this)

        testNowButton.setOnClickListener {
            startTestNow()
        }

        ensureCameraPermissionAndStart()
    }

    private fun ensureCameraPermissionAndStart() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                startCameraFlow()
            }
            else -> requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCameraFlow() {
        val analyzer = PoseAnalyzer { frameState ->
            runOnUiThread {
                if (frameState == null) {
                    debugText.text = "dist=-- angle=-- vel=-- frames=--"
                    statusText.text = "NOT DRINKING ❌"
                    return@runOnUiThread
                }

                val decision = detector.update(frameState)
                statusText.text = if (decision.isDrinking) "DRINKING ✅" else "NOT DRINKING ❌"
                debugText.text = "dist=%.3f angle=%.1f vel=%.3f frames=%d".format(
                    frameState.dist,
                    frameState.angle,
                    frameState.velocity,
                    decision.validFrames
                )

                if (testModeActive && decision.isDrinking) {
                    testDetected = true
                }
            }
        }

        cameraManager.startCamera(
            lifecycleOwner = this,
            previewView = previewView,
            analyzer = analyzer
        )
    }

    private fun startTestNow() {
        detector.reset()
        testDetected = false
        testModeActive = true
        testNowButton.isEnabled = false
        testNowButton.text = "Testing..."
        statusText.text = "TEST IN PROGRESS..."

        testTimer?.cancel()
        testTimer = object : CountDownTimer(5000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = millisUntilFinished / 1000L
                debugText.text = "${debugText.text} | test=${sec}s"
            }

            override fun onFinish() {
                testModeActive = false
                testNowButton.isEnabled = true
                testNowButton.text = "Test Now"
                statusText.text = if (testDetected) {
                    "TEST PASSED ✅ Drinking action validated"
                } else {
                    "TEST FAILED ❌ No drinking pattern detected"
                }
            }
        }.start()
    }

    private fun showCameraDenied() {
        statusText.text = "Camera permission denied"
    }

    override fun onDestroy() {
        super.onDestroy()
        testTimer?.cancel()
        cameraManager.stop()
    }
}
