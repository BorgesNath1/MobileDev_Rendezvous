package com.borgesnath1.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.borgesnath1.MainViewModel
import com.borgesnath1.enums.Status
import com.borgesnath1.model.Convidado
import com.borgesnath1.ui.theme.GoldBadgeBg
import com.borgesnath1.ui.theme.GoldPrimary
import com.borgesnath1.ui.theme.TextGray
import com.borgesnath1.ui.theme.TextWhite
import com.google.android.gms.maps.model.LatLng
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CriaEvento(
    modifier: Modifier = Modifier.Companion,
    viewModel: MainViewModel,
    onEventoCriado: () -> Unit = {}
) {
    val activity = LocalActivity.current as Activity

    var nomeEncontro by rememberSaveable { mutableStateOf("") }
    var dataSelecionada by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(2)) }
    var horaSelecionada by rememberSaveable { mutableStateOf(LocalTime.of(9, 0)) }
    var mostrarModalData by rememberSaveable { mutableStateOf(false) }
    var mostrarModalHora by rememberSaveable { mutableStateOf(false) }
    var mostrarModalCafe by rememberSaveable { mutableStateOf(false) }
    var localCafe by rememberSaveable { mutableStateOf("") }
    var latSelecionada by rememberSaveable { mutableStateOf<Double?>(null) }
    var lngSelecionada by rememberSaveable { mutableStateOf<Double?>(null) }
    var descricao by rememberSaveable { mutableStateOf("") }

    val localizacaoSelecionada = if (latSelecionada != null && lngSelecionada != null) {
        LatLng(latSelecionada!!, lngSelecionada!!)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "Marcar um Café",
                fontSize = 28.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
            Text(
                text = "Simples e sem complicação",
                fontSize = 15.sp,
                fontStyle = FontStyle.Italic,
                color = GoldPrimary
            )
        }

        OutlinedTextField(
            value = nomeEncontro,
            onValueChange = { nomeEncontro = it },
            label = { Text("NOME DO ENCONTRO", color = GoldPrimary, fontSize = 11.sp) },
            placeholder = { Text("Ex: Café da manhã na Figueira", color = TextGray) },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = dataSelecionada.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                onValueChange = {},
                enabled = false,
                label = { Text("DATA", color = GoldPrimary, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = TextWhite,
                    disabledBorderColor = TextGray
                ),
                modifier = Modifier
                    .weight(1f)
                    .clickable { mostrarModalData = true }
            )
            OutlinedTextField(
                value = horaSelecionada.format(DateTimeFormatter.ofPattern("HH:mm")),
                onValueChange = {},
                enabled = false,
                label = { Text("HORÁRIO", color = GoldPrimary, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = TextWhite,
                    disabledBorderColor = TextGray
                ),
                modifier = Modifier
                    .weight(1f)
                    .clickable { mostrarModalHora = true }
            )
        }

        if (mostrarModalData) {
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = dataSelecionada.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            )
            DatePickerDialog(
                onDismissRequest = { mostrarModalData = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dataSelecionada = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        mostrarModalData = false
                    }) { Text("Confirmar") }
                },
                dismissButton = {
                    TextButton(onClick = { mostrarModalData = false }) { Text("Cancelar") }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        if (mostrarModalHora) {
            val timePickerState = rememberTimePickerState(
                initialHour = horaSelecionada.hour,
                initialMinute = horaSelecionada.minute,
                is24Hour = true
            )
            AlertDialog(
                onDismissRequest = { mostrarModalHora = false },
                confirmButton = {
                    TextButton(onClick = {
                        horaSelecionada = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        mostrarModalHora = false
                    }) { Text("Confirmar") }
                },
                dismissButton = {
                    TextButton(onClick = { mostrarModalHora = false }) { Text("Cancelar") }
                },
                text = { TimePicker(state = timePickerState) }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = localCafe.ifBlank { "Nenhum café selecionado" },
                onValueChange = {},
                enabled = false,
                label = { Text("CAFÉ / LOCAL", color = GoldPrimary, fontSize = 11.sp) },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar café no mapa",
                        tint = GoldPrimary
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = if (localCafe.isNotBlank()) TextWhite else TextGray,
                    disabledBorderColor = if (localizacaoSelecionada != null) GoldPrimary else TextGray
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { mostrarModalCafe = true }
            )

            OutlinedButton(
                onClick = { mostrarModalCafe = true },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, GoldPrimary),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = GoldBadgeBg,
                    contentColor = GoldPrimary
                )
            ) {
                Text(
                    text = if (localizacaoSelecionada == null) "📍  Buscar e Selecionar Café no Mapa"
                    else "📍  Alterar Café Selecionado no Mapa",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (mostrarModalCafe) {
            BuscaCafeModal(
                localInicial = localCafe,
                coordenadaInicial = localizacaoSelecionada,
                onDismiss = { mostrarModalCafe = false },
                onConfirmar = { nomeEscolhido, coordEscolhida ->
                    localCafe = nomeEscolhido
                    latSelecionada = coordEscolhida.latitude
                    lngSelecionada = coordEscolhida.longitude
                    mostrarModalCafe = false
                }
            )
        }

        OutlinedTextField(
            value = descricao,
            onValueChange = { descricao = it },
            label = { Text("DESCRIÇÃO", color = GoldPrimary, fontSize = 11.sp) },
            placeholder = { Text("Detalhes sobre o propósito do encontro...", color = TextGray) },
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        )

        val podeCriar = nomeEncontro.isNotBlank() && localCafe.isNotBlank() && localizacaoSelecionada != null

        Button(
            onClick = {
                val criador = viewModel.user ?: return@Button
                val coordenada = localizacaoSelecionada ?: return@Button
                viewModel.add(
                    nome = nomeEncontro.trim(),
                    data = LocalDateTime.of(dataSelecionada, horaSelecionada),
                    local = localCafe.trim(),
                    descricao = descricao.trim(),
                    localizacao = coordenada,
                    status = Status.CONFIRMADO,
                    proprietario = criador,
                    convidados = listOf(Convidado(criador, Status.CONFIRMADO))
                )
                Toast.makeText(activity, "Encontro '$nomeEncontro' criado!", Toast.LENGTH_LONG).show()
                nomeEncontro = ""
                localCafe = ""
                latSelecionada = null
                lngSelecionada = null
                descricao = ""
                onEventoCriado()
            },
            enabled = podeCriar,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Marcar Café", fontWeight = FontWeight.Bold)
        }

        if (nomeEncontro.isNotBlank() && localizacaoSelecionada == null) {
            Text(
                text = "Selecione o café no mapa para liberar a criação do encontro",
                fontSize = 12.sp,
                color = TextGray
            )
        }
    }
}
