package com.borgesnath1.lembretes

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.borgesnath1.enums.Status
import com.borgesnath1.model.Evento
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

// Agenda, para cada encontro:
//  - um lembrete (notificação) 1 h antes;
//  - o fim do compartilhamento de localização 3 h depois do horário.
// Usa WorkManager, que sobrevive a o app ser fechado e ao celular reiniciar.
// Os nomes únicos por encontro fazem reagendar substituir o anterior (ex.: mudou o horário).
class Lembretes(context: Context) {
    private val appContext = context.applicationContext
    private val workManager = WorkManager.getInstance(appContext)

    // Pedido de amizade chegou: notificação local (com o app aberto ou em segundo plano)
    fun avisarPedidoDeAmizade(nome: String) {
        LembreteWorker.notificar(
            appContext, "amizade_$nome".hashCode(),
            "$nome quer ser seu amigo", "Abra o app para aceitar ou recusar", null
        )
    }

    fun agendar(evento: Evento, uidUsuario: String?) {
        val recusou = evento.status == Status.RECUSADO ||
            evento.convidados.orEmpty().any { it.usuario.id == uidUsuario && it.status == Status.RECUSADO }
        if (recusou) {
            cancelar(evento.id)
            return
        }
        val agora = LocalDateTime.now()
        val dados = workDataOf(
            LembreteWorker.EVENTO_ID to evento.id,
            LembreteWorker.NOME to evento.nome,
            LembreteWorker.HORA to evento.data.format(DateTimeFormatter.ofPattern("HH:mm"))
        )

        val horaDoLembrete = evento.data.minus(ANTECEDENCIA)
        if (evento.data.isAfter(agora)) {
            // Se já passou da hora do lembrete (encontro em menos de 1 h), avisa na hora
            val atraso = Duration.between(agora, horaDoLembrete).coerceAtLeast(Duration.ZERO)
            workManager.enqueueUniqueWork(
                nomeLembrete(evento.id), ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<LembreteWorker>()
                    .setInitialDelay(atraso.toMillis(), TimeUnit.MILLISECONDS)
                    .setInputData(dados)
                    .addTag(TAG)
                    .build()
            )
        } else {
            workManager.cancelUniqueWork(nomeLembrete(evento.id))
        }

        val fim = Duration.between(agora, evento.data.plus(DURACAO)).coerceAtLeast(Duration.ZERO)
        workManager.enqueueUniqueWork(
            nomeFim(evento.id), ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<FimEncontroWorker>()
                .setInitialDelay(fim.toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(dados)
                .addTag(TAG)
                .build()
        )
    }

    fun cancelar(eventoId: String) {
        workManager.cancelUniqueWork(nomeLembrete(eventoId))
        workManager.cancelUniqueWork(nomeFim(eventoId))
    }

    // No logout: os lembretes eram do usuário que saiu
    fun cancelarTodos() {
        workManager.cancelAllWorkByTag(TAG)
    }

    companion object {
        private const val TAG = "encontro"
        private val ANTECEDENCIA: Duration = Duration.ofHours(1)
        private val DURACAO: Duration = Duration.ofHours(3)
        private fun nomeLembrete(id: String) = "lembrete_$id"
        private fun nomeFim(id: String) = "fim_$id"
    }
}
