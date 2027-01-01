package com.example.powerlifter_companion.data

import androidx.room.withTransaction
import com.example.powerlifter_companion.entities.BodyMetricType
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseLog
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.entities.PostWorkout
import com.example.powerlifter_companion.entities.TrainingBlocks
import com.example.powerlifter_companion.entities.TrainingWeek
import com.example.powerlifter_companion.entities.Workout
import com.example.powerlifter_companion.util.StrengthMath
import com.example.powerlifter_companion.util.newId
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.flow.first

/**
 * Made-up training for trying out the charts; only offered in debug builds.
 * It is an ordinary block, so deleting "Sample Training" removes all of it.
 */
object SampleTraining {

    private const val WEEKS = 24

    suspend fun add(db: AppDatabase, userId: String) {
        val savedMaxes = db.bodyMetricLogDao()
            .getMetricHistory(userId, BodyMetricType.ESTIMATED_ONE_REP_MAX).first()
            .associate { it.exerciseDefinitionId to it.value }
        val random = Random(7)
        val now = System.currentTimeMillis()

        db.withTransaction {
            val block = TrainingBlocks(
                userId = userId,
                blockName = "Sample Training",
                startDate = now - TimeUnit.DAYS.toMillis(7L * (WEEKS - 1)),
                weekLength = WEEKS
            )
            db.trainingBlocksDao().insertTrainingBlock(block)

            for (weekIndex in 0 until WEEKS) {
                val week = TrainingWeek(blockId = block.blockId, weekNumber = weekIndex + 1)
                db.trainingWeekDao().insertTrainingWeek(week)
                val workout = Workout(
                    trainingWeekId = week.trainingWeekId,
                    workoutName = "Sample Day",
                    notes = "",
                    dayNumber = 1
                )
                db.workoutDao().insertWorkout(workout)
                val postWorkout = PostWorkout(
                    workoutId = workout.workoutId,
                    userId = userId,
                    completedTimeStamp = now - TimeUnit.DAYS.toMillis(7L * (WEEKS - 1 - weekIndex)),
                    completedAsPlanned = true
                )
                db.postWorkoutDao().savePostWorkout(postWorkout)

                // 8s, then 5s, then 3s; every fourth week is lighter.
                val reps = if (weekIndex < 8) 8 else if (weekIndex < 16) 5 else 3
                val rpe = listOf(7f, 8f, 8.5f, 6.5f)[weekIndex % 4]

                val logs = CompetitionLift.entries.mapIndexed { index, lift ->
                    val goal = savedMaxes[lift.definitionId] ?: listOf(140f, 100f, 180f)[index]
                    // Climbs from 90% to 100% of the saved max, with some good and bad days.
                    val strength = goal * (0.9f + 0.1f * weekIndex / (WEEKS - 1)) *
                        (1f + (random.nextFloat() - 0.5f) * 0.03f)
                    val percent = checkNotNull(StrengthMath.percentOfMax(reps, rpe))
                    val exercise = Exercise(
                        workoutId = workout.workoutId,
                        exerciseDefinition = lift.definitionId,
                        position = index + 1,
                        sets = 4,
                        reps = reps,
                        weight = (strength * percent / 2.5f).roundToInt() * 2.5f,
                        rpe = rpe,
                        notes = "",
                        targetWeight = null,
                        maxPercentage = null
                    )
                    db.exerciseDao().insertExercise(exercise)
                    ExerciseLog(
                        exerciseLogId = newId(),
                        postWorkoutId = postWorkout.postWorkoutId,
                        exerciseId = exercise.exerciseID,
                        status = ExerciseLogStatus.COMPLETED_AS_PLANNED,
                        actualSets = exercise.sets,
                        actualReps = exercise.reps,
                        actualWeight = exercise.weight,
                        actualRpe = exercise.rpe
                    )
                }
                db.exerciseLogDao().saveExerciseLogs(logs)
            }
        }
    }
}
