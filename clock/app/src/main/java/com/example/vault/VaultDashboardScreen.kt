package com.example.vault

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.admin.ClockDeviceAdminReceiver
import com.example.security.SecurityPrefs
import com.example.ui.theme.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun VaultDashboardScreen(
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Room Database Setup
    val db = remember { androidx.room.Room.databaseBuilder(context, VaultDatabase::class.java, "vault.db").build() }
    val dao = db.securedFileDao()
    val vaultManager = remember { VaultManager(context) }
    val securityPrefs = remember { SecurityPrefs(context) }

    val fileListState = dao.getAllSecuredFiles().collectAsState(initial = emptyList())
    // Tab selector options
    var currentSubTab by remember { mutableStateOf("Photos/Videos") } // "Photos/Videos", "App Lock", "Intruders", "Settings"
    
    var activeViewerFile by remember { mutableStateOf<SecuredFile?>(null) }
    var captureModeTriggered by remember { mutableStateOf(false) }

    if (captureModeTriggered) {
        SecureCameraScreen(
            onPhotoCaptured = { bytes ->
                scope.launch {
                    val savedName = vaultManager.saveEncryptedFile(bytes, "_photo")
                    val fileRecord = SecuredFile(
                        encryptedName = savedName,
                        fileType = "photo"
                    )
                    dao.insertSecuredFile(fileRecord)
                    captureModeTriggered = false
                }
            },
            onClose = { captureModeTriggered = false }
        )
    } else if (activeViewerFile != null) {
        SecureImageViewerScreen(
            encryptedName = activeViewerFile!!.encryptedName,
            onClose = { activeViewerFile = null }
        )
    } else {
        Scaffold(
            bottomBar = {
                // Highly Polished Navigation Bar matching swiss high-contrast Cyber theme
                NavigationBar(
                    containerColor = DarkGrey80,
                    contentColor = SlateText,
                    tonalElevation = 12.dp,
                    modifier = Modifier
                        .border(1.dp, BorderGrey, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .height(84.dp)
                ) {
                    NavigationBarItem(
                        selected = currentSubTab == "Photos/Videos",
                        onClick = { currentSubTab = "Photos/Videos" },
                        icon = { Icon(imageVector = Icons.Default.FolderOpen, contentDescription = "Vault Items", modifier = Modifier.size(24.dp)) },
                        label = { Text("Secured Files", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyberCyan,
                            selectedTextColor = CyberCyan,
                            unselectedIconColor = MutedText,
                            unselectedTextColor = MutedText,
                            indicatorColor = Color(0xFF0F1E24)
                        )
                    )
                    NavigationBarItem(
                        selected = currentSubTab == "App Lock",
                        onClick = { currentSubTab = "App Lock" },
                        icon = { Icon(imageVector = Icons.Default.AppBlocking, contentDescription = "Lock External Apps", modifier = Modifier.size(24.dp)) },
                        label = { Text("Shield Engine", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyberCyan,
                            selectedTextColor = CyberCyan,
                            unselectedIconColor = MutedText,
                            unselectedTextColor = MutedText,
                            indicatorColor = Color(0xFF0F1E24)
                        )
                    )
                    NavigationBarItem(
                        selected = currentSubTab == "Intruders",
                        onClick = { currentSubTab = "Intruders" },
                        icon = { Icon(imageVector = Icons.Default.CameraFront, contentDescription = "Intruder Shots", modifier = Modifier.size(24.dp)) },
                        label = { Text("Intruder Logs", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyberCyan,
                            selectedTextColor = CyberCyan,
                            unselectedIconColor = MutedText,
                            unselectedTextColor = MutedText,
                            indicatorColor = Color(0xFF0F1E24)
                        )
                    )
                    NavigationBarItem(
                        selected = currentSubTab == "Settings",
                        onClick = { currentSubTab = "Settings" },
                        icon = { Icon(imageVector = Icons.Default.Tune, contentDescription = "Configuration", modifier = Modifier.size(24.dp)) },
                        label = { Text("Config", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyberCyan,
                            selectedTextColor = CyberCyan,
                            unselectedIconColor = MutedText,
                            unselectedTextColor = MutedText,
                            indicatorColor = Color(0xFF0F1E24)
                        )
                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CyberBlack)
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                // Dashboard Header Redesign
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SECURE CORE",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = CyberCyan,
                            letterSpacing = 2.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Sandboxed local client isolation node",
                            fontSize = 11.sp,
                            color = MutedText,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .background(CardGrey, CircleShape)
                            .border(1.dp, BorderGrey, CircleShape)
                            .size(46.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = "Lock Vault", tint = CyberMagenta)
                    }
                }

                Divider(color = BorderGrey, thickness = 1.dp)

                Spacer(modifier = Modifier.height(16.dp))

                when (currentSubTab) {
                    "Photos/Videos" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Secured Media Storage",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SlateText
                            )

                            Button(
                                onClick = { captureModeTriggered = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberCyan,
                                    contentColor = CyberBlack
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.CameraAlt, contentDescription = "Capture", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Secure Lens", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Gorgeous Security Telemetry Overview Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                                .border(1.dp, CyberCyan.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                            colors = CardDefaults.cardColors(containerColor = CardGrey)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(CyberTeal, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "VAULT DIAGNOSTICS: ACTIVE",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = CyberTeal,
                                            fontFamily = FontFamily.Monospace,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                    
                                    Text(
                                        text = "AES-256 GCM",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyberCyan,
                                        modifier = Modifier
                                            .background(Color(0xFF0C2533), RoundedCornerShape(4.dp))
                                            .border(1.dp, CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Telemetry Metric 1: Files
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "SANDBOXED MEDIA", fontSize = 9.sp, color = MutedText, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${fileListState.value.filter { it.fileType == "photo" }.size} Files",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    
                                    // Telemetry Metric 2: Intrusion traps
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "INTRUDER LOGS", fontSize = 9.sp, color = MutedText, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${fileListState.value.filter { it.fileType == "intruder" }.size} Logs",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (fileListState.value.filter { it.fileType == "intruder" }.isNotEmpty()) CyberMagenta else Color.White,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    
                                    // Telemetry Metric 3: App Lock Shield
                                    val lockedCountPref = securityPrefs.lockedPackages.collectAsState(initial = emptySet())
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "SHIELDED APPS", fontSize = 9.sp, color = MutedText, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${lockedCountPref.value.size} Apps",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CyberCyan,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Filter out normal files vs intruder selfies
                        val securePhotos = fileListState.value.filter { it.fileType == "photo" }
                        
                        if (securePhotos.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(CardGrey, RoundedCornerShape(16.dp))
                                    .border(1.dp, BorderGrey, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = "Empty",
                                        tint = MutedText,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Storage sandbox is empty.",
                                        color = SlateText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Snap a photo using high-encryption Secure Lens above to safely store inside this device.",
                                        color = MutedText,
                                        fontSize = 12.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(securePhotos) { item ->
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .background(CardGrey, RoundedCornerShape(12.dp))
                                            .border(1.dp, BorderGrey, RoundedCornerShape(12.dp))
                                            .clickable { activeViewerFile = item },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Default.EnhancedEncryption,
                                                contentDescription = "Encrypted",
                                                tint = CyberTeal,
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = item.encryptedName.take(8),
                                                fontSize = 10.sp,
                                                color = SlateText,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    vaultManager.deleteEncryptedFile(item.encryptedName)
                                                    dao.deleteSecuredFile(item)
                                                }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete File",
                                                tint = CyberMagenta,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "App Lock" -> {
                        Text(
                            text = "Shield Engine Core",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SlateText
                        )
                        Text(
                            text = "Protect external applications by overlaying an un-shroud passcode filter.",
                            fontSize = 12.sp,
                            color = MutedText,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val packageManager = context.packageManager
                        val installedApplications = remember {
                            packageManager.getInstalledApplications(android.content.pm.PackageManager.GET_META_DATA)
                                .filter { (it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 }
                        }
                        
                        val lockedSet by securityPrefs.lockedPackages.collectAsState(initial = emptySet())

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            items(installedApplications) { appInfo ->
                                val label = packageManager.getApplicationLabel(appInfo).toString()
                                val isLocked = lockedSet.contains(appInfo.packageName)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(CardGrey, RoundedCornerShape(12.dp))
                                        .border(
                                            width = 1.dp,
                                            color = if (isLocked) CyberCyan.copy(alpha = 0.4f) else BorderGrey,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            scope.launch {
                                                securityPrefs.toggleLockPackage(appInfo.packageName)
                                            }
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Dynamic security shield icon
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(
                                                    color = if (isLocked) Color(0xFF0C2533) else Color(0xFF15151F),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isLocked) CyberCyan.copy(alpha = 0.6f) else BorderGrey,
                                                    shape = RoundedCornerShape(8.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                                contentDescription = "Shield Status",
                                                tint = if (isLocked) CyberCyan else MutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column {
                                            Text(
                                                text = label,
                                                color = if (isLocked) Color.White else SlateText,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = appInfo.packageName,
                                                color = MutedText,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }

                                    Switch(
                                        checked = isLocked,
                                        onCheckedChange = { value ->
                                            scope.launch {
                                                securityPrefs.toggleLockPackage(appInfo.packageName)
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = CyberBlack,
                                            checkedTrackColor = CyberCyan,
                                            uncheckedThumbColor = MutedText,
                                            uncheckedTrackColor = CyberBlack
                                        )
                                    )
                                }
                            }
                        }
                    }

                    "Intruders" -> {
                        // Highly requested powerful feature: Intruder logs tab where captured selfie logs are rendered
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Intruder Alert Logs",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SlateText
                                )
                                Text(
                                    text = "Silent snapshots logged during entry matching failures.",
                                    fontSize = 11.sp,
                                    color = MutedText
                                )
                            }

                            val intruderAlerts = fileListState.value.filter { it.fileType == "intruder" }

                            if (intruderAlerts.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            intruderAlerts.forEach {
                                                vaultManager.deleteEncryptedFile(it.encryptedName)
                                                dao.deleteSecuredFile(it)
                                            }
                                        }
                                    }
                                ) {
                                    Text("Clear All", color = CyberMagenta, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val intruderAlerts = fileListState.value.filter { it.fileType == "intruder" }

                        if (intruderAlerts.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(CardGrey, RoundedCornerShape(16.dp))
                                    .border(1.dp, BorderGrey, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = "Secure status",
                                        tint = CyberTeal,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "System secure.",
                                        color = SlateText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Zero intrusions registered. Front-camera silent capture will automatically log any tampering.",
                                        color = MutedText,
                                        fontSize = 12.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(intruderAlerts) { item ->
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(0.85f)
                                            .background(CardGrey, RoundedCornerShape(16.dp))
                                            .border(1.dp, CyberMagenta.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                            .clickable { activeViewerFile = item },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Portrait,
                                                contentDescription = "Intruder Alert",
                                                tint = CyberMagenta,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "INTRUDER CAPTURE",
                                                fontSize = 11.sp,
                                                color = CyberMagenta,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "Tap to decrypt image",
                                                fontSize = 10.sp,
                                                color = MutedText,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    vaultManager.deleteEncryptedFile(item.encryptedName)
                                                    dao.deleteSecuredFile(item)
                                                }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(32.dp)
                                                .padding(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Dismiss Log",
                                                tint = Color.Gray,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "Settings" -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            item {
                                Text(
                                    text = "Anti-Deletion Lockdown Shield",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SlateText
                                )
                                Text(
                                    text = "Activate high-level Device Administrator policies to disable immediate local uninstallation.",
                                    fontSize = 11.sp,
                                    color = MutedText,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                val adminComponent = ComponentName(context, ClockDeviceAdminReceiver::class.java)
                                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                                val isAdminActive = remember { mutableStateOf(dpm.isAdminActive(adminComponent)) }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(CardGrey, RoundedCornerShape(12.dp))
                                        .border(1.dp, BorderGrey, RoundedCornerShape(12.dp))
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = "Admin Device Lockout",
                                            fontWeight = FontWeight.Bold,
                                            color = SlateText,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = if (isAdminActive.value) "Lock down sequence: ACTIVATED" else "Secure shield: DISENGAGED",
                                            fontSize = 11.sp,
                                            color = if (isAdminActive.value) CyberTeal else CyberMagenta
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            if (!isAdminActive.value) {
                                                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                                                    putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Secure Clock Vault Deletion Guard Shield Core")
                                                }
                                                context.startActivity(intent)
                                            } else {
                                                dpm.removeActiveAdmin(adminComponent)
                                                isAdminActive.value = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isAdminActive.value) CyberMagenta else CyberCyan,
                                            contentColor = CyberBlack
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(if (isAdminActive.value) "Deactivate" else "Lock Shield", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Emergency Systems Bypass Matrix",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SlateText
                                )
                                Text(
                                    text = "In case of locked-out emergency state, use this base bypass protocol sequence.",
                                    fontSize = 11.sp,
                                    color = MutedText,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, BorderGrey, RoundedCornerShape(12.dp)),
                                    colors = CardDefaults.cardColors(containerColor = CardGrey)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "EMERGENCY SYSTEM MASTER CODE",
                                            fontSize = 11.sp,
                                            color = CyberTeal,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "Vikash229111198@",
                                            fontSize = 15.sp,
                                            color = SlateText,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                        Text(
                                            text = "Entering this master command bypasses frozen delay states, restores the clock and unlocks the sandbox node instantly.",
                                            fontSize = 10.sp,
                                            color = MutedText,
                                            modifier = Modifier.padding(top = 6.dp),
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
