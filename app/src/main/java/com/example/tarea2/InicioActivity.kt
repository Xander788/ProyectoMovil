package com.example.tarea2

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class InicioActivity : AppCompatActivity() {

    private lateinit var tvBienvenida: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inicio)

        tvBienvenida = findViewById(R.id.tvBienvenida)

        NavegacionInferior.configurar(this, R.id.navInicio)

        findViewById<Button>(R.id.btnConsultar).setOnClickListener {
            startActivity(Intent(this, TareasActivity::class.java))
        }

        findViewById<Button>(R.id.btnNueva).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        val preferencias = getSharedPreferences("perfil", MODE_PRIVATE)
        val nombre = preferencias.getString("nombre", "").orEmpty()

        if (nombre.isBlank()) {
            pedirNombre()
        } else {
            mostrarBienvenida(nombre)
        }

        tvBienvenida.setOnClickListener {
            pedirNombre()
        }
    }

    private fun mostrarBienvenida(nombre: String) {
        tvBienvenida.text = "¡Hola, $nombre!"
    }

    private fun pedirNombre() {
        val preferencias = getSharedPreferences("perfil", MODE_PRIVATE)
        val nombreActual = preferencias.getString("nombre", "").orEmpty()

        val vista = layoutInflater.inflate(R.layout.dialogo_campos, null)
        val campo = vista.findViewById<TextInputLayout>(R.id.campoNombreModal)
        val entrada = vista.findViewById<TextInputEditText>(R.id.etNombreModal)
        campo.hint = "Tu nombre"
        entrada.filters = arrayOf(InputFilter.LengthFilter(40))
        entrada.setText(nombreActual)
        entrada.setSelection(entrada.text?.length ?: 0)
        entrada.doAfterTextChanged { campo.error = null }

        Dialogos.mostrarFormulario(
            this, "¿Cómo te llamás?", vista, cancelable = nombreActual.isNotBlank()
        ) {
            val nombre = entrada.text.toString().trim()
            if (nombre.isEmpty()) {
                campo.error = "Escribí tu nombre."
                false
            } else {
                preferencias.edit().putString("nombre", nombre).apply()
                mostrarBienvenida(nombre)
                true
            }
        }
    }
}
