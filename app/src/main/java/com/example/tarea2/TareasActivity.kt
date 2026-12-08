package com.example.tarea2

import android.content.Intent
import android.database.sqlite.SQLiteException
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TareasActivity : AppCompatActivity() {
    private lateinit var tareasAdapter: TareaAdapter
    private lateinit var controles: ControlesTareasAdapter
    private var tareas: List<Tarea>? = null
    private var errorCarga = false
    private var carga: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tareas)
        NavegacionInferior.configurar(this, R.id.navTareas)

        tareasAdapter = TareaAdapter(lifecycleScope, ::abrirTarea)
        controles = ControlesTareasAdapter(
            consultaInicial = savedInstanceState?.getString("consulta").orEmpty(),
            categoriaInicial = savedInstanceState?.getString("categoria") ?: ControlesTareasAdapter.TODAS,
            agregar = { startActivity(Intent(this, MainActivity::class.java)) },
            volver = ::finish,
            actualizarFiltro = ::actualizarResultados
        )

        findViewById<RecyclerView>(R.id.rvTareas).apply {
            layoutManager = LinearLayoutManager(this@TareasActivity)
            adapter = ConcatAdapter(controles, tareasAdapter)
        }
    }

    override fun onResume() {
        super.onResume()
        cargarDesdeSQLite()
    }

    private fun cargarDesdeSQLite() {
        carga?.cancel()
        carga = lifecycleScope.launch {
            try {
                val (categorias, registros) = withContext(Dispatchers.IO) {
                    TareaRepositorio(applicationContext).use {
                        it.obtenerCategorias() to it.obtenerTareas()
                    }
                }
                errorCarga = false
                tareas = registros
                controles.actualizarCategorias(categorias)
            } catch (_: SQLiteException) {
                errorCarga = true
                tareas = null
            }
            actualizarResultados()
        }
    }

    private fun actualizarResultados() {
        val registros = tareas
        val consulta = controles.consulta.trim()
        val categoria = controles.categoria
        val resultados = registros.orEmpty().filter { tarea ->
            tarea.nombre.contains(consulta, ignoreCase = true) &&
                (categoria == ControlesTareasAdapter.TODAS || tarea.categoria == categoria)
        }

        controles.mostrarEstado(when {
            errorCarga -> "No se pudieron cargar las tareas."
            registros == null -> "Cargando tareas…"
            registros.isEmpty() -> "Todavía no tenés tareas. Agregá una para empezar."
            resultados.isEmpty() -> "Ningún resultado coincide con la búsqueda o el filtro."
            else -> null
        })
        tareasAdapter.submitList(resultados)
    }

    private fun abrirTarea(id: Long) {
        val detalle = Intent(this, DetalleActivity::class.java).putExtra("id_tarea", id)
        startActivity(detalle)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("consulta", controles.consulta)
        outState.putString("categoria", controles.categoria)
        super.onSaveInstanceState(outState)
    }
}
