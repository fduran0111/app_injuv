package com.injuv.voluntariado.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.injuv.voluntariado.components.*
import com.injuv.voluntariado.data.api.*
import com.injuv.voluntariado.ui.theme.InstrumentSans
import com.injuv.voluntariado.ui.theme.LocalAppColors

private enum class Grupo(val titulo: String) {
    Seleccionadas("Seleccionado/a"), Proceso("En proceso de selección"),
    NoSeleccionadas("No seleccionado"), Retiradas("Postulaciones retiradas"), Historial("Historial");
}

private fun grupo(p: PostulacionUsuario) = when (p.estado) {
    "Pendiente de revisión", "Pre-seleccionado", "Etapa de entrevista", "En lista de espera" -> Grupo.Proceso
    "Seleccionado" -> Grupo.Seleccionadas
    "No seleccionado" -> Grupo.NoSeleccionadas
    "Declinada por usuario" -> Grupo.Retiradas
    else -> Grupo.Historial
}

/** Lista de voluntariados del usuario estilo "Mis tutorías": cada card abre su panel. */
@Composable
fun MisVoluntariadosScreen(
    onShowAlert: () -> Unit,
    onToggleMenu: () -> Unit,
    onExplorar: () -> Unit,
    onAbrir: (PostulacionUsuario) -> Unit,
    /** Anuncios sin leer por oportunidad (oportunidad_id -> cantidad). */
    noLeidos: (Int) -> Int = { 0 },
) {
    val carga = rememberCarga { ApiClient.call { misPostulaciones() } }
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
                Vacio("Aún no has postulado", descripcion = "Explora las oportunidades abiertas para comenzar.")
                BotonPrimario("Ver oportunidades", onClick = onExplorar, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            }
        } else {
            val grupos = lista.groupBy(::grupo)
            Grupo.values().forEach { grupo ->
                val postulaciones = grupos[grupo].orEmpty()
                if (postulaciones.isNotEmpty()) {
                    item { TituloSeccion("${grupo.titulo} · ${postulaciones.size}", modifier = Modifier.padding(20.dp)) }
                    items(postulaciones, key = { it.id }) { p ->
                        VoluntariadoCard(
                            p = p,
                            noLeidos = noLeidos(p.oportunidad_id),
                            onClick = { onAbrir(p) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoluntariadoCard(
    p: PostulacionUsuario,
    noLeidos: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val T = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(T.card)
            .border(1.dp, T.border1, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(p.organizacion_nombre.ifBlank { p.oportunidad_titulo }, size = 52.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                p.oportunidad_titulo,
                fontFamily = InstrumentSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = T.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                p.organizacion_nombre,
                fontFamily = InstrumentSans,
                fontSize = 12.sp,
                color = T.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                EstadoPostulacionChip(
                    when {
                        p.rechazo_participacion || p.estado_confirmacion == "No confirmado" -> "Participación declinada"
                        p.estado == "Seleccionado" && p.voluntariado_terminado -> "Finalizado"
                        else -> p.estado
                    }
                )
                if (p.horas_voluntariado > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${p.horas_voluntariado.toInt()}h",
                        fontFamily = InstrumentSans,
                        fontSize = 12.sp,
                        color = T.textMuted,
                    )
                }
            }
        }
        if (noLeidos > 0) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(T.coral),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$noLeidos",
                    fontFamily = InstrumentSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White,
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = T.textSubtle)
    }
}
