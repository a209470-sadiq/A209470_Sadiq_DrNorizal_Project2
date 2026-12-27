package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

// Screen 2: Form input. Draft values live in the screen; Save writes them to the ViewModel.

@Composable
fun SetupScreen(
    viewModel: SolarViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val profile by viewModel.profile.collectAsState()

    // Draft values: only written to the ViewModel when the user taps Save.
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var city by rememberSaveable { mutableStateOf(profile.city) }
    var place by rememberSaveable { mutableStateOf(profile.place) }
    var panelCount by rememberSaveable { mutableStateOf(profile.panelCount.toString()) }
    var panelWatt by rememberSaveable { mutableStateOf(profile.panelWatt.toString()) }

    val countValue = panelCount.toIntOrNull()
    val wattValue = panelWatt.toIntOrNull()
    val countOk = countValue != null && countValue > 0
    val wattOk = wattValue != null && wattValue > 0
    val formValid = name.isNotBlank() && city.isNotBlank() && countOk && wattOk

    ScreenScaffold(title = "Solar Setup", onBack = onBack) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Tell us about your solar system",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FormField("Your name", name, { name = it })
                FormField("City", city, { city = it })
                FormField("Place / address", place, { place = it })
                FormField(
                    label = "Number of panels",
                    value = panelCount,
                    onChange = { panelCount = it.filter(Char::isDigit) },
                    isError = !countOk,
                    keyboardType = KeyboardType.Number,
                )
                FormField(
                    label = "Watts per panel",
                    value = panelWatt,
                    onChange = { panelWatt = it.filter(Char::isDigit) },
                    isError = !wattOk,
                    keyboardType = KeyboardType.Number,
                )
                Button(
                    onClick = {
                        // Defensive: the button is disabled when invalid, but never crash.
                        val count = countValue ?: return@Button
                        val watt = wattValue ?: return@Button
                        // copy() keeps sun hours, days running and tariff from Solar Manager.
                        viewModel.updateProfile(
                            profile.copy(
                                name = name.trim(),
                                city = city.trim(),
                                place = place.trim(),
                                panelCount = count,
                                panelWatt = watt,
                            )
                        )
                        onSaved()
                    },
                    enabled = formValid,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Save & View Summary") }
            }
        }
    }
}
