package com.italeex.huiney.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.italeex.huiney.HuineyApplication
import com.italeex.huiney.domain.UnlockDecision
import com.italeex.huiney.domain.UnlockSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotifyUnlockActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_GRANT) return
        val packageName = intent.getStringExtra(EXTRA_PACKAGE) ?: return
        val container = (context.applicationContext as? HuineyApplication)?.container ?: return

        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = container.settings.settings.first()
                val decision = container.unlocks.grant(
                    now = System.currentTimeMillis(),
                    scopePackage = packageName,
                    source = UnlockSource.NOTIFICATION,
                    reason = null,
                    settings = settings,
                )
                if (decision is UnlockDecision.Allowed) {
                    val launch = context.packageManager.getLaunchIntentForPackage(packageName)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launch)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_GRANT = "com.italeex.huiney.action.GRANT_NOTIFICATION_UNLOCK"
        const val EXTRA_PACKAGE = "package_name"
    }
}
