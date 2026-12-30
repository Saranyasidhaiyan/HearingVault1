package com.hearingvault.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hearingvault.app.ui.navigation.HearingVaultNavHost
import com.hearingvault.app.ui.theme.HearingVaultTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HearingVaultApp).container
        setContent {
            HearingVaultTheme {
                HearingVaultNavHost(container = container)
            }
        }
    }
}
