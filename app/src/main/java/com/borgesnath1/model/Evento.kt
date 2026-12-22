package com.borgesnath1.model

import com.borgesnath1.enums.Status
import com.google.android.gms.maps.model.LatLng
import java.time.Duration
import java.time.LocalDateTime

data class Evento (
    val id: String,   // id do documento no Firestore (eventos/{id})
    val nome: String,
    val data: LocalDateTime,
    val local: String? = null,
    val descricao: String? = null,
    val localizacao: LatLng? = null,
    val status: Status? = Status.AGUARDANDO,
    val proprietario: Usuario?,
    val convidados: List<Convidado>?
)

// Até quanto tempo depois do horário o encontro ainda conta como acontecendo
val DURACAO_ENCONTRO: Duration = Duration.ofHours(3)

// O encontro mais perto de acontecer (ou acontecendo agora); null se todos já passaram
fun List<Evento>.proximo(agora: LocalDateTime = LocalDateTime.now()): Evento? =
    filter { it.data.plus(DURACAO_ENCONTRO).isAfter(agora) }.minByOrNull { it.data }
