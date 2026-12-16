package com.italeex.huiney

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.italeex.huiney.ui.HuineyNavHost
import com.italeex.huiney.ui.theme.HuineyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as HuineyApplication).container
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
