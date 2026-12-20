package com.borgesnath1.localizacao

import android.content.Context
import android.content.Intent
import com.borgesnath1.db.fb.FBLocalizacoes

// Em quais encontros o usuário está compartilhando a localização.
// Fica nas preferências para o serviço continuar sabendo mesmo com o app fechado.
object Compartilhamento {
    private const val PREFS = "rendezvous"
    private const val KEY_EVENTOS = "compartilhando_eventos"
    private const val KEY_NOME = "compartilhando_nome"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ativos(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_EVENTOS, emptySet()).orEmpty().toSet()

    fun nome(context: Context): String = prefs(context).getString(KEY_NOME, "") ?: ""

    fun ativar(context: Context, eventoId: String, nome: String) {
        prefs(context).edit()
            .putStringSet(KEY_EVENTOS, ativos(context) + eventoId)
            .putString(KEY_NOME, nome)
            .apply()
        context.startForegroundService(Intent(context, LocalizacaoService::class.java))
    }

    fun desativar(context: Context, eventoId: String) {
        val restantes = ativos(context) - eventoId
        prefs(context).edit().putStringSet(KEY_EVENTOS, restantes).apply()
        FBLocalizacoes.remover(eventoId)
        if (restantes.isEmpty()) context.stopService(Intent(context, LocalizacaoService::class.java))
    }

    // No logout: para o serviço e esquece os encontros (não dá mais para escrever no Firestore)
    fun pararTudo(context: Context) {
        prefs(context).edit().remove(KEY_EVENTOS).apply()
        context.stopService(Intent(context, LocalizacaoService::class.java))
    }
}
