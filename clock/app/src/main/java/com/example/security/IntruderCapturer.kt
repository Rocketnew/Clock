package com.example.security

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.vault.SecuredFile
import com.example.vault.VaultDatabase
import com.example.vault.VaultManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

object IntruderCapturer {
    private const val TAG = "IntruderCapturer"

    fun captureSecretSelfie(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        database: VaultDatabase,
        vaultManager: VaultManager
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                cameraProvider.unbindAll()

                // Bind only image capture stealthily without binding any preview
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    imageCapture
                )

                val tempFile = File(context.cacheDir, "intruder_temp_${System.currentTimeMillis()}.jpg")
                val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()

                imageCapture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    val bytes = tempFile.readBytes()
                                    tempFile.delete() // Clean up raw uncached file 

                                    val savedName = vaultManager.saveEncryptedFile(bytes, "_intruder")
                                    val fileRecord = SecuredFile(
                                        encryptedName = savedName,
                                        fileType = "intruder"
                                    )
                                    database.securedFileDao().insertSecuredFile(fileRecord)
                                    Log.d(TAG, "Secret intruder selfie recorded: $savedName")
                                } catch (e: Exception) {
                                    Log.e(TAG, "Failed encrypting intruder image path", e)
                                }
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.e(TAG, "Stealth picture capture failed: ${exception.message}")
                        }
                    }
                )

            } catch (e: Exception) {
                Log.e(TAG, "ProcessCameraProvider error", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }
}
