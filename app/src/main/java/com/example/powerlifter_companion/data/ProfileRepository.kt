package com.example.powerlifter_companion.data

import androidx.room.withTransaction
import com.example.powerlifter_companion.entities.BodyMetricLog
import com.example.powerlifter_companion.entities.BodyMetricType
import com.example.powerlifter_companion.entities.Sex
import com.example.powerlifter_companion.entities.UserSettings
import com.example.powerlifter_companion.entities.Users
import com.example.powerlifter_companion.util.LOCAL_USER_ID
import com.example.powerlifter_companion.util.StrengthMath
import com.example.powerlifter_companion.util.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The three lifts that make up a total. [definitionId] is the built-in exercise's fixed id. */
enum class CompetitionLift(val label: String, val definitionId: String) {
    SQUAT("Squat", ExerciseSeedData.SQUAT_ID),
    BENCH("Bench press", ExerciseSeedData.BENCH_PRESS_ID),
    DEADLIFT("Deadlift", ExerciseSeedData.DEADLIFT_ID);

    companion object {
        fun isMainLift(definitionId: String): Boolean =
            entries.any { it.definitionId == definitionId }
    }
}

/** Everything the app knows about the lifter. Weights are kilograms. */
data class LifterProfile(
    val user: Users,
    val unit: WeightUnit,
    val bodyweightKg: Float?,
    val oneRepMaxKg: Map<CompetitionLift, Float>
) {
    val isOnboarded: Boolean get() = user.onboardingCompletedAt != null

    /** Null until all three lifts have a max. */
    val totalKg: Float?
        get() = CompetitionLift.entries
            .map { oneRepMaxKg[it] ?: return null }
            .sum()

    val dots: Double?
        get() {
            val sex = user.sex ?: return null
            val bodyweight = bodyweightKg ?: return null
            val total = totalKg ?: return null
            return StrengthMath.dots(sex, bodyweight, total)
        }
}

/** What onboarding collects. Nothing here is optional. Weights are kilograms. */
data class OnboardingInput(
    val unit: WeightUnit,
    val sex: Sex,
    val bodyweightKg: Float,
    val oneRepMaxKg: Map<CompetitionLift, Float>
)

/**
 * Owns the lifter's own data: user row, settings, bodyweight and 1RM history.
 * TrainingRepository keeps blocks, workouts and logs.
 */
class ProfileRepository(private val db: AppDatabase) {

    private val usersDao = db.usersDao()
    private val settingsDao = db.userSettingsDao()
    private val metricsDao = db.bodyMetricLogDao()
    private val definitionsDao = db.exerciseDefinitionDao()

    // Single local user until real accounts exist.
    private val userId = LOCAL_USER_ID

    /**
     * Creates the rows everything else has foreign keys to. Must finish before
     * any other write, which is why AppRoot shows nothing until [observeProfile]
     * emits a profile.
     */
    suspend fun prepareDatabase() = db.withTransaction {
        definitionsDao.insertMissing(ExerciseSeedData.defaultExercises)
        if (usersDao.getUserById(userId) == null) {
            usersDao.insertUser(Users(userId = userId, name = "", email = null))
        }
        if (settingsDao.getUserSettingsOnce(userId) == null) {
            settingsDao.insertUserSettings(
                UserSettings(userId = userId, notificationPreferences = false)
            )
        }
    }

    /** Emits null until [prepareDatabase] has run. */
    fun observeProfile(): Flow<LifterProfile?> = combine(
        usersDao.observeUser(userId),
        settingsDao.getUserSettings(userId),
        metricsDao.getMetricHistory(userId, BodyMetricType.BODYWEIGHT),
        metricsDao.getMetricHistory(userId, BodyMetricType.ESTIMATED_ONE_REP_MAX)
    ) { user, settings, bodyweights, maxes ->
        if (user == null || settings == null) return@combine null

        // History is ordered oldest first, so the last entry per lift is current.
        val latestMaxByDefinition = maxes.associate { it.exerciseDefinitionId to it.value }
        val oneRepMaxes = buildMap {
            for (lift in CompetitionLift.entries) {
                latestMaxByDefinition[lift.definitionId]?.let { put(lift, it) }
            }
        }

        LifterProfile(
            user = user,
            unit = WeightUnit.fromLbsView(settings.lbsView),
            bodyweightKg = bodyweights.lastOrNull()?.value,
            oneRepMaxKg = oneRepMaxes
        )
    }

    /** Saves all onboarding answers together, or none of them. */
    suspend fun completeOnboarding(input: OnboardingInput) = db.withTransaction {
        val user = checkNotNull(usersDao.getUserById(userId))
        // Guards against a double tap writing two sets of history rows.
        if (user.onboardingCompletedAt != null) return@withTransaction

        setUnit(input.unit)
        logBodyweight(input.bodyweightKg)
        logOneRepMaxes(input.oneRepMaxKg)
        updateUser {
            it.copy(sex = input.sex, onboardingCompletedAt = System.currentTimeMillis())
        }
    }

    suspend fun setUnit(unit: WeightUnit) = db.withTransaction {
        val settings = checkNotNull(settingsDao.getUserSettingsOnce(userId))
        settingsDao.updateUserSettings(
            settings.copy(
                lbsView = unit == WeightUnit.LB,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setSex(sex: Sex) = updateUser { it.copy(sex = sex) }

    suspend fun setNameAndBirthYear(name: String, birthYear: Int?) =
        updateUser { it.copy(name = name, birthYear = birthYear) }

    // Bodyweight and 1RMs always add a row rather than overwriting, so the
    // trend charts have a history to draw.
    suspend fun logBodyweight(kg: Float) {
        metricsDao.insertBodyMetricLog(
            BodyMetricLog(userId = userId, metricType = BodyMetricType.BODYWEIGHT, value = kg)
        )
    }

    suspend fun logOneRepMaxes(maxesKg: Map<CompetitionLift, Float>) = db.withTransaction {
        for ((lift, kg) in maxesKg) {
            metricsDao.insertBodyMetricLog(
                BodyMetricLog(
                    userId = userId,
                    metricType = BodyMetricType.ESTIMATED_ONE_REP_MAX,
                    exerciseDefinitionId = lift.definitionId,
                    value = kg
                )
            )
        }
    }

    fun getBodyweightHistory(): Flow<List<BodyMetricLog>> =
        metricsDao.getMetricHistory(userId, BodyMetricType.BODYWEIGHT)

    fun getOneRepMaxHistory(lift: CompetitionLift): Flow<List<BodyMetricLog>> =
        metricsDao.getOneRepMaxHistory(userId, lift.definitionId)

    private suspend fun updateUser(change: (Users) -> Users) = db.withTransaction {
        val user = checkNotNull(usersDao.getUserById(userId))
        usersDao.updateUser(change(user).copy(updatedAt = System.currentTimeMillis()))
    }
}
