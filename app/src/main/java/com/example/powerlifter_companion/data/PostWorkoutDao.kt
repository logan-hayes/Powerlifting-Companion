package com.example.powerlifter_companion.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import com.example.powerlifter_companion.entities.PostWorkout

@Dao
interface PostWorkoutDao {

    @Upsert
    suspend fun savePostWorkout(postWorkout: PostWorkout)

    @Query(
        """
        UPDATE post_workout SET deleted_at = :now, updated_at = :now
        WHERE workout_id = :workoutId AND deleted_at IS NULL
        """
    )
    suspend fun markDeletedForWorkout(workoutId: String, now: Long)

    @Query(
        """
        UPDATE post_workout SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND workout_id IN (
            SELECT workout.workout_id FROM workout
            INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
            WHERE training_week.block_id = :blockId
        )
        """
    )
    suspend fun markDeletedInBlock(blockId: String, now: Long)

    // LIMIT 1: two devices could each log the same workout before syncing.
    @Query(
        """
        SELECT * FROM post_workout
        WHERE workout_id = :workoutId AND deleted_at IS NULL
        ORDER BY completedTimeStamp DESC LIMIT 1
        """
    )
    fun getPostWorkoutByWorkoutId(workoutId: String): Flow<PostWorkout?>

    // One-time read for use inside a transaction.
    @Query(
        """
        SELECT * FROM post_workout
        WHERE workout_id = :workoutId AND deleted_at IS NULL
        ORDER BY completedTimeStamp DESC LIMIT 1
        """
    )
    suspend fun getPostWorkoutOnce(workoutId: String): PostWorkout?

    // Block-scoped read so the overview can show a completed badge per workout.
    @Query(
        """
        SELECT post_workout.* FROM post_workout
        INNER JOIN workout ON post_workout.workout_id = workout.workout_id
        INNER JOIN training_week ON workout.training_week_id = training_week.training_week_id
        WHERE training_week.block_id = :blockId AND post_workout.deleted_at IS NULL
        ORDER BY post_workout.completedTimeStamp DESC
        """
    )
    fun getPostWorkoutsInBlock(blockId: String): Flow<List<PostWorkout>>
}
