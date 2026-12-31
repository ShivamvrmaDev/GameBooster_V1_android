package com.shivam.gamebooster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shivam.gamebooster.core.theme.GameBoosterTheme
import com.shivam.gamebooster.presentation.navigation.AppNavGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as GameBoosterApp).container
        setContent {
            GameBoosterTheme {
                AppNavGraph(container)
            }
        }
    }
}
