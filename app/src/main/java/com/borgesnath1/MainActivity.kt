package com.borgesnath1

import android.content.Context
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import com.borgesnath1.lembretes.Lembretes
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.borgesnath1.db.fb.FBDatabase
import com.borgesnath1.ui.nav.BottomNavBar
import com.borgesnath1.ui.nav.BottomNavItem
import com.borgesnath1.ui.nav.MainNavHost
import com.borgesnath1.ui.nav.Route
import com.borgesnath1.ui.theme.RendezvousTheme
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    // Id do encontro vindo de um link de convite, esperando o usuário estar carregado.
    // Fica salvo nas preferências porque, se ninguém estiver logado, o app passa pelo
    // login e a MainActivity é recriada.
    private val convitePendente = mutableStateOf<String?>(null)

    private fun guardarConvite(intent: Intent?) {
        val eventoId = intent?.data?.takeIf { it.scheme == "rendezvous" && it.host == "cafe" }
            ?.pathSegments?.firstOrNull() ?: return
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CONVITE, eventoId).apply()
        intent.data = null
    }

    private fun carregarConvite() {
        convitePendente.value = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CONVITE, null)
    }

    private fun limparConvite() {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_CONVITE).apply()
        convitePendente.value = null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        guardarConvite(intent)
        carregarConvite()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        guardarConvite(intent)
        carregarConvite()
        // Lembretes de encontros chegam como notificação
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
        enableEdgeToEdge()
        setContent {
            val navController = rememberNavController()
            val currentRout = navController.currentBackStackEntryAsState()
            val fbDB = remember { FBDatabase() }
            val lembretes = remember { Lembretes(applicationContext) }
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModelFactory(fbDB, lembretes)
            )

            val eventoConvite = convitePendente.value
            val usuarioCarregado = viewModel.user != null
            LaunchedEffect(eventoConvite, usuarioCarregado) {
                if (eventoConvite == null || !usuarioCarregado) return@LaunchedEffect
                limparConvite()
                viewModel.entrarPorLink(eventoConvite) { ok, mensagem ->
                    Toast.makeText(this@MainActivity, mensagem, Toast.LENGTH_LONG).show()
                    if (ok) navController.navigate(Route.DetalhesEvento) { launchSingleTop = true }
                }
            }

            RendezvousTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        val items = listOf(
                            BottomNavItem.HomeButton,
                            BottomNavItem.ListaEventoButton,
                            BottomNavItem.CriarEventoButton,
                            BottomNavItem.Perfil
                        )
                        BottomNavBar(
                            navController = navController,
                            items = items,
                            pedidosPendentes = viewModel.pedidosDeAmizade.size
                        )
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        MainNavHost(navController = navController, viewModel = viewModel)
                    }
                }
            }
        }
    }

    companion object {
        private const val PREFS = "rendezvous"
        private const val KEY_CONVITE = "convite_pendente"
    }
}
