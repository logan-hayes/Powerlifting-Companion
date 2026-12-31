package com.example.powerlifter_companion.viewmodel

import android.R.attr.name
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerlifter_companion.data.ExerciseLogInput
import com.example.powerlifter_companion.data.TrainingRepository
import com.example.powerlifter_companion.entities.Exercise
import com.example.powerlifter_companion.entities.ExerciseLog
import com.example.powerlifter_companion.entities.ExerciseLogStatus
import com.example.powerlifter_companion.entities.PostWorkout
import com.example.powerlifter_companion.entities.TrainingBlocks
import com.example.powerlifter_companion.entities.TrainingWeek
import com.example.powerlifter_companion.entities.Workout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrainingViewModel(
    private val trainingRepository: TrainingRepository
) : ViewModel() {

    //Block Specific//

    private val _selectedBlockId = MutableStateFlow<Long?>(null)
    val selectedBlockId: StateFlow<Long?> = _selectedBlockId

    private val _trainingBlockName = MutableStateFlow("")
    val trainingBlockName: StateFlow<String> = _trainingBlockName

    private val _blockLength = MutableStateFlow<Int?>(null)
    val blockLength: StateFlow<Int?> = _blockLength

    val trainingBlocks = trainingRepository.getAllBlocks()

    val exerciseDefinitions =
        trainingRepository.getAllExerciseDefinitions()

    //Week Specific//

    private val _selectedTrainingWeekId = MutableStateFlow<Long?>(null)
    val selectedTrainingWeekId: StateFlow<Long?> = _selectedTrainingWeekId

    //Workout Specific//

    private val _selectedWorkoutId = MutableStateFlow<Long?>(null)
    val selectedWorkoutId: StateFlow<Long?> = _selectedWorkoutId

    private val _workoutName = MutableStateFlow("")
    val workoutName: StateFlow<String> = _workoutName

    private val _dayNumber = MutableStateFlow<Int?>(null)
    val dayNumber: StateFlow<Int?> = _dayNumber

    private val _workoutNotes = MutableStateFlow("")
    val workoutNotes: StateFlow<String> = _workoutNotes

    private val _isAddingWorkout = MutableStateFlow(false)
    val isAddingWorkout: StateFlow<Boolean> = _isAddingWorkout

    //Exercise Specific//

    private val _selectedExerciseId = MutableStateFlow<Long?>(null)
    val selectedExerciseId: StateFlow<Long?> = _selectedExerciseId

    private val _exerciseSets = MutableStateFlow<Int?>(null)
    val selectedSets: StateFlow<Int?> = _exerciseSets

    private val _exerciseReps = MutableStateFlow<Int?>(null)
    val exerciseReps: StateFlow<Int?> = _exerciseReps

    // Kilograms; the UI converts for display.
    private val _exerciseWeight = MutableStateFlow<Float?>(null)
    val exerciseWeight: StateFlow<Float?> = _exerciseWeight

    private val _exerciseRpe = MutableStateFlow<Float?>(null)
    val exerciseRpe: StateFlow<Float?> = _exerciseRpe

    private val _exerciseNotes = MutableStateFlow<String?>("")
    val exerciseNotes: StateFlow<String?> = _exerciseNotes

    private val _exercise1RM = MutableStateFlow<Int?>(null)
    val exercise1RM: StateFlow<Int?> = _exercise1RM

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _isAddingExercise = MutableStateFlow(false)
    val isAddingExercise: StateFlow<Boolean> = _isAddingExercise

    val exercisesInWorkout =
        _selectedWorkoutId
            .filterNotNull()
            .flatMapLatest { workoutId ->
                trainingRepository.getExercisesInWorkout(workoutId)
            }
    val workoutsInTrainingWeek =
        _selectedTrainingWeekId
            .filterNotNull()
            .flatMapLatest { trainingWeekId ->
                trainingRepository.getWorkoutsInWeek(trainingWeekId)
            }
    val trainingWeeksInBlock =
        _selectedBlockId
            .filterNotNull()
            .flatMapLatest { blockId ->
                trainingRepository.getWeeksInBlock(blockId)
            }

    // Block overview (continuous-scroll redesign): one nested structure per
    // selected block instead of separate week/workout selection flows.
    data class WorkoutWithExercises(
        val workout: Workout,
        val exercises: List<Exercise>,
        val postWorkout: PostWorkout?
    )

    data class WeekWithWorkouts(
        val week: TrainingWeek,
        val workouts: List<WorkoutWithExercises>
    )

    val blockOverview: StateFlow<List<WeekWithWorkouts>> =
        _selectedBlockId
            .filterNotNull()
            .flatMapLatest { blockId ->
                combine(
                    trainingRepository.getWeeksInBlock(blockId),
                    trainingRepository.getWorkoutsInBlock(blockId),
                    trainingRepository.getExercisesInBlock(blockId),
                    trainingRepository.getPostWorkoutsInBlock(blockId)
                ) { weeks, workouts, exercises, postWorkouts ->
                    weeks.sortedBy { it.weekNumber }.map { week ->
                        val weekWorkouts = workouts
                            .filter { it.trainingWeekId == week.trainingWeekId }
                            .sortedBy { it.dayNumber }
                            .map { workout ->
                                WorkoutWithExercises(
                                    workout = workout,
                                    exercises = exercises.filter { it.workoutId == workout.workoutId },
                                    postWorkout = postWorkouts.firstOrNull { it.workoutId == workout.workoutId }
                                )
                            }
                        WeekWithWorkouts(week = week, workouts = weekWorkouts)
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    // Looked up by workoutId directly so it resolves correctly when a workout
    // is selected from the block overview (which never sets the training
    // week, so the old `workoutsInTrainingWeek.firstOrNull { ... }` lookup in
    // BlockUI always came back null there — silently dropping every
    // completion, since onCompleteWorkout's `selectedWorkout?.let { }` never ran).
    val selectedWorkout: StateFlow<Workout?> =
        _selectedWorkoutId
            .filterNotNull()
            .flatMapLatest { workoutId ->
                trainingRepository.getWorkoutById(workoutId)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )

    // A completed workout together with what was logged for each exercise.
    data class LoggedWorkout(
        val postWorkout: PostWorkout,
        val exerciseLogs: List<ExerciseLog>
    )

    // Drives the completed-summary vs entry-form choice in CurrentWorkoutScreen
    // and prefills the form when a log is edited. One object, so the summary
    // never appears before the logs it needs have loaded.
    val loggedWorkoutForSelectedWorkout: StateFlow<LoggedWorkout?> =
        _selectedWorkoutId
            .filterNotNull()
            .flatMapLatest { workoutId ->
                trainingRepository.getPostWorkoutForWorkout(workoutId)
            }
            .flatMapLatest { postWorkout ->
                if (postWorkout == null) {
                    flowOf(null)
                } else {
                    trainingRepository.getExerciseLogs(postWorkout.postWorkoutId)
                        .map { logs -> LoggedWorkout(postWorkout, logs) }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )

    //Block Specific//

    fun selectTrainingBlock(blockId: Long) {
        _selectedBlockId.value = blockId
    }

    fun updateBlockName(name: String){
        _trainingBlockName.value = name
    }

    fun updateBlockLength(length: Int?) {
        _blockLength.value = length
    }

    fun deleteTrainingBlock(block: TrainingBlocks) {
        viewModelScope.launch {
            trainingRepository.deleteTrainingBlock(block)
        }
    }

    fun clearSelectedBlock() {
        _selectedBlockId.value = null
        _selectedTrainingWeekId.value = null
    }

    fun createBlock(){
        val name = _trainingBlockName.value.trim()
        val length = _blockLength.value

        if(name.isBlank()){
            _errorMessage.value = "Cannot leave name blank"
            return
        }

        if (length == null) {
            _errorMessage.value = "Select block length"
            return
        }

        viewModelScope.launch{
            trainingRepository.createTrainingBlock(
                TrainingBlocks(
                    userId = 1L,
                    blockName = name,
                    weekLength = length
                )
            )
            //resets state
            _trainingBlockName.value = ""
            _blockLength.value = null
            _errorMessage.value = null
        }
    }
    //Week Specific//

    fun selectTrainingWeek(trainingWeekId: Long) {
        _selectedTrainingWeekId.value = trainingWeekId
    }

    fun deleteTrainingWeek(trainingWeek: TrainingWeek) {
        viewModelScope.launch {
            trainingRepository.deleteTrainingWeek(trainingWeek)
        }
    }

    //Workout Specific//

    fun selectWorkout(workoutId: Long) {
        _selectedWorkoutId.value = workoutId
    }

    fun clearSelectedWorkout() {
        _selectedWorkoutId.value = null
        // Drop any half-entered exercise values (including the sets/reps/RPE
        // that are kept between adds) when leaving a workout.
        _isAddingExercise.value = false
        clearExerciseInput()
    }

    fun startAddingWorkout() {
        _isAddingWorkout.value = true
    }

    fun cancelAddingWorkout() {
        _isAddingWorkout.value = false
        clearWorkoutInput()
    }

    fun createWorkout(){
        val name = _workoutName.value.trim()
        val notes = _workoutNotes.value
        val trainingWeekId = _selectedTrainingWeekId.value

        if(name.isBlank()){
            _errorMessage.value = "Cannot leave name blank"
            return
        }

        if(trainingWeekId == null){
            _errorMessage.value = "Select a training week"
            return
        }

        viewModelScope.launch{
            trainingRepository.createWorkoutInWeek(
                Workout(
                    workoutId = 0L,
                    trainingWeekId = trainingWeekId,
                    workoutName = name,
                    dayNumber = _dayNumber.value ?: 1,
                    notes = notes,
                    )
            )
            _workoutName.value = ""
            _workoutNotes.value = ""
            _errorMessage.value = null
            _isAddingWorkout.value = false
        }
    }

    fun clearWorkoutInput(){
        _workoutName.value = ""
        _workoutNotes.value = ""
        _errorMessage.value = null
    }

    fun selectWorkoutNumberInWeek(number: Int) {
        _dayNumber.value = number
    }

    fun updateWorkoutName(name: String){
        _workoutName.value = name
    }

    fun updateWorkoutNotes(notes: String){
        _workoutNotes.value = notes
    }

    fun deleteWorkout(workout: Workout){
        viewModelScope.launch {
            trainingRepository.deleteWorkout(workout)
        }
    }

    fun duplicateWorkout(workout: Workout) {
        viewModelScope.launch {
            trainingRepository.duplicateWorkout(workout)
        }
    }

    fun copyWeek(source: TrainingWeek, target: TrainingWeek) {
        viewModelScope.launch {
            trainingRepository.copyWeek(source.trainingWeekId, target.trainingWeekId)
        }
    }

    fun copyWeekToEmptyWeeks(source: TrainingWeek) {
        viewModelScope.launch {
            trainingRepository.copyWeekToEmptyWeeks(source)
        }
    }

    //Exercise Specific//

    fun addExerciseToWorkout(){
        val workoutId = _selectedWorkoutId.value
        val exerciseId = _selectedExerciseId.value
        val sets = _exerciseSets.value
        val reps = _exerciseReps.value
        val weight = _exerciseWeight.value
        val rpe = _exerciseRpe.value
        val notes = _exerciseNotes.value.orEmpty()

        if (workoutId == null) {
            _errorMessage.value = "select a workout first"
            return
        }

        if (exerciseId == null){
            _errorMessage.value = "Select an exercise first"
            return
        }

        if (sets == null || sets <= 0) {
            _errorMessage.value = "Invalid set range"
            return
        }

        if (reps == null || reps <= 0) {
            _errorMessage.value = "Invalid rep range"
            return
        }
        viewModelScope.launch{
            trainingRepository.addExerciseToWorkout(
                Exercise(
                    workoutId = workoutId,
                    exerciseDefinition = exerciseId.toInt(),
                    sets = sets,
                    reps = reps,
                    weight = weight,
                    rpe = rpe,
                    notes = notes,
                    targetWeight = null,
                    maxPercentage = null
                )
            )
        }

        // Keep sets, reps and RPE so the next exercise starts from the same
        // scheme; they are cleared on cancel or when leaving the workout.
        _selectedExerciseId.value = null
        _exerciseWeight.value = null
        _exerciseNotes.value = ""
        _exercise1RM.value = null
        _isAddingExercise.value = false
    }

    fun startAddingExercise() {
        _isAddingExercise.value = true
    }

    fun cancelAddingExercise() {
        _isAddingExercise.value = false
        clearExerciseInput()
    }

    fun clearExerciseInput(){
        _selectedExerciseId.value = null
        _exerciseSets.value = null
        _exerciseReps.value = null
        _exerciseWeight.value = null
        _exerciseRpe.value = null
        _exerciseNotes.value = ""
        _exercise1RM.value = null
    }

    fun deleteExercise(exercise: Exercise) {
        viewModelScope.launch {
            trainingRepository.deleteExercise(exercise)
        }
    }

    fun updateSets(sets: Int?){
        _exerciseSets.value = sets
    }

    fun updateReps(reps: Int?){
        _exerciseReps.value = reps
    }

    fun updateWeight(weight: Float?){
        _exerciseWeight.value = weight
    }

    fun updateRpe(Rpe: Float?){
        _exerciseRpe.value = Rpe
    }

    fun updateNotes(notes: String?){
        _exerciseNotes.value = notes
    }

    fun update1RM(max: Int){
        _exercise1RM.value = max
    }

    fun selectExercise(exerciseId: Long) {
        _selectedExerciseId.value = exerciseId
    }

    fun clearError() {
        _errorMessage.value = null
    }

    //Today's Workout completion flow//

    fun completeWorkout(
        workoutId: Long,
        exerciseLogs: List<ExerciseLogInput>,
        overallStatus: ExerciseLogStatus
    ) {
        viewModelScope.launch {
            trainingRepository.recordWorkoutCompletion(
                workoutId = workoutId,
                userId = 1L,
                exerciseLogs = exerciseLogs,
                overallStatus = overallStatus
            )
        }
    }
}
