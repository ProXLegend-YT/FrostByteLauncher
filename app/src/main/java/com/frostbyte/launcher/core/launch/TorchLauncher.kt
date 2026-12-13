package com.frostbyte.launcher.core.launch

import com.frostbyte.launcher.core.auth.MinecraftSession
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Launches Torch (Rust Minecraft client) as a native process.
 * Torch CLI arguments:
 *   --server <address>        Server to connect to
 *   --username <name>         Minecraft username
 *   --uuid <uuid>             Minecraft UUID (no dashes)
 *   --token <accessToken>     Minecraft access token
 *   --render-distance <n>     Chunk render distance
 *   --fov <n>                 Field of view
 *   --fps-limit <n>           Max FPS (0 = unlimited)
 *   --no-vsync                Disable VSync
 *   --touch-controls          Enable touch controls (Android)
 *   --no-touch-controls       Disable touch controls
 *   --fullscreen              Fullscreen mode
 *   --windowed                Windowed mode
 *   --f3-debug                Show F3 debug overlay
 */
class TorchLauncher(
    private val torchBinary: java.io.File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    sealed class TorchLaunchStage {
        data object Checking : TorchLaunchStage()
        data object Starting : TorchLaunchStage()
        data class Running(val process: Process) : TorchLaunchStage()
        data class Output(val line: String) : TorchLaunchStage()
        data class Exited(val exitCode: Int) : TorchLaunchStage()
        data class Failed(val reason: String) : TorchLaunchStage()
    }

    /**
     * Launches Torch and emits real lifecycle stages.
     * Requires a valid MinecraftSession (Microsoft auth completed).
     */
    fun launch(
        config: TorchLaunchConfig,
        session: MinecraftSession
    ): Flow<TorchLaunchStage> = flow {
        emit(TorchLaunchStage.Checking)

        // Verify binary exists and is executable
        if (!torchBinary.exists()) {
            emit(TorchLaunchStage.Failed("Torch binary not found at ${torchBinary.absolutePath}"))
            return@flow
        }
        if (!torchBinary.canExecute()) {
            emit(TorchLaunchStage.Failed("Torch binary is not executable"))
            return@flow
        }

        emit(TorchLaunchStage.Starting)

        // Build Torch command line
        val command = buildCommand(config, session)

        val process = try {
            java.lang.ProcessBuilder(*command.toTypedArray())
                .redirectErrorStream(true)
                .start()
        } catch (e: Exception) {
            emit(TorchLaunchStage.Failed("Failed to start Torch: ${e.message ?: e::class.simpleName}"))
            return@flow
        }

        emit(TorchLaunchStage.Running(process))

        // Stream process output
        BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                emit(TorchLaunchStage.Output(line!!))
            }
        }

        val exitCode = process.waitFor()
        emit(TorchLaunchStage.Exited(exitCode))
    }.flowOn(ioDispatcher)

    private fun buildCommand(config: TorchLaunchConfig, session: MinecraftSession): List<String> {
        val cmd = mutableListOf<String>()
        cmd += torchBinary.absolutePath

        // Server connection
        cmd += "--server"
        cmd += config.serverAddress

        // Authentication (Microsoft account)
        cmd += "--username"
        cmd += session.minecraftUsername
        cmd += "--uuid"
        cmd += session.minecraftUuid.replace("-", "") // Torch expects no dashes
        cmd += "--token"
        cmd += session.minecraftAccessToken

        // Video settings
        cmd += "--render-distance"
        cmd += config.renderDistance.toString()
        cmd += "--fov"
        cmd += config.fov.toString()

        if (config.maxFps > 0) {
            cmd += "--fps-limit"
            cmd += config.maxFps.toString()
        }

        if (!config.vsync) {
            cmd += "--no-vsync"
        }

        // Display mode
        if (config.fullscreen) {
            cmd += "--fullscreen"
        } else {
            cmd += "--windowed"
        }

        // Touch controls (Android)
        if (config.touchControls) {
            cmd += "--touch-controls"
        } else {
            cmd += "--no-touch-controls"
        }

        // Debug
        if (config.f3Debug) {
            cmd += "--f3-debug"
        }

        return cmd
    }

    fun kill(process: Process) {
        if (process.isAlive) {
            process.destroy()
        }
    }
}