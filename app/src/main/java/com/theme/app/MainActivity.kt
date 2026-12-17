package com.theme.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider

class MainActivity : ComponentActivity() {

    private val vm: HomeViewModel by lazy {
        ViewModelProvider(this)[HomeViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThemeApp(vm)
        }
    }
}

@Composable
fun ThemeApp(vm: HomeViewModel) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Bg,
            surface = Surf,
            primary = Ivory,
            onPrimary = Bg,
            onSurface = Ivory,
            onBackground = Ivory
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
            HomeScreen(vm)
        }
    }
}
