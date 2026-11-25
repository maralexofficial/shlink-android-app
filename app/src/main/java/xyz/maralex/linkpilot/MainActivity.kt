package xyz.maralex.linkpilot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import xyz.maralex.linkpilot.ui.LinkPilotApp
import xyz.maralex.linkpilot.core.designsystem.LinkPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LinkPilotTheme { LinkPilotApp() }
        }
    }
}
