package com.injuv.voluntariado.data.api

import org.junit.Assert.*
import org.junit.Test

/** Parseo de GET /oportunidades/mias con el campo nuevo del Lote 3 y campos desconocidos. */
class ApiModelsTest {
    @Test fun puedeGestionarYCamposDesconocidosNoRompenElParseo() {
        val body = """
            [
              {"id": 1, "titulo": "Con gestión", "puede_gestionar": true, "campo_nuevo_backend": "x", "otro": {"a": [1, 2]}},
              {"id": 2, "titulo": "Solo lectura", "puede_gestionar": false},
              {"id": 3, "titulo": "Backend antiguo"}
            ]
        """.trimIndent()
        val lista = ApiClient.json.decodeFromString<List<Oportunidad>>(body)
        assertEquals(3, lista.size)
        assertEquals(true, lista[0].puede_gestionar)
        assertEquals(false, lista[1].puede_gestionar)
        assertNull(lista[2].puede_gestionar)
    }
}
