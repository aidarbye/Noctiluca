package com.noctiluca.app.ui.screens.fieldlog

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.noctiluca.app.domain.model.TargetObservation
import com.noctiluca.app.ui.components.BortleBadge
import com.noctiluca.app.ui.components.EmptyStateCard
import com.noctiluca.app.ui.components.LoadingBlock
import com.noctiluca.app.ui.components.MetricTile
import com.noctiluca.app.ui.components.SyncStatusBadge
import com.noctiluca.app.ui.theme.AuroraTeal
import com.noctiluca.app.ui.theme.NebulaViolet
import com.noctiluca.app.ui.theme.SolarAmber
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpeditionDetailScreen(
    viewModel: ExpeditionDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditExpedition by rememberSaveable { mutableStateOf(false) }
    var editingObservationId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddObservation by rememberSaveable { mutableStateOf(false) }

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
                title = { Text(state.expedition?.title ?: "Expedition", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.expedition != null) {
                        IconButton(onClick = { showEditExpedition = true }) {
                            Icon(imageVector = Icons.Outlined.Edit, contentDescription = "Edit expedition")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (state.expedition != null) {
                FloatingActionButton(
                    onClick = {
                        editingObservationId = null
                        showAddObservation = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = "Log celestial target")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val expedition = state.expedition
        if (expedition == null) {
            LoadingBlock(
                label = "Loading expedition log...",
                modifier = Modifier.padding(innerPadding).padding(16.dp)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SyncStatusBadge(syncState = expedition.syncState)
                            BortleBadge(bortleClass = expedition.bortleEstimate)
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = expedition.plannedDate,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!expedition.siteName.isNullOrBlank()) {
                            Text(
                                text = "Site: ${expedition.siteName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (expedition.gearSummary.isNotBlank()) {
                            Text(
                                text = "Rig: ${expedition.gearSummary}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (expedition.notes.isNotBlank()) {
                            Text(
                                text = expedition.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricTile(
                                label = "Captured",
                                value = "${expedition.capturedCount}/${expedition.observations.size}",
                                accentColor = AuroraTeal,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Integration",
                                value = "${String.format(Locale.US, "%.1f", expedition.totalIntegrationMinutes)}m",
                                accentColor = NebulaViolet,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Target Observation List (${expedition.observations.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (expedition.observations.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "No Celestial Targets Logged",
                        subtitle = "Add nebulae, galaxies, or Milky Way panels with ISO, focal length, shutter speed, and frame count.",
                        actionLabel = "Add First Target",
                        onAction = {
                            editingObservationId = null
                            showAddObservation = true
                        }
                    )
                }
            } else {
                items(expedition.observations, key = { it.id }) { target ->
                    ObservationCard(
                        observation = target,
                        onToggleCaptured = { checked ->
                            viewModel.toggleCaptured(target.id, checked)
                        },
                        onEdit = {
                            editingObservationId = target.id
                            showAddObservation = true
                        },
                        onDelete = { viewModel.deleteObservation(target.id) }
                    )
                }
            }
        }
    }

    val currentExp = state.expedition
    if (showEditExpedition && currentExp != null) {
        ExpeditionEditorDialog(
            titleHeading = "Edit Expedition",
            sites = state.availableSites,
            initialTitle = currentExp.title,
            initialSiteId = currentExp.siteId,
            initialDate = currentExp.plannedDate,
            initialGear = currentExp.gearSummary,
            initialNotes = currentExp.notes,
            initialBortle = currentExp.bortleEstimate,
            onDismiss = { showEditExpedition = false },
            onSave = { title, siteId, date, gear, notes, bortle ->
                viewModel.updateExpedition(title, siteId, date, gear, notes, bortle)
                showEditExpedition = false
            }
        )
    }

    if (showAddObservation) {
        val editingObservation = currentExp?.observations?.firstOrNull { it.id == editingObservationId }
        ObservationEditorDialog(
            existing = editingObservation,
            onDismiss = { showAddObservation = false },
            onSave = { name, code, focal, iso, shutter, frames, captured, notes ->
                viewModel.saveObservation(
                    observationId = editingObservationId,
                    objectName = name,
                    catalogCode = code,
                    focalLengthMm = focal,
                    iso = iso,
                    shutterSeconds = shutter,
                    frameCount = frames,
                    captured = captured,
                    fieldNotes = notes
                )
                showAddObservation = false
            }
        )
    }
}

@Composable
private fun ObservationCard(
    observation: TargetObservation,
    onToggleCaptured: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            1.dp,
            if (observation.captured) AuroraTeal.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = observation.captured,
                onCheckedChange = onToggleCaptured
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = observation.objectName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (observation.catalogCode.isNotBlank()) {
                        Text(
                            text = observation.catalogCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = SolarAmber
                        )
                    }
                }
                Text(
                    text = "${observation.focalLengthMm}mm · ISO ${observation.iso} · ${observation.shutterSeconds}s × ${observation.frameCount} (${
                        String.format(Locale.US, "%.1f", observation.totalIntegrationMinutes)
                    }m)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (observation.fieldNotes.isNotBlank()) {
                    Text(
                        text = observation.fieldNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column {
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(imageVector = Icons.Outlined.Edit, contentDescription = "Edit target", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(imageVector = Icons.Outlined.DeleteOutline, contentDescription = "Delete target", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ObservationEditorDialog(
    existing: TargetObservation?,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, Double, Int, Boolean, String) -> Unit
) {
    var objectName by rememberSaveable { mutableStateOf(existing?.objectName ?: "") }
    var catalogCode by rememberSaveable { mutableStateOf(existing?.catalogCode ?: "") }
    var focalText by rememberSaveable { mutableStateOf((existing?.focalLengthMm ?: 135).toString()) }
    var isoText by rememberSaveable { mutableStateOf((existing?.iso ?: 1600).toString()) }
    var shutterText by rememberSaveable { mutableStateOf((existing?.shutterSeconds ?: 15.0).toString()) }
    var framesText by rememberSaveable { mutableStateOf((existing?.frameCount ?: 40).toString()) }
    var captured by rememberSaveable { mutableStateOf(existing?.captured ?: false) }
    var fieldNotes by rememberSaveable { mutableStateOf(existing?.fieldNotes ?: "") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    var showCalc by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Log Celestial Target" else "Edit Target Observation") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = objectName,
                    onValueChange = { objectName = it },
                    label = { Text("Target Name") },
                    placeholder = { Text("e.g., Andromeda Galaxy") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = catalogCode,
                    onValueChange = { catalogCode = it },
                    label = { Text("Catalog Code (Messier / NGC / IC)") },
                    placeholder = { Text("e.g., M31") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showCalc = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Estimate Shutter via Offline NPF Lab")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = focalText,
                        onValueChange = { focalText = it },
                        label = { Text("Focal mm") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = isoText,
                        onValueChange = { isoText = it },
                        label = { Text("ISO") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = shutterText,
                        onValueChange = { shutterText = it },
                        label = { Text("Shutter (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = framesText,
                        onValueChange = { framesText = it },
                        label = { Text("Frames") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = captured, onCheckedChange = { captured = it })
                    Text("Mark target as captured", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = fieldNotes,
                    onValueChange = { fieldNotes = it },
                    label = { Text("Field Notes (filters, guiding, dew)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val focal = focalText.toIntOrNull()
                    val iso = isoText.toIntOrNull()
                    val shutter = shutterText.toDoubleOrNull()
                    val frames = framesText.toIntOrNull()
                    when {
                        objectName.trim().length < 2 -> validationError = "Target name is required."
                        focal == null || focal !in 8..4000 -> validationError = "Enter focal length between 8 and 4000 mm."
                        iso == null || iso !in 50..102400 -> validationError = "Enter a valid ISO value."
                        shutter == null || shutter <= 0.0 -> validationError = "Shutter duration must be positive."
                        frames == null || frames !in 1..5000 -> validationError = "Frame count must be between 1 and 5000."
                        else -> {
                            validationError = null
                            onSave(objectName, catalogCode, focal, iso, shutter, frames, captured, fieldNotes)
                        }
                    }
                }
            ) {
                Text("Save Target")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showCalc) {
        OfflineExposureCalculatorDialog(
            onDismiss = { showCalc = false },
            onApplyShutter = { recommendedShutter, recommendedFocal, recommendedIso ->
                shutterText = recommendedShutter.toString()
                focalText = recommendedFocal.toString()
                isoText = recommendedIso.toString()
            }
        )
    }
}
