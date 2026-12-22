package com.qstudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.qstudio.app.ui.screens.EditorScreen
import com.qstudio.app.ui.theme.QStudioTheme
import com.qstudio.app.ui.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            QStudioTheme {
                EditorScreen(viewModel = viewModel)
            }
        }
    }
}
