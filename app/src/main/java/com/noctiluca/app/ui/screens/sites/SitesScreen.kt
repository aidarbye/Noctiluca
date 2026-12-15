package com.noctiluca.app.ui.screens.sites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctiluca.app.domain.model.DarkSkySite
import com.noctiluca.app.ui.components.AuthRestrictedCard
import com.noctiluca.app.ui.components.BortleBadge
import com.noctiluca.app.ui.components.EmptyStateCard
import com.noctiluca.app.ui.components.ErrorStateCard
import com.noctiluca.app.ui.components.LoadingBlock
import com.noctiluca.app.ui.components.StatusBanner
import com.noctiluca.app.ui.theme.AuroraTeal
import com.noctiluca.app.ui.theme.StormCoral
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SitesScreen(
    viewModel: SitesViewModel,
    onOpenSiteDetail: (String) -> Unit,
    onNavigateToAuth: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var showGuestPrompt by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshSites(force = false)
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
                            text = "Dark-Sky Sites",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.sites.size} cached locations · Open-Meteo telemetry",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (state.isAuthenticated) {
                        showCreateDialog = true
                    } else {
                        showGuestPrompt = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "Submit dark-sky site")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.refreshSites(force = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::updateSearch,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search dark-sky sites or regions") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SiteFilter.entries) { filter ->
                            FilterChip(
                                selected = state.activeFilter == filter,
                                onClick = { viewModel.selectFilter(filter) },
                                label = { Text(filter.label) }
                            )
                        }
                    }
                }

                if (!state.isAuthenticated) {
                    item {
                        AuthRestrictedCard(
                            title = "Community Contributions",
                            description = "Sign in to submit new dark-sky coordinates and live sky condition reports.",
                            onSignInClick = onNavigateToAuth
                        )
                    }
                }

                if (state.errorMessage != null && state.sites.isNotEmpty()) {
                    item {
                        StatusBanner(
                            message = "${state.errorMessage} Showing offline cached catalog.",
                            isError = true,
                            actionLabel = "Retry",
                            onAction = { viewModel.refreshSites(force = true) }
                        )
                    }
                }

                when {
                    state.isLoading && state.sites.isEmpty() -> {
                        item { LoadingBlock("Loading dark-sky catalog...") }
                    }
                    state.errorMessage != null && state.sites.isEmpty() -> {
                        item {
                            ErrorStateCard(
                                message = state.errorMessage ?: "Unable to load dark-sky sites.",
                                onRetry = { viewModel.refreshSites(force = true) }
                            )
                        }
                    }
                    state.filteredSites.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Explore,
                                title = "No Matching Sites",
                                subtitle = "Try clearing your search or filter to inspect all dark-sky sanctuaries."
                            )
                        }
                    }
                    else -> {
                        items(state.filteredSites, key = { it.id }) { site ->
                            DarkSkySiteCard(
                                site = site,
                                onClick = { onOpenSiteDetail(site.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(site) },
                                onPinToDashboard = { viewModel.setAsDashboardSite(site.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGuestPrompt) {
        AlertDialog(
            onDismissRequest = { showGuestPrompt = false },
            title = { Text("Account Required") },
            text = {
                Text("Guests can browse all dark-sky sites and live forecasts. Sign in or create an observer account to publish new dark-sky locations.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGuestPrompt = false
                        onNavigateToAuth()
                    }
                ) {
                    Text("Sign In / Sign Up")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGuestPrompt = false }) {
                    Text("Later")
                }
            }
        )
    }

    if (showCreateDialog) {
        CreateSiteDialog(
            isSubmitting = state.isSubmitting,
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, region, lat, lon, bortle, elevation, desc ->
                viewModel.createSite(
                    name = name,
                    region = region,
                    latitude = lat,
                    longitude = lon,
                    bortleClass = bortle,
                    elevationMeters = elevation,
                    description = desc,
                    onSuccess = { showCreateDialog = false }
                )
            }
        )
    }
}

@Composable
private fun DarkSkySiteCard(
    site: DarkSkySite,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPinToDashboard: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = site.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${site.region} · ${site.elevationMeters}m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPinToDashboard, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = "Pin to Sky dashboard",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (site.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (site.isFavorite) StormCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BortleBadge(bortleClass = site.bortleClass)
                Text(
                    text = site.bortleLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                if (site.lastCloudCover != null) {
                    Text(
                        text = "Clouds ${site.lastCloudCover}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = AuroraTeal,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "${site.reportCount} reports",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = String.format(
                    Locale.US,
                    "%.4f°, %.4f° · Added by %s",
                    site.latitude,
                    site.longitude,
                    site.addedByHandle
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreateSiteDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Double, Double, Int, Int, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var region by rememberSaveable { mutableStateOf("") }
    var latText by rememberSaveable { mutableStateOf("") }
    var lonText by rememberSaveable { mutableStateOf("") }
    var bortleText by rememberSaveable { mutableStateOf("2") }
    var elevationText by rememberSaveable { mutableStateOf("1800") }
    var description by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Dark-Sky Site") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Site Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = region,
                    onValueChange = { region = it },
                    label = { Text("Region / Country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = { lonText = it },
                        label = { Text("Longitude") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bortleText,
                        onValueChange = { bortleText = it },
                        label = { Text("Bortle (1–9)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = elevationText,
                        onValueChange = { elevationText = it },
                        label = { Text("Elevation (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Horizon & Access Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    val bortle = bortleText.toIntOrNull()
                    val elevation = elevationText.toIntOrNull()
                    when {
                        name.trim().length < 3 -> validationError = "Site name must be at least 3 characters."
                        region.trim().length < 2 -> validationError = "Region is required."
                        lat == null || lat !in -90.0..90.0 -> validationError = "Enter a valid latitude (-90 to 90)."
                        lon == null || lon !in -180.0..180.0 -> validationError = "Enter a valid longitude (-180 to 180)."
                        bortle == null || bortle !in 1..9 -> validationError = "Bortle class must be between 1 and 9."
                        elevation == null || elevation !in -500..9000 -> validationError = "Enter a realistic elevation in meters."
                        else -> {
                            validationError = null
                            onSubmit(name, region, lat, lon, bortle, elevation, description)
                        }
                    }
                }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
