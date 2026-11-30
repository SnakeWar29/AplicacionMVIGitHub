package com.example.aplicacionmvi.presentation.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aplicacionmvi.data.model.Task
import com.example.aplicacionmvi.presentation.mvi.TaskFilter
import com.example.aplicacionmvi.presentation.mvi.TaskIntent
import com.example.aplicacionmvi.presentation.mvi.TaskUiEvent
import com.example.aplicacionmvi.presentation.viewmodel.TaskViewModel
import kotlinx.coroutines.flow.collectLatest

/**
 * 4: Capa de Vista (View en MVI).
 * interfaz de usuario construida con Jetpack Compose.
 * observa lo inmutable (TaskState) y dependiendo de las intenciones (TaskIntent,) pinta **/
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskScreen( // PLANTILLA PARA PANTALLA PRINCIPAL
    viewModel: TaskViewModel = androidx.lifecycle.viewmodel.compose.viewModel() // si se recibe un intend, lo dispara al viewmodel
) {
    // se recolecta el estado de forma segura con lifecycle (MVI aplicado, todo se empaqueta en state, si se reciben nuevas intenciones se sobreescribe)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // mensajes emergentes
    val snackbarHostState = remember { SnackbarHostState() }

    // eventos casuales
    LaunchedEffect(Unit) { // en espera de recibir informacion del viewmodel
        viewModel.uiEvent.collectLatest { event ->
            when (event) { // evalua el tipo de evento recibido
                is TaskUiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Gestión de Tareas (MVI)") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.handleIntent(TaskIntent.ShowAddDialog(true)) } // MVI aplicado, la vista solo envia datos
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar Tarea")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Barra de Búsqueda
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { query: String -> // MVI aplicado, la vista envia todo a viewmodel
                    viewModel.handleIntent(TaskIntent.UpdateSearchQuery(query))
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar tareas...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.handleIntent(TaskIntent.UpdateSearchQuery("")) }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // botones de filtros
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.filter == TaskFilter.ALL,
                    onClick = { viewModel.handleIntent(TaskIntent.SetFilter(TaskFilter.ALL)) },
                    label = { Text("Todas") }
                )
                FilterChip(
                    selected = state.filter == TaskFilter.ACTIVE,
                    onClick = { viewModel.handleIntent(TaskIntent.SetFilter(TaskFilter.ACTIVE)) },
                    label = { Text("Pendientes") }
                )
                FilterChip(
                    selected = state.filter == TaskFilter.COMPLETED,
                    onClick = { viewModel.handleIntent(TaskIntent.SetFilter(TaskFilter.COMPLETED)) },
                    label = { Text("Completadas") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pantallas principales, carga, sin tareas, entre otoros
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (state.isLoading) { // circulo de carga
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (state.filteredTasks.isEmpty()) { // si no hay tareas, se muestra el texto
                    Text( // MVI Aplicado, la vista solo recibe filteredTask, no sabe nada más (ya viene pre-calculado de modelo)
                        text = "No hay tareas disponibles",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else { // si no, se imprimen las tareas
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.filteredTasks) { task ->
                            TaskItem(
                                task = task,
                                onToggle = { viewModel.handleIntent(TaskIntent.ToggleTask(task.id)) }, // MVI aplicado, la vista solo envia los datos, no los calcula, es decir, es unidireccional
                                onDelete = { viewModel.handleIntent(TaskIntent.DeleteTask(task.id)) }
                            )
                        }
                    }
                }
            }
        }
    }

    // se abre el dialogo para añadir una nueva tarea
    if (state.isAddDialogVisible) {
        AddTaskDialog(
            onDismiss = { viewModel.handleIntent(TaskIntent.ShowAddDialog(false)) },
            onConfirm = { title: String, description: String ->
                viewModel.handleIntent(TaskIntent.AddTask(title, description))
            }
        )
    }
}

// Plantilla para mostrar cada una de las tareas en pantalla
@Composable
fun TaskItem(
    task: Task,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                )
                if (task.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Eliminar Tarea",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// Caja para añadir una nueva tarea
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Tarea") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título *") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, description) }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
