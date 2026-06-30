package com.example.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.BenchmarkHistory
import com.example.data.ConfigProfile
import com.example.data.DefaultConfigs
import com.example.data.TestSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit
import kotlin.random.Random

data class ScannedIp(
    val ip: String,
    val latencyMs: Double,
    val success: Boolean
)

class TunerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)

    // Node Credentials Form Fields
    var nodeAddress by mutableStateOf("your.clean-ip.here")
    var nodePortInput by mutableStateOf("443")
    var nodePort: Int
        get() = nodePortInput.toIntOrNull() ?: 443
        set(value) { nodePortInput = value.toString() }
    var nodeUuid by mutableStateOf("00000000-0000-0000-0000-000000000000")
    var nodeSni by mutableStateOf("your-sni.com")
    var nodeHost by mutableStateOf("your-host.com")
    var nodePath by mutableStateOf("/ws")
    var scannerIpsCsv by mutableStateOf("104.16.132.229,104.16.0.1,104.17.2.1,172.67.1.1,162.159.200.1,104.18.25.10,104.22.4.5,172.64.100.10,104.20.10.10,104.24.4.2")

    // Clean IP Scanner states
    var isScanningIps by mutableStateOf(false)
    var scanProgress by mutableStateOf(0f)
    var scannedIps by mutableStateOf<List<ScannedIp>>(emptyList())
    var selectedCleanIpsCsv by mutableStateOf("")

    // Number of clean IPs to combine with fragments in benchmark
    var cleanIpsToTestCount by mutableStateOf(3)

    // Reactive database flows
    val configProfiles: StateFlow<List<ConfigProfile>> = repository.allProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val testSettingsState: StateFlow<TestSettings?> = repository.testSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val benchmarkHistory: StateFlow<List<BenchmarkHistory>> = repository.benchmarkHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active screen navigation/selection state
    var activeConfigType by mutableStateOf("WS") // "WS" or "XHTTP"
    var editedWsJson by mutableStateOf("")
    var editedXhttpJson by mutableStateOf("")
    var jsonError by mutableStateOf<String?>(null)

    // Current Test Parameters (bindable to textfields/sliders)
    var instancesCount by mutableStateOf(13)
    var timeoutSecondsInput by mutableStateOf("3")
    var timeoutSeconds: Int
        get() = timeoutSecondsInput.toIntOrNull() ?: 3
        set(value) { timeoutSecondsInput = value.toString() }

    var proxyPortNumberInput by mutableStateOf("10808")
    var proxyPortNumber: Int
        get() = proxyPortNumberInput.toIntOrNull() ?: 10808
        set(value) { proxyPortNumberInput = value.toString() }

    var pingRequestsCountInput by mutableStateOf("2")
    var pingRequestsCount: Int
        get() = pingRequestsCountInput.toIntOrNull() ?: 2
        set(value) { pingRequestsCountInput = value.toString() }

    var maxPingThresholdInput by mutableStateOf("500")
    var maxPingThreshold: Int
        get() = maxPingThresholdInput.toIntOrNull() ?: 500
        set(value) { maxPingThresholdInput = value.toString() }

    var runSpeedTestEnabled by mutableStateOf(true)
    var pingTargetUrl by mutableStateOf("https://cp.cloudflare.com")
    var speedTestTargetUrl by mutableStateOf("https://speedtest.tele2.net/10MB.zip")

    // Custom option strings (CSV)
    var packetsOptionsCsv by mutableStateOf("tlshello,1-1,1-2,1-3,1-5")
    var lengthOptionsCsv by mutableStateOf("1-1,1-2,1-3,2-5,1-5,1-10,3-5,5-10,3-10,10-15,10-30,10-20,20-50,50-100,100-150")
    var intervalOptionsCsv by mutableStateOf("1-1,1-2,3-5,1-5,5-10,10-15,10-20,20-30,20-50,40-50,50-100")

    // Benchmark Run State
    private val _isTesting = MutableStateFlow(false)
    val isTesting: StateFlow<Boolean> = _isTesting.asStateFlow()

    private val _testProgress = MutableStateFlow(0f)
    val testProgress: StateFlow<Float> = _testProgress.asStateFlow()

    private val _currentInstanceIndex = MutableStateFlow(0)
    val currentInstanceIndex: StateFlow<Int> = _currentInstanceIndex.asStateFlow()

    private val _totalInstancesCount = MutableStateFlow(0)
    val totalInstancesCount: StateFlow<Int> = _totalInstancesCount.asStateFlow()

    // Real-time table log during benchmark run
    private val _activeBatchResults = MutableStateFlow<List<BenchmarkHistory>>(emptyList())
    val activeBatchResults: StateFlow<List<BenchmarkHistory>> = _activeBatchResults.asStateFlow()

    // Run settings Mode
    var isRealProxyMode by mutableStateOf(false) // Toggle: Real OkHttp Proxy vs Simulator

    // Top Result Detail Dialog
    var selectedTopResult by mutableStateOf<BenchmarkHistory?>(null)
    var showResultDialog by mutableStateOf(false)
    var generatedConfigJson by mutableStateOf("")

    init {
        viewModelScope.launch {
            repository.initializeDefaultsIfEmpty()
            
            // Prefill local screen state from database once loaded
            configProfiles.collect { profiles ->
                if (profiles.isNotEmpty()) {
                    val wsProfile = profiles.firstOrNull { it.type == "WS" }
                    val xhttpProfile = profiles.firstOrNull { it.type == "XHTTP" }
                    if (wsProfile != null && editedWsJson.isEmpty()) {
                        editedWsJson = wsProfile.jsonContent
                    }
                    if (xhttpProfile != null && editedXhttpJson.isEmpty()) {
                        editedXhttpJson = xhttpProfile.jsonContent
                    }
                }
            }
        }

        viewModelScope.launch {
            testSettingsState.collect { settings ->
                if (settings != null) {
                    instancesCount = settings.instances
                    timeoutSeconds = settings.timeoutSec
                    proxyPortNumber = settings.proxyPort
                    pingRequestsCount = settings.pingRequests
                    maxPingThreshold = settings.maxPingForSpeed
                    runSpeedTestEnabled = settings.runSpeedTest
                    pingTargetUrl = settings.pingUrl
                    speedTestTargetUrl = settings.speedTestUrl
                    packetsOptionsCsv = settings.packetsOptionsCsv
                    lengthOptionsCsv = settings.lengthOptionsCsv
                    intervalOptionsCsv = settings.intervalOptionsCsv
                    nodeAddress = settings.nodeAddress
                    nodePort = settings.nodePort
                    nodeUuid = settings.nodeUuid
                    nodeSni = settings.nodeSni
                    nodeHost = settings.nodeHost
                    nodePath = settings.nodePath
                    scannerIpsCsv = settings.scannerIpsCsv
                    if (selectedCleanIpsCsv.isEmpty()) {
                        selectedCleanIpsCsv = settings.nodeAddress
                    }
                }
            }
        }
    }

    // Save edited configs and parameters
    fun saveConfigurations() {
        viewModelScope.launch {
            try {
                // Validate JSON syntax
                if (editedWsJson.isNotEmpty()) {
                    JSONObject(editedWsJson)
                }
                if (editedXhttpJson.isNotEmpty()) {
                    JSONObject(editedXhttpJson)
                }
                jsonError = null

                val wsProfile = configProfiles.value.firstOrNull { it.type == "WS" }
                if (wsProfile != null) {
                    repository.updateProfileJson(wsProfile.id, editedWsJson)
                }

                val xhttpProfile = configProfiles.value.firstOrNull { it.type == "XHTTP" }
                if (xhttpProfile != null) {
                    repository.updateProfileJson(xhttpProfile.id, editedXhttpJson)
                }

                // Save parameters
                val activeSettings = TestSettings(
                    id = 1,
                    instances = instancesCount,
                    timeoutSec = timeoutSeconds,
                    proxyPort = proxyPortNumber,
                    pingRequests = pingRequestsCount,
                    maxPingForSpeed = maxPingThreshold,
                    runSpeedTest = runSpeedTestEnabled,
                    pingUrl = pingTargetUrl,
                    speedTestUrl = speedTestTargetUrl,
                    packetsOptionsCsv = packetsOptionsCsv,
                    lengthOptionsCsv = lengthOptionsCsv,
                    intervalOptionsCsv = intervalOptionsCsv,
                    nodeAddress = nodeAddress,
                    nodePort = nodePort,
                    nodeUuid = nodeUuid,
                    nodeSni = nodeSni,
                    nodeHost = nodeHost,
                    nodePath = nodePath,
                    scannerIpsCsv = scannerIpsCsv
                )
                repository.saveTestSettings(activeSettings)

                Toast.makeText(getApplication(), "Configurations and Settings Saved Successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                jsonError = "Invalid JSON structure: ${e.localizedMessage}"
                Toast.makeText(getApplication(), "Failed to save: JSON syntax error", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Restore original JSON configurations
    fun restoreDefaultConfigs() {
        editedWsJson = DefaultConfigs.DEFAULT_WS_JSON
        editedXhttpJson = DefaultConfigs.DEFAULT_XHTTP_JSON
        jsonError = null
        saveConfigurations()
    }

    // Start Batch Test Run
    fun startBatchTest() {
        if (_isTesting.value) return

        _isTesting.value = true
        _testProgress.value = 0f
        _currentInstanceIndex.value = 0
        _totalInstancesCount.value = instancesCount
        _activeBatchResults.value = emptyList()

        viewModelScope.launch(Dispatchers.Default) {
            val packetsList = packetsOptionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val lengthsList = lengthOptionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val intervalsList = intervalOptionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

            if (packetsList.isEmpty() || lengthsList.isEmpty() || intervalsList.isEmpty()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(getApplication(), "Error: Candidate options cannot be empty", Toast.LENGTH_LONG).show()
                }
                _isTesting.value = false
                return@launch
            }

            // Parse selected clean IPs or fallback to current nodeAddress
            val cleanIpsList = selectedCleanIpsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val ipsToTest = if (cleanIpsList.isNotEmpty()) {
                cleanIpsList.take(cleanIpsToTestCount)
            } else {
                listOf(nodeAddress)
            }

            val totalTests = ipsToTest.size * instancesCount
            _totalInstancesCount.value = totalTests

            // Keep track of tested combinations to ensure uniqueness
            val usedCombinations = mutableSetOf<String>()

            // 1. Clear previous database run history so this run represents the current results
            repository.clearHistory()

            for (t in 1..totalTests) {
                if (!_isTesting.value) break // User cancelled or aborted

                _currentInstanceIndex.value = t
                _testProgress.value = (t - 1).toFloat() / totalTests

                // Test each IP for instancesCount times
                val ipIndex = (t - 1) / instancesCount
                val testIp = ipsToTest[ipIndex]

                // Get a unique combination
                var packets = packetsList.random()
                var length = lengthsList.random()
                var interval = intervalsList.random()
                var combo = "$testIp|$packets|$length|$interval"

                // Try to get a unique combo, fall back if maximum combinations exhausted
                var retryCount = 0
                val maxCombinations = ipsToTest.size * packetsList.size * lengthsList.size * intervalsList.size
                while (usedCombinations.contains(combo) && retryCount < 50 && usedCombinations.size < maxCombinations) {
                    packets = packetsList.random()
                    length = lengthsList.random()
                    interval = intervalsList.random()
                    combo = "$testIp|$packets|$length|$interval"
                    retryCount++
                }
                usedCombinations.add(combo)

                val historyItem = if (isRealProxyMode) {
                    // --- REAL MODE: Run test over specified proxy port ---
                    runRealTestIteration(t, packets, length, interval, testIp)
                } else {
                    // --- SIMULATED MODE: Run high-fidelity simulated latency test ---
                    runSimulatedTestIteration(t, packets, length, interval, testIp)
                }

                // Add to real-time display and save to DB
                _activeBatchResults.value = _activeBatchResults.value + historyItem
                repository.addBenchmarkHistory(historyItem)

                _testProgress.value = t.toFloat() / totalTests
            }

            _isTesting.value = false
            _testProgress.value = 1f

            withContext(Dispatchers.Main) {
                Toast.makeText(getApplication(), "Benchmark Complete! Tap results to export.", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun stopBatchTest() {
        _isTesting.value = false
    }

    // Real OkHttp test implementation
    private suspend fun runRealTestIteration(
        instanceNum: Int,
        packets: String,
        length: String,
        interval: String,
        testIp: String
    ): BenchmarkHistory {
        // In real mode, we measure actual latency through the SOCKS/HTTP port
        val client = try {
            val socksProxy = Proxy(
                Proxy.Type.SOCKS,
                InetSocketAddress("127.0.0.1", proxyPortNumber)
            )
            OkHttpClient.Builder()
                .proxy(socksProxy)
                .connectTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
                .readTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
                .build()
        } catch (e: Exception) {
            null
        }

        if (client == null) {
            return BenchmarkHistory(
                profileName = "Config ($activeConfigType)",
                profileType = activeConfigType,
                packets = packets,
                length = length,
                interval = interval,
                avgPingMs = 0.0,
                speedMbps = 0.0,
                success = false,
                skipReason = "Proxy configuration error",
                ipAddress = testIp
            )
        }

        // 1. Perform Pings
        var totalPing = 0.0
        var successPings = 0
        val request = Request.Builder()
            .url(pingTargetUrl)
            .header("User-Agent", "Mozilla/5.0 (Xray Fragment Tuner)")
            .build()

        for (p in 1..pingRequestsCount) {
            val start = System.nanoTime()
            try {
                withContext(Dispatchers.IO) {
                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val duration = (System.nanoTime() - start) / 1_000_000.0
                            totalPing += duration
                            successPings++
                        }
                    }
                }
            } catch (e: Exception) {
                // Ping failed
            }
            delay(300) // Small interval between pings
        }

        val avgPing = if (successPings > 0) totalPing / successPings else 0.0

        // If ping failed, skip speed test
        if (successPings == 0) {
            return BenchmarkHistory(
                profileName = "Config ($activeConfigType)",
                profileType = activeConfigType,
                packets = packets,
                length = length,
                interval = interval,
                avgPingMs = 0.0,
                speedMbps = 0.0,
                success = false,
                skipReason = "All pings failed",
                ipAddress = testIp
            )
        }

        // If ping exceeds max ping threshold, skip speed test
        if (avgPing > maxPingThreshold) {
            return BenchmarkHistory(
                profileName = "Config ($activeConfigType)",
                profileType = activeConfigType,
                packets = packets,
                length = length,
                interval = interval,
                avgPingMs = avgPing,
                speedMbps = 0.0,
                success = true,
                skipReason = "Ping > Limit",
                ipAddress = testIp
            )
        }

        // 2. Perform Speed Test if enabled
        var speedMbps = 0.0
        var skipReason: String? = null
        if (runSpeedTestEnabled) {
            val speedRequest = Request.Builder()
                .url(speedTestTargetUrl)
                .build()
            val startTestTime = System.currentTimeMillis()
            var totalDownloadedBytes = 0L
            val buffer = ByteArray(16384)

            try {
                withContext(Dispatchers.IO) {
                    client.newCall(speedRequest).execute().use { response ->
                        if (response.isSuccessful) {
                            val bodyStream = response.body?.byteStream()
                            if (bodyStream != null) {
                                while (true) {
                                    val read = bodyStream.read(buffer)
                                    if (read == -1) break
                                    totalDownloadedBytes += read
                                    val currentElapsed = System.currentTimeMillis() - startTestTime
                                    // Soft-limit speed test duration to 4 seconds to conserve mobile data
                                    if (currentElapsed > 4000) break
                                }
                            }
                        }
                    }
                }
                val elapsedSeconds = (System.currentTimeMillis() - startTestTime) / 1000.0
                if (elapsedSeconds > 0 && totalDownloadedBytes > 30000) {
                    speedMbps = (totalDownloadedBytes * 8.0) / (elapsedSeconds * 1_000_000.0)
                } else {
                    skipReason = "No download data"
                }
            } catch (e: Exception) {
                skipReason = "Speed test error: ${e.localizedMessage}"
            }
        } else {
            skipReason = "Disabled"
        }

        return BenchmarkHistory(
            profileName = "Config ($activeConfigType)",
            profileType = activeConfigType,
            packets = packets,
            length = length,
            interval = interval,
            avgPingMs = avgPing,
            speedMbps = speedMbps,
            success = true,
            skipReason = skipReason,
            ipAddress = testIp
        )
    }

    // High fidelity simulation to demonstrate parameters and provide an interactive workspace
    private suspend fun runSimulatedTestIteration(
        instanceNum: Int,
        packets: String,
        length: String,
        interval: String,
        testIp: String
    ): BenchmarkHistory {
        // Simulate a latency delay representing the search/connect process
        delay(Random.nextLong(200, 500))

        // Deterministic mock calculations where certain packet configurations are naturally better
        val basePingMultiplier = when (packets) {
            "tlshello" -> 0.8
            "1-3" -> 0.9
            "1-1" -> 1.2
            "1-5" -> 1.4
            else -> 1.0
        }

        val lengthFactor = when {
            length.startsWith("1-") -> 0.9
            length.startsWith("3-") -> 1.0
            length.startsWith("10-") -> 1.2
            length.startsWith("50-") -> 1.5
            else -> 1.1
        }

        val intervalFactor = when {
            interval.startsWith("1-") -> 0.8
            interval.startsWith("5-") -> 1.0
            interval.startsWith("20-") -> 1.3
            interval.startsWith("50-") -> 1.6
            else -> 1.1
        }

        // Incorporate scanned IP latency if available
        val scannedIpObj = scannedIps.firstOrNull { it.ip == testIp }
        val ipLatency = if (scannedIpObj != null && scannedIpObj.success) {
            scannedIpObj.latencyMs
        } else {
            // Generate deterministic but unique latency per IP
            Math.abs(testIp.hashCode() % 120) + 45.0
        }

        // Random network jitter
        val jitter = Random.nextDouble(0.85, 1.25)
        var avgPing = (ipLatency * basePingMultiplier * lengthFactor * intervalFactor * jitter)

        // Occasionally let combinations fail (e.g. 10% rate)
        val isFailed = Random.nextInt(100) < 10
        if (isFailed) {
            return BenchmarkHistory(
                profileName = "Config ($activeConfigType)",
                profileType = activeConfigType,
                packets = packets,
                length = length,
                interval = interval,
                avgPingMs = 0.0,
                speedMbps = 0.0,
                success = false,
                skipReason = "Connection reset",
                ipAddress = testIp
            )
        }

        var speedMbps = 0.0
        var skipReason: String? = null

        if (avgPing > maxPingThreshold) {
            skipReason = "Ping > Limit (${maxPingThreshold}ms)"
        } else if (runSpeedTestEnabled) {
            val maxSpeed = 45.0
            val speedFactor = 1.0 / (avgPing / 80.0)
            speedMbps = (maxSpeed * speedFactor * Random.nextDouble(0.8, 1.2))
            if (speedMbps > maxSpeed) speedMbps = maxSpeed
            if (speedMbps < 0.2) speedMbps = 0.2
            speedMbps = Math.round(speedMbps * 100.0) / 100.0
        } else {
            skipReason = "Disabled"
        }

        avgPing = Math.round(avgPing * 10.0) / 10.0

        return BenchmarkHistory(
            profileName = "Config ($activeConfigType)",
            profileType = activeConfigType,
            packets = packets,
            length = length,
            interval = interval,
            avgPingMs = avgPing,
            speedMbps = if (skipReason == null) speedMbps else 0.0,
            success = true,
            skipReason = skipReason,
            ipAddress = testIp
        )
    }

    // Dialog action: When user clicks on a benchmark result row, we show how it modifies the config!
    fun showResultDetails(result: BenchmarkHistory) {
        selectedTopResult = result
        val baseConfig = if (result.profileType == "WS") editedWsJson else editedXhttpJson
        generatedConfigJson = injectFragmentAndIpToConfig(
            baseConfig,
            result.packets,
            result.length,
            result.interval,
            result.ipAddress
        )
        showResultDialog = true
    }

    // Helper to inject fragment options & tested IP back into the config file JSON!
    private fun injectFragmentAndIpToConfig(
        jsonStr: String,
        packets: String,
        length: String,
        interval: String,
        ipAddress: String
    ): String {
        return try {
            val root = JSONObject(jsonStr)
            val outbounds = root.optJSONArray("outbounds")
            if (outbounds != null) {
                for (i in 0 until outbounds.length()) {
                    val outbound = outbounds.getJSONObject(i)
                    
                    // Inject fragments to frag-proxy tag
                    if (outbound.optString("tag") == "frag-proxy") {
                        val settings = outbound.optJSONObject("settings") ?: JSONObject()
                        val fragment = settings.optJSONObject("fragment") ?: JSONObject()

                        fragment.put("packets", packets)
                        fragment.put("length", length)
                        fragment.put("interval", interval)

                        settings.put("fragment", fragment)
                        outbound.put("settings", settings)
                    }

                    // Inject clean IP to proxy tag
                    if (outbound.optString("tag") == "proxy" && ipAddress.isNotEmpty()) {
                        val settings = outbound.optJSONObject("settings")
                        val vnext = settings?.optJSONArray("vnext")
                        if (vnext != null && vnext.length() > 0) {
                            val node = vnext.getJSONObject(0)
                            node.put("address", ipAddress)
                        }
                    }
                }
            }
            root.toString(4) // Beautifully pretty printed!
        } catch (e: Exception) {
            jsonStr
        }
    }

    // Apply the tuned parameters permanently into the base config
    fun applyParametersToActiveConfig() {
        val result = selectedTopResult ?: return
        if (result.profileType == "WS") {
            editedWsJson = generatedConfigJson
        } else {
            editedXhttpJson = generatedConfigJson
        }
        
        // Also update nodeAddress since we applied the configuration containing it!
        if (result.ipAddress.isNotEmpty()) {
            nodeAddress = result.ipAddress
        }

        saveConfigurations()
        showResultDialog = false
        Toast.makeText(getApplication(), "Tuned parameters successfully applied to Base Config!", Toast.LENGTH_SHORT).show()
    }

    // Copy generated config to clipboard
    fun copyConfigToClipboard() {
        val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Xray Config", generatedConfigJson)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(getApplication(), "Config copied to clipboard!", Toast.LENGTH_SHORT).show()
    }

    // Extract parameters from JSON string to form fields
    fun extractParametersFromActiveJson() {
        try {
            val jsonStr = if (activeConfigType == "WS") editedWsJson else editedXhttpJson
            if (jsonStr.isEmpty()) return
            val root = JSONObject(jsonStr)
            val outbounds = root.optJSONArray("outbounds") ?: return
            for (i in 0 until outbounds.length()) {
                val outbound = outbounds.getJSONObject(i)
                if (outbound.optString("tag") == "proxy") {
                    val settings = outbound.optJSONObject("settings")
                    val vnext = settings?.optJSONArray("vnext")
                    if (vnext != null && vnext.length() > 0) {
                        val firstUserNode = vnext.getJSONObject(0)
                        nodeAddress = firstUserNode.optString("address", nodeAddress)
                        nodePort = firstUserNode.optInt("port", nodePort)
                        val users = firstUserNode.optJSONArray("users")
                        if (users != null && users.length() > 0) {
                            nodeUuid = users.getJSONObject(0).optString("id", nodeUuid)
                        }
                    }

                    val streamSettings = outbound.optJSONObject("streamSettings")
                    if (streamSettings != null) {
                        val tlsSettings = streamSettings.optJSONObject("tlsSettings")
                        if (tlsSettings != null) {
                            nodeSni = tlsSettings.optString("serverName", nodeSni)
                        }
                        if (activeConfigType == "WS") {
                            val wsSettings = streamSettings.optJSONObject("wsSettings")
                            if (wsSettings != null) {
                                nodePath = wsSettings.optString("path", nodePath)
                                nodeHost = wsSettings.optString("host", nodeHost)
                            }
                        } else {
                            val xhttpSettings = streamSettings.optJSONObject("xhttpSettings")
                            if (xhttpSettings != null) {
                                nodePath = xhttpSettings.optString("path", nodePath)
                                nodeHost = xhttpSettings.optString("host", nodeHost)
                            }
                        }
                    }
                    break
                }
            }
            Toast.makeText(getApplication(), "Extracted node details to form fields", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(getApplication(), "Error extracting: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // Import config from raw JSON string and auto-detect type (WS vs XHTTP)
    fun importRawJsonConfig(jsonStr: String): Boolean {
        val cleanJson = jsonStr.trim()
        try {
            val root = JSONObject(cleanJson)
            val outbounds = root.optJSONArray("outbounds") ?: return false
            var foundProxy = false
            var isWsType = true
            for (i in 0 until outbounds.length()) {
                val outbound = outbounds.getJSONObject(i)
                if (outbound.optString("tag") == "proxy") {
                    foundProxy = true
                    val streamSettings = outbound.optJSONObject("streamSettings")
                    if (streamSettings != null) {
                        val network = streamSettings.optString("network", "ws").lowercase()
                        isWsType = (network != "xhttp")
                    }
                    break
                }
            }
            if (!foundProxy) return false
            
            activeConfigType = if (isWsType) "WS" else "XHTTP"
            if (isWsType) {
                editedWsJson = root.toString(4)
            } else {
                editedXhttpJson = root.toString(4)
            }
            jsonError = null
            
            saveConfigurations()
            extractParametersFromActiveJson()
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    // Decodes VLESS link and converts it into a valid fragmented template config
    fun importVlessLink(link: String): Boolean {
        val cleanLink = link.trim()
        if (!cleanLink.startsWith("vless://")) {
            return false
        }
        try {
            val uriStr = cleanLink.substring(8) // strip "vless://"
            val hashIdx = uriStr.indexOf('#')
            val hostAndQuery = if (hashIdx != -1) uriStr.substring(0, hashIdx) else uriStr
            
            val qIdx = hostAndQuery.indexOf('?')
            val hostPart = if (qIdx != -1) hostAndQuery.substring(0, qIdx) else hostAndQuery
            val queryPart = if (qIdx != -1) hostAndQuery.substring(qIdx + 1) else ""
            
            val atIdx = hostPart.indexOf('@')
            if (atIdx == -1) return false
            
            val uuid = hostPart.substring(0, atIdx)
            val serverAndPort = hostPart.substring(atIdx + 1)
            val colonIdx = serverAndPort.indexOf(':')
            
            val address = if (colonIdx != -1) serverAndPort.substring(0, colonIdx) else serverAndPort
            val portStr = if (colonIdx != -1) serverAndPort.substring(colonIdx + 1) else "443"
            
            // Parse query params
            val queryParams = mutableMapOf<String, String>()
            if (queryPart.isNotEmpty()) {
                val pairs = queryPart.split("&")
                for (pair in pairs) {
                    val eqIdx = pair.indexOf('=')
                    if (eqIdx != -1) {
                        val key = pair.substring(0, eqIdx)
                        val value = java.net.URLDecoder.decode(pair.substring(eqIdx + 1), "UTF-8")
                        queryParams[key.lowercase()] = value
                    }
                }
            }
            
            val transportType = queryParams["type"] ?: "ws"
            val sni = queryParams["sni"] ?: queryParams["host"] ?: "your-sni.com"
            val host = queryParams["host"] ?: queryParams["sni"] ?: "your-host.com"
            val path = queryParams["path"] ?: "/ws"
            
            // Update live fields
            nodeUuid = uuid
            nodeAddress = address
            nodePortInput = portStr
            nodeSni = sni
            nodeHost = host
            nodePath = path
            activeConfigType = if (transportType.lowercase() == "xhttp") "XHTTP" else "WS"
            
            // Initialize the correct base JSON template
            if (activeConfigType == "WS") {
                editedWsJson = DefaultConfigs.DEFAULT_WS_JSON
            } else {
                editedXhttpJson = DefaultConfigs.DEFAULT_XHTTP_JSON
            }
            
            // Regenerate the JSON config from form parameters
            regenerateJsonFromForm()
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    // Regenerate active configuration JSON based on form fields
    fun regenerateJsonFromForm() {
        try {
            val isWs = activeConfigType == "WS"
            val jsonStr = if (isWs) editedWsJson else editedXhttpJson
            if (jsonStr.isEmpty()) return
            
            val root = JSONObject(jsonStr)
            val outbounds = root.optJSONArray("outbounds") ?: return
            for (i in 0 until outbounds.length()) {
                val outbound = outbounds.getJSONObject(i)
                if (outbound.optString("tag") == "proxy") {
                    val settings = outbound.optJSONObject("settings") ?: JSONObject()
                    val vnext = settings.optJSONArray("vnext")
                    if (vnext != null && vnext.length() > 0) {
                        val firstUserNode = vnext.getJSONObject(0)
                        firstUserNode.put("address", nodeAddress)
                        firstUserNode.put("port", nodePort)
                        val users = firstUserNode.optJSONArray("users")
                        if (users != null && users.length() > 0) {
                            users.getJSONObject(0).put("id", nodeUuid)
                        }
                    }

                    val streamSettings = outbound.optJSONObject("streamSettings") ?: JSONObject()
                    val tlsSettings = streamSettings.optJSONObject("tlsSettings") ?: JSONObject()
                    tlsSettings.put("serverName", nodeSni)
                    streamSettings.put("tlsSettings", tlsSettings)

                    if (isWs) {
                        val wsSettings = streamSettings.optJSONObject("wsSettings") ?: JSONObject()
                        wsSettings.put("path", nodePath)
                        wsSettings.put("host", nodeHost)
                        streamSettings.put("wsSettings", wsSettings)
                    } else {
                        val xhttpSettings = streamSettings.optJSONObject("xhttpSettings") ?: JSONObject()
                        xhttpSettings.put("path", nodePath)
                        xhttpSettings.put("host", nodeHost)
                        streamSettings.put("xhttpSettings", xhttpSettings)
                    }
                    
                    outbound.put("streamSettings", streamSettings)
                    break
                }
            }
            
            if (isWs) {
                editedWsJson = root.toString(4)
            } else {
                editedXhttpJson = root.toString(4)
            }
            jsonError = null
            saveConfigurations()
            Toast.makeText(getApplication(), "Generated config from node parameters", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(getApplication(), "Error regenerating: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // TCP Ping to measure direct endpoint connection latency (used for IP scanning in real mode)
    private suspend fun tcpPing(ip: String, port: Int, timeoutMs: Int): Double = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        var socket: java.net.Socket? = null
        try {
            socket = java.net.Socket()
            socket.connect(java.net.InetSocketAddress(ip, port), timeoutMs)
            val duration = (System.nanoTime() - start) / 1_000_000.0
            duration
        } catch (e: Exception) {
            -1.0
        } finally {
            try { socket?.close() } catch (ex: Exception) {}
        }
    }

    private suspend fun simulatedTcpPing(ip: String): Double {
        delay(Random.nextLong(150, 300))
        return if (Random.nextInt(100) < 12) {
            -1.0 // 12% timeout simulation rate
        } else {
            // Deterministic mock latency based on the IP hash so scanning feels real and consistent
            val base = Math.abs(ip.hashCode() % 110) + 35.0
            base + Random.nextDouble(-5.0, 5.0)
        }
    }

    // Scanner execution
    fun startIpScan() {
        if (isScanningIps) return
        isScanningIps = true
        scanProgress = 0f
        scannedIps = emptyList()

        viewModelScope.launch(Dispatchers.Default) {
            val ipsList = scannerIpsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (ipsList.isEmpty()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(getApplication(), "Scanner list is empty", Toast.LENGTH_SHORT).show()
                }
                isScanningIps = false
                return@launch
            }

            val results = mutableListOf<ScannedIp>()
            val total = ipsList.size

            for ((index, ip) in ipsList.withIndex()) {
                val pingMs = if (isRealProxyMode) {
                    tcpPing(ip, 443, 2000)
                } else {
                    simulatedTcpPing(ip)
                }

                results.add(ScannedIp(ip = ip, latencyMs = pingMs, success = pingMs > 0))
                scanProgress = (index + 1).toFloat() / total
                // Sort real-time scanned results: working ones first, ordered by latency ascending
                scannedIps = results.sortedWith(compareBy<ScannedIp> { !it.success }.thenBy { it.latencyMs })
            }

            isScanningIps = false
            
            // Auto-populate selectedCleanIps with top working clean IPs
            val workingIps = scannedIps.filter { it.success }.take(cleanIpsToTestCount).map { it.ip }
            if (workingIps.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    selectedCleanIpsCsv = workingIps.joinToString(",")
                    Toast.makeText(getApplication(), "IP Scan complete. Autoselected top clean IPs.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Retrieve top ten configurations from history
    fun getTopTenForType(type: String): Flow<List<BenchmarkHistory>> {
        return repository.getTopTenForType(type)
    }
}
