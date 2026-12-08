package com.injuv.voluntariado.data

import com.injuv.voluntariado.data.api.Documento
import com.injuv.voluntariado.data.api.ForoCanal
import com.injuv.voluntariado.data.api.PostulacionUsuario

internal val PostulacionUsuario.tienePanelActivo: Boolean
    get() = estado == "Seleccionado" && !voluntariado_terminado &&
        !rechazo_participacion && estado_confirmacion != "No confirmado"

internal data class PendientesVoluntariado(val foro: Int, val academia: Int) {
    val total get() = foro + academia
}

internal fun Documento.claveLectura() = "$oportunidad_id:$id"

internal fun pendientesPorVoluntariado(
    postulaciones: List<PostulacionUsuario>,
    foros: List<ForoCanal>,
    documentos: List<Documento>,
    vistos: Set<String>,
): Map<Int, PendientesVoluntariado> {
    val anuncios = foros.associate { it.oportunidad_id to it.no_leidos }
    val materiales = documentos.filterNot { it.claveLectura() in vistos }
        .distinctBy { it.claveLectura() }.groupingBy { it.oportunidad_id }.eachCount()
    return postulaciones.filter { it.tienePanelActivo }.associate {
        val id = it.oportunidad_id
        id to PendientesVoluntariado(anuncios[id] ?: 0, materiales[id] ?: 0)
    }
}
