package com.borgesnath1.lembretes

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.borgesnath1.MainActivity
import com.borgesnath1.R
import com.borgesnath1.localizacao.Compartilhamento

// Notificação "Seu encontro começa em breve"; tocar abre os detalhes do encontro
class LembreteWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val permitido = ContextCompat.checkSelfPermission(
            applicationContext, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!permitido) return Result.success()

        val eventoId = inputData.getString(EVENTO_ID) ?: return Result.success()
        val nome = inputData.getString(NOME) ?: "Encontro"
        val hora = inputData.getString(HORA) ?: ""

        // Reaproveita o link de convite: para quem já é membro, ele só abre os detalhes
        notificar(
            applicationContext, eventoId.hashCode(),
            "$nome começa às $hora", "Abra para ver o local e quem já está a caminho",
            Uri.parse("rendezvous://cafe/$eventoId")
        )
        return Result.success()
    }

    companion object {
        const val EVENTO_ID = "eventoId"
        const val NOME = "nome"
        const val HORA = "hora"
        private const val CANAL_ID = "lembretes"

        // link = null abre o app na tela inicial
        fun notificar(context: Context, id: Int, titulo: String, texto: String, link: Uri?) {
            val permitido = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!permitido) return
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CANAL_ID, "Lembretes e avisos", NotificationManager.IMPORTANCE_HIGH)
            )
            val intent = if (link != null) Intent(Intent.ACTION_VIEW, link, context, MainActivity::class.java)
                else Intent(context, MainActivity::class.java)
            val abrir = PendingIntent.getActivity(
                context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            manager.notify(id, Notification.Builder(context, CANAL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(titulo)
                .setContentText(texto)
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .build())
        }
    }
}

// Depois do encontro, para de compartilhar a localização com ele
class FimEncontroWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val eventoId = inputData.getString(LembreteWorker.EVENTO_ID) ?: return Result.success()
        if (eventoId in Compartilhamento.ativos(applicationContext)) {
            Compartilhamento.desativar(applicationContext, eventoId)
        }
        return Result.success()
    }
}
