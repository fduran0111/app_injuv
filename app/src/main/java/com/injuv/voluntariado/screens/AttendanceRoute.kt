package com.injuv.voluntariado.screens

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.injuv.voluntariado.components.EstadoCarga
import com.injuv.voluntariado.components.rememberCarga
import com.injuv.voluntariado.data.api.ApiClient
import com.injuv.voluntariado.data.api.asistenciaDelDia
import com.injuv.voluntariado.data.api.guardarAsistenciaDia
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun AttendanceRoute(
    programTitle: String,
    programId: Int,
    onBack: () -> Unit,
    readOnly: Boolean = false,
    excludeUserIds: Set<Int> = emptySet(),
    fechaInicio: String? = null,
    fechaFin: String? = null,
    onSaved: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hoy = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    // El backend solo acepta listas dentro del período del voluntariado y no futuras.
    val minFecha = fechaInicio?.takeIf { it.isNotBlank() }
    val maxFecha = listOfNotNull(fechaFin?.takeIf { it.isNotBlank() }, hoy).minOrNull()
    val fechaInicial = when {
        minFecha != null && hoy < minFecha -> minFecha
        maxFecha != null && hoy > maxFecha -> maxFecha
        else -> hoy
    }
    var fecha by rememberSaveable(programId) { mutableStateOf(fechaInicial) }
    var saving by remember { mutableStateOf(false) }
    val roster = rememberCarga(programId, excludeUserIds) {
        ApiClient.call { postulantes(programId) }.filter { it.participa && it.usuario_id !in excludeUserIds }
    }
    EstadoCarga(roster, Modifier.fillMaxSize()) { lista ->
        val fechaConsultada = fecha
        val dia = rememberCarga(programId, lista, fechaConsultada) {
            asistenciaDelDia(lista) { ApiClient.call { asistencias(programId, fechaConsultada) } }
        }
        EstadoCarga(dia, Modifier.fillMaxSize()) { presentes ->
            AttendanceScreen(
                programTitle = programTitle,
                roster = lista.map { RosterEntry(it.id, it.usuario_nombre.ifBlank { it.usuario_email }) },
                initialDateKey = hoy,
                dateKey = fechaConsultada,
                minDateKey = minFecha,
                maxDateKey = maxFecha,
                selectDate = { if (!saving) fecha = it },
                initialPresent = presentes,
                saving = saving,
                readOnly = readOnly,
                onSave = { dateKey, seleccion ->
                    if (!saving && !readOnly && dateKey == fecha) {
                        saving = true
                        scope.launch {
                            try {
                                guardarAsistenciaDia(programId, dateKey, lista, seleccion)
                                onSaved()
                                onBack()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(context, e.message ?: "No se pudo guardar la lista.", Toast.LENGTH_LONG).show()
                            } finally {
                                saving = false
                            }
                        }
                    }
                },
                onBack = onBack,
            )
        }
    }
}
