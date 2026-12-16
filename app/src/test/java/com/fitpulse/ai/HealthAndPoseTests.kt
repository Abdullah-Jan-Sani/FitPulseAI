package com.fitpulse.ai

import com.fitpulse.ai.ai.PoseFormAnalyzer
import com.fitpulse.ai.domain.HealthCalculators
import org.junit.Assert.*
import org.junit.Test

class HealthAndPoseTests {

    @Test
    fun adultBmiCalculationMatchesExactFormula() {
        val result = HealthCalculators.calculateBmi(weightKg = 75.0, heightCm = 175.0, ageYears = 25)
        assertFalse(result.isMinor)
        assertEquals(24.5, result.bmi, 0.05)
        assertTrue(result.categoryLabel.contains("Standard Adult"))
    }

    @Test
    fun minorBmiNeverAppliesAdultCategories() {
        val result = HealthCalculators.calculateBmi(weightKg = 55.0, heightCm = 165.0, ageYears = 15)
        assertTrue(result.isMinor)
        assertFalse(result.categoryLabel.contains("Overweight", ignoreCase = true))
        assertFalse(result.categoryLabel.contains("Obese", ignoreCase = true))
        assertTrue(result.explanation.contains("pediatric", ignoreCase = true))
    }

    @Test
    fun adultEnergyEstimatorComputesMifflinStJeorBmrAndTdee() {
        val res = HealthCalculators.estimateEnergy(
            weightKg = 70.0,
            heightCm = 175.0,
            ageYears = 25,
            biologicalSex = "Male",
            activityLevel = "Moderately Active (3–5 workouts/week)"
        )
        assertFalse(res.isMinor)
        // 10*70 + 6.25*175 - 5*25 + 5 = 1673.75 -> 1674
        assertEquals(1674, res.bmrKcal)
        assertEquals(1674 * 1.55, res.tdeeKcal.toDouble(), 2.0)
    }

    @Test
    fun minorEnergyEstimatorProvidesSafeBalancedGuidanceOnly() {
        val res = HealthCalculators.estimateEnergy(
            weightKg = 54.0,
            heightCm = 164.0,
            ageYears = 16,
            biologicalSex = "Female",
            activityLevel = "Moderately Active (3–5 workouts/week)"
        )
        assertTrue(res.isMinor)
        assertTrue(res.guidanceText.contains("does not generate calorie-deficit", ignoreCase = true))
    }

    @Test
    fun readinessCapsScoreAndWarnsWhenPainReported() {
        val (score, advice) = HealthCalculators.evaluateReadiness(
            energy = 9,
            fatigue = 2,
            soreness = 2,
            sleepQuality = 9,
            hasPainOrInjury = true
        )
        assertTrue(score <= 45)
        assertTrue(advice.contains("Pain or injury reported", ignoreCase = true))
    }

    @Test
    fun poseAngleGeometryCalculatesRightAndStraightAngles() {
        val rightAngle = PoseFormAnalyzer.calculateAngleCoords(0.0, 1.0, 0.0, 0.0, 1.0, 0.0)
        assertEquals(90.0, rightAngle, 0.1)

        val straightAngle = PoseFormAnalyzer.calculateAngleCoords(-1.0, 0.0, 0.0, 0.0, 1.0, 0.0)
        assertEquals(180.0, straightAngle, 0.1)
    }

    @Test
    fun allDefaultExercisesMapToValidBiomechanicalFormProfiles() {
        val exercises = com.fitpulse.ai.data.local.SeedData.defaultExercises()
        assertTrue(exercises.size >= 40)
        exercises.forEach { ex ->
            val profile = com.fitpulse.ai.ai.ExerciseFormCatalog.profileFor(ex)
            assertEquals(ex.id, profile.exerciseId)
            assertTrue(profile.cameraInstruction.isNotBlank())
            assertTrue(profile.goodFormCue.isNotBlank())
            assertTrue(profile.postureCorrectionCue.isNotBlank())
            assertTrue(profile.flexedAngleDeg < profile.extendedAngleDeg)
        }
    }
}
