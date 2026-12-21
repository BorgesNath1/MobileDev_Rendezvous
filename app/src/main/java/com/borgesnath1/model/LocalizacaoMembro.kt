package com.borgesnath1.model

import com.google.android.gms.maps.model.LatLng
import java.time.Instant

// Última posição que um membro compartilhou num encontro
data class LocalizacaoMembro(
    val uid: String,
    val nome: String,
    val posicao: LatLng,
    val atualizadoEm: Instant?
)
