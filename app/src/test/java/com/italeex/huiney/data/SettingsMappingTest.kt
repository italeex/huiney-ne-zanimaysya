package com.italeex.huiney.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.italeex.huiney.domain.PolicySettings
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsMappingTest {

    @Test
    fun `maps stored values`() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey(KEY_UNLOCK_DURATION_MIN) to 7,
            intPreferencesKey(KEY_UNLOCK_COOLDOWN_SEC) to 45,
            intPreferencesKey(KEY_MAX_UNLOCKS_PER_DAY) to 3,
            stringPreferencesKey(KEY_NOTIFY_PACKAGES) to "a;b",
            booleanPreferencesKey(KEY_NOTIFY_UNLOCK_ENABLED) to false,
        )

        assertEquals(
            PolicySettings(
                unlockDurationMin = 7,
                unlockCooldownSec = 45,
                maxUnlocksPerDay = 3,
                notifyPackages = setOf("a", "b"),
                notifyUnlockEnabled = false,
            ),
            preferencesToSettings(prefs),
        )
    }

    @Test
    fun `defaults when empty`() {
        assertEquals(PolicySettings(), preferencesToSettings(mutablePreferencesOf()))
    }
}
