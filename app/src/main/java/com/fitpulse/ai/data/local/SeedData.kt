package com.fitpulse.ai.data.local

import com.fitpulse.ai.data.model.ExerciseEntity
import com.fitpulse.ai.data.model.FoodItemEntity

data class SkillNode(
    val id: String,
    val category: String,
    val tier: Int,
    val title: String,
    val milestoneTarget: String,
    val prerequisiteId: String? = null,
    val tip: String
)

object SeedData {

    val bodyParts = listOf(
        "Chest", "Back", "Shoulders", "Biceps", "Triceps", "Forearms", "Legs", "Core", "Cardio", "Mobility"
    )

    val commercialGymEquipment = listOf(
        "Barbell & Power Rack",
        "Flat / Incline Bench",
        "Dumbbells (Full Rack)",
        "Cable Crossover Machine",
        "Lat Pulldown & Seated Row",
        "Leg Press Machine",
        "Smith Machine",
        "Hack Squat / Leg Extension",
        "Pec Deck / Chest Fly",
        "Dip & Pull-Up Assist Station",
        "Kettlebells",
        "Treadmill / Stationary Bike / Rower"
    )

    val localGymEquipment = listOf(
        "Standard Barbell & Plates",
        "Flat & Incline Bench",
        "Fixed / Adjustable Dumbbells",
        "Pulley Lat Pulldown",
        "Squat Stands",
        "Leg Press / Leg Curl Bench",
        "Pull-Up & Dip Bar",
        "EZ Curl Bar",
        "Weight Belt & Resistance Bands"
    )

    val foodCategories = listOf(
        "All",
        "Pakistani",
        "Fruits",
        "Vegetables",
        "Grains",
        "Dairy",
        "Meat and alternatives",
        "Legumes",
        "Nuts and seeds",
        "Beverages",
        "Prepared meals"
    )

    fun defaultExercises(): List<ExerciseEntity> = listOf(
        // CHEST
        ExerciseEntity(
            id = "ex_pushup",
            name = "Standard Push-Up",
            muscleGroup = "Chest",
            secondaryMuscles = "Triceps, Front Delts, Core",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Place hands slightly wider than shoulders, keep body in a straight plank line, lower chest toward the floor with elbows at ~45°, then press back up smoothly.",
            easierAlternative = "Incline Push-Up (hands on bench or wall)",
            progressionTip = "Progress to Pause Push-Ups or Diamond Push-Ups once you complete 3×15 with clean control."
        ),
        ExerciseEntity(
            id = "ex_incline_pushup",
            name = "Incline Push-Up",
            muscleGroup = "Chest",
            secondaryMuscles = "Triceps, Core",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Place hands on an elevated stable surface or bench. Brace your core and lower your chest smoothly toward the edge, then press back up.",
            easierAlternative = "Wall Push-Up",
            progressionTip = "Lower the incline height gradually until you reach floor Standard Push-Ups."
        ),
        ExerciseEntity(
            id = "ex_diamond_pushup",
            name = "Diamond Push-Up",
            muscleGroup = "Chest",
            secondaryMuscles = "Triceps, Inner Chest",
            equipment = "Bodyweight",
            difficulty = "Intermediate",
            instructions = "Position thumbs and index fingers together under your sternum, keep elbows tucked close to ribs, lower with control and drive up.",
            easierAlternative = "Standard Push-Up",
            progressionTip = "Progress to Archer Push-Ups or Weighted Push-Ups."
        ),
        ExerciseEntity(
            id = "ex_bb_bench",
            name = "Barbell Flat Bench Press",
            muscleGroup = "Chest",
            secondaryMuscles = "Triceps, Anterior Deltoid",
            equipment = "Commercial Gym",
            specificMachine = "Flat / Incline Bench & Barbell",
            difficulty = "Intermediate",
            instructions = "Plant feet firmly, retract shoulder blades, grip slightly wider than shoulders, lower bar to mid-chest under control, and press up smoothly.",
            easierAlternative = "Dumbbell Flat Bench Press",
            progressionTip = "Increase load by 2.5 kg once all sets hit the top of your target rep range."
        ),
        ExerciseEntity(
            id = "ex_db_incline",
            name = "Incline Dumbbell Press",
            muscleGroup = "Chest",
            secondaryMuscles = "Upper Chest, Shoulders, Triceps",
            equipment = "Dumbbells",
            specificMachine = "Flat & Incline Bench",
            difficulty = "Beginner",
            instructions = "Set bench to 30°. Press dumbbells up over upper chest, lower slowly until elbows reach ~90°, keeping wrists stacked over elbows.",
            easierAlternative = "Floor Dumbbell Press",
            progressionTip = "Add 1–2 reps per session before stepping up to the next dumbbell pair."
        ),
        ExerciseEntity(
            id = "ex_cable_fly",
            name = "Standing Cable Chest Fly",
            muscleGroup = "Chest",
            secondaryMuscles = "Anterior Deltoid",
            equipment = "Commercial Gym",
            specificMachine = "Cable Crossover Machine",
            difficulty = "Intermediate",
            instructions = "Set pulleys to chest height, stagger your stance, keep a soft bend in elbows, and bring handles together in a smooth hugging arc.",
            easierAlternative = "Resistance Band Chest Fly",
            progressionTip = "Hold a 1-second isometric squeeze at peak contraction."
        ),
        ExerciseEntity(
            id = "ex_band_press",
            name = "Resistance Band Chest Press",
            muscleGroup = "Chest",
            secondaryMuscles = "Triceps, Shoulders",
            equipment = "Resistance Bands",
            difficulty = "Beginner",
            instructions = "Anchor band behind your upper back, step forward into a split stance, and press handles forward until arms extend cleanly.",
            easierAlternative = "Wall Push-Up",
            progressionTip = "Step further forward or use a heavier resistance band."
        ),

        // BACK
        ExerciseEntity(
            id = "ex_pullup",
            name = "Pull-Up",
            muscleGroup = "Back",
            secondaryMuscles = "Biceps, Forearms, Rear Delts",
            equipment = "Pull-up Bar",
            specificMachine = "Pull-Up & Dip Bar",
            difficulty = "Advanced",
            instructions = "Grip bar slightly wider than shoulder width with palms away. Pull shoulder blades down and drive elbows toward ribs until chin clears the bar.",
            easierAlternative = "Band-Assisted Pull-Up or Inverted Row",
            progressionTip = "Add slow 3-second eccentrics or light added weight once hitting 3×10."
        ),
        ExerciseEntity(
            id = "ex_lat_pulldown",
            name = "Lat Pulldown",
            muscleGroup = "Back",
            secondaryMuscles = "Biceps, Rhomboids",
            equipment = "Local Gym",
            specificMachine = "Pulley Lat Pulldown",
            difficulty = "Beginner",
            instructions = "Sit tall with thighs secured, grip wide, pull bar smoothly toward your upper collarbone while squeezing shoulder blades down and back.",
            easierAlternative = "Resistance Band Pulldown",
            progressionTip = "Increase cable pin weight gradually when form stays strict without swinging."
        ),
        ExerciseEntity(
            id = "ex_db_row",
            name = "Single-Arm Dumbbell Row",
            muscleGroup = "Back",
            secondaryMuscles = "Lats, Rhomboids, Biceps",
            equipment = "Dumbbells",
            specificMachine = "Flat & Incline Bench",
            difficulty = "Beginner",
            instructions = "Support one hand and knee on a bench, keep spine neutral, pull dumbbell toward your hip pocket, pause briefly, and lower with control.",
            easierAlternative = "Chest-Supported Dumbbell Row",
            progressionTip = "Focus on full lat stretch at the bottom and zero torso twist."
        ),
        ExerciseEntity(
            id = "ex_bb_row",
            name = "Bent-Over Barbell Row",
            muscleGroup = "Back",
            secondaryMuscles = "Lats, Traps, Lower Back",
            equipment = "Local Gym",
            specificMachine = "Standard Barbell & Plates",
            difficulty = "Intermediate",
            instructions = "Hinge at hips to ~45° with braced core and flat back. Pull bar toward lower ribs and lower under strict control.",
            easierAlternative = "Seated Cable Row",
            progressionTip = "Add 2.5 kg once you maintain solid hip hinge across all reps."
        ),
        ExerciseEntity(
            id = "ex_seated_cable_row",
            name = "Seated Cable Row",
            muscleGroup = "Back",
            secondaryMuscles = "Mid-Back, Lats, Biceps",
            equipment = "Commercial Gym",
            specificMachine = "Lat Pulldown & Seated Row",
            difficulty = "Beginner",
            instructions = "Sit upright with slight knee bend, pull V-handle to lower abdomen while driving elbows straight back and squeezing shoulder blades.",
            easierAlternative = "Resistance Band Seated Row",
            progressionTip = "Pause 1 second at peak contraction on every rep."
        ),
        ExerciseEntity(
            id = "ex_superman",
            name = "Prone Superman Back Extension",
            muscleGroup = "Back",
            secondaryMuscles = "Glutes, Spinal Erectors",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Lie face down with arms extended overhead. Lift chest, arms, and thighs slightly off the mat with a neutral neck, hold 2 seconds, and lower.",
            easierAlternative = "Alternating Bird-Dog",
            progressionTip = "Increase hold time to 3–5 seconds per rep."
        ),

        // SHOULDERS
        ExerciseEntity(
            id = "ex_db_ohp",
            name = "Seated Dumbbell Shoulder Press",
            muscleGroup = "Shoulders",
            secondaryMuscles = "Triceps, Upper Chest",
            equipment = "Dumbbells",
            specificMachine = "Flat & Incline Bench",
            difficulty = "Beginner",
            instructions = "Sit upright with core braced, hold dumbbells at ear level with elbows slightly forward, press overhead smoothly without overarching lower back.",
            easierAlternative = "Resistance Band Overhead Press",
            progressionTip = "Progress to Standing Overhead Press for extra core demand."
        ),
        ExerciseEntity(
            id = "ex_bb_ohp",
            name = "Standing Barbell Overhead Press",
            muscleGroup = "Shoulders",
            secondaryMuscles = "Triceps, Core, Upper Traps",
            equipment = "Local Gym",
            specificMachine = "Standard Barbell & Plates",
            difficulty = "Intermediate",
            instructions = "Unrack bar at collarbone height, squeeze glutes and abs, press bar straight overhead and lock out gently over mid-foot.",
            easierAlternative = "Seated Dumbbell Shoulder Press",
            progressionTip = "Micro-load with 1.25 kg plates for steady upper-body strength progression."
        ),
        ExerciseEntity(
            id = "ex_lateral_raise",
            name = "Dumbbell Lateral Raise",
            muscleGroup = "Shoulders",
            secondaryMuscles = "Side Delts, Traps",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Stand tall with dumbbells at sides, keep slight elbow bend, raise arms out to shoulder height leading gently with elbows, lower slowly.",
            easierAlternative = "Resistance Band Lateral Raise",
            progressionTip = "Use a controlled 3-second lowering tempo before increasing dumbbell weight."
        ),
        ExerciseEntity(
            id = "ex_pike_pushup",
            name = "Pike Push-Up",
            muscleGroup = "Shoulders",
            secondaryMuscles = "Triceps, Upper Chest",
            equipment = "Bodyweight",
            difficulty = "Intermediate",
            instructions = "Start in an inverted-V downward dog position, bend elbows to lower the crown of your head forward between hands, then press back up.",
            easierAlternative = "Incline Pike Push-Up",
            progressionTip = "Elevate feet on a low step to increase shoulder loading."
        ),
        ExerciseEntity(
            id = "ex_face_pull",
            name = "Cable Face Pull",
            muscleGroup = "Shoulders",
            secondaryMuscles = "Rear Delts, External Rotators",
            equipment = "Commercial Gym",
            specificMachine = "Cable Crossover Machine",
            difficulty = "Beginner",
            instructions = "Set rope attachment at eye height, pull handles toward forehead while externally rotating shoulders so knuckles point back.",
            easierAlternative = "Resistance Band Pull-Apart",
            progressionTip = "Prioritize clean rear-delt squeeze and shoulder health over heavy weight."
        ),

        // BICEPS
        ExerciseEntity(
            id = "ex_db_curl",
            name = "Alternating Dumbbell Bicep Curl",
            muscleGroup = "Biceps",
            secondaryMuscles = "Brachialis, Forearms",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Keep elbows pinned softly to your ribs, curl one dumbbell upward while rotating palm up, squeeze at the top, and lower slowly.",
            easierAlternative = "Resistance Band Bicep Curl",
            progressionTip = "Avoid torso momentum; add reps before increasing weight."
        ),
        ExerciseEntity(
            id = "ex_ez_curl",
            name = "EZ-Bar Bicep Curl",
            muscleGroup = "Biceps",
            secondaryMuscles = "Brachialis, Forearms",
            equipment = "Local Gym",
            specificMachine = "EZ Curl Bar",
            difficulty = "Beginner",
            instructions = "Grip the angled inner or outer curves of the EZ bar, stand tall, curl smoothly to shoulder height and lower under 2-second control.",
            easierAlternative = "Dumbbell Hammer Curl",
            progressionTip = "Progress load slowly while keeping elbows locked by your sides."
        ),
        ExerciseEntity(
            id = "ex_hammer_curl",
            name = "Dumbbell Hammer Curl",
            muscleGroup = "Biceps",
            secondaryMuscles = "Brachialis, Forearms, Grip",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Hold dumbbells with neutral palms facing each other, curl smoothly upward without swinging, and lower cleanly.",
            easierAlternative = "Band Hammer Curl",
            progressionTip = "Great for arm thickness and forearm/grip strength progression."
        ),
        ExerciseEntity(
            id = "ex_incline_db_curl",
            name = "Incline Dumbbell Curl",
            muscleGroup = "Biceps",
            secondaryMuscles = "Biceps Long Head, Forearms",
            equipment = "Dumbbells",
            difficulty = "Intermediate",
            instructions = "Sit back on a 45° incline bench with arms hanging straight down, curl both dumbbells up without drifting elbows forward, and lower into a full stretch.",
            easierAlternative = "Alternating Dumbbell Bicep Curl",
            progressionTip = "Use lighter weight and focus on a slow 3-second lowering phase."
        ),
        ExerciseEntity(
            id = "ex_concentration_curl",
            name = "Seated Concentration Curl",
            muscleGroup = "Biceps",
            secondaryMuscles = "Brachialis, Forearms",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Sit on a bench, brace the back of your upper arm against your inner thigh, curl smoothly toward your shoulder, squeeze for 1 second, and lower cleanly.",
            easierAlternative = "Supported Band Curl",
            progressionTip = "Eliminates cheating; match reps on both left and right arms."
        ),
        ExerciseEntity(
            id = "ex_cable_curl",
            name = "Cable Straight-Bar Bicep Curl",
            muscleGroup = "Biceps",
            secondaryMuscles = "Brachialis, Forearms",
            equipment = "Commercial Gym",
            specificMachine = "Cable Crossover Machine",
            difficulty = "Beginner",
            instructions = "Attach a straight or EZ bar to a low pulley, stand tall with elbows tucked at sides, curl upward against constant tension, and control the descent.",
            easierAlternative = "Resistance Band Bicep Curl",
            progressionTip = "Maintain steady tension at the bottom without resting the stack."
        ),

        // TRICEPS
        ExerciseEntity(
            id = "ex_tricep_pushdown",
            name = "Cable Rope Tricep Pushdown",
            muscleGroup = "Triceps",
            secondaryMuscles = "Lateral & Medial Tricep Heads",
            equipment = "Commercial Gym",
            specificMachine = "Cable Crossover Machine",
            difficulty = "Beginner",
            instructions = "Tuck elbows at sides, press rope handles down and slightly apart at full arm extension, then return smoothly to 90°.",
            easierAlternative = "Resistance Band Tricep Pushdown",
            progressionTip = "Keep shoulders steady and focus on full elbow extension."
        ),
        ExerciseEntity(
            id = "ex_bench_dips",
            name = "Bodyweight Bench Dips",
            muscleGroup = "Triceps",
            secondaryMuscles = "Front Delts, Chest",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Place palms on bench edge behind you, keep shoulders down and away from ears, lower smoothly to ~90° elbow bend, and press up.",
            easierAlternative = "Knee-Bent Bench Dips",
            progressionTip = "Progress to Parallel Bar Dips once comfortable."
        ),
        ExerciseEntity(
            id = "ex_overhead_tricep",
            name = "Overhead Dumbbell Tricep Extension",
            muscleGroup = "Triceps",
            secondaryMuscles = "Triceps Long Head",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Hold one dumbbell overhead with both hands, keep elbows pointing forward, lower behind head smoothly and extend back up.",
            easierAlternative = "Single-Arm Band Overhead Extension",
            progressionTip = "Maintain braced ribs and smooth full stretch."
        ),
        ExerciseEntity(
            id = "ex_skull_crusher",
            name = "EZ-Bar Skull Crusher",
            muscleGroup = "Triceps",
            secondaryMuscles = "Triceps Long & Lateral Heads, Forearms",
            equipment = "Local Gym",
            specificMachine = "EZ Curl Bar",
            difficulty = "Intermediate",
            instructions = "Lie on a flat bench holding the EZ bar above your chest. Keep upper arms angled slightly back, bend elbows to lower the bar near your forehead, and press up smoothly.",
            easierAlternative = "Overhead Dumbbell Tricep Extension",
            progressionTip = "Keep elbows tucked rather than flaring out to protect joints."
        ),
        ExerciseEntity(
            id = "ex_diamond_pushup",
            name = "Diamond Push-Ups",
            muscleGroup = "Triceps",
            secondaryMuscles = "Inner Chest, Front Delts, Core",
            equipment = "Bodyweight",
            difficulty = "Intermediate",
            instructions = "Set hands close together beneath your chest forming a triangle with thumbs and index fingers, lower your torso under control, and press strongly to lockout.",
            easierAlternative = "Incline Diamond Push-Ups",
            progressionTip = "Elevate feet or slow down the lowering tempo for added challenge."
        ),
        ExerciseEntity(
            id = "ex_cable_overhead_tricep",
            name = "Cable Rope Overhead Tricep Extension",
            muscleGroup = "Triceps",
            secondaryMuscles = "Triceps Long Head, Core",
            equipment = "Commercial Gym",
            specificMachine = "Cable Crossover Machine",
            difficulty = "Beginner",
            instructions = "Face away from the cable pulley holding the rope behind your head, brace your core, and extend forearms forward until elbows lock out smoothly.",
            easierAlternative = "Single-Arm Band Overhead Extension",
            progressionTip = "Pause briefly in the stretched position behind your head."
        ),

        // FOREARMS
        ExerciseEntity(
            id = "ex_wrist_curl",
            name = "Dumbbell Wrist Curl",
            muscleGroup = "Forearms",
            secondaryMuscles = "Wrist Flexors, Grip",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Rest forearms palm-up on your thighs or a bench with wrists hanging over the edge. Lower dumbbells smoothly toward your fingertips, then curl wrists upward.",
            easierAlternative = "Light Towel / Band Wrist Curl",
            progressionTip = "Build higher reps (15–20) with strict wrist-only motion."
        ),
        ExerciseEntity(
            id = "ex_reverse_wrist_curl",
            name = "Reverse Dumbbell Wrist Curl",
            muscleGroup = "Forearms",
            secondaryMuscles = "Wrist Extensors, Brachioradialis",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Rest forearms palm-down on a bench or your thighs with wrists over the edge. Extend knuckles smoothly upward, pause at the top, and lower slowly.",
            easierAlternative = "Light Band Wrist Extension",
            progressionTip = "Use lighter weight than palm-up curls and keep movements smooth."
        ),
        ExerciseEntity(
            id = "ex_reverse_ez_curl",
            name = "Reverse EZ-Bar Curl",
            muscleGroup = "Forearms",
            secondaryMuscles = "Brachioradialis, Biceps, Grip",
            equipment = "Local Gym",
            specificMachine = "EZ Curl Bar",
            difficulty = "Intermediate",
            instructions = "Hold the EZ bar with an overhand (palms-down) grip, keep elbows tucked at your sides, curl smoothly to shoulder height, and lower over 2–3 seconds.",
            easierAlternative = "Dumbbell Hammer Curl",
            progressionTip = "Great for forearm size, elbow resilience, and pulling grip strength."
        ),
        ExerciseEntity(
            id = "ex_farmers_walk",
            name = "Heavy Farmer's Walk",
            muscleGroup = "Forearms",
            secondaryMuscles = "Grip, Upper Traps, Core",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Pick up a pair of challenging dumbbells, stand tall with shoulders down and back, brace your core, and walk smoothly with controlled steps for 30–45 seconds.",
            easierAlternative = "Lighter Suitcase Carry",
            progressionTip = "Increase hold time or weight gradually while keeping posture upright."
        ),
        ExerciseEntity(
            id = "ex_dead_hang",
            name = "Pull-Up Bar Dead Hang",
            muscleGroup = "Forearms",
            secondaryMuscles = "Grip, Lats, Shoulders",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Grip a pull-up bar firmly with both hands, keep shoulders lightly engaged so they stay healthy, and hang steadily while breathing calmly for 20–60 seconds.",
            easierAlternative = "Feet-Assisted Bar Hang",
            progressionTip = "Progress toward one-arm assisted hangs or thicker towel grips."
        ),

        // LEGS
        ExerciseEntity(
            id = "ex_bw_squat",
            name = "Bodyweight Squat",
            muscleGroup = "Legs",
            secondaryMuscles = "Quads, Glutes, Core",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Stand shoulder-width apart with toes slightly turned out. Sit hips back and down while keeping chest proud and knees tracking over toes, then drive up.",
            easierAlternative = "Box / Chair Squat",
            progressionTip = "Progress to Goblet Squat or Bulgarian Split Squat."
        ),
        ExerciseEntity(
            id = "ex_goblet_squat",
            name = "Dumbbell Goblet Squat",
            muscleGroup = "Legs",
            secondaryMuscles = "Quads, Glutes, Upper Back",
            equipment = "Dumbbells",
            difficulty = "Beginner",
            instructions = "Hold a dumbbell vertically against your chest, brace your core, squat down smoothly between knees, and drive evenly through mid-foot.",
            easierAlternative = "Bodyweight Squat",
            progressionTip = "Add a 2-second pause at the bottom for greater control."
        ),
        ExerciseEntity(
            id = "ex_bb_squat",
            name = "Barbell Back Squat",
            muscleGroup = "Legs",
            secondaryMuscles = "Quads, Glutes, Core, Lower Back",
            equipment = "Commercial Gym",
            specificMachine = "Barbell & Power Rack",
            difficulty = "Intermediate",
            instructions = "Rest bar comfortably across upper traps, brace your trunk, descend smoothly to parallel or comfortable depth, and drive up evenly.",
            easierAlternative = "Goblet Squat or Leg Press",
            progressionTip = "Use safety pins in the rack and progress weight gradually with consistent depth."
        ),
        ExerciseEntity(
            id = "ex_lunges",
            name = "Forward / Reverse Lunges",
            muscleGroup = "Legs",
            secondaryMuscles = "Quads, Glutes, Balance",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Step smoothly forward or backward, lower back knee gently toward the floor with upright torso and front shin near vertical, then push back to standing.",
            easierAlternative = "Supported Split Squat",
            progressionTip = "Hold dumbbells at sides or progress to Bulgarian Split Squats."
        ),
        ExerciseEntity(
            id = "ex_leg_press",
            name = "45° Leg Press",
            muscleGroup = "Legs",
            secondaryMuscles = "Quads, Glutes",
            equipment = "Commercial Gym",
            specificMachine = "Leg Press Machine",
            difficulty = "Beginner",
            instructions = "Keep lower back and hips pressed into pad, place feet shoulder-width on sled, lower knees smoothly without lifting tailbone, and press without locking knees hard.",
            easierAlternative = "Goblet Squat",
            progressionTip = "Control a 2–3 second descent on every repetition."
        ),
        ExerciseEntity(
            id = "ex_rdl",
            name = "Dumbbell Romanian Deadlift",
            muscleGroup = "Legs",
            secondaryMuscles = "Hamstrings, Glutes, Lower Back",
            equipment = "Dumbbells",
            difficulty = "Intermediate",
            instructions = "Keep knees softly bent and dumbbells gliding close to thighs. Push hips straight back until hamstrings feel a firm stretch, then drive hips forward.",
            easierAlternative = "Bodyweight Glute Bridge",
            progressionTip = "Keep spine completely neutral; stop descent when hips stop moving back."
        ),
        ExerciseEntity(
            id = "ex_calf_raise",
            name = "Standing Calf Raise",
            muscleGroup = "Legs",
            secondaryMuscles = "Calves, Ankle Stability",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Stand on a flat floor or step edge, rise smoothly onto balls of feet, pause 1 second at peak height, and lower slowly.",
            easierAlternative = "Two-Leg Flat Floor Calf Raise",
            progressionTip = "Progress to Single-Leg Dumbbell Calf Raises."
        ),

        // CORE
        ExerciseEntity(
            id = "ex_plank",
            name = "Forearm Plank",
            muscleGroup = "Core",
            secondaryMuscles = "Abs, Obliques, Shoulders",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Stack elbows under shoulders, tighten glutes and abs to form a straight line from head to heels, and breathe steadily without letting hips sag.",
            easierAlternative = "Incline Plank or Knee Plank",
            progressionTip = "Progress to RKC Plank or Side Plank once holding 60 seconds cleanly."
        ),
        ExerciseEntity(
            id = "ex_dead_bug",
            name = "Dead Bug Core Stabilizer",
            muscleGroup = "Core",
            secondaryMuscles = "Deep Abs, Hip Flexors",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Lie on your back with knees bent at 90° and arms straight up. Gently press lower back into floor as you extend opposite arm and leg slowly.",
            easierAlternative = "Heel Taps",
            progressionTip = "Exhale slowly during extension to maintain flat lower back contact."
        ),
        ExerciseEntity(
            id = "ex_hanging_knee",
            name = "Hanging Knee Raise",
            muscleGroup = "Core",
            secondaryMuscles = "Abs, Grip, Forearms",
            equipment = "Pull-up Bar",
            specificMachine = "Pull-Up & Dip Bar",
            difficulty = "Intermediate",
            instructions = "Hang with active shoulders, avoid swinging, curl pelvis slightly upward as you draw knees toward chest, then lower slowly.",
            easierAlternative = "Lying Reverse Crunch",
            progressionTip = "Progress toward Straight-Leg Raises."
        ),
        ExerciseEntity(
            id = "ex_side_plank",
            name = "Side Plank",
            muscleGroup = "Core",
            secondaryMuscles = "Obliques, Glute Medius",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Support body on forearm and side of foot, lift hips into a straight diagonal line, and hold with steady breathing on each side.",
            easierAlternative = "Knee-Bent Side Plank",
            progressionTip = "Add slow hip dips or top-leg lift for extra challenge."
        ),

        // CARDIO
        ExerciseEntity(
            id = "ex_jumping_jacks",
            name = "Jumping Jacks",
            muscleGroup = "Cardio",
            secondaryMuscles = "Calves, Shoulders, Conditioning",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Jump feet wide while sweeping arms overhead, then return rhythmically with soft knee landings.",
            easierAlternative = "Low-Impact Step Jacks",
            progressionTip = "Use in 30–45 second conditioning intervals."
        ),
        ExerciseEntity(
            id = "ex_mountain_climbers",
            name = "Controlled Mountain Climbers",
            muscleGroup = "Cardio",
            secondaryMuscles = "Core, Shoulders, Hip Flexors",
            equipment = "Bodyweight",
            difficulty = "Intermediate",
            instructions = "Start in a high plank, drive alternating knees toward chest while keeping hips level and hands directly under shoulders.",
            easierAlternative = "Incline Slow Mountain Climbers",
            progressionTip = "Keep cadence crisp without bouncing your hips."
        ),
        ExerciseEntity(
            id = "ex_treadmill_intervals",
            name = "Incline Brisk Walk / Run Intervals",
            muscleGroup = "Cardio",
            secondaryMuscles = "Heart Health, Legs, Endurance",
            equipment = "Commercial Gym",
            specificMachine = "Treadmill / Stationary Bike / Rower",
            difficulty = "Beginner",
            instructions = "Warm up 5 minutes easy, then alternate 2 minutes brisk incline walk or moderate jog with 2 minutes easy recovery pace.",
            easierAlternative = "Steady Moderate Walk",
            progressionTip = "Gradually increase interval count or slight incline as aerobic fitness improves."
        ),

        // MOBILITY
        ExerciseEntity(
            id = "ex_cat_cow",
            name = "Cat-Cow Thoracic Mobility",
            muscleGroup = "Mobility",
            secondaryMuscles = "Spine, Shoulders, Hips",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "On hands and knees, inhale to gently arch spine and open chest, exhale to round spine smoothly while tucking pelvis.",
            easierAlternative = "Seated Spinal Flexion/Extension",
            progressionTip = "Pair with slow nasal breathing for active recovery days."
        ),
        ExerciseEntity(
            id = "ex_worlds_greatest",
            name = "World's Greatest Stretch",
            muscleGroup = "Mobility",
            secondaryMuscles = "Hip Flexors, Hamstrings, Thoracic Spine",
            equipment = "Bodyweight",
            difficulty = "Beginner",
            instructions = "Step into a deep lunge, place opposite hand on floor, rotate your chest open toward your front knee reaching arm skyward, then gently straighten front leg.",
            easierAlternative = "Half-Kneeling Hip Flexor Stretch",
            progressionTip = "Perform 4–5 slow reps per side before every lower-body or full-body workout."
        ),
        ExerciseEntity(
            id = "ex_band_dislocates",
            name = "Shoulder Band Pass-Throughs",
            muscleGroup = "Mobility",
            secondaryMuscles = "Shoulders, Chest, Upper Back",
            equipment = "Resistance Bands",
            difficulty = "Beginner",
            instructions = "Hold a light band wide with straight arms, slowly arc it overhead and behind your back within a comfortable pain-free range.",
            easierAlternative = "Wall Angels",
            progressionTip = "Widen grip whenever shoulders feel tight; never force painful range."
        )
    )

    fun defaultFoodItems(): List<FoodItemEntity> = listOf(
        // Authentic Pakistani Regional Foods & Homemade Meals
        FoodItemEntity(
            id = "food_roti",
            name = "Whole Wheat Roti (Chakki Atta)",
            brand = "Homemade Pakistani",
            category = "Grains",
            servingSize = "1 medium roti (~60g)",
            calories = 170,
            proteinG = 5.5,
            carbsG = 34.0,
            fatG = 1.5,
            fiberG = 4.5,
            sugarG = 0.8,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_chapati",
            name = "Tandoori Chapati / Phulka",
            brand = "Homemade / Tandoor",
            category = "Grains",
            servingSize = "1 chapati (~50g)",
            calories = 140,
            proteinG = 4.6,
            carbsG = 28.0,
            fatG = 1.0,
            fiberG = 3.8,
            sugarG = 0.5,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_basmati_rice",
            name = "Steamed Basmati Rice (Ublay Chawal)",
            brand = "Pakistani Staple",
            category = "Grains",
            servingSize = "1 cooked cup (~160g)",
            calories = 205,
            proteinG = 4.3,
            carbsG = 44.5,
            fatG = 0.5,
            fiberG = 0.8,
            sugarG = 0.1,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_daal_masoor",
            name = "Tarka Daal Masoor (Red Lentils)",
            brand = "Homemade Pakistani",
            category = "Legumes",
            servingSize = "1 bowl (~200g)",
            calories = 215,
            proteinG = 12.0,
            carbsG = 28.0,
            fatG = 6.0,
            fiberG = 6.5,
            sugarG = 2.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_daal_chana",
            name = "Daal Chana (Split Chickpea Lentil)",
            brand = "Homemade Pakistani",
            category = "Legumes",
            servingSize = "1 bowl (~200g)",
            calories = 245,
            proteinG = 13.5,
            carbsG = 33.0,
            fatG = 6.5,
            fiberG = 7.2,
            sugarG = 2.4,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_chicken_karahi",
            name = "Chicken Karahi (Desi Style)",
            brand = "Homemade / Restaurant",
            category = "Prepared meals",
            servingSize = "1 serving (~220g)",
            calories = 360,
            proteinG = 29.0,
            carbsG = 9.0,
            fatG = 23.0,
            fiberG = 2.0,
            sugarG = 3.5,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_chicken_biryani",
            name = "Chicken Biryani (Sindhi / Lahori)",
            brand = "Pakistani Classic",
            category = "Prepared meals",
            servingSize = "1 plate (~300g)",
            calories = 490,
            proteinG = 24.0,
            carbsG = 58.0,
            fatG = 18.0,
            fiberG = 3.2,
            sugarG = 3.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_chana_masala",
            name = "Lahori Chana / Chickpea Curry",
            brand = "Homemade Pakistani",
            category = "Legumes",
            servingSize = "1 bowl (~200g)",
            calories = 270,
            proteinG = 11.5,
            carbsG = 36.0,
            fatG = 9.0,
            fiberG = 8.0,
            sugarG = 4.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_dahi",
            name = "Plain Dahi (Homemade Yogurt)",
            brand = "Fresh Dairy",
            category = "Dairy",
            servingSize = "1 cup (~200g)",
            calories = 126,
            proteinG = 7.5,
            carbsG = 9.5,
            fatG = 6.5,
            fiberG = 0.0,
            sugarG = 8.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_aloo_paratha",
            name = "Aloo Paratha (Light Oil)",
            brand = "Homemade Pakistani",
            category = "Prepared meals",
            servingSize = "1 medium paratha (~130g)",
            calories = 310,
            proteinG = 7.0,
            carbsG = 46.0,
            fatG = 11.0,
            fiberG = 5.0,
            sugarG = 1.5,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_seekh_kabab",
            name = "Grilled Chicken Seekh Kabab",
            brand = "BBQ",
            category = "Meat and alternatives",
            servingSize = "2 skewers (~140g)",
            calories = 240,
            proteinG = 28.0,
            carbsG = 4.0,
            fatG = 12.0,
            fiberG = 0.8,
            sugarG = 1.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_haleem",
            name = "Chicken / Beef Haleem",
            brand = "Pakistani Traditional",
            category = "Prepared meals",
            servingSize = "1 bowl (~250g)",
            calories = 340,
            proteinG = 22.0,
            carbsG = 35.0,
            fatG = 12.0,
            fiberG = 5.5,
            sugarG = 2.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_salted_lassi",
            name = "Namkeen Lassi (Yogurt Drink)",
            brand = "Homemade",
            category = "Beverages",
            servingSize = "1 glass (~250ml)",
            calories = 95,
            proteinG = 5.0,
            carbsG = 7.5,
            fatG = 4.5,
            fiberG = 0.0,
            sugarG = 6.5,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_chai",
            name = "Doodh Patti Chai (Light Sugar)",
            brand = "Homemade",
            category = "Beverages",
            servingSize = "1 cup (~180ml)",
            calories = 115,
            proteinG = 4.0,
            carbsG = 14.0,
            fatG = 4.8,
            fiberG = 0.0,
            sugarG = 12.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_boiled_chana",
            name = "Boiled Kala Chana Chaat",
            brand = "Homemade Snack",
            category = "Legumes",
            servingSize = "1 bowl (~150g)",
            calories = 195,
            proteinG = 10.5,
            carbsG = 32.0,
            fatG = 3.0,
            fiberG = 8.5,
            sugarG = 3.5,
            isRegionalPakistani = true
        ),

        // Global Staples across All 9 Categories
        FoodItemEntity(
            id = "food_eggs_boiled",
            name = "Boiled Eggs (Whole)",
            category = "Meat and alternatives",
            servingSize = "2 large eggs (~100g)",
            calories = 155,
            proteinG = 12.6,
            carbsG = 1.1,
            fatG = 10.6,
            fiberG = 0.0,
            sugarG = 1.1,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_omelette",
            name = "2-Egg Desi Omelette (Onion & Tomato)",
            category = "Meat and alternatives",
            servingSize = "1 omelette (~140g)",
            calories = 210,
            proteinG = 13.5,
            carbsG = 4.0,
            fatG = 15.5,
            fiberG = 0.9,
            sugarG = 2.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_chicken_breast",
            name = "Grilled Chicken Breast (Boneless)",
            category = "Meat and alternatives",
            servingSize = "150g cooked",
            calories = 248,
            proteinG = 46.5,
            carbsG = 0.0,
            fatG = 5.4,
            fiberG = 0.0,
            sugarG = 0.0
        ),
        FoodItemEntity(
            id = "food_salmon",
            name = "Baked Salmon Fillet",
            category = "Meat and alternatives",
            servingSize = "150g cooked",
            calories = 310,
            proteinG = 33.0,
            carbsG = 0.0,
            fatG = 19.0,
            fiberG = 0.0,
            sugarG = 0.0
        ),
        FoodItemEntity(
            id = "food_oats",
            name = "Rolled Oats (Porridge / Daliya)",
            category = "Grains",
            servingSize = "50g dry oats",
            calories = 190,
            proteinG = 6.8,
            carbsG = 33.5,
            fatG = 3.5,
            fiberG = 5.2,
            sugarG = 0.6
        ),
        FoodItemEntity(
            id = "food_whole_wheat_bread",
            name = "Whole Wheat Toast",
            category = "Grains",
            servingSize = "2 slices (~60g)",
            calories = 150,
            proteinG = 6.0,
            carbsG = 27.0,
            fatG = 2.2,
            fiberG = 4.0,
            sugarG = 3.0
        ),
        FoodItemEntity(
            id = "food_banana",
            name = "Fresh Banana",
            category = "Fruits",
            servingSize = "1 medium (~118g)",
            calories = 105,
            proteinG = 1.3,
            carbsG = 27.0,
            fatG = 0.4,
            fiberG = 3.1,
            sugarG = 14.4
        ),
        FoodItemEntity(
            id = "food_apple",
            name = "Crisp Apple",
            category = "Fruits",
            servingSize = "1 medium (~182g)",
            calories = 95,
            proteinG = 0.5,
            carbsG = 25.0,
            fatG = 0.3,
            fiberG = 4.4,
            sugarG = 19.0
        ),
        FoodItemEntity(
            id = "food_dates",
            name = "Khajoor (Medjool / Ajwa Dates)",
            category = "Fruits",
            servingSize = "3 dates (~60g)",
            calories = 165,
            proteinG = 1.4,
            carbsG = 44.0,
            fatG = 0.2,
            fiberG = 4.0,
            sugarG = 38.0,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_mixed_salad",
            name = "Fresh Kachumber Salad (Cucumber, Tomato, Onion)",
            category = "Vegetables",
            servingSize = "1 large bowl (~150g)",
            calories = 45,
            proteinG = 1.6,
            carbsG = 9.5,
            fatG = 0.3,
            fiberG = 2.5,
            sugarG = 4.8,
            isRegionalPakistani = true
        ),
        FoodItemEntity(
            id = "food_broccoli",
            name = "Steamed Broccoli & Mixed Vegetables",
            category = "Vegetables",
            servingSize = "1 cup (~150g)",
            calories = 55,
            proteinG = 3.8,
            carbsG = 10.5,
            fatG = 0.5,
            fiberG = 4.2,
            sugarG = 2.6
        ),
        FoodItemEntity(
            id = "food_greek_yogurt",
            name = "Greek Yogurt (Plain Low-Fat)",
            category = "Dairy",
            servingSize = "170g cup",
            calories = 125,
            proteinG = 17.0,
            carbsG = 6.5,
            fatG = 3.2,
            fiberG = 0.0,
            sugarG = 5.5
        ),
        FoodItemEntity(
            id = "food_milk",
            name = "Low-Fat Milk",
            category = "Dairy",
            servingSize = "1 glass (~250ml)",
            calories = 110,
            proteinG = 8.4,
            carbsG = 12.0,
            fatG = 2.5,
            fiberG = 0.0,
            sugarG = 12.0
        ),
        FoodItemEntity(
            id = "food_almonds",
            name = "Roasted Almonds (Badam)",
            category = "Nuts and seeds",
            servingSize = "1 handful (~28g)",
            calories = 164,
            proteinG = 6.0,
            carbsG = 6.1,
            fatG = 14.2,
            fiberG = 3.5,
            sugarG = 1.2
        ),
        FoodItemEntity(
            id = "food_peanut_butter",
            name = "Natural Peanut Butter",
            category = "Nuts and seeds",
            servingSize = "2 tbsp (~32g)",
            calories = 190,
            proteinG = 7.5,
            carbsG = 6.5,
            fatG = 16.0,
            fiberG = 2.4,
            sugarG = 2.0
        ),
        FoodItemEntity(
            id = "food_whey",
            name = "Whey Protein Shake (with Water)",
            category = "Beverages",
            servingSize = "1 scoop (~30g)",
            calories = 120,
            proteinG = 24.0,
            carbsG = 3.0,
            fatG = 1.5,
            fiberG = 0.5,
            sugarG = 1.5
        ),
        FoodItemEntity(
            id = "food_green_tea",
            name = "Green Tea / Kahwa (Unsweetened)",
            category = "Beverages",
            servingSize = "1 cup (~240ml)",
            calories = 2,
            proteinG = 0.0,
            carbsG = 0.4,
            fatG = 0.0,
            fiberG = 0.0,
            sugarG = 0.0,
            isRegionalPakistani = true
        )
    )

    val skillTreeNodes: List<SkillNode> = listOf(
        // 1. Push-ups
        SkillNode("sk_pu_1", "Push-ups", 1, "Wall Push-Up", "3 × 15 controlled reps", null, "Keep body straight and elbows tucked at 45°."),
        SkillNode("sk_pu_2", "Push-ups", 2, "Incline Push-Up", "3 × 12 reps on bench", "sk_pu_1", "Lower chest gently to edge with tight core."),
        SkillNode("sk_pu_3", "Push-ups", 3, "Standard Push-Up", "3 × 15 clean reps", "sk_pu_2", "Full range of motion with zero hip sag."),
        SkillNode("sk_pu_4", "Push-ups", 4, "Diamond Push-Up", "3 × 12 reps", "sk_pu_3", "Emphasizes triceps and upper-chest stability."),
        SkillNode("sk_pu_5", "Push-ups", 5, "Archer Push-Up", "3 × 8 reps per side", "sk_pu_4", "Shift weight gradually to build unilateral push strength."),

        // 2. Pull-ups
        SkillNode("sk_pl_1", "Pull-ups", 1, "Active Dead Hang", "3 × 30 sec hold", null, "Build grip endurance and healthy shoulder mechanics."),
        SkillNode("sk_pl_2", "Pull-ups", 2, "Scapular Pulls", "3 × 10 reps", "sk_pl_1", "Depress shoulder blades with straight arms."),
        SkillNode("sk_pl_3", "Pull-ups", 3, "Slow Negative Pull-Up", "4 × 5 (4-sec descent)", "sk_pl_2", "Control every inch on the way down."),
        SkillNode("sk_pl_4", "Pull-ups", 4, "Strict Chin-Up / Pull-Up", "3 × 8 strict reps", "sk_pl_3", "Drive elbows down smoothly without kipping."),
        SkillNode("sk_pl_5", "Pull-ups", 5, "Chest-to-Bar / Weighted Pull-Up", "3 × 6 reps", "sk_pl_4", "Increase load gradually only when recovery is solid."),

        // 3. Squats
        SkillNode("sk_sq_1", "Squats", 1, "Assisted Box Squat", "3 × 15 reps", null, "Sit hips back smoothly while keeping heels flat."),
        SkillNode("sk_sq_2", "Squats", 2, "Full Bodyweight Squat", "3 × 20 reps", "sk_sq_1", "Maintain proud chest and knee-over-toe alignment."),
        SkillNode("sk_sq_3", "Squats", 3, "Goblet Squat", "3 × 12 reps", "sk_sq_2", "Brace trunk tightly against front load."),
        SkillNode("sk_sq_4", "Squats", 4, "Bulgarian Split Squat", "3 × 10 per leg", "sk_sq_3", "Builds single-leg strength and hip stability."),
        SkillNode("sk_sq_5", "Squats", 5, "Pistol Squat Progression", "3 × 5 per leg", "sk_sq_4", "Use box or counterweight until ankle mobility is ready."),

        // 4. Planks
        SkillNode("sk_pk_1", "Planks", 1, "Incline / Knee Plank", "3 × 30 sec", null, "Engage glutes and exhale steadily."),
        SkillNode("sk_pk_2", "Planks", 2, "Forearm Plank", "3 × 60 sec", "sk_pk_1", "Keep ribs stacked over pelvis."),
        SkillNode("sk_pk_3", "Planks", 3, "Side Plank (Both Sides)", "3 × 40 sec / side", "sk_pk_2", "Targets obliques and lateral hip stability."),
        SkillNode("sk_pk_4", "Planks", 4, "RKC Tension Plank", "4 × 25 sec max brace", "sk_pk_3", "Pull elbows slightly toward toes for high core activation."),

        // 5. Core
        SkillNode("sk_cr_1", "Core", 1, "Dead Bug", "3 × 12 alternating", null, "Keep lower back gently flat against mat."),
        SkillNode("sk_cr_2", "Core", 2, "Hollow Body Hold", "3 × 30 sec", "sk_cr_1", "Tuck ribs down and lengthen limbs gradually."),
        SkillNode("sk_cr_3", "Core", 3, "Hanging Knee Raise", "3 × 12 controlled", "sk_cr_2", "Curl pelvis upward without swinging."),
        SkillNode("sk_cr_4", "Core", 4, "L-Sit Tuck Progression", "4 × 15 sec", "sk_cr_3", "Depress shoulders hard on parallettes or floor."),

        // 6. Grip
        SkillNode("sk_gr_1", "Grip", 1, "Dumbbell Farmer Carry", "3 × 30 sec walk", null, "Walk tall with packed shoulders."),
        SkillNode("sk_gr_2", "Grip", 2, "Bar Dead Hang", "3 × 45 sec", "sk_gr_1", "Wrap thumbs fully around bar."),
        SkillNode("sk_gr_3", "Grip", 3, "Towel Hang / Pinch Hold", "3 × 25 sec", "sk_gr_2", "Develops crushing and pinch forearm strength."),

        // 7. Mobility
        SkillNode("sk_mb_1", "Mobility", 1, "Cat-Cow & Thoracic Opener", "Daily 5 min flow", null, "Move slowly with relaxed nasal breathing."),
        SkillNode("sk_mb_2", "Mobility", 2, "World's Greatest Stretch", "5 reps / side", "sk_mb_1", "Opens hips, hamstrings, and thoracic rotation."),
        SkillNode("sk_mb_3", "Mobility", 3, "Deep Resting Squat Hold", "2 min cumulative", "sk_mb_2", "Heels down or slightly elevated for ankle health."),

        // 8. Strength Exercises
        SkillNode("sk_st_1", "Strength exercises", 1, "Movement Mastery", "Log 5 tracked strength workouts", null, "Master tempo and bracing before chasing heavy loads."),
        SkillNode("sk_st_2", "Strength exercises", 2, "Progressive Overload Streak", "Beat prior reps/weight 3 sessions", "sk_st_1", "Small 2.5%–5% increases compound safely over months."),
        SkillNode("sk_st_3", "Strength exercises", 3, "Balanced Compound Foundation", "Track Push, Pull & Legs weekly", "sk_st_2", "Balanced volume prevents overuse and improves posture.")
    )
}