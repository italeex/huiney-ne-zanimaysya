package com.italeex.huiney.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.italeex.huiney.domain.PolicySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

const val KEY_UNLOCK_DURATION_MIN = "unlock_duration_min"
const val KEY_UNLOCK_COOLDOWN_SEC = "unlock_cooldown_sec"
const val KEY_MAX_UNLOCKS_PER_DAY = "max_unlocks_per_day"
const val KEY_NOTIFY_PACKAGES = "notify_packages"
const val KEY_NOTIFY_UNLOCK_ENABLED = "notify_unlock_enabled"
const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

private val UNLOCK_DURATION_MIN = intPreferencesKey(KEY_UNLOCK_DURATION_MIN)
private val UNLOCK_COOLDOWN_SEC = intPreferencesKey(KEY_UNLOCK_COOLDOWN_SEC)
private val MAX_UNLOCKS_PER_DAY = intPreferencesKey(KEY_MAX_UNLOCKS_PER_DAY)
private val NOTIFY_PACKAGES = stringPreferencesKey(KEY_NOTIFY_PACKAGES)
private val NOTIFY_UNLOCK_ENABLED = booleanPreferencesKey(KEY_NOTIFY_UNLOCK_ENABLED)
private val ONBOARDING_COMPLETED = booleanPreferencesKey(KEY_ONBOARDING_COMPLETED)

private val DEFAULT_NOTIFY_PACKAGES = setOf("org.telegram.messenger")

fun preferencesToSettings(preferences: Preferences): PolicySettings {
    val notifyPackages = preferences[NOTIFY_PACKAGES]
        ?.split(';')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.toSet()
        ?.takeIf { it.isNotEmpty() }
        ?: DEFAULT_NOTIFY_PACKAGES

    return PolicySettings(
        unlockDurationMin = preferences[UNLOCK_DURATION_MIN] ?: 5,
        unlockCooldownSec = preferences[UNLOCK_COOLDOWN_SEC] ?: 30,
        maxUnlocksPerDay = preferences[MAX_UNLOCKS_PER_DAY] ?: 6,
        notifyPackages = notifyPackages,
        notifyUnlockEnabled = preferences[NOTIFY_UNLOCK_ENABLED] ?: true,
    )
}

class SettingsStore(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<PolicySettings> = dataStore.data.map(::preferencesToSettings)

    val onboardingCompleted: Flow<Boolean> = dataStore.data.map { it[ONBOARDING_COMPLETED] ?: false }

    suspend fun setUnlockDuration(minutes: Int) = dataStore.edit { it[UNLOCK_DURATION_MIN] = minutes }

    suspend fun setCooldown(seconds: Int) = dataStore.edit { it[UNLOCK_COOLDOWN_SEC] = seconds }

    suspend fun setMaxUnlocksPerDay(count: Int) = dataStore.edit { it[MAX_UNLOCKS_PER_DAY] = count }

    suspend fun setNotifyPackages(packages: Set<String>) =
        dataStore.edit { it[NOTIFY_PACKAGES] = packages.joinToString(";") }

    suspend fun setNotifyUnlockEnabled(enabled: Boolean) =
        dataStore.edit { it[NOTIFY_UNLOCK_ENABLED] = enabled }

    suspend fun setOnboardingCompleted() = dataStore.edit { it[ONBOARDING_COMPLETED] = true }
}
