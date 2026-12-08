package com.example.tarea2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

internal sealed interface FilaHogar {
    val id: Long
    val titulo: String
    val subtitulo: String

    data class DeGrupo(val grupo: Grupo) : FilaHogar {
        override val id = grupo.id
        override val titulo = grupo.nombre
        override val subtitulo = grupo.descripcion
    }

    data class DeFamilia(val familiar: Familiar) : FilaHogar {
        override val id = familiar.id
        override val titulo = familiar.nombre
        override val subtitulo = listOfNotNull(
            familiar.parentesco.takeIf(String::isNotBlank), familiar.grupoNombre
        ).joinToString(" · ")
    }
}

internal class HogarAdapter(private val abrir: (FilaHogar) -> Unit) :
    ListAdapter<FilaHogar, HogarAdapter.HogarViewHolder>(Diferencias) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HogarViewHolder {
        val fila = LayoutInflater.from(parent.context).inflate(R.layout.item_hogar, parent, false)
        return HogarViewHolder(fila)
    }

    override fun onBindViewHolder(holder: HogarViewHolder, position: Int) {
        val fila = getItem(position)
        holder.mostrar(fila)
        holder.itemView.setOnClickListener { abrir(fila) }
    }

    class HogarViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        private val titulo = vista.findViewById<TextView>(R.id.tvHogarTitulo)
        private val subtitulo = vista.findViewById<TextView>(R.id.tvHogarSubtitulo)

        fun mostrar(fila: FilaHogar) {
            titulo.text = fila.titulo
            subtitulo.text = fila.subtitulo
            subtitulo.isVisible = fila.subtitulo.isNotBlank()
        }
    }

    private object Diferencias : DiffUtil.ItemCallback<FilaHogar>() {
        override fun areItemsTheSame(anterior: FilaHogar, nueva: FilaHogar) =
            anterior::class == nueva::class && anterior.id == nueva.id

        override fun areContentsTheSame(anterior: FilaHogar, nueva: FilaHogar) = anterior == nueva
    }
}
