package app.meridian

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            text = "Meridian"
            textSize = 22f
            setTextColor(Color.rgb(232, 235, 240))
            setBackgroundColor(Color.rgb(11, 18, 32))
            setPadding(40, 40, 40, 40)
        })
    }
}
