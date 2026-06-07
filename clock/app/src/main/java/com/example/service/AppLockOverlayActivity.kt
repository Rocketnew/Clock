package com.example.service

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.SecurityPrefs
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppLockOverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // In emulator / stream environments, FLAG_SECURE can make the streaming preview black.
        // Commented out to ensure the app is visible in the AI Studio live preview.
        /*
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        */

        val targetPackage = intent.getStringExtra("locked_packageName") ?: ""

        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppLockOverlayScreen(
                        modifier = Modifier.padding(innerPadding),
                        packageName = targetPackage,
                        onUnlockSuccess = {
                            AppLockService.isOverlayActive = false
                            finish()
                        },
                        onClose = {
                            AppLockService.isOverlayActive = false
                            // Return home or close
                            val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                                addCategory(android.content.Intent.CATEGORY_HOME)
                                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(homeIntent)
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onBackPressed() {
        // Prevent back press from easily bypassing AppLock overlay
        super.onBackPressed()
        AppLockService.isOverlayActive = false
        val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_HOME)
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }
}

@Composable
fun AppLockOverlayScreen(
    modifier: Modifier = Modifier,
    packageName: String,
    onUnlockSuccess: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { SecurityPrefs(context) }
    
    var appName by remember { mutableStateOf("Locked App") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    val isFrozen = remember { mutableStateOf(false) }
    var remainingFreezeHours by remember { mutableStateOf(0L) }

    LaunchedEffect(packageName) {
        val pm = context.packageManager
        try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            appName = pm.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) {
            appName = packageName.substringAfterLast(".")
        }

        // Verify Frozen system status
        val remaining = prefs.getFreezeRemainingMillis()
        if (remaining > 0) {
            isFrozen.value = true
            remainingFreezeHours = remaining / (60 * 60 * 1000L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030303))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Secured Application",
            tint = CyberMagenta,
            modifier = Modifier.size(72.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = appName,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        
        Text(
            text = "Locked securely by Clock",
            fontSize = 14.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (isFrozen.value) {
            Text(
                text = "SYSTEM FROZEN",
                color = CyberMagenta,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Text(
                text = "Safe Mode active. App Lock locked for next $remainingFreezeHours hour(s) due to excessive consecutive password failures.",
                color = Color.Gray,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp),
                lineHeight = 20.sp
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F14))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Enter Vault Security Password",
                        fontSize = 14.sp,
                        color = Color.LightGray,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            errorMessage = ""
                        },
                        placeholder = { Text("Password", color = Color.Gray) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF13131A),
                            unfocusedContainerColor = Color(0xFF13131A),
                            disabledContainerColor = Color(0xFF13131A),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = CyberCyan,
                            focusedIndicatorColor = CyberCyan,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordTransformation,
                        trailingIcon = {
                            val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(imageVector = image, contentDescription = "Toggle Visibility", tint = Color.Gray)
                            }
                        }
                    )

                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = CyberMagenta,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            scope.launch {
                                val storedHash = prefs.passwordHash.first()
                                if (prefs.verifyPassword(passwordInput, storedHash)) {
                                    prefs.resetWrongAttempts()
                                    onUnlockSuccess()
                                } else {
                                    prefs.incrementWrongAttempts()
                                    passwordInput = ""
                                    
                                    val remaining = prefs.getFreezeRemainingMillis()
                                    if (remaining > 0) {
                                        isFrozen.value = true
                                        remainingFreezeHours = remaining / (60 * 60 * 1000L)
                                    } else {
                                        errorMessage = "Incorrect security password"
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Unlock", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        TextButton(onClick = onClose) {
            Text("Cancel & Close", color = Color.Gray)
        }
    }
}

private val PasswordTransformation = PasswordVisualTransformation()
