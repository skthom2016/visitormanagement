package com.example.visitormanagement.presentation.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.visitormanagement.domain.model.StorageStats

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageManagementScreen(
    viewModel: StorageManagementViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCleanupDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Storage Management") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadStorageStats() }) {
                        Icon(Icons.Default.Refresh, "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.error != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.error ?: "Unknown error",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadStorageStats() }) {
                            Text("Retry")
                        }
                    }
                }
                uiState.storageStats != null -> {
                    StorageStatsContent(
                        stats = uiState.storageStats!!,
                        isCleaningUp = uiState.isCleaningUp,
                        isSyncing = uiState.isSyncing,
                        onCleanupClick = { showCleanupDialog = true },
                        onSyncClick = { viewModel.performManualSync() }
                    )
                }
            }
        }
    }

    // Cleanup confirmation dialog
    if (showCleanupDialog) {
        AlertDialog(
            onDismissRequest = { showCleanupDialog = false },
            title = { Text("Confirm Cleanup") },
            text = {
                Text(
                    "This will delete old visitor records and photos according to the retention policy:\n\n" +
                            "• Local data older than 15 days\n" +
                            "• Cloud data older than 90 days\n" +
                            "• Archives older than 2 years\n\n" +
                            "Continue?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCleanupDialog = false
                        viewModel.performManualCleanup()
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Cleanup report dialog
    uiState.lastCleanupReport?.let { report ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissReport() },
            title = { Text("Cleanup Complete") },
            text = {
                Column {
                    Text("Results:", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Local records deleted: ${report.localRecordsDeleted}")
                    Text("Local photos deleted: ${report.localPhotosDeleted}")
                    Text("Records archived: ${report.recordsArchived}")
                    Text("Cloud records deleted: ${report.cloudRecordsDeleted}")
                    Text("Cloud photos deleted: ${report.cloudPhotosDeleted}")
                    Text("Old archives removed: ${report.archivesDeleted}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Duration: ${(report.endTime - report.startTime) / 1000}s",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.dismissReport() }) {
                    Text("OK")
                }
            }
        )
    }

    // Sync report dialog
    uiState.lastSyncReport?.let { report ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissReport() },
            title = { Text(if (report.success) "Sync Complete" else "Sync Failed") },
            text = {
                Column {
                    Text("Results:", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Visitors synced to cloud: ${report.visitorsSynced}")
                    Text("Destinations synced to cloud: ${report.destinationsSyncedToCloud}")
                    Text("Destinations synced from cloud: ${report.destinationsSyncedFromCloud}")
                    if (report.errorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Error: ${report.errorMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.dismissReport() }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun StorageStatsContent(
    stats: StorageStats,
    isCleaningUp: Boolean,
    isSyncing: Boolean,
    onCleanupClick: () -> Unit,
    onSyncClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Overall storage card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (stats.isHealthy())
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Total Storage",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${stats.totalStorageMB()} MB",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (stats.isHealthy()) "Storage is healthy" else "Storage needs attention",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Local storage section
        StorageSection(
            title = "Local Storage (15-day retention)",
            items = listOf(
                "Records" to "${stats.localRecords}",
                "Photos" to "${stats.localPhotosCount}",
                "Size" to "${stats.localStorageMB} MB"
            )
        )

        // Cloud storage section
        StorageSection(
            title = "Cloud Storage (90-day retention)",
            items = listOf(
                "Records" to "${stats.cloudRecords}",
                "Estimated Size" to "${stats.estimatedCloudStorageMB} MB"
            )
        )

        // Archives section
        StorageSection(
            title = "Archives (2-year retention)",
            items = listOf(
                "Archive Files" to "${stats.archiveCount}",
                "Size" to "${stats.archiveSizeMB} MB"
            )
        )

        // Manual sync button
        Button(
            onClick = onSyncClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = !isSyncing,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Syncing...")
            } else {
                Icon(Icons.Default.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sync Now")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Manual cleanup button
        Button(
            onClick = onCleanupClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = !isCleaningUp
        ) {
            if (isCleaningUp) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cleaning up...")
            } else {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run Manual Cleanup")
            }
        }

        // Info card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Sync & Cleanup Info",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "SYNC NOW:\n" +
                            "• Uploads unsynced visitors to cloud\n" +
                            "• Uploads local destinations to cloud\n" +
                            "• Downloads latest destinations from cloud\n\n" +
                            "AUTOMATIC SYNC:\n" +
                            "• Runs every 15 minutes for visitors\n\n" +
                            "AUTOMATIC CLEANUP:\n" +
                            "• Runs at 3:00 AM daily (Wi-Fi required)\n" +
                            "• Local (15 days) → Deleted\n" +
                            "• Cloud (60-90 days) → Excel Archive\n" +
                            "• Cloud (90+ days) → Deleted\n" +
                            "• Archives (2+ years) → Deleted",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun StorageSection(
    title: String,
    items: List<Pair<String, String>>
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            items.forEach { (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
