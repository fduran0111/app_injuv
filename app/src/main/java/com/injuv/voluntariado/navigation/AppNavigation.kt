package com.injuv.voluntariado.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.injuv.voluntariado.components.BottomNavItem
import com.injuv.voluntariado.components.Cargando
import com.injuv.voluntariado.components.LocalAbrirPerfil
import com.injuv.voluntariado.components.descargarArchivo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.style.TextAlign
import com.injuv.voluntariado.screens.MisVoluntariadosScreen
import com.injuv.voluntariado.components.ResourcesMenuCard
import com.injuv.voluntariado.components.StatusAlertSheet
import com.injuv.voluntariado.components.BottomNavIcon
import com.injuv.voluntariado.components.rememberCarga
import com.injuv.voluntariado.data.NotificationPreferences
import com.injuv.voluntariado.data.claveLectura
import com.injuv.voluntariado.data.pendientesPorVoluntariado
import com.injuv.voluntariado.data.tienePanelActivo
import com.injuv.voluntariado.data.api.Documento
import com.injuv.voluntariado.data.api.ForoCanal
import com.injuv.voluntariado.data.api.FijarBody
import com.injuv.voluntariado.data.api.ForoMensaje
import com.injuv.voluntariado.data.api.ForoMensajeBody
import com.injuv.voluntariado.data.OrganizacionState
import com.injuv.voluntariado.data.api.aForumMessage
import com.injuv.voluntariado.data.api.guardarPerfil
import com.injuv.voluntariado.data.api.ApiClient
import com.injuv.voluntariado.data.api.ConfirmacionBody
import com.injuv.voluntariado.data.api.EncargadosBody
import com.injuv.voluntariado.data.api.Oportunidad
import com.injuv.voluntariado.data.api.PostulacionUsuario
import com.injuv.voluntariado.data.api.pendienteCalificarOrg
import com.injuv.voluntariado.data.api.SessionManager
import com.injuv.voluntariado.data.ForumChannel
import com.injuv.voluntariado.data.Opportunity
import com.injuv.voluntariado.data.ProfilePreferences
import com.injuv.voluntariado.data.SessionPreferences
import com.injuv.voluntariado.data.UserProfile
import com.injuv.voluntariado.data.api.Usuario
import com.injuv.voluntariado.screens.AcademyScreen
import com.injuv.voluntariado.screens.ApplicationDetailScreen
import com.injuv.voluntariado.screens.ApplicationsScreen
import com.injuv.voluntariado.screens.AssignTutorScreen
import com.injuv.voluntariado.screens.AttendanceRoute
import com.injuv.voluntariado.screens.AuthScreen
import com.injuv.voluntariado.data.api.Notificacion
import com.injuv.voluntariado.screens.CertificadosScreen
import com.injuv.voluntariado.screens.EditProfileScreen
import com.injuv.voluntariado.screens.ForumScreen
import com.injuv.voluntariado.screens.ForumsScreen
import com.injuv.voluntariado.screens.HomeScreen
import com.injuv.voluntariado.screens.LibraryScreen
import com.injuv.voluntariado.screens.NewsDetailScreen
import com.injuv.voluntariado.screens.NewsScreen
import com.injuv.voluntariado.screens.NotificationSettingsScreen
import com.injuv.voluntariado.screens.NotificationsScreen
import com.injuv.voluntariado.screens.OrgProfileScreen
import com.injuv.voluntariado.screens.ProfileScreen
import com.injuv.voluntariado.screens.SettingsScreen
import com.injuv.voluntariado.screens.TutorDashboardScreen
import com.injuv.voluntariado.screens.TutorListScreen
import com.injuv.voluntariado.screens.VoluntariadoPanelScreen
import com.injuv.voluntariado.screens.computeAgeYears
import com.injuv.voluntariado.ui.theme.LocalAppColors
import com.injuv.voluntariado.ui.theme.InstrumentSans
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.core.content.edit

private val screensWithBottomNav = setOf(
    "home",
    "applications",
    "news",
    "profile",
    "mis_voluntariados",
    "academy",
    "library",
    "tutor_list",
    "tutor_home",
    "forums",
)

private fun NavHostController.goTo(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            inclusive = false
            saveState = false
        }
        launchSingleTop = true
        restoreState = false
    }
}

@Composable
fun InjuvApp(
    isDarkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val session = remember { SessionPreferences(context) }
    val profilePrefs = remember { ProfilePreferences(context) }
    // Roles según la API (los mismos que en la web):
    //  - super tutor: administrador de la organización, gestiona todo;
    //  - tutor: integrante asignado como encargado de uno o más voluntariados;
    //  - voluntario: cualquier otra cuenta.
    var orgVersion by remember { mutableIntStateOf(0) }
    var attendanceVersion by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    fun avisar(e: Throwable) {
        Toast.makeText(context, e.message ?: "Ocurrió un error inesperado.", Toast.LENGTH_LONG).show()
    }

    // Sin sesión se muestra el login; al iniciar sesión (o si el token expira) cambia solo.
    val usuario by SessionManager.user.collectAsState()
    val cuentaActual = usuario
    if (cuentaActual == null) {
        AuthScreen(
            onAuthenticated = { u, birthMillis ->
                val loaded = profilePrefs.load(u.id).completarCon(u)
                profilePrefs.save(u.id, if (birthMillis != null) loaded.copy(age = computeAgeYears(birthMillis).toString()) else loaded)
            },
        )
        return
    }
    var userProfile by remember(cuentaActual) {
        mutableStateOf(profilePrefs.load(cuentaActual.id).completarCon(cuentaActual))
    }
    LaunchedEffect(usuario?.id) { SessionManager.refrescar() }
    val orgRef = usuario?.organizacion
    val org = remember(usuario?.id, orgRef) { OrganizacionState() }
    val orgOportunidades = org.oportunidades
    var tutoriasCargadas by remember(usuario?.id) { mutableStateOf<List<Oportunidad>?>(null) }
    val tutorias = tutoriasCargadas.orEmpty()
    val esSuperTutor = orgRef?.rol == "admin"
    val isOrgMode = orgRef != null
    // El super tutor puede pasar lista en todos los voluntariados de su organización.
    val tutorPrograms = if (esSuperTutor) orgOportunidades else tutorias
    val isTutorMode = tutorPrograms.isNotEmpty()
    // Solo se gestionan los programas que la cuenta realmente tutorea: un acceso heredado
    // (p. ej. una postulación de antes de ser cuenta organización) queda en solo lectura.
    val puedePasarLista = { id: Int -> tutorPrograms.any { it.id == id } }
    LaunchedEffect(org, orgVersion) {
        if (orgRef != null) org.cargar()
    }

    // Notificaciones del servidor (las mismas de la campana web): leerlas aquí las marca allá.
    var foros by remember(usuario?.id) { mutableStateOf<List<ForoCanal>>(emptyList()) }
    var lecturaForo by remember(usuario?.id) { mutableIntStateOf(0) }
    var notificaciones by remember(usuario?.id) { mutableStateOf<List<Notificacion>>(emptyList()) }
    var postulaciones by remember(usuario?.id) { mutableStateOf<List<PostulacionUsuario>>(emptyList()) }
    var documentos by remember(usuario?.id) { mutableStateOf<List<Documento>>(emptyList()) }
    val lecturas = remember { context.getSharedPreferences("lecturas_academia", 0) }
    val clave = "${ApiClient.baseUrl}:${usuario?.id}"
    var vistos by remember(clave) { mutableStateOf(lecturas.getStringSet(clave, emptySet()).orEmpty().toSet()) }
    fun registrarDocumentos(lista: List<Documento>) {
        val nuevos = vistos + lista.map { it.claveLectura() }
        if (nuevos != vistos) {
            vistos = nuevos
            lecturas.edit { putStringSet(clave, nuevos) }
            }
    }
    val pendientes = remember(postulaciones, foros, documentos, vistos) {
        pendientesPorVoluntariado(postulaciones, foros, documentos, vistos)
    }
    var calificarPendientes by remember { mutableStateOf<List<PostulacionUsuario>>(emptyList()) }
    var showStatusAlert by remember { mutableStateOf(false) }
    val notifPrefs = remember { NotificationPreferences(context) }
    // "Por calificar" ya tiene su sección con acción, así que ese tipo no se repite en la lista.
    val visibles = notificaciones.filter { it.tipo != "pendiente_calificar" && notifPrefs.permite(it.tipo) }
    val noLeidas = visibles.filter { !it.leida }
    // Las cuentas de organización tienen su historial en solo lectura: no califican (403).
    val puedeCalificar = usuario?.rol == "user"

    fun marcarLeidas() {
        // Los anuncios se leen en el foro, no al cerrar la campana.
        val otras = visibles.filter { !it.leida && it.tipo != "anuncio_foro" }
        scope.launch {
            for (n in otras) {
                runCatching { ApiClient.call { leerNotificacion(n.id) } }.onSuccess { leida ->
                    notificaciones = notificaciones.map { if (it.id == n.id) leida else it }
                }
            }
        }
    }

    // Cada 30 s refresca postulaciones y notificaciones; si llega una nueva, el aviso se abre solo.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(usuario?.id, lifecycle) {
        if (usuario == null) return@LaunchedEffect
        var primera = true
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                sondear { ApiClient.call { notificaciones() } }.onSuccess { resp ->
                    val conocidas = notificaciones.map { it.id }.toSet()
                    val llegaron = resp.items.any { !it.leida && it.id !in conocidas && it.tipo != "pendiente_calificar" && notifPrefs.permite(it.tipo) }
                    notificaciones = resp.items
                    // Al abrir la app solo se avisa si hay no leídas; después, solo por las que llegan.
                    if (llegaron && (!primera || resp.no_leidas > 0)) showStatusAlert = true
                }
                primera = false
                sondear { ApiClient.call { misPostulaciones() } }.onSuccess { lista ->
                    postulaciones = lista
                    // Voluntariados terminados pendientes de tu reseña a la organización.
                    val recordadas = SessionManager.calificarVistos()
                    val nuevasCalificar = if (usuario?.rol != "user") emptyList()
                        else lista.filter { it.pendienteCalificarOrg() && it.id !in recordadas }
                    if (nuevasCalificar.any { n -> calificarPendientes.none { it.id == n.id } } && notifPrefs.permiteCalificar()) {
                        showStatusAlert = true
                    }
                    calificarPendientes = nuevasCalificar
                }
                val version = lecturaForo
                sondear { ApiClient.call { foros() } }.onSuccess { if (lecturaForo == version) foros = it }
                if (postulaciones.any { it.tienePanelActivo }) {
                    sondear { ApiClient.call { academia() } }.onSuccess { documentos = it }
                }
                delay(30_000)
            }
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val currentBaseRoute = currentRoute.substringBefore("/")

    fun abrirNotificacion(n: Notificacion) {
        if (!n.leida && n.tipo != "anuncio_foro") {
            notificaciones = notificaciones.map { if (it.id == n.id) it.copy(leida = true) else it }
            scope.launch { runCatching { ApiClient.call { leerNotificacion(n.id) } } }
        }
        val opId = n.oportunidadId
        when (n.tipo) {
            "estado_postulacion", "postulacion_enviada" -> navController.goTo(if (isOrgMode) "home" else "mis_voluntariados")
            "anuncio_foro" -> if (opId != null) navController.navigate("forum/$opId")
            "nueva_postulacion", "miembro_agregado" -> navController.goTo(if (isTutorMode) "tutor_list" else "home")
            "encargado_asignado" -> navController.goTo("tutor_list")
            "pendiente_calificar" -> navController.goTo("profile")
            // Certificados de asistencia por emitir: a la lista de ese voluntariado si se gestiona.
            "certificado_asistencia" -> when {
                opId != null && esSuperTutor -> navController.navigate("org_attendance/$opId")
                opId != null && tutorias.any { it.id == opId } -> navController.navigate("tutor_home/$opId")
                else -> navController.goTo("home")
            }
            else -> navController.goTo("applications")
        }
    }

    // Al entrar a estas pantallas se refrescan las tutorías: si la ONG te acaba de designar,
    // la pestaña Tutoría aparece sin tener que cerrar sesión.
    LaunchedEffect(usuario?.id, currentBaseRoute, orgVersion) {
        if (tutoriasCargadas == null || currentBaseRoute in setOf("home", "tutor_home", "forums", "tutor_list")) {
            runCatching { ApiClient.call { tutorias() } }.onSuccess { tutoriasCargadas = it }
        }
    }

    var menuOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = menuOpen) { menuOpen = false }
    val T = LocalAppColors.current
    val onShowAlert = { showStatusAlert = true }
    val onToggleMenu = { menuOpen = !menuOpen }
    // Área elegida en "Explora por área" (Inicio) que Postular aplica como filtro al abrirse.
    var areaFiltro by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = Modifier.background(T.bgBase).safeDrawingPadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = T.bgBase,
        bottomBar = {
            if (currentBaseRoute in screensWithBottomNav) {
                BottomBar(
                    currentRoute = currentBaseRoute,
                    isTutor = isTutorMode,
                    isOrg = isOrgMode,
                    isAdmin = usuario?.rol == "admin",
                    pendientes = pendientes.values.sumOf { it.total },
                    onNavigate = { route ->
                        menuOpen = false
                        navController.goTo(route)
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = T.bgBase,
            ) {
                val abrirPerfil: (() -> Unit)? = if (currentBaseRoute == "profile") null else ({
                    menuOpen = false
                    navController.navigate("profile") { launchSingleTop = true }
                })
                CompositionLocalProvider(LocalAbrirPerfil provides abrirPerfil) {
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            onOpenDetail = { id ->
                                menuOpen = false
                                navController.navigate("application_detail/$id")
                            },
                            onShowAlert = onShowAlert,
                            onToggleMenu = onToggleMenu,
                            userName = userProfile.name,
                            onVerTodasOportunidades = {
                                menuOpen = false
                                navController.goTo("applications")
                            },
                            onOpenNewsDetail = { id ->
                                menuOpen = false
                                navController.navigate("news_detail/$id")
                            },
                            onVerTodasNoticias = {
                                menuOpen = false
                                navController.goTo("news")
                            },
                            onBuscarArea = { area ->
                                menuOpen = false
                                areaFiltro = area
                                navController.goTo("applications")
                            },
                        )
                    }
                    composable("applications") {
                        ApplicationsScreen(
                            areaInicial = areaFiltro,
                            onAreaAplicada = { areaFiltro = null },
                            onOpenDetail = { id ->
                                menuOpen = false
                                navController.navigate("application_detail/$id")
                            },
                            onShowAlert = onShowAlert,
                            onToggleMenu = onToggleMenu,
                        )
                    }
                    composable(
                        "application_detail/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.IntType }),
                    ) { entry ->
                        val id = entry.arguments?.getInt("id") ?: 0
                        ApplicationDetailScreen(
                            oportunidadId = id,
                            onBack = { navController.popBackStack() },
                            onOpenOrg = { orgId -> navController.navigate("org_profile/$orgId") },
                        )
                    }
                    composable(
                        "org_profile/{orgId}",
                        arguments = listOf(navArgument("orgId") { type = NavType.IntType }),
                    ) { entry ->
                        val orgId = entry.arguments?.getInt("orgId") ?: 0
                        OrgProfileScreen(
                            organizacionId = orgId,
                            onBack = { navController.popBackStack() },
                            onOpenOportunidad = { opId -> navController.navigate("application_detail/$opId") },
                        )
                    }
                    composable("mis_voluntariados") {
                        MisVoluntariadosScreen(
                            onShowAlert = onShowAlert, onToggleMenu = onToggleMenu,
                            onExplorar = { navController.goTo("applications") },
                            onAbrir = { p -> navController.navigate("voluntariado_panel/${p.id}") },
                            noLeidos = { opId -> pendientes[opId]?.total ?: 0 },
                        )
                    }
                    composable(
                        "voluntariado_panel/{postulacionId}",
                        arguments = listOf(navArgument("postulacionId") { type = NavType.IntType }),
                    ) { entry ->
                        val postulacionId = entry.arguments?.getInt("postulacionId") ?: 0
                        val p = postulaciones.find { it.id == postulacionId }
                        if (p == null) {
                            Cargando(modifier = Modifier.fillMaxSize())
                        } else {
                            VoluntariadoPanelScreen(
                                p = p,
                                noLeidos = pendientes[p.oportunidad_id]?.foro ?: 0,
                                documentosNuevos = pendientes[p.oportunidad_id]?.academia ?: 0,
                                onForo = { navController.navigate("forum/${p.oportunidad_id}") },
                                onMaterial = { navController.navigate("academy/${p.oportunidad_id}") },
                                onDetalle = { navController.navigate("application_detail/${p.oportunidad_id}") },
                                onConfirmar = { confirma ->
                                    scope.launch {
                                        runCatching { ApiClient.call { confirmar(p.id, ConfirmacionBody(if (confirma) "Confirmado" else "No confirmado")) } }
                                            .onSuccess {
                                                Toast.makeText(context, if (confirma) "Participación confirmada" else "Participación declinada", Toast.LENGTH_SHORT).show()
                                                runCatching { ApiClient.call { misPostulaciones() } }.onSuccess { postulaciones = it }
                                            }
                                            .onFailure(::avisar)
                                    }
                                },
                                onRetirar = {
                                    scope.launch {
                                        runCatching { ApiClient.call { declinar(p.id) } }
                                            .onSuccess {
                                                Toast.makeText(context, "Postulación retirada", Toast.LENGTH_SHORT).show()
                                                runCatching { ApiClient.call { misPostulaciones() } }.onSuccess { postulaciones = it }
                                                navController.popBackStack()
                                            }
                                            .onFailure(::avisar)
                                    }
                                },
                                onDescargarCertificado = {
                                    descargarArchivo(context, ApiClient.certificadoPostulacion(p.id), "certificado_${p.oportunidad_titulo.take(40)}.pdf")
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                    composable("profile") {
                        ProfileScreen(
                            onShowAlert = onShowAlert,
                            onOpenSettings = {
                                menuOpen = false
                                navController.navigate("settings")
                            },
                            onToggleMenu = onToggleMenu,
                            onVoluntariados = if (isOrgMode) null else ({ navController.goTo("mis_voluntariados") }),
                            onEditProfile = {
                                menuOpen = false
                                navController.navigate("edit_profile")
                            },
                            profile = userProfile,
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            isDarkTheme = isDarkTheme,
                            onDarkThemeChange = onDarkThemeChange,
                            onBack = { navController.popBackStack() },
                            onNavigate = { route -> navController.navigate(route) },
                            certificadosCount = postulaciones.count { it.tiene_certificado } + (usuario?.certificados_personales?.size ?: 0),
                            notificacionesSubtitle = if (!notifPrefs.activas) "Desactivadas"
                                else "Activadas · ${notifPrefs.tiposActivos()} ${if (notifPrefs.tiposActivos() == 1) "tipo" else "tipos"}",
                            onLogout = SessionManager::cerrarSesion,
                        )
                    }
                    composable("notification_settings") {
                        NotificationSettingsScreen(
                            onBack = { navController.popBackStack() },
                            onVerNotificaciones = { navController.navigate("notifications") },
                        )
                    }
                    composable("certificates") {
                        // Refresca por si la organización emitió un certificado con la app abierta.
                        LaunchedEffect(Unit) {
                            runCatching { ApiClient.call { misPostulaciones() } }.onSuccess { postulaciones = it }
                            SessionManager.refrescar()
                        }
                        CertificadosScreen(
                            usuario = usuario,
                            postulaciones = postulaciones,
                            onBack = { navController.popBackStack() },
                            onUsuarioActualizado = { SessionManager.actualizarUsuario(it) },
                        )
                    }
                    composable("notifications") {
                        LaunchedEffect(Unit) {
                            runCatching { ApiClient.call { notificaciones() } }.onSuccess { notificaciones = it.items }
                            runCatching { ApiClient.call { misPostulaciones() } }.onSuccess { postulaciones = it }
                        }
                        // Al salir, todo lo visto queda leído también en la web.
                        DisposableEffect(Unit) { onDispose { marcarLeidas() } }
                        NotificationsScreen(
                            recientes = visibles,
                            postulaciones = postulaciones,
                            onBack = { navController.popBackStack() },
                            onOpen = { abrirNotificacion(it) },
                            pendientesCalificar = if (puedeCalificar && notifPrefs.permiteCalificar()) postulaciones.filter { it.pendienteCalificarOrg() } else emptyList(),
                            onCalificar = { navController.goTo("profile") },
                            mostrarEstado = notifPrefs.permiteResumen(),
                            desactivadas = !notifPrefs.activas,
                        )
                    }
                    composable(
                        "org_attendance/{programId}",
                        arguments = listOf(navArgument("programId") { type = NavType.IntType }),
                    ) { entry ->
                        val programId = entry.arguments?.getInt("programId") ?: 0
                        val op = orgOportunidades.find { it.id == programId }
                        AttendanceRoute(
                            programTitle = op?.titulo ?: "Voluntariado",
                            programId = programId,
                            fechaInicio = op?.fecha_inicio_voluntariado,
                            fechaFin = op?.fecha_fin_voluntariado,
                            readOnly = !puedePasarLista(programId),
                            excludeUserIds = orgOportunidades.find { it.id == programId }?.encargados_ids.orEmpty().toSet() + listOfNotNull(usuario?.id),
                            onSaved = { attendanceVersion++ },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        "assign_tutor/{programId}",
                        arguments = listOf(navArgument("programId") { type = NavType.IntType }),
                    ) { entry ->
                        val programId = entry.arguments?.getInt("programId") ?: 0
                        val program = orgOportunidades.find { it.id == programId }
                        val integrantesIds = org.integrantes.map { it.id }.toSet()
                        AssignTutorScreen(
                            programTitle = program?.titulo ?: "Voluntariado",
                            loadAssigned = { ApiClient.call { encargados(programId) } },
                            findAccount = { email -> ApiClient.call { buscarUsuario(email) } },
                            isMember = { cuenta -> cuenta.id in integrantesIds },
                            onSave = { ids ->
                                val guardados = ApiClient.call { guardarEncargados(programId, EncargadosBody(ids)) }
                                org.actualizarEncargados(programId, guardados)
                                orgVersion++
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("tutor_list") {
                        TutorListScreen(
                            tutorias = tutorPrograms,
                            onOpen = { id ->
                                session.setTutorProgramId(id)
                                navController.navigate("tutor_home/$id")
                            },
                            onOpenSettings = { navController.navigate("settings") },
                        )
                    }
                    composable(
                        "tutor_home/{programId}",
                        arguments = listOf(navArgument("programId") { type = NavType.IntType }),
                    ) { entry ->
                        val programId = entry.arguments?.getInt("programId") ?: 0
                        val program = tutorPrograms.find { it.id == programId } ?: run {
                            Text("Ya no eres tutor de este voluntariado.", modifier = Modifier.padding(24.dp))
                            return@composable
                        }
                        val roster = rememberCarga(program.id, attendanceVersion, usuario?.id) {
                            val excluidos = program.encargados_ids.toSet() + listOfNotNull(usuario?.id)
                            ApiClient.call { postulantes(program.id) }.filter { it.participa && it.usuario_id !in excluidos }
                        }
                        val inscritos = roster.datos.orEmpty()
                        // asistencia_actividad ahora significa 100 % de asistencia: "Presentes hoy"
                        // se cuenta desde la lista del día (zona horaria de Chile).
                        val presentesHoy = rememberCarga(program.id, attendanceVersion, inscritos) {
                            val ids = inscritos.map { it.id }.toSet()
                            ApiClient.call { asistencias(program.id, hoyEnChile()) }
                                .count { it.presente && it.postulacion_id in ids }
                        }
                        TutorDashboardScreen(
                            program = program.comoPrograma(),
                            enrolledCount = inscritos.size,
                            presentToday = presentesHoy.datos ?: 0,
                            onAttendance = { navController.navigate("attendance/${program.id}") },
                            onOpenForum = { navController.navigate("forum/${program.id}") },
                            onMaterial = { navController.navigate("academy/${program.id}") },
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate("settings") },
                        )
                    }
                    composable(
                        "attendance/{programId}",
                        arguments = listOf(navArgument("programId") { type = NavType.IntType }),
                    ) { entry ->
                        val programId = entry.arguments?.getInt("programId") ?: 0
                        val op = tutorPrograms.find { it.id == programId }
                        AttendanceRoute(
                            programTitle = op?.titulo ?: "Voluntariado",
                            programId = programId,
                            fechaInicio = op?.fecha_inicio_voluntariado,
                            fechaFin = op?.fecha_fin_voluntariado,
                            excludeUserIds = tutorPrograms.find { it.id == programId }?.encargados_ids.orEmpty().toSet() + listOfNotNull(usuario?.id),
                            onSaved = { attendanceVersion++ },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("edit_profile") {
                        EditProfileScreen(
                            profile = userProfile,
                            emailActual = usuario?.email.orEmpty(),
                            onSave = { updated, passwordActual ->
                                val antes = userProfile
                                val cuenta = usuario ?: return@EditProfileScreen
                                // Si falla, la excepción sube a la pantalla, que muestra el mensaje.
                                val u = guardarPerfil(context, cuenta, antes, updated, passwordActual)
                                SessionManager.actualizarUsuario(u)
                                if (SessionManager.user.value?.id != cuenta.id || u.id != cuenta.id) return@EditProfileScreen
                                userProfile = updated.completarCon(u)
                                profilePrefs.save(u.id, userProfile)
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        "forum/{programId}",
                        arguments = listOf(navArgument("programId") { type = NavType.IntType }),
                    ) { entry ->
                        val programId = entry.arguments?.getInt("programId") ?: 0
                        ForoRoute(
                            programId = programId,
                            programTitle = tituloForo(programId, postulaciones, tutorPrograms, foros),
                            canal = "anuncios",
                            // Misma regla que el backend (_es_staff): admin INJUV, dueño/co-admin
                            // de la ONG (via tutorPrograms) o tutor asignado; es_tutor de /foros
                            // cubre el caso de tutorías aún no cargadas.
                            canWrite = usuario?.rol == "admin" || puedePasarLista(programId) ||
                                foros.find { it.oportunidad_id == programId }?.es_tutor == true,
                            onLeido = {
                                lecturaForo++
                                foros = foros.map { if (it.oportunidad_id == programId) it.copy(no_leidos = 0) else it }
                                notificaciones = notificaciones.map {
                                    if (it.tipo == "anuncio_foro" && it.oportunidadId == programId) it.copy(leida = true) else it
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("forums") {
                        LaunchedEffect(Unit) {
                            runCatching { ApiClient.call { foros() } }.onSuccess { foros = it }
                        }
                        // El backend ya devuelve solo los foros a los que el usuario tiene acceso
                        // (los que tutorea/administran o en los que fue seleccionado): se muestran todos.
                        ForumsScreen(
                            forums = foros.map { f ->
                                ForumChannel(
                                    id = f.oportunidad_id,
                                    title = f.titulo,
                                    org = f.organizacion_nombre,
                                    lastMessage = f.ultimo_mensaje,
                                    unread = f.no_leidos,
                                )
                            },
                            emptyText = if (isTutorMode && foros.none { it.es_tutor }) {
                                "No tienes tutorías asignadas como encargado. Cuando una organización te designe, el foro de esa tutoría aparecerá aquí."
                            } else {
                                "No tienes voluntariados en curso con foro activo."
                            },
                            onOpenForum = { id ->
                                menuOpen = false
                                navController.navigate("forum/$id")
                            },
                            onShowAlert = onShowAlert,
                            onToggleMenu = onToggleMenu,
                        )
                    }
                    composable("news") {
                        NewsScreen(
                            onShowAlert = onShowAlert,
                            onToggleMenu = onToggleMenu,
                            onOpenDetail = { id ->
                                menuOpen = false
                                navController.navigate("news_detail/$id")
                            },
                        )
                    }
                    composable(
                        "news_detail/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.IntType }),
                    ) { entry ->
                        val id = entry.arguments?.getInt("id") ?: 0
                        NewsDetailScreen(
                            newsId = id,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("academy") {
                        AcademyScreen(onShowAlert = onShowAlert, onToggleMenu = onToggleMenu, onDocumentosMostrados = ::registrarDocumentos)
                    }
                    composable("academy/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
                        AcademyScreen(onShowAlert, onToggleMenu, entry.arguments!!.getInt("id"), onBack = { navController.popBackStack() }, onDocumentosMostrados = ::registrarDocumentos)
                    }
                    composable("library") {
                        LibraryScreen(onShowAlert = onShowAlert, onToggleMenu = onToggleMenu)
                    }
                }
                }
            }

            AnimatedVisibility(
                visible = menuOpen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.38f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ) { menuOpen = false },
                )
            }

            AnimatedVisibility(
                visible = menuOpen,
                enter = fadeIn() + slideInVertically { -it / 3 },
                exit = fadeOut() + slideOutVertically { -it / 3 },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 58.dp),
            ) {
                ResourcesMenuCard(
                    selectedRoute = currentBaseRoute,
                    onSelect = { route ->
                        menuOpen = false
                        navController.goTo(route)
                    },
                )
            }
        }
    }

    if (showStatusAlert) {
        StatusAlertSheet(
            nuevas = noLeidas,
            postulaciones = postulaciones,
            onOpen = {
                showStatusAlert = false
                abrirNotificacion(it)
            },
            mostrarResumen = notifPrefs.permiteResumen(),
            porCalificar = if (puedeCalificar && notifPrefs.permiteCalificar()) calificarPendientes else emptyList(),
            onCalificar = {
                calificarPendientes.forEach { SessionManager.guardarCalificarVisto(it.id) }
                calificarPendientes = emptyList()
                showStatusAlert = false
                navController.goTo("profile")
            },
            onClose = {
                showStatusAlert = false
                // Al ver el aviso, las notificaciones quedan leídas (también en la web).
                marcarLeidas()
                calificarPendientes.forEach { SessionManager.guardarCalificarVisto(it.id) }
                calificarPendientes = emptyList()
            },
        )
    }
}

@Composable
private fun BottomBar(
    currentRoute: String,
    isTutor: Boolean,
    isOrg: Boolean,
    isAdmin: Boolean = false,
    pendientes: Int,
    onNavigate: (String) -> Unit,
) {
    val T = LocalAppColors.current
    // Cápsula flotante: separada de los bordes, con sombra suave y el destino activo en una píldora roja.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, bottom = 10.dp, top = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(18.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x330A1220), spotColor = Color(0x590A1220))
                .clip(RoundedCornerShape(26.dp))
                .background(T.navBg)
                .border(1.dp, T.navBorder, RoundedCornerShape(26.dp))
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavItem.values()
                .filter { it != BottomNavItem.Tutor || isTutor }
                .filter { it != BottomNavItem.Voluntariados || !isOrg }
                .filter { it != BottomNavItem.Applications || (!isOrg && !isAdmin) }
                .forEach { item ->
                    val isActive = item.route == currentRoute || (item == BottomNavItem.Tutor && currentRoute == "tutor_home")
                    val tint = if (isActive) T.coral else T.navInactive
                    Column(
                        modifier = Modifier
                            .weight(if (item == BottomNavItem.Voluntariados) 1.2f else 0.95f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .selectable(selected = isActive, role = Role.Tab, onClick = { onNavigate(item.route) }),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 54.dp, height = 30.dp)
                                .background(if (isActive) T.coral.copy(alpha = 0.14f) else Color.Transparent, RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (item == BottomNavItem.Voluntariados && pendientes > 0) {
                                BadgedBox(badge = { Badge { Text(if (pendientes > 99) "99+" else "$pendientes") } }) {
                                    BottomNavIcon(item = item, active = isActive, tint = tint)
                                }
                            } else BottomNavIcon(item = item, active = isActive, tint = tint)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            fontFamily = InstrumentSans,
                            fontSize = 11.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            lineHeight = 12.sp,
                        )
                    }
                }
        }
    }
}

/** Fecha de hoy (yyyy-MM-dd) en Chile, la misma referencia que usa el backend para pasar lista. */
private fun hoyEnChile(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("America/Santiago")
    }.format(java.util.Date())

/** Los datos editables del servidor prevalecen, incluso cuando se borran en la web. */
private fun UserProfile.completarCon(u: Usuario): UserProfile = copy(
    name = u.nombreCompleto,
    email = u.email,
    phone = u.telefono,
    region = u.region,
    city = u.ciudad,
    commune = u.comuna,
    about = u.acerca_de,
    photoUri = if (u.tiene_foto) ApiClient.fotoUsuario(u.id, u.foto_version) else null,
    age = u.fecha_nacimiento?.let { fecha ->
        runCatching {
            val formato = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            formato.timeZone = java.util.TimeZone.getTimeZone("UTC")
            formato.isLenient = false
            formato.parse(fecha)?.let { computeAgeYears(it.time).toString() }
        }.getOrNull()
    } ?: age,
)

/** Adapta un voluntariado de la API al modelo que usa el panel de tutor. */
private fun Oportunidad.comoPrograma() = Opportunity(
    id = id,
    title = titulo,
    org = organizacion_nombre,
    location = ubicacion,
    dateRange = listOfNotNull(fecha_inicio_voluntariado, fecha_fin_voluntariado).joinToString(" – "),
    hours = horas_voluntariado ?: 0,
    spots = cupo_maximo ?: 0,
    deadline = fecha_limite_postulacion.orEmpty(),
    tags = listOf(tipo_de_voluntariado).filter { it.isNotBlank() },
    description = descripcion,
    imageUrl = if (tiene_imagen) ApiClient.imagenOportunidad(id) else "",
)

// No convertir la cancelación de STARTED en un fallo de red ni iniciar la siguiente petición.
private suspend fun <T> sondear(carga: suspend () -> T): Result<T> = try {
    Result.success(carga())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}

private fun tituloForo(
    programId: Int,
    postulaciones: List<PostulacionUsuario>,
    tutorPrograms: List<Oportunidad>,
    foros: List<ForoCanal>,
): String = postulaciones.find { it.oportunidad_id == programId }?.oportunidad_titulo
    ?: tutorPrograms.find { it.id == programId }?.titulo
    ?: foros.find { it.oportunidad_id == programId }?.titulo
    ?: "Voluntariado"

/**
 * Foro de un voluntariado guardado en la plataforma: "anuncios" (publica el tutor) o "chat"
 * (tutores y voluntarios seleccionados). Se refresca cada 10 s mientras está abierto.
 */
@Composable
private fun ForoRoute(
    programId: Int,
    programTitle: String,
    canal: String,
    canWrite: Boolean,
    onLeido: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mensajes by remember(programId, canal) { mutableStateOf<List<ForoMensaje>>(emptyList()) }
    var cargando by remember(programId, canal) { mutableStateOf(true) }
    var errorCarga by remember(programId, canal) { mutableStateOf<String?>(null) }
    var reintento by remember(programId, canal) { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(programId, canal, reintento, lifecycle) {
        var primera = true
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                sondear { ApiClient.call { foroMensajes(programId, canal) } }
                    .onSuccess {
                        mensajes = it
                        onLeido()
                        errorCarga = null
                    }
                    .onFailure {
                        // Con mensajes previos se conservan visibles; el error solo bloquea la lista vacía.
                        errorCarga = it.message ?: "No se pudieron cargar los mensajes."
                    }
                if (primera) {
                    cargando = false
                    primera = false
                }
                delay(10_000)
            }
        }
    }
    val esChat = canal == "chat"
    ForumScreen(
        programTitle = programTitle,
        messages = mensajes.map { it.aForumMessage() },
        canWrite = canWrite,
        headerTitle = if (esChat) "Chat del voluntariado" else "Foro de anuncios",
        badge = if (esChat) null else "TUTOR",
        placeholder = if (esChat) "Escribe un mensaje..." else "Escribe un anuncio...",
        onSend = { text ->
            scope.launch {
                runCatching { ApiClient.call { publicarEnForo(programId, ForoMensajeBody(canal, text)) } }
                    .onSuccess { nuevo ->
                        if (mensajes.none { it.id == nuevo.id }) mensajes = mensajes + nuevo
                    }
                    .onFailure {
                        Toast.makeText(context, it.message ?: "No se pudo enviar el mensaje.", Toast.LENGTH_LONG).show()
                    }
            }
        },
        canPin = canWrite,
        onToggleFijar = { m ->
            scope.launch {
                runCatching { ApiClient.call { fijarMensaje(programId, m.id, FijarBody(!m.fijado)) } }
                    .onSuccess { actualizado ->
                        mensajes = mensajes.map { msg ->
                            when {
                                msg.id == actualizado.id -> actualizado
                                actualizado.fijado -> msg.copy(fijado = false)
                                else -> msg
                            }
                        }
                    }
                    .onFailure {
                        Toast.makeText(context, it.message ?: "No se pudo fijar el mensaje.", Toast.LENGTH_LONG).show()
                    }
            }
        },
        onBack = onBack,
        isLoading = cargando,
        loadError = errorCarga,
        onRetry = { reintento++ },
        emptyTitle = if (esChat) "Aún no hay mensajes" else "Aún no hay anuncios",
        emptyDescription = if (esChat) {
            "Cuando los participantes escriban, la conversación aparecerá aquí."
        } else {
            "Cuando el tutor publique novedades de este voluntariado, aparecerán aquí."
        },
    )
}
