package app.meridian

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.meridian.ui.system.SystemBars

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SystemBars.showTransparent(this)
        setContent {
            MeridianApp()
        }
    }

    override fun onResume() {
        super.onResume()
        SystemBars.showTransparent(this)
    }
}
