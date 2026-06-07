package com.example.clock

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.IntruderCapturer
import com.example.security.SecurityPrefs
import com.example.service.showIntruderNotification
import com.example.ui.theme.*
import com.example.vault.VaultDatabase
import com.example.vault.VaultManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ClockLauncherScreen(
    onUnlockSuccess: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val securityPrefs = remember { SecurityPrefs(context) }

    // local Room DB & VaultManager for intruder logging
    val db = remember { androidx.room.Room.databaseBuilder(context, VaultDatabase::class.java, "vault.db").build() }
    val vaultManager = remember { VaultManager(context) }

    val isSetupComplete = securityPrefs.isSetupComplete.collectAsState(initial = false)
    val secretTimeState = securityPrefs.secretTime.collectAsState(initial = null)

    // Current Tab: "TIMEKEEPING", "CHRONOGRAPH", "WORLD GEOS"
    var activeTab by remember { mutableStateOf("TIMEKEEPING") }

    // Virtual Interactive Clock angles
    var hourAngle by remember { mutableStateOf(0f) }   
    var minuteAngle by remember { mutableStateOf(0f) } 

    // Manual Hands Calibration override toggle
    var isCalibrateLocked by remember { mutableStateOf(false) }

    // Setup input state values
    var setupStep by remember { mutableStateOf(1) } // 1: set time, 2: set password
    var setupHour by remember { mutableStateOf(10) }
    var setupMinute by remember { mutableStateOf(25) }
    var setupPasswordInput by remember { mutableStateOf("") }
    var setupPasswordVisible by remember { mutableStateOf(false) }

    // Secondary PIN manual validation panel
    var showManualSecurityPanel by remember { mutableStateOf(false) }
    var validationPassword by remember { mutableStateOf("") }
    var validationErrorMessage by remember { mutableStateOf("") }

    val isFrozen = remember { mutableStateOf(false) }
    var remainingFreezeHours by remember { mutableStateOf(0L) }

    // Live continuous dynamic automatic updating ticking for Clock
    var currentHourTick by remember { mutableStateOf(0f) }
    var currentMinuteTick by remember { mutableStateOf(0f) }
    var currentSecondTick by remember { mutableStateOf(0f) }
    var formattedDigitalTime by remember { mutableStateOf("00:00:00") }

    // Chronograph (Stopwatch) states
    var stopwatchTime by remember { mutableStateOf(0L) } // in ms
    var isStopwatchRunning by remember { mutableStateOf(false) }
    val stopwatchLaps = remember { mutableStateListOf<String>() }

    // Live ticking and updates logic
    LaunchedEffect(Unit) {
        val remaining = securityPrefs.getFreezeRemainingMillis()
        if (remaining > 0) {
            isFrozen.value = true
            remainingFreezeHours = remaining / (60 * 60 * 1000L)
        }

        while (true) {
            val calendar = java.util.Calendar.getInstance()
            val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
            val min = calendar.get(java.util.Calendar.MINUTE)
            val sec = calendar.get(java.util.Calendar.SECOND)

            // Calculate precise smooth sweep angles
            currentHourTick = ((hour % 12) * 30f) + (min * 0.5f)
            currentMinuteTick = (min * 6f) + (sec * 0.1f)
            currentSecondTick = sec * 6f

            formattedDigitalTime = String.format("%02d:%02d:%02d", hour, min, sec)
            kotlinx.coroutines.delay(200)
        }
    }

    // Stopwatch Thread
    LaunchedEffect(isStopwatchRunning) {
        if (isStopwatchRunning) {
            var lastTime = System.currentTimeMillis()
            while (isStopwatchRunning) {
                val now = System.currentTimeMillis()
                stopwatchTime += (now - lastTime)
                lastTime = now
                kotlinx.coroutines.delay(30)
            }
        }
    }

    // Selected time computing
    val selectedHour = remember(hourAngle) {
        var rawHour = (((hourAngle + 360f) % 360f) / 30f).toInt()
        if (rawHour == 0) rawHour = 12
        rawHour
    }

    val selectedMinute = remember(minuteAngle) {
        (((minuteAngle + 360f) % 360f) / 6f).toInt()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Sleek Premium Cyber Tabs Bottom-Bar
            NavigationBar(
                containerColor = DarkGrey80,
                contentColor = SlateText,
                tonalElevation = 12.dp,
                modifier = Modifier
                    .border(width = 1.dp, color = BorderGrey, shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .height(84.dp)
            ) {
                NavigationBarItem(
                    selected = activeTab == "TIMEKEEPING",
                    onClick = { activeTab = "TIMEKEEPING" },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = "Live Swiss Dial", modifier = Modifier.size(24.dp)) },
                    label = { Text("Swiss Dial", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberCyan,
                        selectedTextColor = CyberCyan,
                        unselectedIconColor = MutedText,
                        unselectedTextColor = MutedText,
                        indicatorColor = Color(0xFF0F1E24)
                    )
                )
                NavigationBarItem(
                    selected = activeTab == "CHRONOGRAPH",
                    onClick = { activeTab = "CHRONOGRAPH" },
                    icon = { Icon(Icons.Default.Timer, contentDescription = "Precision Chrono", modifier = Modifier.size(24.dp)) },
                    label = { Text("Chrono", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberCyan,
                        selectedTextColor = CyberCyan,
                        unselectedIconColor = MutedText,
                        unselectedTextColor = MutedText,
                        indicatorColor = Color(0xFF0F1E24)
                    )
                )
                NavigationBarItem(
                    selected = activeTab == "WORLD GEOS",
                    onClick = { activeTab = "WORLD GEOS" },
                    icon = { Icon(Icons.Default.Language, contentDescription = "Global Zones", modifier = Modifier.size(24.dp)) },
                    label = { Text("Global zones", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            
            // 1. Header View
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Text(
                    text = "CHRONO",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 6.sp,
                    fontFamily = FontFamily.Monospace
                )
                
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .background(Color(0xFF0A1F26), RoundedCornerShape(100.dp))
                        .border(1.dp, CyberCyan.copy(alpha = 0.2f), RoundedCornerShape(100.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isSetupComplete.value) "Tactile Atomic Timepiece" else "Secured Vault Core Initialization",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = CyberCyan,
                        letterSpacing = 1.sp
                    )
                }
            }

            // 2. Central Component based on activeTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                when (activeTab) {
                    "TIMEKEEPING" -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Dial Frame Container with glowing radial border effect
                            Box(
                                modifier = Modifier
                                    .size(290.dp)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color(0xFF0C0F16), Color(0xFF030303)),
                                        ),
                                        CircleShape
                                    )
                                    .border(
                                        width = 2.dp,
                                        brush = Brush.linearGradient(
                                            colors = if (isCalibrateLocked) listOf(CyberCyan, CyberTeal) else listOf(BorderGrey, CardGrey)
                                        ),
                                        shape = CircleShape
                                    )
                                    .pointerInput(isCalibrateLocked) {
                                        if (isCalibrateLocked || !isSetupComplete.value) {
                                            detectDragGestures { change, _ ->
                                                val halfWidth = size.width / 2f
                                                val halfHeight = size.height / 2f
                                                val touchX = change.position.x - halfWidth
                                                val touchY = change.position.y - halfHeight
                                                
                                                val rad = atan2(touchY, touchX)
                                                var degree = Math.toDegrees(rad.toDouble()).toFloat() + 90f
                                                if (degree < 0) degree += 360f

                                                val dist = Math.sqrt((touchX * touchX + touchY * touchY).toDouble())
                                                if (dist > halfWidth * 0.55) {
                                                    minuteAngle = degree
                                                } else {
                                                    hourAngle = degree
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                // Draw Swiss Skeleton Chrono markers on Custom canvas
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val radius = size.minDimension / 2f
                                    val center = Offset(size.width / 2f, size.height / 2f)

                                    // Dial ring overlay
                                    drawCircle(
                                        color = Color(0xFF040608),
                                        radius = radius - 12.dp.toPx()
                                    )

                                    // Premium Concentric CD textures
                                    for (rOffset in listOf(40, 80, 110)) {
                                        drawCircle(
                                            color = Color.White.copy(alpha = 0.03f),
                                            radius = radius - rOffset.dp.toPx(),
                                            style = Stroke(width = 1.dp.toPx())
                                        )
                                    }

                                    // Quadrant marker neon dots at 12, 3, 6, 9 positions
                                    for (hour in listOf(12, 3, 6, 9)) {
                                        val angleRad = (hour * 30) * PI / 180f
                                        val factor = radius - 30.dp.toPx()
                                        val ax = center.x + factor * sin(angleRad).toFloat()
                                        val ay = center.y - factor * cos(angleRad).toFloat()
                                        drawCircle(
                                            color = if (hour == 12) CyberOrange else CyberCyan.copy(alpha = 0.8f),
                                            radius = if (hour == 12) 4.5.dp.toPx() else 3.5.dp.toPx(),
                                            center = Offset(ax, ay)
                                        )
                                    }

                                    // Outer dial ticks
                                    for (i in 0 until 60) {
                                        val isHourTick = i % 5 == 0
                                        val angleRad = (i * 6) * PI / 180f
                                        val startFactor = radius - (if (isHourTick) 20.dp.toPx() else 14.dp.toPx())
                                        val endFactor = radius - 8.dp.toPx()
                                        
                                        val startX = center.x + startFactor * sin(angleRad).toFloat()
                                        val startY = center.y - startFactor * cos(angleRad).toFloat()
                                        val endX = center.x + endFactor * sin(angleRad).toFloat()
                                        val endY = center.y - endFactor * cos(angleRad).toFloat()

                                        drawLine(
                                            color = if (isHourTick) CyberCyan.copy(alpha = 0.7f) else MutedText.copy(alpha = 0.2f),
                                            start = Offset(startX, startY),
                                            end = Offset(endX, endY),
                                            strokeWidth = if (isHourTick) 2.5.dp.toPx() else 1.dp.toPx()
                                        )
                                    }

                                    // Hand Angle Calculations
                                    val finalHourAngle = if (isCalibrateLocked || !isSetupComplete.value) hourAngle else currentHourTick
                                    val finalMinuteAngle = if (isCalibrateLocked || !isSetupComplete.value) minuteAngle else currentMinuteTick
                                    val finalSecondAngle = if (isCalibrateLocked || !isSetupComplete.value) 0f else currentSecondTick

                                    // 1. Draw Hour Hand (Thick skeleton premium styling)
                                    val hourLength = radius * 0.48f
                                    val hourRad = finalHourAngle * PI / 180f
                                    val hourEndX = center.x + hourLength * sin(hourRad).toFloat()
                                    val hourEndY = center.y - hourLength * cos(hourRad).toFloat()
                                    drawLine(
                                        color = Color.White,
                                        start = center,
                                        end = Offset(hourEndX, hourEndY),
                                        strokeWidth = 6.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = CyberCyan,
                                        start = center,
                                        end = Offset(hourEndX * 0.9f, hourEndY * 0.9f),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )

                                    // 2. Draw Minute Hand (Sleek cyber cyan indicator)
                                    val minLength = radius * 0.72f
                                    val minRad = finalMinuteAngle * PI / 180f
                                    val minEndX = center.x + minLength * sin(minRad).toFloat()
                                    val minEndY = center.y - minLength * cos(minRad).toFloat()
                                    drawLine(
                                        color = CyberCyan,
                                        start = center,
                                        end = Offset(minEndX, minEndY),
                                        strokeWidth = 3.5.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )

                                    // 3. Draw Live Sweeping Second Hand (Thin high-visibility neon magenta thread)
                                    if (!isCalibrateLocked && isSetupComplete.value) {
                                        val secLength = radius * 0.84f
                                        val secRad = finalSecondAngle * PI / 180f
                                        val secEndX = center.x + secLength * sin(secRad).toFloat()
                                        val secEndY = center.y - secLength * cos(secRad).toFloat()
                                        drawLine(
                                            color = CyberMagenta,
                                            start = center,
                                            end = Offset(secEndX, secEndY),
                                            strokeWidth = 1.2.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                        // Counterweight circle
                                        drawCircle(
                                            color = CyberMagenta,
                                            radius = 3.dp.toPx(),
                                            center = Offset(center.x - (radius * 0.15f) * sin(secRad).toFloat(), center.y + (radius * 0.15f) * cos(secRad).toFloat())
                                        )
                                    }

                                    // Center core crown
                                    drawCircle(
                                        color = CyberBlack,
                                        radius = 9.dp.toPx()
                                    )
                                    drawCircle(
                                        color = if (isCalibrateLocked) CyberCyan else CyberTeal,
                                        radius = 4.5.dp.toPx()
                                    )
                                }

                                // Interactive center overlay
                                if (isCalibrateLocked || !isSetupComplete.value) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 24.dp)
                                            .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(100.dp))
                                            .border(1.dp, CyberCyan.copy(alpha = 0.3f), RoundedCornerShape(100.dp))
                                            .padding(horizontal = 14.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = String.format("%02df : %02dm", selectedHour, selectedMinute),
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Large ticking Monospace Digital Time
                            if (!isCalibrateLocked) {
                                Text(
                                    text = formattedDigitalTime,
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 2.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            } else {
                                Text(
                                    text = "DIAL CALIBRATION ACTIVE",
                                    color = CyberCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }

                    "CHRONOGRAPH" -> {
                        // Sophisticated Chrono stopwatch UI
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .background(Color(0xFF07080F), CircleShape)
                                    .border(1.dp, BorderGrey, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val radius = size.minDimension / 2f
                                    val center = Offset(size.width / 2f, size.height / 2f)

                                    // Outer progress track
                                    drawCircle(
                                        color = CardGrey,
                                        radius = radius - 16.dp.toPx(),
                                        style = Stroke(width = 4.dp.toPx())
                                    )

                                    // Active progress arc based on current fractional seconds
                                    val swipeAngle = ((stopwatchTime % 60000) / 60000f) * 360f
                                    drawArc(
                                        color = CyberCyan,
                                        startAngle = -90f,
                                        sweepAngle = swipeAngle,
                                        useCenter = false,
                                        topLeft = Offset(16.dp.toPx(), 16.dp.toPx()),
                                        size = androidx.compose.ui.geometry.Size(
                                            size.width - 32.dp.toPx(),
                                            size.height - 32.dp.toPx()
                                        ),
                                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val displayMinutes = (stopwatchTime / 60000)
                                    val displaySeconds = (stopwatchTime % 60000) / 1000
                                    val displayMillis = (stopwatchTime % 1000) / 10

                                    Text(
                                        text = String.format("%02d:%02d", displayMinutes, displaySeconds),
                                        fontSize = 38.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = String.format(".%02d", displayMillis),
                                        fontSize = 18.sp,
                                        color = CyberCyan,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Stopwatch lap viewer lists
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .background(CardGrey, RoundedCornerShape(12.dp))
                                    .border(1.dp, BorderGrey, RoundedCornerShape(12.dp))
                                    .padding(8.dp)
                            ) {
                                if (stopwatchLaps.isEmpty()) {
                                    item {
                                        Box(
                                            modifier = Modifier.fillParentMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("No laps registered.", color = MutedText, fontSize = 12.sp)
                                        }
                                    }
                                } else {
                                    items(stopwatchLaps.reversed().take(10)) { lapItem ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp, horizontal = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Lap ${stopwatchLaps.indexOf(lapItem) + 1}", color = MutedText, fontSize = 12.sp)
                                            Text(lapItem, color = SlateText, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                        }
                                        Divider(color = BorderGrey.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }

                    "WORLD GEOS" -> {
                        // World Clocks list disguise
                        val calendar = java.util.Calendar.getInstance()
                        val worldCities = listOf(
                            WorldCity("London", "Europe/London", calendar),
                            WorldCity("New York", "America/New_York", calendar),
                            WorldCity("Tokyo", "Asia/Tokyo", calendar),
                            WorldCity("Zurich", "Europe/Zurich", calendar),
                            WorldCity("New Delhi", "Asia/Kolkata", calendar)
                        )

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(worldCities) { city ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(CardGrey, RoundedCornerShape(12.dp))
                                        .border(1.dp, BorderGrey, RoundedCornerShape(12.dp))
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(city.name, fontWeight = FontWeight.Bold, color = SlateText, fontSize = 15.sp)
                                        Text(city.tzOffset, fontSize = 11.sp, color = MutedText)
                                    }
                                    Text(
                                        text = city.currentTimeStr,
                                        fontSize = 18.sp,
                                        color = CyberCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Bottom Controls Panel (The Command Core)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isFrozen.value) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF260D15), RoundedCornerShape(12.dp))
                            .border(1.dp, CyberMagenta.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = "Frozen", tint = CyberMagenta, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("LOCKOUT FREEZE ACTIVE", color = CyberMagenta, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            }
                            Text(
                                text = "Multiple passcode entry failures logged. Intruder selfie capture initiated. System will remain bricked for the next $remainingFreezeHours hours.",
                                color = SlateText,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    showManualSecurityPanel = true
                                    validationErrorMessage = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberBlack),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Emergency Master Override", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (activeTab == "CHRONOGRAPH") {
                    // Stopwatch Control Panel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isStopwatchRunning) {
                                    // Record Lap
                                    val displayMinutes = (stopwatchTime / 60000)
                                    val displaySeconds = (stopwatchTime % 60000) / 1000
                                    val displayMillis = (stopwatchTime % 1000) / 10
                                    stopwatchLaps.add(String.format("%02d:%02d.%02d", displayMinutes, displaySeconds, displayMillis))
                                } else {
                                    // Reset stopwatch
                                    stopwatchTime = 0L
                                    stopwatchLaps.clear()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CardGrey, contentColor = SlateText),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isStopwatchRunning) "Lap" else "Reset", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { isStopwatchRunning = !isStopwatchRunning },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isStopwatchRunning) CyberMagenta else CyberCyan,
                                contentColor = CyberBlack
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isStopwatchRunning) "Stop" else "Start", fontWeight = FontWeight.Black)
                        }
                    }
                } else if (activeTab == "WORLD GEOS") {
                    // World Geos description disguise
                    Text(
                        text = "Global timezones continuously synced with NTP servers.",
                        color = MutedText,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )
                } else {
                    // TIMEKEEPING (Standard view / Setup Flow)
                    if (!isSetupComplete.value) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CardGrey, RoundedCornerShape(16.dp))
                                .border(1.dp, BorderGrey, RoundedCornerShape(16.dp))
                                .padding(16.dp)
                        ) {
                            if (setupStep == 1) {
                                Column {
                                    Text("Step 1: Define Secret Trigger Time", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        "Position hour and minute dial hands precisely to the time you wish to use as your vault entrance key.",
                                        color = MutedText,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            setupHour = selectedHour
                                            setupMinute = selectedMinute
                                            setupStep = 2
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberBlack),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Save Selected Key Time", fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                Column {
                                    Text("Step 2: Create Master Passcode", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    TextField(
                                        value = setupPasswordInput,
                                        onValueChange = { setupPasswordInput = it },
                                        placeholder = { Text("Enter Master Password", color = Color.Gray) },
                                        singleLine = true,
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = CyberBlack,
                                            unfocusedContainerColor = CyberBlack,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            cursorColor = CyberCyan,
                                            focusedIndicatorColor = CyberCyan
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        visualTransformation = if (setupPasswordVisible) VisualTransformation.None else PasswordTransformation,
                                        trailingIcon = {
                                            val image = if (setupPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                                            IconButton(onClick = { setupPasswordVisible = !setupPasswordVisible }) {
                                                Icon(imageVector = image, contentDescription = "Toggle text view", tint = Color.Gray)
                                            }
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Button(
                                        onClick = {
                                            if (setupPasswordInput.isNotEmpty()) {
                                                scope.launch {
                                                    securityPrefs.saveSetup(setupHour, setupMinute, setupPasswordInput)
                                                    onUnlockSuccess()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberBlack),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = setupPasswordInput.isNotEmpty()
                                    ) {
                                        Text("Assemble Encrypted Core", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        // Normal Authenticated State (Disguised with unlock toggle widget)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BorderGrey, RoundedCornerShape(12.dp)),
                            colors = CardDefaults.cardColors(containerColor = CardGrey)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Stealth Dial Calibration",
                                            color = SlateText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = if (isCalibrateLocked) "Manual hand control activated" else "Ticking in normal high-precision mode",
                                            color = MutedText,
                                            fontSize = 10.sp
                                        )
                                    }

                                    Switch(
                                        checked = isCalibrateLocked,
                                        onCheckedChange = { isCalibrateLocked = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = CyberBlack,
                                            checkedTrackColor = CyberCyan,
                                            uncheckedThumbColor = MutedText,
                                            uncheckedTrackColor = CyberBlack
                                        )
                                    )
                                }

                                if (isCalibrateLocked) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val secretPair = secretTimeState.value
                                                if (secretPair != null && selectedHour == secretPair.first && selectedMinute == secretPair.second) {
                                                    showManualSecurityPanel = true
                                                    validationErrorMessage = ""
                                                } else {
                                                    // Stealth fail log: take intruder selfie silently if someone clicks bypass and hands don't match!
                                                    IntruderCapturer.captureSecretSelfie(context, lifecycleOwner, db, vaultManager)
                                                    validationErrorMessage = "Tactile calibrate signature unmatched."
                                                    showManualSecurityPanel = true
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberBlack),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.LockOpen, contentDescription = "Unlock", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Un-shroud Digital Core", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal password prompt
    if (showManualSecurityPanel) {
        AlertDialog(
            onDismissRequest = { showManualSecurityPanel = false },
            containerColor = DarkGrey80,
            modifier = Modifier.border(1.dp, BorderGrey, RoundedCornerShape(26.dp)),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VpnKey, contentDescription = "Vault System", tint = CyberCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("DE-CRYPT ACCESS PORTAL", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, letterSpacing = 1.sp)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Align security clearance matrix. Provide Master Sandbox access passcode to un-shroud.",
                        color = MutedText,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    TextField(
                        value = validationPassword,
                        onValueChange = {
                            validationPassword = it
                            validationErrorMessage = ""
                        },
                        placeholder = { Text("Secured Passcode", color = Color.Gray) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CyberBlack,
                            unfocusedContainerColor = CyberBlack,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = CyberCyan,
                            focusedIndicatorColor = CyberCyan
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordTransformation
                    )

                    if (validationErrorMessage.isNotEmpty()) {
                        Text(
                            text = validationErrorMessage,
                            color = CyberMagenta,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val storedHash = securityPrefs.passwordHash.first()
                            
                            // Emergency login Master Override
                            if (validationPassword == "Vikash229111198@") {
                                securityPrefs.resetWrongAttempts()
                                showManualSecurityPanel = false
                                onUnlockSuccess()
                                return@launch
                            }

                            if (securityPrefs.verifyPassword(validationPassword, storedHash)) {
                                securityPrefs.resetWrongAttempts()
                                showManualSecurityPanel = false
                                onUnlockSuccess()
                            } else {
                                // WRONG PASSWORD CAPTURED! TAKE AN INTRUDER SELFIE IN BACKGROUND!
                                IntruderCapturer.captureSecretSelfie(context, lifecycleOwner, db, vaultManager)
                                
                                securityPrefs.incrementWrongAttempts()
                                showIntruderNotification(context)
                                
                                validationPassword = ""
                                
                                val remaining = securityPrefs.getFreezeRemainingMillis()
                                if (remaining > 0) {
                                    isFrozen.value = true
                                    remainingFreezeHours = remaining / (60 * 60 * 1000L)
                                    showManualSecurityPanel = false
                                    isCalibrateLocked = false
                                } else {
                                    validationErrorMessage = "Passcode validation rejected. Alert captured."
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberBlack),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Un-Shroud Shield", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualSecurityPanel = false }) {
                    Text("Shroud System", color = Color.Gray, fontSize = 12.sp)
                }
            }
        )
    }
}

// World timezone helper class
private class WorldCity(val name: String, val tzId: String, cal: java.util.Calendar) {
    val currentTimeStr: String
    val tzOffset: String

    init {
        val sdf = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
        val tz = java.util.TimeZone.getTimeZone(tzId)
        sdf.timeZone = tz
        currentTimeStr = sdf.format(cal.time)

        val rawOffset = tz.rawOffset / (60 * 60 * 1000f)
        val offsetSign = if (rawOffset >= 0) "+" else ""
        tzOffset = String.format("GMT%s%.1fh", offsetSign, rawOffset)
    }
}

private val PasswordTransformation = PasswordVisualTransformation()
