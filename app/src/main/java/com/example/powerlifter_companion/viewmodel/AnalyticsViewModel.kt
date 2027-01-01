package com.example.powerlifter_companion.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerlifter_companion.data.AnalyticsRepository
import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.LiftTrend
import com.example.powerlifter_companion.util.BlockCompliance
import com.example.powerlifter_companion.util.WeekExposure
import com.example.powerlifter_companion.util.WeekVolume
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Behind the Performance tab. All weights are kilograms. */
class AnalyticsViewModel(
    private val analyticsRepository: AnalyticsRepository
) : ViewModel() {

    /** Empty until the first read finishes. */
    val strengthTrends: StateFlow<Map<CompetitionLift, LiftTrend>> =
        analyticsRepository.observeStrengthTrends().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val weeklyVolume: StateFlow<List<WeekVolume>> =
        analyticsRepository.observeWeeklyVolume().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** Null until something is logged. */
    val compliance: StateFlow<BlockCompliance?> =
        analyticsRepository.observeCompliance().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    /** Null until something is logged. */
    val exposure: StateFlow<WeekExposure?> =
        analyticsRepository.observeExposure().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun addSampleTraining() {
        viewModelScope.launch { analyticsRepository.addSampleTraining() }
    }
}
