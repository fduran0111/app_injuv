package com.injuv.voluntariado.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.injuv.voluntariado.components.SubHeader
import com.injuv.voluntariado.components.TituloSeccion
import com.injuv.voluntariado.ui.theme.LocalAppColors
import com.injuv.voluntariado.ui.theme.InstrumentSans
import com.injuv.voluntariado.ui.theme.Bricolage

@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    onLogout: () -> Unit = {},
    /** Certificados de voluntariado + personales, para el subtítulo. */
    certificadosCount: Int = 0,
    /** Subtítulo del acceso a las preferencias de notificaciones. */
    notificacionesSubtitle: String = "Recibir alertas y elegir tipos",
) {
    val T = LocalAppColors.current
    var cerrandoSesion by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader(
            titulo = "Configuración",
            onBack = onBack,
            subtitulo = "Cuenta, apariencia y sesión",
        )

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            TituloSeccion("Cuenta")
            Spacer(Modifier.height(10.dp))
            SettingsRow(
                icon = Icons.Filled.Edit,
                title = "Editar perfil",
                subtitle = "Foto, contacto, habilidades y privacidad",
                onClick = { onNavigate("edit_profile") },
            )
            Spacer(Modifier.height(10.dp))
            SettingsRow(
                icon = Icons.Filled.WorkspacePremium,
                title = "Mis certificados",
                subtitle = if (certificadosCount == 0) "De voluntariados y personales"
                    else "$certificadosCount ${if (certificadosCount == 1) "certificado disponible" else "certificados disponibles"}",
                onClick = { onNavigate("certificates") },
            )
            Spacer(Modifier.height(10.dp))
            SettingsRow(
                icon = Icons.Filled.Notifications,
                title = "Notificaciones",
                subtitle = notificacionesSubtitle,
                onClick = { onNavigate("notification_settings") },
            )

            Spacer(Modifier.height(22.dp))
            TituloSeccion("Apariencia")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(T.card)
                    .border(1.dp, T.border1, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                    contentDescription = null,
                    tint = T.coral,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                ) {
                    Text(
                        "Tema oscuro",
                        fontFamily = InstrumentSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = T.textPrimary,
                    )
                    Text(
                        if (isDarkTheme) "Activado" else "Modo claro activado",
                        fontFamily = InstrumentSans,
                        fontSize = 12.sp,
                        color = T.textMuted,
                    )
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = onDarkThemeChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = T.action,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = T.textSubtle,
                    ),
                )
            }

            Spacer(Modifier.height(22.dp))
            TituloSeccion("Acerca de")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(T.card)
                    .border(1.dp, T.border1, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = T.coral, modifier = Modifier.size(22.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                ) {
                    Text(
                        "INJUV Voluntariado",
                        fontFamily = InstrumentSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = T.textPrimary,
                    )
                    Text(
                        "Versión 1.0",
                        fontFamily = InstrumentSans,
                        fontSize = 12.sp,
                        color = T.textMuted,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            TituloSeccion("Sesión")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(T.card)
                    .border(1.dp, T.border1, RoundedCornerShape(16.dp))
                    .clickable { cerrandoSesion = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(T.coral.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = T.coral, modifier = Modifier.size(21.dp))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                ) {
                    Text("Cerrar sesión", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = T.coral)
                    Text("Tendrás que ingresar de nuevo", fontFamily = InstrumentSans, fontSize = 12.sp, color = T.textMuted)
                }
            }
        }
    }

    if (cerrandoSesion) {
        AlertDialog(
            onDismissRequest = { cerrandoSesion = false },
            title = { Text("¿Cerrar sesión?", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold) },
            text = { Text("Tendrás que ingresar de nuevo para continuar.", fontFamily = InstrumentSans) },
            confirmButton = {
                TextButton(onClick = { cerrandoSesion = false; onLogout() }) {
                    Text("Cerrar sesión", color = T.coral)
                }
            },
            dismissButton = { TextButton(onClick = { cerrandoSesion = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit = {},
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
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(T.action.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (T.isDark) T.blue else T.action, modifier = Modifier.size(21.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(title, fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = T.textPrimary)
            Text(subtitle, fontFamily = InstrumentSans, fontSize = 12.sp, color = T.textMuted)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = T.textSubtle)
    }
}
