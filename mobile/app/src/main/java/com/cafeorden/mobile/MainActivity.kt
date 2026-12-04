package com.cafeorden.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import com.cafeorden.mobile.ui.CafeOrdenApp
import com.cafeorden.mobile.ui.viewmodel.CafeOrdenViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: CafeOrdenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CafeOrdenApp(viewModel = viewModel)
            }
        }
    }
}
