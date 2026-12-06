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
import androidx.compose.material.icons.outlined.Lock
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
    // Las cuentas de organización ven su historial en solo lectura (el backend responde 403).
    val soloLectura = usuario?.rol?.let { it != "user" } == true
    var retirando by remember { mutableStateOf<PostulacionUsuario?>(null) }
    var declinando by remember { mutableStateOf<PostulacionUsuario?>(null) }
    // Postulación con una acción en curso: deshabilita sus botones hasta que el servidor responda.
    var enviando by remember { mutableStateOf<Int?>(null) }
    fun accion(p: PostulacionUsuario, mensajeOk: String, llamada: suspend () -> Unit) {
        if (enviando != null) return
        enviando = p.id
        scope.launch {
            try {
                llamada()
                Toast.makeText(context, mensajeOk, Toast.LENGTH_SHORT).show()
                carga.recargar()
            } catch (e: ApiException) {
                Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
            } finally {
                enviando = null
                retirando = null
                declinando = null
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
            if (soloLectura) item { AvisoSoloLectura(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp)) }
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
                                onMaterial = { onMaterial(p.oportunidad_id) },
                                onConfirmar = if (soloLectura) null else ({
                                    accion(p, "Participación confirmada") {
                                        ApiClient.call { confirmar(p.id, ConfirmacionBody("Confirmado")) }
                                    }
                                }),
                                onNoPuedo = if (soloLectura) null else ({ declinando = p }),
                                enviando = enviando == p.id,
                                modifier = mod,
                            )
                            grupo == Grupo.Proceso && !p.voluntariado_terminado -> AppliedProgramCard(
                                p, { onDetalle(p.oportunidad_id) },
                                onRetirar = if (soloLectura) null else ({ retirando = p }),
                                modifier = mod,
                            )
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
        DialogoIrreversible(
            titulo = "¿Retirar tu postulación?",
            texto = "Dejarás de participar en el proceso de «${p.oportunidad_titulo}». No podrás volver a postular.",
            accion = "Retirar",
            enviando = enviando == p.id,
            onConfirmar = { accion(p, "Postulación retirada") { ApiClient.call { declinar(p.id) } } },
            onCancelar = { retirando = null },
        )
    }
    declinando?.let { p ->
        DialogoIrreversible(
            titulo = "¿No participarás en «${p.oportunidad_titulo}»?",
            texto = "No podrás volver a postular.",
            accion = "No participaré",
            enviando = enviando == p.id,
            onConfirmar = {
                accion(p, "Participación declinada") {
                    ApiClient.call { confirmar(p.id, ConfirmacionBody("No confirmado")) }
                }
            },
            onCancelar = { declinando = null },
        )
    }
}

/** Confirmación de una acción definitiva; mientras se envía no se puede cerrar ni repetir. */
@Composable
private fun DialogoIrreversible(
    titulo: String,
    texto: String,
    accion: String,
    enviando: Boolean,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    val T = LocalAppColors.current
    AlertDialog(
        onDismissRequest = { if (!enviando) onCancelar() },
        title = { Text(titulo, fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold) },
        text = { Text(texto, fontFamily = InstrumentSans) },
        confirmButton = {
            TextButton(onClick = onConfirmar, enabled = !enviando) {
                if (enviando) {
                    CircularProgressIndicator(color = T.coral, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(accion, color = if (enviando) T.coral.copy(alpha = 0.6f) else T.coral)
            }
        },
        dismissButton = { TextButton(onClick = onCancelar, enabled = !enviando) { Text("Cancelar") } },
    )
}

/** Aviso discreto para cuentas de organización: pueden revisar su historial, no modificarlo. */
@Composable
private fun AvisoSoloLectura(modifier: Modifier = Modifier) {
    val T = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(T.surface1)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = T.textMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Text("Tu historial de voluntariado está en modo lectura", fontFamily = InstrumentSans, fontSize = 12.sp, color = T.textMuted)
    }
}

/** "Días asistidos: X de Y", solo cuando el tutor ya pasó lista al menos un día. */
@Composable
private fun DiasAsistidos(p: PostulacionUsuario) {
    if (p.dias_con_lista <= 0) return
    val T = LocalAppColors.current
    Text(
        "Días asistidos: ${p.dias_asistidos} de ${p.dias_con_lista}",
        fontFamily = InstrumentSans,
        fontSize = 11.sp,
        color = T.textMuted,
        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
    )
}

/** Seleccionado y en curso: confirmar o avisar que no participará. */
@Composable
private fun ActiveProgramCard(
    p: PostulacionUsuario,
    onAbrir: () -> Unit,
    onForo: () -> Unit,
    onMaterial: () -> Unit,
    /** null = cuenta en solo lectura: no se muestran Confirmar ni No puedo. */
    onConfirmar: (() -> Unit)?,
    onNoPuedo: (() -> Unit)?,
    enviando: Boolean,
    modifier: Modifier = Modifier,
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
        DiasAsistidos(p)
        TextButton(onClick = onForo, contentPadding = PaddingValues(0.dp)) {
            Text("Ver foro de anuncios →", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (T.isDark) T.blue else T.action)
        }
        TextButton(onClick = onMaterial) { Text("Material del voluntariado") }
        if (p.estado_confirmacion == "Pendiente" && onConfirmar != null && onNoPuedo != null) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                BotonPrimario("Confirmar participación", onClick = onConfirmar, alto = 44.dp, cargando = enviando, modifier = Modifier.weight(1f))
                TextButton(onClick = onNoPuedo, enabled = !enviando) {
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
    onRetirar: (() -> Unit)?,
    modifier: Modifier = Modifier,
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
            if (onRetirar != null) {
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
            if (p.dias_con_lista > 0) {
                Spacer(Modifier.height(4.dp))
                DiasAsistidos(p)
            }
        }
        if (p.tiene_certificado) {
            IconButton(onClick = onDescargar) {
                Icon(Icons.Filled.Download, contentDescription = "Descargar certificado", tint = T.green)
            }
        }
    }
}
