package com.italeex.huiney.ui.rules

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.italeex.huiney.R
import com.italeex.huiney.domain.Rule
import com.italeex.huiney.domain.RuleValidation
import com.italeex.huiney.domain.Target
import com.italeex.huiney.domain.validateRule
import com.italeex.huiney.ui.formatMinute

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleEditScreen(
    initial: Rule?,
    targets: List<Target>,
    onSave: (Rule) -> Unit,
    onDelete: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val dayLabels = stringArrayResource(R.array.days_short)

    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var daysMask by remember(initial?.id) { mutableIntStateOf(initial?.daysMask ?: 0) }
    var startMinute by remember(initial?.id) { mutableIntStateOf(initial?.startMinute ?: 540) }
    var endMinute by remember(initial?.id) { mutableIntStateOf(initial?.endMinute ?: 1080) }
    var selectedTargets by remember(initial?.id) {
        mutableStateOf(initial?.targetIds.orEmpty())
    }
    var error by remember { mutableStateOf<String?>(null) }

    fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(hour * 60 + minute) },
            current / 60,
            current % 60,
            true,
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.rules_edit_title), style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth().testTag("rule_name"),
            label = { Text(stringResource(R.string.rules_name)) },
            singleLine = true,
        )

        Text(text = stringResource(R.string.rules_days), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dayLabels.forEachIndexed { index, label ->
                val bit = 1 shl index
                FilterChip(
                    selected = daysMask and bit != 0,
                    onClick = { daysMask = daysMask xor bit },
                    label = { Text(label) },
                    modifier = Modifier.testTag("rule_day_$index"),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.rules_start), style = MaterialTheme.typography.labelMedium)
                OutlinedButton(
                    onClick = { pickTime(startMinute) { startMinute = it } },
                    modifier = Modifier.fillMaxWidth().testTag("rule_start"),
                ) {
                    Text(formatMinute(startMinute))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.rules_end), style = MaterialTheme.typography.labelMedium)
                OutlinedButton(
                    onClick = { pickTime(endMinute) { endMinute = it } },
                    modifier = Modifier.fillMaxWidth().testTag("rule_end"),
                ) {
                    Text(formatMinute(endMinute))
                }
            }
        }

        Text(text = stringResource(R.string.rules_targets), style = MaterialTheme.typography.titleSmall)
        if (targets.isEmpty()) {
            Text(text = stringResource(R.string.rules_no_targets), style = MaterialTheme.typography.bodySmall)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            targets.forEach { target ->
                FilterChip(
                    selected = target.id in selectedTargets,
                    onClick = {
                        selectedTargets = if (target.id in selectedTargets) {
                            selectedTargets - target.id
                        } else {
                            selectedTargets + target.id
                        }
                    },
                    label = { Text(target.title) },
                    modifier = Modifier.testTag("rule_target_${target.id}"),
                )
            }
        }

        error?.let { Text(text = it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = {
                when (val validation = validateRule(name, daysMask, startMinute, endMinute)) {
                    is RuleValidation.Error -> error = validation.reason
                    RuleValidation.Ok -> {
                        error = null
                        onSave(
                            Rule(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                enabled = initial?.enabled ?: true,
                                daysMask = daysMask,
                                startMinute = startMinute,
                                endMinute = endMinute,
                                targetIds = selectedTargets,
                            ),
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("rule_save"),
        ) {
            Text(stringResource(R.string.rules_save))
        }

        if (initial != null) {
            OutlinedButton(
                onClick = { onDelete(initial.id) },
                modifier = Modifier.fillMaxWidth().testTag("rule_delete"),
            ) {
                Text(stringResource(R.string.rules_delete))
            }
        }
    }
}
