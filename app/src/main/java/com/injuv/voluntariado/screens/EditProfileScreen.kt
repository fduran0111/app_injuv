package com.injuv.voluntariado.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.injuv.voluntariado.data.ChileLocations
import com.injuv.voluntariado.data.PrivacySettings
import com.injuv.voluntariado.data.UserProfile
import com.injuv.voluntariado.components.SubHeader
import com.injuv.voluntariado.ui.theme.LocalAppColors
import com.injuv.voluntariado.ui.theme.InstrumentSans
import com.injuv.voluntariado.ui.theme.Bricolage
import androidx.core.net.toUri

private enum class EditSection(val label: String, val icon: ImageVector) {
    Photo("Foto", Icons.Outlined.PhotoCamera),
    Contact("Contacto", Icons.Outlined.MailOutline),
    About("Acerca de mí", Icons.Outlined.Description),
    Privacy("Privacidad", Icons.Outlined.Lock),
}

private fun Modifier.dashedBorder(width: Dp, color: Color, cornerRadius: Dp) = drawBehind {
    val stroke = Stroke(
        width = width.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f),
    )
    drawRoundRect(color = color, style = stroke, cornerRadius = CornerRadius(cornerRadius.toPx()))
}

@Composable
fun EditProfileScreen(
    profile: UserProfile,
    /** Correo actual de la cuenta: si el editado difiere, el backend exige la contraseña. */
    emailActual: String,
    /** Guarda en el backend; lanza una excepción con el mensaje a mostrar si falla. */
    onSave: suspend (perfil: UserProfile, passwordActual: String?) -> Unit,
    onBack: () -> Unit,
) {
    val T = LocalAppColors.current
    var draft by remember { mutableStateOf(profile) }
    var section by remember { mutableStateOf(EditSection.Photo) }
    var guardando by remember { mutableStateOf(false) }
    var pidiendoPassword by remember { mutableStateOf(false) }
    var errorPassword by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val context = LocalContext.current
    val cambiaCorreo = !draft.email.trim().equals(emailActual.trim(), ignoreCase = true)

    fun guardar(password: String?) {
        if (guardando) return
        guardando = true
        errorPassword = null
        scope.launch {
            try {
                onSave(draft, password)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mensaje = e.message ?: "No se pudo guardar el perfil."
                // Con el diálogo abierto el error se muestra junto al campo para reintentar ahí.
                if (pidiendoPassword) errorPassword = mensaje
                else Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
            } finally {
                guardando = false
            }
        }
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            draft = draft.copy(photoUri = uri.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(T.bgBase)
            .imePadding(),
    ) {
        SubHeader(
            titulo = "Editar perfil",
            onBack = onBack,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EditSection.values().forEach { item ->
                val isActive = item == section
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (isActive) {
                                Modifier.background(androidx.compose.ui.graphics.SolidColor(T.action))
                            } else {
                                Modifier
                                    .background(T.surface1)
                                    .border(1.dp, T.border2, RoundedCornerShape(50))
                            }
                        )
                        .clickable { section = item }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = null,
                        tint = if (isActive) Color.White else T.textMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        item.label,
                        fontFamily = InstrumentSans,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp,
                        color = if (isActive) Color.White else T.textMuted,
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (section) {
                EditSection.Photo -> PhotoSection(
                    photoUri = draft.photoUri,
                    onPick = {
                        pickPhoto.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemove = { draft = draft.copy(photoUri = null) },
                )
                EditSection.Contact -> ContactSection(
                    draft = draft,
                    onChange = { draft = it },
                )
                EditSection.About -> AboutSection(
                    about = draft.about,
                    onChange = { draft = draft.copy(about = it) },
                )
                EditSection.Privacy -> PrivacySection(
                    privacy = draft.privacy,
                    onChange = { draft = draft.copy(privacy = it) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(T.navBg)
                .border(1.dp, T.navBorder)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Cancelar", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            Button(
                onClick = {
                    if (cambiaCorreo) {
                        errorPassword = null
                        pidiendoPassword = true
                    } else {
                        guardar(null)
                    }
                },
                enabled = !guardando,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = T.action,
                    contentColor = Color.White,
                    disabledContainerColor = T.action.copy(alpha = 0.45f),
                    disabledContentColor = Color.White,
                ),
            ) {
                if (guardando && !pidiendoPassword) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Guardando…", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                } else {
                    Text("Guardar", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
    }

    if (pidiendoPassword) {
        ConfirmarPasswordDialog(
            nuevoCorreo = draft.email.trim(),
            guardando = guardando,
            error = errorPassword,
            onEditar = { errorPassword = null },
            onConfirmar = { guardar(it) },
            onCancelar = { pidiendoPassword = false },
        )
    }
}

/** Cambiar el correo de acceso exige confirmar la contraseña actual. */
@Composable
private fun ConfirmarPasswordDialog(
    nuevoCorreo: String,
    guardando: Boolean,
    error: String?,
    onEditar: () -> Unit,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit,
) {
    val T = LocalAppColors.current
    var password by remember { mutableStateOf("") }
    var mostrar by remember { mutableStateOf(false) }
    val puedeEnviar = password.isNotBlank() && !guardando
    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = { Text("Confirma tu contraseña", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Vas a cambiar tu correo de acceso a $nuevoCorreo. Ingresa tu contraseña actual para continuar.",
                    fontFamily = InstrumentSans,
                    fontSize = 14.sp,
                    color = T.textSecondary,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onEditar()
                    },
                    label = { Text("Contraseña actual") },
                    singleLine = true,
                    enabled = !guardando,
                    isError = error != null,
                    visualTransformation = if (mostrar) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { if (puedeEnviar) onConfirmar(password) }),
                    trailingIcon = {
                        IconButton(onClick = { mostrar = !mostrar }) {
                            Icon(
                                if (mostrar) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (mostrar) "Ocultar contraseña" else "Mostrar contraseña",
                                tint = T.textMuted,
                            )
                        }
                    },
                    supportingText = error?.let { { Text(it, fontFamily = InstrumentSans) } },
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirmar(password) }, enabled = puedeEnviar) {
                if (guardando) {
                    CircularProgressIndicator(color = T.action, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (guardando) "Guardando…" else "Confirmar y guardar", fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !guardando) { Text("Cancelar", fontFamily = InstrumentSans) }
        },
    )
}

@Composable
private fun SectionBody(
    title: String,
    description: String,
    content: @Composable () -> Unit,
) {
    val T = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = T.textPrimary)
        Text(description, fontFamily = InstrumentSans, fontSize = 13.sp, color = T.textMuted)
        content()
        Spacer(Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------------------
// Editar foto
// ---------------------------------------------------------------------------

@Composable
private fun PhotoSection(photoUri: String?, onPick: () -> Unit, onRemove: () -> Unit) {
    val T = LocalAppColors.current
    SectionBody(
        title = "Editar foto",
        description = "Cambia tu foto de perfil. La imagen se mostrará de forma circular.",
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .dashedBorder(1.5.dp, T.inputBorder, 16.dp)
                .clickable(onClick = onPick)
                .padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (photoUri == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.CloudUpload,
                        contentDescription = null,
                        tint = T.textSubtle,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Toca para seleccionar una imagen",
                        fontFamily = InstrumentSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = T.blue,
                    )
                    Text(
                        "PNG, JPG hasta 5 MB",
                        fontFamily = InstrumentSans,
                        fontSize = 12.sp,
                        color = T.textMuted,
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = photoUri.toUri(),
                        contentDescription = "Foto de perfil",
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Toca para cambiar la imagen",
                        fontFamily = InstrumentSans,
                        fontSize = 12.sp,
                        color = T.textMuted,
                    )
                }
            }
        }
        if (photoUri != null) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onRemove) {
                    Text("Quitar foto", fontFamily = InstrumentSans, fontSize = 13.sp, color = T.coral)
                }
            }
        }
    }
}


// ---------------------------------------------------------------------------
// Información de contacto
// ---------------------------------------------------------------------------

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = LocalAppColors.current.inputBg,
    unfocusedContainerColor = LocalAppColors.current.inputBg,
    disabledContainerColor = LocalAppColors.current.inputBg,
    focusedBorderColor = LocalAppColors.current.coral,
    unfocusedBorderColor = LocalAppColors.current.inputBorder,
    disabledBorderColor = LocalAppColors.current.inputBorder,
    focusedLabelColor = LocalAppColors.current.textMuted,
    unfocusedLabelColor = LocalAppColors.current.textMuted,
    disabledLabelColor = LocalAppColors.current.textSubtle,
    focusedTextColor = LocalAppColors.current.textPrimary,
    unfocusedTextColor = LocalAppColors.current.textPrimary,
    disabledTextColor = LocalAppColors.current.textSubtle,
    cursorColor = LocalAppColors.current.coral,
)

@Composable
private fun ContactSection(draft: UserProfile, onChange: (UserProfile) -> Unit) {
    SectionBody(
        title = "Información de contacto",
        description = "Actualiza tu correo, teléfono y ubicación.",
    ) {
        OutlinedTextField(
            value = draft.email,
            onValueChange = { onChange(draft.copy(email = it)) },
            label = { Text("Correo electrónico") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = draft.phone,
            onValueChange = { onChange(draft.copy(phone = it)) },
            label = { Text("Teléfono") },
            placeholder = { Text("Teléfono") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = draft.age,
            onValueChange = { onChange(draft.copy(age = it)) },
            label = { Text("Edad") },
            placeholder = { Text("Edad") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        LocationDropdown(
            label = "Región",
            value = draft.region,
            placeholder = "Seleccione una región",
            options = ChileLocations.regions,
            enabled = true,
            onSelect = { onChange(draft.copy(region = it, city = "", commune = "")) },
        )
        LocationDropdown(
            label = "Ciudad",
            value = draft.city,
            placeholder = if (draft.region.isBlank()) "Primero seleccione una región" else "Seleccione una ciudad",
            options = ChileLocations.citiesOf(draft.region),
            enabled = draft.region.isNotBlank(),
            onSelect = { onChange(draft.copy(city = it, commune = "")) },
        )
        LocationDropdown(
            label = "Comuna",
            value = draft.commune,
            placeholder = if (draft.city.isBlank()) "Primero seleccione una ciudad" else "Seleccione una comuna",
            options = ChileLocations.communesOf(draft.region, draft.city),
            enabled = draft.city.isNotBlank(),
            onSelect = { onChange(draft.copy(commune = it)) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationDropdown(
    label: String,
    value: String,
    placeholder: String,
    options: List<String>,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, fontFamily = InstrumentSans, fontSize = 14.sp) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Acerca de mí
// ---------------------------------------------------------------------------

@Composable
private fun AboutSection(about: String, onChange: (String) -> Unit) {
    SectionBody(
        title = "Acerca de mí",
        description = "Cuéntales a otros usuarios quién eres y qué te motiva.",
    ) {
        OutlinedTextField(
            value = about,
            onValueChange = onChange,
            label = { Text("Descripción") },
            placeholder = { Text("Escribe una descripción sobre ti...") },
            minLines = 6,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}


// ---------------------------------------------------------------------------
// Privacidad
// ---------------------------------------------------------------------------

@Composable
private fun PrivacySection(privacy: PrivacySettings, onChange: (PrivacySettings) -> Unit) {
    SectionBody(
        title = "Privacidad",
        description = "Controla qué información de tu perfil es visible para otros usuarios.",
    ) {
        PrivacyGroup("Información Personal") {
            PrivacyToggle(
                title = "Horas de voluntariado",
                subtitle = "Mostrar u ocultar las horas de voluntariado (incluyendo el ícono)",
                checked = privacy.volunteerHours,
                onCheckedChange = { onChange(privacy.copy(volunteerHours = it)) },
            )
            PrivacyToggle(
                title = "Edad",
                subtitle = "Mostrar u ocultar tu edad (incluyendo el ícono)",
                checked = privacy.age,
                onCheckedChange = { onChange(privacy.copy(age = it)) },
            )
        }
        PrivacyGroup("Información de Contacto") {
            PrivacyToggle(
                title = "Correo electrónico",
                subtitle = "Controla la visibilidad de tu email",
                checked = privacy.email,
                onCheckedChange = { onChange(privacy.copy(email = it)) },
            )
            PrivacyToggle(
                title = "Teléfono",
                subtitle = "Mostrar u ocultar tu número de teléfono",
                checked = privacy.phone,
                onCheckedChange = { onChange(privacy.copy(phone = it)) },
            )
            PrivacyToggle(
                title = "Ubicación",
                subtitle = "Mostrar u ocultar tu ubicación (incluyendo el ícono)",
                checked = privacy.location,
                onCheckedChange = { onChange(privacy.copy(location = it)) },
            )
        }
        PrivacyGroup("Contenido del Perfil") {
            PrivacyToggle(
                title = "Acerca de mí",
                subtitle = "Mostrar u ocultar tu descripción personal",
                checked = privacy.aboutMe,
                onCheckedChange = { onChange(privacy.copy(aboutMe = it)) },
            )
            PrivacyToggle(
                title = "Experiencia de Voluntariados",
                subtitle = "Mostrar u ocultar tu historial de voluntariados",
                checked = privacy.volunteerExperience,
                onCheckedChange = { onChange(privacy.copy(volunteerExperience = it)) },
            )
            PrivacyToggle(
                title = "Reseñas y Referencias",
                subtitle = "Mostrar u ocultar reseñas sobre tu trabajo",
                checked = privacy.reviews,
                onCheckedChange = { onChange(privacy.copy(reviews = it)) },
            )
        }
    }
}

@Composable
private fun PrivacyGroup(title: String, content: @Composable () -> Unit) {
    val T = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(T.card)
            .border(1.dp, T.border1, RoundedCornerShape(16.dp))
            .border(1.dp, T.border1, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text(
            title,
            fontFamily = InstrumentSans,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = T.textPrimary,
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun PrivacyToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val T = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = T.textPrimary)
            Text(subtitle, fontFamily = InstrumentSans, fontSize = 11.sp, color = T.textMuted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = T.blue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = T.textSubtle,
            ),
        )
    }
}
