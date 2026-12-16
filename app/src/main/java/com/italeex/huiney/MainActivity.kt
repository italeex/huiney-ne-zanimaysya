package com.italeex.huiney

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.italeex.huiney.enforcement.WatchdogService
import com.italeex.huiney.ui.HuineyNavHost
import com.italeex.huiney.ui.theme.HuineyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as HuineyApplication).container

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
        WatchdogService.start(this)

        setContent {
            HuineyTheme {
                val completed by container.settings.onboardingCompleted.collectAsState(initial = null)
                when (completed) {
                    null -> MaterialTheme { Text(text = stringResource(R.string.app_name)) }
                    else -> HuineyNavHost(
                        container = container,
                        startDestination = if (completed == true) "home" else "onboarding",
                    )
                }
            }
        }
    }
}
