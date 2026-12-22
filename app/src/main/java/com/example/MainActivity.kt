package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ai.configureAppCheck
import com.example.data.local.FloussiDatabase
import com.example.data.local.SettingsStore
import com.example.data.repository.LocalFinanceRepository
import com.example.ui.FloussiApp
import com.example.ui.FloussiViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        // STEP 2: Enable dark edge-to-edge system bars matching obsidian #111113 background
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#111113")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#111113")),
        )

        // STEP 3: Manual constructor injection for clean, sync-ready architecture
        val database = FloussiDatabase.getInstance(applicationContext)
        val repository = LocalFinanceRepository(database.floussiDao())
        val settingsStore = SettingsStore(applicationContext)
        val factory = FloussiViewModel.Factory(repository, settingsStore)
        val viewModel = ViewModelProvider(this, factory)[FloussiViewModel::class.java]

        setContent {
            FloussiApp(viewModel = viewModel)
        }
    }
}
