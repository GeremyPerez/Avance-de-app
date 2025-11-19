@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.example.focusaula

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.focusaula.notifications.NotificationUtils
import com.example.focusaula.notifications.NotificationsViewModel
import com.example.focusaula.notifications.NotificationsViewModelFactory
import com.example.focusaula.sync.EmergencyStatus
import com.example.focusaula.sync.EmergencySyncViewModel
import com.example.focusaula.sync.EmergencySyncViewModelFactory
import com.example.focusaula.ui.theme.FocusAulaTheme
import com.example.focusaula.ui.theme.LocalThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.min
import androidx.compose.ui.text.input.KeyboardType

private val COLOR_CHOICES = listOf(
    "#F28B82", "#FBBC05", "#FFF475",
    "#CCFF90", "#A7FFEB", "#CBF0F8",
    "#AECBFA", "#D7AEFB", "#FDCFE8",
    "#FFD7D0", "#FFAB91", "#80DEEA"
)

private val RAINBOW_SWEEP = listOf(
    Color(0xFFFF5252),
    Color(0xFFFFC107),
    Color(0xFFCDFF00),
    Color(0xFF00E5FF),
    Color(0xFF6200EA),
    Color(0xFFFF80AB),
    Color(0xFFFF5252)
)

private fun defaultTaskColor(themeMode: ThemeMode): String = when (themeMode) {
    ThemeMode.DARK -> "#B0BEC5"
    ThemeMode.PASTEL -> "#F8BBD0"
    ThemeMode.LIGHT -> "#BBDEFB"
}

private fun defaultCourseColor(themeMode: ThemeMode): String = when (themeMode) {
    ThemeMode.DARK -> "#B0BEC5"
    ThemeMode.PASTEL -> "#F8BBD0"
    ThemeMode.LIGHT -> "#BBDEFB"
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationUtils.createNotificationChannel(this)
        setContent {
            val context = LocalContext.current
            val themeVm: ThemeViewModel = viewModel(factory = ThemeViewModelFactory(context))
            val themeMode by themeVm.themeMode.collectAsState()
            FocusAulaTheme(themeMode = themeMode) {
                RootApp(themeVm, themeMode)
            }
        }
    }
}
/* ------------------------------ ROOT + DRAWER ------------------------------- */

@Composable
fun RootApp(themeVm: ThemeViewModel, themeMode: ThemeMode) {
    // Repo + ViewModel de tareas (Room)
    val context = LocalContext.current
    val taskRepository = remember { provideTaskRepository(context) }
    val studyFactory = remember { StudyViewModelFactory(taskRepository) }
    val studyVm: StudyViewModel = viewModel(factory = studyFactory)

    val notificationsFactory = remember {
        NotificationsViewModelFactory(context, taskRepository)
    }
    val notificationsVm: NotificationsViewModel = viewModel(factory = notificationsFactory)

    val emergencyFactory = remember {
        EmergencySyncViewModelFactory(context, taskRepository)
    }
    val emergencyVm: EmergencySyncViewModel = viewModel(factory = emergencyFactory)
    val emergencyStatus by emergencyVm.status.collectAsState()

    LaunchedEffect(emergencyStatus.isOffline) {
        studyVm.updateOfflineMode(emergencyStatus.isOffline)
    }

    // ViewModel del horario
    val scheduleFactory = remember { ScheduleViewModelFactory(context) }
    val scheduleVm: ScheduleViewModel = viewModel(factory = scheduleFactory)

    // Pantalla actual (Agenda / Horario)
    var screen by remember { mutableStateOf(AppScreen.HORARIO) }

    // Drawer (menú lateral)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val themeIcon = when (themeMode) {
        ThemeMode.LIGHT -> Icons.Filled.LightMode
        ThemeMode.DARK -> Icons.Filled.DarkMode
        ThemeMode.PASTEL -> Icons.Filled.Favorite
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                Text(
                    "FocusAula",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                // Toggle de tema claro/oscuro
                NavigationDrawerItem(
                    label = { Text("Tema: ${themeMode.label}") },
                    selected = false,
                    onClick = {
                        themeVm.cycleTheme()
                        scope.launch { drawerState.close() }
                    },
                    icon = {
                        Icon(themeIcon, contentDescription = null)
                    }
                )
                NavigationDrawerItem(
                    label = {
                        Column {
                            Text(
                                if (emergencyStatus.isOffline) "Modo offline de emergencia activo"
                                else "Conexión establecida"
                            )
                            if (emergencyStatus.pendingSync > 0) {
                                Text(
                                    "${emergencyStatus.pendingSync} cambios pendientes",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    },
                    selected = false,
                    onClick = {
                        if (!emergencyStatus.isOffline && emergencyStatus.pendingSync > 0) {
                            emergencyVm.syncPending()
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (emergencyStatus.isOffline) Icons.Filled.CloudOff else Icons.Filled.CloudDone,
                            contentDescription = null
                        )
                    }
                )

                NavigationDrawerItem(
                    label = { Text("Horario") },
                    selected = screen == AppScreen.HORARIO,
                    onClick = {
                        screen = AppScreen.HORARIO
                        scope.launch { drawerState.close() }
                    },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = null) }
                )
                NavigationDrawerItem(
                    label = { Text("Agenda") },
                    selected = screen == AppScreen.AGENDA,
                    onClick = {
                        screen = AppScreen.AGENDA
                        scope.launch { drawerState.close() }
                    },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) }
                )
                NavigationDrawerItem(
                    label = { Text("Notificaciones") },
                    selected = screen == AppScreen.NOTIFICACIONES,
                    onClick = {
                        screen = AppScreen.NOTIFICACIONES
                        scope.launch { drawerState.close() }
                    },
                    icon = { Icon(Icons.Default.Notifications, contentDescription = null) }
                )
                NavigationDrawerItem(
                    label = { Text("Pomodoro") },
                    selected = screen == AppScreen.POMODORO,
                    onClick = {
                        screen = AppScreen.POMODORO
                        scope.launch { drawerState.close() }
                    },
                    icon = { Icon(Icons.Default.Timer, contentDescription = null) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                EmergencyBanner(
                    status = emergencyStatus,
                    onSync = { emergencyVm.syncPending() }
                )
                Box(Modifier.weight(1f, fill = true)) {
                    when (screen) {
                        AppScreen.AGENDA -> AgendaScreen(studyVm, drawerState, themeMode)
                        AppScreen.HORARIO -> ScheduleScreen(scheduleVm, drawerState, themeMode)
                        AppScreen.NOTIFICACIONES -> NotificationsScreen(drawerState, notificationsVm)
                        AppScreen.POMODORO -> PomodoroScreen(drawerState)
                    }
                }
            }
            OfflineEmergencyPopup(
                isOffline = emergencyStatus.isOffline,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 32.dp)
            )
        }
    }
}

/* ------------------------------- filtro ------------------------------------ */

// --- Orden de la lista (top-level) ---
enum class SortBy { FECHA, PRIORIDAD, ESTADO }
enum class SortDir { ASC, DESC }

private fun priorityRank(p: Priority): Int = when (p) {
    Priority.BAJA -> 0
    Priority.MEDIA -> 1
    Priority.ALTA -> 2
}


/* ------------------------------- AGENDA ------------------------------------ */

@Composable
fun AgendaScreen(vm: StudyViewModel, drawerState: DrawerState, themeMode: ThemeMode) {
    val tasks by vm.tasks.collectAsState()
    val scope = rememberCoroutineScope()
    var sortMenu by remember { mutableStateOf(false) }   // menú de orden

    // ⬇️ AQUÍ se calcula la lista ordenada
    val tasksSorted by remember(tasks, vm.sortBy, vm.sortDir) {
        derivedStateOf {
            val comparator = when (vm.sortBy) {
                SortBy.FECHA -> compareBy<StudyTask> { it.dueAtMillis }
                SortBy.PRIORIDAD -> compareBy<StudyTask> { priorityRank(it.priority) }
                SortBy.ESTADO -> compareBy<StudyTask> { it.done } // pendientes (false) antes que hechas (true)
            }.thenBy { it.id } // estable

            val ordered = tasks.sortedWith(comparator)
            if (vm.sortDir == SortDir.DESC) ordered.asReversed() else ordered
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Agenda de estudio") },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menú")
                    }
                },
                actions = {
                    IconButton(onClick = { sortMenu = true }) {
                        Icon(Icons.Default.Sort, contentDescription = "Ordenar")
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Fecha") },
                            onClick = { vm.setSort(SortBy.FECHA); sortMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Prioridad") },
                            onClick = { vm.setSort(SortBy.PRIORIDAD); sortMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Estado (pendientes primero)") },
                            onClick = { vm.setSort(SortBy.ESTADO); sortMenu = false }
                        )
                        Divider()
                        DropdownMenuItem(
                            text = {
                                Text(if (vm.sortDir == SortDir.ASC)
                                    "Dirección: Ascendente" else "Dirección: Descendente")
                            },
                            onClick = { vm.toggleSortDir(); sortMenu = false }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { vm.showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar")
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (tasksSorted.isEmpty()) {
                EmptyState(onAdd = { vm.showAddDialog = true })
            } else {
                // ⬇️ Usa la lista ORDENADA
                TaskList(
                    tasks = tasksSorted,
                    onToggleDone = { vm.toggleDone(it) },
                    onDelete = { vm.delete(it.id) },
                    onEdit = { vm.update(it) }
                )
            }
        }

        if (vm.showAddDialog) {
            AddTaskDialog(
                onDismiss = { vm.showAddDialog = false },
                initialColor = defaultTaskColor(themeMode),
                onConfirm = { subject, description, dateMillis, priority, colorHex ->
                    vm.add(subject, description, dateMillis, priority, colorHex)
                    vm.showAddDialog = false
                }
            )
        }
    }
}



@Composable
fun EmptyState(onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(12.dp))
        Text("Sin tareas aún", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Agrega tu primera materia con fecha y prioridad.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAdd) { Text("Agregar tarea") }
    }
}

@Composable
fun TaskList(
    tasks: List<StudyTask>,
    onToggleDone: (StudyTask) -> Unit,
    onDelete: (StudyTask) -> Unit,
    onEdit: (StudyTask) -> Unit
) {
    val listState = rememberLazyListState()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp)
        ) {
            items(tasks, key = { it.id }) { t ->
                TaskCard(
                    task = t,
                    onToggle = { onToggleDone(t) },
                    onDelete = { onDelete(t) },
                    onEdit = { updated -> onEdit(updated) }
                )
            }
        }
        LazyListScrollbar(
            state = listState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 4.dp)
        )
    }
}

@Composable
fun TaskCard(task: StudyTask, onToggle: () -> Unit, onDelete: () -> Unit, onEdit: (StudyTask) -> Unit) {
    val dateText = remember(task.dueAtMillis) { formatDateTime(task.dueAtMillis) }
    val themeMode = LocalThemeMode.current
    val isPastel = themeMode == ThemeMode.PASTEL
    val accentColor = remember(task.colorHex) { hexToColor(task.colorHex) }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val prColor = when (task.priority) {
        Priority.ALTA -> MaterialTheme.colorScheme.error
        Priority.MEDIA -> if (isPastel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
        Priority.BAJA -> if (isPastel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.secondary
    }
    val emphasizeChip = isPastel && task.priority != Priority.ALTA
    val checkBorderColor = when (themeMode) {
        ThemeMode.LIGHT -> Color(0xFF000000)
        ThemeMode.DARK -> Color(0xFFB0B0B0)
        ThemeMode.PASTEL -> Color(0xFFE36B9C)
    }
    val showFullDescriptionButton = remember(task.description) {
        task.description.length > 140 || task.description.count { it == '\n' } >= 3
    }
    val cardColor = blendColors(MaterialTheme.colorScheme.surface, accentColor, 0.18f)

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(BorderStroke(2.dp, checkBorderColor), CircleShape)
                    .clip(CircleShape)
                    .background(
                        if (task.done) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable {
                        performTaskToggleHaptic(haptic, context)
                        onToggle()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (task.done) {
                    Icon(
                        imageVector = Icons.Default.Done,
                        contentDescription = "Hecho",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            var confirmDelete by remember { mutableStateOf(false) }
            var showEdit by remember { mutableStateOf(false) }
            var showDetail by remember { mutableStateOf(false) }

            Column(Modifier.weight(1f)) {
                Text(
                    text = task.subject,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.needsSync) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Pendiente de sincronización",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Pendiente de sincronizar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                if (task.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showFullDescriptionButton) {
                        TextButton(
                            onClick = { showDetail = true },
                            contentPadding = PaddingValues(horizontal = 0.dp)
                        ) {
                            Text("Ver más")
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PriorityChip(task.priority, prColor, emphasize = emphasizeChip)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Vence: $dateText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            // Editar a la izquierda
            IconButton(onClick = { showEdit = true }) {
                Icon(Icons.Default.Edit, contentDescription = "Editar")
            }
            // Borrar a la derecha
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar")
            }
            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Eliminar tarea") },
                    text = { Text("¿Seguro que quieres eliminar esta tarea?") },
                    confirmButton = {
                        TextButton(onClick = { confirmDelete = false; onDelete() }) {
                            Text("Eliminar")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
                    }
                )
            }
            if (showEdit) {
                EditTaskDialog(
                    task = task,
                    onDismiss = { showEdit = false },
                    onConfirm = { subject, description, dateMillis, priority, colorHex ->
                        onEdit(
                            task.copy(
                                subject = subject,
                                description = description,
                                dueAtMillis = dateMillis,
                                priority = priority,
                                colorHex = colorHex
                            )
                        )
                        showEdit = false
                    }
                )
            }
            if (showDetail) {
                TaskDetailDialog(task = task, onDismiss = { showDetail = false })
            }
        }
    }
}

@Composable
fun PriorityChip(
    priority: Priority,
    color: Color,
    emphasize: Boolean = false
) {
    val background = if (emphasize) color else color.copy(alpha = 0.20f)
    val baseContent = contentColorFor(background)
    val textColor = if (emphasize) {
        if (baseContent != Color.Unspecified) baseContent else MaterialTheme.colorScheme.onSurface
    } else color
    val border = if (emphasize) BorderStroke(1.dp, textColor.copy(alpha = 0.4f)) else null
    Surface(
        shape = RoundedCornerShape(50),
        tonalElevation = if (emphasize) 6.dp else 2.dp,
        color = background,
        border = border
    ) {
        Text(
            text = when (priority) { Priority.ALTA -> "Alta"; Priority.MEDIA -> "Media"; Priority.BAJA -> "Baja" },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = textColor
        )
    }
}

@Composable
fun LazyListScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    thumbColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
) {
    val density = LocalDensity.current
    val minThumbPx = with(density) { 32.dp.toPx() }
    val showBar by remember {
        derivedStateOf {
            val info = state.layoutInfo
            info.visibleItemsInfo.isNotEmpty() && info.totalItemsCount > info.visibleItemsInfo.size
        }
    }
    if (!showBar) return

    Canvas(
        modifier = modifier
            .width(6.dp)
            .fillMaxHeight()
            .padding(vertical = 12.dp)
    ) {
        val layoutInfo = state.layoutInfo
        val totalItems = layoutInfo.totalItemsCount.coerceAtLeast(1)
        val visibleItems = layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
        val viewportHeight = size.height
        val fractionVisible = visibleItems.toFloat() / totalItems.toFloat()
        val thumbHeight = (fractionVisible * viewportHeight)
            .coerceAtLeast(minThumbPx)
            .coerceAtMost(viewportHeight)
        val totalScrollableItems = (totalItems - visibleItems).coerceAtLeast(1)
        val firstVisibleSize = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 1
        val scrollFraction = ((state.firstVisibleItemIndex +
            state.firstVisibleItemScrollOffset / firstVisibleSize.toFloat()) / totalScrollableItems.toFloat())
            .coerceIn(0f, 1f)
        val maxOffset = (viewportHeight - thumbHeight).coerceAtLeast(0f)
        val topOffset = maxOffset * scrollFraction

        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(x = size.width / 2, y = size.width / 2)
        )
        drawRoundRect(
            color = thumbColor,
            topLeft = Offset(0f, topOffset),
            size = Size(width = size.width, height = thumbHeight),
            cornerRadius = CornerRadius(x = size.width / 2, y = size.width / 2)
        )
    }
}

@Composable
fun ColorSelectorRow(
    label: String,
    selectedColor: String,
    onOpenPicker: () -> Unit
) {
    val color = remember(selectedColor) { hexToColor(selectedColor) }
    val rainbowBrush = remember { Brush.sweepGradient(RAINBOW_SWEEP) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color)
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(rainbowBrush)
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape)
                .clickable { onOpenPicker() }
        )
    }
}

@Composable
fun ColorPickerDialog(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                options.chunked(4).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { hex ->
                            val color = hexToColor(hex)
                            val isSelected = hex == selected
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 44.dp else 36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        BorderStroke(
                                            if (isSelected) 3.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                        ),
                                        CircleShape
                                    )
                                    .clickable { onSelect(hex) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
fun TaskDetailDialog(
    task: StudyTask,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()
    val dateText = remember(task.dueAtMillis) { formatDateTime(task.dueAtMillis) }
    val themeMode = LocalThemeMode.current
    val isPastel = themeMode == ThemeMode.PASTEL
    val color = remember(task.colorHex) { hexToColor(task.colorHex) }
    val prColor = when (task.priority) {
        Priority.ALTA -> MaterialTheme.colorScheme.error
        Priority.MEDIA -> if (isPastel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
        Priority.BAJA -> if (isPastel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.secondary
    }
    val emphasizeChip = isPastel && task.priority != Priority.ALTA

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detalle de tarea") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(scrollState)
            ) {
                Text(
                    text = task.subject,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(12.dp))
                Text("Fecha límite", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(12.dp))
                Text("Prioridad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                PriorityChip(priority = task.priority, color = prColor, emphasize = emphasizeChip)
                Spacer(Modifier.height(12.dp))
                Text("Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(task.colorHex.uppercase())
                }
                Spacer(Modifier.height(12.dp))
                Text("Estado", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = if (task.done) "Completada" else "Pendiente",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(12.dp))
                Text("Descripción", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = task.description.trim().ifEmpty { "Sin descripción" },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
        dismissButton = {}
    )
}

/* --------------------------- ADD TASK DIALOG --------------------------- */

@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (subject: String, description: String, dateMillis: Long, priority: Priority, colorHex: String) -> Unit,
    initialColor: String
) {
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val todayStart = remember { LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
    var selectedDate by remember { mutableStateOf<Long?>(todayStart) }
    var showDateDialog by remember { mutableStateOf(false) }
    var selectedTime by remember { mutableStateOf(LocalTime.now()) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var priority by remember { mutableStateOf(Priority.MEDIA) }
    var colorHex by remember { mutableStateOf(initialColor) }
    var showColorPicker by remember { mutableStateOf(false) }

    if (showDateDialog) {
        DatePickerDialog(
            onDismissRequest = { showDateDialog = false },
            confirmButton = { TextButton(onClick = { showDateDialog = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { showDateDialog = false }) { Text("Cancelar") } }
        ) {
            val state = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
            DatePicker(state = state, showModeToggle = false)
            LaunchedEffect(state.selectedDateMillis) { selectedDate = state.selectedDateMillis }
        }
    }

    if (showTimeDialog) {
        TimePickerDialog(
            onDismiss = { showTimeDialog = false },
            onConfirm = { hour, minute -> selectedTime = LocalTime.of(hour, minute); showTimeDialog = false },
            initialHour = selectedTime.hour, initialMinute = selectedTime.minute
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva tarea") },
        text = {
            Column {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Materia / tarea") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp),
                    maxLines = 4
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Fecha: ${formatDate(selectedDate ?: todayStart)}",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showDateDialog = true }) { Text("Cambiar") }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Hora: ${selectedTime.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showTimeDialog = true }) { Text("Cambiar") }
                }
                Spacer(Modifier.height(8.dp))
                ColorSelectorRow(
                    label = "Color",
                    selectedColor = colorHex,
                    onOpenPicker = { showColorPicker = true }
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Prioridad:")
                    Spacer(Modifier.height(8.dp))
                    PrioritySelectorEqual(
                        current = priority,
                        onChange = { priority = it },
                        modifier = Modifier.fillMaxWidth()
                    )


                }

            }
        },
        confirmButton = {
            val enabled = subject.isNotBlank() && selectedDate != null
            TextButton(enabled = enabled, onClick = {
                val localDate = Instant.ofEpochMilli(selectedDate!!).atZone(ZoneId.systemDefault()).toLocalDate()
                val localDateTime = LocalDateTime.of(localDate, selectedTime)
                val millis = localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                onConfirm(subject, description, millis, priority, colorHex)
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )

    if (showColorPicker) {
        ColorPickerDialog(
            title = "Color de la tarea",
            options = COLOR_CHOICES,
            selected = colorHex,
            onSelect = {
                colorHex = it
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

/* --------------------------- EDIT TASK DIALOG --------------------------- */

@Composable
fun EditTaskDialog(
    task: StudyTask,
    onDismiss: () -> Unit,
    onConfirm: (subject: String, description: String, dateMillis: Long, priority: Priority, colorHex: String) -> Unit
) {
    var subject by remember { mutableStateOf(task.subject) }
    var description by remember { mutableStateOf(task.description) }
    val initialLocalDate = Instant.ofEpochMilli(task.dueAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val initialLocalTime = Instant.ofEpochMilli(task.dueAtMillis).atZone(ZoneId.systemDefault()).toLocalTime()
    var selectedDate by remember { mutableStateOf<Long?>(initialLocalDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()) }
    var showDateDialog by remember { mutableStateOf(false) }
    var selectedTime by remember { mutableStateOf(initialLocalTime) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var priority by remember { mutableStateOf(task.priority) }
    var colorHex by remember { mutableStateOf(task.colorHex) }
    var showColorPicker by remember { mutableStateOf(false) }

    if (showDateDialog) {
        DatePickerDialog(
            onDismissRequest = { showDateDialog = false },
            confirmButton = { TextButton(onClick = { showDateDialog = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { showDateDialog = false }) { Text("Cancelar") } }
        ) {
            val state = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
            DatePicker(state = state, showModeToggle = false)
            LaunchedEffect(state.selectedDateMillis) { selectedDate = state.selectedDateMillis }
        }
    }

    if (showTimeDialog) {
        TimePickerDialog(
            onDismiss = { showTimeDialog = false },
            onConfirm = { hour, minute -> selectedTime = LocalTime.of(hour, minute); showTimeDialog = false },
            initialHour = selectedTime.hour, initialMinute = selectedTime.minute
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar tarea") },
        text = {
            Column {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Materia / tarea") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp),
                    maxLines = 4
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Fecha: ${formatDate(selectedDate ?: task.dueAtMillis)}",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showDateDialog = true }) { Text("Cambiar") }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Hora: ${selectedTime.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showTimeDialog = true }) { Text("Cambiar") }
                }
                Spacer(Modifier.height(8.dp))
                ColorSelectorRow(
                    label = "Color",
                    selectedColor = colorHex,
                    onOpenPicker = { showColorPicker = true }
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Prioridad:")
                    Spacer(Modifier.height(8.dp))
                    PrioritySelectorEqual(
                        current = priority,
                        onChange = { priority = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val enabled = subject.isNotBlank() && selectedDate != null
            TextButton(enabled = enabled, onClick = {
                val localDate = Instant.ofEpochMilli(selectedDate!!).atZone(ZoneId.systemDefault()).toLocalDate()
                val localDateTime = LocalDateTime.of(localDate, selectedTime)
                val millis = localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                onConfirm(subject, description, millis, priority, colorHex)
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )

    if (showColorPicker) {
        ColorPickerDialog(
            title = "Color de la tarea",
            options = COLOR_CHOICES,
            selected = colorHex,
            onSelect = {
                colorHex = it
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

@Composable
fun TimePickerDialog(
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    initialHour: Int,
    initialMinute: Int
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar hora") },
        text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state = timePickerState) } },
        confirmButton = { TextButton(onClick = { onConfirm(timePickerState.hour, timePickerState.minute); onDismiss() }) { Text("Aceptar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun PrioritySelectorEqual(
    current: Priority,
    onChange: (Priority) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            Priority.BAJA to "Baja",
            Priority.MEDIA to "Media",
            Priority.ALTA to "Alta"
        ).forEach { (value, label) ->
            Box(Modifier.weight(1f)) {
                AssistChip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(label, maxLines = 1, softWrap = false) },
                    onClick = { onChange(value) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor =
                            if (current == value) when (value) {
                                Priority.BAJA -> MaterialTheme.colorScheme.secondaryContainer
                                Priority.MEDIA -> MaterialTheme.colorScheme.tertiaryContainer
                                Priority.ALTA -> MaterialTheme.colorScheme.errorContainer
                            } else MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        }
    }
}




/* ------------------------------ HORARIO ------------------------------------ */

@Composable
fun ScheduleScreen(vm: ScheduleViewModel, drawerState: DrawerState, themeMode: ThemeMode) {
    var showAdd by remember { mutableStateOf(false) }
    var matrixView by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Horario") },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menú")
                    }
                },
                actions = {
                    SemesterSwitcherEditable(
                        current = vm.currentSemester,
                        all = vm.semesters.keys.toList(),
                        onNew = { name -> vm.switchSemester(name) },
                        onPick = { name -> vm.switchSemester(name) },
                        onDelete = { name -> vm.deleteSemester(name) },
                        onRename = { old, new -> vm.renameSemester(old, new) }
                    )
                    IconButton(onClick = { matrixView = !matrixView }) {
                        val icon = if (matrixView) Icons.Default.VisibilityOff else Icons.Default.Visibility
                        val desc = if (matrixView) "Vista tradicional" else "Vista matricial"
                        Icon(icon, contentDescription = desc)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar ramo")
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val grouped = vm.currentCourses.groupBy { it.day }
            if (vm.currentCourses.isEmpty()) {
                ScheduleEmptyState(onAdd = { showAdd = true })
            } else {
                if (matrixView) {
                    ScheduleMatrixView(courses = vm.currentCourses)
                } else {
                    ScheduleList(
                        state = listState,
                        grouped = grouped,
                        onEdit = { vm.updateCourse(it) },
                        onDelete = { vm.deleteCourse(it) }
                    )
                    LazyListScrollbar(
                        state = listState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                    )
                }
            }
        }
    }

    if (showAdd) {
        AddCourseDialog(
            onDismiss = { showAdd = false },
            initialColor = defaultCourseColor(themeMode),
            onConfirm = { name, day, sh, sm, eh, em, room, color ->
                vm.addCourse(
                    Course(
                        name = name,
                        day = day,
                        startHour = sh,
                        startMinute = sm,
                        endHour = eh,
                        endMinute = em,
                        room = room,
                        colorHex = color
                    )
                )
                showAdd = false
            }
        )
    }

}

@Composable
fun ScheduleEmptyState(onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(12.dp))
        Text("Sin ramos en este semestre", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Toca + para agregar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAdd) { Text("Agregar ramo") }
    }
}

@Composable
fun CourseRow(c: Course, onEdit: (Course) -> Unit, onDelete: () -> Unit) {
    val time = "%02d:%02d - %02d:%02d".format(c.startHour, c.startMinute, c.endHour, c.endMinute)
    val color = remember(c.colorHex) { hexToColor(c.colorHex) }
    val container = blendColors(MaterialTheme.colorScheme.surface, color, 0.2f)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    time + if (c.room.isNotBlank()) " • ${c.room}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            var confirm by remember { mutableStateOf(false) }
            var showEdit by remember { mutableStateOf(false) }
            IconButton(onClick = { showEdit = true }) { Icon(Icons.Default.Edit, contentDescription = "Editar ramo") }
            IconButton(onClick = { confirm = true }) { Icon(Icons.Default.Delete, contentDescription = "Eliminar ramo") }
            if (showEdit) {
                EditCourseDialog(
                    course = c,
                    onDismiss = { showEdit = false },
                    onConfirm = { name, day, sh, sm, eh, em, room, colorHex ->
                        onEdit(
                            c.copy(
                                name = name,
                                day = day,
                                startHour = sh,
                                startMinute = sm,
                                endHour = eh,
                                endMinute = em,
                                room = room,
                                colorHex = colorHex
                            )
                        )
                        showEdit = false
                    }
                )
            }
            if (confirm) {
                AlertDialog(
                    onDismissRequest = { confirm = false },
                    title = { Text("Eliminar ramo") },
                    text = { Text("¿Seguro que quieres eliminar este ramo?") },
                    confirmButton = {
                        TextButton(onClick = { confirm = false; onDelete() }) { Text("Eliminar") }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirm = false }) { Text("Cancelar") }
                    }
                )
            }
        }
    }
}

@Composable
private fun ScheduleList(
    state: LazyListState,
    grouped: Map<WeekDay, List<Course>>,
    onEdit: (Course) -> Unit,
    onDelete: (Long) -> Unit
) {
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp)
    ) {
        WeekDay.values().forEach { day ->
            val list = grouped[day].orEmpty()
            if (list.isNotEmpty()) {
                item(key = "header-${day.name}") {
                    Text(
                        day.label,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(
                    list.sortedWith(compareBy<Course> { it.startHour }.thenBy { it.startMinute }),
                    key = { it.id }
                ) { c ->
                    CourseRow(
                        c,
                        onEdit = { onEdit(it) },
                        onDelete = { onDelete(c.id) }
                    )
                }
                item(key = "spacer-${day.name}") {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ScheduleMatrixView(
    courses: List<Course>
) {
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val days = WeekDay.values().take(6) // Lunes a sábado
    val slotsInfo = remember(courses) { buildTimeSlots(courses) }
    val slots = slotsInfo.slots
    val slotMinutes = slotsInfo.stepMinutes
    val baseStart = slotsInfo.startMinutes
    val cellHeight = 72.dp
    val groupedByDay = remember(courses) { courses.groupBy { it.day } }
    val dayBlocks = remember(courses) {
        groupedByDay.mapValues { (_, list) ->
            list.sortedWith(compareBy<Course> { it.startHour }.thenBy { it.startMinute }).map { course ->
                val start = course.startHour * 60 + course.startMinute
                val end = course.endHour * 60 + course.endMinute
                val startIndex = ((start - baseStart).coerceAtLeast(0)) / slotMinutes
                val span = ceil((end - start).coerceAtLeast(slotMinutes).toFloat() / slotMinutes).toInt()
                DayBlock(course, startIndex, span)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(horizontalScroll)
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(verticalScroll)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
            Spacer(Modifier.width(64.dp))
            days.forEach { day ->
                Text(
                    day.label,
                    modifier = Modifier
                        .width(140.dp)
                        .padding(vertical = 4.dp),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .width(64.dp)
                    .padding(top = 8.dp)
            ) {
                slots.forEach { minute ->
                    Box(
                        modifier = Modifier
                            .height(cellHeight)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        Text(
                            text = formatHourLabel(minute),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                days.forEach { day ->
                    val blocks = dayBlocks[day].orEmpty()
                    Box(
                        modifier = Modifier
                            .width(140.dp)
                            .padding(horizontal = 4.dp)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Column {
                            var slotIndex = 0
                            while (slotIndex < slots.size) {
                                val block = blocks.firstOrNull { it.startIndex == slotIndex }
                                if (block != null) {
                                    val course = block.course
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(cellHeight * block.span)
                                            .padding(4.dp),
                                        colors = CardDefaults.cardColors(containerColor = hexToColor(course.colorHex))
                                    ) {
                                        val textColor = Color.Black
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = course.name,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                color = textColor
                                            )
                                            Text(
                                                text = "${formatHourLabel(course.startHour * 60 + course.startMinute)} - ${
                                                    formatHourLabel(
                                                        course.endHour * 60 + course.endMinute
                                                    )
                                                }",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = textColor
                                            )
                                            val roomLabel = if (course.room.isNotBlank()) {
                                                "Sala: ${course.room}"
                                            } else {
                                                "Sala: sin asignar"
                                            }
                                            Text(
                                                text = roomLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = textColor
                                            )
                                        }
                                    }
                                    slotIndex += block.span
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(cellHeight)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    )
                                    slotIndex++
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SemesterSwitcher(
    current: String,
    all: List<String>,
    onNew: (String) -> Unit,
    onPick: (String) -> Unit,
    onDelete: (String) -> Unit,   // ⬅️ nuevo
) {
    var expanded by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }

    Row(verticalAlignment = Alignment.CenterVertically) {
        AssistChip(
            label = { Text("Semestre: $current") },
            onClick = { expanded = true }
        )
    }

    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        // Lista de semestres existentes con botón de borrar
        all.forEach { s: String ->
            DropdownMenuItem(
                text = { Text(s) },
                onClick = { onPick(s); expanded = false },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            onDelete(s)
                            // si borraste el que estaba seleccionado, el ViewModel ya cambiará el actual
                            // mantenemos el menú abierto para poder seguir borrando, o ciérralo si prefieres:
                            // expanded = false
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Borrar semestre")
                    }
                }
            )
        }
        Divider()
        // Crear semestre nuevo
        Column(Modifier.padding(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                label = { Text("Nuevo semestre") }
            )
            Spacer(Modifier.height(6.dp))
            Button(
                enabled = input.isNotBlank(),
                onClick = {
                    onNew(input.trim())
                    input = ""
                    expanded = false
                }
            ) { Text("Crear y usar") }
        }
    }
}


}

/* ----------------------- DIALOGO AGREGAR RAMO ------------------------- */

@Composable
fun AddCourseDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, day: WeekDay, sh: Int, sm: Int, eh: Int, em: Int, room: String, colorHex: String) -> Unit,
    initialColor: String
) {
    var name by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    var day by remember { mutableStateOf(WeekDay.LUNES) }
    var showDayMenu by remember { mutableStateOf(false) }
    var start by remember { mutableStateOf(LocalTime.of(8, 0)) }
    var end by remember { mutableStateOf(LocalTime.of(9, 20)) }
    var showStart by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }
    var colorHex by remember { mutableStateOf(initialColor) }
    var showColorPicker by remember { mutableStateOf(false) }

    if (showStart) {
        TimePickerDialog(
            onDismiss = { showStart = false },
            onConfirm = { h, m -> start = LocalTime.of(h, m) },
            initialHour = start.hour,
            initialMinute = start.minute
        )
    }

    if (showEnd) {
        TimePickerDialog(
            onDismiss = { showEnd = false },
            onConfirm = { h, m -> end = LocalTime.of(h, m) },
            initialHour = end.hour,
            initialMinute = end.minute
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar ramo") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del ramo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Día: "); Spacer(Modifier.width(8.dp))
                    AssistChip(
                        label = { Text(day.label) },
                        onClick = { showDayMenu = true }
                    )
                }
                DropdownMenu(expanded = showDayMenu, onDismissRequest = { showDayMenu = false }) {
                    WeekDay.values().forEach { wd: WeekDay ->
                        DropdownMenuItem(
                            text = { Text(wd.label) },
                            onClick = {
                                day = wd
                                showDayMenu = false
                            }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Inicio: ${start.format(DateTimeFormatter.ofPattern("HH:mm"))}")
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { showStart = true }) { Text("Cambiar") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Término: ${end.format(DateTimeFormatter.ofPattern("HH:mm"))}")
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { showEnd = true }) { Text("Cambiar") }
                }

                Spacer(Modifier.height(8.dp))
                ColorSelectorRow(
                    label = "Color",
                    selectedColor = colorHex,
                    onOpenPicker = { showColorPicker = true }
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Sala (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val ok = name.isNotBlank() && !end.isBefore(start)
            TextButton(
                enabled = ok,
                onClick = {
                    onConfirm(
                        name.trim(),
                        day,
                        start.hour, start.minute,
                        end.hour, end.minute,
                        room.trim(),
                        colorHex
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )

    if (showColorPicker) {
        ColorPickerDialog(
            title = "Color del ramo",
            options = COLOR_CHOICES,
            selected = colorHex,
            onSelect = {
                colorHex = it
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

@Composable
fun EditCourseDialog(
    course: Course,
    onDismiss: () -> Unit,
    onConfirm: (name: String, day: WeekDay, sh: Int, sm: Int, eh: Int, em: Int, room: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf(course.name) }
    var room by remember { mutableStateOf(course.room) }
    var day by remember { mutableStateOf(course.day) }
    var showDayMenu by remember { mutableStateOf(false) }
    var start by remember { mutableStateOf(LocalTime.of(course.startHour, course.startMinute)) }
    var end by remember { mutableStateOf(LocalTime.of(course.endHour, course.endMinute)) }
    var showStart by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }
    var colorHex by remember { mutableStateOf(course.colorHex) }
    var showColorPicker by remember { mutableStateOf(false) }

    if (showStart) {
        TimePickerDialog(
            onDismiss = { showStart = false },
            onConfirm = { h, m -> start = LocalTime.of(h, m) },
            initialHour = start.hour,
            initialMinute = start.minute
        )
    }

    if (showEnd) {
        TimePickerDialog(
            onDismiss = { showEnd = false },
            onConfirm = { h, m -> end = LocalTime.of(h, m) },
            initialHour = end.hour,
            initialMinute = end.minute
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar ramo") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del ramo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Día: "); Spacer(Modifier.width(8.dp))
                    AssistChip(
                        label = { Text(day.label) },
                        onClick = { showDayMenu = true }
                    )
                }
                DropdownMenu(expanded = showDayMenu, onDismissRequest = { showDayMenu = false }) {
                    WeekDay.values().forEach { wd: WeekDay ->
                        DropdownMenuItem(
                            text = { Text(wd.label) },
                            onClick = {
                                day = wd
                                showDayMenu = false
                            }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Inicio: ${start.format(DateTimeFormatter.ofPattern("HH:mm"))}")
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { showStart = true }) { Text("Cambiar") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Término: ${end.format(DateTimeFormatter.ofPattern("HH:mm"))}")
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { showEnd = true }) { Text("Cambiar") }
                }

                Spacer(Modifier.height(8.dp))
                ColorSelectorRow(
                    label = "Color",
                    selectedColor = colorHex,
                    onOpenPicker = { showColorPicker = true }
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Sala (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val ok = name.isNotBlank() && !end.isBefore(start)
            TextButton(
                enabled = ok,
                onClick = {
                    onConfirm(
                        name.trim(),
                        day,
                        start.hour, start.minute,
                        end.hour, end.minute,
                        room.trim(),
                        colorHex
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )

    if (showColorPicker) {
        ColorPickerDialog(
            title = "Color del ramo",
            options = COLOR_CHOICES,
            selected = colorHex,
            onSelect = {
                colorHex = it
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

/* --------------------------- NOTIFICACIONES ---------------------------------- */

@Composable
fun EmergencyBanner(status: EmergencyStatus, onSync: () -> Unit) {
    if (status.isOffline || status.pendingSync == 0) return
    val background = MaterialTheme.colorScheme.tertiaryContainer
    val textColor = MaterialTheme.colorScheme.onTertiaryContainer
    val text = if (status.pendingSync == 1) "Hay 1 cambio pendiente por sincronizar."
    else "Hay ${status.pendingSync} cambios pendientes por sincronizar."
    Surface(color = background) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                color = textColor
            )
            TextButton(onClick = onSync, enabled = !status.isSyncing) {
                Text(if (status.isSyncing) "Sincronizando..." else "Sincronizar")
            }
        }
    }
}

@Composable
fun OfflineEmergencyPopup(isOffline: Boolean, modifier: Modifier = Modifier) {
    var showPopup by remember { mutableStateOf(false) }
    LaunchedEffect(isOffline) {
        if (isOffline) {
            showPopup = true
            delay(5_000)
            showPopup = false
        } else {
            showPopup = false
        }
    }
    if (!showPopup || !isOffline) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFE53935).copy(alpha = 0.9f),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Text(
            text = "Estás en modo offline de emergencia. Guardamos tus cambios y los sincronizaremos cuando vuelva el internet.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

private fun formatLeadDescription(minutes: Int): String {
    val dayMinutes = 24 * 60
    val days = minutes / dayMinutes
    val remainingAfterDays = minutes % dayMinutes
    val hours = remainingAfterDays / 60
    val mins = remainingAfterDays % 60
    val parts = mutableListOf<String>()
    if (days > 0) {
        parts += if (days == 1) "1 día" else "$days días"
    }
    if (hours > 0) {
        parts += if (hours == 1) "1 hora" else "$hours horas"
    }
    if (mins > 0) {
        parts += if (mins == 1) "1 minuto" else "$mins minutos"
    }
    return if (parts.isEmpty()) "0 minutos" else parts.joinToString(" ")
}

private fun sanitizeTwoDigits(input: String): String =
    input.filter { it.isDigit() }.take(2)

private fun validateLeadInput(hoursStr: String, minutesStr: String): Int? {
    val hasInput = hoursStr.isNotEmpty() || minutesStr.isNotEmpty()
    val hours = hoursStr.toIntOrNull() ?: 0
    val minutes = minutesStr.toIntOrNull() ?: 0
    if (!hasInput) return null
    if (hours !in 0..23) return null
    if (minutes !in 0..59) return null
    val total = hours * 60 + minutes
    return if (total in 1..(23 * 60 + 59)) total else null
}

@Composable
fun NotificationsScreen(
    drawerState: DrawerState,
    vm: NotificationsViewModel
) {
    val scope = rememberCoroutineScope()
    val settings by vm.settingsState.collectAsState()
    val context = LocalContext.current
    var pendingPermission by rememberSaveable { mutableStateOf(false) }
    var hoursInput by rememberSaveable { mutableStateOf("") }
    var minutesInput by rememberSaveable { mutableStateOf("") }
    var showTimeError by remember { mutableStateOf(false) }
    var daysInput by rememberSaveable { mutableStateOf("") }
    var showDaysError by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingPermission) {
            vm.setEnabled(true)
        }
        pendingPermission = false
    }

    fun toggleNotifications(checked: Boolean) {
        if (!checked) {
            vm.setEnabled(false)
            return
        }
        val needsPermission =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingPermission = true
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setEnabled(true)
        }
    }

    fun updateLead(hoursStr: String? = null, minutesStr: String? = null) {
        val sanitizedHours = sanitizeTwoDigits(hoursStr ?: hoursInput)
        val sanitizedMinutes = sanitizeTwoDigits(minutesStr ?: minutesInput)
        if (hoursStr != null) hoursInput = sanitizedHours
        if (minutesStr != null) minutesInput = sanitizedMinutes

        val hasInput = sanitizedHours.isNotEmpty() || sanitizedMinutes.isNotEmpty()
        val minutes = validateLeadInput(sanitizedHours, sanitizedMinutes)
        if (minutes != null) {
            showTimeError = false
            if (minutes != settings.leadMinutes) vm.setLeadMinutes(minutes)
        } else {
            showTimeError = hasInput
        }
    }

    val leadDescription = formatLeadDescription(settings.daysBefore * 24 * 60 + settings.leadMinutes)

    fun updateDays(value: String) {
        val sanitized = value.filter { it.isDigit() }.take(2)
        daysInput = sanitized
        val daysValue = sanitized.toIntOrNull()
        when {
            sanitized.isEmpty() -> {
                showDaysError = false
                vm.setDaysBefore(0)
            }
            daysValue == null || daysValue !in 1..30 -> showDaysError = true
            else -> {
                showDaysError = false
                vm.setDaysBefore(daysValue)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notificaciones") },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Alertas de tareas", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Activa los recordatorios para las tareas de tu agenda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = settings.enabled, onCheckedChange = { toggleNotifications(it) })
            }

            Divider()

            Text(
                text = "Avisarme con:",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Ingresa horas y minutos (máx. 23:59).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Actualmente avisará $leadDescription antes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = hoursInput,
                    onValueChange = { updateLead(hoursStr = it) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Horas") },
                    singleLine = true,
                    modifier = Modifier.width(100.dp)
                )
                Text(":", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { updateLead(minutesStr = it) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Minutos") },
                    singleLine = true,
                    modifier = Modifier.width(100.dp)
                )
            }
            if (showTimeError) {
                Text(
                    text = "Ingresa un tiempo válido entre 00:01 y 23:59.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Divider()

            Text(
                text = "Recordarme días antes (hasta 30 días).",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Escribe cuántos días antes quieres recibir el aviso. Máximo 30 días.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = daysInput,
                onValueChange = { updateDays(it) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                label = { Text("Días antes") },
                singleLine = true,
                modifier = Modifier.width(140.dp)
            )
            if (showDaysError) {
                Text(
                    text = "Ingresa un valor entre 1 y 30 días.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = if (settings.enabled) {
                            "Recibirás un aviso $leadDescription antes de cada tarea pendiente."
                        } else {
                            "Activa las notificaciones para recibir recordatorios automáticos."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Cada vez que agregues, edites o completes tareas en la Agenda, la app reprogramará los recordatorios de forma automática.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/* ------------------------------ POMODORO ------------------------------------ */

enum class PomodoroPhase(val title: String) {
    FOCUS("Bloque de enfoque"),
    SHORT_BREAK("Descanso corto"),
    LONG_BREAK("Descanso largo")
}

private fun PomodoroPhase.durationSeconds(): Int = when (this) {
    PomodoroPhase.FOCUS -> 25 * 60
    PomodoroPhase.SHORT_BREAK -> 5 * 60
    PomodoroPhase.LONG_BREAK -> 15 * 60
}

@Composable
fun PomodoroScreen(drawerState: DrawerState) {
    val scope = rememberCoroutineScope()
    var phase by rememberSaveable { mutableStateOf(PomodoroPhase.FOCUS) }
    var totalSeconds by rememberSaveable { mutableIntStateOf(PomodoroPhase.FOCUS.durationSeconds()) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(PomodoroPhase.FOCUS.durationSeconds()) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var completedFocusBlocks by rememberSaveable { mutableIntStateOf(0) }

    fun moveToPhase(newPhase: PomodoroPhase, autoStart: Boolean) {
        phase = newPhase
        totalSeconds = newPhase.durationSeconds()
        remainingSeconds = totalSeconds
        isRunning = autoStart
    }

    fun handleCompletion(autoStart: Boolean) {
        when (phase) {
            PomodoroPhase.FOCUS -> {
                val finished = completedFocusBlocks + 1
                completedFocusBlocks = finished
                val nextPhase = if (finished % 4 == 0) {
                    PomodoroPhase.LONG_BREAK
                } else {
                    PomodoroPhase.SHORT_BREAK
                }
                moveToPhase(nextPhase, autoStart)
            }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> {
                moveToPhase(PomodoroPhase.FOCUS, autoStart)
            }
        }
    }

    fun skipPhase() {
        val next = when (phase) {
            PomodoroPhase.FOCUS -> PomodoroPhase.SHORT_BREAK
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.FOCUS
        }
        moveToPhase(next, autoStart = false)
    }

    fun resetCycle() {
        completedFocusBlocks = 0
        moveToPhase(PomodoroPhase.FOCUS, autoStart = false)
    }

    LaunchedEffect(isRunning, phase) {
        if (!isRunning) return@LaunchedEffect
        var finished = false
        while (isActive && isRunning && remainingSeconds > 0) {
            delay(1000)
            if (!isRunning) break
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            if (remainingSeconds == 0) {
                finished = true
            }
        }
        if (finished) {
            handleCompletion(autoStart = true)
        }
    }

    val formattedTime = "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)
    val progress = if (totalSeconds == 0) 0f else 1f - (remainingSeconds.toFloat() / totalSeconds.toFloat())
    val nextPhaseLabel = when (phase) {
        PomodoroPhase.FOCUS -> {
            val nextCount = completedFocusBlocks + 1
            if (nextCount % 4 == 0) PomodoroPhase.LONG_BREAK.title else PomodoroPhase.SHORT_BREAK.title
        }
        else -> PomodoroPhase.FOCUS.title
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pomodoro clásico") },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menú")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.cat_pomodoro),
                contentDescription = "Gato motivador",
                modifier = Modifier
                    .size(width = 220.dp, height = 180.dp)
                    .padding(bottom = 16.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = phase.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Siguiente: $nextPhaseLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = progress,
                    strokeWidth = 10.dp,
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Bloques de enfoque completados: $completedFocusBlocks",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(24.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { isRunning = !isRunning },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isRunning) "Pausar" else "Iniciar")
                }
                OutlinedButton(
                    onClick = { resetCycle() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reiniciar")
                }
            }
            TextButton(
                onClick = {
                    isRunning = false
                    skipPhase()
                },
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text("Saltar fase")
            }
        }
    }
}

/* --------------------------- HELPERS ---------------------------------- */

fun formatDateTime(millis: Long): String {
    val ldt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
    return ldt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
}
private fun formatDate(millis: Long): String {
    val ld = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return ld.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}

private fun formatHourLabel(minutes: Int): String {
    val hour = (minutes / 60).coerceIn(0, 23)
    val minute = minutes % 60
    return "%02d:%02d".format(hour, minute)
}

private fun buildTimeSlots(courses: List<Course>, stepMinutes: Int = 30): SlotInfo {
    if (courses.isEmpty()) {
        val start = 8 * 60
        val end = 18 * 60
        val slots = (start until end step stepMinutes).toList()
        return SlotInfo(start, stepMinutes, slots)
    }
    val minStart = courses.minOf { it.startHour * 60 + it.startMinute }
    val maxEnd = courses.maxOf { it.endHour * 60 + it.endMinute }
    val start = (minStart / stepMinutes) * stepMinutes
    val end = ((maxEnd + stepMinutes - 1) / stepMinutes) * stepMinutes
    val slots = (start until end step stepMinutes).toList()
    return SlotInfo(start, stepMinutes, slots)
}

data class SlotInfo(
    val startMinutes: Int,
    val stepMinutes: Int,
    val slots: List<Int>
)

data class DayBlock(
    val course: Course,
    val startIndex: Int,
    val span: Int
)

private fun hexToColor(hex: String): Color = try {
    Color(AndroidColor.parseColor(hex))
} catch (_: IllegalArgumentException) {
    Color.Gray
}

private fun blendColors(base: Color, overlay: Color, amount: Float): Color {
    val ratio = amount.coerceIn(0f, 1f)
    val inverse = 1f - ratio
    return Color(
        red = overlay.red * ratio + base.red * inverse,
        green = overlay.green * ratio + base.green * inverse,
        blue = overlay.blue * ratio + base.blue * inverse,
        alpha = overlay.alpha * ratio + base.alpha * inverse
    )
}

private fun performTaskToggleHaptic(
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    context: android.content.Context
) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(VibratorManager::class.java)
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
    }
    vibrator?.let {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            it.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            it.vibrate(30)
        }
    }
}
