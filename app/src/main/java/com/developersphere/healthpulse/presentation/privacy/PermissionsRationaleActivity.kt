package com.developersphere.healthpulse.presentation.privacy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.developersphere.healthpulse.ui.theme.HealthPulseTheme

// opened by health connect from the permission screen and the app's permission usage link
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HealthPulseTheme {
                PrivacyPolicyScreen(onBack = ::finish)
            }
        }
    }
}
