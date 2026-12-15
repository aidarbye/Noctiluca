package com.noctiluca.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.noctiluca.app.ui.navigation.NoctilucaApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as NoctilucaApplication).container
        setContent {
            NoctilucaApp(container = container)
        }
    }
}
