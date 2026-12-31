package com.example.powerlifter_companion.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.powerlifter_companion.data.AppDatabase
import com.example.powerlifter_companion.data.ProfileRepository
import com.example.powerlifter_companion.ui.Components.LocalWeightUnit
import com.example.powerlifter_companion.ui.OnboardingScreen
import com.example.powerlifter_companion.ui.theme.BackgroundGray
import com.example.powerlifter_companion.viewmodel.ProfileViewModel

/**
 * Decides what the app opens to: nothing until the database is ready, then
 * onboarding on first launch, then the normal tabs. A sign-in check will go
 * in front of onboarding here once accounts exist.
 */
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val profileViewModel: ProfileViewModel = viewModel {
        ProfileViewModel(ProfileRepository(AppDatabase.getDatabase(context)))
    }
    val currentProfile by profileViewModel.profile.collectAsState()
    val profile = currentProfile

    when {
        profile == null -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundGray)
        )

        !profile.isOnboarded -> OnboardingScreen(
            onFinish = profileViewModel::completeOnboarding
        )

        else -> CompositionLocalProvider(LocalWeightUnit provides profile.unit) {
            Scaffolding(profile, profileViewModel)
        }
    }
}
