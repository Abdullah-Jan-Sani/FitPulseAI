package com.fitpulse.ai.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class BmiResult(
    val bmi: Double,
    val isMinor: Boolean,
    val categoryLabel: String,
    val explanation: String,
    val referenceInfo: String
)

data class EnergyEstimateResult(
    val isMinor: Boolean,
    val bmrKcal: Int,
    val tdeeKcal: Int,
    val activityMultiplier: Double,
    val activityDescription: String,
    val guidanceText: String
)

object HealthCalculators {

    /**
     * Exact formula: BMI = Weight (kg) / Height (m)^2.
     * Strictly avoids adult BMI categories for users under 18.
     */
    fun calculateBmi(weightKg: Double, heightCm: Double, ageYears: Int): BmiResult {
        val heightM = (heightCm / 100.0).coerceAtLeast(0.5)
        val rawBmi = weightKg / (heightM * heightM)
        val bmi = (rawBmi * 10.0).roundToInt() / 10.0

        if (ageYears in 1..17) {
            return BmiResult(
                bmi = bmi,
                isMinor = true,
                categoryLabel = "Youth / Pediatric Reference Needed",
                explanation = "Because you are under 18, adult BMI categories do not apply. Children and teens grow at different rates, so BMI is interpreted using age- and sex-specific pediatric BMI-for-age percentiles (WHO / CDC).",
                referenceInfo = "Please consult a pediatrician or qualified healthcare professional to interpret BMI-for-age percentiles. BMI is a simple screening number, not a medical diagnosis or a complete measure of health."
            )
        }

        val (category, explanation) = when {
            bmi < 18.5 -> "Underweight (Adult Reference)" to
                "Falls below the standard WHO adult reference range (18.5–24.9). Focus on nourishing balanced meals and progressive strength training if appropriate."
            bmi < 25.0 -> "Standard Adult Reference Range" to
                "Falls within the WHO adult reference range of 18.5–24.9. Continue prioritizing consistent movement, recovery, and balanced nutrition."
            bmi < 30.0 -> "Overweight (Adult Reference)" to
                "Falls in the 25.0–29.9 adult reference band. Note that BMI does not distinguish muscle mass from body fat—athletes often score higher."
            else -> "Obese Range (Adult Reference)" to
                "Falls at or above 30.0 on the adult BMI scale. Discuss personalized, sustainable health goals with a qualified healthcare professional."
        }

        return BmiResult(
            bmi = bmi,
            isMinor = false,
            categoryLabel = category,
            explanation = explanation,
            referenceInfo = "WHO Adult Reference: <18.5 Underweight • 18.5–24.9 Normal • 25.0–29.9 Overweight • ≥30.0 Obese. BMI is an estimate—not a medical diagnosis or full measure of body composition."
        )
    }

    /**
     * Mifflin-St Jeor equation for estimated BMR & TDEE.
     * For under-18 users, does NOT prescribe restrictive calorie targets or weight-loss deficits.
     */
    fun estimateEnergy(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        biologicalSex: String,
        activityLevel: String
    ): EnergyEstimateResult {
        val multiplier = when (activityLevel) {
            "Sedentary (Desk / Minimal exercise)" -> 1.2
            "Lightly Active (1–3 workouts/week)" -> 1.375
            "Moderately Active (3–5 workouts/week)" -> 1.55
            "Very Active (6–7 workouts/week)" -> 1.725
            "Extra Active (Athlete / Physical job)" -> 1.9
            else -> 1.45
        }

        val sexOffset = when {
            biologicalSex.equals("Male", ignoreCase = true) -> 5.0
            biologicalSex.equals("Female", ignoreCase = true) -> -161.0
            else -> -78.0 // Midpoint estimate when biological sex is not specified
        }

        val bmr = ((10.0 * weightKg) + (6.25 * heightCm) - (5.0 * ageYears) + sexOffset).roundToInt().coerceAtLeast(900)
        val tdee = (bmr * multiplier).roundToInt()

        if (ageYears in 1..17) {
            return EnergyEstimateResult(
                isMinor = true,
                bmrKcal = bmr,
                tdeeKcal = tdee,
                activityMultiplier = multiplier,
                activityDescription = activityLevel,
                guidanceText = "Under-18 Balanced Guidance: Growing bodies need steady energy, quality protein, whole grains, fruits, vegetables, and enjoyable daily movement. FitPulse AI does not generate calorie-deficit or restrictive weight-loss plans for teens. Consult a pediatrician or registered dietitian for personal targets."
            )
        }

        return EnergyEstimateResult(
            isMinor = false,
            bmrKcal = bmr,
            tdeeKcal = tdee,
            activityMultiplier = multiplier,
            activityDescription = activityLevel,
            guidanceText = "BMR is your estimated resting energy use (Mifflin-St Jeor). TDEE multiplies BMR by your activity factor ($multiplier×). These figures are physiological estimates—not exact measurements—and vary with metabolism, lean mass, and daily movement."
        )
    }

    /**
     * Computes daily readiness score (0..100) and safe, recovery-first guidance.
     */
    fun evaluateReadiness(
        energy: Int,
        fatigue: Int,
        soreness: Int,
        sleepQuality: Int,
        hasPainOrInjury: Boolean
    ): Pair<Int, String> {
        if (hasPainOrInjury) {
            val cappedScore = (((energy + (11 - fatigue) + sleepQuality) / 30.0) * 55).roundToInt().coerceIn(15, 45)
            return cappedScore to "Pain or injury reported: Skip high-load training today. Prioritize gentle rest, non-painful mobility if cleared, and consult a healthcare professional before loading the affected area."
        }

        val raw = ((energy * 0.30) + ((11 - fatigue) * 0.25) + ((11 - soreness) * 0.20) + (sleepQuality * 0.25)) * 10.0
        val score = raw.roundToInt().coerceIn(10, 100)

        val advice = when {
            score >= 80 -> "High Readiness ($score/100): Great day for progressive overload, compound lifts, or challenging skill work."
            score >= 60 -> "Moderate Readiness ($score/100): Solid for a normal structured workout—focus on crisp technique and controlled effort."
            score >= 40 -> "Low-Moderate Readiness ($score/100): Reduce volume by 20–30%, choose lighter accessories, or swap in a mobility session."
            else -> "Recovery Priority ($score/100): Fatigue or soreness is elevated. Take a restorative rest day, hydrate well, and prioritize sleep rather than pushing through exhaustion."
        }
        return score to advice
    }
}

object DateUtils {
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat get() = SimpleDateFormat("EEEE, MMM d", Locale.US)
    private val shortFormat get() = SimpleDateFormat("MMM d", Locale.US)
    private val dayOfWeekFormat get() = SimpleDateFormat("EEE", Locale.US)

    fun todayKey(): String = keyFormat.format(Date())

    fun todayDisplay(): String = displayFormat.format(Date())

    fun daysAgoKey(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return keyFormat.format(cal.time)
    }

    fun daysFromNowKey(offsetDays: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return keyFormat.format(cal.time)
    }

    fun shortLabelForDateKey(dateKey: String): String {
        return try {
            val d = keyFormat.parse(dateKey) ?: return dateKey
            shortFormat.format(d)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun dayShortForDateKey(dateKey: String): String {
        return try {
            val d = keyFormat.parse(dateKey) ?: return ""
            dayOfWeekFormat.format(d)
        } catch (_: Exception) {
            ""
        }
    }
}
