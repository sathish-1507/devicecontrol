package com.example

import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * In-memory Activity Log item for recording policy events.
 */
data class ActivityLogEntry(
    val timestamp: String,
    val message: String,
    val isError: Boolean = false,
    val isSuccess: Boolean = false
)

class MainActivity : ComponentActivity() {

    // Activity launcher for Device Admin activation intent fallback
    private val adminEnableLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { _ ->
            // Trigger refresh on return
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_scaffold"),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    DeviceControlMainScreen(
                        modifier = Modifier.padding(innerPadding),
                        onRequestEnableAdmin = {
                            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                putExtra(
                                    DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                                    CameraPolicyManager.getAdminComponent(this@MainActivity)
                                )
                                putExtra(
                                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                    "Activating Device Admin enables testing device-wide camera restrictions."
                                )
                            }
                            adminEnableLauncher.launch(intent)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceControlMainScreen(
    modifier: Modifier = Modifier,
    onRequestEnableAdmin: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val fullTimeFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Camera Control, 1: Device Setup
    var isProcessing by remember { mutableStateOf(false) }
    var activeOperation by remember { mutableStateOf<String?>(null) }

    var policyInfo by remember { mutableStateOf(CameraPolicyManager.getDeviceInfo(context)) }
    var lastUpdatedText by remember { mutableStateOf(fullTimeFormatter.format(Date())) }

    val logs = remember { mutableStateListOf<ActivityLogEntry>() }

    fun addLog(msg: String, isError: Boolean = false, isSuccess: Boolean = false) {
        val ts = timeFormatter.format(Date())
        logs.add(ActivityLogEntry(timestamp = ts, message = msg, isError = isError, isSuccess = isSuccess))
    }

    // Initialize state on launch
    LaunchedEffect(Unit) {
        addLog("Application started")
        val isOwner = CameraPolicyManager.isDeviceOwner(context)
        if (isOwner) {
            addLog("Device Owner detected: ACTIVE", isSuccess = true)
        } else {
            addLog("Device Owner detected: NOT CONFIGURED", isError = true)
        }
        val isAdmin = CameraPolicyManager.isAdminActive(context)
        addLog("Device Admin status: ${if (isAdmin) "ACTIVE" else "NOT ACTIVE"}")
        val isBlocked = CameraPolicyManager.isCameraBlocked(context)
        addLog("Camera policy verified: ${if (isBlocked) "BLOCKED" else "AVAILABLE"}")
        policyInfo = CameraPolicyManager.getDeviceInfo(context)
        lastUpdatedText = fullTimeFormatter.format(Date())
    }

    fun refreshStatus() {
        policyInfo = CameraPolicyManager.getDeviceInfo(context)
        lastUpdatedText = fullTimeFormatter.format(Date())
    }

    // Dialog state for Test Camera result
    var cameraTestDialogData by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showSetupRequiredDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        // App Top Bar
        Surface(
            color = Color.White,
            tonalElevation = 1.dp,
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0D47A1).copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "App Logo",
                            tint = Color(0xFF0D47A1),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Device Control POC",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                fontSize = 18.sp
                            )
                        )
                        Text(
                            text = "Android Enterprise DPC",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF64748B),
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                // Tab Switcher Pills
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(3.dp)
                ) {
                    TabPill(
                        text = "Control",
                        selected = selectedTab == 0,
                        testTag = "camera_control_tab",
                        onClick = { selectedTab = 0 }
                    )
                    TabPill(
                        text = "Setup",
                        selected = selectedTab == 1,
                        testTag = "device_setup_tab",
                        onClick = { selectedTab = 1 }
                    )
                }
            }
        }

        // Tab Content
        if (selectedTab == 0) {
            // Camera Control Screen
            CameraControlContent(
                policyInfo = policyInfo,
                lastUpdatedText = lastUpdatedText,
                isProcessing = isProcessing,
                activeOperation = activeOperation,
                logs = logs,
                onBlockCamera = {
                    if (isProcessing) return@CameraControlContent
                    if (!policyInfo.isDeviceOwner && !policyInfo.isAdminActive) {
                        showSetupRequiredDialog = true
                        addLog("Block camera rejected: Device Owner / Admin setup required", isError = true)
                        return@CameraControlContent
                    }
                    coroutineScope.launch {
                        isProcessing = true
                        activeOperation = "block"
                        addLog("Block camera requested")
                        delay(250)
                        val result = CameraPolicyManager.blockCamera(context)
                        if (result.success) {
                            addLog("Camera policy applied", isSuccess = true)
                        } else {
                            addLog("Policy failure: ${result.message}", isError = true)
                        }
                        refreshStatus()
                        addLog("Camera policy verified: ${if (policyInfo.isCameraBlocked) "BLOCKED" else "AVAILABLE"}",
                            isError = !policyInfo.isCameraBlocked)
                        isProcessing = false
                        activeOperation = null
                        Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                    }
                },
                onUnblockCamera = {
                    if (isProcessing) return@CameraControlContent
                    if (!policyInfo.isDeviceOwner && !policyInfo.isAdminActive) {
                        showSetupRequiredDialog = true
                        addLog("Unblock camera rejected: Device Owner / Admin setup required", isError = true)
                        return@CameraControlContent
                    }
                    coroutineScope.launch {
                        isProcessing = true
                        activeOperation = "unblock"
                        addLog("Unblock camera requested")
                        delay(250)
                        val result = CameraPolicyManager.unblockCamera(context)
                        if (result.success) {
                            addLog("Camera policy removed", isSuccess = true)
                        } else {
                            addLog("Policy removal failure: ${result.message}", isError = true)
                        }
                        refreshStatus()
                        addLog("Camera policy verified: ${if (policyInfo.isCameraBlocked) "BLOCKED" else "AVAILABLE"}",
                            isSuccess = !policyInfo.isCameraBlocked)
                        isProcessing = false
                        activeOperation = null
                        Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                    }
                },
                onRefresh = {
                    if (isProcessing) return@CameraControlContent
                    coroutineScope.launch {
                        isProcessing = true
                        activeOperation = "refresh"
                        addLog("Status refresh requested")
                        delay(200)
                        refreshStatus()
                        addLog("Camera policy verified: ${if (policyInfo.isCameraBlocked) "BLOCKED" else "AVAILABLE"}",
                            isSuccess = !policyInfo.isCameraBlocked)
                        isProcessing = false
                        activeOperation = null
                    }
                },
                onTestCamera = {
                    if (policyInfo.isCameraBlocked) {
                        cameraTestDialogData = Pair(
                            false,
                            "Camera is disabled by organization policy.\n\n" +
                                    "Android's DevicePolicyManager rejects hardware camera initialization system-wide. " +
                                    "Front and rear camera sensors cannot be accessed by any app."
                        )
                    } else {
                        // Test camera hardware via CameraManager
                        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                        try {
                            val cameraIds = cm.cameraIdList
                            val count = cameraIds.size
                            cameraTestDialogData = Pair(
                                true,
                                "Device policy permits camera access.\n\n" +
                                        "Detected $count camera sensor(s) on device: ${cameraIds.joinToString(", ")}.\n" +
                                        "Hardware is unlocked and accessible to applications."
                            )
                        } catch (e: Exception) {
                            cameraTestDialogData = Pair(
                                true,
                                "Camera policy is ALLOWED, but encountered an error querying camera hardware: ${e.localizedMessage}"
                            )
                        }
                    }
                },
                onNavigateToSetup = { selectedTab = 1 },
                onClearLogs = {
                    logs.clear()
                    addLog("Log cleared")
                }
            )
        } else {
            // Device Setup Screen
            DeviceSetupContent(
                packageName = policyInfo.packageName,
                receiverClass = policyInfo.adminComponent,
                isDeviceOwner = policyInfo.isDeviceOwner,
                isAdminActive = policyInfo.isAdminActive,
                onRequestEnableAdmin = onRequestEnableAdmin
            )
        }
    }

    // Dialog: Camera Test Result
    cameraTestDialogData?.let { (allowed, message) ->
        AlertDialog(
            onDismissRequest = { cameraTestDialogData = null },
            icon = {
                Icon(
                    imageVector = if (allowed) Icons.Default.CheckCircle else Icons.Default.Block,
                    contentDescription = null,
                    tint = if (allowed) Color(0xFF2E7D32) else Color(0xFFC62828),
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = if (allowed) "Camera Available" else "Camera Disabled",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = message, textAlign = TextAlign.Center)
            },
            confirmButton = {
                TextButton(
                    onClick = { cameraTestDialogData = null },
                    modifier = Modifier.testTag("camera_test_dialog_close")
                ) {
                    Text("Close")
                }
            }
        )
    }

    // Dialog: Setup Required
    if (showSetupRequiredDialog) {
        AlertDialog(
            onDismissRequest = { showSetupRequiredDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFE65100),
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(text = "Device Owner Setup Required", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Device Owner setup is required to enforce device-wide camera restrictions.\n\n" +
                            "A normal Android app cannot disable device-wide cameras without enterprise management privileges.",
                    textAlign = TextAlign.Start
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSetupRequiredDialog = false
                        selectedTab = 1
                    }
                ) {
                    Text("View Setup Instructions")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetupRequiredDialog = false }) {
                    Text("Dismiss")
                }
            }
        )
    }
}

@Composable
fun TabPill(
    text: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Color(0xFF0D47A1) else Color.Transparent,
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color(0xFF64748B),
                fontSize = 12.sp
            ),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun CameraControlContent(
    policyInfo: DevicePolicyInfo,
    lastUpdatedText: String,
    isProcessing: Boolean,
    activeOperation: String?,
    logs: List<ActivityLogEntry>,
    onBlockCamera: () -> Unit,
    onUnblockCamera: () -> Unit,
    onRefresh: () -> Unit,
    onTestCamera: () -> Unit,
    onNavigateToSetup: () -> Unit,
    onClearLogs: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 4: Device Management Status Card
        DeviceManagementStatusCard(
            policyInfo = policyInfo,
            lastUpdatedText = lastUpdatedText,
            onSetupClick = onNavigateToSetup
        )

        // Section 5: Main Camera Control Card
        MainCameraControlCard(
            isCameraBlocked = policyInfo.isCameraBlocked,
            isProcessing = isProcessing,
            activeOperation = activeOperation,
            onBlockCamera = onBlockCamera,
            onUnblockCamera = onUnblockCamera,
            onRefresh = onRefresh,
            onTestCamera = onTestCamera
        )

        // Section 14: External App Testing Checklist Card
        ExternalAppTestingCard()

        // Section 15: Activity Log Card
        ActivityLogCard(
            logs = logs,
            onClearLogs = onClearLogs
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun DeviceManagementStatusCard(
    policyInfo: DevicePolicyInfo,
    lastUpdatedText: String,
    onSetupClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE2E8F0))),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("device_status_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0D47A1).copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFF0D47A1),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Device Management Status",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B),
                            fontSize = 16.sp
                        )
                    )
                }

                if (!policyInfo.isDeviceOwner) {
                    TextButton(
                        onClick = onSetupClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("setup_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Setup",
                            color = Color(0xFFE65100),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(14.dp))

            // Device Owner row
            StatusBadgeRow(
                label = "Device Owner",
                isActive = policyInfo.isDeviceOwner,
                activeText = "ACTIVE",
                inactiveText = "NOT ACTIVE",
                activeColor = Color(0xFF2E7D32),
                inactiveColor = Color(0xFFE65100),
                icon = if (policyInfo.isDeviceOwner) Icons.Default.CheckCircle else Icons.Default.Warning
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Device Admin row
            StatusBadgeRow(
                label = "Device Admin",
                isActive = policyInfo.isAdminActive,
                activeText = "ACTIVE",
                inactiveText = "NOT ACTIVE",
                activeColor = Color(0xFF2E7D32),
                inactiveColor = Color(0xFFE65100),
                icon = if (policyInfo.isAdminActive) Icons.Default.VerifiedUser else Icons.Outlined.GppMaybe
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Camera Policy row
            StatusBadgeRow(
                label = "Camera Policy",
                isActive = !policyInfo.isCameraBlocked,
                activeText = "ALLOWED",
                inactiveText = "BLOCKED",
                activeColor = Color(0xFF2E7D32),
                inactiveColor = Color(0xFFC62828),
                icon = if (policyInfo.isCameraBlocked) Icons.Default.VideocamOff else Icons.Default.Videocam
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(12.dp))

            // Device metadata
            InfoRow(
                icon = Icons.Outlined.Smartphone,
                label = "Device",
                value = "${policyInfo.deviceManufacturer} ${policyInfo.deviceModel} (Android ${policyInfo.androidVersion})"
            )

            Spacer(modifier = Modifier.height(8.dp))

            InfoRow(
                icon = Icons.Outlined.Schedule,
                label = "Last Policy Update",
                value = lastUpdatedText
            )
        }
    }
}

@Composable
fun StatusBadgeRow(
    label: String,
    isActive: Boolean,
    activeText: String,
    inactiveText: String,
    activeColor: Color,
    inactiveColor: Color,
    icon: ImageVector
) {
    val color = if (isActive) activeColor else inactiveColor
    val text = if (isActive) activeText else inactiveText

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                color = Color(0xFF64748B)
            )
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = color.copy(alpha = 0.12f),
            border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = color,
                        letterSpacing = 0.5.sp
                    )
                )
            }
        }
    }
}

@Composable
fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B))
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF334155)
            ),
            textAlign = TextAlign.End,
            maxLines = 1
        )
    }
}

@Composable
fun MainCameraControlCard(
    isCameraBlocked: Boolean,
    isProcessing: Boolean,
    activeOperation: String?,
    onBlockCamera: () -> Unit,
    onUnblockCamera: () -> Unit,
    onRefresh: () -> Unit,
    onTestCamera: () -> Unit
) {
    val statusColor = if (isCameraBlocked) Color(0xFFC62828) else Color(0xFF2E7D32)
    val statusBg = if (isCameraBlocked) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(
            width = 1.5.dp,
            brush = androidx.compose.ui.graphics.SolidColor(if (isCameraBlocked) Color(0xFFFFCDD2) else Color(0xFFC8E6C9))
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("camera_control_card")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Camera",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1E293B)
                    )
                )

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = statusBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCameraBlocked) "🔴 BLOCKED" else "🟢 AVAILABLE",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Big visual banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = statusBg.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 22.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (isCameraBlocked) Icons.Default.NoPhotography else Icons.Default.PhotoCamera,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isCameraBlocked)
                            "Camera access is completely disabled by device policy."
                        else
                            "Camera access is allowed by device policy.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Main Action Buttons (BLOCK / UNBLOCK)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // BLOCK CAMERA
                Button(
                    onClick = onBlockCamera,
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC62828),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFFEF9A9A)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("block_camera_button")
                ) {
                    if (isProcessing && activeOperation == "block") {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "BLOCK CAMERA",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                // UNBLOCK CAMERA
                Button(
                    onClick = onUnblockCamera,
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1565C0),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF90CAF9)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("unblock_camera_button")
                ) {
                    if (isProcessing && activeOperation == "unblock") {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "UNBLOCK CAMERA",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary Action Buttons (REFRESH / TEST)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF334155)),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFCBD5E1))),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("refresh_status_button")
                ) {
                    if (isProcessing && activeOperation == "refresh") {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "REFRESH STATUS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onTestCamera,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFE2E8F0),
                        contentColor = Color(0xFF1E293B)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("test_camera_button")
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "TEST CAMERA",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
fun ExternalAppTestingCard() {
    val verificationItems = remember {
        mutableStateListOf(
            "Default Camera App" to false,
            "WhatsApp" to false,
            "Instagram" to false,
            "Chrome / Web Camera" to false,
            "QR Scanner App" to false,
            "Video Call App (Meet/Zoom)" to false,
            "Other Camera Apps" to false
        )
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE2E8F0))),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("external_app_testing_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0284C7).copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ListAlt,
                        contentDescription = null,
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "External App Verification",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B),
                            fontSize = 16.sp
                        )
                    )
                    Text(
                        text = "After blocking, manually verify camera access in target apps",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF64748B),
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(8.dp))

            verificationItems.forEachIndexed { index, (appName, checked) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                verificationItems[index] = appName to isChecked
                            },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0D47A1)),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = if (checked) Color(0xFF94A3B8) else Color(0xFF334155),
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                            )
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = "TEST",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF475569),
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityLogCard(
    logs: List<ActivityLogEntry>,
    onClearLogs: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE2E8F0))),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_log_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF64748B).copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = null,
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Policy Activity Log",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B),
                            fontSize = 16.sp
                        )
                    )
                }

                TextButton(
                    onClick = onClearLogs,
                    enabled = logs.isNotEmpty(),
                    modifier = Modifier.testTag("clear_logs_button")
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(12.dp))

            if (logs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No policy events recorded yet",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A))
                        .padding(14.dp)
                ) {
                    LazyColumn(
                        reverseLayout = true,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(logs.reversed()) { entry ->
                            val textColor = when {
                                entry.isError -> Color(0xFFFF8A80)
                                entry.isSuccess -> Color(0xFFB9F6CA)
                                else -> Color(0xFFE2E8F0)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = entry.timestamp,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = " — ",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = Color(0xFF475569)
                                    )
                                )
                                Text(
                                    text = entry.message,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = textColor
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceSetupContent(
    packageName: String,
    receiverClass: String,
    isDeviceOwner: Boolean,
    isAdminActive: Boolean,
    onRequestEnableAdmin: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val fullAdminComponent = "$packageName/com.example.CameraAdminReceiver"
    val adbCommand = "adb shell dpm set-device-owner $fullAdminComponent"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Notice banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
            border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFF90CAF9))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF0D47A1),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "This POC utilizes Android's DevicePolicyManager to enforce device-wide camera blocking. " +
                            "Installing the application normally does NOT grant Device Owner authority. " +
                            "Follow the provisioning steps below on your Android test phone.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF0D47A1),
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }

        // Quick Activate Device Admin fallback
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE2E8F0))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color(0xFF0D47A1))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Device Administrator Activation",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "If testing without ADB, you can activate the application as a Device Administrator directly through Android Settings.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), lineHeight = 18.sp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onRequestEnableAdmin,
                    enabled = !isAdminActive,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D47A1)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("activate_admin_button")
                ) {
                    Icon(
                        imageVector = if (isAdminActive) Icons.Default.Check else Icons.Default.Launch,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = if (isAdminActive) "DEVICE ADMIN IS ACTIVE" else "ACTIVATE DEVICE ADMIN IN SETTINGS")
                }
            }
        }

        // Prerequisites & Workflow (Section 17)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE2E8F0))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FormatListNumbered, contentDescription = null, tint = Color(0xFF0D47A1))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "POC Prerequisites & Workflow",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9))
                Spacer(modifier = Modifier.height(14.dp))

                listOf(
                    "1" to "Use a dedicated Android test device.",
                    "2" to "Back up anything important before changing enterprise-management state.",
                    "3" to "Configure the application for Device Owner / DPC testing using the ADB command below.",
                    "4" to "Verify Device Owner status shows ACTIVE inside the application.",
                    "5" to "Test BLOCK CAMERA and observe status change.",
                    "6" to "Test other applications (Camera app, WhatsApp, Chrome, QR scanner).",
                    "7" to "Restore camera by tapping UNBLOCK CAMERA.",
                    "8" to "Remove/reset the test management configuration when finished."
                ).forEach { (num, text) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE2E8F0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = num,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF334155)
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF334155),
                                lineHeight = 18.sp
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Development ADB Command (Section 18)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE2E8F0))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = Color(0xFF0D47A1))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Development ADB Provisioning",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Connect test device with USB debugging enabled, then execute:",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B))
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F172A))
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = adbCommand,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("ADB Command", adbCommand)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Command copied to clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color(0xFF475569))),
                            modifier = Modifier.align(Alignment.End).testTag("copy_adb_command_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Command", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Prerequisites & Failure Prevention:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Remove all user accounts from Android Settings > Accounts (Google, WhatsApp, etc.) before running the command.\n" +
                            "• Ensure no multi-user profiles or existing work profiles exist on the device.\n" +
                            "• If you receive 'java.lang.IllegalStateException: Not allowed to set the device owner because there are already some accounts on the device', remove the accounts or factory reset.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF475569), lineHeight = 18.sp)
                )
            }
        }

        // Architecture & HRMS Camera Scenario (Section 20 & 21)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE2E8F0))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Business, contentDescription = null, tint = Color(0xFF0D47A1))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "HRMS Camera & Architecture Note",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Important Android Security Fact:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "When DevicePolicyManager.setCameraDisabled is set to true, Android restricts camera access at the OS HAL level across ALL apps — including the DPC/HRMS app itself.\n\n" +
                            "We do not make false claims that our application can bypass this global policy. App-specific camera allowlisting requires vendor-specific enterprise SDKs (such as Samsung Knox) or Work Profile container segregation.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF475569), lineHeight = 18.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}
