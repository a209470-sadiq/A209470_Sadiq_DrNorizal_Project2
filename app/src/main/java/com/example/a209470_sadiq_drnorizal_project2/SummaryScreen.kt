package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Screen 3: Summary. Reads the profile AND the appliances (both saved in Room) from the shared ViewModel.

@Composable
fun SummaryScreen(
    viewModel: SolarViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onHome: () -> Unit,
    onCommunity: () -> Unit,
) {
    val profile by viewModel.profile.collectAsState()
    val appliances by viewModel.appliances.collectAsState()
    val usage = appliances.totalDailyKwh()

    ScreenScaffold(title = "Solar Summary", onBack = onBack) {
        // Hero: the most important message
        HeroCard {
            Text(
                "Hello, ${profile.name}!",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Text("Your solar has saved you", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
            Text(
                "RM %.2f".format(profile.savingsRm),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
            Text(
                "%.1f kWh made · about %.0f kg CO₂ avoided (est.)".format(profile.totalKwh, profile.co2AvoidedKg),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.9f),
            )
        }

        // Details
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${profile.place}, ${profile.city}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow("Panels", "${profile.panelCount} × ${profile.panelWatt} W")
                InfoRow("System size", "%.2f kW".format(profile.systemKw))
                InfoRow("Peak sun hours", "%.1f h".format(profile.sunHours))
                InfoRow("Est. daily energy", "%.1f kWh".format(profile.dailyKwh))
                InfoRow("Days generating", "${profile.daysRunning}")
                InfoRow("Total energy", "%.1f kWh".format(profile.totalKwh))
                InfoRow("Money saved", "RM %.2f".format(profile.savingsRm))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow("Appliances added", "${appliances.size}")
                InfoRow("Home usage per day", "%.2f kWh".format(usage))
                InfoRow(
                    "Solar coverage",
                    if (appliances.isEmpty()) "--"
                    else "%.0f%%".format(coveragePercent(profile.dailyKwh, usage)),
                )
                Text(
                    "Estimate assumes RM %.2f per kWh and %.1f kg CO₂ per kWh of grid power. ".format(
                        profile.tariffRm, CO2_KG_PER_KWH
                    ) + "Change the sun hours and rate in Solar Manager, or load real sun hours in Live Solar.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        ExpandableTipCard()

        Button(
            onClick = onCommunity,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) { Text("Share to Community") }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Edit Details") }
            OutlinedButton(
                onClick = onHome,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Back to Home") }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
