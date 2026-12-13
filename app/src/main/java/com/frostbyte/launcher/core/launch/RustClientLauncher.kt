package com.frostbyte.launcher.core.launch

import com.frostbyte.launcher.core.download.FileDownloader
import com.frostbyte.launcher.core.filesystem.FileManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.net.URL

/**
 * Represents a Rust-based Minecraft client that can be downloaded and launched.
 * Currently supports PommeMC Client (high-performance Rust + Vulkan client).
 */
data class RustClient(
    val id: String,
    val name: String,
    val description: String,
    val githubRepo: String, // e.g., "PommeMC/Client"
    val supportedVersions: List<String>, // Minecraft versions supported
    val downloadUrlPattern: String, // URL pattern with {version} and {arch} placeholders
    val executableName: String, // Name of the binary to execute
    val requiredArchitectures: List<String> = listOf("arm64", "x86_64"), // Android ABIs
    val minApiLevel: Int = 24, // Android 7.0+
    val supportsOffline: Boolean = true,
    val supportsOnline: Boolean = true,
    val websiteUrl: String? = null
) {
    /** Get the download URL for a specific version and architecture */
    fun getDownloadUrl(version: String, arch: String): String {
        return downloadUrlPattern
            .replace("{version}", version)
            .replace("{arch}", arch)
    }

    /** Check if this client supports the given architecture */
    fun supportsArch(arch: String): Boolean = requiredArchitectures.contains(arch)

    /** Check if this client supports the given Minecraft version */
    fun supportsMcVersion(mcVersion: String): Boolean = supportedVersions.contains(mcVersion)
}

/**
 * Predefined Rust Minecraft clients available in FrostByte.
 */
object RustClientCatalog {

    /** PommeMC Client - High-performance Rust + Vulkan Minecraft client */
    val POMMEMC_CLIENT = RustClient(
        id = "pommemc",
        name = "PommeMC Client",
        description = "High-performance Minecraft: Rust Edition client written from scratch in Rust and Vulkan. Joins vanilla servers 1.20-1.21+.",
        githubRepo = "PommeMC/Client",
        supportedVersions = listOf("1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4", "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4"),
        downloadUrlPattern = "https://github.com/PommeMC/Client/releases/download/{version}/pommemc-{arch}-android.tar.gz",
        executableName = "pommemc",
        requiredArchitectures = listOf("arm64", "x86_64"),
        minApiLevel = 26, // Android 8.0+ for Vulkan
        supportsOffline = true,
        supportsOnline = true,
        websiteUrl = "https://github.com/PommeMC/Client"
    )

    /** Stevenarella - Multi-protocol Minecraft-compatible client in Rust */
    val STEVENELLA = RustClient(
        id = "stevenarella",
        name = "Stevenarella",
        description = "Multi-protocol Minecraft-compatible client written in Rust. Supports multiple versions.",
        githubRepo = "iceiix/stevenarella",
        supportedVersions = listOf("1.19", "1.19.2", "1.19.3", "1.19.4", "1.20", "1.20.1", "1.20.2"),
        downloadUrlPattern = "https://github.com/iceiix/stevenarella/releases/download/{version}/stevenarella-{arch}-android.tar.gz",
        executableName = "stevenarella",
        requiredArchitectures = listOf("arm64", "x86_64"),
        minApiLevel = 24,
        supportsOffline = true,
        supportsOnline = true,
        websiteUrl = "https://github.com/iceiix/stevenarella"
    )

    /** Leafish - Minecraft-like multi-version client in Rust */
    val LEAFISH = RustClient(
        id = "leafish",
        name = "Leafish",
        description = "A Minecraft-like multi-version client implemented in Rust.",
        githubRepo = "Lea-fish/Leafish",
        supportedVersions = listOf("1.18", "1.19", "1.20"),
        downloadUrlPattern = "https://github.com/Lea-fish/Leafish/releases/download/{version}/leafish-{arch}-android.tar.gz",
        executableName = "leafish",
        requiredArchitectures = listOf("arm64", "x86_64"),
        minApiLevel = 24,
        supportsOffline = true,
        supportsOnline = false, // May not support online auth fully
        websiteUrl = "https://github.com/Lea-fish/Leafish"
    )

    val ALL_CLIENTS = listOf(POMMEMC_CLIENT, STEVENELLA, LEAFISH)

    fun findById(id: String): RustClient? = ALL_CLIENTS.firstOrNull { it.id == id }
}

/**
 * Result of a Rust client launch operation.
 */
sealed class RustLaunchResult {
    data class Running(val process: Process) : RustLaunchResult()
    data class Failed(val reason: String) : RustLaunchResult()
    data class NotInstalled(val client: RustClient) : RustLaunchResult()
    data class UnsupportedArchitecture(val client: RustClient, val deviceArch: String) : RustLaunchResult()
    data class UnsupportedVersion(val client: RustClient, val mcVersion: String) : RustLaunchResult()
}

/**
 * Manages downloading, installing, and launching Rust-based Minecraft clients.
 * These are native binaries that run directly on Android (no JVM needed).
 */
class RustClientLauncher(
    private val fileManager: FileManager,
    private val fileDownloader: FileDownloader
) {

    private val rustClientsDir: File = fileManager.javaRuntimesDir().resolveSibling("rust-clients").toFile()

    init {
        rustClientsDir.mkdirs()
    }

    /**
     * Get the installation directory for a specific Rust client.
     */
    fun getClientInstallDir(client: RustClient): File {
        return File(rustClientsDir, client.id).apply { mkdirs() }
    }

    /**
     * Get the executable path for an installed client.
     */
    fun getClientExecutable(client: RustClient): File? {
        val installDir = getClientInstallDir(client)
        val executable = File(installDir, client.executableName)
        return if (executable.exists() && executable.canExecute()) executable else null
    }

    /**
     * Check if a Rust client is installed and executable.
     */
    fun isClientInstalled(client: RustClient): Boolean {
        return getClientExecutable(client) != null
    }

    /**
     * Get the device architecture (arm64 or x86_64).
     */
    fun getDeviceArchitecture(): String {
        return when (System.getProperty("os.arch").lowercase()) {
            "aarch64", "arm64" -> "arm64"
            "x86_64", "amd64" -> "x86_64"
            else -> "arm64" // Default to arm64 for Android
        }
    }

    /**
     * Download and install a Rust client for the current device architecture.
     */
    fun installClient(
        client: RustClient,
        version: String = "latest",
        onProgress: ((Float) -> Unit)? = null
    ): Flow<RustLaunchResult> = flow {
        val arch = getDeviceArchitecture()

        if (!client.supportsArch(arch)) {
            emit(RustLaunchResult.UnsupportedArchitecture(client, arch))
            return@flow
        }

        // Check Android API level
        if (android.os.Build.VERSION.SDK_INT < client.minApiLevel) {
            emit(RustLaunchResult.Failed("Android API level ${android.os.Build.VERSION.SDK_INT} is below minimum required ${client.minApiLevel}"))
            return@flow
        }

        val installDir = getClientInstallDir(client)
        val downloadUrl = client.getDownloadUrl(version, arch)
        val archiveFile = File(installDir, "${client.id}-${version}-${arch}.tar.gz")

        emit(RustLaunchResult.Failed("Downloading $downloadUrl...".also { /* progress */ }))

        // Download the archive
        val downloadResult = fileDownloader.download(downloadUrl, archiveFile, onProgress)
        if (!downloadResult) {
            emit(RustLaunchResult.Failed("Failed to download $client.name from $downloadUrl"))
            return@flow
        }

        // Extract the archive
        emit(RustLaunchResult.Failed("Extracting...".also { /* progress */ }))
        val extracted = extractArchive(archiveFile, installDir)
        if (!extracted) {
            emit(RustLaunchResult.Failed("Failed to extract $client.name archive"))
            return@flow
        }

        // Make executable
        val executable = File(installDir, client.executableName)
        if (executable.exists()) {
            executable.setExecutable(true, false)
        }

        // Clean up archive
        archiveFile.delete()

        // Verify installation
        if (isClientInstalled(client)) {
            emit(RustLaunchResult.Failed("Installation successful!"))
        } else {
            emit(RustLaunchResult.Failed("Installation completed but executable not found"))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Launch a Rust client with the given parameters.
     */
    fun launchClient(
        client: RustClient,
        username: String,
        uuid: String,
        accessToken: String,
        serverAddress: String? = null,
        serverPort: Int = 25565,
        gameDirectory: File? = null,
        extraArgs: List<String> = emptyList()
    ): RustLaunchResult {
        val executable = getClientExecutable(client)
            ?: return RustLaunchResult.NotInstalled(client)

        val command = mutableListOf(executable.absolutePath)

        // Common arguments for Rust Minecraft clients
        command += "--username"
        command += username
        command += "--uuid"
        command += uuid
        command += "--access-token"
        command += accessToken

        if (serverAddress != null) {
            command += "--server"
            command += serverAddress
            command += "--port"
            command += serverPort.toString()
        }

        gameDirectory?.let { dir ->
            command += "--game-dir"
            command += dir.absolutePath
        } else {
            command += "--game-dir"
            command += fileManager.minecraftDir().absolutePath
        }

        // Client-specific arguments
        command += extraArgs

        return try {
            val process = ProcessBuilder(command)
                .directory(gameDirectory ?: fileManager.minecraftDir())
                .redirectErrorStream(true)
                .start()
            RustLaunchResult.Running(process)
        } catch (e: Exception) {
            RustLaunchResult.Failed("Failed to start $client.name: ${e.message}")
        }
    }

    /**
     * Extract a tar.gz archive to the target directory.
     */
    private fun extractArchive(archive: File, targetDir: File): Boolean {
        return try {
            // Use tar command if available (Termux), otherwise fallback to Java
            val tarCommand = listOf("tar", "-xzf", archive.absolutePath, "-C", targetDir.absolutePath)
            val process = ProcessBuilder(tarCommand).start()
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (e: Exception) {
            // Fallback to Java extraction
            extractWithJava(archive, targetDir)
        }
    }

    /**
     * Extract tar.gz using pure Java (fallback).
     */
    private fun extractWithJava(archive: File, targetDir: File): Boolean {
        // Simplified - in production, use Apache Commons Compress or similar
        // For now, return false to indicate fallback not implemented
        false
    }

    /**
     * Get all available Rust clients.
     */
    fun getAvailableClients(): List<RustClient> = RustClientCatalog.ALL_CLIENTS

    /**
     * Get installed Rust clients.
     */
    fun getInstalledClients(): List<RustClient> = RustClientCatalog.ALL_CLIENTS.filter { isClientInstalled(it) }

    /**
     * Uninstall a Rust client.
     */
    fun uninstallClient(client: RustClient): Boolean {
        val installDir = getClientInstallDir(client)
        return if (installDir.exists()) {
            installDir.deleteRecursively()
        } else {
            true
        }
    }
}