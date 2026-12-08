package com.injuv.voluntariado.data

import com.injuv.voluntariado.data.api.Documento
import com.injuv.voluntariado.data.api.ForoCanal
import com.injuv.voluntariado.data.api.PostulacionUsuario
import org.junit.Assert.assertEquals
import org.junit.Test

class PendientesVoluntariadoTest {
    @Test fun laLecturaSoloAfectaSuSeccionYVoluntariado() {
        val activa = PostulacionUsuario(1, 10, estado = "Seleccionado")
        val postulaciones = listOf(activa, activa.copy(id = 2, oportunidad_id = 20),
            activa.copy(id = 3, oportunidad_id = 30, voluntariado_terminado = true))
        val foros = listOf(ForoCanal(10, no_leidos = 2), ForoCanal(30, no_leidos = 4))
        val documento = Documento(1, oportunidad_id = 10)
        val documentos = listOf(documento, Documento(2, oportunidad_id = 20))
        fun contar(canales: List<ForoCanal>, vistos: Set<String>) =
            pendientesPorVoluntariado(postulaciones, canales, documentos, vistos)

        val inicial = contar(foros, emptySet())
        assertEquals(3, inicial.getValue(10).total)
        assertEquals(4, inicial.values.sumOf { it.total })
        assertEquals(PendientesVoluntariado(0, 1), contar(emptyList(), emptySet())[10])
        val trasAcademia = contar(foros, setOf(documento.claveLectura()))
        assertEquals(PendientesVoluntariado(2, 0), trasAcademia[10])
        assertEquals(1, trasAcademia.getValue(20).total)
    }
}
