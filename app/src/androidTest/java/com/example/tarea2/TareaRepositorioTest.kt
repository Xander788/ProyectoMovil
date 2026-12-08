package com.example.tarea2

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TareaRepositorioTest {
    @Test
    fun crudYConservacionDeDatos() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var repositorio = TareaRepositorio(context)
        var id = 0L
        var otroId = 0L
        try {
            val tarea = Tarea("Prueba SQLite", "Descripción de prueba", "17/11/2026", "Alta", "Cocina")
            id = repositorio.agregarTarea(tarea)
            otroId = repositorio.agregarTarea(tarea.copy(nombre = "Otra tarea"))
            assertTrue(id > 0)
            assertTrue(id != otroId)

            // Cierra la conexión y abre otra para comprobar que los datos siguen en el archivo.
            repositorio.close()
            repositorio = TareaRepositorio(context)
            assertEquals(tarea.copy(id = id), repositorio.obtenerTarea(id))
            assertTrue(repositorio.obtenerTareas().any { it.id == id })

            assertTrue(repositorio.actualizarTarea(tarea.copy(id = id, nombre = "Tarea editada")))
            assertEquals("Tarea editada", repositorio.obtenerTarea(id)?.nombre)
            assertEquals(1, repositorio.obtenerTareas().count { it.id == id })
            assertEquals("Otra tarea", repositorio.obtenerTarea(otroId)?.nombre)

            assertTrue(repositorio.eliminarTarea(id))
            assertNull(repositorio.obtenerTarea(id))
            assertNotNull(repositorio.obtenerTarea(otroId))
            assertFalse(repositorio.eliminarTarea(id))
        } finally {
            if (id > 0) repositorio.eliminarTarea(id)
            if (otroId > 0) repositorio.eliminarTarea(otroId)
            repositorio.close()
        }
    }
    @Test
    fun categoriasPersistenYRechazanDuplicados() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var repositorio = TareaRepositorio(context)
        val nombre = "Categoria prueba " + System.currentTimeMillis()
        try {
            assertFalse(repositorio.agregarCategoria("   "))
            assertFalse(repositorio.agregarCategoria("Todas"))
            assertTrue(repositorio.agregarCategoria("  " + nombre + "  "))
            assertFalse(repositorio.agregarCategoria(nombre.uppercase()))
            repositorio.close()
            repositorio = TareaRepositorio(context)
            assertTrue(repositorio.obtenerCategorias().contains(nombre))
        } finally {
            repositorio.writableDatabase.delete("categorias", "nombre = ?", arrayOf(nombre))
            repositorio.close()
        }
    }

    @Test
    fun migracionConservaLasTareasAnteriores() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repositorio = TareaRepositorio(context)
        // Base temporal en memoria: no modifica los datos del usuario.
        val db = android.database.sqlite.SQLiteDatabase.create(null)
        try {
            db.execSQL("CREATE TABLE tareas (id INTEGER PRIMARY KEY, nombre TEXT, categoria TEXT)")
            db.execSQL("INSERT INTO tareas VALUES (7, 'Regar plantas', 'Jardineria')")
            repositorio.onUpgrade(db, 1, 2)
            db.rawQuery("SELECT nombre FROM tareas WHERE id = 7", null).use {
                assertTrue(it.moveToFirst())
                assertEquals("Regar plantas", it.getString(0))
            }
            db.rawQuery("SELECT nombre FROM categorias WHERE nombre = 'Jardineria'", null).use {
                assertTrue(it.moveToFirst())
            }
        } finally {
            db.close()
            repositorio.close()
        }
    }

}
