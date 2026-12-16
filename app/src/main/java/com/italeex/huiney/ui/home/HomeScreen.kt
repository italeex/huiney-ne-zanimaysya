package com.italeex.huiney.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.italeex.huiney.R
import com.italeex.huiney.domain.Target
import com.italeex.huiney.ui.formatDateTime

@Composable
fun HomeScreen(
    state: HomeUiState,
    onStartSession: (Int) -> Unit,
    onGrantUnlock: () -> Unit,
    onOpenRules: () -> Unit = {},
    onOpenTargets: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onOpenLog: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenOnboarding: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(
            text = stringResource(if (state.mode == Mode.HARD) R.string.mode_hard else R.string.mode_soft),
            style = MaterialTheme.typography.labelLarge,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val until = state.blockedUntil
                val status = if (state.blockedNow) {
                    if (until != null) {
                        stringResource(R.string.home_blocked_until, formatDateTime(until))
                    } else {
                        stringResource(R.string.home_blocked_until, "…")
                    }
                } else {
                    stringResource(R.string.home_no_block)
                }
                Text(text = status, style = MaterialTheme.typography.titleMedium)
                state.targets.forEach { target: Target ->
                    Text(text = target.title, style = MaterialTheme.typography.bodyMedium)
                }
                state.unlockRemainingMs?.let { left ->
                    Text(
                        text = stringResource(R.string.home_unlock_left, (left / 1000).toInt()),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Text(text = "Сессия", style = MaterialTheme.typography.titleSmall)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onStartSession(25) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_25))
            }
            OutlinedButton(onClick = { onStartSession(45) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_45))
            }
            OutlinedButton(onClick = { onStartSession(60) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_60))
            }
        }
        Button(onClick = onGrantUnlock, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.home_5))
        }

        Text(text = "Разделы", style = MaterialTheme.typography.titleSmall)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenRules, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_rules))
            }
            OutlinedButton(onClick = onOpenTargets, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_targets))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenNotes, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_notes))
            }
            OutlinedButton(onClick = onOpenLog, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_log))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_settings))
            }
            OutlinedButton(onClick = onOpenOnboarding, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_onboarding))
            }
        }
    }
}
