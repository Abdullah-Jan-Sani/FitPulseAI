package com.fitpulse.ai.ai

import com.fitpulse.ai.data.model.ExerciseEntity

enum class BiomechPattern {
    HORIZONTAL_PUSH,
    VERTICAL_PUSH,
    SHOULDER_ABDUCTION,
    VERTICAL_PULL,
    ROW_AND_HINGE,
    ELBOW_CURL,
    ELBOW_EXTENSION,
    KNEE_DOMINANT,
    ANKLE_CALF,
    CORE_HOLD,
    CORE_AND_CARDIO_REPS
}

data class ExerciseFormProfile(
    val exerciseId: String,
    val displayName: String,
    val muscleGroup: String,
    val pattern: BiomechPattern,
    val isTimedHold: Boolean = false,
    val cameraInstruction: String,
    val flexedAngleDeg: Int,
    val extendedAngleDeg: Int,
    val postureMinDeg: Int = 150,
    val goodFormCue: String,
    val rangeCorrectionCue: String,
    val postureCorrectionCue: String
)

/**
 * Lightweight data-driven mapper (~0 MB extra APK footprint) that resolves every
 * built-in and user-created exercise in FitPulse AI into a real-time biomechanical profile.
 */
object ExerciseFormCatalog {

    fun profileFor(exercise: ExerciseEntity): ExerciseFormProfile {
        val id = exercise.id.lowercase()
        val name = exercise.name.lowercase()
        val group = exercise.muscleGroup

        return when {
            // --- CORE & MOBILITY HOLDS ---
            id == "ex_plank" || (name.contains("plank") && !name.contains("side")) -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.CORE_HOLD,
                isTimedHold = true,
                cameraInstruction = "Place phone at floor level to your side so shoulders, hips, and ankles are visible.",
                flexedAngleDeg = 155,
                extendedAngleDeg = 180,
                postureMinDeg = 155,
                goodFormCue = "Solid straight plank line. Keep breathing steadily.",
                rangeCorrectionCue = "Align your hips level with your shoulders and ankles.",
                postureCorrectionCue = "Hips are dropping. Brace your abs and glutes to lift your hips."
            )

            id == "ex_side_plank" || name.contains("side plank") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.CORE_HOLD,
                isTimedHold = true,
                cameraInstruction = "Face the camera from the front while holding your side plank so shoulder, hip, and ankle align.",
                flexedAngleDeg = 152,
                extendedAngleDeg = 180,
                postureMinDeg = 152,
                goodFormCue = "Strong lateral alignment. Keep top hip stacked.",
                rangeCorrectionCue = "Drive your bottom hip upward to form a straight line.",
                postureCorrectionCue = "Lift your hip higher and keep your supporting shoulder stacked over your elbow."
            )

            id == "ex_superman" || name.contains("superman") || id == "ex_cat_cow" || name.contains("cat-cow") || id == "ex_worlds_greatest" || name.contains("stretch") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.CORE_HOLD,
                isTimedHold = true,
                cameraInstruction = "Place camera 2 meters to your side so your spine, shoulders, and hips stay in frame.",
                flexedAngleDeg = 135,
                extendedAngleDeg = 180,
                postureMinDeg = 135,
                goodFormCue = "Smooth, controlled spinal alignment. Keep your neck neutral.",
                rangeCorrectionCue = "Move gently through your comfortable range without forcing your lower back.",
                postureCorrectionCue = "Relax your neck and breathe slowly into the stretch."
            )

            // --- HORIZONTAL PUSH (Push-ups, Bench, DB Incline, Fly, Band Press) ---
            id.contains("pushup") || name.contains("push-up") || name.contains("pushup") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.HORIZONTAL_PUSH,
                cameraInstruction = "Place phone low to your side showing head, shoulders, elbows, hips, and ankles.",
                flexedAngleDeg = 95,
                extendedAngleDeg = 155,
                postureMinDeg = 152,
                goodFormCue = "Crisp push-up tempo and straight body alignment.",
                rangeCorrectionCue = "Lower your chest slightly deeper until elbows bend near 90 degrees.",
                postureCorrectionCue = "Keep your hips from sagging. Tighten your core in a straight plank."
            )

            id in setOf("ex_bb_bench", "ex_db_incline", "ex_cable_fly", "ex_band_press") ||
                (group.equals("Chest", true)) -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.HORIZONTAL_PUSH,
                cameraInstruction = "Position camera at a 45-degree angle showing shoulders, elbows, and wrists clearly.",
                flexedAngleDeg = 98,
                extendedAngleDeg = 155,
                postureMinDeg = 130,
                goodFormCue = "Controlled chest press path with stable shoulders.",
                rangeCorrectionCue = "Control the lowering phase until elbows reach roughly 90 degrees, then press to full extension.",
                postureCorrectionCue = "Keep shoulder blades tucked back and wrists stacked above elbows."
            )

            // --- VERTICAL PUSH (DB OHP, Barbell OHP, Pike Push-Up) ---
            id in setOf("ex_db_ohp", "ex_bb_ohp", "ex_pike_pushup") ||
                name.contains("overhead press") || name.contains("shoulder press") || name.contains("pike") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.VERTICAL_PUSH,
                cameraInstruction = "Face the camera 2 meters back with overhead space so wrists, elbows, shoulders, and hips stay visible.",
                flexedAngleDeg = 95,
                extendedAngleDeg = 155,
                postureMinDeg = 155,
                goodFormCue = "Strong overhead lockout with balanced left and right arms.",
                rangeCorrectionCue = "Press all the way overhead until arms extend cleanly, then lower to shoulder height.",
                postureCorrectionCue = "Brace your ribs down and press both arms evenly without leaning back."
            )

            // --- SHOULDER ABDUCTION / MOBILITY / JUMPING JACKS ---
            id in setOf("ex_lateral_raise", "ex_face_pull", "ex_band_dislocates", "ex_jumping_jacks") ||
                name.contains("lateral raise") || name.contains("face pull") || name.contains("pass-through") || name.contains("jumping jack") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.SHOULDER_ABDUCTION,
                cameraInstruction = "Stand facing the camera 2–2.5 meters away with room for full arm sweep.",
                flexedAngleDeg = 32,
                extendedAngleDeg = if (id == "ex_jumping_jacks" || id == "ex_band_dislocates") 135 else 82,
                postureMinDeg = 158,
                goodFormCue = "Smooth shoulder arc with steady upright torso.",
                rangeCorrectionCue = "Raise elbows smoothly up to shoulder height before lowering with control.",
                postureCorrectionCue = "Avoid swinging your torso or shrugging your traps. Keep chest tall."
            )

            // --- VERTICAL PULL (Pull-Up, Lat Pulldown) ---
            id in setOf("ex_pullup", "ex_lat_pulldown") ||
                name.contains("pull-up") || name.contains("pulldown") || name.contains("chin-up") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.VERTICAL_PULL,
                cameraInstruction = "Place camera 2.5 meters in front or slightly angled so hands, elbows, shoulders, and hips are visible.",
                flexedAngleDeg = 88,
                extendedAngleDeg = 152,
                postureMinDeg = 150,
                goodFormCue = "Full lat stretch and strong elbow drive downward.",
                rangeCorrectionCue = "Pull elbows down further toward your ribs and extend arms smoothly at the top.",
                postureCorrectionCue = "Minimize body swing. Depress your shoulders before pulling."
            )

            // --- HORIZONTAL ROW & HIP HINGE (DB Row, BB Row, Seated Cable Row, RDL) ---
            id == "ex_rdl" || name.contains("deadlift") || name.contains("rdl") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.ROW_AND_HINGE,
                cameraInstruction = "Stand sideways to the camera 2.5 meters away so shoulders, hips, knees, and ankles stay in view.",
                flexedAngleDeg = 112,
                extendedAngleDeg = 162,
                postureMinDeg = 140,
                goodFormCue = "Clean hip hinge with neutral spine and full hip lockout.",
                rangeCorrectionCue = "Push hips back until you feel a hamstring stretch, then squeeze glutes to stand tall.",
                postureCorrectionCue = "Keep your spine flat and weights close to your shins—do not round your back."
            )

            id in setOf("ex_db_row", "ex_bb_row", "ex_seated_cable_row") ||
                name.contains("row") || group.equals("Back", true) -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.ROW_AND_HINGE,
                cameraInstruction = "Position camera to your side so shoulder, elbow, wrist, hip, and spine angle are clearly visible.",
                flexedAngleDeg = 95,
                extendedAngleDeg = 152,
                postureMinDeg = 115,
                goodFormCue = "Controlled row pulling elbow toward hip with a steady spine.",
                rangeCorrectionCue = "Drive elbows all the way back past your torso and let lats stretch forward smoothly.",
                postureCorrectionCue = "Hold your torso angle steady—avoid jerking your lower back to lift the weight."
            )

            // --- ELBOW CURL (Biceps) ---
            id in setOf("ex_db_curl", "ex_ez_curl", "ex_hammer_curl") ||
                name.contains("curl") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.ELBOW_CURL,
                cameraInstruction = "Stand at a 45-degree side angle 2 meters back showing shoulders, elbows, wrists, and hips.",
                flexedAngleDeg = 62,
                extendedAngleDeg = 150,
                postureMinDeg = 160,
                goodFormCue = "Strict bicep curl with pinned elbows and full extension.",
                rangeCorrectionCue = "Lower the weight all the way down before curling fully toward your shoulders.",
                postureCorrectionCue = "Keep your elbows pinned by your ribs and stop swinging your upper body."
            )

            // --- ELBOW EXTENSION (Triceps & Dips) ---
            id in setOf("ex_tricep_pushdown", "ex_bench_dips", "ex_overhead_tricep") ||
                name.contains("tricep") || name.contains("dip") || group.equals("Arms", true) -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.ELBOW_EXTENSION,
                cameraInstruction = "Position camera sideways 2 meters away so shoulder, elbow, and wrist hinge stays completely visible.",
                flexedAngleDeg = 92,
                extendedAngleDeg = 158,
                postureMinDeg = 150,
                goodFormCue = "Clean tricep lockout with stationary upper arms.",
                rangeCorrectionCue = "Extend your forearms completely at lockout after bending near 90 degrees.",
                postureCorrectionCue = "Keep upper arms fixed in place so triceps do the work instead of shoulders."
            )

            // --- CALF RAISE ---
            id == "ex_calf_raise" || name.contains("calf") -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.ANKLE_CALF,
                cameraInstruction = "Stand sideways 2 meters from the camera so hips, knees, ankles, and feet are clearly visible.",
                flexedAngleDeg = 165,
                extendedAngleDeg = 176,
                postureMinDeg = 162,
                goodFormCue = "Steady upright calf raise with controlled pause at the top.",
                rangeCorrectionCue = "Rise high onto the balls of your feet, pause one second, and lower heels fully.",
                postureCorrectionCue = "Keep knees straight without locking harshly and maintain tall posture."
            )

            // --- KNEE-DOMINANT LOWER BODY (Squats, Lunges, Leg Press) ---
            id in setOf("ex_bw_squat", "ex_goblet_squat", "ex_bb_squat", "ex_lunges", "ex_leg_press") ||
                name.contains("squat") || name.contains("lunge") || name.contains("leg press") || group.equals("Legs", true) -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.KNEE_DOMINANT,
                cameraInstruction = "Stand 2.5 meters back at a 45-degree side angle showing full body from head to ankles.",
                flexedAngleDeg = 102,
                extendedAngleDeg = 160,
                postureMinDeg = 75,
                goodFormCue = "Balanced lower-body depth with proud chest and grounded heels.",
                rangeCorrectionCue = "Sit hips slightly deeper toward parallel before driving smoothly back up.",
                postureCorrectionCue = "Keep your chest lifted and spine neutral—avoid collapsing forward."
            )

            // --- CORE REPS & CARDIO (Dead Bug, Hanging Knee Raise, Mountain Climbers, Walk/Run) ---
            else -> ExerciseFormProfile(
                exerciseId = exercise.id,
                displayName = exercise.name,
                muscleGroup = group,
                pattern = BiomechPattern.CORE_AND_CARDIO_REPS,
                cameraInstruction = "Position camera 2.5 meters to your side so shoulders, hips, knees, and ankles stay inside frame.",
                flexedAngleDeg = 105,
                extendedAngleDeg = 152,
                postureMinDeg = 148,
                goodFormCue = "Rhythmic, controlled tempo with braced core.",
                rangeCorrectionCue = "Bring knees smoothly through full range while keeping movement controlled.",
                postureCorrectionCue = "Keep your core braced and avoid arching or twisting your lower back."
            )
        }
    }
}
