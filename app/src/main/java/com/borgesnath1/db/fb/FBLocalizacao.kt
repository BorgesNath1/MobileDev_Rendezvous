package com.borgesnath1.db.fb

import android.util.Log
import com.borgesnath1.model.LocalizacaoMembro
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore

private const val TAG = "FBLocalizacao"

// Documento de eventos/{id}/localizacoes/{uid}
class FBLocalizacao {
    var nome: String? = null
    var lat: Double? = null
    var lng: Double? = null
    var atualizadoEm: Timestamp? = null

    fun toLocalizacaoMembro(uid: String): LocalizacaoMembro? {
        val lat = lat ?: return null
        val lng = lng ?: return null
        return LocalizacaoMembro(uid, nome ?: "", LatLng(lat, lng), atualizadoEm?.toDate()?.toInstant())
    }
}

// Separado do FBDatabase porque também é usado pelo serviço em segundo plano,
// que não precisa dos listeners de usuário e encontros
object FBLocalizacoes {
    private val db get() = Firebase.firestore

    private fun ref(eventoId: String, uid: String) =
        db.collection("eventos").document(eventoId).collection("localizacoes").document(uid)

    // Grava a mesma posição em todos os encontros em que o usuário está compartilhando
    fun enviar(eventoIds: Collection<String>, nome: String, posicao: LatLng) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        if (eventoIds.isEmpty()) return
        val fb = FBLocalizacao().apply {
            this.nome = nome
            lat = posicao.latitude
            lng = posicao.longitude
            atualizadoEm = Timestamp.now()
        }
        val batch = db.batch()
        eventoIds.forEach { batch.set(ref(it, uid), fb) }
        batch.commit().addOnFailureListener { Log.w(TAG, "Erro ao enviar localização", it) }
    }

    fun remover(eventoId: String) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        ref(eventoId, uid).delete()
            .addOnFailureListener { Log.w(TAG, "Erro ao remover localização", it) }
    }

    fun ouvir(eventoId: String, onChange: (List<LocalizacaoMembro>) -> Unit): ListenerRegistration =
        db.collection("eventos").document(eventoId).collection("localizacoes")
            .addSnapshotListener { snapshots, ex ->
                if (ex != null) {
                    Log.w(TAG, "Erro ao ouvir localizações", ex)
                    return@addSnapshotListener
                }
                onChange(snapshots?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(FBLocalizacao::class.java)?.toLocalizacaoMembro(doc.id)
                })
            }
}
