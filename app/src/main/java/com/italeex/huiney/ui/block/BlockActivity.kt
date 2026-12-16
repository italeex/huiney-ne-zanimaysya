package com.italeex.huiney.ui.block

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.activity.ComponentActivity
import com.italeex.huiney.HuineyApplication
import com.italeex.huiney.domain.UnlockDecision
import com.italeex.huiney.domain.UnlockSource
import com.italeex.huiney.ui.theme.HuineyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BlockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val app = application as HuineyApplication
        val container = app.container

        setContent {
            HuineyTheme {
                BlockScreen(
                    packageLabel = labelFor(packageName),
                    onBackToWork = { goHome() },
                    onGrantUnlock = { grantUnlock(packageName) },
                    onSaveNote = { note -> saveNote(note) },
                )
            }
        }
    }

    private fun labelFor(packageName: String): String = runCatching {
        val info = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(packageName)

    private fun grantUnlock(packageName: String) {
        val container = (application as HuineyApplication).container
        val scope = packageName.takeIf { it.isNotBlank() }
        lifecycleScope.launch {
            val settings = container.settings.settings.first()
            val decision = container.unlocks.grant(
                now = System.currentTimeMillis(),
                scopePackage = scope,
                source = UnlockSource.BUTTON,
                reason = null,
                settings = settings,
            )
            when (decision) {
                is UnlockDecision.Allowed -> {
                    val launch = scope?.let { packageManager.getLaunchIntentForPackage(it) }
                    if (launch != null) startActivity(launch)
                    finish()
                }
                else -> Unit
            }
        }
    }

    private fun saveNote(note: String) {
        if (note.isBlank()) {
            goHome()
            return
        }
        val container = (application as HuineyApplication).container
        lifecycleScope.launch {
            container.notes.add(note, System.currentTimeMillis())
            goHome()
        }
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE = "blocked_package"
        const val REQUEST_UNLOCK = 1001
    }
}
