package com.injuv.voluntariado.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.injuv.voluntariado.data.api.ApiClient
import com.injuv.voluntariado.data.api.Encargado
import com.injuv.voluntariado.data.api.Integrante
import com.injuv.voluntariado.data.api.Oportunidad
import com.injuv.voluntariado.data.api.OrganizacionDetalle
import kotlinx.coroutines.CancellationException

/** Estado compartido por las pantallas de una organización, nunca entre cuentas. */
internal class OrganizacionState {
    var detalle by mutableStateOf<OrganizacionDetalle?>(null)
    var integrantes by mutableStateOf(emptyList<Integrante>())
        private set
    var oportunidades by mutableStateOf(emptyList<Oportunidad>())
        private set
    var encargados by mutableStateOf(emptyMap<Int, List<Encargado>>())
        private set
    var error by mutableStateOf<String?>(null)
        private set

    suspend fun cargar() {
        error = null
        suspend fun cargarParte(carga: suspend () -> Unit) {
            try {
                carga()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "No se pudieron cargar los datos de la organización."
            }
        }
        cargarParte { detalle = ApiClient.call { miOrganizacion() } }
        cargarParte { integrantes = ApiClient.call { integrantes() } }
        cargarParte {
            oportunidades = ApiClient.call { oportunidadesMias() }
            encargados = encargados.filterKeys { id -> oportunidades.any { it.id == id } }
            for (op in oportunidades) {
                cargarParte { actualizarEncargados(op.id, ApiClient.call { encargados(op.id) }) }
            }
        }
    }

    fun actualizarEncargados(id: Int, lista: List<Encargado>) {
        encargados = encargados + (id to lista)
    }
}
