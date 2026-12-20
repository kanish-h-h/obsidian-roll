package com.obsidianroll

import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity

/**
 * Temporary shell so the skeleton branch builds on its own.
 * The full Compose application replaces this in the app branch.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = getString(R.string.app_name) })
    }
}
