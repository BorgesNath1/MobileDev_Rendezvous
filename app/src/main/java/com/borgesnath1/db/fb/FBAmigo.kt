package com.borgesnath1.db.fb

import com.borgesnath1.model.Usuario
import com.google.firebase.Timestamp

// Documento de users/{uid}/amigos/{amigoUid} e de users/{uid}/pedidos/{deUid}
// (no pedido, os dados são de quem pediu)
class FBAmigo(
    var nome: String? = null,
    var email: String? = null,
    var criadoEm: Timestamp? = null
) {
    fun toUsuario(uid: String) = Usuario(id = uid, nome = nome ?: "", email = email, contatos = emptyList())
}
