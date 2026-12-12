package com.fitpulse.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.fitpulse.ai.ui.navigation.FitPulseAppRoot
import com.fitpulse.ai.ui.theme.FitPulseTheme
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: FitPulseViewModel by viewModels {
        FitPulseViewModel.Factory((application as FitPulseApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            FitPulseTheme(themeMode = themeMode) {
                FitPulseAppRoot(viewModel = viewModel)
            }
        }
    }
}
