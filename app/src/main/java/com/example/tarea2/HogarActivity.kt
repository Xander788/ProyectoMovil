package com.example.tarea2

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class HogarActivity : AppCompatActivity() {
    private lateinit var repositorio: TareaRepositorio
    private lateinit var tabs: TabLayout
    private lateinit var lista: RecyclerView
    private lateinit var hogarAdapter: HogarAdapter
    private lateinit var vacio: TextView
    private lateinit var agregar: Button

    private val muestraGrupos get() = tabs.selectedTabPosition == 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hogar)
        NavegacionInferior.configurar(this, R.id.navHogar)

        repositorio = TareaRepositorio(this)
        tabs = findViewById(R.id.tabsHogar)
        lista = findViewById(R.id.rvHogar)
        vacio = findViewById(R.id.tvHogarVacio)
        agregar = findViewById(R.id.btnAgregarHogar)

        hogarAdapter = HogarAdapter { fila ->
            when (fila) {
                is FilaHogar.DeGrupo -> mostrarGrupo(fila.grupo)
                is FilaHogar.DeFamilia -> mostrarFamiliar(fila.familiar)
            }
        }
        lista.layoutManager = LinearLayoutManager(this)
        lista.adapter = hogarAdapter

        tabs.getTabAt(savedInstanceState?.getInt("pestana") ?: 0)?.select()
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = cargarRegistros()
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        agregar.setOnClickListener {
            if (muestraGrupos) mostrarFormularioGrupo() else mostrarFormularioFamiliar()
        }
    }

    override fun onResume() {
        super.onResume()
        cargarRegistros()
    }

    private fun cargarRegistros() {
        agregar.text = if (muestraGrupos) "Agregar grupo" else "Agregar familiar"
        try {
            val filas = if (muestraGrupos) {
                repositorio.obtenerGrupos().map { FilaHogar.DeGrupo(it) }
            } else {
                repositorio.obtenerFamiliares().map { FilaHogar.DeFamilia(it) }
            }
            hogarAdapter.submitList(filas)
            vacio.text = if (muestraGrupos) "Todavía no hay grupos. Agregá uno para empezar."
            else "Todavía no hay familiares registrados. Agregá a alguien para empezar."
            vacio.isVisible = filas.isEmpty()
        } catch (_: SQLiteException) {
            hogarAdapter.submitList(emptyList())
            vacio.text = "No se pudieron cargar los registros."
            vacio.isVisible = true
        }
    }

    private fun mostrarGrupo(grupo: Grupo) {
        val integrantes = try {
            repositorio.obtenerFamiliares().filter { it.grupoId == grupo.id }
        } catch (_: SQLiteException) {
            avisar("No se pudo consultar el grupo.")
            return
        }
        val detalle = buildString {
            if (grupo.descripcion.isNotBlank()) appendLine(grupo.descripcion).appendLine()
            if (integrantes.isEmpty()) append("Todavía no hay familiares en este grupo.")
            else append("Integrantes\n").append(integrantes.joinToString("\n") { it.nombre })
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(grupo.nombre)
            .setMessage(detalle)
            .setNegativeButton("Cerrar", null)
            .setNeutralButton("Eliminar") { _, _ ->
                confirmarEliminacion(
                    "Eliminar grupo",
                    "¿Eliminar «${grupo.nombre}»? Sus familiares quedarán sin grupo.",
                    "Grupo eliminado."
                ) { repositorio.eliminarGrupo(grupo.id) }
            }
            .setPositiveButton("Editar") { _, _ -> mostrarFormularioGrupo(grupo) }
            .show()
    }

    private fun mostrarFamiliar(familiar: Familiar) {
        val detalle = buildString {
            if (familiar.parentesco.isNotBlank()) appendLine(familiar.parentesco).appendLine()
            append(familiar.grupoNombre?.let { "Grupo · $it" } ?: "Sin grupo")
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(familiar.nombre)
            .setMessage(detalle)
            .setNegativeButton("Cerrar", null)
            .setNeutralButton("Eliminar") { _, _ ->
                confirmarEliminacion(
                    "Eliminar familiar",
                    "¿Eliminar a «${familiar.nombre}» de la familia?",
                    "Familiar eliminado."
                ) { repositorio.eliminarFamiliar(familiar.id) }
            }
            .setPositiveButton("Editar") { _, _ -> mostrarFormularioFamiliar(familiar) }
            .show()
    }

    private fun mostrarFormularioGrupo(grupo: Grupo? = null) {
        val vista = layoutInflater.inflate(R.layout.dialogo_campos, null)
        val campoExtra = vista.findViewById<TextInputLayout>(R.id.campoExtraModal)
        val extra = vista.findViewById<TextInputEditText>(R.id.etExtraModal)
        campoExtra.hint = "Descripción (opcional)"
        campoExtra.isVisible = true
        extra.setText(grupo?.descripcion)

        mostrarFormulario(
            vista = vista,
            titulo = if (grupo == null) "Agregar grupo" else "Editar grupo",
            nombreActual = grupo?.nombre,
            mensajeExito = if (grupo == null) "Grupo agregado." else "Grupo actualizado.",
            mensajeRestriccion = "Ya existe un grupo con ese nombre."
        ) { nombre ->
            repositorio.guardarGrupo(nombre, extra.text.toString(), grupo?.id ?: 0L)
        }
    }

    private fun mostrarFormularioFamiliar(familiar: Familiar? = null) {
        val gruposDisponibles = try {
            repositorio.obtenerGrupos()
        } catch (_: SQLiteException) {
            avisar("No se pudieron cargar los grupos.")
            return
        }
        val vista = layoutInflater.inflate(R.layout.dialogo_campos, null)
        val campoExtra = vista.findViewById<TextInputLayout>(R.id.campoExtraModal)
        val extra = vista.findViewById<TextInputEditText>(R.id.etExtraModal)
        campoExtra.hint = "Parentesco (opcional)"
        campoExtra.isVisible = true
        extra.setSingleLine(true)
        extra.setText(familiar?.parentesco)

        vista.findViewById<View>(R.id.contenedorGrupoModal).isVisible = true
        val selector = vista.findViewById<Spinner>(R.id.spGrupoModal)
        val opciones = listOf("Sin grupo") + gruposDisponibles.map { it.nombre }
        selector.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, opciones).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        selector.setSelection(gruposDisponibles.indexOfFirst { it.id == familiar?.grupoId } + 1)

        mostrarFormulario(
            vista = vista,
            titulo = if (familiar == null) "Agregar familiar" else "Editar familiar",
            nombreActual = familiar?.nombre,
            mensajeExito = if (familiar == null) "Familiar agregado." else "Familiar actualizado.",
            mensajeRestriccion = "El grupo seleccionado ya no está disponible. Elegí «Sin grupo»."
        ) { nombre ->
            val grupoId = gruposDisponibles.getOrNull(selector.selectedItemPosition - 1)?.id
            repositorio.guardarFamiliar(nombre, extra.text.toString(), grupoId, familiar?.id ?: 0L)
        }
    }

    private fun mostrarFormulario(
        vista: View,
        titulo: String,
        nombreActual: String?,
        mensajeExito: String,
        mensajeRestriccion: String,
        guardar: (String) -> Boolean
    ) {
        val campoNombre = vista.findViewById<TextInputLayout>(R.id.campoNombreModal)
        val entrada = vista.findViewById<TextInputEditText>(R.id.etNombreModal)
        entrada.setText(nombreActual)
        entrada.doAfterTextChanged { campoNombre.error = null }
        Dialogos.mostrarFormulario(this, titulo, vista) {
            val nombre = entrada.text.toString().trim()
            if (nombre.isEmpty()) {
                campoNombre.error = "Escribí un nombre."
                entrada.requestFocus()
                false
            } else {
                try {
                    val guardado = guardar(nombre)
                    cargarRegistros()
                    avisar(if (guardado) mensajeExito else "El registro ya no existe.")
                    true
                } catch (_: SQLiteConstraintException) {
                    campoNombre.error = mensajeRestriccion
                    false
                } catch (_: SQLiteException) {
                    campoNombre.error = "No se pudo guardar. Intentá de nuevo."
                    false
                }
            }
        }
    }

    private fun confirmarEliminacion(
        titulo: String,
        mensaje: String,
        mensajeExito: String,
        eliminar: () -> Boolean
    ) {
        val modal = MaterialAlertDialogBuilder(this)
            .setTitle(titulo)
            .setMessage(mensaje)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar") { _, _ ->
                try {
                    val eliminado = eliminar()
                    cargarRegistros()
                    avisar(if (eliminado) mensajeExito else "El registro ya no existe.")
                } catch (_: SQLiteException) {
                    avisar("No se pudo eliminar. Intentá de nuevo.")
                }
            }
            .show()
        modal.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
            .setTextColor(getColor(R.color.app_danger))
    }

    private fun avisar(mensaje: String) {
        Snackbar.make(lista, mensaje, Snackbar.LENGTH_SHORT)
            .setAnchorView(R.id.bottomNavigation)
            .show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("pestana", tabs.selectedTabPosition)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        repositorio.close()
        super.onDestroy()
    }
}
