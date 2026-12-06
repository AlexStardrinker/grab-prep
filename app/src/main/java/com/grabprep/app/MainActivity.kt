package com.grabprep.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.grabprep.app.ui.pantry.PantryScreen
import com.grabprep.app.ui.theme.GrabPrepTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GrabPrepTheme {
                PantryScreen()
            }
        }
    }
}
