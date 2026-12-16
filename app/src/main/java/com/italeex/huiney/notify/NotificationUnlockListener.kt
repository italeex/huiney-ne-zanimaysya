package com.italeex.huiney.notify

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.italeex.huiney.HuineyApplication
import com.italeex.huiney.domain.EventType
import com.italeex.huiney.enforcement.PolicyCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationUnlockListener : NotificationListenerService() {

    private val scope = CoroutineScope(Dispatchers.Default)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val packageName = sbn?.packageName ?: return
        val container = (application as? HuineyApplication)?.container ?: return

        scope.launch {
            val settings = container.settings.settings.first()
            if (packageName !in settings.notifyPackages) return@launch

            val plan = PolicyCache.plan ?: return@launch
            val grants = container.unlocks.activeGrants(System.currentTimeMillis())

            if (!shouldOfferUnlock(System.currentTimeMillis(), packageName, plan, settings, grants)) return@launch

            container.events.log(EventType.NOTIFY_UNLOCK_OFFERED, packageName = packageName)
            NotifyUnlockNotifier.offer(this@NotificationUnlockListener, packageName)
        }
    }
}
