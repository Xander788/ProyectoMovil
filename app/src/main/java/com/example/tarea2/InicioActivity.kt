package com.example.tarea2

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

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

        val entrada = EditText(this).apply {
            hint = "Tu nombre"
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_CAP_WORDS
            filters = arrayOf(InputFilter.LengthFilter(40))
            setSingleLine(true)
            setText(nombreActual)
            setSelection(text.length)
        }

        val dialogo = AlertDialog.Builder(this)
            .setTitle("¿Cómo te llamás?")
            .setMessage("Usaremos tu nombre para personalizar el inicio.")
            .setView(entrada)
            .setCancelable(false)
            .setPositiveButton("Guardar", null)
            .apply {
                if (nombreActual.isNotBlank()) {
                    setNegativeButton("Cancelar", null)
                }
            }
            .create()

        dialogo.setOnShowListener {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    val nombre = entrada.text.toString().trim()

                    if (nombre.isEmpty()) {
                        entrada.error = "Escribí tu nombre."
                    } else {
                        preferencias.edit()
                            .putString("nombre", nombre)
                            .apply()

                        mostrarBienvenida(nombre)
                        dialogo.dismiss()
                    }
                }
        }

        dialogo.show()
    }
}