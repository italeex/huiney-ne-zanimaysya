package com.italeex.huiney.ui.rules

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.italeex.huiney.R
import com.italeex.huiney.domain.Rule
import com.italeex.huiney.ui.formatDays
import com.italeex.huiney.ui.formatMinute

@Composable
fun RulesScreen(
    rules: List<Rule>,
    onToggle: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.rules_title), style = MaterialTheme.typography.headlineSmall)
        if (rules.isEmpty()) {
            Text(text = stringResource(R.string.rules_empty), style = MaterialTheme.typography.bodyMedium)
        }
        rules.forEach { rule ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(rule.id) }
                    .testTag("rule_card_${rule.id}"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = rule.name, style = MaterialTheme.typography.titleMedium)
                        val days = formatDays(rule.daysMask ?: 0)
                        val start = formatMinute(rule.startMinute ?: 0)
                        val end = formatMinute(rule.endMinute ?: 0)
                        Text(
                            text = "$days  $start–$end",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { onToggle(rule.id) },
                        modifier = Modifier.testTag("rule_switch_${rule.id}"),
                    )
                    OutlinedButton(
                        onClick = { onDelete(rule.id) },
                        modifier = Modifier.padding(start = 8.dp).testTag("rule_delete_${rule.id}"),
                    ) {
                        Text(stringResource(R.string.rules_delete))
                    }
                }
            }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().testTag("rules_add")) {
            Text(stringResource(R.string.rules_add))
        }
    }
}
