package com.example.tarea2

import android.Manifest
import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.provider.Settings
import android.widget.TextView
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.io.File
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var repositorio: TareaRepositorio
    private var idTarea: Long = 0

    private lateinit var etNombre: EditText
    private lateinit var etDescripcion: EditText
    private lateinit var btnFecha: Button
    private lateinit var spPrioridad: Spinner
    private lateinit var spCategoriaTarea: Spinner
    private var fotoRuta: String? = null
    private var fotoOriginal: String? = null
    private var fotoPendiente: String? = null
    private var tareaGuardada = false

    private val solicitarCamara = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            abrirCamara()
        } else {
            Toast.makeText(this, "No se puede tomar la foto sin el permiso de cámara.", Toast.LENGTH_LONG).show()
            if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                AlertDialog.Builder(this)
                    .setTitle("Permiso de cámara")
                    .setMessage("Podés permitir el acceso a la cámara desde la configuración de la aplicación.")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Configuración") { _, _ ->
                        try {
                            startActivity(Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:$packageName")
                            ))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(this, "Abrí los permisos desde Ajustes del teléfono.", Toast.LENGTH_LONG).show()
                        }
                    }
                    .show()
            }
        }
    }

    private val tomarFoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { capturada ->
        val ruta = fotoPendiente
        fotoPendiente = null
        if (capturada && ruta != null && File(ruta).length() > 0 &&
            FotosTarea.mostrar(ruta, findViewById<ImageView>(R.id.imgFotoTarea))
        ) {
            if (fotoRuta != fotoOriginal) FotosTarea.eliminar(fotoRuta)
            fotoRuta = ruta
            mostrarFoto()
            Toast.makeText(this, "Fotografía capturada. Guardá la tarea para conservarla.", Toast.LENGTH_LONG).show()
        } else {
            FotosTarea.eliminar(ruta)
            mostrarFoto()
            val aviso = if (capturada) "No se pudo cargar la fotografía." else "Captura cancelada."
            Toast.makeText(this, aviso, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repositorio = TareaRepositorio(this)
        idTarea = intent.getLongExtra("id_tarea", 0)
        inicializarVistas()
        configurarSelectores()
        configurarBotones()
        if (idTarea != 0L) {
            findViewById<TextView>(R.id.tvTituloFormulario).text = "Editar tarea"
            if (savedInstanceState == null) cargarTarea()
        }
        if (savedInstanceState != null) {
            fotoRuta = savedInstanceState.getString("foto_ruta")
            fotoOriginal = savedInstanceState.getString("foto_original")
            fotoPendiente = savedInstanceState.getString("foto_pendiente")
        }
        mostrarFoto()
    }

    private fun inicializarVistas() {
        etNombre = findViewById(R.id.etNombre)
        etDescripcion = findViewById(R.id.etDescripcion)
        btnFecha = findViewById(R.id.btnFecha)
        spPrioridad = findViewById(R.id.spPrioridad)
        spCategoriaTarea = findViewById(R.id.spCategoriaTarea)
    }

    private fun configurarSelectores() {
        val prioridades = listOf("Seleccione una prioridad", "Alta", "Media", "Baja")
        configurarSelector(spPrioridad, prioridades)
        cargarCategorias()
    }

    private fun cargarCategorias(categoriaSeleccionada: String? = null) {
        try {
            val opciones = listOf("Seleccione una categoría") + repositorio.obtenerCategorias()
            configurarSelector(spCategoriaTarea, opciones)
            spCategoriaTarea.setSelection(opciones.indexOf(categoriaSeleccionada).coerceAtLeast(0))
        } catch (error: SQLiteException) {
            Toast.makeText(this, "No se pudieron cargar las categorías.", Toast.LENGTH_LONG).show()
        }
    }

    private fun mostrarNuevaCategoria() {
        val entrada = EditText(this)
        entrada.hint = "Ej. Jardinería"
        entrada.inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        entrada.setSingleLine(true)
        val dialogo = AlertDialog.Builder(this)
            .setTitle("Agregar categoría")
            .setView(entrada)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar", null)
            .create()

        // Validamos antes de cerrar el diálogo para que pueda corregirse el nombre.
        dialogo.setOnShowListener {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nombre = entrada.text.toString().trim()
                if (nombre.isEmpty()) {
                    entrada.error = "Escriba el nombre de la categoría."
                } else if (nombre.equals("Todas", ignoreCase = true)) {
                    entrada.error = "Use otro nombre; Todas se utiliza en el filtro."
                } else {
                    try {
                        if (repositorio.agregarCategoria(nombre)) {
                            cargarCategorias(nombre)
                            Toast.makeText(this, "Categoría agregada.", Toast.LENGTH_SHORT).show()
                            dialogo.dismiss()
                        } else {
                            entrada.error = "Esta categoría ya existe."
                        }
                    } catch (error: SQLiteException) {
                        entrada.error = "No se pudo guardar. Intente de nuevo."
                    }
                }
            }
        }
        dialogo.show()
    }

    private fun configurarSelector(selector: Spinner, opciones: List<String>) {
        val adaptador = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            opciones
        )

        adaptador.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        selector.adapter = adaptador
    }

    private fun configurarBotones() {
        val btnGuardar = findViewById<Button>(R.id.btnGuardar)
        val btnVerTareas = findViewById<Button>(R.id.btnVerTareas)

        findViewById<Button>(R.id.btnAgregarCategoria).setOnClickListener {
            mostrarNuevaCategoria()
        }

        findViewById<Button>(R.id.btnTomarFoto).setOnClickListener {
            if (!packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
                Toast.makeText(this, "Este dispositivo no tiene cámara disponible.", Toast.LENGTH_LONG).show()
            } else if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
            ) {
                abrirCamara()
            } else {
                solicitarCamara.launch(Manifest.permission.CAMERA)
            }
        }

        btnFecha.setOnClickListener {
            mostrarCalendario()
        }

        btnGuardar.setOnClickListener {
            guardarTarea()
        }

        btnVerTareas.setOnClickListener {
            finish()
        }
    }

    private fun mostrarCalendario() {
        val hoy = Calendar.getInstance()

        val calendario = DatePickerDialog(
            this,
            { _, anio, mes, dia ->
                btnFecha.text = String.format(
                    Locale.getDefault(),
                    "%02d/%02d/%04d",
                    dia,
                    mes + 1,
                    anio
                )
            },
            hoy.get(Calendar.YEAR),
            hoy.get(Calendar.MONTH),
            hoy.get(Calendar.DAY_OF_MONTH)
        )

        calendario.show()
    }

    private fun guardarTarea() {
        val nombre = etNombre.text.toString().trim()
        val descripcion = etDescripcion.text.toString().trim()
        val fecha = btnFecha.text.toString()

        if (nombre.isEmpty() || descripcion.isEmpty() || fecha.isEmpty()) {
            Toast.makeText(this, "Complete el nombre, la descripción y la fecha.", Toast.LENGTH_LONG).show()
            return
        }

        if (spPrioridad.selectedItemPosition <= 0) {
            Toast.makeText(this, "Seleccione una prioridad.", Toast.LENGTH_SHORT).show()
            return
        }

        if (spCategoriaTarea.selectedItemPosition <= 0) {
            Toast.makeText(this, "Seleccione una categoría.", Toast.LENGTH_SHORT).show()
            return
        }

        val prioridad = spPrioridad.selectedItem.toString()
        val categoria = spCategoriaTarea.selectedItem.toString()
        val tarea = Tarea(nombre, descripcion, fecha, prioridad, categoria, idTarea, fotoRuta)

        try {
            if (idTarea == 0L) {
                repositorio.agregarTarea(tarea)
            } else if (!repositorio.actualizarTarea(tarea)) {
                Toast.makeText(this, "La tarea ya no existe.", Toast.LENGTH_SHORT).show()
                return
            }
            tareaGuardada = true
            if (fotoOriginal != fotoRuta) FotosTarea.eliminar(fotoOriginal)
            Toast.makeText(this, "Tarea guardada correctamente.", Toast.LENGTH_SHORT).show()
            if (idTarea == 0L) {
                val intent = Intent(this, TareasActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(intent)
            }
            finish()
        } catch (error: SQLiteException) {
            Toast.makeText(this, "No se pudo guardar la tarea. Intente de nuevo.", Toast.LENGTH_LONG).show()
        }
    }

    private fun cargarTarea() {
        try {
            val tarea = repositorio.obtenerTarea(idTarea)
            if (tarea == null) {
                Toast.makeText(this, "La tarea ya no existe.", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            etNombre.setText(tarea.nombre)
            etDescripcion.setText(tarea.descripcion)
            btnFecha.text = tarea.fecha
            val prioridades = listOf("Seleccione una prioridad", "Alta", "Media", "Baja")
            spPrioridad.setSelection(prioridades.indexOf(tarea.prioridad).coerceAtLeast(0))
            cargarCategorias(tarea.categoria)
            fotoRuta = tarea.fotoRuta
            fotoOriginal = tarea.fotoRuta
        } catch (error: SQLiteException) {
            Toast.makeText(this, "No se pudo cargar la tarea.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun abrirCamara() {
        try {
            FotosTarea.eliminar(fotoPendiente)
            val ruta = FotosTarea.crearArchivo(this)
            fotoPendiente = ruta
            tomarFoto.launch(FotosTarea.obtenerUri(this, ruta))
        } catch (_: ActivityNotFoundException) {
            FotosTarea.eliminar(fotoPendiente)
            fotoPendiente = null
            Toast.makeText(this, "No hay una aplicación de cámara disponible.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            FotosTarea.eliminar(fotoPendiente)
            fotoPendiente = null
            Toast.makeText(this, "No se pudo abrir la cámara o preparar la fotografía.", Toast.LENGTH_LONG).show()
        }
    }

    private fun mostrarFoto() {
        val visible = FotosTarea.mostrar(fotoRuta, findViewById<ImageView>(R.id.imgFotoTarea))
        findViewById<TextView>(R.id.tvEstadoFoto).text = when {
            visible -> "Fotografía seleccionada. Se conservará al guardar la tarea."
            fotoRuta != null -> "No se pudo cargar la fotografía. Podés tomar otra."
            else -> "Todavía no has tomado una fotografía."
        }
        findViewById<Button>(R.id.btnTomarFoto).text =
            if (fotoRuta == null) "Tomar fotografía" else "Tomar otra fotografía"
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("foto_ruta", fotoRuta)
        outState.putString("foto_original", fotoOriginal)
        outState.putString("foto_pendiente", fotoPendiente)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        if (isFinishing && !tareaGuardada) {
            if (fotoRuta != fotoOriginal) FotosTarea.eliminar(fotoRuta)
            FotosTarea.eliminar(fotoPendiente)
        }
        repositorio.close()
        super.onDestroy()
    }
}
