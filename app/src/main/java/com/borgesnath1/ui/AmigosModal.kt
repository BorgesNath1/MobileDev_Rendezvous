package com.borgesnath1.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.borgesnath1.MainViewModel
import com.borgesnath1.model.Usuario
import com.borgesnath1.ui.theme.AppDimens
import com.borgesnath1.ui.theme.BlackBackground
import com.borgesnath1.ui.theme.BorderSubtle
import com.borgesnath1.ui.theme.DarkSurface
import com.borgesnath1.ui.theme.GoldBadgeBg
import com.borgesnath1.ui.theme.GoldDarkBorder
import com.borgesnath1.ui.theme.GoldPrimary
import com.borgesnath1.ui.theme.StatusConfirmedGreen
import com.borgesnath1.ui.theme.StatusRefusedRed
import com.borgesnath1.ui.theme.TextGray
import com.borgesnath1.ui.theme.TextWhite

@Composable
fun AmigosModal(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val activity = LocalActivity.current as Activity
    val amigos = viewModel.amigos
    val pedidos = viewModel.pedidosDeAmizade

    var emailAmigo by rememberSaveable { mutableStateOf("") }
    var amigoParaRemover by remember { mutableStateOf<Usuario?>(null) }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Meus Amigos",
                            fontSize = 24.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(
                            text = "Adicione contatos e gerencie solicitações",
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

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(AppDimens.CardCornerRadius),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, GoldDarkBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ADICIONAR AMIGO POR E-MAIL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )
                        OutlinedTextField(
                            value = emailAmigo,
                            onValueChange = { emailAmigo = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            placeholder = { Text("amigo@email.com", color = TextGray) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    tint = GoldPrimary
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                viewModel.pedirAmizade(emailAmigo.trim()) { ok, mensagem ->
                                    Toast.makeText(activity, mensagem, Toast.LENGTH_SHORT).show()
                                    if (ok) emailAmigo = ""
                                }
                            },
                            enabled = emailAmigo.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enviar Pedido de Amizade", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (pedidos.isNotEmpty()) {
                        item {
                            Text(
                                text = "SOLICITAÇÕES RECEBIDAS (${pedidos.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(pedidos, key = { "pedido_${it.id}" }) { pedido ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                border = BorderStroke(1.dp, GoldPrimary)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        InicialAvatar(nome = pedido.nome)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pedido.nome,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!pedido.email.isNullOrBlank()) {
                                                Text(
                                                    text = pedido.email!!,
                                                    fontSize = 12.sp,
                                                    color = TextGray,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.aceitarAmizade(pedido) { _, mensagem ->
                                                    Toast.makeText(activity, mensagem, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            border = BorderStroke(1.dp, StatusConfirmedGreen),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = GoldBadgeBg,
                                                contentColor = StatusConfirmedGreen
                                            )
                                        ) {
                                            Text("✓ Aceitar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.recusarAmizade(pedido)
                                                Toast.makeText(
                                                    activity,
                                                    "Solicitação de ${pedido.nome} recusada",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            modifier = Modifier.weight(1f),
                                            border = BorderStroke(1.dp, StatusRefusedRed),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = StatusRefusedRed
                                            )
                                        ) {
                                            Text("✕ Recusar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "LISTA DE AMIGOS (${amigos.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (amigos.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                border = BorderStroke(1.dp, BorderSubtle)
                            ) {
                                Text(
                                    text = "Você ainda não adicionou amigos. Envie um pedido pelo e-mail acima para convidá-los rapidamente para seus cafés.",
                                    fontSize = 13.sp,
                                    color = TextGray,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(amigos, key = { "amigo_${it.id}" }) { amigo ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                border = BorderStroke(1.dp, BorderSubtle)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    InicialAvatar(nome = amigo.nome)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = amigo.nome,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!amigo.email.isNullOrBlank()) {
                                            Text(
                                                text = amigo.email!!,
                                                fontSize = 12.sp,
                                                color = TextGray,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { amigoParaRemover = amigo }) {
                                        Icon(
                                            imageVector = Icons.Default.PersonRemove,
                                            contentDescription = "Remover amigo",
                                            tint = StatusRefusedRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    border = BorderStroke(1.dp, GoldDarkBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary)
                ) {
                    Text("Fechar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    val alvoRemocao = amigoParaRemover
    if (alvoRemocao != null) {
        AlertDialog(
            onDismissRequest = { amigoParaRemover = null },
            title = { Text("Desfazer amizade?") },
            text = { Text("Deseja remover ${alvoRemocao.nome} da sua lista de amigos?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removerAmigo(alvoRemocao)
                        Toast.makeText(
                            activity,
                            "${alvoRemocao.nome} foi removido da sua lista",
                            Toast.LENGTH_SHORT
                        ).show()
                        amigoParaRemover = null
                    }
                ) {
                    Text("Remover", color = StatusRefusedRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { amigoParaRemover = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun InicialAvatar(nome: String) {
    val inicial = nome.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(GoldBadgeBg, CircleShape)
            .border(1.dp, GoldDarkBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = inicial,
            fontSize = 15.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            color = GoldPrimary
        )
    }
}
