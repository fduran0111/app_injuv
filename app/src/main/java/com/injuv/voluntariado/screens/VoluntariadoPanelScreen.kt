package com.injuv.voluntariado.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.injuv.voluntariado.components.BotonPrimario
import com.injuv.voluntariado.components.EstadoPostulacionChip
import com.injuv.voluntariado.components.SubHeader
import com.injuv.voluntariado.data.api.ApiClient
import com.injuv.voluntariado.data.tienePanelActivo
import com.injuv.voluntariado.data.api.PostulacionUsuario
import com.injuv.voluntariado.data.api.SessionManager
import com.injuv.voluntariado.ui.theme.Bricolage
import com.injuv.voluntariado.ui.theme.InstrumentSans
import com.injuv.voluntariado.ui.theme.LocalAppColors

/**
 * Panel de un voluntariado postulado/seleccionado (espejo del "Panel de tutor"):
 * ficha con sus datos y acciones disponibles según el estado de la postulación.
 */
@Composable
fun VoluntariadoPanelScreen(
    p: PostulacionUsuario,
    noLeidos: Int,
    documentosNuevos: Int,
    onForo: () -> Unit,
    onMaterial: () -> Unit,
    onDetalle: () -> Unit,
    onConfirmar: (Boolean) -> Unit,
    onRetirar: () -> Unit,
    onDescargarCertificado: () -> Unit,
    onBack: () -> Unit,
) {
    val T = LocalAppColors.current
    var retirando by remember { mutableStateOf(false) }
    var declinando by remember { mutableStateOf(false) }
    val usuario by SessionManager.user.collectAsState()
    // Las cuentas de organización ven su historial en solo lectura: no pueden actuar sobre él.
    val esVoluntario = usuario?.rol == "user" && usuario?.organizacion == null
    // Seleccionado, vigente y con participación aceptada: habilita foro y material.
    val vigente = p.tienePanelActivo
    val enProceso = p.estado in listOf("Pendiente de revisión", "Pre-seleccionado", "Etapa de entrevista", "En lista de espera") &&
        !p.voluntariado_terminado

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(T.bgBase)
            .verticalScroll(rememberScrollState()),
    ) {
        SubHeader(
            titulo = "Mi voluntariado",
            onBack = onBack,
            subtitulo = p.organizacion_nombre,
        )

        Column(modifier = Modifier.padding(20.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(T.card)
                    .border(1.dp, T.border1, RoundedCornerShape(18.dp)),
            ) {
                AsyncImage(
                    model = ApiClient.imagenOportunidad(p.oportunidad_id),
                    contentDescription = p.oportunidad_titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                )
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            p.oportunidad_titulo,
                            fontFamily = Bricolage,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = T.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        EstadoPostulacionChip(p.estado)
                    }
                    Text(p.organizacion_nombre, fontFamily = InstrumentSans, fontSize = 12.sp, color = T.textMuted)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        StatMini("${p.horas_voluntariado.toInt()}h", "Registradas", T.coral)
                        StatMini(
                            if (p.estado == "Seleccionado") p.estado_confirmacion.lowercase().replaceFirstChar { it.uppercase() }
                            else p.estado,
                            "Participación",
                            T.blue,
                        )
                    }
                }
            }

            if (esVoluntario && p.estado_confirmacion == "Pendiente" && p.estado == "Seleccionado" && !p.voluntariado_terminado) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BotonPrimario("Confirmar participación", onClick = { onConfirmar(true) }, alto = 44.dp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { declinando = true }) {
                        Text("No puedo", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = T.textMuted)
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                "Acciones",
                fontFamily = InstrumentSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = T.textMuted,
            )
            Spacer(Modifier.height(10.dp))

            if (vigente) {
                AccionCard(
                    icon = Icons.Filled.Forum,
                    iconTint = T.coral,
                    title = "Foro de anuncios",
                    subtitle = "Anuncios de la organización",
                    badge = noLeidos,
                    onClick = onForo,
                )
                Spacer(Modifier.height(10.dp))
                AccionCard(
                    icon = Icons.Filled.School,
                    iconTint = T.green,
                    title = "Academia",
                    badge = documentosNuevos,
                    subtitle = "Guías, plantillas y videos",
                    onClick = onMaterial,
                )
                Spacer(Modifier.height(10.dp))
            }
            AccionCard(
                icon = Icons.Filled.Info,
                iconTint = T.green,
                title = "Ver detalle",
                subtitle = "Descripción, ubicación y requisitos",
                onClick = onDetalle,
            )
            if (p.tiene_certificado) {
                Spacer(Modifier.height(10.dp))
                AccionCard(
                    icon = Icons.Filled.Download,
                    iconTint = T.green,
                    title = "Descargar certificado",
                    subtitle = "Emitido por la organización",
                    onClick = onDescargarCertificado,
                )
            }
            if (enProceso && esVoluntario) {
                Spacer(Modifier.height(10.dp))
                AccionCard(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    iconTint = T.coral,
                    title = "Retirar postulación",
                    subtitle = "Dejarás de participar en el proceso",
                    onClick = { retirando = true },
                )
            }
        }
    }

    if (retirando) {
        AlertDialog(
            onDismissRequest = { retirando = false },
            title = { Text("¿Retirar tu postulación?", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold) },
            text = { Text("Dejarás de participar en el proceso de \"${p.oportunidad_titulo}\". Retirarse es definitivo: no podrás volver a postular a este voluntariado.", fontFamily = InstrumentSans) },
            confirmButton = {
                TextButton(onClick = { retirando = false; onRetirar() }) { Text("Retirar", color = T.coral) }
            },
            dismissButton = { TextButton(onClick = { retirando = false }) { Text("Cancelar") } },
        )
    }
    if (declinando) {
        AlertDialog(
            onDismissRequest = { declinando = false },
            title = { Text("¿No podrás participar?", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold) },
            text = { Text("La organización dejará de contar contigo para \"${p.oportunidad_titulo}\". Esto es definitivo: no podrás volver a postular a este voluntariado.", fontFamily = InstrumentSans) },
            confirmButton = {
                TextButton(onClick = { declinando = false; onConfirmar(false) }) { Text("No puedo participar", color = T.coral) }
            },
            dismissButton = { TextButton(onClick = { declinando = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun StatMini(value: String, label: String, color: Color) {
    Column {
        Text(value, fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = color)
        Text(label, fontFamily = InstrumentSans, fontSize = 11.sp, color = LocalAppColors.current.textMuted)
    }
}

@Composable
private fun AccionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    val T = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(T.card)
            .border(1.dp, T.border1, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(title, fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = T.textPrimary)
            Text(subtitle, fontFamily = InstrumentSans, fontSize = 12.sp, color = T.textMuted)
        }
        if (badge > 0) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(T.coral),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$badge",
                    fontFamily = InstrumentSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White,
                )
            }
            Spacer(Modifier.size(8.dp))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = T.textSubtle)
    }
}
