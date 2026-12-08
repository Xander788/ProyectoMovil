package com.example.tarea2

import java.util.Locale

data class UbicacionTarea(val latitud: Double, val longitud: Double) {
    fun texto(): String =
        String.format(Locale.getDefault(), "Latitud %.6f\nLongitud %.6f", latitud, longitud)

    companion object {
        fun desde(latitud: Double, longitud: Double): UbicacionTarea? =
            if (latitud in -90.0..90.0 && longitud in -180.0..180.0) {
                UbicacionTarea(latitud, longitud)
            } else {
                null
            }
    }
}
