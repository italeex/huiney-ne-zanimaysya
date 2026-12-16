package com.italeex.huiney.access

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.italeex.huiney.HuineyApplication
import com.italeex.huiney.domain.EventType
import com.italeex.huiney.enforcement.PolicyCache
import com.italeex.huiney.ui.block.BlockActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class HuineyAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val blocked = event.packageName?.toString() ?: return

        if (blocked == packageName || blocked == SYSTEM_UI) return
        if (!PolicyCache.isBlocked(blocked)) return

        val intent = Intent(this, BlockActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(BlockActivity.EXTRA_PACKAGE, blocked)
        startActivity(intent)

        val container = (application as? HuineyApplication)?.container ?: return
        scope.launch {
            container.events.log(EventType.BLOCKED_OPEN, packageName = blocked)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val SYSTEM_UI = "com.android.systemui"
    }
}
