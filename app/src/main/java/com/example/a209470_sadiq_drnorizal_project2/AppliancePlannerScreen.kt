package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

// Screen 7: Appliance Planner.
// ADD an item   -> viewModel.addAppliance(...)
// DISPLAY items -> viewModel.appliances (here and on the Summary screen)
// It compares household usage with the solar production from the profile.

@Composable
fun AppliancePlannerScreen(viewModel: SolarViewModel, onBack: () -> Unit) {
    val profile by viewModel.profile.collectAsState()
    val appliances by viewModel.appliances.collectAsState()

    var name by rememberSaveable { mutableStateOf("") }
    var wattText by rememberSaveable { mutableStateOf("") }
    var hoursText by rememberSaveable { mutableStateOf("") }

    val watts = wattText.toIntOrNull()
    val hours = hoursText.toDoubleOrNull()
    val valid = name.isNotBlank() && watts != null && watts > 0 &&
            hours != null && hours > 0.0 && hours <= 24.0

    // Results (recalculated every time the list or the profile changes)
    val usage = appliances.totalDailyKwh()
    val solar = profile.dailyKwh
    val coverage = coveragePercent(solar, usage)
    val gridKwh = (usage - solar).coerceAtLeast(0.0)
    val savedRm = minOf(solar, usage) * profile.tariffRm
    val animatedCoverage by animateFloatAsState(
        targetValue = (coverage / 100.0).toFloat().coerceIn(0f, 1f),
        label = "coverage",
    )
    val biggest = appliances.maxByOrNull { it.dailyKwh }

    ScreenScaffold(title = "Appliance Planner", onBack = onBack) {
        // 1) Result card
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
                Text("Can my solar cover my home?", style = MaterialTheme.typography.titleMedium)
                if (appliances.isEmpty()) {
                    Text(
                        "Add your appliances below to see how much of your daily " +
                                "electricity use your solar panels can cover.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        "Solar covers %.0f%% of your usage".format(coverage),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    // Simple progress bar: outer box = 100%, inner box = coverage
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(animatedCoverage)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ResultRow("Home uses per day", "%.2f kWh".format(usage))
                    ResultRow("Solar makes per day", "%.2f kWh".format(solar))
                    ResultRow("Still needed from grid", "%.2f kWh".format(gridKwh))
                    ResultRow("Saved per day", "RM %.2f".format(savedRm))
                    Text(
                        if (gridKwh <= 0.0) "Your panels cover all of this usage."
                        else "Add more panels or use less energy to close the gap.",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    if (biggest != null && usage > 0.0) {
                        Text(
                            "Biggest energy user: %s (%.0f%% of usage)".format(biggest.name, biggest.dailyKwh / usage * 100),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }

        // 2) Add form
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Add an appliance",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Quick add (tap one, then press Add Appliance)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickAppliances.forEach { (quickName, quickWatts, quickHours) ->
                        QuickChip(quickName) {
                            name = quickName
                            wattText = quickWatts.toString()
                            hoursText = quickHours.toString()
                        }
                    }
                }
                FormField("Appliance (e.g. Air-cond)", name, { name = it })
                FormField(
                    label = "Power (watts)",
                    value = wattText,
                    onChange = { wattText = it.filter(Char::isDigit) },
                    isError = wattText.isNotEmpty() && (watts == null || watts <= 0),
                    keyboardType = KeyboardType.Number,
                )
                FormField(
                    label = "Hours used per day (max 24)",
                    value = hoursText,
                    onChange = { hoursText = it.filter { c -> c.isDigit() || c == '.' } },
                    isError = hoursText.isNotEmpty() && (hours == null || hours <= 0.0 || hours > 24.0),
                    keyboardType = KeyboardType.Decimal,
                )
                Button(
                    onClick = {
                        // Defensive: the button is disabled when invalid, but never crash.
                        val w = watts ?: return@Button
                        val h = hours ?: return@Button
                        viewModel.addAppliance(name.trim(), w, h)
                        name = ""
                        wattText = ""
                        hoursText = ""
                    },
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Add Appliance") }
            }
        }

        // 3) List of appliances
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your appliances (${appliances.size})", style = MaterialTheme.typography.titleMedium)
                if (appliances.isNotEmpty()) {
                    Text("Total: %.2f kWh per day".format(usage), style = MaterialTheme.typography.labelMedium)
                }
                if (appliances.isEmpty()) {
                    Text("No appliances yet. Add one above.", style = MaterialTheme.typography.bodyMedium)
                }
                // forEach (not LazyColumn): the screen already scrolls with verticalScroll.
                appliances.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "%d W × %.1f h = %.2f kWh/day".format(item.watts, item.hoursPerDay, item.dailyKwh),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        TextButton(onClick = { viewModel.removeAppliance(item.id) }) { Text("Delete") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

/** Common home appliances: name, watts, typical hours per day. Tap a chip to fill the form. */
private val QuickAppliances = listOf(
    Triple("Air-cond", 1000, 6.0),
    Triple("Fridge", 150, 24.0),
    Triple("Fan", 60, 8.0),
    Triple("TV", 100, 5.0),
    Triple("Washing machine", 500, 1.0),
    Triple("LED lights", 40, 6.0),
    Triple("Laptop", 65, 6.0),
)

@Composable
private fun QuickChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
