package com.borgesnath1

import com.borgesnath1.model.Evento
import com.borgesnath1.model.proximo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class ProximoEncontroTest {
    private val agora = LocalDateTime.of(2026, 12, 22, 12, 0)

    private fun evento(id: String, data: LocalDateTime) =
        Evento(id = id, nome = id, data = data, proprietario = null, convidados = null)

    @Test
    fun ignoraEncontrosQueJaPassaram() {
        val eventos = listOf(
            evento("passado", agora.minusDays(30)),
            evento("longe", agora.plusDays(5)),
            evento("perto", agora.plusDays(1))
        )
        assertEquals("perto", eventos.proximo(agora)?.id)
    }

    @Test
    fun encontroAcontecendoAgoraAindaEhOProximo() {
        val eventos = listOf(
            evento("agora", agora.minusHours(1)),
            evento("amanha", agora.plusDays(1))
        )
        assertEquals("agora", eventos.proximo(agora)?.id)
    }

    @Test
    fun semEncontrosFuturosNaoHaProximo() {
        assertNull(listOf(evento("passado", agora.minusHours(4))).proximo(agora))
    }
}
