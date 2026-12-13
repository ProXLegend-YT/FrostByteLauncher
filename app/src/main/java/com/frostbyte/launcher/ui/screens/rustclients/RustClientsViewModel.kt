package com.frostbyte.launcher.ui.screens.rustclients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frostbyte.launcher.core.launch.RustClient
import com.frostbyte.launcher.core.launch.RustClientLauncher
import com.frostbyte.launcher.core.launch.RustLaunchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted

/**
 * UI state for the Rust Clients screen.
 */
sealed interface RustClientsUiState {
    data class Content(
        val clients: List<RustClientItem>,
        val isLoading: Boolean = false
    ) : RustClientsUiState

    data class Error(val message: String) : RustClientsUiState
}

data class RustClientItem(
    val client: RustClient,
    val isInstalled: Boolean,
    val isInstalling: Boolean = false,
    val installProgress: Float = 0f
)

/**
 * ViewModel for the Rust Clients screen.
 */
class RustClientsViewModel(
    private val rustClientLauncher: RustClientLauncher
) : ViewModel() {

    private val _uiState = MutableStateFlow<RustClientsUiState>(
        RustClientsUiState.Content(emptyList(), true)
    )

    val uiState: StateFlow<RustClientsUiState> = _uiState

    init {
        loadClients()
    }

    private fun loadClients() {
        viewModelScope.launch {
            val clients = rustClientLauncher.getAvailableClients()
            val installedClients = rustClientLauncher.getInstalledClients().toSet()

            _uiState.value = RustClientsUiState.Content(
                clients = clients.map { client ->
                    RustClientItem(
                        client = client,
                        isInstalled = client in installedClients
                    )
                },
                isLoading = false
            )
        }
    }

    fun installClient(client: RustClient) {
        viewModelScope.launch {
            // Update UI to show installing
            _uiState.update { state ->
                if (state is RustClientsUiState.Content) {
                    state.copy(clients = state.clients.map { item ->
                        if (item.client.id == client.id) {
                            item.copy(isInstalling = true, installProgress = 0f)
                        } else item
                    })
                } else state
            }

            rustClientLauncher.installClient(client) { progress ->
                _uiState.update { state ->
                    if (state is RustClientsUiState.Content) {
                        state.copy(clients = state.clients.map { item ->
                            if (item.client.id == client.id) {
                                item.copy(installProgress = progress)
                            } else item
                        })
                    } else state
                }
            }.collect { result ->
                when (result) {
                    is RustLaunchResult.Failed -> {
                        _uiState.update { state ->
                            if (state is RustClientsUiState.Content) {
                                state.copy(clients = state.clients.map { item ->
                                    if (item.client.id == client.id) {
                                        item.copy(isInstalling = false, installProgress = 0f)
                                    } else item
                                })
                            } else state
                        }
                    }
                    else -> {
                        // Success or other result - reload clients
                        loadClients()
                    }
                }
            }
        }
    }

    fun uninstallClient(client: RustClient) {
        viewModelScope.launch {
            val success = rustClientLauncher.uninstallClient(client)
            if (success) {
                loadClients()
            }
        }
    }

    fun launchClient(
        client: RustClient,
        username: String,
        uuid: String,
        accessToken: String,
        serverAddress: String? = null,
        serverPort: Int = 25565
    ): RustLaunchResult {
        return rustClientLauncher.launchClient(
            client = client,
            username = username,
            uuid = uuid,
            accessToken = accessToken,
            serverAddress = serverAddress,
            serverPort = serverPort
        )
    }
}