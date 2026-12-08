package com.example.tarea2

import android.graphics.Bitmap
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TareaAdapter(
    private val scope: CoroutineScope,
    private val abrirTarea: (Long) -> Unit
) : ListAdapter<Tarea, TareaAdapter.TareaViewHolder>(Diferencias) {

    private val miniaturas = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TareaViewHolder {
        val fila = LayoutInflater.from(parent.context).inflate(R.layout.item_tarea, parent, false)
        return TareaViewHolder(fila)
    }

    override fun onBindViewHolder(holder: TareaViewHolder, position: Int) {
        holder.mostrar(getItem(position))
    }

    override fun onViewRecycled(holder: TareaViewHolder) {
        holder.limpiar()
        super.onViewRecycled(holder)
    }

    inner class TareaViewHolder(fila: View) : RecyclerView.ViewHolder(fila) {
        private val nombre = fila.findViewById<TextView>(R.id.tvFilaNombre)
        private val categoria = fila.findViewById<TextView>(R.id.tvFilaCategoria)
        private val fecha = fila.findViewById<TextView>(R.id.tvFilaFecha)
        private val prioridad = fila.findViewById<TextView>(R.id.tvFilaPrioridad)
        private val imagen = fila.findViewById<ImageView>(R.id.imgFilaTarea)
        private var carga: Job? = null

        fun mostrar(tarea: Tarea) {
            nombre.text = tarea.nombre
            categoria.text = tarea.categoria
            fecha.text = itemView.context.getString(R.string.fila_tarea_fecha, tarea.fecha)
            prioridad.text = itemView.context.getString(R.string.fila_tarea_prioridad, tarea.prioridad)
            itemView.setOnClickListener { abrirTarea(tarea.id) }

            limpiar()
            val ruta = tarea.fotoRuta?.takeIf(String::isNotBlank) ?: return
            val cacheada = miniaturas.get(ruta)
            if (cacheada != null) {
                mostrarFoto(cacheada)
                return
            }

            val limite = imagen.layoutParams.width * 2
            carga = scope.launch {
                val foto = withContext(Dispatchers.IO) { FotosTarea.decodificar(ruta, limite) }
                if (foto != null) {
                    miniaturas.put(ruta, foto)
                    mostrarFoto(foto)
                }
            }
        }

        fun limpiar() {
            carga?.cancel()
            carga = null
            imagen.scaleType = ImageView.ScaleType.CENTER_INSIDE
            imagen.setImageResource(R.drawable.ic_foto_tarea)
        }

        private fun mostrarFoto(foto: Bitmap) {
            imagen.scaleType = ImageView.ScaleType.CENTER_CROP
            imagen.setImageBitmap(foto)
        }
    }

    private object Diferencias : DiffUtil.ItemCallback<Tarea>() {
        override fun areItemsTheSame(anterior: Tarea, nueva: Tarea) = anterior.id == nueva.id
        override fun areContentsTheSame(anterior: Tarea, nueva: Tarea) = anterior == nueva
    }
}
