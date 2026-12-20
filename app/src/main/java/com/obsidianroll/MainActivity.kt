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
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.obsidianroll.ui.AppViewModel
import com.obsidianroll.ui.components.ThemeBackground
import com.obsidianroll.ui.screens.HistoryScreen
import com.obsidianroll.ui.screens.MovesScreen
import com.obsidianroll.ui.screens.RollScreen
import com.obsidianroll.ui.screens.SettingsScreen
import com.obsidianroll.ui.screens.TracksScreen
import com.obsidianroll.ui.theme.ObsidianTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
    ROLL("Dice"), MOVES("Moves"), TRACKS("Tracks"), HISTORY("History"), SETTINGS("More")
}

@Composable
fun ObsidianRollApp(vm: AppViewModel) {
    val state by vm.state.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(Tab.ROLL.ordinal) }
    val current = Tab.entries[tab]

    Box(Modifier.fillMaxSize()) {
        ThemeBackground(theme = state.theme, customImagePath = state.settings.customBackgroundPath, modifier = Modifier.fillMaxSize())
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            bottomBar = {
                NavigationBar(containerColor = androidx.compose.ui.graphics.Color.Transparent) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = current == t,
                            onClick = { tab = t.ordinal },
                            icon = { Icon(tabIcon(t), contentDescription = t.label) },
                            label = { Text(t.label) },
                        )
                    }
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when (current) {
                    Tab.ROLL -> RollScreen(vm)
                    Tab.MOVES -> MovesScreen(vm)
                    Tab.TRACKS -> TracksScreen(vm)
                    Tab.HISTORY -> HistoryScreen(vm)
                    Tab.SETTINGS -> SettingsScreen(vm)
                }
            }
        }
    }
}

private fun tabIcon(tab: Tab) = when (tab) {
    Tab.ROLL -> Icons.Filled.Casino
    Tab.MOVES -> Icons.Filled.AutoStories
    Tab.TRACKS -> Icons.Filled.Equalizer
    Tab.HISTORY -> Icons.Filled.History
    Tab.SETTINGS -> Icons.Filled.Settings
}
