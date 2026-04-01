📄 PRD: On-Device Drinking Detection App (Android)
1. Overview
Product Name

DrinkCheck (working name)

Goal

Detect whether a user is actively drinking water using the phone camera, fully on-device, with minimal APK size.

Core Problem

Naive implementations detect:

face + cup → TRUE ❌

We need:

temporal + pose-based action detection → TRUE only when drinking motion occurs
2. Key Requirements
Functional
App opens → camera auto-starts
Detects:
drinking ✅
not drinking ❌
Real-time feedback (text or UI)
Runs fully offline
Non-functional
APK size: < 15MB target
Latency: < 100ms/frame
FPS: ~10–15 is fine
Battery efficient
3. Core Approach (IMPORTANT)

We use:

MediaPipe Pose (Lite model)
Rule-based classifier (no training)
4. System Architecture
CameraX → Frame Stream → Pose Estimation → Keypoints → Temporal Buffer → Rule Engine → UI Output
5. Detection Logic
5.1 Keypoints Used

From MediaPipe:

nose (mouth proxy)
left wrist
left elbow
left shoulder
right wrist
right elbow
right shoulder
5.2 Features Computed Per Frame
Distance
dist(wrist, mouth)
Elbow Angle
angle(shoulder, elbow, wrist)
Vertical Motion
velocity = prev_wrist_y - current_wrist_y
Temporal Stability
Maintain last ~10–15 frames
5.3 Drinking Definition

User is "drinking" if:

(wrist near mouth)
AND (arm bent)
AND (recent upward motion)
AND (sustained for few frames)
5.4 Final Rule
drinking =

distance < D_THRESHOLD
AND angle < ANGLE_THRESHOLD
AND velocity < -VEL_THRESHOLD
AND valid_frames > MIN_FRAMES
6. Thresholds (initial)
Parameter	Value
D_THRESHOLD	0.08–0.12
ANGLE_THRESHOLD	50–70°
VEL_THRESHOLD	0.01
MIN_FRAMES	5

These will need tuning.

7. Edge Case Handling
Scenario	Handling
Holding cup near face	rejected (no motion)
Talking	rejected (no wrist movement)
Fake pose	rejected (needs temporal consistency)
Left/right hand	check both wrists
Bottle vs glass	irrelevant (pose-based)
8. Tech Stack
Android
Language: Kotlin
Camera: CameraX
ML: MediaPipe Tasks API
9. Project Structure
app/
 ├── src/main/
 │   ├── java/com/drinkcheck/
 │   │   ├── MainActivity.kt
 │   │   ├── CameraManager.kt
 │   │   ├── PoseAnalyzer.kt
 │   │   ├── DrinkingDetector.kt
 │   │   └── models/
 │   │        └── FrameState.kt
 │   ├── res/layout/
 │   │   └── activity_main.xml
 │   ├── assets/
 │   │   └── pose_landmarker_lite.task
 │   └── AndroidManifest.xml
10. Module Responsibilities
MainActivity
UI + lifecycle
binds camera + analyzer
CameraManager
CameraX setup
frame stream
PoseAnalyzer
Runs MediaPipe inference
extracts landmarks
DrinkingDetector
maintains frame buffer
applies rules
outputs boolean
FrameState
data class FrameState(
    val dist: Float,
    val angle: Float,
    val velocity: Float
)
11. UI Requirements

Minimal UI:

Camera preview
Text:
"DRINKING ✅"
"NOT DRINKING ❌"

Optional:

Debug overlay (dist, angle)
12. Performance Optimizations
Use Pose Lite model
Reduce resolution: 480x640
Skip frames (process every 2nd frame)
Limit buffer size to 10–15 frames
13. APK Size Optimization
Use only required MediaPipe modules
Enable:
R8 shrinking
Proguard

Target breakdown:

Component	Size
MediaPipe Lite	~3–4MB
App	~4–6MB
14. Success Metrics
Accuracy:

85% correct detection of drinking action

False positives:
minimal for "holding cup"
Startup time:
<2 seconds
15. Future Enhancements (ignore for now)
Tiny sequence model (LSTM) via TensorFlow Lite
Cup detection fusion
Face orientation validation
Multi-person support
16. Build Plan (1-Day Execution)
Phase 1 (2–3 hrs)
Setup CameraX
Integrate MediaPipe Pose
Phase 2 (2 hrs)
Extract landmarks
Implement feature calculations
Phase 3 (2 hrs)
Implement rule engine
Add temporal buffer
Phase 4 (1–2 hrs)
UI + tuning
17. Risks
Risk	Mitigation
Poor lighting	ignore (MVP)
Camera angle issues	assume front-facing
Mouth detection inaccurate	use nose proxy
18. Definition of Done
App runs on Android device
Camera opens automatically
Displays drinking vs not drinking
Works offline
APK < 15MB