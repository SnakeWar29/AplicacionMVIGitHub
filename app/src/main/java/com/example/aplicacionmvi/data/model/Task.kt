package com.example.aplicacionmvi.data.model

/** 1: Modelo de Datos (Model en MVI).**/
// ESTE PROYECTO ESTARA EN GITHUB USANDO GITHUB FLOW :D

// data class que almacena los datos necesarios de la tarea
// inmutable, no se puede modificar desde VIEW
data class Task(
    val id: String,          // id
    val title: String,       // titulo tarea
    val description: String, // descripcion
    val isCompleted: Boolean // completado true o false
)
