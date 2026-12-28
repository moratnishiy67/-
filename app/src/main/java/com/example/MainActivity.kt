package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.DrunskyDatabase
import com.example.data.DrunskyRepository
import com.example.ui.DrunskyApp
import com.example.ui.DrunskyViewModel
import com.example.ui.theme.DrunskyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val database = DrunskyDatabase.getInstance(applicationContext)
        val repository = DrunskyRepository(database.customWordDao())
        val viewModel = ViewModelProvider(
            this,
            DrunskyViewModel.Factory(repository),
        )[DrunskyViewModel::class.java]

        setContent {
            DrunskyTheme {
                DrunskyApp(viewModel = viewModel)
            }
        }
    }
}
