package com.example.tarea2

data class Tarea(
    val nombre: String,
    val descripcion: String,
    val fecha: String,
    val prioridad: String,
    val categoria: String,
    val id: Long = 0,
    val fotoRuta: String? = null,
    val ubicacion: UbicacionTarea? = null,
    val responsableId: Long? = null,
    val enlaceMaps: String? = null
)
