package com.borgesnath1.db.fb

import android.util.Log
import com.borgesnath1.enums.Status
import com.borgesnath1.model.Evento
import com.borgesnath1.model.Usuario
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore

private const val TAG = "FBDatabase"

class FBDatabase {
    interface Listener {
        fun onUserLoaded(user: Usuario)
        fun onUserSignOut()
        fun onEventoAdded(evento: Evento)
        fun onEventoUpdated(evento: Evento)
        fun onEventoRemoved(evento: Evento)
        fun onAmigosChanged(amigos: List<Usuario>) {}
        // novos = pedidos que chegaram agora (vazio na primeira carga), para notificar só esses
        fun onPedidosChanged(pedidos: List<Usuario>, novos: List<Usuario>) {}
    }

    private val auth = Firebase.auth
    private val db = Firebase.firestore
    private var userReg: ListenerRegistration? = null
    private var eventosReg: ListenerRegistration? = null
    private var amigosReg: ListenerRegistration? = null
    private var pedidosReg: ListenerRegistration? = null
    private var listener : Listener? = null

    init {
        auth.addAuthStateListener { auth ->
            userReg?.remove()
            eventosReg?.remove()
            amigosReg?.remove()
            pedidosReg?.remove()
            val uid = auth.currentUser?.uid
            if (uid == null) {
                listener?.onUserSignOut()
                return@addAuthStateListener
            }
            // Snapshot listener (e não get()): logo após o cadastro o documento ainda
            // não existe; quando register() gravar, o listener dispara de novo.
            // Também traz de volta as edições do perfil.
            userReg = db.collection("users").document(uid)
                .addSnapshotListener { snapshot, ex ->
                    if (ex != null) return@addSnapshotListener
                    snapshot?.toObject(FBUsuario::class.java)?.let { fbUsuario ->
                        // Mantém o índice de e-mail em dia (inclusive para contas antigas)
                        atualizarIndiceEmail(uid, fbUsuario.nome)
                        listener?.onUserLoaded(fbUsuario.toUsuario(uid))
                    }
                }
            val userRef = db.collection("users").document(uid)
            amigosReg = userRef.collection("amigos").addSnapshotListener { snapshots, ex ->
                if (ex != null) {
                    Log.w(TAG, "Erro ao ouvir os amigos", ex)
                    return@addSnapshotListener
                }
                listener?.onAmigosChanged(snapshots?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(FBAmigo::class.java)?.toUsuario(doc.id)
                }.sortedBy { it.nome.lowercase() })
            }
            var primeiraCarga = true
            pedidosReg = userRef.collection("pedidos").addSnapshotListener { snapshots, ex ->
                if (ex != null) {
                    Log.w(TAG, "Erro ao ouvir os pedidos de amizade", ex)
                    return@addSnapshotListener
                }
                val todos = snapshots?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(FBAmigo::class.java)?.toUsuario(doc.id)
                }
                val novos = if (primeiraCarga) emptyList() else
                    snapshots?.documentChanges.orEmpty()
                        .filter { it.type == DocumentChange.Type.ADDED }
                        .mapNotNull { ch -> ch.document.toObject(FBAmigo::class.java).toUsuario(ch.document.id) }
                primeiraCarga = false
                listener?.onPedidosChanged(todos, novos)
            }
            // "Meus encontros": todos em que o uid está na lista membrosUids (dono ou convidado)
            eventosReg = db.collection("eventos")
                .whereArrayContains("membrosUids", uid)
                .addSnapshotListener { snapshots, ex ->
                    if (ex != null) {
                        Log.w(TAG, "Erro ao ouvir os encontros", ex)
                        return@addSnapshotListener
                    }
                    snapshots?.documentChanges?.forEach { change ->
                        val evento = change.document.toObject(FBEvento::class.java)
                            .toEvento(change.document.id)
                        when (change.type) {
                            DocumentChange.Type.ADDED -> listener?.onEventoAdded(evento)
                            DocumentChange.Type.MODIFIED -> listener?.onEventoUpdated(evento)
                            DocumentChange.Type.REMOVED -> listener?.onEventoRemoved(evento)
                        }
                    }
                }
        }
    }

    fun setListener(listener: Listener? = null) {
        this.listener = listener
    }

    fun register(user: FBUsuario) {
        if (auth.currentUser == null) throw RuntimeException("User not logged in!")
        val uid = auth.currentUser!!.uid
        db.collection("users").document(uid).set(user)
    }

    fun atualizarPerfil(nome: String, sobre: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        if (auth.currentUser == null) throw RuntimeException("User not logged in!")
        val uid = auth.currentUser!!.uid
        db.collection("users").document(uid).update("nome", nome, "sobre", sobre)
            .addOnSuccessListener { onResult(true, "Perfil atualizado!") }
            .addOnFailureListener {
                Log.w(TAG, "Erro ao atualizar perfil", it)
                onResult(false, "Não foi possível salvar o perfil. Tente de novo")
            }
    }

    // emails/{email} -> { uid, nome }: permite achar alguém pelo e-mail sem abrir
    // a leitura de users/ para todo mundo
    private fun atualizarIndiceEmail(uid: String, nome: String?) {
        val email = auth.currentUser?.email?.trim()?.lowercase() ?: return
        db.collection("emails").document(email)
            .set(FBEmail(uid = uid, nome = nome))
            .addOnFailureListener { Log.w(TAG, "Erro ao atualizar índice de e-mail", it) }
    }

    // Entrar pelo link rendezvous://cafe/{id}. Quem ainda não é membro não consegue ler o
    // encontro, então o get() falhar significa "ainda não estou nele": aí a pessoa se adiciona
    // como AGUARDANDO (as regras só permitem incluir a si mesma).
    fun entrarPorLink(eventoId: String, nome: String, onResult: (Boolean, String) -> Unit) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        val ref = db.collection("eventos").document(eventoId)
        ref.get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) onResult(true, "Você já está nesse encontro")
                else onResult(false, "Convite inválido")
            }
            .addOnFailureListener {
                ref.update(
                    "membrosUids", FieldValue.arrayUnion(uid),
                    "convidados.$uid", mapOf("nome" to nome, "status" to Status.AGUARDANDO.name)
                ).addOnSuccessListener {
                    onResult(true, "Você entrou no encontro!")
                }.addOnFailureListener { ex ->
                    Log.w(TAG, "Erro ao entrar pelo link", ex)
                    onResult(false, "Convite inválido")
                }
            }
    }

    // Dono convida alguém pelo e-mail: acha o uid no índice e adiciona ao encontro
    // como AGUARDANDO. O resultado (mensagem para o usuário) volta pelo callback.
    fun convidarPorEmail(evento: Evento, email: String, onResult: (Boolean, String) -> Unit) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        if (evento.proprietario?.id != uid) {
            onResult(false, "Só o dono do encontro pode convidar")
            return
        }
        val chave = email.trim().lowercase()
        if (chave.isEmpty()) return
        db.collection("emails").document(chave).get()
            .addOnSuccessListener { doc ->
                val convidado = doc.toObject(FBEmail::class.java)
                val convidadoUid = convidado?.uid
                when {
                    convidadoUid == null ->
                        onResult(false, "Nenhum usuário cadastrado com $chave")
                    convidadoUid == uid ->
                        onResult(false, "Você já é o dono do encontro")
                    else -> convidar(evento, convidadoUid, convidado.nome ?: chave, onResult)
                }
            }
            .addOnFailureListener {
                Log.w(TAG, "Erro ao buscar e-mail", it)
                onResult(false, "Erro ao buscar e-mail: ${it.localizedMessage}")
            }
    }

    // Convida um amigo da lista (já sabemos o uid, não precisa buscar pelo e-mail)
    fun convidarAmigo(evento: Evento, amigo: Usuario, onResult: (Boolean, String) -> Unit) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        if (evento.proprietario?.id != uid) {
            onResult(false, "Só o dono do encontro pode convidar")
            return
        }
        convidar(evento, amigo.id, amigo.nome, onResult)
    }

    private fun convidar(evento: Evento, convidadoUid: String, nome: String, onResult: (Boolean, String) -> Unit) {
        if (convidadoUid == evento.proprietario?.id) {
            onResult(false, "Você já é o dono do encontro")
            return
        }
        if (evento.convidados.orEmpty().any { it.usuario.id == convidadoUid }) {
            onResult(false, "$nome já foi convidado")
            return
        }
        db.collection("eventos").document(evento.id).update(
            "membrosUids", FieldValue.arrayUnion(convidadoUid),
            "convidados.$convidadoUid", mapOf("nome" to nome, "status" to Status.AGUARDANDO.name)
        ).addOnSuccessListener {
            onResult(true, "Convite enviado para $nome!")
        }.addOnFailureListener {
            Log.w(TAG, "Erro ao convidar", it)
            onResult(false, "Erro ao convidar: ${it.localizedMessage}")
        }
    }

    // ---- Amigos ----
    // Pedido: grava em users/{destino}/pedidos/{meuUid} com meu nome e e-mail.
    // Aceitar: cada um ganha o outro em users/{uid}/amigos e os pedidos somem.

    fun pedirAmizade(email: String, eu: Usuario, amigosAtuais: List<Usuario>, onResult: (Boolean, String) -> Unit) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        val chave = email.trim().lowercase()
        if (chave.isEmpty()) return
        db.collection("emails").document(chave).get()
            .addOnSuccessListener { doc ->
                val destino = doc.toObject(FBEmail::class.java)
                val destinoUid = destino?.uid
                when {
                    destinoUid == null -> onResult(false, "Nenhum usuário cadastrado com $chave")
                    destinoUid == uid -> onResult(false, "Esse é o seu e-mail")
                    amigosAtuais.any { it.id == destinoUid } ->
                        onResult(false, "${destino.nome ?: chave} já é seu amigo")
                    else -> db.collection("users").document(destinoUid)
                        .collection("pedidos").document(uid)
                        .set(FBAmigo(nome = eu.nome, email = eu.email, criadoEm = Timestamp.now()))
                        .addOnSuccessListener { onResult(true, "Pedido enviado para ${destino.nome ?: chave}!") }
                        .addOnFailureListener {
                            Log.w(TAG, "Erro ao pedir amizade", it)
                            onResult(false, "Erro ao enviar pedido: ${it.localizedMessage}")
                        }
                }
            }
            .addOnFailureListener {
                Log.w(TAG, "Erro ao buscar e-mail", it)
                onResult(false, "Erro ao buscar e-mail: ${it.localizedMessage}")
            }
    }

    fun aceitarAmizade(pedido: Usuario, eu: Usuario, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        val users = db.collection("users")
        val batch = db.batch()
        batch.set(users.document(uid).collection("amigos").document(pedido.id),
            FBAmigo(nome = pedido.nome, email = pedido.email, criadoEm = Timestamp.now()))
        batch.set(users.document(pedido.id).collection("amigos").document(uid),
            FBAmigo(nome = eu.nome, email = eu.email, criadoEm = Timestamp.now()))
        batch.delete(users.document(uid).collection("pedidos").document(pedido.id))
        // Se os dois tinham se pedido ao mesmo tempo, apaga o meu pedido também
        batch.delete(users.document(pedido.id).collection("pedidos").document(uid))
        batch.commit()
            .addOnSuccessListener { onResult(true, "Agora você e ${pedido.nome} são amigos!") }
            .addOnFailureListener {
                Log.w(TAG, "Erro ao aceitar amizade", it)
                onResult(false, "Erro ao aceitar: ${it.localizedMessage}")
            }
    }

    fun recusarAmizade(pedido: Usuario) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        db.collection("users").document(uid).collection("pedidos").document(pedido.id).delete()
            .addOnFailureListener { Log.w(TAG, "Erro ao recusar amizade", it) }
    }

    // Desfaz a amizade dos dois lados
    fun removerAmigo(amigo: Usuario) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        val users = db.collection("users")
        db.batch()
            .delete(users.document(uid).collection("amigos").document(amigo.id))
            .delete(users.document(amigo.id).collection("amigos").document(uid))
            .commit()
            .addOnFailureListener { Log.w(TAG, "Erro ao remover amigo", it) }
    }

    // O Firestore gera o id do documento (devolvido para a tela poder selecionar o encontro);
    // o listener avisa quando o encontro chegar
    fun add(evento: FBEvento): String {
        if (auth.currentUser == null) throw RuntimeException("User not logged in!")
        val ref = db.collection("eventos").document()
        ref.set(evento).addOnFailureListener { Log.w(TAG, "Erro ao criar encontro", it) }
        return ref.id
    }

    // Só o dono apaga (as regras do Firestore também garantem isso)
    fun remove(evento: Evento) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        if (evento.proprietario?.id != uid) return
        db.collection("eventos").document(evento.id).delete()
    }

    // Dono: muda o status do encontro.
    // Convidado: muda só o próprio status; se todos confirmarem, o encontro vira CONFIRMADO.
    // Usa transação porque lê os status de todos antes de decidir.
    fun atualizarStatus(evento: Evento, status: Status) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        val ref = db.collection("eventos").document(evento.id)
        if (evento.proprietario?.id == uid) {
            ref.update("status", status.name)
            return
        }
        db.runTransaction { transaction ->
            val fbEvento = transaction.get(ref).toObject(FBEvento::class.java)
                ?: return@runTransaction
            if (!fbEvento.convidados.containsKey(uid)) return@runTransaction
            val statusDeTodos = fbEvento.convidados.mapValues { it.value.status } + (uid to status.name)
            val updates = mutableMapOf<String, Any>("convidados.$uid.status" to status.name)
            if (statusDeTodos.values.all { it == Status.CONFIRMADO.name }) {
                updates["status"] = Status.CONFIRMADO.name
            }
            transaction.update(ref, updates)
        }
    }

    // Local do encontro (clique no mapa dos detalhes): só o dono altera
    fun atualizarLocalizacao(evento: Evento, localizacao: LatLng) {
        val uid = auth.currentUser?.uid ?: throw RuntimeException("User not logged in!")
        if (evento.proprietario?.id != uid) return
        db.collection("eventos").document(evento.id)
            .update("lat", localizacao.latitude, "lng", localizacao.longitude)
    }
}
