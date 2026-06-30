package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class AppRepository(context: Context) {

    private val db = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "xray_fragment_tuner.db"
    ).fallbackToDestructiveMigration().build()

    private val profileDao = db.configProfileDao()
    private val settingsDao = db.testSettingsDao()
    private val historyDao = db.benchmarkHistoryDao()

    val allProfiles: Flow<List<ConfigProfile>> = profileDao.getAllProfiles()
    val testSettings: Flow<TestSettings?> = settingsDao.getSettingsFlow()
    val benchmarkHistory: Flow<List<BenchmarkHistory>> = historyDao.getHistoryFlow()

    // Run once on launch to ensure default configs/settings are set
    suspend fun initializeDefaultsIfEmpty() = withContext(Dispatchers.IO) {
        // Initialize default profiles
        val profiles = allProfiles.firstOrNull() ?: emptyList()
        if (profiles.isEmpty()) {
            profileDao.insertProfile(
                ConfigProfile(
                    name = "VLESS + WS Default",
                    type = "WS",
                    jsonContent = DefaultConfigs.DEFAULT_WS_JSON,
                    isDefault = true
                )
            )
            profileDao.insertProfile(
                ConfigProfile(
                    name = "VLESS + XHTTP Default",
                    type = "XHTTP",
                    jsonContent = DefaultConfigs.DEFAULT_XHTTP_JSON,
                    isDefault = true
                )
            )
        }

        // Initialize default test settings
        val settings = settingsDao.getSettings()
        if (settings == null) {
            settingsDao.saveSettings(TestSettings())
        }
    }

    suspend fun getProfileByType(type: String): ConfigProfile? = withContext(Dispatchers.IO) {
        profileDao.getProfileByType(type)
    }

    suspend fun updateProfileJson(id: Int, json: String) = withContext(Dispatchers.IO) {
        profileDao.updateProfileJson(id, json)
    }

    suspend fun saveProfile(profile: ConfigProfile) = withContext(Dispatchers.IO) {
        profileDao.insertProfile(profile)
    }

    suspend fun getTestSettings(): TestSettings = withContext(Dispatchers.IO) {
        settingsDao.getSettings() ?: TestSettings()
    }

    suspend fun saveTestSettings(settings: TestSettings) = withContext(Dispatchers.IO) {
        settingsDao.saveSettings(settings)
    }

    suspend fun addBenchmarkHistory(result: BenchmarkHistory) = withContext(Dispatchers.IO) {
        historyDao.insertBenchmark(result)
    }

    fun getTopTenForType(type: String): Flow<List<BenchmarkHistory>> {
        return historyDao.getTopTenForType(type)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        historyDao.clearHistory()
    }
}
