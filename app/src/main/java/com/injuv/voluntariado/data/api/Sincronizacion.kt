package com.injuv.voluntariado.data.api

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.injuv.voluntariado.data.OrgProfile
import com.injuv.voluntariado.data.ForumMessage
import com.injuv.voluntariado.data.UserProfile
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.core.net.toUri

/*
 * Operaciones que antes se guardaban solo en el teléfono y ahora van al backend de la
 * plataforma (misma API y base de datos que la web).
 */

/** Registra la asistencia a la actividad ("SI" / "No") solo de quienes cambiaron. */
suspend fun guardarAsistencia(postulantes: List<PostulacionOrg>, presentes: Set<Int>) {
    for (p in postulantes) {
        val nuevo = if (p.id in presentes) "SI" else "No"
        if (p.asistencia_actividad != nuevo) {
            ApiClient.call { registrarAsistencia(p.id, AsistenciaBody(asistencia_actividad = nuevo)) }
        }
    }
}

/**
 * Presentes guardados en el historial de una fecha; `null` si ese día nunca se pasó lista.
 * Solo devuelve ids que siguen en la lista actual.
 */
suspend fun asistenciaDelDia(roster: List<PostulacionOrg>, cargar: suspend () -> List<AsistenciaRegistro>): Set<Int>? {
    val registros = cargar()
    if (registros.isEmpty()) return null
    val validos = roster.map { it.id }.toSet()
    return registros.filter { it.presente && it.postulacion_id in validos }.map { it.postulacion_id }.toSet()
}

/** Guarda la lista de un día en el historial; el backend además actualiza la asistencia a la actividad. */
suspend fun guardarAsistenciaDia(oportunidadId: Int, fecha: String, roster: List<PostulacionOrg>, presentes: Set<Int>) {
    ApiClient.call {
        guardarAsistencias(
            oportunidadId,
            AsistenciaDiaBody(fecha, roster.map { AsistenciaRegistro(it.id, it.id in presentes) }),
        )
    }
}

/**
 * Guarda en el backend los datos de la cuenta (nombre, correo, teléfono, ubicación y foto).
 * La privacidad es solo local del teléfono. Si cambia el correo, el backend exige la contraseña actual.
 */
suspend fun guardarPerfil(
    context: Context,
    usuario: Usuario,
    antes: UserProfile,
    despues: UserProfile,
    passwordActual: String? = null,
): Usuario {
    val (nombre, apellido) = separarNombre(despues.name.trim(), usuario)
    val cambiaCorreo = !despues.email.trim().equals(usuario.email.trim(), ignoreCase = true)
    var actualizado = ApiClient.call {
        actualizarPerfil(
            PerfilUsuarioBody(
                nombre = nombre,
                apellido = apellido,
                email = despues.email.trim(),
                password_actual = if (cambiaCorreo) passwordActual else null,
                telefono = despues.phone.trim().ifBlank { null },
                region = despues.region.trim().ifBlank { null },
                ciudad = despues.city.trim().ifBlank { null },
                comuna = despues.commune.trim().ifBlank { null },
                sexo = usuario.sexo.ifBlank { null },
                fecha_nacimiento = usuario.fecha_nacimiento,
                acerca_de = despues.about.trim().ifBlank { null },
            ),
        )
    }
    if (despues.photoUri != antes.photoUri) {
        val uri = despues.photoUri
        actualizado = if (uri != null) {
            conArchivoParaSubir(context, uri.toUri(), 5) { archivo ->
                val mime = context.contentResolver.getType(uri.toUri()) ?: "image/jpeg"
                val extension = mime.substringAfter("/", "jpg").replace("jpeg", "jpg")
                val parte = MultipartBody.Part.createFormData("imagen", "foto.$extension", archivo.asRequestBody(mime.toMediaTypeOrNull()))
                ApiClient.call { subirFoto(parte) }
            }
        } else if (usuario.tiene_foto) {
            ApiClient.call { eliminarFoto() }
        } else {
            actualizado
        }
    }
    return actualizado
}

private fun separarNombre(completo: String, usuario: Usuario): Pair<String, String> {
    if (completo == usuario.nombreCompleto) return usuario.nombre to usuario.apellido
    val apellido = usuario.apellido.trim()
    if (apellido.isNotEmpty() && completo.endsWith(" $apellido")) {
        return completo.removeSuffix(" $apellido").trim() to apellido
    }
    val partes = completo.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        partes.size >= 2 -> partes.first() to partes.drop(1).joinToString(" ")
        else -> completo to apellido.ifBlank { completo }
    }
}

/**
 * Sube un certificado personal (`antecedentes` / `inhabilidades`) como PDF. La plataforma
 * exige `fecha_emision` (yyyy-MM-dd) de los últimos 6 meses y reemplaza el del mismo tipo.
 */
suspend fun subirCertPersonal(context: Context, tipo: String, fechaEmision: String, uri: Uri): Usuario =
    conArchivoParaSubir(context, uri, 10) { archivo ->
        val resolver = context.contentResolver
        val nombre = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }?.takeIf { it.isNotBlank() } ?: "certificado.pdf"
        val texto = "text/plain".toMediaTypeOrNull()
        val parte = MultipartBody.Part.createFormData("archivo", nombre, archivo.asRequestBody("application/pdf".toMediaTypeOrNull()))
        ApiClient.call {
            subirCertificadoPersonal(tipo.toRequestBody(texto), fechaEmision.toRequestBody(texto), parte)
        }
    }

// Valida antes de iniciar la petición, incluso si el proveedor no informa el tamaño.
private suspend fun <T> conArchivoParaSubir(context: Context, uri: Uri, maxMb: Int, subir: suspend (File) -> T): T =
    withContext(Dispatchers.IO) {
        val archivo = File.createTempFile("upload-", ".tmp", context.cacheDir)
        try {
            val entrada = context.contentResolver.openInputStream(uri)
                ?: throw ApiException("No se pudo leer el archivo seleccionado.")
            entrada.use { input ->
                archivo.outputStream().use { output ->
                    copiarConLimite(input, output, maxMb)
                }
            }
            subir(archivo)
        } finally {
            archivo.delete()
        }
    }

internal suspend fun copiarConLimite(input: InputStream, output: OutputStream, maxMb: Int) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    while (true) {
        kotlin.coroutines.coroutineContext.ensureActive()
        val n = input.read(buffer)
        if (n < 0) return
        total += n
        if (total > maxMb * 1024L * 1024) throw ApiException("El archivo supera el máximo de $maxMb MB.")
        output.write(buffer, 0, n)
    }
}

fun OrganizacionDetalle.aOrgProfile(): OrgProfile = OrgProfile(
    name = nombre,
    about = descripcion,
    email = email_contacto,
    phone = telefono_contacto,
    website = sitio_web,
)

fun OrganizacionDetalle.conCambios(org: OrgProfile): OrganizacionDetalle = copy(
    nombre = org.name,
    descripcion = org.about,
    email_contacto = org.email,
    telefono_contacto = org.phone,
    sitio_web = org.website,
)

/** Mensaje del foro (API) al modelo de la pantalla; marca a los tutores junto a su nombre. */
fun ForoMensaje.aForumMessage(): ForumMessage = ForumMessage(
    id = id,
    author = if (es_tutor) "$autor_nombre · Tutor" else autor_nombre,
    text = texto,
    date = fechaCorta(created_at),
    fijado = fijado,
)

private fun fechaCorta(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    return runCatching {
        // El backend guarda `datetime.now()` naive en columnas DateTime sin zona horaria;
        // el servidor (Render) corre en UTC, así que el ISO recibido representa UTC.
        // Se interpreta como UTC y se muestra en la zona local de Chile (America/Santiago),
        // que ajusta sola el horario de verano/invierno.
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val fecha = parser.parse(iso.take(19))!!
        SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("es-CL")).apply {
            timeZone = TimeZone.getTimeZone("America/Santiago")
        }.format(fecha)
    }.getOrDefault(iso)
}
