package com.frostbyte.launcher.ui.screens.rustclients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.frostbyte.launcher.R
import com.frostbyte.launcher.core.launch.RustClient
import com.frostbyte.launcher.core.launch.RustLaunchResult
import com.frostbyte.launcher.ui.common.FrostByteViewModelFactory
import com.frostbyte.launcher.ui.components.GlassCard
import com.frostbyte.launcher.ui.navigation.FrostByteDestination
import com.frostbyte.launcher.ui.theme.FrostByteTheme
import kotlinx.coroutines.launch

@Composable
fun RustClientsScreen(
    onNavigate: (FrostByteDestination) -> Unit,
    viewModel: RustClientsViewModel = viewModel(factory = FrostByteViewModelFactory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (uiState) {
        is RustClientsUiState.Content -> RustClientsContent(
            clients = uiState.clients,
            isLoading = uiState.isLoading,
            onInstallClick = { client ->
                viewModel.installClient(client)
            },
            onUninstallClick = { client ->
                viewModel.uninstallClient(client)
            },
            onLaunchClick = { client ->
                // Navigate to launch configuration or launch directly
                launchClient(client, viewModel)
            },
            onInfoClick = { client ->
                // Show client info dialog
            }
        )
        is RustClientsUiState.Error -> ErrorContent(message = uiState.message)
    }
}

@Composable
fun RustClientsContent(
    clients: List<RustClientItem>,
    isLoading: Boolean,
    onInstallClick: (RustClient) -> Unit,
    onUninstallClick: (RustClient) -> Unit,
    onLaunchClick: (RustClient) -> Unit,
    onInfoClick: (RustClient) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Rust Minecraft Clients",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "High-performance native clients written in Rust. No JVM required!",
                fontSize = 14.sp,
                color = FrostByteTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isLoading) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(clients) { item ->
                    RustClientCard(
                        item = item,
                        onInstallClick = { onInstallClick(item.client) },
                        onUninstallClick = { onUninstallClick(item.client) },
                        onLaunchClick = { onLaunchClick(item.client) },
                        onInfoClick = { onInfoClick(item.client) }
                    )
                }
            }
        }
    }
}

@Composable
fun RustClientCard(
    item: RustClientItem,
    onInstallClick: () -> Unit,
    onUninstallClick: () -> Unit,
    onLaunchClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    val client = item.client
    val isInstalled = item.isInstalled
    val isInstalling = item.isInstalling

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row with icon and name
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Client icon/logo
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = FrostByteTheme.colorScheme.primary
                    )
                }

                spacer { size(12.dp) }

                // Client info
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = client.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = client.description,
                        fontSize = 12.sp,
                        color = FrostByteTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                    )
                }

                // Install/Launch button
                if (isInstalling) {
                    Column(
                        modifier = Modifier.size(120.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LinearProgressIndicator(progress = item.installProgress)
                        Text(
                            text = "Installing... ${(item.installProgress * 100).toInt()}%",
                            fontSize = 10.sp,
                            color = FrostByteTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (isInstalled) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onLaunchClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_play_arrow),
                                contentDescription = "Launch",
                                modifier = Modifier.size(18.dp)
                            )
                            spacer { size(4.dp) }
                            Text("Launch", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        IconButton(onClick = onUninstallClick) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_delete),
                                contentDescription = "Uninstall",
                                tint = FrostByteTheme.colorScheme.error
                            )
                        }
                        IconButton(onClick = onInfoClick) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_info),
                                contentDescription = "Info"
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onInstallClick,
                        modifier = Modifier.fillMaxWidth().width(120.dp)
                    ) {
                        Text("Install", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Supported versions
            if (client.supportedVersions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Versions: ",
                        fontSize = 11.sp,
                        color = FrostByteTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        client.supportedVersions.take(5).forEach { version ->
                            androidx.compose.material3.Chip(
                                onClick = {},
                                modifier = Modifier
                                    .height(20.dp)
                                    .fillMaxWidth(0.15f),
                                label = { Text(text = version, fontSize = 10.sp, textAlign = TextAlign.Center) },
                                colors = androidx.compose.material3.ChipDefaults.ChipColors(
                                    containerColor = FrostByteTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                        if (client.supportedVersions.size > 5) {
                            androidx.compose.material3.Chip(
                                onClick = {},
                                modifier = Modifier
                                    .height(20.dp)
                                    .fillMaxWidth(0.15f),
                                label = { Text(text = "+${client.supportedVersions.size - 5}", fontSize = 10.sp, textAlign = TextAlign.Center) },
                                colors = androidx.compose.material3.ChipDefaults.ChipColors(
                                    containerColor = FrostByteTheme.colorScheme.surfaceContainerHighest
                                )
                            )
                        }
                    }
                }
            }

            // Architecture support
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Arch: ",
                    fontSize = 11.sp,
                    color = FrostByteTheme.colorScheme.onSurfaceVariant
                )
                client.requiredArchitectures.forEach { arch ->
                    androidx.compose.material3.Chip(
                        onClick = {},
                        modifier = Modifier.height(20.dp),
                        label = { Text(text = arch.uppercase(), fontSize = 10.sp) },
                        colors = androidx.compose.material3.ChipDefaults.ChipColors(
                            containerColor = FrostByteTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorContent(message: String) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_error),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = FrostByteTheme.colorScheme.error
            )
            Text(
                text = "Error Loading Rust Clients",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message,
                fontSize = 14.sp,
                color = FrostByteTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}