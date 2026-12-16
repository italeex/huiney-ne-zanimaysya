package com.italeex.huiney.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.italeex.huiney.R
import com.italeex.huiney.domain.PolicySettings
import com.italeex.huiney.ui.home.Mode

data class SettingsUiState(
    val unlockDurationMin: Int = 5,
    val unlockCooldownSec: Int = 30,
    val maxUnlocksPerDay: Int = 6,
    val notifyPackages: Set<String> = setOf("org.telegram.messenger"),
    val notifyUnlockEnabled: Boolean = true,
    val mode: Mode = Mode.SOFT,
)

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSave: (PolicySettings) -> Unit,
    onRemoveDeviceOwner: () -> Unit,
) {
    var duration by remember(state.unlockDurationMin) { mutableStateOf(state.unlockDurationMin.toString()) }
    var cooldown by remember(state.unlockCooldownSec) { mutableStateOf(state.unlockCooldownSec.toString()) }
    var limit by remember(state.maxUnlocksPerDay) { mutableStateOf(state.maxUnlocksPerDay.toString()) }
    var notifyEnabled by remember(state.notifyUnlockEnabled) { mutableStateOf(state.notifyUnlockEnabled) }
    var packages by remember(state.notifyPackages) { mutableStateOf(state.notifyPackages) }
    var packageInput by remember { mutableStateOf("") }
    var confirmRemoveDo by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(
                R.string.settings_mode,
                stringResource(if (state.mode == Mode.HARD) R.string.mode_hard else R.string.mode_soft),
            ),
            style = MaterialTheme.typography.titleSmall,
        )

        OutlinedTextField(
            value = duration,
            onValueChange = { duration = it.filter(Char::isDigit) },
            label = { Text(stringResource(R.string.settings_duration)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("settings_duration"),
            singleLine = true,
        )
        OutlinedTextField(
            value = cooldown,
            onValueChange = { cooldown = it.filter(Char::isDigit) },
            label = { Text(stringResource(R.string.settings_cooldown)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("settings_cooldown"),
            singleLine = true,
        )
        OutlinedTextField(
            value = limit,
            onValueChange = { limit = it.filter(Char::isDigit) },
            label = { Text(stringResource(R.string.settings_limit)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("settings_limit"),
            singleLine = true,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.settings_notify_enabled),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Switch(
                checked = notifyEnabled,
                onCheckedChange = { notifyEnabled = it },
                modifier = Modifier.testTag("settings_notify_switch"),
            )
        }

        Text(text = stringResource(R.string.settings_notify_packages), style = MaterialTheme.typography.titleSmall)
        packages.forEach { pkg ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = pkg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { packages = packages - pkg }) {
                    Text(stringResource(R.string.targets_remove))
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = packageInput,
                onValueChange = { packageInput = it },
                label = { Text(stringResource(R.string.settings_notify_add_hint)) },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedButton(
                onClick = {
                    val pkg = packageInput.trim()
                    if (pkg.isNotEmpty()) {
                        packages = packages + pkg
                        packageInput = ""
                    }
                },
            ) {
                Text(stringResource(R.string.targets_add))
            }
        }

        Button(
            onClick = {
                onSave(
                    PolicySettings(
                        unlockDurationMin = (duration.toIntOrNull() ?: 5).coerceIn(1, 60),
                        unlockCooldownSec = (cooldown.toIntOrNull() ?: 30).coerceIn(0, 600),
                        maxUnlocksPerDay = (limit.toIntOrNull() ?: 6).coerceIn(0, 50),
                        notifyPackages = packages,
                        notifyUnlockEnabled = notifyEnabled,
                    ),
                )
                saved = true
            },
            modifier = Modifier.fillMaxWidth().testTag("settings_save"),
        ) {
            Text(stringResource(R.string.settings_save))
        }
        if (saved) {
            Text(text = stringResource(R.string.settings_saved), style = MaterialTheme.typography.bodySmall)
        }

        OutlinedButton(
            onClick = { confirmRemoveDo = true },
            modifier = Modifier.fillMaxWidth().testTag("settings_remove_do"),
        ) {
            Text(stringResource(R.string.settings_remove_do))
        }
    }

    if (confirmRemoveDo) {
        AlertDialog(
            onDismissRequest = { confirmRemoveDo = false },
            title = { Text(stringResource(R.string.settings_remove_do_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemoveDo = false
                        onRemoveDeviceOwner()
                    },
                    modifier = Modifier.testTag("confirm_remove_do"),
                ) {
                    Text(stringResource(R.string.settings_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveDo = false }) {
                    Text(stringResource(R.string.settings_no))
                }
            },
        )
    }
}
