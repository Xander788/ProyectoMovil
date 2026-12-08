package com.example.tarea2

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

// Centraliza SQLite para que las pantallas no tengan que escribir SQL.
class TareaRepositorio(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "tareas_hogar.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE tareas (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                descripcion TEXT NOT NULL,
                fecha TEXT NOT NULL,
                prioridad TEXT NOT NULL,
                categoria TEXT NOT NULL,
                foto_ruta TEXT
            )
        """.trimIndent())
        crearTablaCategorias(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Agrega categorías sin borrar las tareas de la versión anterior.
            crearTablaCategorias(db)
            db.execSQL("INSERT OR IGNORE INTO categorias (nombre) SELECT DISTINCT categoria FROM tareas")
        }
        if (oldVersion < 3 && newVersion >= 3) {
            db.execSQL("ALTER TABLE tareas ADD COLUMN foto_ruta TEXT")
        }
    }

    private fun crearTablaCategorias(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE categorias (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL COLLATE NOCASE UNIQUE
            )
        """.trimIndent())
        for (nombre in listOf("Limpieza", "Cocina", "Lavandería")) {
            val valores = ContentValues()
            valores.put("nombre", nombre)
            db.insertOrThrow("categorias", null, valores)
        }
    }

    fun obtenerCategorias(): List<String> {
        val categorias = mutableListOf<String>()
        readableDatabase.query("categorias", arrayOf("nombre"), null, null, null, null, "id").use { cursor ->
            while (cursor.moveToNext()) categorias.add(cursor.getString(0))
        }
        return categorias
    }

    fun agregarCategoria(nombre: String): Boolean {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty() || nombreLimpio.equals("Todas", ignoreCase = true)) return false
        if (obtenerCategorias().any { it.equals(nombreLimpio, ignoreCase = true) }) return false
        val valores = ContentValues()
        valores.put("nombre", nombreLimpio)
        return writableDatabase.insertWithOnConflict(
            "categorias", null, valores, SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }

    private fun valores(tarea: Tarea): ContentValues {
        return ContentValues().apply {
            put("nombre", tarea.nombre)
            put("descripcion", tarea.descripcion)
            put("fecha", tarea.fecha)
            put("prioridad", tarea.prioridad)
            put("categoria", tarea.categoria)
            put("foto_ruta", tarea.fotoRuta)
        }
    }

    fun agregarTarea(tarea: Tarea): Long {
        return writableDatabase.insertOrThrow("tareas", null, valores(tarea))
    }

    fun obtenerTareas(): List<Tarea> {
        val tareas = mutableListOf<Tarea>()
        readableDatabase.query("tareas", null, null, null, null, null, "id DESC").use { cursor ->
            while (cursor.moveToNext()) tareas.add(leerTarea(cursor))
        }
        return tareas
    }

    fun obtenerTarea(id: Long): Tarea? {
        // El signo ? recibe el identificador como parámetro.
        readableDatabase.query(
            "tareas", null, "id = ?", arrayOf(id.toString()), null, null, null
        ).use { cursor ->
            return if (cursor.moveToFirst()) leerTarea(cursor) else null
        }
    }

    fun actualizarTarea(tarea: Tarea): Boolean {
        return writableDatabase.update(
            "tareas", valores(tarea), "id = ?", arrayOf(tarea.id.toString())
        ) == 1
    }

    fun eliminarTarea(id: Long): Boolean {
        val fotoRuta = obtenerTarea(id)?.fotoRuta
        val eliminada = writableDatabase.delete("tareas", "id = ?", arrayOf(id.toString())) == 1
        if (eliminada) FotosTarea.eliminar(fotoRuta)
        return eliminada
    }

    private fun leerTarea(cursor: Cursor): Tarea {
        return Tarea(
            nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre")),
            descripcion = cursor.getString(cursor.getColumnIndexOrThrow("descripcion")),
            fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha")),
            prioridad = cursor.getString(cursor.getColumnIndexOrThrow("prioridad")),
            categoria = cursor.getString(cursor.getColumnIndexOrThrow("categoria")),
            id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
            fotoRuta = cursor.getString(cursor.getColumnIndexOrThrow("foto_ruta"))
        )
    }
}
