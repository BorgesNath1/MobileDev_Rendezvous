package com.borgesnath1

import android.app.Application
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
import com.borgesnath1.localizacao.Compartilhamento
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class RendezvousApp : Application() {

    val FLAGS = FLAG_ACTIVITY_SINGLE_TOP or // Não cria atividade já no topo
            FLAG_ACTIVITY_NEW_TASK or       // Cria nova tarefa
            FLAG_ACTIVITY_CLEAR_TASK        // Limpa o backstack

    override fun onCreate() {
        super.onCreate()
        // Logou -> MainActivity; deslogou -> LoginActivity (vale para login, cadastro e logout)
        Firebase.auth.addAuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) { goToMain()
            } else { goToLogin() }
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
