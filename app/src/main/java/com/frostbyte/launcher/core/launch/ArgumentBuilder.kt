package com.frostbyte.launcher.core.launch

import java.io.File

/**
 * Parameters needed to construct a Minecraft launch command. Deliberately a
 * plain data holder with no Android/DB dependencies, so ArgumentBuilder is
 * pure and independently unit-testable.
 */
data class LaunchConfig(
    val javaBinary: File,
    val ramAllocationMb: Int,
    val extraJvmArguments: List<String>,
    val mainClass: String,
    val classpathEntries: List<File>,
    val nativesDirectory: File,
    val gameDirectory: File,
    val assetsDirectory: File,
    val assetIndexId: String,
    val minecraftVersion: String,
    val username: String,
    val uuid: String,
    val accessToken: String,
    val userType: String = "msa", // "msa" per Section 5 - Microsoft accounts only, no offline/legacy type ever produced here
    val windowWidth: Int? = null,
    val windowHeight: Int? = null,
    /** Performance profile to use for JVM optimization */
    val performanceProfile: PerformanceProfile = PerformanceProfile.Balanced
)

/**
 * Performance profiles for JVM optimization targeting different FPS goals.
 * Each profile tunes GC, memory, and JIT compilation for Minecraft.
 */
enum class PerformanceProfile {
    /** Conservative - safe defaults, minimal optimization */
    Conservative,
    /** Balanced - good FPS with stability, recommended for most devices */
    Balanced,
    /** High Performance - aggressive optimization for maximum FPS */
    HighPerformance,
    /** Extreme - maximum FPS, may be unstable on some devices */
    Extreme,
    /** Custom - user-defined JVM arguments */
    Custom
}

/**
 * JVM argument presets for each performance profile.
 * These are optimized for Minecraft on Android (Termux/OpenJDK).
 */
object JvmArgumentPresets {

    private const val BASE_ARGS = """
        -XX:+UseZGC
        -XX:+ZGenerational
        -XX:+AlwaysPreTouch
        -XX:+ParallelRefProcEnabled
        -XX:MaxGCPauseMillis=16
        -XX:G1HeapRegionSize=16M
        -XX:+UnlockExperimentalVMOptions
        -XX:+DisableExplicitGC
        -Djava.net.preferIPv4Stack=true
        -Dfml.ignoreInvalidMinecraftCertificates=true
        -Dfml.ignorePatchDiscrepancies=true
    """.trimIndent()

    fun getArguments(profile: PerformanceProfile, ramMb: Int): List<String> {
        return when (profile) {
            PerformanceProfile.Conservative -> listOf(
                "-Xmx${ramMb}M", "-Xms${ramMb}M",
                "-XX:+UseG1GC",
                "-XX:MaxGCPauseMillis=50",
                "-XX:+ParallelRefProcEnabled",
                "-XX:+AlwaysPreTouch",
                "-Djava.net.preferIPv4Stack=true"
            )
            PerformanceProfile.Balanced -> (BASE_ARGS + """
                -Xmx${ramMb}M -Xms${ramMb}M
                -XX:MaxGCPauseMillis=16
                -XX:G1HeapRegionSize=16M
                -XX:InitiatingHeapOccupancyPercent=45
                -XX:+UseStringDeduplication
            """).trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
            PerformanceProfile.HighPerformance -> (BASE_ARGS + """
                -Xmx${ramMb}M -Xms${ramMb}M
                -XX:MaxGCPauseMillis=8
                -XX:G1HeapRegionSize=8M
                -XX:InitiatingHeapOccupancyPercent=35
                -XX:+UseStringDeduplication
                -XX:+UseTransparentHugePages
                -XX:+PerfDisableSharedMem
                -XX:CompileThreshold=1000
                -XX:+TieredCompilation
                -XX:TieredStopAtLevel=4
                -Dminecraft.maximumFps=1000
            """).trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
            PerformanceProfile.Extreme -> (BASE_ARGS + """
                -Xmx${ramMb}M -Xms${ramMb}M
                -XX:MaxGCPauseMillis=4
                -XX:G1HeapRegionSize=4M
                -XX:InitiatingHeapOccupancyPercent=30
                -XX:+UseStringDeduplication
                -XX:+UseTransparentHugePages
                -XX:+PerfDisableSharedMem
                -XX:+UseFastAccessorMethods
                -XX:+UseFastEmptyMethods
                -XX:CompileThreshold=500
                -XX:+TieredCompilation
                -XX:TieredStopAtLevel=4
                -XX:ReservedCodeCacheSize=512M
                -Dminecraft.maximumFps=2000
                -Dsun.java2d.opengl=true
                -Dorg.lwjgl.util.Debug=true
            """).trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
            PerformanceProfile.Custom -> emptyList() // User provides their own via extraJvmArguments
        }
    }
}

/**
 * Builds the full `java <args>` command line for launching Minecraft. This
 * mirrors the real argument structure Mojang's own launcher uses (JVM args,
 * then main class, then game args), so it's straightforward to diff against
 * an official launch command when debugging a real device failure.
 */
object ArgumentBuilder {

    fun buildCommand(config: LaunchConfig): List<String> {
        val command = mutableListOf(config.javaBinary.absolutePath)
        command += buildJvmArguments(config)
        command += config.mainClass
        command += buildGameArguments(config)
        return command
    }

    private fun buildJvmArguments(config: LaunchConfig): List<String> {
        val args = mutableListOf<String>()

        // Get performance-optimized JVM arguments based on profile
        val profileArgs = JvmArgumentPresets.getArguments(config.performanceProfile, config.ramAllocationMb)
        args += profileArgs

        // Always include these essential arguments
        args += "-Djava.library.path=${config.nativesDirectory.absolutePath}"
        args += "-Dminecraft.launcher.brand=FrostByte"
        args += "-Dminecraft.launcher.version=1.0"

        // Add user's custom extra arguments (these override/append to profile args)
        args += config.extraJvmArguments.filter { it.isNotBlank() }

        // Classpath must be last
        args += "-cp"
        args += config.classpathEntries.joinToString(File.pathSeparator) { it.absolutePath }
        return args
    }

    private fun buildGameArguments(config: LaunchConfig): List<String> {
        val args = mutableListOf<String>()
        args += listOf("--username", config.username)
        args += listOf("--version", config.minecraftVersion)
        args += listOf("--gameDir", config.gameDirectory.absolutePath)
        args += listOf("--assetsDir", config.assetsDirectory.absolutePath)
        args += listOf("--assetIndex", config.assetIndexId)
        args += listOf("--uuid", config.uuid)
        args += listOf("--accessToken", config.accessToken)
        args += listOf("--userType", config.userType)
        args += listOf("--versionType", "release")
        if (config.windowWidth != null && config.windowHeight != null) {
            args += listOf("--width", config.windowWidth.toString())
            args += listOf("--height", config.windowHeight.toString())
        }
        return args
    }
}
