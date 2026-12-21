package com.obsidianroll

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.ThemeBackground
import com.obsidianroll.ui.screens.CharacterScreen
import com.obsidianroll.ui.screens.ChronicleScreen
import com.obsidianroll.ui.screens.CodexScreen
import com.obsidianroll.ui.screens.MapScreen
import com.obsidianroll.ui.screens.MovesScreen
import com.obsidianroll.ui.screens.RollScreen
import com.obsidianroll.ui.theme.ObsidianTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // True fullscreen: hide status and navigation bars (swipe to reveal temporarily)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        setContent {
            val vm: AppViewModel = viewModel()
            val state by vm.state.collectAsState()
            ObsidianTheme(theme = state.theme) {
                ObsidianRollApp(vm)
            }
        }
    }
}

private enum class Tab(val label: String) {
    DICE("Dice"), MOVES("Moves"), CHARACTER("Character"), MAP("Map"), CHRONICLE("Chronicle"), CODEX("Codex")
}

@Composable
fun ObsidianRollApp(vm: AppViewModel) {
    val state by vm.state.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(Tab.DICE.ordinal) }
    val current = Tab.entries[tab]

    Box(Modifier.fillMaxSize()) {
        ThemeBackground(
                theme = state.theme,
                customImagePath = state.settings.customBackgroundPath,
                backgroundScene = state.settings.backgroundScene,
                modifier = Modifier.fillMaxSize(),
            )
        Scaffold(
            containerColor = Color.Transparent,
            // without this, plain Text inherits a near-black content color and goes
            // invisible on the dark theme — the root cause of the v0.1.0 contrast bug
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = current == t,
                            onClick = { tab = t.ordinal },
                            icon = { Icon(tabIcon(t), contentDescription = t.label) },
                            label = { Text(t.label, color = MaterialTheme.colorScheme.onSurface) },
                        )
                    }
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when (current) {
                    Tab.DICE -> RollScreen(vm)
                    Tab.MOVES -> MovesScreen(vm)
                    Tab.CHARACTER -> CharacterScreen(vm)
                    Tab.MAP -> MapScreen(vm)
                    Tab.CHRONICLE -> ChronicleScreen(vm)
                    Tab.CODEX -> CodexScreen(vm)
                }
            }
        }
    }
}

private fun tabIcon(tab: Tab) = when (tab) {
    Tab.DICE -> Icons.Filled.Casino
    Tab.MOVES -> Icons.Filled.AutoStories
    Tab.CHARACTER -> Icons.Filled.Person
    Tab.MAP -> Icons.Filled.Map
    Tab.CHRONICLE -> Icons.Filled.History
    Tab.CODEX -> Icons.AutoMirrored.Filled.MenuBook
}
