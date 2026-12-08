package com.example.tarea2

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

// Centraliza SQLite para que las pantallas no tengan que escribir SQL.
class TareaRepositorio(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "tareas_hogar.db", null, 7) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        crearTablasHogar(db)
        db.execSQL("""
            CREATE TABLE tareas (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                descripcion TEXT NOT NULL,
                fecha TEXT NOT NULL,
                prioridad TEXT NOT NULL,
                categoria TEXT NOT NULL,
                foto_ruta TEXT,
                latitud REAL,
                longitud REAL,
                responsable_id INTEGER REFERENCES familiares(id) ON DELETE SET NULL,
                enlace_maps TEXT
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
        if (oldVersion < 4 && newVersion >= 4) {
            crearTablasHogar(db)
        }
        if (oldVersion < 5 && newVersion >= 5) {
            db.execSQL("ALTER TABLE tareas ADD COLUMN latitud REAL")
            db.execSQL("ALTER TABLE tareas ADD COLUMN longitud REAL")
        }
        if (oldVersion < 6 && newVersion >= 6) {
            db.execSQL("ALTER TABLE tareas ADD COLUMN responsable_id INTEGER REFERENCES familiares(id) ON DELETE SET NULL")
        }
        if (oldVersion < 7 && newVersion >= 7) {
            db.execSQL("ALTER TABLE tareas ADD COLUMN enlace_maps TEXT")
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

    private fun crearTablasHogar(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE grupos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                nombre_clave TEXT NOT NULL UNIQUE,
                descripcion TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE familiares (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                parentesco TEXT NOT NULL,
                grupo_id INTEGER REFERENCES grupos(id) ON DELETE SET NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX familiares_grupo ON familiares(grupo_id)")
    }

    fun obtenerGrupos(): List<Grupo> {
        val grupos = mutableListOf<Grupo>()
        readableDatabase.query(
            "grupos", arrayOf("id", "nombre", "descripcion"), null, null, null, null, "nombre_clave"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                grupos.add(Grupo(cursor.getLong(0), cursor.getString(1), cursor.getString(2)))
            }
        }
        return grupos
    }

    fun guardarGrupo(nombre: String, descripcion: String, id: Long = 0): Boolean {
        val nombreLimpio = nombre.trim()
        require(nombreLimpio.isNotEmpty())
        val valores = ContentValues().apply {
            put("nombre", nombreLimpio)
            put("nombre_clave", nombreLimpio.lowercase())
            put("descripcion", descripcion.trim())
        }
        val db = writableDatabase
        if (id == 0L) {
            db.insertOrThrow("grupos", null, valores)
            return true
        }
        return db.update("grupos", valores, "id = ?", arrayOf(id.toString())) == 1
    }

    fun eliminarGrupo(id: Long): Boolean =
        writableDatabase.delete("grupos", "id = ?", arrayOf(id.toString())) == 1

    fun obtenerFamiliares(): List<Familiar> {
        val familiares = mutableListOf<Familiar>()
        readableDatabase.rawQuery("""
            SELECT f.id, f.nombre, f.parentesco, f.grupo_id, g.nombre
            FROM familiares f LEFT JOIN grupos g ON g.id = f.grupo_id
            ORDER BY f.nombre COLLATE NOCASE, f.id
        """.trimIndent(), null).use { cursor ->
            while (cursor.moveToNext()) {
                familiares.add(Familiar(
                    id = cursor.getLong(0),
                    nombre = cursor.getString(1),
                    parentesco = cursor.getString(2),
                    grupoId = if (cursor.isNull(3)) null else cursor.getLong(3),
                    grupoNombre = cursor.getString(4)
                ))
            }
        }
        return familiares
    }

    fun guardarFamiliar(nombre: String, parentesco: String, grupoId: Long?, id: Long = 0): Boolean {
        val nombreLimpio = nombre.trim()
        require(nombreLimpio.isNotEmpty())
        val valores = ContentValues().apply {
            put("nombre", nombreLimpio)
            put("parentesco", parentesco.trim())
            if (grupoId == null) putNull("grupo_id") else put("grupo_id", grupoId)
        }
        val db = writableDatabase
        if (id == 0L) {
            db.insertOrThrow("familiares", null, valores)
            return true
        }
        return db.update("familiares", valores, "id = ?", arrayOf(id.toString())) == 1
    }

    fun eliminarFamiliar(id: Long): Boolean =
        writableDatabase.delete("familiares", "id = ?", arrayOf(id.toString())) == 1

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
            put("latitud", tarea.ubicacion?.latitud)
            put("longitud", tarea.ubicacion?.longitud)
            put("responsable_id", tarea.responsableId)
            put("enlace_maps", tarea.enlaceMaps)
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
        val indiceLatitud = cursor.getColumnIndexOrThrow("latitud")
        val indiceLongitud = cursor.getColumnIndexOrThrow("longitud")
        val ubicacion = if (cursor.isNull(indiceLatitud) || cursor.isNull(indiceLongitud)) {
            null
        } else {
            UbicacionTarea.desde(cursor.getDouble(indiceLatitud), cursor.getDouble(indiceLongitud))
        }
        val indiceResponsable = cursor.getColumnIndexOrThrow("responsable_id")
        return Tarea(
            nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre")),
            descripcion = cursor.getString(cursor.getColumnIndexOrThrow("descripcion")),
            fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha")),
            prioridad = cursor.getString(cursor.getColumnIndexOrThrow("prioridad")),
            categoria = cursor.getString(cursor.getColumnIndexOrThrow("categoria")),
            id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
            fotoRuta = cursor.getString(cursor.getColumnIndexOrThrow("foto_ruta")),
            ubicacion = ubicacion,
            responsableId = if (cursor.isNull(indiceResponsable)) null else cursor.getLong(indiceResponsable),
            enlaceMaps = cursor.getString(cursor.getColumnIndexOrThrow("enlace_maps"))
        )
    }
}
