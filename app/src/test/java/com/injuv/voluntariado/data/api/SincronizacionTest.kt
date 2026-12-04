package com.injuv.voluntariado.data.api

import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SincronizacionTest {
    private val roster = listOf(PostulacionOrg(1), PostulacionOrg(2))

    @Test fun errorDeRedNoSeConvierteEnLista() {
        assertThrows(ApiException::class.java) {
            runBlocking { asistenciaDelDia(roster) { throw ApiException("Sin red") } }
        }
    }

    @Test fun distingueSinRegistroDeTodosAusentes() = runBlocking {
        assertNull(asistenciaDelDia(roster) { emptyList() })
        assertEquals(emptySet<Int>(), asistenciaDelDia(roster) {
            listOf(AsistenciaRegistro(1, false), AsistenciaRegistro(2, false))
        })
    }

    @Test fun cargaSoloPresentesDelRosterActual() = runBlocking {
        assertEquals(setOf(2), asistenciaDelDia(roster) {
            listOf(AsistenciaRegistro(1, false), AsistenciaRegistro(2, true), AsistenciaRegistro(3, true))
        })
    }

    @Test fun aceptaLimiteExactoYRechazaUnByteAdicional() {
        val limite = 1024 * 1024
        val datos = ByteArray(limite) { it.toByte() }
        val salida = ByteArrayOutputStream()
        runBlocking { copiarConLimite(datos.inputStream(), salida, 1) }
        assertArrayEquals(datos, salida.toByteArray())
        salida.reset()
        assertThrows(ApiException::class.java) {
            runBlocking { copiarConLimite((datos + 0.toByte()).inputStream(), salida, 1) }
        }
        assertTrue(salida.size() <= limite)
    }
}
