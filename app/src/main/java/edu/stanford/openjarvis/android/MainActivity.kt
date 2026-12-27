package edu.stanford.openjarvis.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.stanford.openjarvis.android.ui.navigation.OpenJarvisShell
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: OpenJarvisViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            OpenJarvisTheme(
                themeMode = state.settings.theme,
                fontSizeMode = state.settings.fontSize,
            ) {
                OpenJarvisShell(viewModel = vm)
            }
        }
    }
}
