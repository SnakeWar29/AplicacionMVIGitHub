package com.example.aplicacionmvi.presentation.mvi

import com.example.aplicacionmvi.data.model.Task

/**
  2: Contrato MVI (Model-View-Intent Contract).
  se definen los pilares fundamentales para aplicar MVI
  state = estado inmutable de la interfaz (no modificable, si no como plantilla)
  intent = acciones que el usuario puede hacer
  uievent = alertas o efectos temporales (se activan si se realizan ciertas acciones)
 TODA LOGICA DE VISTA EN UN MISMO ARCHIVO **/



/** Estado de UI state **/

// La pantalla no calcula ni hace otra acción aparte de pintar la informacion recbidia
data class TaskState(
    val tasks: List<Task> = emptyList(),          // lista de tareas completa
    val searchQuery: String = "",                 // texto de busqueda
    val isLoading: Boolean = false,               // rueda de carga
    val isAddDialogVisible: Boolean = false,      // apertura el cuadro para añadir nueva tarea (por defecto false)
    val filter: TaskFilter = TaskFilter.ALL       // filtro aplicado por usuario (todas, pendientes, completadas)
) {
    // propiedad para filtrar las tareas segun la busqueda y el filtro que el usuario selecciono
    val filteredTasks: List<Task>
        get() { // se usa get para que los resultados se obtengan en tiempo real
            val searched = if (searchQuery.isBlank()) { // se filtra por texto
                tasks // si esta vacio se muestran las tareas
            } else {
                tasks.filter { // si no esta vacio, se ignoran mayusculas y se buscan tareas que coincidad
                    it.title.contains(searchQuery, ignoreCase = true) ||
                            it.description.contains(searchQuery, ignoreCase = true)
                }
            }
            return when (filter) { // se filtra por el estado de la tarea (compeltada, toda, activas)
                TaskFilter.ALL -> searched
                TaskFilter.ACTIVE -> searched.filter { !it.isCompleted }
                TaskFilter.COMPLETED -> searched.filter { it.isCompleted }
            }
        }
}


enum class TaskFilter {
    ALL, ACTIVE, COMPLETED
}


/** INICIA INTENT DE MVI (INTENCIONES DEL USUARIO)
 * Todas las acciones posibles de la app estan a continuación, no se pueden añadir mas
 * en otro lado, en resumen, acciones del usuario desde la UI hacia el modelo **/

sealed interface TaskIntent { // si la accion envia datos, se uda data class
    data class AddTask(val title: String, val description: String) : TaskIntent // añadir tarea nueva
    data class ToggleTask(val id: String) : TaskIntent                         // cambiar el estado de la tarea
    data class DeleteTask(val id: String) : TaskIntent                         // eliminar una tarea
    data class UpdateSearchQuery(val query: String) : TaskIntent               // actualizar el texto de la barra de busqueda
    data class SetFilter(val filter: TaskFilter) : TaskIntent                  // cambio de filtro
    data class ShowAddDialog(val show: Boolean) : TaskIntent                   //mostrar y ocultar el cuadro para añadir tarea
    object LoadTasks : TaskIntent                                              // cargar tareas iniciales (BD simulada)
}

/** Eventos de la interfaz de usos casuales, como alertas y notificaciones **/
sealed interface TaskUiEvent {
    data class ShowSnackbar(val message: String) : TaskUiEvent
}

// ESTE ES UN COMENTARIO PARA PROBAR GITFLOW