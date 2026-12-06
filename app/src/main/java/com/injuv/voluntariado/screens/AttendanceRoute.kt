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
import java.util.TimeZone
import com.injuv.voluntariado.data.api.formatearFecha
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun AttendanceRoute(
    programTitle: String,
    programId: Int,
    onBack: () -> Unit,
    readOnly: Boolean = false,
    excludeUserIds: Set<Int> = emptySet(),
    onSaved: () -> Unit = {},
    /** Período del voluntariado (yyyy-MM-dd…): el backend rechaza pasar lista fuera de él o en días futuros. */
    fechaInicio: String? = null,
    fechaFin: String? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hoy = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("America/Santiago") }.format(Date())
    }
    // Fechas como "yyyy-MM-dd": se comparan como texto.
    val minimo = fechaInicio?.take(10)?.takeIf { it.length == 10 }
    val maximo = listOfNotNull(hoy, fechaFin?.take(10)?.takeIf { it.length == 10 }).min()
    // Si el voluntariado ya terminó, se abre en su último día en vez de en hoy.
    val fechaInicial = if (hoy > maximo) maximo else hoy
    val aunNoComienza = minimo != null && minimo > maximo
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
                roster = lista.map {
                    RosterEntry(it.id, it.usuario_nombre.ifBlank { it.usuario_email }, it.dias_asistidos, it.dias_con_lista)
                },
                initialDateKey = fechaInicial,
                minDateKey = minimo,
                maxDateKey = maximo,
                periodNotice = if (aunNoComienza) "El voluntariado comienza el ${formatearFecha(minimo)}. Podrás pasar lista desde ese día." else null,
                dateKey = fechaConsultada,
                selectDate = { if (!saving) fecha = it },
                initialPresent = presentes,
                saving = saving,
                readOnly = readOnly,
                onSave = { dateKey, seleccion ->
                    if (!saving && !readOnly && !aunNoComienza && dateKey == fecha) {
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
