package com.example.visitormanagement.presentation.visitor

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.visitormanagement.domain.model.*
import com.example.visitormanagement.presentation.camera.CameraSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewVisitorScreen(
    viewModel: NewVisitorViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val destinations by viewModel.destinations.collectAsState()

    LaunchedEffect(uiState.success) {
        if (uiState.success) {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("New Visitor Entry") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Destination Type Dropdown
            Text("Destination Type *", style = MaterialTheme.typography.titleMedium)
            DestinationTypeDropdown(
                selected = uiState.selectedDestinationType,
                onSelect = { viewModel.onDestinationTypeSelected(it) }
            )

            // Destination Dropdown (shows after type selected)
            if (uiState.selectedDestinationType != null) {
                Text("Select Destination *", style = MaterialTheme.typography.titleMedium)
                DestinationDropdown(
                    destinations = destinations,
                    selected = uiState.selectedDestination,
                    onSelect = { viewModel.onDestinationSelected(it) }
                )
            }

            // Call Owner Button (shows after destination selected)
            uiState.selectedDestination?.let { destination ->
                destination.ownerPhone?.let { phone ->
                    CallOwnerButton(
                        ownerPhone = phone,
                        destinationName = destination.name
                    )
                }
            }

            Divider()

            // Visitor Details
            Text("Visitor Details", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = uiState.visitorName,
                onValueChange = { viewModel.onVisitorNameChanged(it) },
                label = { Text("Visitor Name *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = uiState.phoneNumber,
                onValueChange = { viewModel.onPhoneNumberChanged(it) },
                label = { Text("Phone Number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // ID Type Dropdown
            IdTypeDropdown(
                selected = uiState.idType,
                onSelect = { viewModel.onIdTypeSelected(it) }
            )

            OutlinedTextField(
                value = uiState.idNumber,
                onValueChange = { viewModel.onIdNumberChanged(it) },
                label = { Text("ID Number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = uiState.purpose,
                onValueChange = { viewModel.onPurposeChanged(it) },
                label = { Text("Purpose of Visit") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            OutlinedTextField(
                value = uiState.expectedDuration,
                onValueChange = { viewModel.onExpectedDurationChanged(it) },
                label = { Text("Expected Duration (e.g., 2 hours)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Escort Required", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = uiState.escortRequired,
                    onCheckedChange = { viewModel.onEscortRequiredChanged(it) }
                )
            }

            // Photo Section
            CameraSection(
                photoPath = uiState.photoPath,
                onPhotoTaken = { viewModel.onPhotoTaken(it) }
            )

            Divider()

            // Error Message
            if (uiState.error != null) {
                Text(
                    text = uiState.error!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Save Button
            Button(
                onClick = { viewModel.saveVisitor() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !uiState.isLoading
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Submit", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DestinationTypeDropdown(
    selected: DestinationType?,
    onSelect: (DestinationType) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected?.displayName ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Select Type") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DestinationType.values().forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.displayName) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DestinationDropdown(
    destinations: List<Destination>,
    selected: Destination?,
    onSelect: (Destination) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected?.name ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Select Destination") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            destinations.forEach { destination ->
                DropdownMenuItem(
                    text = { Text(destination.name) },
                    onClick = {
                        onSelect(destination)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdTypeDropdown(
    selected: IdType?,
    onSelect: (IdType) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected?.displayName ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("ID Type") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            IdType.values().forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.displayName) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun CallOwnerButton(
    ownerPhone: String,
    destinationName: String
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Call $destinationName Owner",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = ownerPhone,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            FilledTonalButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_CALL).apply {
                        data = Uri.parse("tel:$ownerPhone")
                    }
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Call",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Call")
            }
        }
    }
}
