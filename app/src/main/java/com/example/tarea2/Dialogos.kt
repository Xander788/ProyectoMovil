package com.example.tarea2

import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object Dialogos {
    fun mostrarFormulario(
        activity: AppCompatActivity,
        titulo: String,
        contenido: View,
        cancelable: Boolean = true,
        guardar: () -> Boolean
    ) {
        val modal = MaterialAlertDialogBuilder(activity)
            .setTitle(titulo)
            .setView(contenido)
            .setCancelable(cancelable)
            .setPositiveButton("Guardar", null)
            .apply {
                if (cancelable) setNegativeButton("Cancelar", null)
            }
            .create()

        modal.setOnShowListener {
            modal.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (guardar()) modal.dismiss()
            }
        }
        modal.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        modal.show()
    }
}
