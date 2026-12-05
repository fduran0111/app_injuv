package com.injuv.voluntariado.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.injuv.voluntariado.components.*
import com.injuv.voluntariado.data.api.*
import com.injuv.voluntariado.ui.theme.InstrumentSans
import com.injuv.voluntariado.ui.theme.LocalAppColors
import kotlinx.coroutines.launch

private enum class Grupo(val titulo: String) {
    Proceso("En proceso de selección"), Seleccionadas("Seleccionado/a"),
    NoSeleccionadas("No seleccionado"), Retiradas("Postulaciones retiradas"), Historial("Historial");
}

private fun grupo(p: PostulacionUsuario) = when (p.estado) {
    "Pendiente de revisión", "Pre-seleccionado", "Etapa de entrevista", "En lista de espera" -> Grupo.Proceso
    "Seleccionado" -> Grupo.Seleccionadas
    "No seleccionado" -> Grupo.NoSeleccionadas
    "Declinada por usuario" -> Grupo.Retiradas
    else -> Grupo.Historial
}

@Composable
fun MisVoluntariadosScreen(
    onShowAlert: () -> Unit, onToggleMenu: () -> Unit, onExplorar: () -> Unit,
    onDetalle: (Int) -> Unit, onForo: (Int) -> Unit, onMaterial: (Int) -> Unit,
) {
    val T = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val carga = rememberCarga { ApiClient.call { misPostulaciones() } }
    val usuario by SessionManager.user.collectAsState()
    // Las cuentas de organización conservan su historial en solo lectura: no pueden actuar sobre él.
    val esVoluntario = usuario?.rol == "user" && usuario?.organizacion == null
    var retirando by remember { mutableStateOf<PostulacionUsuario?>(null) }
    var declinando by remember { mutableStateOf<PostulacionUsuario?>(null) }
    fun accion(mensajeOk: String, llamada: suspend () -> Unit) {
        scope.launch {
            try {
                llamada()
                Toast.makeText(context, mensajeOk, Toast.LENGTH_SHORT).show()
                carga.recargar()
            } catch (e: ApiException) {
                Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            AppScreenHeader(title = "Mis voluntariados", subtitle = "Sigue tus postulaciones y participa en tus actividades.",
                onNotificationClick = onShowAlert, onMenuClick = onToggleMenu)
        }
        val lista = carga.datos
        if (lista == null) {
            item { EstadoCarga(carga) {} }
        } else if (lista.isEmpty()) {
            item {
                Vacio("Aún no has postulado", "Explora las oportunidades abiertas para comenzar.")
                BotonPrimario("Ver oportunidades", onClick = onExplorar, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            }
        } else {
            val grupos = lista.groupBy(::grupo)
            Grupo.values().forEach { grupo ->
                val postulaciones = grupos[grupo].orEmpty()
                if (postulaciones.isNotEmpty()) {
                    item { TituloSeccion("${grupo.titulo} · ${postulaciones.size}", modifier = Modifier.padding(20.dp)) }
                    items(postulaciones, key = { it.id }) { p ->
                        val mod = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        when {
                            grupo == Grupo.Seleccionadas && !p.voluntariado_terminado && !p.rechazo_participacion && p.estado_confirmacion != "No confirmado" -> ActiveProgramCard(
                                p, onAbrir = { onDetalle(p.oportunidad_id) }, onForo = { onForo(p.oportunidad_id) },
                                onMaterial = { onMaterial(p.oportunidad_id) }, onConfirmar = { confirma ->
                                    if (confirma) {
                                        accion("Participación confirmada") {
                                            ApiClient.call { confirmar(p.id, ConfirmacionBody("Confirmado")) }
                                        }
                                    } else {
                                        declinando = p
                                    }
                                }, modifier = mod, puedeActuar = esVoluntario,
                            )
                            grupo == Grupo.Proceso && !p.voluntariado_terminado -> AppliedProgramCard(p, { onDetalle(p.oportunidad_id) }, { retirando = p }, mod, puedeActuar = esVoluntario)
                            else -> HistoryProgramCard(p, onDescargar = {
                                descargarArchivo(context, ApiClient.certificadoPostulacion(p.id), "certificado_${p.oportunidad_titulo.take(40)}.pdf")
                            }, modifier = mod)
                        }
                    }
                }
            }
        }
    }
    retirando?.let { p ->
        AlertDialog(
            onDismissRequest = { retirando = null },
            title = { Text("¿Retirar tu postulación?", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold) },
            text = { Text("Dejarás de participar en el proceso de \"${p.oportunidad_titulo}\". Retirarse es definitivo: no podrás volver a postular a este voluntariado.", fontFamily = InstrumentSans) },
            confirmButton = {
                TextButton(onClick = {
                    retirando = null
                    accion("Postulación retirada") { ApiClient.call { declinar(p.id) } }
                }) { Text("Retirar", color = T.coral) }
            },
            dismissButton = { TextButton(onClick = { retirando = null }) { Text("Cancelar") } },
        )
    }
    declinando?.let { p ->
        AlertDialog(
            onDismissRequest = { declinando = null },
            title = { Text("¿No podrás participar?", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold) },
            text = { Text("La organización dejará de contar contigo para \"${p.oportunidad_titulo}\". Esto es definitivo: no podrás volver a postular a este voluntariado.", fontFamily = InstrumentSans) },
            confirmButton = {
                TextButton(onClick = {
                    declinando = null
                    accion("Participación declinada") { ApiClient.call { confirmar(p.id, ConfirmacionBody("No confirmado")) } }
                }) { Text("No puedo participar", color = T.coral) }
            },
            dismissButton = { TextButton(onClick = { declinando = null }) { Text("Cancelar") } },
        )
    }
}

/** Seleccionado y en curso: confirmar o avisar que no participará. */
@Composable
private fun ActiveProgramCard(
    p: PostulacionUsuario,
    onAbrir: () -> Unit,
    onForo: () -> Unit,
    onMaterial: () -> Unit,
    onConfirmar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    puedeActuar: Boolean = true,
) {
    val T = LocalAppColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(T.card)
            .border(1.dp, T.border1, RoundedCornerShape(16.dp))
            .clickable(onClick = onAbrir)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(p.oportunidad_titulo, fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = T.textPrimary)
                Text(p.organizacion_nombre, fontFamily = InstrumentSans, fontSize = 12.sp, color = T.textMuted)
            }
            EstadoPostulacionChip(p.estado)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "${formatearHoras(p.horas_voluntariado)} horas registradas · Participación: ${p.estado_confirmacion.lowercase()}",
            fontFamily = InstrumentSans,
            fontSize = 11.sp,
            color = T.textMuted,
        )
        TextButton(onClick = onForo, contentPadding = PaddingValues(0.dp)) {
            Text("Ver foro de anuncios →", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (T.isDark) T.blue else T.action)
        }
        TextButton(onClick = onMaterial) { Text("Material del voluntariado") }
        if (p.estado_confirmacion == "Pendiente" && puedeActuar) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                BotonPrimario("Confirmar participación", onClick = { onConfirmar(true) }, alto = 44.dp, modifier = Modifier.weight(1f))
                TextButton(onClick = { onConfirmar(false) }) {
                    Text("No puedo", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = T.textMuted)
                }
            }
        }
    }
}

/** En revisión: estado actual y opción de retirarse. */
@Composable
private fun AppliedProgramCard(
    p: PostulacionUsuario,
    onAbrir: () -> Unit,
    onRetirar: () -> Unit,
    modifier: Modifier = Modifier,
    puedeActuar: Boolean = true,
) {
    val T = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(T.card)
            .border(1.dp, T.border1, RoundedCornerShape(16.dp))
            .clickable(onClick = onAbrir)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = T.yellow, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(p.oportunidad_titulo, fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = T.textPrimary)
            Text(p.organizacion_nombre, fontFamily = InstrumentSans, fontSize = 12.sp, color = T.textMuted)
            Text("Postulaste el ${formatearFecha(p.created_at)}", fontFamily = InstrumentSans, fontSize = 11.sp, color = T.textSubtle)
            if (puedeActuar) {
                TextButton(onClick = onRetirar, contentPadding = PaddingValues(0.dp)) {
                    Text("Retirar postulación", fontFamily = InstrumentSans, fontSize = 11.sp, color = T.coral)
                }
            }
        }
        EstadoPostulacionChip(p.estado)
    }
}

/** Terminadas, no seleccionadas o retiradas; descarga del certificado si la organización lo emitió. */
@Composable
private fun HistoryProgramCard(p: PostulacionUsuario, onDescargar: () -> Unit, modifier: Modifier = Modifier) {
    val T = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(T.card)
            .border(1.dp, T.border1, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(p.oportunidad_titulo, fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = T.textPrimary)
            Text(
                listOf(p.organizacion_nombre, anioDe(p.created_at)).filter { it.isNotBlank() }.joinToString(" · "),
                fontFamily = InstrumentSans,
                fontSize = 12.sp,
                color = T.textMuted,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                EstadoPostulacionChip(when {
                    p.rechazo_participacion || p.estado_confirmacion == "No confirmado" -> "Participación declinada"
                    p.estado == "Seleccionado" && p.voluntariado_terminado -> "Finalizado"
                    else -> p.estado
                })
                Spacer(Modifier.width(8.dp))
                if (p.horas_voluntariado > 0) Text("${formatearHoras(p.horas_voluntariado)}h", fontFamily = InstrumentSans, fontSize = 12.sp, color = T.textMuted)
            }
        }
        if (p.tiene_certificado) {
            IconButton(onClick = onDescargar) {
                Icon(Icons.Filled.Download, contentDescription = "Descargar certificado", tint = T.green)
            }
        }
    }
}
