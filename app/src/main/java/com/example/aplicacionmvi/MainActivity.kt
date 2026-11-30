package com.example.aplicacionmvi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.aplicacionmvi.presentation.ui.TaskScreen
import com.example.aplicacionmvi.ui.theme.AplicacionMVITheme

/**
 * Paso 5: Punto de Entrada (MainActivity).
 * Se inicializa material3, diseño y llama a la pantalla principal **/
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // borde a borde
        enableEdgeToEdge()
        setContent {
            AplicacionMVITheme {
                // Se llama la pantalla principal
                TaskScreen()
            }
        }
    }
}
