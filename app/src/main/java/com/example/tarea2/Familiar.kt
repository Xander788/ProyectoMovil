package com.example.tarea2

data class Familiar(
    val id: Long,
    val nombre: String,
    val parentesco: String,
    val grupoId: Long?,
    val grupoNombre: String?
) {
    fun etiqueta(): String = grupoNombre?.let { "$nombre · $it" } ?: nombre
}
