package com.example.powerlifter_companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.LifterProfile
import com.example.powerlifter_companion.ui.Components.BodyweightField
import com.example.powerlifter_companion.ui.Components.FieldHint
import com.example.powerlifter_companion.ui.Components.OneRepMaxField
import com.example.powerlifter_companion.ui.Components.SexSelector
import com.example.powerlifter_companion.ui.Components.UnitSelector
import com.example.powerlifter_companion.ui.Components.darkFieldColors
import com.example.powerlifter_companion.ui.theme.BackgroundGray
import com.example.powerlifter_companion.ui.theme.PrimaryRed
import com.example.powerlifter_companion.viewmodel.ProfileViewModel

/**
 * Unit and sex save as soon as they're tapped. Typed values wait for a Save
 * button, because each bodyweight / 1RM save adds a point to the history.
 */
@Composable
fun profileUi(profile: LifterProfile, profileViewModel: ProfileViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BackgroundGray, PrimaryRed)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        BodyweightSection(profile, profileViewModel)
        SectionGap()
        MaxesSection(profile, profileViewModel)
        SectionGap()

        SectionTitle("Units")
        UnitSelector(selected = profile.unit, onSelect = profileViewModel::setUnit)
        SectionGap()

        SectionTitle("Sex (for DOTS)")
        SexSelector(selected = profile.user.sex, onSelect = profileViewModel::setSex)
        SectionGap()

        DetailsSection(profile, profileViewModel)
    }
}

@Composable
private fun BodyweightSection(profile: LifterProfile, profileViewModel: ProfileViewModel) {
    var draftKg by remember(profile.bodyweightKg) { mutableStateOf(profile.bodyweightKg) }

    SectionTitle("Bodyweight")
    BodyweightField(valueKg = draftKg, onValueChange = { draftKg = it })
    Spacer(modifier = Modifier.height(8.dp))
    // Saving an unchanged weight is allowed: a flat week is still a data point.
    SaveButton(
        text = "Log bodyweight",
        enabled = ProfileViewModel.isValidBodyweight(draftKg),
        onClick = { draftKg?.let(profileViewModel::logBodyweight) }
    )
}

@Composable
private fun MaxesSection(profile: LifterProfile, profileViewModel: ProfileViewModel) {
    val saved = profile.oneRepMaxKg
    var drafts by remember(saved) { mutableStateOf<Map<CompetitionLift, Float?>>(saved) }

    val changed = buildMap {
        for ((lift, kg) in drafts) {
            if (kg != null && kg != saved[lift]) put(lift, kg)
        }
    }

    SectionTitle("One-rep maxes")
    CompetitionLift.entries.forEach { lift ->
        OneRepMaxField(
            label = lift.label,
            valueKg = drafts[lift],
            onValueChange = { drafts = drafts + (lift to it) }
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
    SaveButton(
        text = "Save maxes",
        enabled = changed.isNotEmpty() && changed.values.all(ProfileViewModel::isValidOneRepMax),
        onClick = { profileViewModel.logOneRepMaxes(changed) }
    )
}

@Composable
private fun DetailsSection(profile: LifterProfile, profileViewModel: ProfileViewModel) {
    val user = profile.user
    var name by remember(user.name) { mutableStateOf(user.name) }
    var birthYearText by remember(user.birthYear) {
        mutableStateOf(user.birthYear?.toString() ?: "")
    }

    val birthYear = birthYearText.toIntOrNull()
    val birthYearOk = birthYearText.isEmpty() ||
        (birthYear != null && ProfileViewModel.isValidBirthYear(birthYear))
    val hasChanges = name.trim() != user.name || birthYear != user.birthYear

    SectionTitle("Details (optional)")
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Name") },
        singleLine = true,
        colors = darkFieldColors()
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = birthYearText,
        onValueChange = { birthYearText = it.filter(Char::isDigit).take(4) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Birth year") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = darkFieldColors()
    )
    if (birthYearText.length == 4 && !birthYearOk) {
        FieldHint("Check the year.")
    }
    Spacer(modifier = Modifier.height(8.dp))
    SaveButton(
        text = "Save details",
        enabled = birthYearOk && hasChanges,
        onClick = { profileViewModel.setNameAndBirthYear(name, birthYear) }
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
private fun SectionGap() {
    Spacer(modifier = Modifier.height(28.dp))
}

@Composable
private fun SaveButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color.Black,
            disabledContainerColor = Color.DarkGray,
            disabledContentColor = Color.LightGray
        )
    ) {
        Text(text)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun profileHeader(){
    TopAppBar(
        title = {
            Text(
                text = "Profile",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent
        )
    )
}
