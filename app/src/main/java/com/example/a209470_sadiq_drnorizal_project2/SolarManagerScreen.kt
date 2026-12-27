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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

// Screen 5: Calculation. Edit the system and see, live, total energy (kWh) and RM saved.

@Composable
fun SolarManagerScreen(
    viewModel: SolarViewModel,
    onBack: () -> Unit,
    onSummary: () -> Unit,
) {
    val profile by viewModel.profile.collectAsState()

    var panelCount by rememberSaveable { mutableStateOf(profile.panelCount.toString()) }
    var panelWatt by rememberSaveable { mutableStateOf(profile.panelWatt.toString()) }
    var sunHours by rememberSaveable { mutableStateOf(profile.sunHours.toString()) }
    var daysRunning by rememberSaveable { mutableStateOf(profile.daysRunning.toString()) }
    var tariff by rememberSaveable { mutableStateOf(profile.tariffRm.toString()) }
    var saved by rememberSaveable { mutableStateOf(false) }

    val count = panelCount.toIntOrNull()
    val watt = panelWatt.toIntOrNull()
    val hours = sunHours.toDoubleOrNull()
    val days = daysRunning.toIntOrNull()
    val rate = tariff.toDoubleOrNull()

    // Live preview: null while any field is empty or invalid.
    val preview: SolarProfile? =
        if (count != null && watt != null && hours != null && days != null && rate != null &&
            count > 0 && watt > 0 && hours > 0.0 && hours <= 24.0 && days >= 0 && rate >= 0.0
        ) {
            profile.copy(
                panelCount = count,
                panelWatt = watt,
                sunHours = hours,
                daysRunning = days,
                tariffRm = rate,
            )
        } else null

    ScreenScaffold(title = "Solar Manager", onBack = onBack) {
        // Results
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Your solar results", style = MaterialTheme.typography.titleMedium)
                if (preview == null) {
                    Text(
                        "Fill in every field with valid numbers to see your results.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text("Total energy accumulated", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "%.1f kWh".format(preview.totalKwh),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("Money saved", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "RM %.2f".format(preview.savingsRm),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    InfoRowOnContainer("System size", "%.2f kW".format(preview.systemKw))
                    InfoRowOnContainer("Energy per day", "%.1f kWh".format(preview.dailyKwh))
                    InfoRowOnContainer("Saved per day", "RM %.2f".format(preview.dailyKwh * preview.tariffRm))
                }
            }
        }

        // Inputs
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Update your solar system",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FormField(
                    label = "Number of panels",
                    value = panelCount,
                    onChange = { panelCount = it.filter(Char::isDigit); saved = false },
                    isError = count == null || count <= 0,
                    keyboardType = KeyboardType.Number,
                )
                FormField(
                    label = "Watts per panel",
                    value = panelWatt,
                    onChange = { panelWatt = it.filter(Char::isDigit); saved = false },
                    isError = watt == null || watt <= 0,
                    keyboardType = KeyboardType.Number,
                )
                FormField(
                    label = "Peak sun hours per day",
                    value = sunHours,
                    onChange = { sunHours = it.filter { c -> c.isDigit() || c == '.' }; saved = false },
                    isError = hours == null || hours <= 0.0 || hours > 24.0,
                    keyboardType = KeyboardType.Decimal,
                )
                FormField(
                    label = "Days generating so far",
                    value = daysRunning,
                    onChange = { daysRunning = it.filter(Char::isDigit); saved = false },
                    isError = days == null,
                    keyboardType = KeyboardType.Number,
                )
                FormField(
                    label = "Electricity rate (RM per kWh)",
                    value = tariff,
                    onChange = { tariff = it.filter { c -> c.isDigit() || c == '.' }; saved = false },
                    isError = rate == null,
                    keyboardType = KeyboardType.Decimal,
                )
                Text(
                    "The rate is an estimate. Check your own TNB bill for the exact RM per kWh.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = {
                        preview?.let {
                            viewModel.updateProfile(it)
                            saved = true
                        }
                    },
                    enabled = preview != null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Save Changes") }

                if (saved) {
                    Text(
                        "Saved. Your Home and Summary screens now use these values.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                OutlinedButton(
                    onClick = onSummary,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("View Summary") }
            }
        }
    }
}

@Composable
private fun InfoRowOnContainer(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
