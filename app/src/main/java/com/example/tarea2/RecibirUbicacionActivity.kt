package com.example.tarea2

import android.app.Activity
import android.content.Intent
import android.os.BadParcelableException
import android.os.Bundle
import android.widget.Toast

class RecibirUbicacionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val enlace = try {
            if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
                GoogleMapsTarea.extraerEnlace(intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
            } else {
                null
            }
        } catch (_: BadParcelableException) {
            null
        }
        if (enlace == null) {
            Toast.makeText(this, "Compartí un lugar o una chincheta desde Google Maps.", Toast.LENGTH_LONG).show()
        } else {
            startActivity(Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(GoogleMapsTarea.EXTRA_ENLACE, enlace)
            })
        }
        finish()
    }
}
