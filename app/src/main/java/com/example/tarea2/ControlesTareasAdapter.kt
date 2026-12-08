package com.example.tarea2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView

internal class ControlesTareasAdapter(
    consultaInicial: String,
    categoriaInicial: String,
    private val agregar: () -> Unit,
    private val volver: () -> Unit,
    private val actualizarFiltro: () -> Unit
) : RecyclerView.Adapter<ControlesTareasAdapter.Controles>() {

    var consulta: String = consultaInicial
        private set
    var categoria: String = categoriaInicial
        private set

    private var categorias = listOf(TODAS, categoriaInicial).distinct()
    private var mensaje: String? = "Cargando tareas…"
    private var controles: Controles? = null

    override fun getItemCount() = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Controles {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.encabezado_tareas, parent, false)
        return Controles(vista)
    }

    override fun onBindViewHolder(holder: Controles, position: Int) {
        holder.mostrarConsulta()
        holder.mostrarCategorias()
        holder.mostrarMensaje()
    }

    override fun onViewAttachedToWindow(holder: Controles) {
        super.onViewAttachedToWindow(holder)
        controles = holder
        holder.mostrarConsulta()
        holder.mostrarCategorias()
        holder.mostrarMensaje()
    }

    override fun onViewDetachedFromWindow(holder: Controles) {
        if (controles === holder) controles = null
        super.onViewDetachedFromWindow(holder)
    }

    fun actualizarCategorias(nuevas: List<String>) {
        val opciones = listOf(TODAS) + nuevas
        if (categorias == opciones) return
        categorias = opciones
        if (categoria !in opciones) categoria = TODAS
        controles?.mostrarCategorias()
    }

    fun mostrarEstado(texto: String?) {
        mensaje = texto
        controles?.mostrarMensaje()
    }

    inner class Controles(vista: View) : RecyclerView.ViewHolder(vista) {
        private val buscador = vista.findViewById<EditText>(R.id.etBuscar)
        private val selector = vista.findViewById<Spinner>(R.id.spFiltroCategoria)
        private val aviso = vista.findViewById<TextView>(R.id.tvSinResultados)

        init {
            vista.findViewById<Button>(R.id.btnAgregar).setOnClickListener { agregar() }
            vista.findViewById<ImageButton>(R.id.btnVolver).setOnClickListener { volver() }
            buscador.doAfterTextChanged {
                val texto = it.toString()
                if (texto != consulta) {
                    consulta = texto
                    actualizarFiltro()
                }
            }
        }

        fun mostrarConsulta() {
            if (buscador.text.toString() != consulta) buscador.setText(consulta)
        }

        fun mostrarCategorias() {
            selector.onItemSelectedListener = null
            selector.adapter = ArrayAdapter(
                itemView.context, android.R.layout.simple_spinner_item, categorias
            ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            selector.setSelection(categorias.indexOf(categoria).coerceAtLeast(0))
            selector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(padre: AdapterView<*>, vista: View?, indice: Int, id: Long) {
                    val nueva = padre.getItemAtPosition(indice) as? String ?: return
                    if (nueva != categoria) {
                        categoria = nueva
                        actualizarFiltro()
                    }
                }

                override fun onNothingSelected(padre: AdapterView<*>) = Unit
            }
        }

        fun mostrarMensaje() {
            aviso.text = mensaje
            aviso.isVisible = mensaje != null
        }
    }

    companion object {
        const val TODAS = "Todas"
    }
}
