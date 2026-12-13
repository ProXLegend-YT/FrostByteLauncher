package com.frostbyte.launcher.core.storage.db

import androidx.room.TypeConverter
import com.frostbyte.launcher.core.common.Loader
import com.frostbyte.launcher.core.launch.EngineType
import com.frostbyte.launcher.core.launch.PerformanceProfile
import com.frostbyte.launcher.core.launch.TorchLaunchConfig
import com.google.gson.Gson

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun loaderToString(loader: Loader): String = loader.name

    @TypeConverter
    fun stringToLoader(value: String): Loader = Loader.valueOf(value)

    @TypeConverter
    fun downloadStatusToString(status: DownloadStatus): String = status.name

    @TypeConverter
    fun stringToDownloadStatus(value: String): DownloadStatus = DownloadStatus.valueOf(value)

    @TypeConverter
    fun engineTypeToString(engine: EngineType): String = engine.name

    @TypeConverter
    fun stringToEngineType(value: String): EngineType = EngineType.valueOf(value)

    @TypeConverter
    fun performanceProfileToString(profile: PerformanceProfile): String = profile.name

    @TypeConverter
    fun stringToPerformanceProfile(value: String): PerformanceProfile = PerformanceProfile.valueOf(value)

    @TypeConverter
    fun torchConfigToJson(config: TorchLaunchConfig?): String? =
        config?.let { gson.toJson(it) }

    @TypeConverter
    fun jsonToTorchConfig(json: String?): TorchLaunchConfig? =
        json?.let { gson.fromJson(it, TorchLaunchConfig::class.java) }
}
