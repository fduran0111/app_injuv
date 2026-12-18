package com.injuv.voluntariado.data.api

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.core.content.edit

/**
 * Sesión del usuario: guarda el JWT y los datos de `/auth/me` en SharedPreferences privadas
 * de la app, y expone el usuario actual como StateFlow para que la navegación reaccione
 * (sin usuario → pantalla de login).
 */
object SessionManager {
    private const val PREFS = "injuv_session"
    private const val KEY_TOKEN = "token"
    private const val KEY_USER = "user"
    private const val KEY_CALIFICAR = "calificar_recordadas"

    private lateinit var appContext: Context
    private lateinit var prefs: SharedPreferences

    private val _user = MutableStateFlow<Usuario?>(null)
    val user: StateFlow<Usuario?> = _user.asStateFlow()

    @Volatile
    var token: String? = null
        private set

    private val _motivoCierre = MutableStateFlow<String?>(null)
    /** Por qué el servidor cerró la sesión (401); el login lo muestra hasta volver a entrar. */
    val motivoCierre: StateFlow<String?> = _motivoCierre.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        appContext = context.applicationContext
        prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_TOKEN) && !prefs.contains(KEY_USER)) return
        try {
            val jwt = CifradoSesion.descifrar(KEY_TOKEN, requireNotNull(prefs.getString(KEY_TOKEN, null)))
            require(jwt.isNotBlank())
            val json = CifradoSesion.descifrar(KEY_USER, requireNotNull(prefs.getString(KEY_USER, null)))
            val usuario = ApiClient.json.decodeFromString(Usuario.serializer(), json)
            token = jwt
            _user.value = usuario
        } catch (_: Exception) {
            cerrarSesion()
        }
    }

    private fun cifrarUsuario(usuario: Usuario) =
        CifradoSesion.cifrar(KEY_USER, ApiClient.json.encodeToString(Usuario.serializer(), usuario))

    @Synchronized
    fun guardar(respuesta: TokenResponse) {
        try {
            prefs.edit {
                putString(KEY_TOKEN, CifradoSesion.cifrar(KEY_TOKEN, respuesta.access_token))
                putString(KEY_USER, cifrarUsuario(respuesta.user))
            }
        } catch (_: Exception) {
            cerrarSesion()
            throw ApiException("No se pudo proteger la sesión en este dispositivo. Vuelve a intentarlo.")
        }
        _motivoCierre.value = null
        token = respuesta.access_token
        _user.value = respuesta.user
    }

    @Synchronized
    fun actualizarUsuario(usuario: Usuario) {
        if (token == null || usuario.id != _user.value?.id) return
        try {
            prefs.edit { putString(KEY_USER, cifrarUsuario(usuario)) }
        } catch (_: Exception) {
            cerrarSesion()
            return
        }
        _user.value = usuario
    }

    /** Refresca los datos del usuario desde la API (por si cambió su rol, horas, etc.). */
    suspend fun refrescar() {
        if (token == null) return
        runCatching { ApiClient.call { me() } }.onSuccess { actualizarUsuario(it) }
    }

    @Synchronized
    fun cerrarSesion() {
        token = null
        prefs.edit { clear() }
        for (nombre in listOf("injuv_prefs", "injuv_profile", "injuv_applications", "injuv_attendance", "lecturas_academia")) {
            appContext.getSharedPreferences(nombre, Context.MODE_PRIVATE).edit { clear() }
        }
        _user.value = null
    }

    /** Un 401 con token cerró la sesión; [mensaje] es el "detail" del servidor, si vino. */
    @Synchronized
    internal fun onSessionExpired(tokenEnviado: String, mensaje: String?) {
        // Un 401 tardío no debe cerrar la sesión de otra cuenta.
        if (token != tokenEnviado) return
        _motivoCierre.value = mensaje?.takeIf { it.isNotBlank() } ?: "Tu sesión expiró. Vuelve a iniciar sesión."
        cerrarSesion()
    }

    fun limpiarMotivoCierre() {
        _motivoCierre.value = null
    }

    // ---------- Recordatorios de calificación ya mostrados ----------

    /** Ids de postulaciones cuya invitación a calificar a la ONG ya se mostró. */
    fun calificarVistos(): Set<Int> =
        prefs.getStringSet(KEY_CALIFICAR, emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet()

    fun guardarCalificarVisto(postulacionId: Int) {
        val actuales = prefs.getStringSet(KEY_CALIFICAR, emptySet()).orEmpty()
        prefs.edit { putStringSet(KEY_CALIFICAR, actuales + postulacionId.toString()) }
        }
}
