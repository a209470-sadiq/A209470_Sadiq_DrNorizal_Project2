package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

// Screen 1: Home menu. Shows the profile from the ViewModel and opens the other screens.

// ───────────────────────── Home config / data ─────────────────────────

/** Display model for the header and status card, built from [SolarProfile]. */
data class SolarInfo(
    val city: String,
    val place: String,
    val stats: List<Pair<String, String>>,
)

data class FloatingLikeItemData(
    val id: Long,
    val xRatio: Float,
)

enum class Section { Header, Status, Glance, Input, SunAr, Tips, Cards }

data class ScreenOptions(
    val sections: List<Section> = listOf(
        Section.Header, Section.Status, Section.Glance, Section.Input, Section.SunAr, Section.Tips, Section.Cards,
    ),
    val showMap: Boolean = true,
    val showThumbsUp: Boolean = true,
    val cardColumns: Int = 2,
)

data class ScreenActions(
    val onMenu: () -> Unit = {},
    val onLocation: () -> Unit = {},
    val onThumbsUp: () -> Unit = {},
)

private val MapContinents = listOf(
    listOf(0.05f to 0.18f, 0.28f to 0.12f, 0.22f to 0.42f, 0.08f to 0.32f),
    listOf(0.40f to 0.10f, 0.88f to 0.16f, 0.80f to 0.48f, 0.46f to 0.36f),
    listOf(0.44f to 0.40f, 0.60f to 0.40f, 0.54f to 0.72f, 0.42f to 0.52f),
)

data class FeatureCardData(
    val title: String,
    val icon: @Composable () -> Unit,
    val watermarkSize: Dp = 110.dp,
    val watermark: DrawScope.() -> Unit = {},
    val onClick: () -> Unit = {},
)

private val WatermarkColor = SolarOrange.copy(alpha = 0.10f)

/** Feature cards on Home: Sun Tools, Solar Manager and Appliance Planner. */
private fun featureCards(
    onSunTools: () -> Unit,
    onSolarManager: () -> Unit,
    onAppliancePlanner: () -> Unit,
    onLiveSolar: () -> Unit,
    onCommunity: () -> Unit,
) = listOf(
    FeatureCardData(
        title = "Sun Tools",
        icon = { SunEmblemIcon(Modifier.size(34.dp)) },
        watermark = {
            val c = Offset(size.width * 0.85f, size.height * 0.15f)
            drawCircle(WatermarkColor, radius = 65f, center = c)
            drawSpokes(c, 75f, 105f, 12, WatermarkColor, 6f)
        },
        onClick = onSunTools,
    ),
    FeatureCardData(
        title = "Solar Manager",
        icon = { SolarPanelIcon(Modifier.size(32.dp)) },
        watermarkSize = 120.dp,
        watermark = {
            for (r in 0..1) for (c in 0..1) {
                drawRoundRect(
                    color = WatermarkColor,
                    topLeft = Offset(size.width * 0.35f + c * 46f, r * 46f),
                    size = Size(38f, 38f),
                    cornerRadius = CornerRadius(6f),
                )
            }
        },
        onClick = onSolarManager,
    ),
    FeatureCardData(
        title = "Appliance Planner",
        icon = { SolarPanelIcon(Modifier.size(32.dp)) },
        onClick = onAppliancePlanner,
    ),
    FeatureCardData(
        title = "Live Solar",
        icon = { LocationPinIcon(Modifier.size(30.dp)) },
        onClick = onLiveSolar,
    ),
    FeatureCardData(
        title = "Community",
        icon = { ThumbsUpIcon(Modifier.size(28.dp)) },
        onClick = onCommunity,
    ),
)

// ───────────────────────── Home screen ─────────────────────────

@Composable
fun SolarCalcScreen(
    viewModel: SolarViewModel,
    onOpenSetup: () -> Unit,
    onOpenSolarManager: () -> Unit,
    onOpenSunTools: () -> Unit,
    onOpenSunAr: () -> Unit,
    onOpenAppliancePlanner: () -> Unit,
    onOpenLiveSolar: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenAbout: () -> Unit,
    options: ScreenOptions = ScreenOptions(),
    actions: ScreenActions = ScreenActions(),
    sunAr: SunArConfig = SunArConfig(),
) {
    val profile by viewModel.profile.collectAsState()
    val appliances by viewModel.appliances.collectAsState()
    // Live values: temperature from the web API, azimuth calculated for the current coordinates.
    val live by viewModel.live.collectAsState()
    val coords by viewModel.coordinates.collectAsState()
    val sun = currentSunPosition(coords.lat, coords.lon)
    val info = SolarInfo(
        city = profile.city,
        place = profile.place,
        stats = listOf(
            "Azimuth" to "%.1f°".format(sun.azimuth),
            "Temp" to (live.data?.tempC?.let { "%.0f° C".format(it) } ?: "-- ° C"),
        ),
    )
    val cards = featureCards(
        onSunTools = onOpenSunTools,
        onSolarManager = onOpenSolarManager,
        onAppliancePlanner = onOpenAppliancePlanner,
        onLiveSolar = onOpenLiveSolar,
        onCommunity = onOpenCommunity,
    )

    // The menu button opens About, and tapping the location opens Live Solar.
    val screenActions = actions.copy(onMenu = onOpenAbout, onLocation = onOpenLiveSolar)

    var isLiked by remember { mutableStateOf(false) }
    val floatingLikes = remember { mutableStateListOf<FloatingLikeItemData>() }

    fun triggerFlyingLikes() {
        val now = System.currentTimeMillis()
        repeat(4) { i ->
            floatingLikes.add(
                FloatingLikeItemData(
                    id = now + i + Random.nextLong(1000),
                    xRatio = 0.15f + (Random.nextFloat() * 0.70f),
                )
            )
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (options.showMap) {
            Canvas(Modifier.fillMaxWidth().height(Dimens.mapHeight)) {
                MapContinents.forEach { drawFractionalPolygon(it, SolarOrange.copy(alpha = 0.07f)) }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = Dimens.screenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.sectionGap),
        ) {
            options.sections.forEach { section ->
                when (section) {
                    Section.Header -> TopHeader(
                        info = info,
                        showThumbsUp = options.showThumbsUp,
                        isLiked = isLiked,
                        onLikeClick = {
                            isLiked = !isLiked
                            triggerFlyingLikes()
                        },
                        actions = screenActions,
                    )
                    Section.Status -> StatusBox(info)
                    Section.Glance -> GlanceCard(profile, appliances)
                    Section.Input  -> GreetingHeaderCard(
                        profile = profile,
                        onNameChange = viewModel::updateName,
                        onEditProfile = onOpenSetup,
                    )
                    Section.SunAr  -> SunArCard(sunAr, onOpenSunAr)
                    Section.Tips   -> ExpandableTipCard()
                    Section.Cards  -> FeatureCardGrid(cards, options.cardColumns)
                }
            }
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screenWidth = maxWidth
            val screenHeight = maxHeight
            floatingLikes.forEach { particle ->
                key(particle.id) {
                    FlyingLikeParticle(
                        particle = particle,
                        screenWidth = screenWidth,
                        screenHeight = screenHeight,
                        onAnimationEnd = { floatingLikes.remove(particle) }
                    )
                }
            }
        }
    }
}

// ───────────────────────── Home components ─────────────────────────

@Composable
private fun FlyingLikeParticle(
    particle: FloatingLikeItemData,
    screenWidth: Dp,
    screenHeight: Dp,
    onAnimationEnd: () -> Unit
) {
    val animatable = remember { Animatable(0f) }

    LaunchedEffect(particle.id) {
        animatable.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing)
        )
        onAnimationEnd()
    }

    val progress = animatable.value
    val startY = screenHeight - 90.dp
    val totalTravelY = screenHeight + 40.dp
    val offsetY = startY - (totalTravelY * progress)
    val swayX = (sin(progress * PI * 4) * 28).dp
    val scale = if (progress < 0.15f) (progress / 0.15f) * 1.35f else 1.35f - (progress * 0.35f)
    val alpha = (1f - progress).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .offset(x = (screenWidth * particle.xRatio) + swayX, y = offsetY)
            .graphicsLayer(scaleX = scale, scaleY = scale, alpha = alpha)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            shadowElevation = 6.dp
        ) {
            Box(Modifier.padding(6.dp), contentAlignment = Alignment.Center) {
                ThumbsUpIcon(Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Greeting card: name comes from the shared ViewModel; the location row opens the Setup screen. */
@Composable
private fun GreetingHeaderCard(
    profile: SolarProfile,
    onNameChange: (String) -> Unit,
    onEditProfile: () -> Unit,
) {
    var inputName by remember { mutableStateOf("") }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Matric Num: A209470",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "SDG 7: Clean Energy",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column {
                Text(
                    text = "Welcome Back!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputName,
                    onValueChange = { inputName = it },
                    placeholder = { Text("Enter your name") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (inputName.isNotBlank()) {
                            onNameChange(inputName.trim())
                            inputName = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Set Name") }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onEditProfile),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LocationPinIcon(Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(
                            text = profile.city,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = profile.place,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ChevronIcon(Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TopHeader(
    info: SolarInfo,
    showThumbsUp: Boolean,
    isLiked: Boolean,
    onLikeClick: () -> Unit,
    actions: ScreenActions,
) {
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1.25f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "LikeScaleAnimation"
    )

    DashboardCard(Modifier.fillMaxWidth(), contentPadding = Dimens.infoPadding) {
        ThreeColumnRow(
            left = { CircleButton(actions.onMenu) { HamburgerIcon(Modifier.size(20.dp)) } },
            center = {
                Column(
                    modifier = Modifier.clickable(onClick = actions.onLocation),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LocationPinIcon(Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            info.city,
                            style = AppText.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(6.dp))
                        ChevronIcon(Modifier.size(16.dp))
                    }
                    Text(
                        info.place,
                        style = AppText.subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            },
            right = {
                if (showThumbsUp) {
                    Box(
                        modifier = Modifier
                            .size(Dimens.circleButton)
                            .clip(CircleShape)
                            .background(
                                if (isLiked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                            .clickable {
                                onLikeClick()
                                actions.onThumbsUp()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ThumbsUpIcon(
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer(scaleX = scale, scaleY = scale),
                            tint = if (isLiked) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun StatusBox(info: SolarInfo) {
    @Composable
    fun Stat(index: Int, align: Alignment.Horizontal) {
        val (label, value) = info.stats.getOrNull(index) ?: return
        Column(horizontalAlignment = align) {
            Text(label, style = AppText.statLabel)
            Text(value, style = AppText.statValue)
        }
    }

    DashboardCard(Modifier.fillMaxWidth(), contentPadding = Dimens.infoPadding) {
        ThreeColumnRow(
            left = {
                Box(Modifier.size(Dimens.circleButton), contentAlignment = Alignment.Center) {
                    GlowingSunIcon(Modifier.requiredSize(Dimens.sunIcon))
                }
            },
            center = { Stat(0, Alignment.CenterHorizontally) },
            right = { Stat(1, Alignment.End) },
        )
    }
}

@Composable
private fun FeatureCardGrid(cards: List<FeatureCardData>, columns: Int) {
    val perRow = columns.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.cardGap)) {
        cards.chunked(perRow).forEach { rowCards ->
            Row(
                modifier = Modifier.fillMaxWidth().height(Dimens.featureCardHeight),
                horizontalArrangement = Arrangement.spacedBy(Dimens.cardGap),
            ) {
                rowCards.forEach { FeatureCard(it, Modifier.weight(1f).fillMaxHeight()) }
                repeat(perRow - rowCards.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun FeatureCard(data: FeatureCardData, modifier: Modifier = Modifier) {
    DashboardCard(modifier, data.onClick) {
        Canvas(Modifier.size(data.watermarkSize).align(Alignment.TopEnd)) { data.watermark(this) }

        Column(
            modifier = Modifier.fillMaxSize().padding(Dimens.cardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.badgeSize)
                    .clip(RoundedCornerShape(Dimens.badgeRadius))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) { data.icon() }

            Text(data.title, style = AppText.title)
        }
    }
}

/** Key numbers from the saved data (Room): energy, money and how much of the home solar covers. */
@Composable
private fun GlanceCard(profile: SolarProfile, appliances: List<Appliance>) {
    val usage = appliances.totalDailyKwh()
    DashboardCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(Dimens.cardPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Your solar today", style = AppText.title)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Energy a day", "%.1f kWh".format(profile.dailyKwh), Modifier.weight(1f))
                StatTile("Saved a day", "RM %.2f".format(profile.dailyKwh * profile.tariffRm), Modifier.weight(1f))
                StatTile(
                    "Home covered",
                    if (appliances.isEmpty()) "--" else "%.0f%%".format(coveragePercent(profile.dailyKwh, usage)),
                    Modifier.weight(1f),
                )
            }
        }
    }
}
