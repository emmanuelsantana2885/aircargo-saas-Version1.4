package com.aircargo.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.aircargo.mobile.ui.AuthRoute
import com.aircargo.mobile.shared.auth.AuthSessionManager

class MainActivity : ComponentActivity() {
    private lateinit var sessionManager: AuthSessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = (application as AirCargoApplication).sessionManager
        setContent {
            MaterialTheme {
                val app = application as AirCargoApplication
                AuthRoute(
                    manager = sessionManager,
                    scanController = app.scanWorkflowController,
                    warehouseService = app.warehouseService,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::sessionManager.isInitialized) sessionManager.setForeground(true)
    }

    override fun onStop() {
        if (::sessionManager.isInitialized) sessionManager.setForeground(false)
        super.onStop()
    }
}