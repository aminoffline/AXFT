package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// 1. Config Profile Entity
@Entity(tableName = "config_profiles")
data class ConfigProfile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "WS" or "XHTTP"
    val jsonContent: String,
    val isDefault: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

// 2. Interactive Test Settings Entity
@Entity(tableName = "test_settings")
data class TestSettings(
    @PrimaryKey val id: Int = 1, // Single-row settings
    val instances: Int = 13,
    val timeoutSec: Int = 3,
    val proxyPort: Int = 10808,
    val pingRequests: Int = 2,
    val maxPingForSpeed: Int = 500,
    val runSpeedTest: Boolean = true,
    val pingUrl: String = "https://cp.cloudflare.com",
    val speedTestUrl: String = "https://speedtest.tele2.net/10MB.zip",
    // Options stored as Comma-Separated Values (CSV)
    val packetsOptionsCsv: String = "tlshello,1-1,1-2,1-3,1-5",
    val lengthOptionsCsv: String = "1-1,1-2,1-3,2-5,1-5,1-10,3-5,5-10,3-10,10-15,10-30,10-20,20-50,50-100,100-150,4-8,4-32,10-19,64-128,16-72,3-15,12-24,24-48",
    val intervalOptionsCsv: String = "1-1,1-2,3-5,1-5,5-10,10-15,10-20,20-30,20-50,40-50,50-100,5-8,2-8,15-20,4-8,4-32,10-19,64-128,16-72,3-15,12-24,24-48",
    // Node credentials and details to keep templates clean and shareable
    val nodeAddress: String = "your.clean-ip.here",
    val nodePort: Int = 443,
    val nodeUuid: String = "00000000-0000-0000-0000-000000000000",
    val nodeSni: String = "your-sni.com",
    val nodeHost: String = "your-host.com",
    val nodePath: String = "/ws",
    val scannerIpsCsv: String = "104.16.132.229,104.16.0.1,104.17.2.1,172.67.1.1,162.159.200.1,104.18.25.10,104.22.4.5,172.64.100.10,104.20.10.10,104.24.4.2"
)

// 3. Saved Benchmark Run Items (History and Individual Iteration Logs)
@Entity(tableName = "benchmark_history")
data class BenchmarkHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val profileName: String,
    val profileType: String,
    val packets: String,
    val length: String,
    val interval: String,
    val avgPingMs: Double,
    val speedMbps: Double,
    val success: Boolean,
    val skipReason: String? = null,
    val ipAddress: String = ""
)

// --- DAOs ---

@Dao
interface ConfigProfileDao {
    @Query("SELECT * FROM config_profiles ORDER BY id ASC")
    fun getAllProfiles(): Flow<List<ConfigProfile>>

    @Query("SELECT * FROM config_profiles WHERE type = :type LIMIT 1")
    suspend fun getProfileByType(type: String): ConfigProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ConfigProfile)

    @Query("UPDATE config_profiles SET jsonContent = :json WHERE id = :id")
    suspend fun updateProfileJson(id: Int, json: String)
}

@Dao
interface TestSettingsDao {
    @Query("SELECT * FROM test_settings WHERE id = 1 LIMIT 1")
    fun getSettingsFlow(): Flow<TestSettings?>

    @Query("SELECT * FROM test_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): TestSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: TestSettings)
}

@Dao
interface BenchmarkHistoryDao {
    @Query("SELECT * FROM benchmark_history ORDER BY id DESC")
    fun getHistoryFlow(): Flow<List<BenchmarkHistory>>

    @Query("SELECT * FROM benchmark_history WHERE profileType = :type ORDER BY speedMbps DESC, avgPingMs ASC LIMIT 10")
    fun getTopTenForType(type: String): Flow<List<BenchmarkHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBenchmark(result: BenchmarkHistory)

    @Query("DELETE FROM benchmark_history")
    suspend fun clearHistory()
}

// --- App Database ---

@Database(
    entities = [ConfigProfile::class, TestSettings::class, BenchmarkHistory::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun configProfileDao(): ConfigProfileDao
    abstract fun testSettingsDao(): TestSettingsDao
    abstract fun benchmarkHistoryDao(): BenchmarkHistoryDao
}
