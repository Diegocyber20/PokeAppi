package com.example.mipokeappi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.mipokeappi.ui.navigation.AppNav
import com.example.mipokeappi.ui.theme.MiPokeAppiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MiPokeAppiTheme {
                AppNav()
            }
        }
    }
}