package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Input
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BenchmarkHistory
import com.example.ui.viewmodel.TunerViewModel

// Colors representing the Immersive UI Theme
val CyberBg = Color(0xFF0B0E14)
val CyberSurface = Color(0x0DFFFFFF) // Translucent Glassmorphic (White 5%)
val CyberSurfaceLight = Color(0x1AFFFFFF) // Translucent Highlight (White 10%)
val CyberPrimary = Color(0xFF22D3EE) // Cyan-400 Accent
val CyberSuccess = Color(0xFF10B981) // Emerald-500
val CyberWarning = Color(0xFFF59E0B) // Amber-500
val CyberError = Color(0xFFEF4444) // Red-500
val CyberAccent = Color(0xFFA855F7) // Purple-500 Accent
val CyberTextPrimary = Color(0xFFF8FAFC) // Slate-100
val CyberTextSecondary = Color(0xFF94A3B8) // Slate-400

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CustomCyberTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    TunerDashboard(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun CustomCyberTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = CyberPrimary,
            background = CyberBg,
            surface = CyberSurface,
            onBackground = CyberTextPrimary,
            onSurface = CyberTextPrimary
        ),
        content = content
    )
}

@Composable
fun TunerDashboard(modifier: Modifier = Modifier) {
    val viewModel: TunerViewModel = viewModel()
    val isTesting by viewModel.isTesting.collectAsState()
    val progress by viewModel.testProgress.collectAsState()
    val currentIndex by viewModel.currentInstanceIndex.collectAsState()
    val totalCount by viewModel.totalInstancesCount.collectAsState()
    val activeResults by viewModel.activeBatchResults.collectAsState()
    val topWSResults by viewModel.getTopTenForType("WS").collectAsState(initial = emptyList())
    val topXHTTPResults by viewModel.getTopTenForType("XHTTP").collectAsState(initial = emptyList())

    var activeTab by remember { mutableStateOf(0) } // 0 = Config Editor, 1 = Parameters, 2 = Results, 3 = Monitor
    var showAboutDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBg)
            .drawBehind {
                // Top-Left Cyan Atmospheric Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberPrimary.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = size.width * 0.9f
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(0f, 0f)
                )
                // Bottom-Right Purple Atmospheric Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberAccent.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width, size.height),
                        radius = size.width * 0.9f
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width, size.height)
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // --- 1. PREMIUM HEADER BLOCK ---
            HeaderBlock(
                isTesting = isTesting,
                progress = progress,
                currentIndex = currentIndex,
                totalCount = totalCount,
                onResetDefaults = { viewModel.restoreDefaultConfigs() },
                onShowAbout = { showAboutDialog = true }
            )

            // --- 2. THEMATIC NAVIGATION TABS ---
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = CyberSurface,
                contentColor = CyberPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        color = CyberPrimary
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    modifier = Modifier.testTag("config_tab"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Code,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Configs",
                                fontSize = 11.sp,
                                fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    modifier = Modifier.testTag("settings_tab"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Params",
                                fontSize = 11.sp,
                                fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    modifier = Modifier.testTag("runner_tab"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.NetworkCheck,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Results",
                                fontSize = 11.sp,
                                fontWeight = if (activeTab == 2) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                )
                Tab(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    modifier = Modifier.testTag("monitor_tab"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Terminal,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Monitor",
                                fontSize = 11.sp,
                                fontWeight = if (activeTab == 3) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                )
            }

            // --- 3. TAB VIEWS ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp)
            ) {
                when (activeTab) {
                    0 -> ConfigEditorView(viewModel = viewModel)
                    1 -> ParametersView(viewModel = viewModel)
                    2 -> BenchmarkRunnerView(
                        viewModel = viewModel,
                        isTesting = isTesting,
                        activeResults = activeResults,
                        topWSResults = topWSResults,
                        topXHTTPResults = topXHTTPResults
                    )
                    3 -> HandshakeMonitorView(viewModel = viewModel)
                }
            }
        }
    }

    // --- About & Settings Dialog ---
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = CyberPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "AXFT v1.4",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "AMIN'S XRAY FRAGMENT TUNER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberPrimary,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "A specialized engineering utility designed to identify optimal Xray custom packet fragmentation configurations to bypass Deep Packet Inspection (DPI) firewalls.",
                        fontSize = 11.sp,
                        color = CyberTextPrimary
                    )
                    HorizontalDivider(color = CyberSurfaceLight, thickness = 0.5.dp)
                    Text(
                        text = "HOW IT WORKS:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberAccent,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "1. Generates combinations of TLS ClientHello packet fragmentations (packets counts, chunk lengths, write intervals).\n" +
                               "2. Establishes raw socket connections to node destinations.\n" +
                               "3. Performs full fragmented client handshakes, transport upgrade headers (WS/XHTTP), and response validations.\n" +
                               "4. Measures actual latency and download speeds of successful fragment combinations.",
                        fontSize = 10.sp,
                        color = CyberTextSecondary
                    )
                    HorizontalDivider(color = CyberSurfaceLight, thickness = 0.5.dp)
                    Text(
                        text = "DEVELOPMENT CREDS:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberAccent,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Engineered for maximum reliability and 100% real-world handshake testing on Android. No simulation, pure Xray-grade socket-level verification.",
                        fontSize = 10.sp,
                        color = CyberTextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary)
                ) {
                    Text("CLOSE", color = CyberBg, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            },
            containerColor = CyberSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.border(1.dp, CyberPrimary.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
        )
    }

    // --- 4. OPTIMIZED CONFIG EXPORT DIALOG ---
    if (viewModel.showResultDialog && viewModel.selectedTopResult != null) {
        ExportConfigDialog(
            viewModel = viewModel,
            result = viewModel.selectedTopResult!!
        )
    }
}

@Composable
fun HeaderBlock(
    isTesting: Boolean,
    progress: Float,
    currentIndex: Int,
    totalCount: Int,
    onResetDefaults: () -> Unit,
    onShowAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isTesting) CyberSuccess else CyberAccent)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AXFT v1.4",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontFamily = FontFamily.SansSerif
                    )
                }
                Text(
                    text = if (isTesting) "TUNING ($currentIndex/$totalCount)" else "STATUS: READY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isTesting) CyberSuccess else CyberTextSecondary,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Restore Default templates
                IconButton(
                    onClick = onResetDefaults,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CyberSurfaceLight)
                        .size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restore Defaults",
                        tint = CyberTextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                // Show About Dialog
                IconButton(
                    onClick = onShowAbout,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CyberSurfaceLight)
                        .size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "About Tool",
                        tint = CyberPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (isTesting) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = CyberPrimary,
                trackColor = CyberSurfaceLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
fun ConfigEditorView(viewModel: TunerViewModel) {
    var subTab by remember { mutableStateOf(0) } // 0 = WS, 1 = XHTTP
    val activeJson = if (subTab == 0) viewModel.editedWsJson else viewModel.editedXhttpJson

    var showImportConfigDialog by remember { mutableStateOf(false) }
    var showImportVlessDialog by remember { mutableStateOf(false) }

    // Dialog: Import Config raw JSON
    if (showImportConfigDialog) {
        var jsonInputText by remember { mutableStateOf("") }
        var isError by remember { mutableStateOf(false) }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showImportConfigDialog = false },
            containerColor = CyberSurface,
            tonalElevation = 6.dp,
            modifier = Modifier.border(1.dp, CyberPrimary, RoundedCornerShape(20.dp)),
            title = {
                Text(
                    "IMPORT JSON CONFIG",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = CyberPrimary
                )
            },
            text = {
                Column {
                    Text(
                        "Paste raw JSON configuration containing a 'proxy' tag outbound. Transport protocol (WS vs XHTTP) will be auto-detected, and parameters will be extracted.",
                        fontSize = 11.sp,
                        color = CyberTextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = jsonInputText,
                        onValueChange = {
                            jsonInputText = it
                            isError = false
                        },
                        placeholder = { Text("{\n  \"outbounds\": [...]\n}", fontSize = 11.sp, color = CyberTextSecondary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        textStyle = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberPrimary,
                            unfocusedBorderColor = CyberSurfaceLight,
                            focusedContainerColor = CyberBg,
                            unfocusedContainerColor = CyberBg
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                    if (isError) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Invalid configuration. Ensure it contains outbound with 'tag': 'proxy'.",
                            color = CyberError,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val success = viewModel.importRawJsonConfig(jsonInputText)
                        if (success) {
                            showImportConfigDialog = false
                        } else {
                            isError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Import", color = CyberBg, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showImportConfigDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, CyberSurfaceLight, RoundedCornerShape(10.dp))
                ) {
                    Text("Cancel", color = Color.White, fontSize = 11.sp)
                }
            }
        )
    }

    // Dialog: Import VLESS link
    if (showImportVlessDialog) {
        var vlessLinkText by remember { mutableStateOf("") }
        var isError by remember { mutableStateOf(false) }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showImportVlessDialog = false },
            containerColor = CyberSurface,
            tonalElevation = 6.dp,
            modifier = Modifier.border(1.dp, CyberAccent, RoundedCornerShape(20.dp)),
            title = {
                Text(
                    "IMPORT VLESS LINK",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = CyberAccent
                )
            },
            text = {
                Column {
                    Text(
                        "Paste a standard VLESS Link (WS or XHTTP) to decode and convert it into a fragmented custom configuration.",
                        fontSize = 11.sp,
                        color = CyberTextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = vlessLinkText,
                        onValueChange = {
                            vlessLinkText = it
                            isError = false
                        },
                        placeholder = { Text("vless://uuid@host:port?type=ws&path=...", fontSize = 10.sp, color = CyberTextSecondary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        textStyle = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberAccent,
                            unfocusedBorderColor = CyberSurfaceLight,
                            focusedContainerColor = CyberBg,
                            unfocusedContainerColor = CyberBg
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                    if (isError) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Invalid VLESS URL. Ensure it starts with vless:// and is properly formatted.",
                            color = CyberError,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val success = viewModel.importVlessLink(vlessLinkText)
                        if (success) {
                            showImportVlessDialog = false
                        } else {
                            isError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberAccent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Decode & Generate", color = CyberBg, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showImportVlessDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, CyberSurfaceLight, RoundedCornerShape(10.dp))
                ) {
                    Text("Cancel", color = Color.White, fontSize = 11.sp)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CyberSurface)
                .padding(5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("VLESS + WS", "VLESS + XHTTP").forEachIndexed { index, title ->
                val isSelected = subTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) CyberSurfaceLight else Color.Transparent)
                        .clickable {
                            subTab = index
                            viewModel.activeConfigType = if (index == 0) "WS" else "XHTTP"
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) CyberPrimary else CyberTextSecondary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Action Row for importing configurations
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showImportConfigDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .border(1.dp, CyberSurfaceLight, RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Input,
                        contentDescription = null,
                        tint = CyberPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Import JSON",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Button(
                onClick = { showImportVlessDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .border(1.dp, CyberSurfaceLight, RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        tint = CyberAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Import VLESS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BASE CONFIGURATION JSON",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberAccent,
                        fontFamily = FontFamily.Monospace
                    )

                    // Error indicator or Success
                    if (viewModel.jsonError != null) {
                        Text(
                            text = "Syntax Error",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberError,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberError.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    } else {
                        Text(
                            text = "Valid JSON",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberSuccess,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberSuccess.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = activeJson,
                    onValueChange = {
                        if (subTab == 0) viewModel.editedWsJson = it else viewModel.editedXhttpJson = it
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("config_json_input"),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = CyberTextPrimary
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberPrimary,
                        unfocusedBorderColor = CyberSurfaceLight,
                        focusedContainerColor = CyberBg,
                        unfocusedContainerColor = CyberBg
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                if (viewModel.jsonError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = viewModel.jsonError!!,
                        color = CyberError,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { viewModel.saveConfigurations() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(
                            brush = Brush.linearGradient(colors = listOf(CyberPrimary, CyberAccent)),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .testTag("save_configs_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Save,
                            contentDescription = null,
                            tint = CyberBg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Save & Verify Configuration",
                            color = CyberBg,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

// Visual Wrapper supporting styling text
private typealias TextStyle = androidx.compose.ui.text.TextStyle

@Composable
fun ParametersView(viewModel: TunerViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // SECTION A: DYNAMIC NODE CREDENTIALS FORM
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DYNAMIC NODE PARAMETERS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberAccent,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = viewModel.activeConfigType,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberPrimary,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberPrimary.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.extractParametersFromActiveJson() },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Text("Extract from JSON", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Button(
                            onClick = { viewModel.regenerateJsonFromForm() },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Text("Regenerate Config", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CyberBg)
                        }
                    }

                    HorizontalDivider(color = CyberSurfaceLight, thickness = 1.dp)

                    // Address and Port
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(2.5f)) {
                            Text("Server Address (IP / Domain)", fontSize = 10.sp, color = CyberTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = viewModel.nodeAddress,
                                onValueChange = { viewModel.nodeAddress = it },
                                textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column(modifier = Modifier.weight(1.5f)) {
                            Text("Server Port", fontSize = 10.sp, color = CyberTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = viewModel.nodePortInput,
                                onValueChange = { viewModel.nodePortInput = it },
                                textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // UUID / User ID
                    Column {
                        Text("UUID (User ID)", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.nodeUuid,
                            onValueChange = { viewModel.nodeUuid = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // SNI & Host
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TLS SNI (Server Name)", fontSize = 10.sp, color = CyberTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = viewModel.nodeSni,
                                onValueChange = { viewModel.nodeSni = it },
                                textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HTTP Host Header", fontSize = 10.sp, color = CyberTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = viewModel.nodeHost,
                                onValueChange = { viewModel.nodeHost = it },
                                textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Path
                    Column {
                        Text("WebSocket/XHTTP Transport Path", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.nodePath,
                            onValueChange = { viewModel.nodePath = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // SECTION B: CLEAN IP SCANNER & SELECTOR
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "CLEAN IP SCANNER (SENPAI SCANN ENGINE)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberPrimary,
                        fontFamily = FontFamily.Monospace
                    )

                    Text(
                        text = "Find, filter, and test the best clean IP addresses for bypassing network restrictions. Tested IPs will be merged in real-time with fragment combinations.",
                        fontSize = 10.sp,
                        color = CyberTextSecondary
                    )

                    Column {
                        Text("Target IPs to Scan (Comma-separated)", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.scannerIpsCsv,
                            onValueChange = { viewModel.scannerIpsCsv = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.startIpScan() },
                            enabled = !viewModel.isScanningIps,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberSuccess),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.5f).height(44.dp)
                        ) {
                            if (viewModel.isScanningIps) {
                                CircularProgressIndicator(color = CyberBg, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Scan Clean IPs", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberBg)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text("Clean IP Test Size", fontSize = 9.sp, color = CyberTextSecondary)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextButton(
                                    onClick = { if (viewModel.cleanIpsToTestCount > 1) viewModel.cleanIpsToTestCount-- },
                                    modifier = Modifier.size(24.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                ) {
                                    Text("-", color = CyberPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                Text(
                                    "${viewModel.cleanIpsToTestCount}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyberPrimary,
                                    fontFamily = FontFamily.Monospace
                                )
                                TextButton(
                                    onClick = { if (viewModel.cleanIpsToTestCount < 100) viewModel.cleanIpsToTestCount++ },
                                    modifier = Modifier.size(24.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                ) {
                                    Text("+", color = CyberPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        }
                    }

                    if (viewModel.isScanningIps) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Scanning progress...", fontSize = 10.sp, color = CyberTextSecondary)
                                Text("${(viewModel.scanProgress * 100).toInt()}%", fontSize = 10.sp, color = CyberPrimary, fontFamily = FontFamily.Monospace)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { viewModel.scanProgress },
                                color = CyberPrimary,
                                trackColor = CyberSurfaceLight,
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                            )
                        }
                    }

                    // Selected clean IPs input
                    Column {
                        Text("Active Selected Clean IPs to Bench (Comma-separated)", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.selectedCleanIpsCsv,
                            onValueChange = { viewModel.selectedCleanIpsCsv = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Select scanned IPs or enter manually", fontSize = 11.sp, color = CyberTextSecondary) }
                        )
                    }

                    if (viewModel.scannedIps.isNotEmpty()) {
                        Text(
                            text = "SCANNER RESULTS (WORKING ENDPOINTS SORTED)",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberAccent,
                            fontFamily = FontFamily.Monospace
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberBg)
                                .border(1.dp, CyberSurfaceLight, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                                .then(Modifier.verticalScroll(rememberScrollState()))
                        ) {
                            viewModel.scannedIps.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (item.success) {
                                                val selectedList = viewModel.selectedCleanIpsCsv
                                                    .split(",")
                                                    .map { it.trim() }
                                                    .filter { it.isNotEmpty() && it != item.ip }
                                                    .toMutableList()
                                                selectedList.add(0, item.ip)
                                                viewModel.selectedCleanIpsCsv = selectedList.take(5).joinToString(",")
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (item.success) CyberSuccess else CyberError)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            item.ip,
                                            fontSize = 11.sp,
                                            color = if (item.success) CyberTextPrimary else CyberTextSecondary,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    if (item.success) {
                                        Text(
                                            "${item.latencyMs.toInt()} ms",
                                            fontSize = 11.sp,
                                            color = if (item.latencyMs < 100) CyberSuccess else CyberWarning,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    } else {
                                        Text(
                                            "TIMEOUT",
                                            fontSize = 10.sp,
                                            color = CyberError,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mode Selection Card (Real OkHttp vs Simulator)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "REAL-WORLD NETWORK TESTING",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = CyberPrimary,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Sends actual fragmented TCP/TLS ClientHello packets directly to your nodes. Double-tested for 100% precision and stability.",
                                fontSize = 10.sp,
                                color = CyberTextSecondary
                            )
                        }
                        Switch(
                            checked = viewModel.isRealProxyMode,
                            onCheckedChange = { viewModel.isRealProxyMode = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyberBg,
                                checkedTrackColor = CyberPrimary,
                                uncheckedThumbColor = CyberTextSecondary,
                                uncheckedTrackColor = CyberSurfaceLight
                            ),
                            modifier = Modifier.testTag("real_mode_switch")
                        )
                    }

                    if (viewModel.isRealProxyMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberPrimary.copy(alpha = 0.1f))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "DOUBLE-HANDSHAKE ENGINE: ACTIVE (Socket Fragment Mode)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberPrimary,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Execution Tuning Parameters
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "INTERACTIVE BATCH PARAMETERS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberAccent,
                        fontFamily = FontFamily.Monospace
                    )

                    // 1. Instances count Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Test Instances (Size)", fontSize = 11.sp, color = CyberTextSecondary)
                            Text("${viewModel.instancesCount} configs", fontSize = 11.sp, color = CyberPrimary, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Slider(
                            value = viewModel.instancesCount.toFloat(),
                            onValueChange = { viewModel.instancesCount = it.toInt() },
                            valueRange = 2f..200f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = CyberPrimary,
                                activeTrackColor = CyberPrimary,
                                inactiveTrackColor = CyberSurfaceLight
                            )
                        )
                    }

                    // 2. Ping requests and Timeout row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ping Requests", fontSize = 11.sp, color = CyberTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = viewModel.pingRequestsCountInput,
                                onValueChange = { viewModel.pingRequestsCountInput = it },
                                textStyle = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Timeout (Seconds)", fontSize = 11.sp, color = CyberTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = viewModel.timeoutSecondsInput,
                                onValueChange = { viewModel.timeoutSecondsInput = it },
                                textStyle = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    // 3. Port and Max latency threshold row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Socks Port", fontSize = 11.sp, color = CyberTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = viewModel.proxyPortNumberInput,
                                onValueChange = { viewModel.proxyPortNumberInput = it },
                                textStyle = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Max Latency Limit", fontSize = 11.sp, color = CyberTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = viewModel.maxPingThresholdInput,
                                onValueChange = { viewModel.maxPingThresholdInput = it },
                                textStyle = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    // 4. Run Speedtest Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Perform Speed Benchmark", fontSize = 11.sp, color = CyberTextPrimary)
                            Text("Aborts if ping threshold is exceeded", fontSize = 9.sp, color = CyberTextSecondary)
                        }
                        Switch(
                            checked = viewModel.runSpeedTestEnabled,
                            onCheckedChange = { viewModel.runSpeedTestEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyberBg,
                                checkedTrackColor = CyberPrimary,
                                uncheckedThumbColor = CyberTextSecondary,
                                uncheckedTrackColor = CyberSurfaceLight
                            )
                        )
                    }
                }
            }
        }

        // Target URLs configuration
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "TESTING ENDPOINTS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberAccent,
                        fontFamily = FontFamily.Monospace
                    )

                    Column {
                        Text("Latency Ping Endpoint", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.pingTargetUrl,
                            onValueChange = { viewModel.pingTargetUrl = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Column {
                        Text("Download Speed Endpoint", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.speedTestTargetUrl,
                            onValueChange = { viewModel.speedTestTargetUrl = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }

        // Custom Fragment candidate lists
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CANDIDATE SEGMENT RANGES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberAccent,
                        fontFamily = FontFamily.Monospace
                    )

                    Column {
                        Text("Packets Options (Comma separated)", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.packetsOptionsCsv,
                            onValueChange = { viewModel.packetsOptionsCsv = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Column {
                        Text("Length Options (Comma separated)", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.lengthOptionsCsv,
                            onValueChange = { viewModel.lengthOptionsCsv = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Column {
                        Text("Interval Options (Comma separated)", fontSize = 10.sp, color = CyberTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = viewModel.intervalOptionsCsv,
                            onValueChange = { viewModel.intervalOptionsCsv = it },
                            textStyle = TextStyle(fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberSurfaceLight),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }

        // Spacer to bottom
        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun BenchmarkRunnerView(
    viewModel: TunerViewModel,
    isTesting: Boolean,
    activeResults: List<BenchmarkHistory>,
    topWSResults: List<BenchmarkHistory>,
    topXHTTPResults: List<BenchmarkHistory>
) {
    val showTopTen = activeResults.isEmpty() && !isTesting
    val topTenResults = if (viewModel.activeConfigType == "WS") topWSResults else topXHTTPResults

    Column(modifier = Modifier.fillMaxSize()) {
        // Runner Dashboard Hero
        Card(
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PROFILE: ${viewModel.activeConfigType} CONNECT",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = CyberPrimary,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Target: ${viewModel.pingTargetUrl}",
                            fontSize = 9.sp,
                            color = CyberTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (viewModel.isRealProxyMode) CyberSuccess.copy(alpha = 0.15f) else CyberAccent.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (viewModel.isRealProxyMode) "REAL MODE" else "SIMULATED",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (viewModel.isRealProxyMode) CyberSuccess else CyberAccent,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                HorizontalDivider(color = CyberSurfaceLight, thickness = 1.dp)

                if (isTesting) {
                    CircularProgressIndicator(
                        color = CyberPrimary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Finding optimal DPI fragmentation parameters...",
                        fontSize = 11.sp,
                        color = CyberTextPrimary,
                        fontFamily = FontFamily.Monospace
                    )
                }

                val buttonGradient = if (isTesting) {
                    Brush.linearGradient(colors = listOf(CyberError, Color(0xFFC53030)))
                } else {
                    Brush.linearGradient(colors = listOf(CyberPrimary, CyberAccent))
                }
                Button(
                    onClick = {
                        if (isTesting) viewModel.stopBatchTest() else viewModel.startBatchTest()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(
                            brush = buttonGradient,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .testTag(if (isTesting) "stop_benchmark_button" else "start_benchmark_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isTesting) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = CyberBg,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isTesting) "ABORT BENCHMARK RUN" else "LAUNCH BATCH OPTIMIZER",
                            color = CyberBg,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Results Section Title
        Text(
            text = if (showTopTen) "TOP 10 TUNED FRAGMENTS (BEST PERFORMING)" else "LIVE INSTANCE LOGS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CyberAccent,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Custom Table Headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberSurface, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .border(1.dp, CyberSurfaceLight, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Instance / Combos", modifier = Modifier.weight(2.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CyberTextSecondary, fontFamily = FontFamily.Monospace)
            Text("Avg Latency", modifier = Modifier.weight(1.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CyberTextSecondary, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center)
            Text("DL Speed", modifier = Modifier.weight(1.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CyberTextSecondary, fontFamily = FontFamily.Monospace, textAlign = TextAlign.End)
        }

        // Scrollable logs list
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(CyberSurface)
                .border(1.dp, CyberSurfaceLight, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
        ) {
            val displayList = if (showTopTen) {
                topTenResults
            } else {
                activeResults.sortedWith(
                    compareByDescending<BenchmarkHistory> { it.success }
                        .thenByDescending { it.speedMbps }
                        .thenBy { if (it.avgPingMs > 0) it.avgPingMs else Double.MAX_VALUE }
                )
            }

            if (displayList.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = CyberSurfaceLight,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isTesting) "Waiting for first results..." else "No benchmarks recorded yet.",
                        fontSize = 11.sp,
                        color = CyberTextSecondary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(displayList) { item ->
                        ResultRowItem(
                            item = item,
                            onClick = { viewModel.showResultDetails(item) }
                        )
                        HorizontalDivider(color = CyberSurfaceLight.copy(alpha = 0.5f), thickness = 0.5.dp)
                    }
                }
            }
        }


    }
}

@Composable
fun ResultRowItem(item: BenchmarkHistory, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Combo column
        Column(modifier = Modifier.weight(2.5f)) {
            Text(
                text = "${item.packets} | ${item.length} | ${item.interval}",
                fontSize = 12.sp,
                color = CyberTextPrimary,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitleText = if (item.ipAddress.isNotEmpty()) {
                "IP: ${item.ipAddress} • ${item.profileType}"
            } else {
                "Target profile: ${item.profileType}"
            }
            Text(
                text = subtitleText,
                fontSize = 9.sp,
                color = CyberPrimary,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.SansSerif
            )
        }

        // Avg Latency column
        Box(
            modifier = Modifier.weight(1.5f),
            contentAlignment = Alignment.Center
        ) {
            if (!item.success) {
                Text(
                    text = "BLOCK / FAIL",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberError,
                    fontFamily = FontFamily.Monospace
                )
            } else {
                Text(
                    text = "${item.avgPingMs.toInt()} ms",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (item.avgPingMs < 120) CyberSuccess else CyberWarning,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Speed column
        Column(
            modifier = Modifier.weight(1.5f),
            horizontalAlignment = Alignment.End
        ) {
            if (item.success && item.speedMbps > 0) {
                Text(
                    text = "${item.speedMbps} Mbps",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberPrimary,
                    fontFamily = FontFamily.Monospace
                )
            } else {
                Text(
                    text = item.skipReason ?: "N/A",
                    fontSize = 9.sp,
                    color = CyberTextSecondary,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ExportConfigDialog(
    viewModel: TunerViewModel,
    result: BenchmarkHistory
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = { viewModel.showResultDialog = false },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .border(1.dp, CyberSurfaceLight, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0F1219)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Dialog Title Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TUNED CONFIG GENERATED",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = CyberPrimary,
                            fontFamily = FontFamily.Monospace
                        )
                        val suffix = if (result.ipAddress.isNotEmpty()) " address=${result.ipAddress}" else ""
                        Text(
                            text = "Fragment: packets=${result.packets} length=${result.length} interval=${result.interval}$suffix",
                            fontSize = 10.sp,
                            color = CyberTextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CyberSuccess.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Done,
                                contentDescription = null,
                                tint = CyberSuccess,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "OPT",
                                color = CyberSuccess,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                HorizontalDivider(color = CyberSurfaceLight, thickness = 1.dp)

                // Render optimized JSON field
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Generated config.json file:",
                            fontSize = 11.sp,
                            color = CyberAccent,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Copy to clipboard to import in Client",
                            fontSize = 9.sp,
                            color = CyberTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = viewModel.generatedConfigJson,
                        onValueChange = { viewModel.generatedConfigJson = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        readOnly = false,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = CyberTextPrimary
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberPrimary,
                            unfocusedBorderColor = CyberSurfaceLight,
                            focusedContainerColor = CyberBg,
                            unfocusedContainerColor = CyberBg
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Interactive Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Copy Config Button
                    Button(
                        onClick = { viewModel.copyConfigToClipboard() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .background(
                                brush = Brush.linearGradient(colors = listOf(CyberPrimary, CyberPrimary.copy(alpha = 0.8f))),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .testTag("copy_tuned_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = CyberBg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Config", color = CyberBg, fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    // Share Config Button
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, viewModel.generatedConfigJson)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share Tuned Xray Config")
                            context.startActivity(shareIntent)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(width = 54.dp, height = 44.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberPrimary),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyberSurfaceLight)
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Share",
                            tint = CyberPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Apply parameters permanently to the active configuration
                Button(
                    onClick = { viewModel.applyParametersToActiveConfig() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            brush = Brush.linearGradient(colors = listOf(CyberAccent, CyberAccent.copy(alpha = 0.8f))),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("apply_tuned_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Done,
                            contentDescription = null,
                            tint = CyberBg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Inject Permanently into Base Editor",
                            color = CyberBg,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }

                // Close Button
                TextButton(
                    onClick = { viewModel.showResultDialog = false },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        "Close Window",
                        color = CyberTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
fun HandshakeMonitorView(viewModel: TunerViewModel) {
    val consoleLogs by viewModel.consoleLogs.collectAsState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "DIAGNOSTIC HANDSHAKE MONITOR",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = CyberPrimary,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Live socket logging of fragmented TCP/TLS handshakes",
                    fontSize = 10.sp,
                    color = CyberTextSecondary
                )
            }
            
            // Clear console button
            IconButton(
                onClick = { viewModel.clearConsoleLogs() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CyberSurfaceLight)
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Clear Logs",
                    tint = CyberPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(10.dp))
        
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF020617)), // ultra-dark obsidian bg
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, CyberPrimary.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val consoleListState = rememberLazyListState()
                LaunchedEffect(consoleLogs.size) {
                    if (consoleLogs.isNotEmpty()) {
                        consoleListState.animateScrollToItem(consoleLogs.size - 1)
                    }
                }
                
                if (consoleLogs.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = null,
                            tint = CyberPrimary.copy(alpha = 0.2f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Console is silent. Start a benchmark to capture handshakes.",
                            fontSize = 11.sp,
                            color = CyberTextSecondary,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = consoleListState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(consoleLogs) { log ->
                            Text(
                                text = log,
                                fontSize = 9.sp,
                                color = if (log.contains("FAIL") || log.contains("error") || log.contains("Error") || log.contains("failed")) CyberError 
                                        else if (log.contains("SUCCESS") || log.contains("SUCCESS:") || log.contains("completed successfully") || log.contains("succeeded")) CyberSuccess 
                                        else if (log.contains("Attempt") || log.contains("INSTANCE")) CyberPrimary
                                        else CyberTextSecondary,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 1.5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
