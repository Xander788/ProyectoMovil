package com.example.tarea2

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

// Navegación compartida entre las secciones principales.
object NavegacionInferior {
    fun configurar(activity: AppCompatActivity, seleccion: Int) {
        val barra = activity.findViewById<BottomNavigationView>(R.id.bottomNavigation)
        barra.selectedItemId = seleccion
        barra.setOnItemSelectedListener { item ->
            if (item.itemId == seleccion) {
                true
            } else {
                val destino = when (item.itemId) {
                    R.id.navInicio -> InicioActivity::class.java
                    R.id.navTareas -> TareasActivity::class.java
                    R.id.navHogar -> HogarActivity::class.java
                    else -> null
                }
                if (destino == null) {
                    false
                } else {
                    val intent = Intent(activity, destino)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    activity.startActivity(intent)
                    // La pantalla de origen conserva su sección al volver con Atrás.
                    false
                }
            }
        }
    }
}
