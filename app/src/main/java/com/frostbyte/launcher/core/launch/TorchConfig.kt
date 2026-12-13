package com.frostbyte.launcher.core.launch

import com.frostbyte.launcher.core.common.FrostByteResult

/**
 * Torch-specific launch configuration.
 * Torch is a native binary - no JVM args, no classpath, no natives.
 */
data class TorchLaunchConfig(
    val serverAddress: String = "localhost:25565",
    val renderDistance: Int = 16,
    val fov: Int = 70,
    val vsync: Boolean = false,
    val maxFps: Int = 0, // 0 = unlimited
    val touchControls: Boolean = true,
    val fullscreen: Boolean = true,
    val f3Debug: Boolean = false,
)

/**
 * Torch binary metadata for version management.
 */
data class TorchBuild(
    val version: String,
    val abi: String, // "arm64-v8a", "armeabi-v7a"
    val downloadUrl: String,
    val sha256: String,
    val sizeBytes: Long
)

/**
 * Manages Torch binary: download, verify, install, launch.
 */
class TorchRuntimeManager(
    private val runtimesDir: java.io.File
) {
    private val torchDir = runtimesDir.resolve("torch").apply { mkdirs() }
    private val binaryFile = torchDir.resolve("torch")

    companion object {
        // Torch releases from GitHub - ARM64 Android binary
        // Updated periodically to latest release
        const val GITHUB_REPO = "torch-client/torch-client"
        const val RELEASE_API_URL = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"
        const val DOWNLOAD_PATTERN = "torch-client-android-arm64.apk" // Contains libtorch_client.so

        // Fallback: direct binary if available (future)
        const val BINARY_DOWNLOAD_URL = "https://github.com/$GITHUB_REPO/releases/latest/download/torch-client-android-arm64"
    }

    /** Returns the installed Torch binary, or null if not installed. */
    fun installedBinary(): java.io.File? =
        if (binaryFile.exists() && binaryFile.canExecute()) binaryFile else null

    /** Checks if Torch is installed and verified. */
    fun isInstalled(): Boolean = installedBinary() != null

    /** Verifies the binary runs (basic sanity check). */
    fun verifyBinary(): FrostByteResult<Unit> {
        val binary = installedBinary() ?: return FrostByteResult.Failure("Torch not installed")
        return try {
            val process = java.lang.ProcessBuilder(binary.absolutePath, "--version")
                .redirectErrorStream(true)
                .start()
            val exited = process.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)
            if (!exited) {
                process.destroyForcibly()
                FrostByteResult.Failure("Torch binary timed out")
            } else if (process.exitValue() == 0) {
                FrostByteResult.Success(Unit)
            } else {
                FrostByteResult.Failure("Torch binary exited with code ${process.exitValue()}")
            }
        } catch (e: Exception) {
            FrostByteResult.Failure("Failed to execute Torch: ${e.message ?: e::class.simpleName}")
        }
    }

    /** Downloads and installs Torch from GitHub releases. */
    suspend fun install(
        progressListener: ((downloaded: Long, total: Long) -> Unit)? = null
    ): FrostByteResult<TorchBuild> = try {
        // TODO: Implement actual download from GitHub releases
        // For now, return a placeholder - user must manually place binary
        FrostByteResult.Failure(
            "Auto-download not yet implemented. Place Torch binary at ${binaryFile.absolutePath}"
        )
    } catch (e: Exception) {
        FrostByteResult.Failure("Install failed: ${e.message ?: e::class.simpleName}")
    }

    /** Marks binary executable (required after extraction). */
    fun markExecutable(): Boolean = binaryFile.setExecutable(true, false)

    /** Returns the torch directory for additional files (assets, config). */
    fun torchDirectory(): java.io.File = torchDir
}