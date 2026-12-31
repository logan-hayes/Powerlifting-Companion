package com.example.powerlifter_companion.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.LifterProfile
import com.example.powerlifter_companion.data.OnboardingInput
import com.example.powerlifter_companion.data.ProfileRepository
import com.example.powerlifter_companion.entities.Sex
import com.example.powerlifter_companion.util.WeightUnit
import java.util.Calendar
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Shared by onboarding and the Profile tab. All weights are kilograms. */
class ProfileViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    /** Null while the database is being prepared on launch. */
    val profile: StateFlow<LifterProfile?> =
        profileRepository.observeProfile().stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    init {
        viewModelScope.launch { profileRepository.prepareDatabase() }
    }

    fun completeOnboarding(input: OnboardingInput) {
        viewModelScope.launch { profileRepository.completeOnboarding(input) }
    }

    fun setUnit(unit: WeightUnit) {
        viewModelScope.launch { profileRepository.setUnit(unit) }
    }

    fun setSex(sex: Sex) {
        viewModelScope.launch { profileRepository.setSex(sex) }
    }

    fun setNameAndBirthYear(name: String, birthYear: Int?) {
        viewModelScope.launch { profileRepository.setNameAndBirthYear(name.trim(), birthYear) }
    }

    fun logBodyweight(kg: Float) {
        viewModelScope.launch { profileRepository.logBodyweight(kg) }
    }

    fun logOneRepMaxes(maxesKg: Map<CompetitionLift, Float>) {
        viewModelScope.launch { profileRepository.logOneRepMaxes(maxesKg) }
    }

    companion object {
        // Sanity limits, not rules: they catch typos and wrong-unit entries.
        fun isValidBodyweight(kg: Float?): Boolean = kg != null && kg in 25f..350f

        fun isValidOneRepMax(kg: Float?): Boolean = kg != null && kg > 0f && kg <= 700f

        fun isValidBirthYear(year: Int): Boolean =
            Calendar.getInstance().get(Calendar.YEAR) - year in 10..100
    }
}
