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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Screen 9: FIRESTORE community board (cloud, shared by everyone).
//   Share  -> viewModel.shareToCommunity()  -> CommunityRepository.share()  (create/update)
//   List   -> viewModel.community           <- CommunityRepository.listen() (live read)
//   Remove -> viewModel.removeFromCommunity()                               (delete)

@Composable
fun CommunityScreen(viewModel: SolarViewModel, onBack: () -> Unit) {
    val items by viewModel.community.collectAsState()
    val message by viewModel.communityMessage.collectAsState()
    val profile by viewModel.profile.collectAsState()

    // Start listening when the screen opens, stop when it closes.
    DisposableEffect(Unit) {
        viewModel.startCommunity()
        onDispose { viewModel.stopCommunity() }
    }

    ScreenScaffold(title = "Community Board", onBack = onBack) {
        // 1) Share my system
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
                Text("Share my solar system", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${profile.name} · ${profile.city}\n" +
                            "%.2f kW system · %.1f kWh per day".format(profile.systemKw, profile.dailyKwh),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = { viewModel.shareToCommunity() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Share to community") }
                OutlinedButton(
                    onClick = { viewModel.removeFromCommunity() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Remove my entry") }
                if (message != null) {
                    Text(message ?: "", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // 2) The public board (live from Firestore)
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
                Text("Community Solar Board (${items.size})", style = MaterialTheme.typography.titleMedium)
                Text(
                    "%d homes · %.1f kW of solar combined. Ranked by energy made per day.".format(
                        items.size, items.sumOf { it.systemKw }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (items.isEmpty()) {
                    Text("No systems shared yet. Be the first!", style = MaterialTheme.typography.bodyMedium)
                }
                // forEach (not LazyColumn): the screen already scrolls with verticalScroll.
                items.forEachIndexed { index, item ->
                    val mine = item.name == profile.name && item.city == profile.city
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "#${index + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${item.name} · ${item.city}" + (if (mine) " (you)" else ""),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "%.1f kWh/day · %.2f kW · %.1f sun hours".format(
                                    item.dailyKwh, item.systemKw, item.sunHours
                                ),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}
