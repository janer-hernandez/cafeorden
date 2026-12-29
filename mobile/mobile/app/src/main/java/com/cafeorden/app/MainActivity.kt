package com.cafeorden.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.cafeorden.app.ui.screens.CartScreen
import com.cafeorden.app.ui.screens.CatalogScreen
import com.cafeorden.app.ui.screens.OrderTrackingScreen
import com.cafeorden.app.ui.theme.CafeOrdenTheme
import com.cafeorden.app.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CafeOrdenTheme {
                var pantallaActual by remember { mutableStateOf("catalogo") }
                val mensajeNotificacion by viewModel.mensajeNotificacion.collectAsState()

                LaunchedEffect(mensajeNotificacion) {
                    mensajeNotificacion?.let {
                        Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                        viewModel.limpiarNotificacion()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (pantallaActual) {
                        "catalogo" -> CatalogScreen(
                            viewModel = viewModel,
                            onNavigateToCart = { pantallaActual = "carrito" },
                            onNavigateToTracking = { pantallaActual = "seguimiento" }
                        )
                        "carrito" -> CartScreen(
                            viewModel = viewModel,
                            onNavigateBack = { pantallaActual = "catalogo" },
                            onOrderSuccess = { pantallaActual = "seguimiento" }
                        )
                        "seguimiento" -> OrderTrackingScreen(
                            viewModel = viewModel,
                            onNavigateBack = { pantallaActual = "catalogo" }
                        )
                    }
                }
            }
        }
    }
}
