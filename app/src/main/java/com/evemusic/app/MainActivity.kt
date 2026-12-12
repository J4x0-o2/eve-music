package com.evemusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.evemusic.app.app.EveApp
import com.evemusic.app.app.EveApplication
import com.evemusic.app.ui.splash.SplashFlap
import com.evemusic.app.ui.theme.EveMusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as EveApplication).container
        val playSplash = savedInstanceState == null
        setContent {
            EveMusicTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    EveApp(container)
                }
                var splashVisible by rememberSaveable { mutableStateOf(playSplash) }
                if (splashVisible) SplashFlap(onFinished = { splashVisible = false })
            }
        }
    }
}
