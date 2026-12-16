package com.italeex.huiney.ui.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.italeex.huiney.R
import com.italeex.huiney.domain.EventType
import com.italeex.huiney.ui.formatDateTime

data class EventEntry(
    val id: Long,
    val at: Long,
    val type: EventType?,
    val packageName: String? = null,
    val detail: String? = null,
)

@Composable
fun LogScreen(
    events: List<EventEntry>,
    filter: EventType?,
    onFilter: (EventType?) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(R.string.log_title), style = MaterialTheme.typography.headlineSmall)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filter == null,
                onClick = { onFilter(null) },
                label = { Text(stringResource(R.string.log_filter_all)) },
            )
            FilterChip(
                selected = filter == EventType.UNLOCK_GRANTED,
                onClick = { onFilter(EventType.UNLOCK_GRANTED) },
                label = { Text(stringResource(R.string.log_filter_unlock)) },
            )
            FilterChip(
                selected = filter == EventType.NOTE_ADDED,
                onClick = { onFilter(EventType.NOTE_ADDED) },
                label = { Text(stringResource(R.string.log_filter_notes)) },
            )
        }

        val shown = if (filter == null) events else events.filter { it.type == filter }
        if (shown.isEmpty()) {
            Text(text = stringResource(R.string.log_empty), style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(shown, key = { it.id }) { entry ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = formatDateTime(entry.at),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Text(
                                    text = stringResource(eventLabel(entry.type)),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            entry.packageName?.let { pkg ->
                                Text(text = pkg, style = MaterialTheme.typography.bodySmall)
                            }
                            entry.detail?.let { detail ->
                                Text(text = detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun eventLabel(type: EventType?): Int = when (type) {
    EventType.SESSION_START -> R.string.event_session_start
    EventType.UNLOCK_GRANTED -> R.string.event_unlock_granted
    EventType.UNLOCK_DENIED -> R.string.event_unlock_denied
    EventType.BLOCKED_OPEN -> R.string.event_blocked_open
    EventType.NOTE_ADDED -> R.string.event_note_added
    EventType.NOTIFY_UNLOCK_OFFERED -> R.string.event_notify_offered
    null -> R.string.log_empty
}
