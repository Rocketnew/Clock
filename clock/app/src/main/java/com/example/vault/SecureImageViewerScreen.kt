package com.example.vault

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun SecureImageViewerScreen(
    encryptedName: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val vaultManager = remember { VaultManager(context) }
    var decryptedImage by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(encryptedName) {
        val bytes = vaultManager.getDecryptedFileBytes(encryptedName)
        if (bytes != null) {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap != null) {
                decryptedImage = bitmap
            } else {
                isError = true
            }
        } else {
            isError = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (decryptedImage != null) {
            Image(
                bitmap = decryptedImage!!.asImageBitmap(),
                contentDescription = "Decrypted secure viewer",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else if (isError) {
            Text(
                text = "Failed to decrypt secure photo.",
                color = Color.Red,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            CircularProgressIndicator(
                color = com.example.ui.theme.CyberCyan,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(24.dp)
                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close Viewer",
                tint = Color.White
            )
        }
    }
}
