package com.borgesnath1

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.borgesnath1.db.fb.FBDatabase
import com.borgesnath1.db.fb.FBLocalizacoes
import com.borgesnath1.db.fb.toFBEvento
import com.borgesnath1.enums.Status
import com.borgesnath1.lembretes.Lembretes
import com.borgesnath1.model.Convidado
import com.borgesnath1.model.Evento
import com.borgesnath1.model.LocalizacaoMembro
import com.borgesnath1.model.Usuario
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.firestore.ListenerRegistration
import java.time.LocalDateTime

class MainViewModel(private val db: FBDatabase, private val lembretes: Lembretes) : ViewModel(), FBDatabase.Listener {
    // Usuário logado, carregado do Firestore (users/{uid})
    private val _user = mutableStateOf<Usuario?>(null)

    // Encontros vindos do Firestore; um map id -> encontro facilita atualizar um encontro
    private val _eventos = mutableStateMapOf<String, Evento>()

    // Guarda só o id: quando o encontro muda no Firestore, a tela de detalhes mostra a versão nova
    private val _eventoSelecionadoId = mutableStateOf<String?>(null)
    var eventoSelecionado: Evento?
        get() = _eventoSelecionadoId.value?.let { _eventos[it] } ?: eventos.firstOrNull()
        set(value) { _eventoSelecionadoId.value = value?.id }

    val user : Usuario?
        get() = _user.value

    // Mais próximo primeiro (a Home mostra o primeiro como "Próximo encontro")
    val eventos : List<Evento>
        get() = _eventos.values.sortedBy { it.data }

    // Localização ao vivo dos membros do encontro aberto nos detalhes
    private val _localizacoes = mutableStateListOf<LocalizacaoMembro>()
    val localizacoes: List<LocalizacaoMembro>
        get() = _localizacoes
    private var localizacoesReg: ListenerRegistration? = null

    // Amigos e pedidos de amizade recebidos (users/{uid}/amigos e /pedidos)
    private val _amigos = mutableStateListOf<Usuario>()
    val amigos: List<Usuario>
        get() = _amigos
    private val _pedidosDeAmizade = mutableStateListOf<Usuario>()
    val pedidosDeAmizade: List<Usuario>
        get() = _pedidosDeAmizade

    init {
        db.setListener(this)
    }

    // Chamado pela tela de detalhes ao abrir um encontro (null ao sair)
    fun ouvirLocalizacoes(eventoId: String?) {
        localizacoesReg?.remove()
        localizacoesReg = null
        _localizacoes.clear()
        if (eventoId == null) return
        localizacoesReg = FBLocalizacoes.ouvir(eventoId) {
            _localizacoes.clear()
            _localizacoes.addAll(it)
        }
    }

    override fun onCleared() {
        localizacoesReg?.remove()
    }

    override fun onUserLoaded(user: Usuario) {
        _user.value = user
        // Encontros podem chegar antes do perfil; reagenda sabendo quem é o usuário
        _eventos.values.forEach { lembretes.agendar(it, user.id) }
    }

    override fun onUserSignOut() {
        _user.value = null
        _eventos.clear()
        _eventoSelecionadoId.value = null
        ouvirLocalizacoes(null)
        lembretes.cancelarTodos()
        _amigos.clear()
        _pedidosDeAmizade.clear()
    }

    // A cada encontro que chega ou muda, (re)agenda o lembrete e o fim do compartilhamento
    override fun onEventoAdded(evento: Evento) {
        _eventos[evento.id] = evento
        lembretes.agendar(evento, user?.id)
    }

    override fun onEventoUpdated(evento: Evento) {
        _eventos[evento.id] = evento
        lembretes.agendar(evento, user?.id)
    }

    override fun onEventoRemoved(evento: Evento) {
        _eventos.remove(evento.id)
        lembretes.cancelar(evento.id)
    }

    override fun onAmigosChanged(amigos: List<Usuario>) {
        _amigos.clear()
        _amigos.addAll(amigos)
    }

    override fun onPedidosChanged(pedidos: List<Usuario>, novos: List<Usuario>) {
        _pedidosDeAmizade.clear()
        _pedidosDeAmizade.addAll(pedidos)
        novos.forEach { lembretes.avisarPedidoDeAmizade(it.nome) }
    }

    // ---- Amigos ----
    fun pedirAmizade(email: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val eu = user ?: return
        db.pedirAmizade(email, eu, amigos, onResult)
    }

    fun aceitarAmizade(pedido: Usuario, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val eu = user ?: return
        db.aceitarAmizade(pedido, eu, onResult)
    }

    fun recusarAmizade(pedido: Usuario) {
        db.recusarAmizade(pedido)
    }

    fun removerAmigo(amigo: Usuario) {
        db.removerAmigo(amigo)
    }

    // Só o dono convida; amigos que já estão no encontro ficam de fora
    fun amigosParaConvidar(evento: Evento): List<Usuario> =
        amigos.filter { amigo -> evento.convidados.orEmpty().none { it.usuario.id == amigo.id } }

    fun convidarAmigo(evento: Evento, amigo: Usuario, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        db.convidarAmigo(evento, amigo, onResult)
    }

    fun atualizarPerfil(nome: String, sobre: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        db.atualizarPerfil(nome, sobre, onResult)
    }

    // Só o dono apaga; para convidados não faz nada
    fun remove (evento: Evento){
        db.remove(evento)
    }

    fun add (
        nome: String,
        data: LocalDateTime,
        local: String,
        descricao: String,
        localizacao: LatLng,
        status: Status,
        proprietario: Usuario,
        convidados: List<Convidado>
    ){
        val novoEvento = Evento(
            id = "",
            nome = nome,
            data = data,
            local = local.ifBlank { null },
            descricao = descricao.ifBlank { null },
            localizacao = localizacao,
            status = status,
            proprietario = proprietario,
            convidados = convidados
        )
        _eventoSelecionadoId.value = db.add(novoEvento.toFBEvento())
    }

    fun atualizarStatus(evento: Evento, novoStatus: Status) {
        db.atualizarStatus(evento, novoStatus)
    }

    // Link de convite: entra no encontro e já deixa ele selecionado para abrir os detalhes
    fun entrarPorLink(eventoId: String, onResult: (Boolean, String) -> Unit) {
        val nome = user?.nome ?: ""
        db.entrarPorLink(eventoId, nome) { ok, mensagem ->
            if (ok) _eventoSelecionadoId.value = eventoId
            onResult(ok, mensagem)
        }
    }

    fun adicionarConvidado(evento: Evento, email: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        db.convidarPorEmail(evento, email, onResult)
    }

    fun atualizarLocalizacao(evento: Evento, novaLocalizacao: LatLng) {
        db.atualizarLocalizacao(evento, novaLocalizacao)
    }
}

class MainViewModelFactory(private val db : FBDatabase, private val lembretes: Lembretes) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(db, lembretes) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
