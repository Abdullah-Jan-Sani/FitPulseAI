package com.fitpulse.ai.ai

import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
import kotlin.math.abs
import kotlin.math.atan2

data class NormalizedLandmarkPoint(
    val type: Int,
    val x: Float,
    val y: Float,
    val inFrameLikelihood: Float
)

data class FormTelemetrySummary(
    val exerciseName: String,
    val muscleGroup: String,
    val isTimedHold: Boolean,
    val repsCount: Int,
    val holdSeconds: Int,
    val durationSeconds: Int,
    val minPrimaryAngleDeg: Int,
    val maxPrimaryAngleDeg: Int,
    val faultEventsCount: Int,
    val topCorrectionNote: String
)

data class PoseAnalysisState(
    val exerciseName: String = "Bodyweight Squat",
    val isTimedHold: Boolean = false,
    val repsCount: Int = 0,
    val holdSeconds: Int = 0,
    val primaryAngleDeg: Int = 0,
    val postureAngleDeg: Int = 180,
    val phase: String = "Ready",
    val feedback: String = "Position yourself in frame to begin.",
    val voiceCue: String? = null,
    val hasActiveFault: Boolean = false,
    val landmarks: List<NormalizedLandmarkPoint> = emptyList(),
    val isBodyDetected: Boolean = false
)

/**
 * Lightweight geometric pose engine for ML Kit Pose Detection across all FitPulse exercises.
 * Uses 4-frame fault smoothing to prevent jitter and collects compact numeric telemetry.
 */
class PoseFormAnalyzer {

    private var stage: String = "START"
    private var reps: Int = 0
    private var holdStartMs: Long = 0L
    private var accumulatedHoldMs: Long = 0L

    // Anti-jitter & range tracking
    private var faultStreakFrames: Int = 0
    private var currentRepMinAngle: Int = 180
    private var currentRepMaxAngle: Int = 0
    private var shallowRepStreak: Int = 0
    private var lastAnnouncedRep: Int = 0
    private var lastAnnouncedHoldBucket: Int = 0

    // Session numeric telemetry (~0 memory footprint)
    private var sessionMinAngle: Int = 180
    private var sessionMaxAngle: Int = 0
    private var faultEventsCount: Int = 0
    private var topFaultMessage: String = "None — consistent alignment"

    fun reset() {
        stage = "START"
        reps = 0
        holdStartMs = 0L
        accumulatedHoldMs = 0L
        faultStreakFrames = 0
        currentRepMinAngle = 180
        currentRepMaxAngle = 0
        shallowRepStreak = 0
        lastAnnouncedRep = 0
        lastAnnouncedHoldBucket = 0
        sessionMinAngle = 180
        sessionMaxAngle = 0
        faultEventsCount = 0
        topFaultMessage = "None — consistent alignment"
    }

    fun buildTelemetry(profile: ExerciseFormProfile, durationSeconds: Int): FormTelemetrySummary {
        return FormTelemetrySummary(
            exerciseName = profile.displayName,
            muscleGroup = profile.muscleGroup,
            isTimedHold = profile.isTimedHold,
            repsCount = reps,
            holdSeconds = (accumulatedHoldMs / 1000L).toInt(),
            durationSeconds = durationSeconds,
            minPrimaryAngleDeg = if (sessionMinAngle <= sessionMaxAngle) sessionMinAngle else 0,
            maxPrimaryAngleDeg = sessionMaxAngle,
            faultEventsCount = faultEventsCount,
            topCorrectionNote = topFaultMessage
        )
    }

    fun analyzeProfile(
        pose: Pose,
        imageWidth: Int,
        imageHeight: Int,
        profile: ExerciseFormProfile,
        isFrontCamera: Boolean
    ): PoseAnalysisState {
        val all = pose.allPoseLandmarks
        if (all.isEmpty() || imageWidth <= 0 || imageHeight <= 0) {
            holdStartMs = 0L
            return PoseAnalysisState(
                exerciseName = profile.displayName,
                isTimedHold = profile.isTimedHold,
                repsCount = reps,
                holdSeconds = (accumulatedHoldMs / 1000L).toInt(),
                feedback = "Step back slightly so your body landmarks stay inside the frame.",
                voiceCue = "Step back slightly into the camera frame.",
                isBodyDetected = false
            )
        }

        val normalized = all.map { lm ->
            val rawX = (lm.position.x / imageWidth.toFloat()).coerceIn(0f, 1f)
            val normX = if (isFrontCamera) 1f - rawX else rawX
            val normY = (lm.position.y / imageHeight.toFloat()).coerceIn(0f, 1f)
            NormalizedLandmarkPoint(lm.landmarkType, normX, normY, lm.inFrameLikelihood)
        }

        val shoulder = bestLandmark(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
        val elbow = bestLandmark(pose, PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW)
        val wrist = bestLandmark(pose, PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST)
        val hip = bestLandmark(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
        val knee = bestLandmark(pose, PoseLandmark.LEFT_KNEE, PoseLandmark.RIGHT_KNEE)
        val ankle = bestLandmark(pose, PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE)

        // Resolve primary & secondary posture angles based on biomechanical family
        val angles: Pair<Int, Int>? = when (profile.pattern) {
            BiomechPattern.CORE_HOLD -> {
                if (shoulder != null && hip != null && (ankle != null || knee != null)) {
                    val lower = ankle ?: knee!!
                    val line = calculateAngle(shoulder, hip, lower).toInt()
                    line to line
                } else null
            }

            BiomechPattern.HORIZONTAL_PUSH -> {
                if (shoulder != null && elbow != null && wrist != null) {
                    val arm = calculateAngle(shoulder, elbow, wrist).toInt()
                    val bodyLine = if (hip != null && ankle != null) calculateAngle(shoulder, hip, ankle).toInt() else 170
                    arm to bodyLine
                } else null
            }

            BiomechPattern.VERTICAL_PUSH -> {
                if (shoulder != null && elbow != null && wrist != null) {
                    val arm = calculateAngle(shoulder, elbow, wrist).toInt()
                    val torso = if (hip != null && knee != null) calculateAngle(shoulder, hip, knee).toInt() else 172
                    arm to torso
                } else null
            }

            BiomechPattern.SHOULDER_ABDUCTION -> {
                if (hip != null && shoulder != null && (elbow != null || wrist != null)) {
                    val armEnd = elbow ?: wrist!!
                    val abduct = calculateAngle(hip, shoulder, armEnd).toInt()
                    val torso = if (knee != null) calculateAngle(shoulder, hip, knee).toInt() else 172
                    abduct to torso
                } else null
            }

            BiomechPattern.VERTICAL_PULL -> {
                if (shoulder != null && elbow != null && wrist != null) {
                    val pull = calculateAngle(shoulder, elbow, wrist).toInt()
                    val torso = if (hip != null && knee != null) calculateAngle(shoulder, hip, knee).toInt() else 170
                    pull to torso
                } else null
            }

            BiomechPattern.ROW_AND_HINGE -> {
                val isHingeOnly = profile.exerciseId == "ex_rdl" || profile.displayName.contains("deadlift", true)
                if (isHingeOnly) {
                    if (shoulder != null && hip != null && knee != null) {
                        val hinge = calculateAngle(shoulder, hip, knee).toInt()
                        val kneeLine = if (ankle != null) calculateAngle(hip, knee, ankle).toInt() else 165
                        hinge to kneeLine
                    } else null
                } else if (shoulder != null && elbow != null && wrist != null) {
                    val rowArm = calculateAngle(shoulder, elbow, wrist).toInt()
                    val torso = if (hip != null && knee != null) calculateAngle(shoulder, hip, knee).toInt() else 135
                    rowArm to torso
                } else null
            }

            BiomechPattern.ELBOW_CURL, BiomechPattern.ELBOW_EXTENSION -> {
                if (shoulder != null && elbow != null && wrist != null) {
                    val elbowDeg = calculateAngle(shoulder, elbow, wrist).toInt()
                    // Upper arm stability: check torso/upper-arm swing
                    val armDrift = if (hip != null) calculateAngle(hip, shoulder, elbow).toInt() else 15
                    val stabilityScore = (180 - armDrift).coerceIn(90, 180)
                    elbowDeg to stabilityScore
                } else null
            }

            BiomechPattern.ANKLE_CALF -> {
                if (hip != null && knee != null && ankle != null) {
                    val legLine = calculateAngle(hip, knee, ankle).toInt()
                    val posture = if (shoulder != null) calculateAngle(shoulder, hip, ankle).toInt() else 172
                    legLine to posture
                } else null
            }

            BiomechPattern.KNEE_DOMINANT -> {
                if (hip != null && knee != null && ankle != null) {
                    val kneeDeg = calculateAngle(hip, knee, ankle).toInt()
                    val torsoDeg = if (shoulder != null) calculateAngle(shoulder, hip, knee).toInt() else 120
                    kneeDeg to torsoDeg
                } else null
            }

            BiomechPattern.CORE_AND_CARDIO_REPS -> {
                if (shoulder != null && hip != null && knee != null) {
                    val hipFlex = calculateAngle(shoulder, hip, knee).toInt()
                    val bodyLine = if (ankle != null) calculateAngle(shoulder, hip, ankle).toInt() else 160
                    hipFlex to bodyLine
                } else null
            }
        }

        if (angles == null) {
            holdStartMs = 0L
            return PoseAnalysisState(
                exerciseName = profile.displayName,
                isTimedHold = profile.isTimedHold,
                repsCount = reps,
                holdSeconds = (accumulatedHoldMs / 1000L).toInt(),
                phase = "Framing",
                feedback = profile.cameraInstruction,
                landmarks = normalized,
                isBodyDetected = false
            )
        }

        val (primaryAngle, postureAngle) = angles
        if (primaryAngle < sessionMinAngle) sessionMinAngle = primaryAngle
        if (primaryAngle > sessionMaxAngle) sessionMaxAngle = primaryAngle

        return if (profile.isTimedHold) {
            evaluateHoldExercise(profile, primaryAngle, postureAngle, normalized)
        } else {
            evaluateRepExercise(pose, profile, primaryAngle, postureAngle, normalized)
        }
    }

    private fun evaluateHoldExercise(
        profile: ExerciseFormProfile,
        primaryAngle: Int,
        postureAngle: Int,
        landmarks: List<NormalizedLandmarkPoint>
    ): PoseAnalysisState {
        val now = System.currentTimeMillis()
        val isAligned = primaryAngle >= profile.postureMinDeg
        var spokenCue: String? = null

        if (isAligned) {
            faultStreakFrames = 0
            if (holdStartMs == 0L) holdStartMs = now
            else {
                accumulatedHoldMs += (now - holdStartMs)
                holdStartMs = now
            }
            val holdSec = (accumulatedHoldMs / 1000L).toInt()
            val bucket = holdSec / 15
            if (bucket > 0 && bucket > lastAnnouncedHoldBucket) {
                lastAnnouncedHoldBucket = bucket
                spokenCue = "${holdSec} seconds strong. ${profile.goodFormCue}"
            }
        } else {
            holdStartMs = 0L
            faultStreakFrames++
            if (faultStreakFrames == 4) {
                faultEventsCount++
                topFaultMessage = profile.postureCorrectionCue
            }
            if (faultStreakFrames >= 4) {
                spokenCue = profile.postureCorrectionCue
            }
        }

        val holdSeconds = (accumulatedHoldMs / 1000L).toInt()
        val hasFault = faultStreakFrames >= 4
        return PoseAnalysisState(
            exerciseName = profile.displayName,
            isTimedHold = true,
            repsCount = 0,
            holdSeconds = holdSeconds,
            primaryAngleDeg = primaryAngle,
            postureAngleDeg = postureAngle,
            phase = if (isAligned) "HOLDING" else "ADJUST",
            feedback = if (hasFault) profile.postureCorrectionCue else profile.goodFormCue,
            voiceCue = spokenCue,
            hasActiveFault = hasFault,
            landmarks = landmarks,
            isBodyDetected = true
        )
    }

    private fun evaluateRepExercise(
        pose: Pose,
        profile: ExerciseFormProfile,
        primaryAngle: Int,
        postureAngle: Int,
        landmarks: List<NormalizedLandmarkPoint>
    ): PoseAnalysisState {
        // Track peak flexion/extension within the current rep attempt
        if (primaryAngle < currentRepMinAngle) currentRepMinAngle = primaryAngle
        if (primaryAngle > currentRepMaxAngle) currentRepMaxAngle = primaryAngle

        val isRisingAngleRep = profile.pattern == BiomechPattern.SHOULDER_ABDUCTION
        var spokenCue: String? = null

        if (isRisingAngleRep) {
            // Starts low (~20-35°), rises up past extendedAngleDeg (~82-135°), returns low
            if (primaryAngle >= profile.extendedAngleDeg) {
                stage = "PEAK"
                shallowRepStreak = 0
            } else if (primaryAngle <= profile.flexedAngleDeg) {
                if (stage == "PEAK") {
                    stage = "DOWN"
                    reps++
                    currentRepMaxAngle = 0
                } else if (currentRepMaxAngle in 50 until profile.extendedAngleDeg) {
                    shallowRepStreak++
                    currentRepMaxAngle = 0
                }
            }
        } else {
            // Standard flexion -> extension cycle
            val overheadOk = if (profile.pattern == BiomechPattern.VERTICAL_PUSH) {
                val sh = bestLandmark(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
                val wr = bestLandmark(pose, PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST)
                sh != null && wr != null && wr.position.y < sh.position.y
            } else true

            if (primaryAngle <= profile.flexedAngleDeg) {
                stage = "FLEXED"
                shallowRepStreak = 0
            } else if (primaryAngle >= profile.extendedAngleDeg && overheadOk) {
                if (stage == "FLEXED") {
                    stage = "EXTENDED"
                    reps++
                    currentRepMinAngle = 180
                } else if (currentRepMinAngle in (profile.flexedAngleDeg + 1)..(profile.extendedAngleDeg - 18)) {
                    // User reversed early without hitting target depth/flexion
                    shallowRepStreak++
                    currentRepMinAngle = 180
                }
            }
        }

        // Check posture / compensation guardrail with 4-frame smoothing
        val postureViolated = postureAngle < profile.postureMinDeg
        if (postureViolated) {
            faultStreakFrames++
            if (faultStreakFrames == 4) {
                faultEventsCount++
                topFaultMessage = profile.postureCorrectionCue
            }
        } else {
            faultStreakFrames = 0
        }

        val hasPostureFault = faultStreakFrames >= 4
        val hasRangeFault = shallowRepStreak >= 2

        val feedbackText = when {
            hasPostureFault -> profile.postureCorrectionCue
            hasRangeFault -> profile.rangeCorrectionCue
            else -> profile.goodFormCue
        }

        if (hasPostureFault) {
            spokenCue = profile.postureCorrectionCue
        } else if (hasRangeFault) {
            topFaultMessage = profile.rangeCorrectionCue
            faultEventsCount++
            shallowRepStreak = 0
            spokenCue = profile.rangeCorrectionCue
        } else if (reps > 0 && reps != lastAnnouncedRep) {
            lastAnnouncedRep = reps
            spokenCue = if (reps % 5 == 0) {
                "$reps reps completed. ${profile.goodFormCue}"
            } else {
                "$reps"
            }
        }

        return PoseAnalysisState(
            exerciseName = profile.displayName,
            isTimedHold = false,
            repsCount = reps,
            holdSeconds = 0,
            primaryAngleDeg = primaryAngle,
            postureAngleDeg = postureAngle,
            phase = stage,
            feedback = feedbackText,
            voiceCue = spokenCue,
            hasActiveFault = hasPostureFault || hasRangeFault,
            landmarks = landmarks,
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
