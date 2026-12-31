package com.example.powerlifter_companion.data

import com.example.powerlifter_companion.entities.ExerciseCategory
import com.example.powerlifter_companion.entities.ExerciseDefinition
import com.example.powerlifter_companion.entities.MuscleGroup

/**
 * @author Logan Hayes
 *
 *
 * */

object ExerciseSeedData {

    // These ids are saved in users' workouts on every device. Never change or
    // reuse one. Renaming an exercise is fine; give a new exercise the next
    // unused number.
    const val SQUAT_ID = "b0000000-0000-4000-8000-000000000001"
    const val BENCH_PRESS_ID = "b0000000-0000-4000-8000-000000000002"
    const val DEADLIFT_ID = "b0000000-0000-4000-8000-000000000020"

    val defaultExercises = listOf(
        ExerciseDefinition(
            exerciseDefinitionID = SQUAT_ID,
            name = "Squat",
            category = ExerciseCategory.COMPETITION,
            muscleGroup = MuscleGroup.QUADS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = BENCH_PRESS_ID,
            name = "Bench Press",
            category = ExerciseCategory.COMPETITION,
            muscleGroup = MuscleGroup.CHEST,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000003",
            name = "Dumbbell Curl",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.BICEPS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000004",
            name = "Preacher Curl",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.BICEPS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000005",
            name = "Incline Dumbbell Curl",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.BICEPS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000006",
            name = "Arnold Press",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.SHOULDERS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000007",
            name = "Dumbell Rear Delt Raise",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.SHOULDERS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000008",
            name = "Dumbell Side Raise",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.SHOULDERS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000009",
            name = "Weighted Lunge",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.QUADS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000010",
            name = "Belt Squat",
            category = ExerciseCategory.COMPETITION_VARIATION,
            muscleGroup = MuscleGroup.POSTERIOR_CHAIN,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000011",
            name = "REVERSE HYPER",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.POSTERIOR_CHAIN,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000012",
            name = "Farmer's Carry",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.GRIP_FOREARMS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000013",
            name = "Leg Raises",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.QUADS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000014",
            name = "Floor press",
            category = ExerciseCategory.COMPETITION_VARIATION,
            muscleGroup = MuscleGroup.CHEST,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000015",
            name = "Tricep Extensions",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.TRICEPS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000016",
            name = "shoulder Dumbbell press",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.SHOULDERS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000017",
            name = "Hamstring curl",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000018",
            name = "Weighted Calf Raises",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.CALVES,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000019",
            name = "Bent over Barbell Rows",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.BACK,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = DEADLIFT_ID,
            name = "Deadlift",
            category = ExerciseCategory.COMPETITION,
            muscleGroup = MuscleGroup.BACK,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000021",
            name = "Romanian Deadlift",
            category = ExerciseCategory.COMPETITION_VARIATION,
            muscleGroup = MuscleGroup.HAMSTRINGS,
            isCustom = false
        ),

        ExerciseDefinition(
            exerciseDefinitionID = "b0000000-0000-4000-8000-000000000022",
            name = "Chest Supported Row",
            category = ExerciseCategory.ACCESSORY,
            muscleGroup = MuscleGroup.BACK,
            isCustom = false
        ),
    )
}