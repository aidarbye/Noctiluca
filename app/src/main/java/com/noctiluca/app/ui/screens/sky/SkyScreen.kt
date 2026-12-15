package com.noctiluca.app.ui.screens.sky

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctiluca.app.domain.model.AlertSeverity
import com.noctiluca.app.domain.model.DarkSkySite
import com.noctiluca.app.domain.model.SpaceAlert
import com.noctiluca.app.ui.components.BortleBadge
import com.noctiluca.app.ui.components.EmptyStateCard
import com.noctiluca.app.ui.components.ErrorStateCard
import com.noctiluca.app.ui.components.KpIndexChart
import com.noctiluca.app.ui.components.LoadingBlock
import com.noctiluca.app.ui.components.MetricTile
import com.noctiluca.app.ui.components.StatusBanner
import com.noctiluca.app.ui.components.formatTimestamp
import com.noctiluca.app.ui.components.kpColor
import com.noctiluca.app.ui.theme.AuroraTeal
import com.noctiluca.app.ui.theme.NebulaViolet
import com.noctiluca.app.ui.theme.SolarAmber
import com.noctiluca.app.ui.theme.StormCoral
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkyScreen(
    viewModel: SkyViewModel,
    onOpenSiteDetail: (String) -> Unit,
    onOpenSitesTab: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.refreshAll(force = false)
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Noctiluca",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Space Weather & Night Sky",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleNightVision) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = "Toggle Red Night Vision",
                            tint = if (state.settings.nightVisionEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = { viewModel.refreshAll(force = true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh telemetry"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refreshAll(force = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.errorMessage != null && state.kpReadings.isNotEmpty()) {
                    item {
                        StatusBanner(
                            message = "${state.errorMessage} Showing cached readings (${formatTimestamp(state.lastUpdatedAt)}).",
                            isError = true,
                            actionLabel = "Retry",
                            onAction = { viewModel.refreshAll(force = true) }
                        )
                    }
                }

                when {
                    state.isRefreshing && state.kpReadings.isEmpty() -> {
                        item {
                            LoadingBlock("Fetching live NOAA planetary Kp telemetry...")
                        }
                    }
                    state.errorMessage != null && state.kpReadings.isEmpty() -> {
                        item {
                            ErrorStateCard(
                                message = state.errorMessage ?: "Unable to fetch space weather.",
                                onRetry = { viewModel.refreshAll(force = true) }
                            )
                        }
                    }
                    state.kpReadings.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.AutoAwesome,
                                title = "No Geomagnetic Readings Yet",
                                subtitle = "Pull to refresh to retrieve planetary Kp index data from NOAA SWPC.",
                                actionLabel = "Load Live Telemetry",
                                onAction = { viewModel.refreshAll(force = true) }
                            )
                        }
                    }
                    else -> {
                        item {
                            KpHeroCard(state = state, onRunBackgroundCheck = viewModel::triggerBackgroundSpaceCheck)
                        }
                    }
                }

                item {
                    val featured = state.featuredSite
                    if (featured != null) {
                        FeaturedSiteCard(
                            site = featured,
                            onInspect = { onOpenSiteDetail(featured.id) },
                            onBrowseAll = onOpenSitesTab
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NOAA Space Weather Bulletins",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${state.alerts.size} active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.alerts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.NightsStay,
                            title = "No Recent SWPC Bulletins",
                            subtitle = "Active solar warnings and geomagnetic watches will appear here once synced."
                        )
                    }
                } else {
                    items(state.alerts.take(6), key = { it.id }) { alert ->
                        SpaceAlertCard(alert = alert)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpHeroCard(
    state: SkyUiState,
    onRunBackgroundCheck: () -> Unit
) {
    val latest = state.latestKp ?: return
    val accent = kpColor(latest.kpValue)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "PLANETARY K-INDEX (NOAA)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Kp ${String.format(Locale.US, "%.2f", latest.kpValue)}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = accent
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = latest.stormScale,
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Text(
                    text = formatTimestamp(state.lastUpdatedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = latest.auroraLatitudeHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            KpIndexChart(
                readings = state.kpReadings,
                alertThreshold = state.settings.kpAlertThreshold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "24h Peak",
                    value = "Kp ${String.format(Locale.US, "%.1f", state.peak24hKp)}",
                    accentColor = kpColor(state.peak24hKp),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "A-Index",
                    value = "${latest.aRunning}",
                    accentColor = NebulaViolet,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Stations",
                    value = "${latest.stationCount}",
                    accentColor = AuroraTeal,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = onRunBackgroundCheck,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run Background Aurora Check Now")
            }
        }
    }
}

@Composable
private fun FeaturedSiteCard(
    site: DarkSkySite,
    onInspect: () -> Unit,
    onBrowseAll: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OBSERVING WINDOW · SELECTED SITE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = site.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = site.region,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BortleBadge(bortleClass = site.bortleClass)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Cloud Cover",
                    value = site.lastCloudCover?.let { "$it%" } ?: "--",
                    accentColor = when {
                        (site.lastCloudCover ?: 100) <= 25 -> AuroraTeal
                        (site.lastCloudCover ?: 100) <= 60 -> SolarAmber
                        else -> StormCoral
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Visibility",
                    value = site.lastVisibilityKm?.let { "${String.format(Locale.US, "%.1f", it)} km" } ?: "--",
                    accentColor = NebulaViolet,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Sunset",
                    value = site.lastSunset ?: "--:--",
                    accentColor = SolarAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBrowseAll) {
                    Text("All Dark-Sky Sites")
                }
                OutlinedButton(onClick = onInspect) {
                    Text("Hourly Forecast & Reports")
                }
            }
        }
    }
}

@Composable
private fun SpaceAlertCard(alert: SpaceAlert) {
    val accent = when (alert.severity) {
        AlertSeverity.STORM -> StormCoral
        AlertSeverity.WARNING -> SolarAmber
        AlertSeverity.WATCH -> NebulaViolet
        AlertSeverity.INFO -> AuroraTeal
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${alert.severity.name} · ${alert.productId}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = alert.issuedAt,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = alert.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = alert.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
