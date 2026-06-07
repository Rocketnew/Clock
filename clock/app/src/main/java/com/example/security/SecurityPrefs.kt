package com.example.security

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "secure_settings")

class SecurityPrefs(private val context: Context) {

    companion object {
        private val KEY_SECRET_HOUR = intPreferencesKey("secret_hour")
        private val KEY_SECRET_MINUTE = intPreferencesKey("secret_minute")
        private val KEY_PASSWORD_HASH = stringPreferencesKey("password_hash")
        private val KEY_IS_SETUP_COMPLETE = booleanPreferencesKey("is_setup_complete")
        private val KEY_WRONG_ATTEMPTS = intPreferencesKey("wrong_attempts")
        private val KEY_FREEZE_UNTIL = longPreferencesKey("freeze_until")
        private val KEY_LOCKED_PACKAGES = stringPreferencesKey("locked_packages") // comma separated list
        private val KEY_INTRUDER_PHOTOS_COUNT = intPreferencesKey("intruder_photos_count")
        
        // Default Emergency salt hash
        private const val EMERGENCY_PLAIN = "Vikash229111198@"
        val EMERGENCY_HASH = Crypto.hashPassword(EMERGENCY_PLAIN)
    }

    val isSetupComplete: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_IS_SETUP_COMPLETE] ?: false
    }

    val secretTime: Flow<Pair<Int, Int>?> = context.dataStore.data.map { prefs ->
        val hour = prefs[KEY_SECRET_HOUR]
        val minute = prefs[KEY_SECRET_MINUTE]
        if (hour != null && minute != null) {
            Pair(hour, minute)
        } else null
    }

    val wrongAttempts: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_WRONG_ATTEMPTS] ?: 0
    }

    val freezeUntil: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_FREEZE_UNTIL] ?: 0L
    }

    val lockedPackages: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_LOCKED_PACKAGES] ?: ""
        if (raw.isEmpty()) emptySet() else raw.split(",").toSet()
    }

    val passwordHash: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_PASSWORD_HASH]
    }

    suspend fun saveSetup(hour: Int, minute: Int, passwordPlain: String) {
        val hashedPass = Crypto.hashPassword(passwordPlain)
        context.dataStore.edit { prefs ->
            prefs[KEY_SECRET_HOUR] = hour
            prefs[KEY_SECRET_MINUTE] = minute
            prefs[KEY_PASSWORD_HASH] = hashedPass
            prefs[KEY_IS_SETUP_COMPLETE] = true
            prefs[KEY_WRONG_ATTEMPTS] = 0
            prefs[KEY_FREEZE_UNTIL] = 0L
        }
    }

    suspend fun updateSecretTime(hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SECRET_HOUR] = hour
            prefs[KEY_SECRET_MINUTE] = minute
        }
    }

    suspend fun updatePassword(passwordPlain: String) {
        val hashedPass = Crypto.hashPassword(passwordPlain)
        context.dataStore.edit { prefs ->
            prefs[KEY_PASSWORD_HASH] = hashedPass
        }
    }

    suspend fun incrementWrongAttempts() {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_WRONG_ATTEMPTS] ?: 0
            val next = current + 1
            prefs[KEY_WRONG_ATTEMPTS] = next
            if (next >= 3) {
                // Freeze for 24 hours from current time
                prefs[KEY_FREEZE_UNTIL] = System.currentTimeMillis() + (24 * 60 * 60 * 1000L)
            }
        }
    }

    suspend fun resetWrongAttempts() {
        context.dataStore.edit { prefs ->
            prefs[KEY_WRONG_ATTEMPTS] = 0
            prefs[KEY_FREEZE_UNTIL] = 0L
        }
    }

    suspend fun toggleLockPackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val raw = prefs[KEY_LOCKED_PACKAGES] ?: ""
            val list = if (raw.isEmpty()) mutableListOf() else raw.split(",").toMutableList()
            if (list.contains(packageName)) {
                list.remove(packageName)
            } else {
                list.add(packageName)
            }
            prefs[KEY_LOCKED_PACKAGES] = list.joinToString(",")
        }
    }

    // Verify Password against hash of user password or emergency master password
    fun verifyPassword(plain: String, storedHash: String?): Boolean {
        if (plain == EMERGENCY_PLAIN) return true
        if (storedHash == null) return false
        return Crypto.hashPassword(plain) == storedHash
    }

    // Is frozen right now?
    suspend fun getFreezeRemainingMillis(): Long {
        var remaining = 0L
        context.dataStore.data.map { it[KEY_FREEZE_UNTIL] ?: 0L }.collect { until ->
            remaining = until - System.currentTimeMillis()
        }
        return if (remaining > 0) remaining else 0L
    }
}
