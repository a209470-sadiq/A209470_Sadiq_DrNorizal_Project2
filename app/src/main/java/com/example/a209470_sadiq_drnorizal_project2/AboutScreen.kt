package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Screen 10: About. Opened from the menu button on Home. App info, SDG 7 and data credits.

@Composable
fun AboutScreen(onBack: () -> Unit) {
    ScreenScaffold(title = "About SolarCalc", onBack = onBack) {
        HeroCard {
            Text("SolarCalc", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(
                "SDG 7: Affordable and Clean Energy",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Text(
                "Helping households see whether solar panels can cover their daily electricity use, " +
                        "and how much money and carbon they save.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.95f),
            )
        }

        AboutCard(
            title = "What you can do",
            lines = listOf(
                "Enter your solar system and see kWh and Ringgit saved.",
                "List your appliances (saved on your phone) and see how much solar covers.",
                "Use your GPS location to load live weather and real peak sun hours.",
                "Share your system on the Community Board and compare with others.",
                "Explore the sun's path with Sun Tools and Sun AR.",
            ),
        )

        AboutCard(
            title = "How it works",
            lines = listOf(
                "Room database: your profile and appliances stay on the device.",
                "Retrofit + Open-Meteo API: live temperature, cloud cover and solar radiation.",
                "GPS location sensor: your coordinates for the live data and Sun Tools.",
                "Firebase Firestore: the shared Community Board.",
            ),
        )

        AboutCard(
            title = "Credits",
            lines = listOf(
                "Weather data by Open-Meteo.com (CC BY 4.0).",
                "CO₂ figures use an assumed 0.6 kg per kWh and are estimates only.",
                "Made by Sadiq (A209470) for TM2213 Mobile Programming, Dr Norizal.",
            ),
        )
    }
}

@Composable
private fun AboutCard(title: String, lines: List<String>) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            lines.forEach {
                Text("• $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
