package com.italeex.huiney.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.italeex.huiney.R
import com.italeex.huiney.ui.home.Mode

data class OnboardingState(
    val mode: Mode = Mode.SOFT,
    val accessibilityEnabled: Boolean = false,
    val notificationAccessEnabled: Boolean = false,
    val isDeviceOwner: Boolean = false,
    val adbCommand: String = "adb shell dpm set-device-owner com.italeex.huiney/.admin.HuineyDeviceAdminReceiver",
)

@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onCopyCommand: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onComplete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.onboarding_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(
                if (state.isDeviceOwner) R.string.mode_hard else R.string.mode_soft,
            ),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("onboarding_mode"),
        )
        Text(text = stringResource(R.string.onboarding_intro), style = MaterialTheme.typography.bodyMedium)

        PermissionRow(
            title = stringResource(R.string.onboarding_accessibility),
            enabled = state.accessibilityEnabled,
        )
        OutlinedButton(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.onboarding_open_accessibility))
        }

        PermissionRow(
            title = stringResource(R.string.onboarding_notifications),
            enabled = state.notificationAccessEnabled,
        )
        OutlinedButton(onClick = onOpenNotificationAccess, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.onboarding_open_notifications))
        }

        PermissionRow(
            title = stringResource(R.string.onboarding_device_owner),
            enabled = state.isDeviceOwner,
        )
        Text(text = state.adbCommand, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onCopyCommand, modifier = Modifier.fillMaxWidth().testTag("copy_command")) {
            Text(stringResource(R.string.onboarding_copy_command))
        }
        Text(text = stringResource(R.string.onboarding_hyperos), style = MaterialTheme.typography.bodySmall)

        Button(onClick = onComplete, modifier = Modifier.fillMaxWidth().testTag("onboarding_next")) {
            Text(stringResource(R.string.onboarding_next))
        }
    }
}

@Composable
private fun PermissionRow(title: String, enabled: Boolean) {
    Column {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(if (enabled) R.string.onboarding_ready else R.string.onboarding_not_ready),
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
    }
}
