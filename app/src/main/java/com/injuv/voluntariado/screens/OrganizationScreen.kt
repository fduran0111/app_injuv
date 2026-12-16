package com.injuv.voluntariado.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.injuv.voluntariado.components.MenuIconButton
import com.injuv.voluntariado.components.NotificationIconButton
import com.injuv.voluntariado.data.OrgProfile
import com.injuv.voluntariado.data.api.Encargado
import com.injuv.voluntariado.data.api.Oportunidad
import com.injuv.voluntariado.components.CabeceraPerfil
import com.injuv.voluntariado.components.Avatar
import com.injuv.voluntariado.components.Tono
import com.injuv.voluntariado.components.DatoPerfil
import com.injuv.voluntariado.ui.theme.LocalAppColors
import com.injuv.voluntariado.ui.theme.InstrumentSans
import com.injuv.voluntariado.ui.theme.Bricolage

@Composable
fun OrganizationScreen(
    org: OrgProfile,
    onEdit: () -> Unit,
    onShowAlert: () -> Unit,
    onToggleMenu: () -> Unit,
    /** Voluntariados reales de la organización (GET /oportunidades/mias). */
    oportunidades: List<Oportunidad> = emptyList(),
    /** Encargados de cada voluntariado, los mismos que se ven en la web. */
    encargados: Map<Int, List<Encargado>> = emptyMap(),
    loadError: String? = null,
    onAssignTutor: (Int) -> Unit = {},
    onViewAttendance: (Int) -> Unit = {},
    /** Super tutor (administrador de la ONG): edita la organización y designa tutores. */
    canManage: Boolean = false,
    memberCount: Int = 0,
    /** Voluntariados donde el usuario es tutor (puede pasar lista). */
    tutorDe: Set<Int> = emptySet(),
) {
    val T = LocalAppColors.current
    val displayName = org.name.ifBlank { "Mi organización" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            CabeceraPerfil(
                nombre = displayName,
                onMenu = onToggleMenu,
                onAlertas = onShowAlert,
                avatar = { Avatar(displayName, size = 70.dp) },
                rol = if (canManage) "Super tutor · administrador" else "Tutor · integrante",
                tonoRol = if (canManage) Tono.Ambar else Tono.Azul,
                datos = listOf(
                    DatoPerfil("${oportunidades.size}", "Programas"),
                    DatoPerfil("${oportunidades.sumOf { it.num_postulaciones }}", "Postulantes"),
                    DatoPerfil("$memberCount", "Integrantes"),
                ),
                accion = if (canManage) "Editar organización" else null,
                iconoAccion = Icons.Filled.Edit,
                onAccion = if (canManage) onEdit else null,
            )
        }

        if (org.email.isNotBlank() || org.phone.isNotBlank() || org.website.isNotBlank()) {
            item {
                OrgInfoCard("Información de contacto") {
                    if (org.email.isNotBlank()) OrgContactRow(Icons.Filled.Email, org.email)
                    if (org.phone.isNotBlank()) OrgContactRow(Icons.Filled.Phone, org.phone)
                    if (org.website.isNotBlank()) OrgContactRow(Icons.Filled.Language, org.website)
                }
            }
        }

        if (org.about.isNotBlank()) {
            item {
                OrgInfoCard("Acerca de la organización") {
                    Text(org.about, fontFamily = InstrumentSans, fontSize = 13.sp, color = T.textSecondary)
                }
            }
        }

        item {
            Text(
                if (canManage) "Oportunidades publicadas" else "Voluntariados de la organización",
                fontFamily = InstrumentSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = T.textMuted,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
            )
        }

        if (loadError != null || oportunidades.isEmpty()) {
            item {
                Text(
                    loadError ?: if (canManage) "Tu organización aún no publica voluntariados." else "Aún no te asignan voluntariados.",
                    fontFamily = InstrumentSans,
                    fontSize = 12.sp,
                    color = if (loadError != null) T.coral else T.textSubtle,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        items(oportunidades, key = { it.id }) { opportunity ->
            val assigned = encargados[opportunity.id].orEmpty()
            // Con el Lote 3 /mias trae puede_gestionar; si viene null (backend antiguo) se mantiene la lógica previa.
            val gestiona = opportunity.puede_gestionar ?: (canManage || opportunity.id in tutorDe)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(T.card)
                    .border(1.dp, T.border1, RoundedCornerShape(16.dp))
                    .clickable(enabled = canManage) { onAssignTutor(opportunity.id) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        opportunity.titulo,
                        fontFamily = InstrumentSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = T.textPrimary,
                    )
                    Text(
                        "${opportunity.horas_voluntariado ?: 0}h · ${opportunity.cupo_maximo?.let { "$it cupos" } ?: "Sin límite de cupos"}",
                        fontFamily = InstrumentSans,
                        fontSize = 12.sp,
                        color = T.textMuted,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (assigned.isEmpty()) (if (canManage) "Sin tutor designado — toca para asignar" else "Sin tutor designado")
                        else "Tutores: ${assigned.joinToString(", ") { it.nombreCompleto }}",
                        fontFamily = InstrumentSans,
                        fontSize = 11.sp,
                        color = if (assigned.isEmpty()) T.textSubtle else T.green,
                    )
                    if (!gestiona) {
                        Text(
                            "Solo el tutor del voluntariado o un administrador de la organización puede hacer esto",
                            fontFamily = InstrumentSans,
                            fontSize = 11.sp,
                            color = T.textSubtle,
                        )
                    }
                }
                if (gestiona) {
                    IconButton(onClick = { onViewAttendance(opportunity.id) }) {
                        Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = "Asistencia", tint = T.coral, modifier = Modifier.size(20.dp))
                    }
                }
                if (canManage) Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = T.textSubtle)
            }
        }
    }
}

@Composable
private fun OrgStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color(0xFFFFD60A))
        Text(label, fontFamily = InstrumentSans, fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
private fun OrgInfoCard(title: String, content: @Composable () -> Unit) {
    val T = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(T.card)
            .border(1.dp, T.border1, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, fontFamily = InstrumentSans, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = T.textPrimary)
        content()
    }
}

@Composable
private fun OrgContactRow(icon: ImageVector, value: String) {
    val T = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = T.coral, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Text(value, fontFamily = InstrumentSans, fontSize = 13.sp, color = T.textSecondary)
    }
}
