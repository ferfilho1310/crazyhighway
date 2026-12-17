package com.games.crazyhighway

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.games.crazyhighway.ui.AppRoot
import com.games.crazyhighway.ui.theme.CrazyhighwayTheme

class MainActivity : ComponentActivity() {
    private val container get() = (application as CrazyHighwayApp).container

    override fun onStart() {
        super.onStart()
        container.music?.onStart()
    }

    override fun onStop() {
        container.music?.onStop()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barra de navegação transparente (sem a faixa branca), com ícones claros:
        // embaixo da tela sempre tem fundo escuro (pista ou degradê da home).
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        container.onActivityCreated(this)
        setContent {
            CrazyhighwayTheme {
                AppRoot(container)
            }
        }
    }
}
