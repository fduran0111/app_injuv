package com.injuv.voluntariado.data.api

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints del backend FastAPI que usa la app (mismos que el frontend web).
 * Documentación interactiva: {API}/docs
 */
interface InjuvApi {

    // ---------- Sesión ----------
    @POST("auth/login")
    suspend fun login(@Body body: LoginBody): TokenResponse

    @POST("auth/register")
    suspend fun register(@Body body: RegisterBody): TokenResponse

    @GET("auth/me")
    suspend fun me(): Usuario

    // ---------- Perfil ----------
    @PUT("usuarios/me")
    suspend fun actualizarPerfil(@Body body: PerfilUsuarioBody): Usuario

    @Multipart
    @POST("usuarios/me/foto")
    suspend fun subirFoto(@Part imagen: MultipartBody.Part): Usuario

    @DELETE("usuarios/me/foto")
    suspend fun eliminarFoto(): Usuario

    // ---------- Oportunidades ----------
    @GET("oportunidades")
    suspend fun oportunidades(
        @Query("q") q: String? = null,
        @Query("region") region: String? = null,
        @Query("limit") limit: Int? = null,
    ): List<Oportunidad>

    @GET("oportunidades/{id}")
    suspend fun oportunidad(@Path("id") id: Int): Oportunidad

    /** Administrador: todos los voluntariados de su organización; tutor: los que tiene asignados. */
    @GET("oportunidades/mias")
    suspend fun oportunidadesMias(): List<Oportunidad>

    /** Voluntariados donde el usuario es encargado/tutor (designado desde la web o la app). */
    @GET("oportunidades/tutorias")
    suspend fun tutorias(): List<Oportunidad>

    @GET("oportunidades/{id}/encargados")
    suspend fun encargados(@Path("id") id: Int): List<Encargado>

    /** Reemplaza la lista de encargados (misma columna `encargados_ids` que usa la web). */
    @PUT("oportunidades/{id}/encargados")
    suspend fun guardarEncargados(@Path("id") id: Int, @Body body: EncargadosBody): List<Encargado>

    @POST("oportunidades/{id}/postular")
    suspend fun postular(@Path("id") id: Int, @Body body: PostularBody = PostularBody()): PostularResponse

    // ---------- Organización (integrantes) ----------
    @GET("organizaciones/{id}")
    suspend fun organizacionDetalle(@Path("id") id: Int): OrganizacionDetalle

    @GET("organizaciones/{id}/resenas")
    suspend fun organizacionResenas(@Path("id") id: Int): List<ResenaOrganizacion>

    @GET("organizaciones/mia")
    suspend fun miOrganizacion(): OrganizacionDetalle

    /** Solo el administrador de la organización. */
    @PUT("organizaciones/mia")
    suspend fun actualizarOrganizacion(@Body body: OrganizacionDetalle): OrganizacionDetalle

    /** Administrador y miembros de la organización del usuario. */
    @GET("organizaciones/mia/integrantes")
    suspend fun integrantes(): List<Integrante>

    @GET("oportunidades/{id}/postulaciones")
    suspend fun postulantes(@Path("id") id: Int): List<PostulacionOrg>

    @PATCH("postulaciones/{id}/asistencia")
    suspend fun registrarAsistencia(@Path("id") id: Int, @Body body: AsistenciaBody): PostulacionOrg

    @GET("oportunidades/{id}/asistencias")
    suspend fun asistencias(@Path("id") id: Int, @Query("fecha") fecha: String): List<AsistenciaRegistro>

    @PUT("oportunidades/{id}/asistencias")
    suspend fun guardarAsistencias(@Path("id") id: Int, @Body body: AsistenciaDiaBody): AsistenciaDiaResponse

    // ---------- Búsqueda de usuarios (organización/admin) ----------
    @GET("usuarios/buscar")
    suspend fun buscarUsuario(@Query("email") email: String): Usuario

    // ---------- Mis postulaciones ----------
    @GET("usuarios/me/postulaciones")
    suspend fun misPostulaciones(): List<PostulacionUsuario>

    /** Retira la postulación (estado "Declinada por usuario"). */
    @PUT("postulaciones/{id}/declinar")
    suspend fun declinar(@Path("id") id: Int): PostulacionUsuario

    /** Solo si fue "Seleccionado": "Confirmado" o "No confirmado". */
    @PUT("postulaciones/{id}/confirmacion")
    suspend fun confirmar(@Path("id") id: Int, @Body body: ConfirmacionBody): PostulacionUsuario

    /** Evalúa a la organización al terminar el voluntariado (nota 1-5 + texto + visibilidad). */
    @PUT("postulaciones/{id}/resena-usuario")
    suspend fun resenaUsuario(@Path("id") id: Int, @Body body: ResenaUsuarioBody): PostulacionUsuario

    // ---------- Certificados personales ----------
    /** Sube o reemplaza un certificado personal (PDF emitido hace menos de 6 meses). */
    @Multipart
    @POST("usuarios/me/certificados")
    suspend fun subirCertificadoPersonal(
        @Part("tipo") tipo: okhttp3.RequestBody,
        @Part("fecha_emision") fechaEmision: okhttp3.RequestBody,
        @Part archivo: MultipartBody.Part,
    ): Usuario

    @DELETE("usuarios/me/certificados/{tipo}")
    suspend fun eliminarCertificadoPersonal(@Path("tipo") tipo: String): Usuario

    // ---------- Contenido público ----------
    @GET("public/estadisticas")
    suspend fun estadisticas(): Estadisticas

    /** Fotos de portada administradas desde la web (inicio, galería y acceso). */
    @GET("portada")
    suspend fun portada(): PortadaPublica

    @GET("noticias")
    suspend fun noticias(@Query("limit") limit: Int = 50): List<Noticia>

    @GET("biblioteca/tematicas")
    suspend fun tematicas(): List<Tematica>

    @GET("biblioteca/documentos")
    suspend fun biblioteca(@Query("tematica_id") tematicaId: Int? = null): List<Documento>

    @GET("academia/documentos")
    suspend fun academia(
        @Query("categoria") categoria: String? = null,
        @Query("oportunidad_id") oportunidadId: Int? = null,
    ): List<Documento>

    // --- Notificaciones (las mismas que la campana de la web; leerlas aquí las marca allá) ---
    @GET("notificaciones")
    suspend fun notificaciones(@Query("limite") limite: Int = 50): NotificacionesResp

    @POST("notificaciones/{id}/leer")
    suspend fun leerNotificacion(@Path("id") id: Int): Notificacion

    @POST("notificaciones/leer-todas")
    suspend fun leerTodasNotificaciones(): LeidasResp

    // --- Foros por voluntariado (compartidos con la plataforma) ---
    @GET("foros")
    suspend fun foros(): List<ForoCanal>

    @GET("oportunidades/{id}/foro")
    suspend fun foroMensajes(@Path("id") id: Int, @Query("canal") canal: String): List<ForoMensaje>

    @POST("oportunidades/{id}/foro")
    suspend fun publicarEnForo(@Path("id") id: Int, @Body body: ForoMensajeBody): ForoMensaje

    /** Fija/desfija un mensaje del foro (solo staff: tutor, admin ONG o admin INJUV). */
    @PATCH("oportunidades/{id}/foro/{mensajeId}")
    suspend fun fijarMensaje(
        @Path("id") id: Int,
        @Path("mensajeId") mensajeId: Int,
        @Body body: FijarBody,
    ): ForoMensaje
}
