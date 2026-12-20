package com.peihdoolb.aramwiki

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.peihdoolb.aramwiki.ui.AramWikiRoot
import com.peihdoolb.aramwiki.ui.theme.AramColors
import com.peihdoolb.aramwiki.ui.theme.AramWikiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val app = application as AramWikiApp
        setContent {
            AramWikiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AramColors.Background
                ) {
                    AramWikiRoot(
                        repository = app.repository,
                        preferences = app.preferences
                    )
                }
            }
        }
    }
}
