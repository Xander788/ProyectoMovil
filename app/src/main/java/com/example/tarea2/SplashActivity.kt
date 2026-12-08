package com.example.tarea2

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val abrirInicio = Runnable {
        startActivity(Intent(this, InicioActivity::class.java))
        finish() // Impide volver a la presentación con el botón Atrás.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        handler.postDelayed(abrirInicio, 1200)
    }

    override fun onDestroy() {
        handler.removeCallbacks(abrirInicio)
        super.onDestroy()
    }
}
