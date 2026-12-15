package com.noctiluca.app.ui.screens.sites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctiluca.app.domain.model.SkyReport
import com.noctiluca.app.ui.components.AuthRestrictedCard
import com.noctiluca.app.ui.components.BortleBadge
import com.noctiluca.app.ui.components.EmptyStateCard
import com.noctiluca.app.ui.components.HourlyCloudStrip
import com.noctiluca.app.ui.components.LoadingBlock
import com.noctiluca.app.ui.components.MetricTile
import com.noctiluca.app.ui.components.StatusBanner
import com.noctiluca.app.ui.components.formatTimestamp
import com.noctiluca.app.ui.theme.AuroraTeal
import com.noctiluca.app.ui.theme.NebulaViolet
import com.noctiluca.app.ui.theme.SolarAmber
import com.noctiluca.app.ui.theme.StormCoral
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteDetailScreen(
    viewModel: SiteDetailViewModel,
    onBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onPlanExpedition: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showReportDialog by rememberSaveable { mutableStateOf(false) }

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
                title = { Text(state.site?.name ?: "Site Telemetry", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val isFav = state.site?.isFavorite == true
                    IconButton(onClick = viewModel::toggleFavorite) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite site",
                            tint = if (isFav) StormCoral else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.refresh(force = true) }) {
                        Icon(imageVector = Icons.Outlined.Refresh, contentDescription = "Refresh forecast")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val site = state.site
        if (site == null) {
            LoadingBlock(
                label = "Loading dark-sky location...",
                modifier = Modifier.padding(innerPadding).padding(16.dp)
            )
            return@Scaffold
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refresh(force = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.errorMessage != null) {
                    item {
                        StatusBanner(
                            message = "${state.errorMessage} Displaying cached telemetry.",
                            isError = true,
                            actionLabel = "Retry",
                            onAction = { viewModel.refresh(force = true) }
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = site.region,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%.4f°, %.4f° · Elevation %dm",
                                            site.latitude,
                                            site.longitude,
                                            site.elevationMeters
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BortleBadge(bortleClass = site.bortleClass)
                            }
                            Text(
                                text = site.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onPlanExpedition,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Plan Offline Expedition Here")
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Astronomical Sky Forecast",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = formatTimestamp(site.lastForecastFetchedAt ?: 0L),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricTile(
                                    label = "Cloud Cover",
                                    value = site.lastCloudCover?.let { "$it%" } ?: "--",
                                    accentColor = AuroraTeal,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = "Temp",
                                    value = site.lastTempC?.let { "${String.format(Locale.US, "%.1f", it)}°C" } ?: "--",
                                    accentColor = NebulaViolet,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = "Observing",
                                    value = site.observingScore?.let { "$it/100" } ?: "--",
                                    accentColor = SolarAmber,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricTile(
                                    label = "Visibility",
                                    value = site.lastVisibilityKm?.let { "${String.format(Locale.US, "%.1f", it)} km" } ?: "--",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = "Wind",
                                    value = site.lastWindKmh?.let { "${String.format(Locale.US, "%.1f", it)} km/h" } ?: "--",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = "Sunset",
                                    value = site.lastSunset ?: "--:--",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (state.hourlySlots.isNotEmpty()) {
                                Text(
                                    text = "Clear-Sky Timeline (taller bar = clearer sky)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HourlyCloudStrip(slots = state.hourlySlots)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Observer Sky Reports (${state.reports.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (state.isAuthenticated) {
                            OutlinedButton(onClick = { showReportDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.AddComment,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Post Report")
                            }
                        }
                    }
                }

                if (!state.isAuthenticated) {
                    item {
                        AuthRestrictedCard(
                            title = "Post Live Sky Conditions",
                            description = "Sign in to share observed Bortle, seeing, and transparency reports.",
                            onSignInClick = onNavigateToAuth
                        )
                    }
                }

                if (state.reports.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.RateReview,
                            title = "No Observer Reports Yet",
                            subtitle = "Be the first observer to report real-time seeing and sky transparency here."
                        )
                    }
                } else {
                    items(state.reports, key = { it.id }) { report ->
                        SkyReportCard(report = report)
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        PostSkyReportDialog(
            initialBortle = state.site?.bortleClass ?: 3,
            isSubmitting = state.isSubmittingReport,
            onDismiss = { showReportDialog = false },
            onSubmit = { bortle, transparency, seeing, notes ->
                viewModel.submitReport(
                    observedBortle = bortle,
                    transparency = transparency,
                    seeing = seeing,
                    notes = notes,
                    onSuccess = { showReportDialog = false }
                )
            }
        )
    }
}

@Composable
private fun SkyReportCard(report: SkyReport) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "@${report.authorHandle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                BortleBadge(bortleClass = report.observedBortle)
            }
            Text(
                text = "Transparency ${report.transparencyRating}/5 · Seeing ${report.seeingRating}/5",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = report.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = report.createdAt.replace("T", " ").removeSuffix("Z"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PostSkyReportDialog(
    initialBortle: Int,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Int, Int, Int, String) -> Unit
) {
    var bortle by rememberSaveable { mutableFloatStateOf(initialBortle.toFloat()) }
    var transparency by rememberSaveable { mutableFloatStateOf(4f) }
    var seeing by rememberSaveable { mutableFloatStateOf(4f) }
    var notes by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post Sky Condition Report") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Observed Bortle: ${bortle.roundToInt()}", style = MaterialTheme.typography.labelLarge)
                Slider(value = bortle, onValueChange = { bortle = it }, valueRange = 1f..9f, steps = 7)

                Text("Transparency: ${transparency.roundToInt()}/5", style = MaterialTheme.typography.labelLarge)
                Slider(value = transparency, onValueChange = { transparency = it }, valueRange = 1f..5f, steps = 3)

                Text("Atmospheric Seeing: ${seeing.roundToInt()}/5", style = MaterialTheme.typography.labelLarge)
                Slider(value = seeing, onValueChange = { seeing = it }, valueRange = 1f..5f, steps = 3)

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Field Observations") },
                    placeholder = { Text("e.g., Crisp Milky Way core, light dew after 02:00") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (notes.trim().length < 3) {
                        errorText = "Enter at least 3 characters of condition notes."
                    } else {
                        errorText = null
                        onSubmit(
                            bortle.roundToInt(),
                            transparency.roundToInt(),
                            seeing.roundToInt(),
                            notes
                        )
                    }
                }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
