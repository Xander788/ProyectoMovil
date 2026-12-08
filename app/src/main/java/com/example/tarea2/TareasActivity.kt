package com.example.tarea2

import android.os.Bundle
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.widget.Button
import android.widget.Toast
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import android.widget.ImageButton
class TareasActivity : AppCompatActivity() {

    private lateinit var repositorio: TareaRepositorio
    private var tareasVisibles = listOf<Tarea>()

    private lateinit var etBuscar: EditText
    private lateinit var spFiltroCategoria: Spinner
    private lateinit var lvTareas: ListView
    private lateinit var tvSinResultados: TextView
    private lateinit var adaptadorResultados: ArrayAdapter<String>

    private val todasLasCategorias = "Todas"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tareas)
        NavegacionInferior.configurar(this, R.id.navTareas)

        repositorio = TareaRepositorio(this)
        inicializarVistas()
        configurarSelectorCategoria()
        configurarLista()
        configurarEventos()
        actualizarResultados()
    }

    private fun inicializarVistas() {
        etBuscar = findViewById(R.id.etBuscar)
        spFiltroCategoria = findViewById(R.id.spFiltroCategoria)
        lvTareas = findViewById(R.id.lvTareas)
        tvSinResultados = findViewById(R.id.tvSinResultados)
    }

    private fun configurarSelectorCategoria() {
        val seleccionAnterior = spFiltroCategoria.selectedItem?.toString()
        val opciones = try {
            listOf(todasLasCategorias) + repositorio.obtenerCategorias()
        } catch (error: SQLiteException) {
            Toast.makeText(this, "No se pudieron cargar las categorías.", Toast.LENGTH_LONG).show()
            listOf(todasLasCategorias)
        }

        val adaptadorCategorias = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            opciones
        )

        adaptadorCategorias.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spFiltroCategoria.adapter = adaptadorCategorias
        spFiltroCategoria.setSelection(opciones.indexOf(seleccionAnterior).coerceAtLeast(0))
    }

    private fun configurarLista() {
        adaptadorResultados = ArrayAdapter(
            this,
            R.layout.item_tarea
        )
        lvTareas.adapter = adaptadorResultados
    }

    private fun configurarEventos() {
        findViewById<Button>(R.id.btnAgregar).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
        lvTareas.setOnItemClickListener { _, _, position, _ ->
            val intent = Intent(this, DetalleActivity::class.java)
            intent.putExtra("id_tarea", tareasVisibles[position].id)
            startActivity(intent)
        }
        val btnVolver = findViewById<ImageButton>(R.id.btnVolver)

        btnVolver.setOnClickListener {
            finish()
        }
        etBuscar.doAfterTextChanged {
            actualizarResultados()
        }

        spFiltroCategoria.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    actualizarResultados()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    actualizarResultados()
                }
            }
    }

    private fun actualizarResultados() {
        val textoBuscado = etBuscar.text.toString().trim()
        val categoriaElegida = spFiltroCategoria.selectedItem?.toString()
            ?: todasLasCategorias

        val tareas = try {
            repositorio.obtenerTareas()
        } catch (error: SQLiteException) {
            Toast.makeText(this, "No se pudieron consultar las tareas.", Toast.LENGTH_LONG).show()
            emptyList()
        }
        val resultados = tareas.filter { tarea ->
            val coincideNombre = tarea.nombre.contains(textoBuscado, ignoreCase = true)
            val coincideCategoria = categoriaElegida == todasLasCategorias ||
                    tarea.categoria == categoriaElegida

            coincideNombre && coincideCategoria
        }

        tareasVisibles = resultados
        val filas = resultados.map { tarea ->
            "${tarea.nombre}\n${tarea.categoria} · Fecha: ${tarea.fecha}"
        }

        adaptadorResultados.clear()
        adaptadorResultados.addAll(filas)

        if (resultados.isEmpty()) {
            tvSinResultados.visibility = View.VISIBLE
        } else {
            tvSinResultados.visibility = View.GONE
        }
    }
    // Consulta SQLite al volver de agregar, editar o eliminar.
    override fun onResume() {
        super.onResume()
        configurarSelectorCategoria()
        actualizarResultados()
    }

    override fun onDestroy() {
        repositorio.close()
        super.onDestroy()
    }

}