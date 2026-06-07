package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.security.SecurityPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppLockService : AccessibilityService() {

    private val scope = CoroutineScope(Dispatchers.Main)
    private lateinit var securityPrefs: SecurityPrefs

    companion object {
        var lastOpenedAppPackName: String? = null
        var isOverlayActive: Boolean = false
    }

    override fun onCreate() {
        super.onCreate()
        securityPrefs = SecurityPrefs(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return
            
            // Ignore own package to enable our Overlay UI without loop interrupts
            if (packageName == this.packageName) return

            scope.launch {
                val lockedApps = securityPrefs.lockedPackages.first()
                if (lockedApps.contains(packageName)) {
                    // This app is locked. We should trigger the Lock Overlay activity
                    // Save package to require password before proceeding
                    if (packageName != lastOpenedAppPackName || !isOverlayActive) {
                        lastOpenedAppPackName = packageName
                        launchAppLockOverlay(packageName)
                    }
                }
            }
        }
    }

    private fun launchAppLockOverlay(packageName: String) {
        isOverlayActive = true
        val intent = Intent(applicationContext, AppLockOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("locked_packageName", packageName)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {}
}
