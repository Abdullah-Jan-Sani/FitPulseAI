package com.fitpulse.ai.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.fitpulse.ai.BuildConfig
import com.fitpulse.ai.data.model.ExerciseEntity
import com.fitpulse.ai.data.model.RecoveryLogEntity
import com.fitpulse.ai.data.model.RoutineExerciseItem
import com.fitpulse.ai.data.model.UserEntity
import com.fitpulse.ai.data.model.UserPreferencesEntity
import com.fitpulse.ai.data.model.WorkoutLogEntity
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class GeneratedWorkoutPlan(
    val title: String,
    val targetMuscles: List<String>,
    val difficulty: String,
    val estimatedDurationMin: Int,
    val exercises: List<RoutineExerciseItem>,
    val coachNotes: String,
    val sourceEngine: String // "Gemini AI" or "FitPulse Offline Adaptive Engine"
)

data class FoodVisionCandidate(
    val name: String,
    val servingSize: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val confidenceNote: String,
    val isFromCloudVision: Boolean
)

data class WorkoutGenerationInput(
    val goals: List<String>,
    val experience: String,
    val equipment: String,
    val durationMin: Int,
    val targetBodyParts: List<String>,
    val energyLevel: Int,
    val sorenessLevel: Int,
    val trainingFrequencyDays: Int,
    val recentWorkoutsCount: Int,
    val latestReadinessScore: Int?
)

class GeminiAiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    var runtimeApiKey: String = BuildConfig.GEMINI_API_KEY

    val isGeminiConfigured: Boolean
        get() = runtimeApiKey.isNotBlank()

    suspend fun generateWorkout(
        input: WorkoutGenerationInput,
        exerciseLibrary: List<ExerciseEntity>
    ): GeneratedWorkoutPlan = withContext(Dispatchers.IO) {
        if (isGeminiConfigured) {
            val cloudResult = runCatching { callGeminiWorkout(input, exerciseLibrary) }.getOrNull()
            if (cloudResult != null && cloudResult.exercises.isNotEmpty()) {
                return@withContext cloudResult
            }
        }
        generateAdaptiveLocalWorkout(input, exerciseLibrary)
    }

    private fun callGeminiWorkout(
        input: WorkoutGenerationInput,
        exerciseLibrary: List<ExerciseEntity>
    ): GeneratedWorkoutPlan? {
        val prompt = buildString {
            appendLine("You are FITPULSE AI, a certified strength and conditioning assistant.")
            appendLine("Generate a safe, structured workout plan as strict JSON ONLY (no markdown fences).")
            appendLine("User profile: goals=${input.goals.joinToString()}, experience=${input.experience}, equipment=${input.equipment}, durationMin=${input.durationMin}, targetBodyParts=${input.targetBodyParts.joinToString()}, energy=${input.energyLevel}/10, soreness=${input.sorenessLevel}/10, readiness=${input.latestReadinessScore ?: "unknown"}.")
            appendLine("Never encourage training through pain or extreme exhaustion.")
            appendLine("Return JSON schema:")
            appendLine("""{"title":"...","difficulty":"Beginner|Intermediate|Advanced","estimatedDurationMin":40,"coachNotes":"...","exercises":[{"name":"...","targetMuscle":"...","sets":3,"reps":"10-12","restSeconds":60,"equipment":"...","instructions":"...","easierAlternative":"...","progressionSuggestion":"..."}]}""")
        }

        val text = invokeGeminiText(prompt) ?: return null
        val cleaned = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val obj = gson.fromJson(cleaned, JsonObject::class.java) ?: return null
        val arr = obj.getAsJsonArray("exercises") ?: return null

        val items = arr.mapIndexedNotNull { idx, elem ->
            val e = elem.asJsonObject
            val name = e.get("name")?.asString ?: return@mapIndexedNotNull null
            val matchedLib = exerciseLibrary.firstOrNull { it.name.equals(name, ignoreCase = true) }
            RoutineExerciseItem(
                exerciseId = matchedLib?.id ?: "ai_ex_$idx",
                name = name,
                targetMuscle = e.get("targetMuscle")?.asString ?: matchedLib?.muscleGroup ?: "Full Body",
                sets = e.get("sets")?.asInt?.coerceIn(1, 6) ?: 3,
                reps = e.get("reps")?.asString ?: "10-12",
                restSeconds = e.get("restSeconds")?.asInt?.coerceIn(20, 180) ?: 60,
                equipment = e.get("equipment")?.asString ?: input.equipment,
                instructions = e.get("instructions")?.asString ?: matchedLib?.instructions ?: "Perform with smooth, controlled tempo.",
                easierAlternative = e.get("easierAlternative")?.asString ?: matchedLib?.easierAlternative ?: "Reduce load or range of motion",
                progressionSuggestion = e.get("progressionSuggestion")?.asString ?: matchedLib?.progressionTip ?: "Add 1–2 reps next week when form feels crisp."
            )
        }
        if (items.isEmpty()) return null

        return GeneratedWorkoutPlan(
            title = obj.get("title")?.asString ?: "AI Personalized Session",
            targetMuscles = items.map { it.targetMuscle }.distinct(),
            difficulty = obj.get("difficulty")?.asString ?: input.experience,
            estimatedDurationMin = obj.get("estimatedDurationMin")?.asInt ?: input.durationMin,
            exercises = items,
            coachNotes = obj.get("coachNotes")?.asString ?: "Generated with Gemini AI based on your equipment and readiness.",
            sourceEngine = "Gemini AI"
        )
    }

    private fun generateAdaptiveLocalWorkout(
        input: WorkoutGenerationInput,
        exerciseLibrary: List<ExerciseEntity>
    ): GeneratedWorkoutPlan {
        val isLowReadiness = input.energyLevel <= 4 || input.sorenessLevel >= 7 || (input.latestReadinessScore != null && input.latestReadinessScore < 50)
        val targets = if (input.targetBodyParts.isEmpty() || input.targetBodyParts.contains("Full Body")) {
            listOf("Chest", "Back", "Legs", "Shoulders", "Core")
        } else {
            input.targetBodyParts
        }

        // Filter exercises compatible with selected equipment
        val compatible = exerciseLibrary.filter { ex ->
            when {
                input.equipment.contains("Commercial", ignoreCase = true) -> true
                input.equipment.contains("Local", ignoreCase = true) ->
                    ex.equipment != "Commercial Gym" || ex.specificMachine.contains("Bench", true)
                input.equipment.contains("Dumbbell", ignoreCase = true) ->
                    ex.equipment in listOf("Dumbbells", "Bodyweight", "Resistance Bands")
                input.equipment.contains("Band", ignoreCase = true) ->
                    ex.equipment in listOf("Resistance Bands", "Bodyweight")
                input.equipment.contains("Pull-up", ignoreCase = true) ->
                    ex.equipment in listOf("Pull-up Bar", "Bodyweight")
                else -> ex.equipment == "Bodyweight"
            }
        }.ifEmpty { exerciseLibrary }

        val targetCount = when {
            input.durationMin <= 20 -> 4
            input.durationMin <= 35 -> 5
            input.durationMin <= 50 -> 6
            else -> 7
        }

        val chosen = mutableListOf<ExerciseEntity>()
        val shuffled = compatible.shuffled()

        // Pick exercises evenly across requested body parts
        for (part in targets) {
            val matches = shuffled.filter { it.muscleGroup.equals(part, ignoreCase = true) && it !in chosen }
            val perPart = (targetCount / targets.size).coerceAtLeast(1)
            chosen.addAll(matches.take(perPart))
        }
        // Fill remaining slots from matching body parts or mobility/core
        val extraPool = shuffled.filter { ex ->
            ex !in chosen && (targets.any { it.equals(ex.muscleGroup, true) } || ex.muscleGroup in listOf("Core", "Mobility"))
        }
        chosen.addAll(extraPool.take((targetCount - chosen.size).coerceAtLeast(0)))

        val baseSets = when {
            isLowReadiness -> 2
            input.experience == "Advanced" -> 4
            input.experience == "Intermediate" -> 3
            else -> 3
        }
        val repsScheme = when {
            isLowReadiness -> "10-12 (light)"
            input.goals.any { it.contains("Strength", true) } -> "6-8"
            input.goals.any { it.contains("Endurance", true) } -> "15-20"
            input.goals.any { it.contains("Mobility", true) } -> "8-10 slow"
            else -> "10-12"
        }
        val restSec = when {
            input.goals.any { it.contains("Strength", true) } -> 90
            input.goals.any { it.contains("Endurance", true) } -> 45
            else -> 60
        }

        val routineItems = chosen.take(targetCount).map { ex ->
            RoutineExerciseItem(
                exerciseId = ex.id,
                name = ex.name,
                targetMuscle = ex.muscleGroup,
                sets = baseSets,
                reps = if (ex.name.contains("Plank", true)) "30-45 sec" else repsScheme,
                restSeconds = restSec,
                equipment = ex.equipment,
                instructions = ex.instructions,
                easierAlternative = ex.easierAlternative.ifBlank { "Reduce weight or tempo" },
                progressionSuggestion = ex.progressionTip.ifBlank { "Increase reps by 1–2 before adding load." }
            )
        }

        val titlePrefix = if (isLowReadiness) "Recovery-Smart" else input.goals.firstOrNull()?.split(" ")?.firstOrNull() ?: "Adaptive"
        val bodySummary = if (targets.size >= 4) "Full Body" else targets.joinToString(" & ")
        val notes = if (isLowReadiness) {
            "Volume has been automatically dialed back based on your energy/soreness check-in. Focus on smooth form and stop if anything feels painful."
        } else {
            "Tailored for ${input.experience} level using ${input.equipment} (${input.durationMin} min). Add a 5-minute dynamic warm-up before set 1."
        }

        return GeneratedWorkoutPlan(
            title = "$titlePrefix $bodySummary Session",
            targetMuscles = routineItems.map { it.targetMuscle }.distinct(),
            difficulty = if (isLowReadiness) "Recovery / Light" else input.experience,
            estimatedDurationMin = input.durationMin,
            exercises = routineItems,
            coachNotes = notes,
            sourceEngine = "FitPulse Offline Adaptive Engine"
        )
    }

    suspend fun chatWithGymGpt(
        userMessage: String,
        allowUserContext: Boolean,
        user: UserEntity?,
        prefs: UserPreferencesEntity?,
        recentWorkouts: List<WorkoutLogEntity>,
        latestRecovery: RecoveryLogEntity?
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        if (isGeminiConfigured) {
            val contextBlock = if (allowUserContext && user != null) {
                buildString {
                    appendLine("User context (permitted by user):")
                    appendLine("- Name: ${user.displayName}, Age: ${if (user.age > 0) user.age else "unspecified"}")
                    if (prefs != null) {
                        appendLine("- Experience: ${prefs.experienceLevel}, Goals: ${prefs.fitnessGoalsCsv}, Equipment: ${prefs.equipmentCategory}")
                    }
                    appendLine("- Workouts logged: ${recentWorkouts.size}")
                    if (latestRecovery != null) {
                        appendLine("- Latest readiness: ${latestRecovery.readinessScore}/100, energy=${latestRecovery.energyLevel}/10, soreness=${latestRecovery.muscleSoreness}/10")
                    }
                }
            } else {
                "User opted out of personal profile context sharing."
            }

            val prompt = """
                You are GymGPT, the AI Fitness Coach inside FITPULSE AI.
                Rules:
                - You are NOT a medical professional. Never diagnose injuries/conditions or prescribe medical treatment.
                - Never encourage extreme exercise, training through pain, or restrictive dieting (especially for under-18 users).
                - Keep answers structured, practical, motivating, and concise (under 220 words).
                $contextBlock
                User question: $userMessage
            """.trimIndent()

            val cloudReply = runCatching { invokeGeminiText(prompt) }.getOrNull()
            if (!cloudReply.isNullOrBlank()) {
                return@withContext cloudReply.trim() to "gemini"
            }
        }

        buildOfflineCoachReply(userMessage, allowUserContext, user, prefs, recentWorkouts, latestRecovery) to "local"
    }

    private fun buildOfflineCoachReply(
        query: String,
        allowContext: Boolean,
        user: UserEntity?,
        prefs: UserPreferencesEntity?,
        recentWorkouts: List<WorkoutLogEntity>,
        latestRecovery: RecoveryLogEntity?
    ): String {
        val q = query.lowercase()
        val equip = if (allowContext) prefs?.equipmentCategory ?: "your available equipment" else "your equipment"
        val readinessNote = if (allowContext && latestRecovery != null) {
            "\n\nBased on your latest readiness score (${latestRecovery.readinessScore}/100), ${latestRecovery.recommendation}"
        } else ""

        return when {
            q.contains("pain") || q.contains("injur") || q.contains("hurt") || q.contains("sharp") ->
                "Please don't push through sharp or joint pain. Pause any movement that aggravates the area, switch to gentle pain-free mobility or rest, and consult a qualified doctor or physiotherapist for an evaluation. (GymGPT is an AI assistant, not a medical professional.)"

            q.contains("protein") || q.contains("diet") || q.contains("eat") || q.contains("nutrition") || q.contains("roti") || q.contains("biryani") || q.contains("daal") ->
                "For sustainable fitness nutrition, build meals around a steady protein source (eggs, grilled chicken, fish, daal/chana, Greek yogurt or dahi), complex carbs (whole-wheat roti, oats, rice), colorful vegetables, and healthy fats. Pakistani home meals like 1–2 whole-wheat rotis with daal or chicken karahi + kachumber salad + dahi give a balanced macro profile. Use the Nutrition tab to log estimates and keep hydration steady."

            q.contains("recover") || q.contains("sore") || q.contains("tired") || q.contains("fatigue") || q.contains("sleep") ->
                "Recovery is where adaptation actually happens! When soreness or fatigue is high:\n• Prioritize 7–9 hours of quality sleep and steady hydration.\n• Replace heavy lifts with 15–20 minutes of walking + Cat-Cow and World's Greatest Stretch.\n• Keep protein intake consistent even on rest days.$readinessNote"

            q.contains("substitute") || q.contains("alternative") || q.contains("replace") || q.contains("equipment") ->
                "Smart equipment swaps for $equip:\n• Bench Press → Push-Ups, Incline Dumbbell Press, or Band Chest Press\n• Lat Pulldown / Pull-Up → Single-Arm Dumbbell Row or Resistance Band Pulldown\n• Barbell Squat → Goblet Squat, Split Squat, or Bodyweight Tempo Squat\n• Cable Face Pull → Resistance Band Pull-Aparts\n\nOpen the Exercise Library or AI Workout Generator to swap any movement in one tap."

            q.contains("push") || q.contains("squat") || q.contains("form") || q.contains("plank") || q.contains("lunge") ->
                "Key technique fundamentals:\n• Brace your core before every rep and move smoothly through a controlled tempo.\n• Push-ups: elbows ~45° from ribs, straight line head-to-heels.\n• Squats: sit hips back, keep heels grounded, knees tracking over toes.\n• Try the on-device AI Form Checker tab for live pose skeleton tracking and rep counting!"

            q.contains("progress") || q.contains("overload") || q.contains("strong") || q.contains("muscle") -> {
                val countInfo = if (allowContext) "You have logged ${recentWorkouts.size} completed session(s) so far. " else ""
                "${countInfo}Progressive overload works best gradually:\n1. First lock in crisp form at the top of your target rep range (e.g., 3×12).\n2. Then increase load by 2.5%–5% (or move up 1 tier in the Skill Tree) and rebuild reps.\n3. Track every set in Active Workout so Analytics can chart your real volume and PRs."
            }

            else -> {
                val greeting = if (allowContext && !user?.displayName.isNullOrBlank()) "Hey ${user!!.displayName}! " else ""
                "${greeting}I'm GymGPT (currently running in Offline Knowledge Mode—add a Gemini API key in Settings or local.properties for live cloud AI).\n\nI can help you with:\n• Workout structuring for $equip\n• Exercise alternatives & technique cues\n• Recovery adjustments & soreness planning\n• Balanced nutrition & Pakistani meal tips\n\nAsk me anything specific about your training today!$readinessNote"
            }
        }
    }

    /**
     * Analyzes a captured meal bitmap via Gemini Vision API when configured.
     * NEVER pretends offline analysis ran cloud vision—returns honest status so user can review/edit.
     */
    suspend fun analyzeFoodImage(bitmap: Bitmap): Result<List<FoodVisionCandidate>> = withContext(Dispatchers.IO) {
        if (!isGeminiConfigured) {
            return@withContext Result.failure(
                IllegalStateException("Gemini Vision API key is not configured yet. Add GEMINI_API_KEY in local.properties or Settings to enable live AI photo recognition, or select/customize your meal below.")
            )
        }
        try {
            val scaled = Bitmap.createScaledBitmap(bitmap, 640, (640f * bitmap.height / bitmap.width.coerceAtLeast(1)).toInt().coerceIn(240, 640), true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

            val prompt = """
                Identify the food items visible in this meal photo (including Pakistani/South Asian dishes like roti, chapati, daal, biryani, karahi, chana, yogurt if present).
                Return STRICT JSON array ONLY (no markdown):
                [{"name":"...","servingSize":"...","calories":250,"proteinG":12.0,"carbsG":30.0,"fatG":8.0,"fiberG":3.0,"confidenceNote":"Estimated portion"}]
            """.trimIndent()

            val bodyJson = JsonObject().apply {
                val contents = JsonArray()
                val contentObj = JsonObject()
                val parts = JsonArray()
                parts.add(JsonObject().apply { addProperty("text", prompt) })
                parts.add(JsonObject().apply {
                    add("inline_data", JsonObject().apply {
                        addProperty("mime_type", "image/jpeg")
                        addProperty("data", base64)
                    })
                })
                contentObj.addProperty("role", "user")
                contentObj.add("parts", parts)
                contents.add(contentObj)
                add("contents", contents)
            }

            val raw = executeGeminiRequest(bodyJson)
                ?: return@withContext Result.failure(IllegalStateException("Vision AI returned an empty response."))
            val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val arr = gson.fromJson(cleaned, JsonArray::class.java)
                ?: return@withContext Result.failure(IllegalStateException("Could not parse Vision AI JSON."))

            val items = arr.mapNotNull { el ->
                val o = el.asJsonObject
                val name = o.get("name")?.asString ?: return@mapNotNull null
                FoodVisionCandidate(
                    name = name,
                    servingSize = o.get("servingSize")?.asString ?: "1 estimated serving",
                    calories = o.get("calories")?.asInt ?: 200,
                    proteinG = o.get("proteinG")?.asDouble ?: 8.0,
                    carbsG = o.get("carbsG")?.asDouble ?: 25.0,
                    fatG = o.get("fatG")?.asDouble ?: 7.0,
                    fiberG = o.get("fiberG")?.asDouble ?: 2.0,
                    confidenceNote = o.get("confidenceNote")?.asString ?: "AI estimate—please review & adjust",
                    isFromCloudVision = true
                )
            }
            if (items.isEmpty()) Result.failure(IllegalStateException("No food items could be identified clearly."))
            else Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reviews compact numeric joint-angle telemetry (~200 bytes, zero video upload) after a form-check set.
     */
    suspend fun reviewFormTelemetry(telemetry: FormTelemetrySummary): String = withContext(Dispatchers.IO) {
        val metricLine = if (telemetry.isTimedHold) {
            "${telemetry.holdSeconds}s aligned hold over ${telemetry.durationSeconds}s"
        } else {
            "${telemetry.repsCount} reps in ${telemetry.durationSeconds}s"
        }

        if (isGeminiConfigured) {
            val prompt = buildString {
                appendLine("You are FITPULSE AI's biomechanics voice coach.")
                appendLine("Give a concise 3-sentence form review based on on-device pose telemetry (no markdown bullets, natural spoken tone).")
                appendLine("Exercise: ${telemetry.exerciseName} (${telemetry.muscleGroup}).")
                appendLine("Result: $metricLine. Angle range: ${telemetry.minPrimaryAngleDeg}° to ${telemetry.maxPrimaryAngleDeg}°.")
                appendLine("Form alerts (${telemetry.faultEventsCount}): ${telemetry.topCorrectionNote}.")
            }
            val cloud = runCatching { invokeGeminiText(prompt) }.getOrNull()?.trim()
            if (!cloud.isNullOrBlank()) return@withContext cloud
        }

        val correctionAdvice = if (telemetry.faultEventsCount > 0) {
            "Focus next set on this cue: ${telemetry.topCorrectionNote}"
        } else {
            "Your alignment stayed consistent across the set with a ${telemetry.minPrimaryAngleDeg}° to ${telemetry.maxPrimaryAngleDeg}° range."
        }
        "Completed $metricLine on ${telemetry.exerciseName}. $correctionAdvice Rest 60 to 90 seconds before your next set."
    }

    private fun invokeGeminiText(prompt: String): String? {
        val bodyJson = JsonObject().apply {
            val contents = JsonArray()
            val contentObj = JsonObject()
            val parts = JsonArray()
            parts.add(JsonObject().apply { addProperty("text", prompt) })
            contentObj.addProperty("role", "user")
            contentObj.add("parts", parts)
            contents.add(contentObj)
            add("contents", contents)
        }
        return executeGeminiRequest(bodyJson)
    }

    private fun executeGeminiRequest(bodyJson: JsonObject): String? {
        val key = runtimeApiKey.trim()
        if (key.isEmpty()) return null
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$key"
        val request = Request.Builder()
            .url(url)
            .post(gson.toJson(bodyJson).toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string()
            if (!response.isSuccessful) {
                Log.w("FitPulseGemini", "Gemini API HTTP ${response.code}: ${bodyStr?.take(300)}")
                return null
            }
            if (bodyStr.isNullOrBlank()) return null
            val root = gson.fromJson(bodyStr, JsonObject::class.java) ?: return null
            val parts = root.getAsJsonArray("candidates")
                ?.firstOrNull()?.asJsonObject
                ?.getAsJsonObject("content")
                ?.getAsJsonArray("parts")
                ?: return null

            val answerText = parts.mapNotNull { partEl ->
                val part = partEl.asJsonObject
                if (part.get("thought")?.asBoolean == true) null
                else part.get("text")?.asString
            }.joinToString("").trim()

            return answerText.ifEmpty {
                parts.firstOrNull()?.asJsonObject?.get("text")?.asString
            }
        }
    }
}
