package com.example.vault

import android.content.Context
import com.example.security.Crypto
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class VaultManager(private val context: Context) {

    private val vaultDir: File by lazy {
        File(context.filesDir, "vault").apply {
            if (!exists()) mkdirs()
        }
    }

    /**
     * Encrypt and store raw media data securely into private files.
     * Generates a random obfuscated name.
     */
    fun saveEncryptedFile(data: ByteArray, suffix: String): String {
        val uniqueName = UUID.randomUUID().toString().replace("-", "").take(8) + suffix + ".enc"
        val destination = File(vaultDir, uniqueName)
        
        val encryptedData = Crypto.encryptBytes(data)
        FileOutputStream(destination).use { fos ->
            fos.write(encryptedData)
        }
        return uniqueName
    }

    /**
     * Reads and decrypts stored file into memory. Perfect for displaying in secure image/video views.
     */
    fun getDecryptedFileBytes(encryptedName: String): ByteArray? {
        val file = File(vaultDir, encryptedName)
        if (!file.exists()) return null
        
        return try {
            val encryptedBytes = file.readBytes()
            Crypto.decryptBytes(encryptedBytes)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Delete stored encrypted file.
     */
    fun deleteEncryptedFile(encryptedName: String): Boolean {
        val file = File(vaultDir, encryptedName)
        return if (file.exists()) {
            file.delete()
        } else false
    }

    /**
     * Helper to write raw content safely as temp file for media sharing playback
     */
    fun getDecryptedTempFile(encryptedName: String, fileType: String): File? {
        val bytes = getDecryptedFileBytes(encryptedName) ?: return null
        return try {
            val suffix = if (fileType == "video") ".mp4" else ".jpg"
            val tempFile = File.createTempFile("decrypted_", suffix, context.cacheDir)
            tempFile.deleteOnExit()
            tempFile.writeBytes(bytes)
            tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
