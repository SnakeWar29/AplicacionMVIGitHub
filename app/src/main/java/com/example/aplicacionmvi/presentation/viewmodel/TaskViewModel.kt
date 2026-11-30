package com.example.aplicacionmvi.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aplicacionmvi.data.model.Task
import com.example.aplicacionmvi.presentation.mvi.TaskIntent
import com.example.aplicacionmvi.presentation.mvi.TaskState
import com.example.aplicacionmvi.presentation.mvi.TaskUiEvent
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * 3: ViewModel de MVI
 * Aqui se reciben las intenciones (TaskIntent) del usuario para procesarlos
 * actualiza el estado inmutable (TaskState) al procesarlos y si aplica, emite eventos casuales (TaskUiEvent) **/

// clase que recibe todas las intenciones, las procesa, acutaliza el state y si es necesario, arroja eventos casuales
// a diferencia de MVVM, donde se tienen multiples funciones, aqui se comprime en una entrada
class TaskViewModel : ViewModel() {


    private val _uiState = MutableStateFlow(TaskState()) // se guarda el estado actual de la pantalla
    val uiState: StateFlow<TaskState> = _uiState.asStateFlow() // se expone el estado de pantalla como solo lectura, evitando modificaciones

    // Se envia y destruye everntos casuales (notificaciones)
    private val _uiEvent = Channel<TaskUiEvent>() // se envia el evento casual y se destruye
    val uiEvent = _uiEvent.receiveAsFlow() // se evita que salga mas de una vez el evento casual

    init {
        // al iniciar, se cargan tareas de prueba
        handleIntent(TaskIntent.LoadTasks)
    }

    /**Funcion para recibirar las intenciones del usuario y di **/
    fun handleIntent(intent: TaskIntent) { // se recibe la intencion que el usuario quiere hacer
        when (intent) { // cuando la intencios sea ....
            is TaskIntent.LoadTasks -> loadInitialTasks()  // si es mostrar las tareas, se ejecuta la funcion
            is TaskIntent.AddTask -> addTask(intent.title, intent.description) // si es añadir, ejecuta la funcion
            is TaskIntent.ToggleTask -> toggleTask(intent.id) // si es cambiar el estado, se ejecuta la funcion pasando ID
            is TaskIntent.DeleteTask -> deleteTask(intent.id) // si es eliminar, se ejecuta la funcion pasando el ID
            is TaskIntent.UpdateSearchQuery -> updateSearchQuery(intent.query) // si el usuario escribio en la barra de busqueda, se envia el texto y actualiza
            is TaskIntent.SetFilter -> setFilter(intent.filter) // si se selecciona un filtro, se envia el filtro seleccionado a la funcion de busqueda
            is TaskIntent.ShowAddDialog -> showAddDialog(intent.show) // si el usuario abre o cierra la ventana para añadir una tarea, se envia true o false
        }
    }

    /** INICIAN LAS FUNCIONES PARA PROCESAR LAS INTENCIONES DEL USUARIO DEFINIDAS **/

    // funcion para cargar las tareas de prueba BD simulada
    private fun loadInitialTasks() { // funcion privada ( solo puede ser llamada desde aqui)
        viewModelScope.launch { // usando el tiempo de ejecucion de la app, se ejecutan operaciones que tardan como recuperar datos sin congelar la app
            _uiState.update { it.copy(isLoading = true) } // se inicia la "carga", crenado una copia de la pantalla actual, manteniendo el resto
            // Se simulan la carga de datos (como si tardaramos en recuperar datos de una BD externa como en MongoDB)
            kotlinx.coroutines.delay(2000) // se simula en MS el tiempo
            val sampleTasks = listOf( // se crea lista fija con 3 datos de carga
                Task(UUID.randomUUID().toString(), "Aprender MVI en Android", "Hora de estudiar", true), // completada por defecto
                Task(UUID.randomUUID().toString(), "Hacer la EP de la clase esa", "No olvidar la EP, es importante", false), // sin completar por defecto
                Task(UUID.randomUUID().toString(), "cancelar amazon prime", "cancelalo", false)
            )
            _uiState.update { // se cargan las tareas y se quita el circulo de carga
                it.copy(
                    tasks = sampleTasks,
                    isLoading = false
                )
            }
        }
    }

    // funcion para ñaadir una tarea, se recibe titulo y descripcion
    private fun addTask(title: String, description: String) {
        if (title.isBlank()) { // validacion si el titulo esta vacia
            viewModelScope.launch { // se envia y destruye
                _uiEvent.send(TaskUiEvent.ShowSnackbar("!ERROR: El titulo no puede estar vacio¡"))
            }
            return // se retorna sin crear la tarea
        }

        viewModelScope.launch { // se envia y destruye
            val newTask = Task( // se crea un objeto Task desde la clase data Task creada en modelo
                id = UUID.randomUUID().toString(), // random ID
                title = title, // titulo = al que se recibio (introducido por el usuairo)
                description = description, // descripcion = al que se recibio (introducido por el usuairo)
                isCompleted = false // por defecto, no esta completa la tarea al crearla
            )
            _uiState.update { state -> // se toma el estado actual
                state.copy(
                    tasks = listOf(newTask) + state.tasks, // se pega la nueva tarea en la lista de tareas viejas
                    isAddDialogVisible = false // se cierra el cuadro de añadir texto
                )
            } // Se dispara un evento casual de exito
            _uiEvent.send(TaskUiEvent.ShowSnackbar("Tarea creada exitosamente"))
        }
    }

    // funcion para cambiar el estado de una tarea
    private fun toggleTask(id: String) { // funcion que recibe el id
        viewModelScope.launch { // envia y destruye
            _uiState.update { state -> // se toma el estado actual
                val updatedTasks = state.tasks.map { task -> // recorre la lista hasta encontrar la tarea que coincida con el ID
                    if (task.id == id) task.copy(isCompleted = !task.isCompleted) else task // si la encuentra, invierte el valor boolean (false ->true o true-> false)
                } // si no coincide la tarea no se modifica
                state.copy(tasks = updatedTasks) // retorna la misma lista de tareas unicamente modificando la tarea necesaria
            }
        }
    }

    // funcion para eliminar una tarea
    private fun deleteTask(id: String) { // recibe id
        viewModelScope.launch {
            val taskToDelete = _uiState.value.tasks.find { it.id == id } // busca la tarea que coincida con el ID
            _uiState.update { state -> // actualiza la interfaz
                state.copy(tasks = state.tasks.filter { it.id != id }) // crea una nueva lista conservando los id diferentes al recibido
            }
            taskToDelete?.let { // se envia un evento casual si taskDelete no es nulo, es decir, encontro la tarea
                _uiEvent.send(TaskUiEvent.ShowSnackbar("Tarea '${it.title}' eliminada"))
            }
        }
    }

    // funcion para filtrar las tareas con la barra de busqueda
    private fun updateSearchQuery(query: String) { // recibe el texto del usuario
        _uiState.update { it.copy(searchQuery = query) } // se filtran las tareas en tiempo real
    }

    // funcion para filtrar las tareas con los filtros
    private fun setFilter(filter: com.example.aplicacionmvi.presentation.mvi.TaskFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    // funcion para mostrar el cuadro para añadir una nueva tarea
    private fun showAddDialog(show: Boolean) {
        _uiState.update { it.copy(isAddDialogVisible = show) }
    }
}
