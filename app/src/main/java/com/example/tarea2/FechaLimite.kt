package com.example.tarea2

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

object FechaLimite {
    private val utc = TimeZone.getTimeZone("UTC")
    private val patron = Regex("[\\p{Nd}]{2}/[\\p{Nd}]{2}/[\\p{Nd}]{4}")

    // El calendario del diálogo representa cada día como medianoche UTC.
    fun hoy(): Long {
        val local = Calendar.getInstance()
        return fechaUtc(
            local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun leer(texto: String): Long? {
        if (!patron.matches(texto)) return null
        val (dia, mes, anio) = texto.split('/').map { it.toIntOrNull() ?: return null }
        return try {
            fechaUtc(anio, mes - 1, dia)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun formatear(fecha: Long): String {
        return SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply {
            timeZone = utc
        }.format(Date(fecha))
    }

    fun validar(texto: String, original: String?, hoy: Long): String? {
        if (texto.isBlank()) return "Elegí una fecha límite."
        val fecha = leer(texto) ?: return "Elegí una fecha válida."
        if (fecha < hoy && fecha != original?.let(::leer)) {
            return "La fecha límite debe ser hoy o una fecha futura."
        }
        return null
    }

    private fun fechaUtc(anio: Int, mes: Int, dia: Int): Long {
        return GregorianCalendar(utc, Locale.ROOT).apply {
            clear()
            isLenient = false
            set(anio, mes, dia)
        }.timeInMillis
    }
}
