package com.example.visitormanagement.presentation.visitordetail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.visitormanagement.domain.model.Visitor
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitorDetailScreen(
    visitorId: Long,
    viewModel: VisitorDetailViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val visitor by viewModel.visitor.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    LaunchedEffect(visitorId) {
        viewModel.loadVisitor(visitorId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Visitor Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            error != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            visitor != null -> {
                VisitorDetailContent(
                    visitor = visitor!!,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }
        }
    }
}

@Composable
fun VisitorDetailContent(
    visitor: Visitor,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Visitor Photo
        if (visitor.photoPath != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                AsyncImage(
                    model = visitor.photoPath,
                    contentDescription = "Visitor Photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Visitor Name Section
        Text(
            text = "Visitor Information",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Divider()
        Spacer(modifier = Modifier.height(16.dp))

        // Visitor Name
        DetailRow(label = "Name", value = visitor.visitorName)

        // Phone Number
        if (visitor.phoneNumber != null) {
            DetailRow(label = "Phone", value = visitor.phoneNumber)
        }

        // ID Information
        if (visitor.idType != null && visitor.idNumber != null) {
            DetailRow(label = "ID Type", value = visitor.idType.displayName)
            DetailRow(label = "ID Number", value = visitor.idNumber)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Visit Details Section
        Text(
            text = "Visit Details",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Divider()
        Spacer(modifier = Modifier.height(16.dp))

        // Destination
        DetailRow(
            label = "Destination Type",
            value = visitor.destination.type.displayName
        )
        DetailRow(label = "Destination", value = visitor.destination.name)
        if (visitor.destination.details != null) {
            DetailRow(label = "Details", value = visitor.destination.details)
        }

        // Purpose
        if (visitor.purpose != null) {
            DetailRow(label = "Purpose", value = visitor.purpose)
        }

        // Expected Duration
        if (visitor.expectedDuration != null) {
            DetailRow(label = "Expected Duration", value = visitor.expectedDuration)
        }

        // Escort Required
        DetailRow(
            label = "Escort Required",
            value = if (visitor.escortRequired) "Yes" else "No"
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Time Information Section
        Text(
            text = "Time Information",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Divider()
        Spacer(modifier = Modifier.height(16.dp))

        // Check-in Time
        DetailRow(
            label = "Check-in Date",
            value = formatDate(visitor.checkInTime)
        )
        DetailRow(
            label = "Check-in Time",
            value = formatTime(visitor.checkInTime)
        )

        // Check-out Time
        if (visitor.checkOutTime != null) {
            DetailRow(
                label = "Check-out Date",
                value = formatDate(visitor.checkOutTime)
            )
            DetailRow(
                label = "Check-out Time",
                value = formatTime(visitor.checkOutTime)
            )

            // Calculate duration
            val durationMinutes = (visitor.checkOutTime - visitor.checkInTime) / (1000 * 60)
            val hours = durationMinutes / 60
            val minutes = durationMinutes % 60
            DetailRow(
                label = "Visit Duration",
                value = "${hours}h ${minutes}m"
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Text(
                    text = "Still on premises",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }

        // Exit Photo
        if (visitor.exitPhotoPath != null) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Exit Photo",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                AsyncImage(
                    model = visitor.exitPhotoPath,
                    contentDescription = "Exit Photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(140.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatDate(timestamp: Long): String {
    val formatter = SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

private fun formatTime(timestamp: Long): String {
    val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
    return formatter.format(Date(timestamp))
}
