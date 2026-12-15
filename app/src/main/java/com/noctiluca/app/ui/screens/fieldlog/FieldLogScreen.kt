package com.noctiluca.app.ui.screens.fieldlog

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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctiluca.app.domain.model.DarkSkySite
import com.noctiluca.app.domain.model.Expedition
import com.noctiluca.app.domain.util.ExposureCalculator
import com.noctiluca.app.domain.util.SensorPreset
import com.noctiluca.app.ui.components.BortleBadge
import com.noctiluca.app.ui.components.EmptyStateCard
import com.noctiluca.app.ui.components.MetricTile
import com.noctiluca.app.ui.components.SyncStatusBadge
import com.noctiluca.app.ui.theme.AuroraTeal
import com.noctiluca.app.ui.theme.NebulaViolet
import com.noctiluca.app.ui.theme.SolarAmber
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FieldLogScreen(
    viewModel: FieldLogViewModel,
    preselectedSiteId: String? = null,
    onConsumePreselectedSite: () -> Unit = {},
    onOpenExpedition: (String) -> Unit,
    onNavigateToAuth: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var initialSiteForDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var showCalculatorDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(preselectedSiteId) {
        if (!preselectedSiteId.isNullOrBlank()) {
            initialSiteForDialog = preselectedSiteId
            showCreateDialog = true
            onConsumePreselectedSite()
        }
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
                            text = "Field Logbook",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Offline-first Room expeditions & exposure lab",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showCalculatorDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = "Offline NPF Exposure Calculator"
                        )
                    }
                    IconButton(
                        enabled = !state.isSyncing,
                        onClick = {
                            if (state.isAuthenticated) {
                                viewModel.syncNow()
                            } else {
                                onNavigateToAuth()
                            }
                        }
                    ) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            BadgedBox(
                                badge = {
                                    if (state.pendingSyncCount > 0) {
                                        Badge { Text("${state.pendingSyncCount}") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudSync,
                                    contentDescription = "Sync field logs"
                                )
                            }
                        }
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
                    initialSiteForDialog = null
                    showCreateDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "Plan expedition")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Expeditions",
                        value = "${state.expeditions.size}",
                        accentColor = AuroraTeal,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Targets",
                        value = "${state.capturedTargets}/${state.totalTargets}",
                        accentColor = NebulaViolet,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Pending Sync",
                        value = "${state.pendingSyncCount}",
                        accentColor = SolarAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Offline NPF & 500-Rule Lab",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Compute star-trail-free shutter limits with zero signal.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(onClick = { showCalculatorDialog = true }) {
                            Text("Open")
                        }
                    }
                }
            }

            if (state.expeditions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = "No Field Expeditions Yet",
                        subtitle = "Plan a dark-sky outing and log celestial targets offline. Signed-in observers can sync logs to the cloud.",
                        actionLabel = "Plan First Expedition",
                        onAction = {
                            initialSiteForDialog = null
                            showCreateDialog = true
                        }
                    )
                }
            } else {
                items(state.expeditions, key = { it.id }) { expedition ->
                    ExpeditionCard(
                        expedition = expedition,
                        onOpen = { onOpenExpedition(expedition.id) },
                        onDelete = { viewModel.deleteExpedition(expedition.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        ExpeditionEditorDialog(
            titleHeading = "Plan Dark-Sky Expedition",
            sites = state.availableSites,
            initialSiteId = initialSiteForDialog,
            onDismiss = { showCreateDialog = false },
            onSave = { title, siteId, date, gear, notes, bortle ->
                viewModel.createExpedition(
                    title = title,
                    siteId = siteId,
                    plannedDate = date,
                    gearSummary = gear,
                    notes = notes,
                    bortleEstimate = bortle,
                    onCreated = { createdId ->
                        showCreateDialog = false
                        onOpenExpedition(createdId)
                    }
                )
            }
        )
    }

    if (showCalculatorDialog) {
        OfflineExposureCalculatorDialog(onDismiss = { showCalculatorDialog = false })
    }
}

@Composable
private fun ExpeditionCard(
    expedition: Expedition,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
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
                        text = expedition.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditCalendar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = buildString {
                                append(expedition.plannedDate)
                                if (!expedition.siteName.isNullOrBlank()) {
                                    append(" · ")
                                    append(expedition.siteName)
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete expedition",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (expedition.gearSummary.isNotBlank()) {
                Text(
                    text = "Optics: ${expedition.gearSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SyncStatusBadge(syncState = expedition.syncState)
                BortleBadge(bortleClass = expedition.bortleEstimate)
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${expedition.capturedCount}/${expedition.observations.size} targets · ${
                        String.format(Locale.US, "%.1f", expedition.totalIntegrationMinutes)
                    } min",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun ExpeditionEditorDialog(
    titleHeading: String,
    sites: List<DarkSkySite>,
    initialTitle: String = "",
    initialSiteId: String? = null,
    initialDate: String = LocalDate.now().toString(),
    initialGear: String = "",
    initialNotes: String = "",
    initialBortle: Int = 3,
    onDismiss: () -> Unit,
    onSave: (String, String?, String, String, String, Int) -> Unit
) {
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var selectedSiteId by rememberSaveable { mutableStateOf(initialSiteId) }
    var plannedDate by rememberSaveable { mutableStateOf(initialDate) }
    var gearSummary by rememberSaveable { mutableStateOf(initialGear) }
    var notes by rememberSaveable { mutableStateOf(initialNotes) }
    var bortle by rememberSaveable { mutableFloatStateOf(initialBortle.toFloat()) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleHeading) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Expedition Title") },
                    placeholder = { Text("e.g., New Moon Orion Session") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = plannedDate,
                    onValueChange = { plannedDate = it },
                    label = { Text("Night Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (sites.isNotEmpty()) {
                    Text(
                        text = "Linked Dark-Sky Site (optional)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedSiteId == null,
                                onClick = { selectedSiteId = null },
                                label = { Text("Custom Location") }
                            )
                        }
                        items(sites, key = { it.id }) { site ->
                            FilterChip(
                                selected = selectedSiteId == site.id,
                                onClick = {
                                    selectedSiteId = site.id
                                    bortle = site.bortleClass.toFloat()
                                },
                                label = { Text(site.name) }
                            )
                        }
                    }
                }
                Text(
                    text = "Estimated Bortle Class: ${bortle.roundToInt()}",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = bortle,
                    onValueChange = { bortle = it },
                    valueRange = 1f..9f,
                    steps = 7
                )
                OutlinedTextField(
                    value = gearSummary,
                    onValueChange = { gearSummary = it },
                    label = { Text("Optics & Tracker Rig") },
                    placeholder = { Text("e.g., 135mm f/2 + Star Adventurer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Session Checklist & Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        title.trim().length < 2 -> errorText = "Enter an expedition title."
                        plannedDate.trim().length < 6 -> errorText = "Enter a valid date."
                        else -> {
                            errorText = null
                            onSave(title, selectedSiteId, plannedDate, gearSummary, notes, bortle.roundToInt())
                        }
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun OfflineExposureCalculatorDialog(
    onDismiss: () -> Unit,
    onApplyShutter: ((Double, Int, Int) -> Unit)? = null
) {
    var presetName by rememberSaveable { mutableStateOf(SensorPreset.APS_C.name) }
    val preset = SensorPreset.entries.firstOrNull { it.name == presetName } ?: SensorPreset.APS_C
    var focalText by rememberSaveable { mutableStateOf("24") }
    var apertureText by rememberSaveable { mutableStateOf("2.0") }
    var declinationText by rememberSaveable { mutableStateOf("20") }

    val focal = focalText.toDoubleOrNull() ?: 24.0
    val aperture = apertureText.toDoubleOrNull() ?: 2.0
    val declination = declinationText.toDoubleOrNull() ?: 0.0
    val result = remember(preset, focal, aperture, declination) {
        ExposureCalculator.calculate(
            focalLengthMm = focal,
            apertureF = aperture,
            pixelPitchUm = preset.defaultPixelPitchUm,
            cropFactor = preset.cropFactor,
            declinationDeg = declination
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Offline NPF Exposure Lab") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sensor Format",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SensorPreset.entries) { option ->
                        FilterChip(
                            selected = preset == option,
                            onClick = { presetName = option.name },
                            label = { Text(option.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = focalText,
                        onValueChange = { focalText = it },
                        label = { Text("Focal (mm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = apertureText,
                        onValueChange = { apertureText = it },
                        label = { Text("Aperture f/") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = declinationText,
                    onValueChange = { declinationText = it },
                    label = { Text("Target Declination (° from equator)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "NPF Pinpoint Stars: ${result.npfStrictSeconds}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = AuroraTeal
                        )
                        Text(
                            text = "NPF Relaxed Limit: ${result.npfRelaxedSeconds}s",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Classic 500 Rule: ${result.rule500Seconds}s",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Suggested ISO ${result.suggestedIso} · ${result.suggestedFramesFor30Min} frames for 30m integration",
                            style = MaterialTheme.typography.labelMedium,
                            color = SolarAmber
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (onApplyShutter != null) {
                Button(
                    onClick = {
                        onApplyShutter(
                            result.npfRelaxedSeconds,
                            focal.roundToInt(),
                            result.suggestedIso
                        )
                        onDismiss()
                    }
                ) {
                    Text("Use Values")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            if (onApplyShutter != null) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
