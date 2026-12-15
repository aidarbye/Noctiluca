package com.noctiluca.app.ui.screens.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctiluca.app.domain.model.UserProfile
import com.noctiluca.app.notification.NotificationHelper
import com.noctiluca.app.ui.components.BortleBadge
import com.noctiluca.app.ui.components.MetricTile
import com.noctiluca.app.ui.components.StatusBanner
import com.noctiluca.app.ui.components.formatTimestamp
import com.noctiluca.app.ui.theme.AuroraTeal
import com.noctiluca.app.ui.theme.NebulaViolet
import com.noctiluca.app.ui.theme.SolarAmber
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    notificationHelper: NotificationHelper,
    onNavigateToAuth: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var hasNotificationPerm by remember { mutableStateOf(notificationHelper.hasNotificationPermission()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPerm = granted
    }

    LaunchedEffect(state.session.isAuthenticated) {
        if (state.session.isAuthenticated) {
            viewModel.refreshProfile(force = false)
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
                            text = "Observatory Profile",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.session.isAuthenticated) {
                                "Authenticated Observer"
                            } else {
                                "Guest Mode · Local Offline Access"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (state.session.isAuthenticated) {
                        IconButton(onClick = { viewModel.refreshProfile(force = true) }) {
                            Icon(imageVector = Icons.Outlined.Refresh, contentDescription = "Refresh remote profile")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isRefreshing) {
                item {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            if (state.errorMessage != null) {
                item {
                    StatusBanner(
                        message = state.errorMessage.orEmpty(),
                        isError = true,
                        actionLabel = "Retry",
                        onAction = { viewModel.refreshProfile(force = true) }
                    )
                }
            }

            item {
                val profile = state.session.profile
                if (state.session.isAuthenticated && profile != null) {
                    AuthenticatedProfileCard(
                        profile = profile,
                        pendingSyncCount = state.pendingSyncCount,
                        onEditProfile = { showEditDialog = true },
                        onSyncExpeditions = viewModel::triggerExpeditionSync,
                        onLogout = viewModel::logout
                    )
                } else {
                    GuestRoleCard(onNavigateToAuth = onNavigateToAuth)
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Field Optics & Night Adaptation",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Red Night-Vision Mode",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "Preserves dark-adapted vision under Bortle 1–3 skies.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.settings.nightVisionEnabled,
                                onCheckedChange = viewModel::setNightVision
                            )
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
                                text = "Aurora Alerts & WorkManager",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (hasNotificationPerm) {
                                    AuroraTeal.copy(alpha = 0.16f)
                                } else {
                                    SolarAmber.copy(alpha = 0.16f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasNotificationPerm) {
                                            Icons.Outlined.NotificationsActive
                                        } else {
                                            Icons.Outlined.NotificationsOff
                                        },
                                        contentDescription = null,
                                        tint = if (hasNotificationPerm) AuroraTeal else SolarAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (hasNotificationPerm) "Alerts On" else "Permission Needed",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hasNotificationPerm) AuroraTeal else SolarAmber
                                    )
                                }
                            }
                        }

                        if (!hasNotificationPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Enable Notification Permission")
                            }
                        }

                        Column {
                            Text(
                                text = "Aurora Kp Alert Threshold: Kp ${
                                    String.format(Locale.US, "%.1f", state.settings.kpAlertThreshold)
                                }",
                                style = MaterialTheme.typography.labelLarge,
                                color = SolarAmber
                            )
                            Slider(
                                value = state.settings.kpAlertThreshold.toFloat(),
                                onValueChange = { raw ->
                                    val snapped = (raw * 2f).roundToInt() / 2.0
                                    viewModel.setKpThreshold(snapped)
                                },
                                valueRange = 1f..7f,
                                steps = 11
                            )
                        }

                        Text(
                            text = "Periodic Monitor: Every 3h (Network + Battery-Not-Low)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Last Run: ${formatTimestamp(state.settings.lastBackgroundRunAt)} · ${state.settings.lastBackgroundSummary}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Button(
                            onClick = viewModel::runSpaceWeatherCheckNow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Run WorkManager Check Now")
                        }
                    }
                }
            }
        }
    }

    val currentProfile = state.session.profile
    if (showEditDialog && currentProfile != null) {
        EditProfileDialog(
            profile = currentProfile,
            isSaving = state.isUpdatingProfile,
            onDismiss = { showEditDialog = false },
            onSave = { name, handle, bortle, optics, bio ->
                viewModel.updateProfile(
                    displayName = name,
                    handle = handle,
                    homeBortle = bortle,
                    primaryOptics = optics,
                    bio = bio,
                    onSuccess = { showEditDialog = false }
                )
            }
        )
    }
}

@Composable
private fun GuestRoleCard(onNavigateToAuth: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = "Browsing as Guest",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Role: Guest Observer",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = "Available as Guest: Live NOAA geomagnetic Kp telemetry, Open-Meteo dark-sky forecasts, cached offline site browsing, local Room field expeditions, and the NPF Exposure Lab.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Unlocked when Signed In: Remote observatory profile, cloud expedition backup & sync, publishing new dark-sky sites, and posting live sky condition reports.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(
                onClick = onNavigateToAuth,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sign In or Create Account")
            }
        }
    }
}

@Composable
private fun AuthenticatedProfileCard(
    profile: UserProfile,
    pendingSyncCount: Int,
    onEditProfile: () -> Unit,
    onSyncExpeditions: () -> Unit,
    onLogout: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, AuroraTeal.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = AuroraTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AUTHENTICATED OBSERVER",
                            style = MaterialTheme.typography.labelMedium,
                            color = AuroraTeal
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "@${profile.observatoryHandle} · ${profile.email}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BortleBadge(bortleClass = profile.homeBortle)
            }

            if (profile.primaryOptics.isNotBlank()) {
                Text(
                    text = "Primary Optics: ${profile.primaryOptics}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (profile.bio.isNotBlank()) {
                Text(
                    text = profile.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "Cloud Logs",
                    value = "${profile.expeditionCount}",
                    accentColor = AuroraTeal,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Targets",
                    value = "${profile.observationCount}",
                    accentColor = NebulaViolet,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Reports",
                    value = "${profile.reportsCount}",
                    accentColor = SolarAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditProfile,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Profile")
                }
                OutlinedButton(
                    onClick = onSyncExpeditions,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (pendingSyncCount > 0) "Sync ($pendingSyncCount)" else "Sync Logs")
                }
            }

            TextButton(
                onClick = onLogout,
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sign Out", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, String) -> Unit
) {
    var displayName by rememberSaveable { mutableStateOf(profile.displayName) }
    var handle by rememberSaveable { mutableStateOf(profile.observatoryHandle) }
    var bortle by rememberSaveable { mutableFloatStateOf(profile.homeBortle.toFloat()) }
    var optics by rememberSaveable { mutableStateOf(profile.primaryOptics) }
    var bio by rememberSaveable { mutableStateOf(profile.bio) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Observatory Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("Observatory Handle") },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Home Bortle Class: ${bortle.roundToInt()}",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = bortle,
                    onValueChange = { bortle = it },
                    valueRange = 1f..9f,
                    steps = 7
                )
                OutlinedTextField(
                    value = optics,
                    onValueChange = { optics = it },
                    label = { Text("Primary Optics") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Observer Bio") },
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
                enabled = !isSaving,
                onClick = {
                    val cleanHandle = handle.trim().removePrefix("@")
                    when {
                        displayName.trim().length < 2 -> validationError = "Name must be at least 2 characters."
                        !Regex("^[A-Za-z0-9_.-]{3,24}$").matches(cleanHandle) -> {
                            validationError = "Handle must be 3–24 valid characters."
                        }
                        else -> {
                            validationError = null
                            onSave(displayName, cleanHandle, bortle.roundToInt(), optics, bio)
                        }
                    }
                }
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
