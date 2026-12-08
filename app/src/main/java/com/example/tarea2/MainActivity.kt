package com.example.tarea2

import android.Manifest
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.io.File
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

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
    private var fechaOriginal: String? = null
    private lateinit var tvErrorFecha: TextView
    private lateinit var capturaUbicacion: CapturaUbicacion
    private var ubicacion: UbicacionTarea? = null
    private var buscandoUbicacion = false
    private var responsableId: Long? = null

    private var enlaceMaps: String? = null

    private val solicitarPermisosUbicacion = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        if (permisos.values.any { it }) {
            capturarUbicacion()
        } else {
            val aviso = "Permití el acceso a la ubicación para adjuntarla a la tarea."
            mostrarUbicacion(aviso)
            if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) &&
                !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
            ) {
                mostrarAjustesUbicacion(
                    "Permiso de ubicación",
                    "Podés habilitar el permiso de ubicación en la configuración de la aplicación.",
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                )
            }
        }
    }

    private val solicitarCamara = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            abrirCamara()
        } else {
            Toast.makeText(this, "No se puede tomar la foto sin el permiso de cámara.", Toast.LENGTH_LONG).show()
            if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                MaterialAlertDialogBuilder(this)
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
        capturaUbicacion = CapturaUbicacion(this)
        idTarea = intent.getLongExtra("id_tarea", 0)
        inicializarVistas()
        configurarSelectores()
        configurarBotones()
        if (idTarea != 0L) {
            findViewById<TextView>(R.id.tvTituloFormulario).text = "Editar tarea"
            if (savedInstanceState == null) cargarTarea()
        }
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey("latitud") && savedInstanceState.containsKey("longitud")) {
                ubicacion = UbicacionTarea.desde(
                    savedInstanceState.getDouble("latitud"), savedInstanceState.getDouble("longitud")
                )
            }
            enlaceMaps = savedInstanceState.getString(GoogleMapsTarea.EXTRA_ENLACE)
            responsableId = savedInstanceState.getLong("responsable_id").takeIf { it != 0L }
            fechaOriginal = savedInstanceState.getString("fecha_original")
            fotoRuta = savedInstanceState.getString("foto_ruta")
            fotoOriginal = savedInstanceState.getString("foto_original")
            fotoPendiente = savedInstanceState.getString("foto_pendiente")
        }
        mostrarResponsable()
        mostrarFoto()
        mostrarUbicacion()
        if (savedInstanceState == null) recibirEnlaceMaps(intent)
        // Este tag siempre corresponde al selector de una sola fecha.
        @Suppress("UNCHECKED_CAST")
        val calendarioRestaurado =
            supportFragmentManager.findFragmentByTag(TAG_CALENDARIO) as? MaterialDatePicker<Long>
        calendarioRestaurado?.let(::escucharFecha)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val enlace = GoogleMapsTarea.extraerEnlace(intent.getStringExtra(GoogleMapsTarea.EXTRA_ENLACE)) ?: return
        setIntent(Intent(this.intent).putExtra(GoogleMapsTarea.EXTRA_ENLACE, enlace))
        adjuntarEnlaceMaps(enlace)
    }

    private fun recibirEnlaceMaps(intent: Intent) {
        GoogleMapsTarea.extraerEnlace(intent.getStringExtra(GoogleMapsTarea.EXTRA_ENLACE))
            ?.let(::adjuntarEnlaceMaps)
    }

    private fun adjuntarEnlaceMaps(enlace: String) {
        if (buscandoUbicacion) detenerCapturaUbicacion()
        ubicacion = null
        enlaceMaps = enlace
        mostrarUbicacion("Guardá la tarea para adjuntar el lugar de Google Maps.")
    }

    private fun pegarEnlaceMaps() {
        val vista = layoutInflater.inflate(R.layout.dialogo_campos, null)
        val campo = vista.findViewById<TextInputLayout>(R.id.campoNombreModal)
        val entrada = vista.findViewById<TextInputEditText>(R.id.etNombreModal)
        campo.hint = "Enlace de Google Maps"
        entrada.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        entrada.doAfterTextChanged { campo.error = null }
        Dialogos.mostrarFormulario(this, "Adjuntar enlace de Google Maps", vista) {
            val enlace = GoogleMapsTarea.extraerEnlace(entrada.text)
            if (enlace == null) {
                campo.error = "Pegá el enlace de un lugar compartido desde Google Maps."
                false
            } else {
                adjuntarEnlaceMaps(enlace)
                true
            }
        }
    }

    private fun inicializarVistas() {
        etNombre = findViewById(R.id.etNombre)
        etDescripcion = findViewById(R.id.etDescripcion)
        btnFecha = findViewById(R.id.btnFecha)
        tvErrorFecha = findViewById(R.id.tvErrorFecha)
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

    private fun mostrarResponsable() {
        val responsable = responsableId?.let { id ->
            try {
                repositorio.obtenerFamiliares().find { it.id == id }?.etiqueta()
            } catch (_: SQLiteException) {
                "Responsable asignado"
            }
        }
        findViewById<Button>(R.id.btnResponsable).text = responsable ?: "Sin asignar"
    }

    private fun elegirResponsable() {
        val integrantes = try {
            repositorio.obtenerFamiliares().filter { it.grupoId != null || it.id == responsableId }
        } catch (_: SQLiteException) {
            Toast.makeText(this, "No se pudieron cargar los integrantes.", Toast.LENGTH_LONG).show()
            return
        }
        if (integrantes.isEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Asignar responsable")
                .setMessage("Añadí integrantes a un grupo desde Hogar para poder asignarles tareas.")
                .setPositiveButton("Aceptar", null)
                .show()
            return
        }
        val opciones = listOf("Sin asignar") + integrantes.map(Familiar::etiqueta)
        MaterialAlertDialogBuilder(this)
            .setTitle("Asignar responsable")
            .setSingleChoiceItems(
                opciones.toTypedArray(),
                integrantes.indexOfFirst { it.id == responsableId } + 1
            ) { dialogo, posicion ->
                responsableId = integrantes.getOrNull(posicion - 1)?.id
                mostrarResponsable()
                dialogo.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarNuevaCategoria() {
        val vista = layoutInflater.inflate(R.layout.dialogo_campos, null)
        val campo = vista.findViewById<TextInputLayout>(R.id.campoNombreModal)
        val entrada = vista.findViewById<TextInputEditText>(R.id.etNombreModal)
        campo.hint = "Ej. Jardinería"
        entrada.doAfterTextChanged { campo.error = null }

        Dialogos.mostrarFormulario(this, "Agregar categoría", vista) {
            val nombre = entrada.text.toString().trim()
            when {
                nombre.isEmpty() -> {
                    campo.error = "Escribí el nombre de la categoría."
                    false
                }
                nombre.equals("Todas", ignoreCase = true) -> {
                    campo.error = "«Todas» está reservado para el filtro."
                    false
                }
                else -> {
                    try {
                        if (repositorio.agregarCategoria(nombre)) {
                            cargarCategorias(nombre)
                            Toast.makeText(this, "Categoría agregada.", Toast.LENGTH_SHORT).show()
                            true
                        } else {
                            campo.error = "Esta categoría ya existe."
                            false
                        }
                    } catch (_: SQLiteException) {
                        campo.error = "No se pudo guardar. Intentá de nuevo."
                        false
                    }
                }
            }
        }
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

        findViewById<Button>(R.id.btnResponsable).setOnClickListener { elegirResponsable() }
        findViewById<Button>(R.id.btnElegirUbicacion).setOnClickListener {
            if (buscandoUbicacion) detenerCapturaUbicacion()
            mostrarUbicacion("Marcá un punto en Google Maps y elegí Compartir → Adjuntar ubicación a tarea.")
            if (!GoogleMapsTarea.abrir(this)) mostrarUbicacion("No se pudo abrir Google Maps.")
        }
        findViewById<Button>(R.id.btnPegarEnlaceMaps).setOnClickListener { pegarEnlaceMaps() }

        findViewById<Button>(R.id.btnUsarUbicacion).setOnClickListener {
            if (buscandoUbicacion) {
                detenerCapturaUbicacion()
            } else if (tienePermisoUbicacion(Manifest.permission.ACCESS_FINE_LOCATION) ||
                tienePermisoUbicacion(Manifest.permission.ACCESS_COARSE_LOCATION)
            ) {
                capturarUbicacion()
            } else {
                solicitarPermisosUbicacion.launch(arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ))
            }
        }

        findViewById<Button>(R.id.btnQuitarUbicacion).setOnClickListener {
            ubicacion = null
            enlaceMaps = null
            mostrarUbicacion("Guardá la tarea para aplicar el cambio.")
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
        if (supportFragmentManager.findFragmentByTag(TAG_CALENDARIO) != null) return
        val hoy = FechaLimite.hoy()
        val fecha = FechaLimite.leer(btnFecha.text.toString())?.takeIf { it >= hoy } ?: hoy
        val limites = CalendarConstraints.Builder()
            .setStart(hoy)
            .setEnd(checkNotNull(FechaLimite.leer("31/12/9999")))
            .setOpenAt(fecha)
            .setValidator(DateValidatorPointForward.from(hoy))
            .build()
        val calendario = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Elegir fecha límite")
            .setCalendarConstraints(limites)
            .setSelection(fecha)
            .setPositiveButtonText("Aceptar")
            .setNegativeButtonText("Cancelar")
            .build()

        escucharFecha(calendario)
        calendario.showNow(supportFragmentManager, TAG_CALENDARIO)
    }

    private fun escucharFecha(calendario: MaterialDatePicker<Long>) {
        calendario.addOnPositiveButtonClickListener { fecha ->
            btnFecha.text = FechaLimite.formatear(fecha)
            mostrarErrorFecha(null)
        }
    }

    private fun mostrarErrorFecha(mensaje: String?) {
        tvErrorFecha.text = mensaje
        tvErrorFecha.isVisible = mensaje != null
    }

    private fun guardarTarea() {
        val nombre = etNombre.text.toString().trim()
        val descripcion = etDescripcion.text.toString().trim()
        val fecha = btnFecha.text.toString()

        val errorFecha = FechaLimite.validar(fecha, fechaOriginal, FechaLimite.hoy())
        mostrarErrorFecha(errorFecha)

        if (nombre.isEmpty() || descripcion.isEmpty()) {
            Toast.makeText(this, "Complete el nombre y la descripción.", Toast.LENGTH_LONG).show()
            return
        }
        if (errorFecha != null) {
            btnFecha.requestFocus()
            btnFecha.requestRectangleOnScreen(android.graphics.Rect(0, 0, btnFecha.width, btnFecha.height))
            Toast.makeText(this, errorFecha, Toast.LENGTH_SHORT).show()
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
        val tarea = Tarea(
            nombre, descripcion, fecha, prioridad, categoria, idTarea, fotoRuta, ubicacion, responsableId, enlaceMaps
        )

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
            fechaOriginal = tarea.fecha
            val prioridades = listOf("Seleccione una prioridad", "Alta", "Media", "Baja")
            spPrioridad.setSelection(prioridades.indexOf(tarea.prioridad).coerceAtLeast(0))
            cargarCategorias(tarea.categoria)
            fotoRuta = tarea.fotoRuta
            fotoOriginal = tarea.fotoRuta
            ubicacion = tarea.ubicacion
            enlaceMaps = tarea.enlaceMaps
            responsableId = tarea.responsableId
        } catch (error: SQLiteException) {
            Toast.makeText(this, "No se pudo cargar la tarea.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun tienePermisoUbicacion(permiso: String): Boolean =
        ContextCompat.checkSelfPermission(this, permiso) == PackageManager.PERMISSION_GRANTED

    private fun capturarUbicacion() {
        val precisa = tienePermisoUbicacion(Manifest.permission.ACCESS_FINE_LOCATION)
        val aproximada = tienePermisoUbicacion(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!precisa && !aproximada) {
            mostrarUbicacion("La aplicación necesita permiso de ubicación.")
            return
        }
        if (!capturaUbicacion.estaActivada()) {
            mostrarUbicacion("La ubicación del dispositivo está desactivada.")
            mostrarAjustesUbicacion(
                "Activar ubicación",
                "Activá la ubicación en Ajustes y luego volvé a intentar.",
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            )
            return
        }

        buscandoUbicacion = true
        mostrarUbicacion("Buscando la ubicación del dispositivo…")
        try {
            capturaUbicacion.obtener(precisa, ::recibirUbicacion)
        } catch (_: SecurityException) {
            capturaUbicacion.cancelar()
            buscandoUbicacion = false
            mostrarUbicacion("La aplicación necesita permiso de ubicación.")
        }
    }

    private fun recibirUbicacion(resultado: UbicacionTarea?) {
        buscandoUbicacion = false
        if (resultado == null) {
            mostrarUbicacion("No se pudo obtener la ubicación. Intentá de nuevo.")
        } else {
            ubicacion = resultado
            enlaceMaps = null
            mostrarUbicacion("Guardá la tarea para adjuntar esta ubicación.")
        }
    }

    private fun detenerCapturaUbicacion() {
        capturaUbicacion.cancelar()
        buscandoUbicacion = false
        mostrarUbicacion()
    }

    private fun mostrarUbicacion(aviso: String? = null) {
        findViewById<TextView>(R.id.tvUbicacionTarea).text =
            if (enlaceMaps != null) "Lugar de Google Maps adjunto." else ubicacion?.texto() ?: "Sin ubicación adjunta."
        findViewById<TextView>(R.id.tvEstadoUbicacion).apply {
            text = aviso
            isVisible = aviso != null
        }
        findViewById<Button>(R.id.btnUsarUbicacion).text =
            if (buscandoUbicacion) "Cancelar búsqueda" else "Usar mi ubicación actual"
        findViewById<Button>(R.id.btnQuitarUbicacion).isVisible = (ubicacion != null || enlaceMaps != null) && !buscandoUbicacion
        findViewById<Button>(R.id.btnGuardar).isEnabled = !buscandoUbicacion
    }

    private fun mostrarAjustesUbicacion(titulo: String, mensaje: String, ajustes: Intent) {
        MaterialAlertDialogBuilder(this)
            .setTitle(titulo)
            .setMessage(mensaje)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Abrir ajustes") { _, _ ->
                try {
                    startActivity(ajustes)
                } catch (_: ActivityNotFoundException) {
                    mostrarUbicacion("Abrí Ajustes del dispositivo para revisar la ubicación.")
                }
            }
            .show()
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
        ubicacion?.let {
            outState.putDouble("latitud", it.latitud)
            outState.putDouble("longitud", it.longitud)
        }
        outState.putString(GoogleMapsTarea.EXTRA_ENLACE, enlaceMaps)
        responsableId?.let { outState.putLong("responsable_id", it) }
        outState.putString("fecha_original", fechaOriginal)
        outState.putString("foto_ruta", fotoRuta)
        outState.putString("foto_original", fotoOriginal)
        outState.putString("foto_pendiente", fotoPendiente)
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        if (buscandoUbicacion) detenerCapturaUbicacion()
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing && !tareaGuardada) {
            if (fotoRuta != fotoOriginal) FotosTarea.eliminar(fotoRuta)
            FotosTarea.eliminar(fotoPendiente)
        }
        repositorio.close()
        super.onDestroy()
    }

    private companion object {
        const val TAG_CALENDARIO = "calendario_fecha_limite"
    }
}
