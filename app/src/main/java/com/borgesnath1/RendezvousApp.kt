package com.borgesnath1

import android.app.Application
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
import android.content.pm.PackageManager
import com.borgesnath1.localizacao.Compartilhamento
import com.google.android.gms.maps.MapsApiSettings
import com.google.android.libraries.places.api.Places
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class RendezvousApp : Application() {

    val FLAGS = FLAG_ACTIVITY_SINGLE_TOP or // Não cria atividade já no topo
            FLAG_ACTIVITY_NEW_TASK or       // Cria nova tarefa
            FLAG_ACTIVITY_CLEAR_TASK        // Limpa o backstack

    override fun onCreate() {
        super.onCreate()
        MapsApiSettings.addInternalUsageAttributionId(this, "gmp_git_agentskills_v1")
        inicializarPlaces()

        // Logou -> MainActivity; deslogou -> LoginActivity (vale para login, cadastro e logout)
        Firebase.auth.addAuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) { goToMain()
            } else { goToLogin() }
        }
    }

    private fun inicializarPlaces() {
        val apiKey = runCatching {
            packageManager
                .getApplicationInfo(packageName, PackageManager.GET_META_DATA)
                .metaData
                ?.getString("com.google.android.geo.API_KEY")
                ?.trim()
        }.getOrNull()

        if (!apiKey.isNullOrEmpty() && apiKey != "DEFAULT_API_KEY" && !Places.isInitialized()) {
            Places.initializeWithNewPlacesApiEnabled(applicationContext, apiKey)
            Places.addInternalUsageAttributionId("gmp_git_agentskills_v1")
        }
    }

    private fun goToMain() {
        this.startActivity( Intent(this, MainActivity::class.java).setFlags(FLAGS) )
    }

    private fun goToLogin() {
        Compartilhamento.pararTudo(this)
        this.startActivity( Intent(this, LoginActivity::class.java).setFlags(FLAGS) )
    }
}
