package com.borgesnath1.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import com.borgesnath1.localizacao.Compartilhamento
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.maps.android.compose.rememberUpdatedMarkerState
import java.time.Duration
import java.time.Instant
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.borgesnath1.MainViewModel
import com.borgesnath1.enums.Status
import com.borgesnath1.ui.theme.AppDimens
import com.borgesnath1.ui.theme.BorderSubtle
import com.borgesnath1.ui.theme.DarkSurface
import com.borgesnath1.ui.theme.GoldBadgeBg
import com.borgesnath1.ui.theme.GoldDarkBorder
import com.borgesnath1.ui.theme.GoldPrimary
import com.borgesnath1.ui.theme.StatusConfirmedGreen
import com.borgesnath1.ui.theme.StatusRefusedRed
import com.borgesnath1.ui.theme.TextGray
import com.borgesnath1.ui.theme.TextWhite
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import java.time.format.DateTimeFormatter

@Composable
fun DetalhesEventoPage(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel,
    onBack: () -> Unit = {}
) {
    val activity = LocalActivity.current as Activity
    val context = LocalContext.current
    val evento = viewModel.eventoSelecionado

    if (evento == null) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Nenhum encontro selecionado.",
                color = TextWhite)
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.padding(top = 12.dp)) {
                Text("Voltar")
            }
        }
        return
    }

    var emailConvidado by rememberSaveable { mutableStateOf("") }
    val dataFormatada = evento.data.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    val horaFormatada = evento.data.format(DateTimeFormatter.ofPattern("HH:mm"))
    val coordenadaEvento = evento.localizacao ?: LatLng(-8.0522, -34.8951)
    val isProprietario = viewModel.user?.id != null && evento.proprietario?.id == viewModel.user?.id
    val meuStatus = if (isProprietario) {
        evento.status ?: Status.AGUARDANDO
    } else {
        evento.convidados?.find { it.usuario.id == viewModel.user?.id }?.status ?: Status.AGUARDANDO
    }

    val camPosState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(coordenadaEvento, 14f)
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Localização ao vivo: ouve as posições dos membros enquanto os detalhes estão abertos
    DisposableEffect(evento.id) {
        viewModel.ouvirLocalizacoes(evento.id)
        onDispose { viewModel.ouvirLocalizacoes(null) }
    }
    var compartilhando by remember(evento.id) {
        mutableStateOf(evento.id in Compartilhamento.ativos(context))
    }
    val pedirPermissoes = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        hasLocationPermission = resultado[android.Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (hasLocationPermission) {
            Compartilhamento.ativar(context, evento.id, viewModel.user?.nome ?: "")
            compartilhando = true
        } else {
            Toast.makeText(activity, "Sem permissão de localização", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppDimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDimens.CardCornerRadius),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, GoldDarkBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            GoldBadgeBg,
                            RoundedCornerShape(50))
                        .padding(horizontal = 10.dp,
                            vertical = 4.dp)
                ) {
                    Text(
                        "Encontro",
                        fontSize = 10.sp,
                        color = GoldPrimary,
                        fontWeight = FontWeight.Bold)
                }
                Text(
                    text = evento.nome,
                    fontSize = 24.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
                Text(
                    text = "$dataFormatada • $horaFormatada",
                    fontSize = 13.sp,
                    color = GoldPrimary
                )
            }
        }

        Text(
            text = "SUA PRESENÇA",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextGray
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PresencaButton(
                texto = "✓ Confirmado",
                selecionado = meuStatus == Status.CONFIRMADO,
                corDestaque = StatusConfirmedGreen,
                onClick = {
                    viewModel.atualizarStatus(evento, Status.CONFIRMADO)
                    Toast.makeText(
                        activity,
                        "Presença confirmada!",
                        Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f)
            )
            PresencaButton(
                texto = "? Pendente",
                selecionado = meuStatus == Status.AGUARDANDO,
                corDestaque = GoldPrimary,
                onClick = {
                    viewModel.atualizarStatus(evento, Status.AGUARDANDO)
                    Toast.makeText(
                        activity,
                        "Status alterado para Pendente",
                        Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f)
            )
            PresencaButton(
                texto = "✕ Recusar",
                selecionado = meuStatus == Status.RECUSADO,
                corDestaque = StatusRefusedRed,
                onClick = {
                    viewModel.atualizarStatus(evento, Status.RECUSADO)
                    Toast.makeText(
                        activity,
                        "Convite recusado",
                        Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f)
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDimens.CardCornerRadius),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Informações do Encontro",
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp)
                HorizontalDivider(color = BorderSubtle)
                InfoRow(
                    label = "📅  DATA",
                    valor = dataFormatada)
                HorizontalDivider(color = BorderSubtle)
                InfoRow(
                    label = "⏰  HORÁRIO",
                    valor = horaFormatada)
                HorizontalDivider(color = BorderSubtle)
                InfoRow(
                    label = "📍  LOCAL",
                    valor = evento.local?.takeIf { it.isNotBlank() } ?: "Local marcado no mapa")
                if (!evento.descricao.isNullOrBlank()) {
                    HorizontalDivider(color = BorderSubtle)
                    InfoRow(
                        label = "📝  DESCRIÇÃO",
                        valor = evento.descricao
                    )
                }
            }
        }

        Text(
            text = "MAPA DO LOCAL (Toque para ajustar o ponto)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = GoldPrimary
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(AppDimens.CardCornerRadius))
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = camPosState,
                onMapClick = { novaCoordenada ->
                    if (isProprietario) {
                        viewModel.atualizarLocalizacao(evento, novaCoordenada)
                        Toast.makeText(
                            activity,
                            "Local do encontro atualizado no mapa!",
                            Toast.LENGTH_SHORT).show()
                    }
                },
                properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = true,
                    zoomControlsEnabled = true)
            ) {
                Marker(
                    state = rememberUpdatedMarkerState(position = coordenadaEvento),
                    title = evento.nome,
                    snippet = evento.local?.takeIf { it.isNotBlank() } ?: "Local do Café"
                )
                // Onde cada membro está (quem compartilhou)
                viewModel.localizacoes.forEach { membro ->
                    key(membro.uid) {
                        Marker(
                            state = rememberUpdatedMarkerState(position = membro.posicao),
                            title = membro.nome,
                            snippet = tempoDesde(membro.atualizadoEm),
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Compartilhar minha localização",
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
                Text(
                    text = if (compartilhando) "Os membros veem onde você está, mesmo com o app fechado"
                        else "${viewModel.localizacoes.size} compartilhando agora",
                    fontSize = 12.sp,
                    color = TextGray
                )
            }
            Switch(
                checked = compartilhando,
                onCheckedChange = { ligar ->
                    if (ligar) {
                        pedirPermissoes.launch(arrayOf(
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                            android.Manifest.permission.POST_NOTIFICATIONS
                        ))
                    } else {
                        Compartilhamento.desativar(context, evento.id)
                        compartilhando = false
                    }
                },
                colors = SwitchDefaults.colors(checkedTrackColor = GoldPrimary)
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDimens.CardCornerRadius),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, GoldDarkBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Chamar Amigos",
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )

                if (isProprietario) {
                    val amigosDisponiveis = viewModel.amigosParaConvidar(evento)
                    if (amigosDisponiveis.isNotEmpty()) {
                        Text(
                            text = "DA SUA LISTA DE AMIGOS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )
                        amigosDisponiveis.forEach { amigo ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "👤  ${amigo.nome}",
                                        fontSize = 14.sp,
                                        color = TextWhite,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (!amigo.email.isNullOrBlank()) {
                                        Text(
                                            text = amigo.email!!,
                                            fontSize = 11.sp,
                                            color = TextGray
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.convidarAmigo(evento, amigo) { _, mensagem ->
                                            Toast.makeText(activity, mensagem, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    border = BorderStroke(1.dp, GoldPrimary),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = GoldBadgeBg,
                                        contentColor = GoldPrimary
                                    )
                                ) {
                                    Text("+ Convidar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        HorizontalDivider(color = BorderSubtle)
                    } else if (viewModel.amigos.isEmpty()) {
                        Text(
                            text = "Adicione amigos na aba Meu Perfil para convidá-los com 1 toque.",
                            fontSize = 11.sp,
                            color = TextGray
                        )
                    }

                    Text(
                        text = "CHAMAR POR E-MAIL",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                    OutlinedTextField(
                        value = emailConvidado,
                        onValueChange = { emailConvidado = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        placeholder = {
                            Text("convidado@email.com",
                                color = TextGray) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.adicionarConvidado(evento, emailConvidado) { ok, mensagem ->
                                Toast.makeText(activity, mensagem, Toast.LENGTH_SHORT).show()
                                if (ok) emailConvidado = ""
                            }
                        },
                        enabled = emailConvidado.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Enviar Convite",
                            fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(color = BorderSubtle)
                }

                Text(
                    text = "LINK DE CONVITE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "rendezvous://cafe/${evento.id}",
                        fontSize = 12.sp,
                        color = TextGray,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("Convite Rendezvous", "rendezvous://cafe/${evento.id}"))
                            Toast.makeText(
                                activity,
                                "Link copiado!",
                                Toast.LENGTH_SHORT).show()
                        },
                        border = BorderStroke(
                            1.dp,
                            GoldPrimary)
                    ) {
                        Text(
                            "Copiar",
                            fontSize = 12.sp,
                            color = GoldPrimary)
                    }
                }
            }
        }

        val convidados = evento.convidados ?: emptyList()
        Text(
            text = "CONVIDADOS (${convidados.size})",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = GoldPrimary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDimens.CardCornerRadius),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(
                1.dp,
                BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                convidados.forEachIndexed { index, convidado ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "👤  ${convidado.usuario.nome}",
                            fontSize = 14.sp,
                            color = TextWhite,
                            fontWeight = FontWeight.Medium
                        )
                        val (textoStatus, corStatus) = when (convidado.status) {
                            Status.CONFIRMADO -> "Confirmado" to GoldPrimary
                            Status.RECUSADO -> "Recusado" to StatusRefusedRed
                            Status.CANCELADO -> "Cancelado" to StatusRefusedRed
                            else -> "Pendente" to TextGray
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    GoldBadgeBg,
                                    RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = textoStatus,
                                fontSize = 11.sp,
                                color = corStatus
                            )
                        }
                    }
                    if (index < convidados.lastIndex) {
                        HorizontalDivider(color = BorderSubtle)
                    }
                }
            }
        }
    }
}

@Composable
private fun PresencaButton(
    texto: String,
    selecionado: Boolean,
    corDestaque: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        border = BorderStroke(
            1.dp,
            if (selecionado) corDestaque else BorderSubtle),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selecionado) GoldBadgeBg else DarkSurface,
            contentColor = if (selecionado) corDestaque else TextGray
        )
    ) {
        Text(
            text = texto,
            fontSize = 11.sp,
            maxLines = 1,
            fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InfoRow(label: String, valor: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextGray)
        Text(
            text = valor,
            fontSize = 15.sp,
            color = TextWhite,
            fontWeight = FontWeight.SemiBold)
    }
}

// "agora", "há 5 min", "há 2 h"
private fun tempoDesde(instante: Instant?): String {
    if (instante == null) return ""
    val minutos = Duration.between(instante, Instant.now()).toMinutes()
    return when {
        minutos < 1 -> "agora"
        minutos < 60 -> "há $minutos min"
        else -> "há ${minutos / 60} h"
    }
}
