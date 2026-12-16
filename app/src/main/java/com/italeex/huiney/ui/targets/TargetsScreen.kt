package com.italeex.huiney.ui.targets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.italeex.huiney.R
import com.italeex.huiney.data.InstalledApp
import com.italeex.huiney.domain.Target

fun normalizeHost(input: String): String? {
    val trimmed = input.trim().lowercase()
    if (trimmed.isEmpty() || ' ' in trimmed) return null
    val noScheme = trimmed.substringAfter("://", trimmed)
    val host = noScheme.substringBefore('/').substringBefore('?').substringBefore('#')
    val clean = host.removePrefix("www.")
    if (clean.isEmpty() || '.' !in clean) return null
    return clean
}

@Composable
fun TargetsScreen(
    apps: List<InstalledApp>,
    sites: List<Target> = emptyList(),
    onAddApp: (InstalledApp) -> Unit = {},
    onAddSite: (String) -> Unit = {},
    onRemoveSite: (Long) -> Unit = {},
) {
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var siteInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.targets_tab_apps)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.targets_tab_sites)) })
        }

        if (tab == 0) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("targets_search"),
                label = { Text(stringResource(R.string.targets_search)) },
                singleLine = true,
            )
            val shown = remember(apps, query) {
                val q = query.trim().lowercase()
                if (q.isEmpty()) apps else apps.filter {
                    it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                }
            }
            if (shown.isEmpty()) {
                Text(stringResource(R.string.targets_empty_apps), style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(shown, key = { it.packageName }) { app ->
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAddApp(app) }
                                .padding(vertical = 12.dp)
                                .testTag("target_app_${app.packageName}"),
                        )
                    }
                }
            }
        } else {
            Text(
                text = stringResource(R.string.targets_sites_note),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = siteInput,
                    onValueChange = { siteInput = it },
                    modifier = Modifier.weight(1f).testTag("site_field"),
                    label = { Text(stringResource(R.string.targets_site_hint)) },
                    singleLine = true,
                )
                Button(
                    onClick = {
                        val host = normalizeHost(siteInput) ?: return@Button
                        onAddSite(host)
                        siteInput = ""
                    },
                    modifier = Modifier.testTag("site_add"),
                ) {
                    Text(stringResource(R.string.targets_add))
                }
            }
            if (sites.isEmpty()) {
                Text(
                    text = stringResource(R.string.targets_empty_sites),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(sites, key = { it.id }) { site ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(text = site.value, style = MaterialTheme.typography.bodyLarge)
                            OutlinedButton(onClick = { onRemoveSite(site.id) }) {
                                Text(stringResource(R.string.targets_remove))
                            }
                        }
                    }
                }
            }
        }
    }
}
