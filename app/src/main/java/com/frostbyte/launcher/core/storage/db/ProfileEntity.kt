package com.frostbyte.launcher.core.storage.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.frostbyte.launcher.core.common.Loader
import com.frostbyte.launcher.core.launch.EngineType
import com.frostbyte.launcher.core.launch.PerformanceProfile
import com.frostbyte.launcher.core.launch.TorchLaunchConfig
import com.frostbyte.launcher.core.storage.db.Converters

/**
 * Profile entity per Section 7 of the PRD. Mods/shaders/resource-packs are
 * deliberately NOT inline fields here - they belong to their own tables
 * (added in Phase 7) linked by profileId, since a profile can reference many
 * of each and that's a one-to-many relationship, not a scalar column.
 *
 * jvmArguments is stored as a single string (space-separated), matching how
 * they'll actually be passed to the Java process in Phase 4, rather than a
 * List<String> that would need its own TypeConverter for no real benefit.
 */
@Entity(tableName = "profiles")
@TypeConverters(Converters::class)
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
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
)
