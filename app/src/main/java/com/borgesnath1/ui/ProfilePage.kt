package com.borgesnath1.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.borgesnath1.MainViewModel
import com.borgesnath1.R
import com.borgesnath1.ui.theme.AppDimens
import com.borgesnath1.ui.theme.BorderSubtle
import com.borgesnath1.ui.theme.DarkSurface
import com.borgesnath1.ui.theme.GoldBadgeBg
import com.borgesnath1.ui.theme.GoldDarkBorder
import com.borgesnath1.ui.theme.GoldPrimary
import com.borgesnath1.ui.theme.StatusRefusedRed
import com.borgesnath1.ui.theme.TextDarkOnGold
import com.borgesnath1.ui.theme.TextGray
import com.borgesnath1.ui.theme.TextWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun ProfilePage(
    modifier: Modifier = Modifier.Companion,
    viewModel: MainViewModel
) {
    val usuario = viewModel.user
    val activity = LocalActivity.current as Activity

    var nome by rememberSaveable(usuario) { mutableStateOf(usuario?.nome ?: "") }
    var sobre by rememberSaveable(usuario) { mutableStateOf(usuario?.sobre ?: "") }
    var mostrarModalAmigos by rememberSaveable { mutableStateOf(false) }
    var confirmarLogout by rememberSaveable { mutableStateOf(false) }

    val emailUsuario = usuario?.email?.takeIf { it.isNotBlank() }
        ?: Firebase.auth.currentUser?.email.orEmpty()

    val eventos = viewModel.eventos
    val amigos = viewModel.amigos
    val pedidos = viewModel.pedidosDeAmizade

    val criadosCount = eventos.count { usuario?.id != null && it.proprietario?.id == usuario.id }
    val convidadoCount = eventos.count { usuario?.id != null && it.proprietario?.id != usuario.id }

    val houveAlteracao = nome.trim() != (usuario?.nome ?: "") || sobre.trim() != (usuario?.sobre ?: "")
    val podeSalvar = nome.trim().isNotBlank() && houveAlteracao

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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.pessoa),
                    contentDescription = "Foto de perfil",
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .border(2.dp, GoldPrimary, CircleShape),
                    contentScale = ContentScale.Crop
                )

                Text(
                    text = (usuario?.nome?.ifBlank { nome } ?: nome).ifBlank { "Meu Perfil" },
                    fontSize = 24.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    textAlign = TextAlign.Center
                )

                if (emailUsuario.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GoldBadgeBg)
                            .border(1.dp, GoldDarkBorder, RoundedCornerShape(50))
                            .clickable {
                                val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("E-mail Rendezvous", emailUsuario))
                                Toast.makeText(activity, "E-mail copiado!", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "✉️  $emailUsuario  •  Copiar",
                            fontSize = 11.sp,
                            color = GoldPrimary
                        )
                    }
                }

                val bioExibida = (usuario?.sobre ?: sobre).trim()
                if (bioExibida.isNotBlank()) {
                    Text(
                        text = bioExibida,
                        fontSize = 13.sp,
                        color = TextGray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ResumoCard(
                valor = "$criadosCount",
                legenda = "criados",
                modifier = Modifier.weight(1f)
            )
            ResumoCard(
                valor = "$convidadoCount",
                legenda = "convidado",
                modifier = Modifier.weight(1f)
            )
            ResumoCard(
                valor = "${amigos.size}",
                legenda = "amigos",
                modifier = Modifier
                    .weight(1f)
                    .clickable { mostrarModalAmigos = true }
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Meus Amigos",
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    if (pedidos.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .background(GoldPrimary, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${pedidos.size} novo(s)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDarkOnGold
                            )
                        }
                    }
                }

                Text(
                    text = if (pedidos.isNotEmpty()) {
                        "Você tem ${pedidos.size} solicitação(ões) de amizade pendente(s) e ${amigos.size} amigo(s) na sua lista."
                    } else {
                        "Gerencie sua lista de amigos para convidá-los com 1 toque nos seus encontros."
                    },
                    fontSize = 13.sp,
                    color = TextGray
                )

                OutlinedButton(
                    onClick = { mostrarModalAmigos = true },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, GoldPrimary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = GoldBadgeBg,
                        contentColor = GoldPrimary
                    )
                ) {
                    Text(
                        text = if (pedidos.isNotEmpty()) {
                            "👥  Abrir Lista de Amigos (${pedidos.size} pendente)"
                        } else {
                            "👥  Abrir Lista de Amigos (${amigos.size})"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDimens.CardCornerRadius),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "DADOS CADASTRAIS",
                    fontSize = 12.sp,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = nome,
                    singleLine = true,
                    label = { Text(text = "NOME COMPLETO") },
                    modifier = Modifier.fillMaxWidth(),
                    onValueChange = { nome = it }
                )
                OutlinedTextField(
                    value = sobre,
                    label = { Text(text = "SOBRE VOCÊ") },
                    placeholder = { Text("Conte um pouco sobre seus cafés favoritos...", color = TextGray) },
                    modifier = Modifier.fillMaxWidth(),
                    onValueChange = { sobre = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.atualizarPerfil(nome.trim(), sobre.trim()) { _, mensagem ->
                                Toast.makeText(activity, mensagem, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = podeSalvar,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Salvar", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { confirmarLogout = true },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StatusRefusedRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRefusedRed)
                    ) {
                        Text("Sair (Logout)")
                    }
                }
            }
        }
    }

    if (mostrarModalAmigos) {
        AmigosModal(
            viewModel = viewModel,
            onDismiss = { mostrarModalAmigos = false }
        )
    }

    if (confirmarLogout) {
        AlertDialog(
            onDismissRequest = { confirmarLogout = false },
            title = { Text("Sair da conta?") },
            text = { Text("Deseja encerrar sua sessão atual no Rendezvous?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarLogout = false
                        Toast.makeText(activity, "Saindo da conta...", Toast.LENGTH_SHORT).show()
                        Firebase.auth.signOut()
                    }
                ) {
                    Text("Sair", color = StatusRefusedRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarLogout = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
