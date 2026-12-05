package com.example.donasdondonnet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.donasdondonnet.ui.navigation.AppNavHost
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DonasDonDonnetTheme {
                AppNavHost()
            }
        }
    }
}
