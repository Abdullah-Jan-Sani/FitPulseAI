package com.fitpulse.ai.ai

import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
import kotlin.math.abs
import kotlin.math.atan2

enum class FormExerciseType(
    val displayName: String,
    val cameraInstruction: String,
    val isTimedHold: Boolean = false
) {
    PUSH_UPS(
        displayName = "Push-ups",
        cameraInstruction = "Place your phone at floor height to your side so your head, shoulders, hips, and ankles are fully visible."
    ),
    SQUATS(
        displayName = "Squats",
        cameraInstruction = "Stand 2–3 meters back at a 45° side angle so your full body from head to ankles stays inside the frame."
    ),
    LUNGES(
        displayName = "Lunges",
        cameraInstruction = "Position the camera sideways 2.5 meters away with clear space to step forward or backward."
    ),
    SHOULDER_PRESSES(
        displayName = "Shoulder Presses",
        cameraInstruction = "Face the camera at chest height so both wrists, elbows, shoulders, and hips are visible overhead."
    ),
    PLANKS(
        displayName = "Planks",
        cameraInstruction = "Set your phone on the floor to your side showing a full side profile from ears to ankles.",
        isTimedHold = true
    )
}

data class NormalizedLandmarkPoint(
    val type: Int,
    val x: Float, // 0..1 normalized
    val y: Float, // 0..1 normalized
    val inFrameLikelihood: Float
)

data class PoseAnalysisState(
    val exercise: FormExerciseType = FormExerciseType.SQUATS,
    val repsCount: Int = 0,
    val holdSeconds: Int = 0,
    val primaryAngleDeg: Int = 0,
    val phase: String = "Ready",
    val feedback: String = "Position yourself in frame to begin.",
    val landmarks: List<NormalizedLandmarkPoint> = emptyList(),
    val isBodyDetected: Boolean = false
)

/**
 * Pure geometric pose-analysis engine for ML Kit Pose Detection.
 * Computes joint angles locally on-device with hysteresis rep counting and conservative movement cues.
 */
class PoseFormAnalyzer {

    private var stage: String = "UP"
    private var reps: Int = 0
    private var holdStartMs: Long = 0L
    private var accumulatedHoldMs: Long = 0L

    fun reset() {
        stage = "UP"
        reps = 0
        holdStartMs = 0L
        accumulatedHoldMs = 0L
    }

    fun analyze(
        pose: Pose,
        imageWidth: Int,
        imageHeight: Int,
        exercise: FormExerciseType,
        isFrontCamera: Boolean
    ): PoseAnalysisState {
        val all = pose.allPoseLandmarks
        if (all.isEmpty() || imageWidth <= 0 || imageHeight <= 0) {
            return PoseAnalysisState(
                exercise = exercise,
                repsCount = reps,
                holdSeconds = (accumulatedHoldMs / 1000L).toInt(),
                feedback = "Step slightly back so your full body is clearly visible.",
                isBodyDetected = false
            )
        }

        val normalized = all.map { lm ->
            val rawX = (lm.position.x / imageWidth.toFloat()).coerceIn(0f, 1f)
            val normX = if (isFrontCamera) 1f - rawX else rawX
            val normY = (lm.position.y / imageHeight.toFloat()).coerceIn(0f, 1f)
            NormalizedLandmarkPoint(lm.landmarkType, normX, normY, lm.inFrameLikelihood)
        }

        return when (exercise) {
            FormExerciseType.PUSH_UPS -> analyzePushUp(pose, normalized, exercise)
            FormExerciseType.SQUATS -> analyzeSquat(pose, normalized, exercise)
            FormExerciseType.LUNGES -> analyzeLunge(pose, normalized, exercise)
            FormExerciseType.SHOULDER_PRESSES -> analyzeShoulderPress(pose, normalized, exercise)
            FormExerciseType.PLANKS -> analyzePlank(pose, normalized, exercise)
        }
    }

    private fun analyzePushUp(
        pose: Pose,
        points: List<NormalizedLandmarkPoint>,
        exercise: FormExerciseType
    ): PoseAnalysisState {
        val shoulder = bestLandmark(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
        val elbow = bestLandmark(pose, PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW)
        val wrist = bestLandmark(pose, PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST)
        val hip = bestLandmark(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
        val ankle = bestLandmark(pose, PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE)

        if (shoulder == null || elbow == null || wrist == null) {
            return PoseAnalysisState(exercise, reps, 0, 0, "Detecting", "Keep shoulders, elbows, and wrists visible.", points, false)
        }

        val elbowAngle = calculateAngle(shoulder, elbow, wrist).toInt()
        val bodyLine = if (hip != null && ankle != null) calculateAngle(shoulder, hip, ankle).toInt() else 175

        if (elbowAngle < 95) {
            stage = "DOWN"
        } else if (elbowAngle > 155 && stage == "DOWN") {
            stage = "UP"
            reps++
        }

        val feedback = when {
            bodyLine < 150 -> "Maintain a stable position—keep hips aligned with your shoulders."
            stage == "DOWN" -> "Controlled depth reached—press back up smoothly."
            else -> "Keep your movement controlled and consistent."
        }

        return PoseAnalysisState(exercise, reps, 0, elbowAngle, stage, feedback, points, true)
    }

    private fun analyzeSquat(
        pose: Pose,
        points: List<NormalizedLandmarkPoint>,
        exercise: FormExerciseType
    ): PoseAnalysisState {
        val hip = bestLandmark(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
        val knee = bestLandmark(pose, PoseLandmark.LEFT_KNEE, PoseLandmark.RIGHT_KNEE)
        val ankle = bestLandmark(pose, PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE)

        if (hip == null || knee == null || ankle == null) {
            return PoseAnalysisState(exercise, reps, 0, 0, "Detecting", "Ensure hips, knees, and ankles are visible in frame.", points, false)
        }

        val kneeAngle = calculateAngle(hip, knee, ankle).toInt()
        if (kneeAngle < 105) {
            stage = "DOWN"
        } else if (kneeAngle > 158 && stage == "DOWN") {
            stage = "UP"
            reps++
        }

        val feedback = when {
            kneeAngle < 95 -> "Good depth—drive upward smoothly through mid-foot."
            stage == "DOWN" -> "Keep your chest proud and knees tracking evenly."
            else -> "Try to keep your movement consistent on each rep."
        }
        return PoseAnalysisState(exercise, reps, 0, kneeAngle, stage, feedback, points, true)
    }

    private fun analyzeLunge(
        pose: Pose,
        points: List<NormalizedLandmarkPoint>,
        exercise: FormExerciseType
    ): PoseAnalysisState {
        val leftAngle = tripletAngle(pose, PoseLandmark.LEFT_HIP, PoseLandmark.LEFT_KNEE, PoseLandmark.LEFT_ANKLE)
        val rightAngle = tripletAngle(pose, PoseLandmark.RIGHT_HIP, PoseLandmark.RIGHT_KNEE, PoseLandmark.RIGHT_ANKLE)
        val minKnee = listOfNotNull(leftAngle, rightAngle).minOrNull()?.toInt()
            ?: return PoseAnalysisState(exercise, reps, 0, 0, "Detecting", "Keep both legs visible in side profile.", points, false)

        if (minKnee < 105) {
            stage = "DOWN"
        } else if (minKnee > 155 && stage == "DOWN") {
            stage = "UP"
            reps++
        }

        val feedback = if (stage == "DOWN") {
            "Maintain a stable position and press smoothly back to standing."
        } else {
            "Step steadily and keep your movement controlled."
        }
        return PoseAnalysisState(exercise, reps, 0, minKnee, stage, feedback, points, true)
    }

    private fun analyzeShoulderPress(
        pose: Pose,
        points: List<NormalizedLandmarkPoint>,
        exercise: FormExerciseType
    ): PoseAnalysisState {
        val shoulder = bestLandmark(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
        val elbow = bestLandmark(pose, PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW)
        val wrist = bestLandmark(pose, PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST)

        if (shoulder == null || elbow == null || wrist == null) {
            return PoseAnalysisState(exercise, reps, 0, 0, "Detecting", "Frame your upper body with overhead room.", points, false)
        }

        val elbowAngle = calculateAngle(shoulder, elbow, wrist).toInt()
        val isOverhead = wrist.position.y < shoulder.position.y

        if (elbowAngle < 95) {
            stage = "DOWN"
        } else if (elbowAngle > 155 && isOverhead && stage == "DOWN") {
            stage = "UP"
            reps++
        }

        val feedback = when {
            isOverhead && elbowAngle > 155 -> "Clean overhead lockout—lower slowly with control."
            else -> "Brace your core and keep your movement consistent."
        }
        return PoseAnalysisState(exercise, reps, 0, elbowAngle, stage, feedback, points, true)
    }

    private fun analyzePlank(
        pose: Pose,
        points: List<NormalizedLandmarkPoint>,
        exercise: FormExerciseType
    ): PoseAnalysisState {
        val shoulder = bestLandmark(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
        val hip = bestLandmark(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
        val ankle = bestLandmark(pose, PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE)

        if (shoulder == null || hip == null || ankle == null) {
            holdStartMs = 0L
            return PoseAnalysisState(exercise, 0, (accumulatedHoldMs / 1000L).toInt(), 0, "Detecting", "Show your full side profile from shoulders to ankles.", points, false)
        }

        val bodyLine = calculateAngle(shoulder, hip, ankle).toInt()
        val now = System.currentTimeMillis()
        val isAligned = bodyLine in 152..180

        if (isAligned) {
            if (holdStartMs == 0L) holdStartMs = now
            else {
                accumulatedHoldMs += (now - holdStartMs)
                holdStartMs = now
            }
        } else {
            holdStartMs = 0L
        }

        val feedback = when {
            isAligned -> "Maintain a stable position and breathe steadily."
            bodyLine < 152 -> "Gently align your hips in line with your shoulders and ankles."
            else -> "Keep your core braced and steady."
        }
        return PoseAnalysisState(
            exercise = exercise,
            repsCount = 0,
            holdSeconds = (accumulatedHoldMs / 1000L).toInt(),
            primaryAngleDeg = bodyLine,
            phase = if (isAligned) "HOLDING" else "ADJUST",
            feedback = feedback,
            landmarks = points,
            isBodyDetected = true
        )
    }

    private fun bestLandmark(pose: Pose, leftType: Int, rightType: Int): PoseLandmark? {
        val left = pose.getPoseLandmark(leftType)
        val right = pose.getPoseLandmark(rightType)
        return when {
            left != null && right != null -> if (left.inFrameLikelihood >= right.inFrameLikelihood) left else right
            else -> left ?: right
        }
    }

    private fun tripletAngle(pose: Pose, a: Int, b: Int, c: Int): Double? {
        val la = pose.getPoseLandmark(a) ?: return null
        val lb = pose.getPoseLandmark(b) ?: return null
        val lc = pose.getPoseLandmark(c) ?: return null
        return calculateAngle(la, lb, lc)
    }

    companion object {
        fun calculateAngle(a: PoseLandmark, b: PoseLandmark, c: PoseLandmark): Double {
            return calculateAngleCoords(
                a.position.x.toDouble(), a.position.y.toDouble(),
                b.position.x.toDouble(), b.position.y.toDouble(),
                c.position.x.toDouble(), c.position.y.toDouble()
            )
        }

        fun calculateAngleCoords(
            ax: Double, ay: Double,
            bx: Double, by: Double,
            cx: Double, cy: Double
        ): Double {
            val radians = atan2(cy - by, cx - bx) - atan2(ay - by, ax - bx)
            var angle = abs(Math.toDegrees(radians))
            if (angle > 180.0) angle = 360.0 - angle
            return angle
        }

        val skeletonConnections = listOf(
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
            PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
            PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
            PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
            PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
            PoseLandmark.LEFT_HIP to PoseLandmark.RIGHT_HIP,
            PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
            PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
            PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
            PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE
        )
    }
}
