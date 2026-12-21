package com.borgesnath1.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.borgesnath1.ui.theme.AppDimens
import com.borgesnath1.ui.theme.BlackBackground
import com.borgesnath1.ui.theme.BorderSubtle
import com.borgesnath1.ui.theme.DarkSurface
import com.borgesnath1.ui.theme.GoldBadgeBg
import com.borgesnath1.ui.theme.GoldDarkBorder
import com.borgesnath1.ui.theme.GoldPrimary
import com.borgesnath1.ui.theme.TextGray
import com.borgesnath1.ui.theme.TextWhite
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.PlaceTypes
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.SearchByTextRequest
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG_PLACES = "BuscaCafeModal"
private val COORDENADA_PADRAO = LatLng(-8.0522, -34.8951)

private data class SugestaoCafe(
    val placeId: String?,
    val nome: String,
    val endereco: String,
    val coordenada: LatLng? = null
)

@SuppressLint("MissingPermission")
@Composable
fun BuscaCafeModal(
    localInicial: String,
    coordenadaInicial: LatLng?,
    onDismiss: () -> Unit,
    onConfirmar: (nomeLocal: String, coordenada: LatLng) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val hasLocationPermission = remember {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    val placesDisponivel = remember { Places.isInitialized() }
    val placesClient = remember(placesDisponivel) {
        if (placesDisponivel) Places.createClient(context) else null
    }

    var textoBusca by remember { mutableStateOf(localInicial) }
    var nomeSelecionado by remember { mutableStateOf(localInicial) }
    var enderecoSelecionado by remember { mutableStateOf("") }
    var coordenadaSelecionada by remember { mutableStateOf(coordenadaInicial ?: COORDENADA_PADRAO) }
    var pontoDefinido by remember { mutableStateOf(coordenadaInicial != null || localInicial.isNotBlank()) }
    var carregando by remember { mutableStateOf(false) }
    var mensagemAviso by remember {
        mutableStateOf(
            if (!placesDisponivel) {
                "Busca automática indisponível sem chave do Places configurada. Digite o nome do café e toque no mapa para marcar o local."
            } else null
        )
    }
    var sugestoes by remember { mutableStateOf<List<SugestaoCafe>>(emptyList()) }
    var sessionToken by remember { mutableStateOf(AutocompleteSessionToken.newInstance()) }
    var ignorarProximaBusca by remember { mutableStateOf(localInicial.isNotBlank()) }

    val camPosState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(coordenadaSelecionada, 14f)
    }

    LaunchedEffect(Unit) {
        if (coordenadaInicial == null && hasLocationPermission) {
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null && !pontoDefinido) {
                        val atual = LatLng(loc.latitude, loc.longitude)
                        coordenadaSelecionada = atual
                        scope.launch {
                            camPosState.animate(CameraUpdateFactory.newLatLngZoom(atual, 14f))
                        }
                    }
                }
        }
    }

    LaunchedEffect(textoBusca) {
        if (ignorarProximaBusca) {
            ignorarProximaBusca = false
            return@LaunchedEffect
        }
        val consulta = textoBusca.trim()
        if (consulta.length < 2 || placesClient == null) {
            sugestoes = emptyList()
            return@LaunchedEffect
        }

        delay(350)
        carregando = true
        val centro = camPosState.position.target
        val delta = 0.20
        val bounds = RectangularBounds.newInstance(
            LatLng((centro.latitude - delta).coerceIn(-89.9, 89.9), (centro.longitude - delta).coerceIn(-179.9, 179.9)),
            LatLng((centro.latitude + delta).coerceIn(-89.9, 89.9), (centro.longitude + delta).coerceIn(-179.9, 179.9))
        )

        val request = FindAutocompletePredictionsRequest.builder()
            .setQuery(consulta)
            .setSessionToken(sessionToken)
            .setLocationBias(bounds)
            .build()

        placesClient.findAutocompletePredictions(request)
            .addOnSuccessListener { response ->
                carregando = false
                mensagemAviso = null
                sugestoes = response.autocompletePredictions.take(6).map { it.toSugestaoCafe() }
            }
            .addOnFailureListener { ex ->
                carregando = false
                Log.w(TAG_PLACES, "Erro ao buscar sugestões do Places", ex)
                sugestoes = emptyList()
                mensagemAviso = "Não foi possível buscar sugestões do Places. Você pode digitar o nome e tocar no mapa para marcar."
            }
    }

    fun buscarCafesNaArea() {
        if (placesClient == null) return
        carregando = true
        mensagemAviso = null
        val placeFields = listOf(
            Place.Field.ID,
            Place.Field.DISPLAY_NAME,
            Place.Field.FORMATTED_ADDRESS,
            Place.Field.LOCATION
        )
        val request = SearchByTextRequest.builder("cafeteria café", placeFields)
            .setIncludedType(PlaceTypes.CAFE)
            .setLocationBias(CircularBounds.newInstance(camPosState.position.target, 3500.0))
            .setMaxResultCount(8)
            .build()

        placesClient.searchByText(request)
            .addOnSuccessListener { response ->
                carregando = false
                val encontrados = response.places.mapNotNull { place ->
                    val loc = place.location ?: return@mapNotNull null
                    SugestaoCafe(
                        placeId = place.id,
                        nome = place.displayName ?: "Cafeteria",
                        endereco = place.formattedAddress ?: "",
                        coordenada = loc
                    )
                }
                sugestoes = encontrados
                if (encontrados.isEmpty()) {
                    mensagemAviso = "Nenhuma cafeteria encontrada nesta área do mapa."
                }
            }
            .addOnFailureListener { ex ->
                carregando = false
                Log.w(TAG_PLACES, "Erro ao buscar cafés próximos", ex)
                mensagemAviso = "Não foi possível buscar cafés nesta área. Verifique a Places API (New) ou marque direto no mapa."
            }
    }

    fun aplicarSelecao(nome: String, endereco: String, coord: LatLng) {
        nomeSelecionado = nome
        enderecoSelecionado = endereco
        coordenadaSelecionada = coord
        pontoDefinido = true
        sugestoes = emptyList()
        ignorarProximaBusca = true
        textoBusca = montarRotuloLocal(nome, endereco)
        scope.launch {
            camPosState.animate(CameraUpdateFactory.newLatLngZoom(coord, 16f))
        }
    }

    fun selecionarSugestao(item: SugestaoCafe) {
        if (item.coordenada != null) {
            aplicarSelecao(item.nome, item.endereco, item.coordenada)
            return
        }
        val pid = item.placeId ?: return
        val client = placesClient ?: return
        carregando = true
        val placeFields = listOf(
            Place.Field.ID,
            Place.Field.DISPLAY_NAME,
            Place.Field.FORMATTED_ADDRESS,
            Place.Field.LOCATION
        )
        val fetchRequest = FetchPlaceRequest.builder(pid, placeFields)
            .setSessionToken(sessionToken)
            .build()
        sessionToken = AutocompleteSessionToken.newInstance()

        client.fetchPlace(fetchRequest)
            .addOnSuccessListener { response ->
                carregando = false
                val place = response.place
                val coord = place.location ?: coordenadaSelecionada
                aplicarSelecao(
                    nome = place.displayName ?: item.nome,
                    endereco = place.formattedAddress ?: item.endereco,
                    coord = coord
                )
            }
            .addOnFailureListener { ex ->
                carregando = false
                Log.w(TAG_PLACES, "Erro ao carregar detalhes do local", ex)
                mensagemAviso = "Não foi possível obter a coordenada desse local. Toque no mapa para marcar o ponto."
            }
    }

    fun resolverEnderecoPorToque(coord: LatLng) {
        coordenadaSelecionada = coord
        pontoDefinido = true
        sugestoes = emptyList()

        if (!Geocoder.isPresent()) return
        val geocoder = Geocoder(context, Locale.forLanguageTag("pt-BR"))
        geocoder.getFromLocation(coord.latitude, coord.longitude, 1) { enderecos ->
            val end = enderecos.firstOrNull() ?: return@getFromLocation
            val ruaOuLocal = listOfNotNull(end.thoroughfare, end.subThoroughfare)
                .joinToString(", ")
                .ifBlank { end.featureName ?: "" }
            val bairro = end.subLocality ?: end.locality ?: ""
            val resumoEndereco = listOf(ruaOuLocal, bairro)
                .filter { it.isNotBlank() }
                .joinToString(" - ")

            scope.launch(Dispatchers.Main) {
                if (textoBusca.isBlank()) {
                    val rotulo = resumoEndereco.ifBlank { "Ponto marcado no mapa" }
                    nomeSelecionado = rotulo
                    enderecoSelecionado = ""
                    ignorarProximaBusca = true
                    textoBusca = rotulo
                } else {
                    nomeSelecionado = textoBusca.trim()
                    enderecoSelecionado = resumoEndereco
                }
            }
        }
    }

    val rotuloConfirmacao = remember(textoBusca, nomeSelecionado, enderecoSelecionado, pontoDefinido) {
        val digitado = textoBusca.trim()
        when {
            digitado.isNotBlank() -> digitado
            nomeSelecionado.isNotBlank() -> montarRotuloLocal(nomeSelecionado, enderecoSelecionado)
            pontoDefinido -> "Ponto marcado no mapa"
            else -> ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(AppDimens.CardCornerRadius),
            color = BlackBackground,
            border = BorderStroke(1.dp, GoldDarkBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buscar Café no Mapa",
                            fontSize = 22.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(
                            text = "Pesquise uma cafeteria ou toque no mapa",
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic,
                            color = GoldPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = TextGray
                        )
                    }
                }

                OutlinedTextField(
                    value = textoBusca,
                    onValueChange = {
                        textoBusca = it
                        nomeSelecionado = it.trim()
                    },
                    singleLine = true,
                    label = { Text("CAFETERIA OU ENDEREÇO", color = GoldPrimary, fontSize = 11.sp) },
                    placeholder = { Text("Ex: Café Bom Dia, Boa Viagem...", color = TextGray) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = GoldPrimary)
                    },
                    trailingIcon = {
                        if (textoBusca.isNotEmpty()) {
                            IconButton(onClick = {
                                textoBusca = ""
                                nomeSelecionado = ""
                                enderecoSelecionado = ""
                                sugestoes = emptyList()
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar", tint = TextGray)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (placesDisponivel) {
                    OutlinedButton(
                        onClick = { buscarCafesNaArea() },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, GoldDarkBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GoldBadgeBg,
                            contentColor = GoldPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalCafe,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text("Ver cafeterias nesta área do mapa", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (carregando) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = GoldPrimary
                    )
                }

                if (mensagemAviso != null) {
                    Text(
                        text = mensagemAviso!!,
                        fontSize = 11.sp,
                        color = TextGray
                    )
                }

                if (sugestoes.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, GoldDarkBorder)
                    ) {
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(sugestoes) { item ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selecionarSugestao(item) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "☕  ${item.nome}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.endereco.isNotBlank()) {
                                        Text(
                                            text = item.endereco,
                                            fontSize = 11.sp,
                                            color = TextGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider(color = BorderSubtle)
                            }
                            item {
                                Text(
                                    text = "Google",
                                    fontSize = 10.sp,
                                    color = TextGray,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(AppDimens.CardCornerRadius))
                ) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = camPosState,
                        onMapClick = { novaCoordenada ->
                            resolverEnderecoPorToque(novaCoordenada)
                        },
                        properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
                        uiSettings = MapUiSettings(
                            myLocationButtonEnabled = hasLocationPermission,
                            zoomControlsEnabled = true
                        )
                    ) {
                        Marker(
                            state = rememberUpdatedMarkerState(position = coordenadaSelecionada),
                            title = rotuloConfirmacao.ifBlank { "Local do Encontro" },
                            snippet = "Toque no mapa para ajustar o ponto"
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "LOCAL SELECIONADO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )
                        Text(
                            text = if (rotuloConfirmacao.isNotBlank()) "📍 $rotuloConfirmacao"
                            else "Busque um café acima ou toque em um ponto no mapa",
                            fontSize = 13.sp,
                            color = if (rotuloConfirmacao.isNotBlank()) TextWhite else TextGray,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            onConfirmar(
                                rotuloConfirmacao.ifBlank { "Local marcado no mapa" },
                                coordenadaSelecionada
                            )
                        },
                        enabled = pontoDefinido || rotuloConfirmacao.isNotBlank(),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                    ) {
                        Text("Selecionar Café", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun AutocompletePrediction.toSugestaoCafe(): SugestaoCafe = SugestaoCafe(
    placeId = placeId,
    nome = getPrimaryText(null).toString(),
    endereco = getSecondaryText(null).toString()
)

private fun montarRotuloLocal(nome: String, endereco: String?): String {
    val n = nome.trim()
    val e = endereco?.trim().orEmpty()
    return when {
        n.isEmpty() -> e
        e.isEmpty() || e.equals(n, ignoreCase = true) -> n
        e.startsWith(n, ignoreCase = true) -> e
        else -> "$n — $e"
    }
}
