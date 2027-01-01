package com.example.powerlifter_companion.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.powerlifter_companion.ui.theme.BackgroundGray
import com.example.powerlifter_companion.ui.theme.PrimaryRed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.powerlifter_companion.data.CompetitionLift
import com.example.powerlifter_companion.data.LiftTrend
import com.example.powerlifter_companion.data.LifterProfile
import com.example.powerlifter_companion.util.WeightUnit
import com.example.powerlifter_companion.viewmodel.AnalyticsViewModel

/**
 * @author Logan Hayes
 *
 *
 *
 * */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerformanceHeader(){
    TopAppBar(
        title = {
            Text(
                text = "Performance",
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

@Composable
fun PerformanceUi(profile: LifterProfile, analyticsViewModel: AnalyticsViewModel){
    val strengthTrends by analyticsViewModel.strengthTrends.collectAsState()
    var showStrengthTrends by rememberSaveable { mutableStateOf(false) }

    if (showStrengthTrends) {
        StrengthTrendsScreen(
            trends = strengthTrends,
            onBackClick = { showStrengthTrends = false },
            onAddSampleTraining = { analyticsViewModel.addSampleTraining() }
        )
        return
    }

    val gradientBlack = Brush.verticalGradient(
        colors = listOf(
            BackgroundGray,
            PrimaryRed
        )
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBlack)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ){

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(48.dp)
        ){
        StrengthSummaryCard(
            modifier = Modifier.weight(1f),
            title = "DOTS Score",
            value = formatDots(profile.dots)
        )

            StrengthSummaryCard(
                modifier = Modifier.weight(1f),
                title = "Total",
                value = profile.totalKg?.let(profile.unit::formatWithLabel) ?: "–"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        StrengthTrendCard(
            trends = strengthTrends,
            unit = profile.unit,
            onClick = { showStrengthTrends = true }
        )
        Spacer(modifier = Modifier.height(16.dp))

        StrengthSummaryCard(
            modifier = Modifier.fillMaxWidth(),
            title = "Bodyweight",
            value = profile.bodyweightKg?.let(profile.unit::formatWithLabel) ?: "No entries yet"
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(48.dp)
        ){
            StrengthSummaryCard(
                modifier = Modifier.weight(1f),
                title = "Volume Trends",
                value = "placeholder"
            )

            StrengthSummaryCard(
                modifier = Modifier.weight(1f),
                title = "Training Compliance",
                value = "1%"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(48.dp)
        ){
            StrengthSummaryCard(
                modifier = Modifier.weight(1f),
                title = "Exposure",
                value = "graph"
            )

            StrengthSummaryCard(
                modifier = Modifier.weight(1f),
                title = "Projected 1RM",
                value = "1550"
            )
        }
    }
}

@Composable
fun StrengthSummaryCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(
            1.dp,
            Color.White.copy(alpha = 0.08f)
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun StrengthTrendCard(
    trends: Map<CompetitionLift, LiftTrend>,
    unit: WeightUnit,
    onClick: () -> Unit
){
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        border = BorderStroke(
            1.dp,
            Color.White.copy(alpha = 0.08f)
        )
    ){
        Column(
            modifier = Modifier.padding(20.dp)
        ){
            Text(
                text = "Strength Trends",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Estimated 1RM  •  Tap for graphs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            CompetitionLift.entries.forEach { lift ->
                val latest = trends[lift]?.weeklyBests?.lastOrNull()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = lift.label,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = latest?.let { unit.formatWithLabel(it.estimateKg) } ?: "No sets yet",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
