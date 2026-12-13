package com.frostbyte.launcher.core.storage.repository

import com.frostbyte.launcher.core.common.Loader
import com.frostbyte.launcher.core.launch.EngineType
import com.frostbyte.launcher.core.launch.PerformanceProfile
import com.frostbyte.launcher.core.launch.TorchLaunchConfig

/**
 * Domain-level profile model. Kept separate from ProfileEntity (the Room
 * row) so the UI/ViewModel layer never depends on a @Entity-annotated class -
 * if the DB schema changes shape later, only ProfileRepository's mapping
 * needs to change, not every screen that displays a profile.
 */
data class Profile(
    val id: Long,
    val name: String,
    val minecraftVersion: String,
    val loader: Loader,
    val engineType: EngineType = EngineType.JAVA_VANILLA,
    val javaRuntimeVersion: Int = 17,
    val ramAllocationMb: Int = 4096,
    val jvmArguments: String = "",
    val resolutionWidth: Int? = null,
    val resolutionHeight: Int? = null,
    val gameDirectory: String,
    val lastPlayedEpochMillis: Long? = null,
    val isDefault: Boolean = false,
    val torchConfig: TorchLaunchConfig? = null,
    /** Performance profile for JVM optimization (only applies to JAVA_VANILLA engine) */
    val performanceProfile: PerformanceProfile = PerformanceProfile.Balanced
) {
    val ramAllocationGb: Float get() = ramAllocationMb / 1024f

    /** Whether this profile uses a Rust engine (Torch/Horizon). */
    val isRustEngine: Boolean
        get() = engineType != EngineType.JAVA_VANILLA

    /** Display string for the engine in UI. */
    val engineDisplayName: String = engineType.displayName
}

/** Fields needed to create or edit a profile - deliberately excludes id/isDefault/lastPlayed. */
data class ProfileDraft(
    val name: String,
    val minecraftVersion: String,
    val loader: Loader = Loader.VANILLA,
    val engineType: EngineType = EngineType.JAVA_VANILLA,
    val javaRuntimeVersion: Int = 17,
    val ramAllocationMb: Int = 4096,
    val jvmArguments: String = "",
    val resolutionWidth: Int? = null,
    val resolutionHeight: Int? = null,
    val gameDirectory: String,
    val torchConfig: TorchLaunchConfig? = null,
    /** Performance profile for JVM optimization (only applies to JAVA_VANILLA engine) */
    val performanceProfile: PerformanceProfile = PerformanceProfile.Balanced
)
