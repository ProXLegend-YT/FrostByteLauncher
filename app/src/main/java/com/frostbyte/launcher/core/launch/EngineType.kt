package com.frostbyte.launcher.core.launch

/**
 * The game engine powering a profile. Determines how the launcher starts Minecraft.
 *
 * - JAVA_VANILLA: Classic JVM-based launcher (current pipeline - needs JRE + LWJGL fix)
 * - TORCH_RUST: Native Rust client (Torch) - works on Android today, no JVM needed
 * - HORIZON_RUST: Native Rust client (Horizon) - desktop only, best parity/performance
 */
enum class EngineType {
    JAVA_VANILLA,
    TORCH_RUST,
    HORIZON_RUST;

    val displayName: String
        get() = when (this) {
            JAVA_VANILLA -> "Java Edition"
            TORCH_RUST -> "Torch (Rust)"
            HORIZON_RUST -> "Horizon (Rust)"
        }

    val description: String
        get() = when (this) {
            JAVA_VANILLA -> "Classic JVM-based, full mod support (Forge/Fabric/Quilt/NeoForge)"
            TORCH_RUST -> "Native Rust, 2.2× FPS, ⅓ RAM, no JVM, servers 26.3/1.21.11"
            HORIZON_RUST -> "Native Rust, 3× FPS, best vanilla parity, desktop only"
        }

    /** Whether this engine is available on the current platform (Android). */
    fun isAvailableOnAndroid(): Boolean = when (this) {
        JAVA_VANILLA -> true // Once JRE + LWJGL are fixed
        TORCH_RUST -> true   // Native ARM64 binary exists
        HORIZON_RUST -> false // No Android build yet
    }

    /** Icon for UI display. */
    val iconName: String = when (this) {
        JAVA_VANILLA -> "coffee"
        TORCH_RUST -> "flash_on"
        HORIZON_RUST -> "rocket_launch"
    }
}