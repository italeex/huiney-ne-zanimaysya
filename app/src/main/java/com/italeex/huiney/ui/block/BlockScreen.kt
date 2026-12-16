package com.italeex.huiney.ui.block

import android.os.SystemClock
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.italeex.huiney.R
import com.italeex.huiney.domain.Countdown
import kotlinx.coroutines.delay

private const val UNLOCK_DELAY_MS = 30_000L

@Composable
fun BlockScreen(
    packageLabel: String,
    onBackToWork: () -> Unit,
    onGrantUnlock: () -> Unit,
    onSaveNote: (String) -> Unit,
) {
    var note by remember { mutableStateOf("") }
    var countdownStartedAt by remember { mutableStateOf<Long?>(null) }
    var remainingMs by remember { mutableLongStateOf(UNLOCK_DELAY_MS) }

    LaunchedEffect(countdownStartedAt) {
        val startedAt = countdownStartedAt ?: return@LaunchedEffect
        while (true) {
            val remaining = Countdown.remainingMs(SystemClock.elapsedRealtime(), startedAt, UNLOCK_DELAY_MS)
            remainingMs = remaining
            if (remaining <= 0L) {
                countdownStartedAt = null
                onGrantUnlock()
                break
            }
            delay(250)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.block_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.block_subtitle, packageLabel),
            style = MaterialTheme.typography.bodyLarge,
        )

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("note_field"),
            label = { Text(stringResource(R.string.block_note_hint)) },
            minLines = 3,
        )

        Button(onClick = { onSaveNote(note) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.block_save_note))
        }

        if (countdownStartedAt == null) {
            OutlinedButton(
                onClick = { countdownStartedAt = SystemClock.elapsedRealtime() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.block_five_minutes))
            }
        } else {
            OutlinedButton(
                onClick = { countdownStartedAt = null },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.block_cancel))
            }
            Text(
                text = stringResource(R.string.block_countdown, (remainingMs / 1000).toInt()),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Button(onClick = onBackToWork, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.block_back_to_work))
        }
    }
}
