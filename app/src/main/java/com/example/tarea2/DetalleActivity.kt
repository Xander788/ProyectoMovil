package com.example.tarea2

import android.content.Intent
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class DetalleActivity : AppCompatActivity() {
    private lateinit var repositorio: TareaRepositorio
    private var idTarea: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle)
        repositorio = TareaRepositorio(this)
        idTarea = intent.getLongExtra("id_tarea", 0)

        findViewById<Button>(R.id.btnEditar).setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("id_tarea", idTarea)
            startActivity(intent)
        }
        findViewById<Button>(R.id.btnEliminar).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Eliminar tarea")
                .setMessage("¿Desea eliminar esta tarea? Esta acción no se puede deshacer.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar") { _, _ -> eliminarTarea() }
                .show()
        }
        findViewById<Button>(R.id.btnRegresar).setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        // Vuelve a consultar el registro para mostrar los cambios de la edición.
        try {
            val tarea = repositorio.obtenerTarea(idTarea)
            if (tarea == null) {
                Toast.makeText(this, "La tarea ya no existe.", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            findViewById<TextView>(R.id.tvNombre).text = tarea.nombre
            findViewById<TextView>(R.id.tvDescripcion).text = tarea.descripcion
            findViewById<TextView>(R.id.tvFecha).text = "Fecha límite: " + tarea.fecha
            findViewById<TextView>(R.id.tvPrioridad).text = "Prioridad: " + tarea.prioridad
            findViewById<TextView>(R.id.tvCategoria).text = "Categoría: " + tarea.categoria
            val fotoVisible = FotosTarea.mostrar(
                tarea.fotoRuta,
                findViewById<ImageView>(R.id.imgFotoDetalle)
            )
            val estadoFoto = findViewById<TextView>(R.id.tvEstadoFotoDetalle)
            estadoFoto.visibility = if (fotoVisible) View.GONE else View.VISIBLE
            estadoFoto.text = if (tarea.fotoRuta == null) {
                "Esta tarea no tiene fotografía."
            } else {
                "No se pudo cargar la fotografía. Podés tomar otra al editar."
            }
        } catch (error: SQLiteException) {
            Toast.makeText(this, "No se pudo consultar la tarea.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun eliminarTarea() {
        try {
            if (repositorio.eliminarTarea(idTarea)) {
                Toast.makeText(this, "Tarea eliminada correctamente.", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "La tarea ya no existe.", Toast.LENGTH_SHORT).show()
                finish()
            }
        } catch (error: SQLiteException) {
            Toast.makeText(this, "No se pudo eliminar la tarea. Intente de nuevo.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        repositorio.close()
        super.onDestroy()
    }
}
