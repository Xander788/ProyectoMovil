package com.example.tarea2

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.view.View
import android.widget.ImageView
import androidx.core.content.FileProvider
import java.io.File

object FotosTarea {

    fun crearArchivo(context: Context): String {
        val carpeta = File(context.filesDir, "fotos_tareas")
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw java.io.IOException("No se pudo crear la carpeta de fotografías")
        }
        return File.createTempFile("tarea_", ".jpg", carpeta).absolutePath
    }

    fun obtenerUri(context: Context, ruta: String): Uri {
        return FileProvider.getUriForFile(
            context,
            context.packageName + ".fileprovider",
            File(ruta)
        )
    }

    fun mostrar(ruta: String?, imagen: ImageView): Boolean {
        imagen.setImageDrawable(null)
        imagen.visibility = View.GONE
        if (ruta.isNullOrBlank()) return false

        try {
            val opciones = BitmapFactory.Options()
            opciones.inJustDecodeBounds = true
            BitmapFactory.decodeFile(ruta, opciones)

            var escala = 1
            while (opciones.outWidth / escala > 1200 || opciones.outHeight / escala > 1200) {
                escala *= 2
            }

            opciones.inJustDecodeBounds = false
            opciones.inSampleSize = escala
            var foto = BitmapFactory.decodeFile(ruta, opciones) ?: return false
            val orientacion = ExifInterface(ruta).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val grados = when (orientacion) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (grados != 0f) {
                val matriz = Matrix()
                matriz.postRotate(grados)
                foto = Bitmap.createBitmap(foto, 0, 0, foto.width, foto.height, matriz, true)
            }
            imagen.setImageBitmap(foto)
            imagen.visibility = View.VISIBLE
            return true
        } catch (_: Exception) {
            return false
        }
    }

    fun eliminar(ruta: String?) {
        if (!ruta.isNullOrBlank()) {
            try {
                File(ruta).delete()
            } catch (_: Exception) {
            }
        }
    }
}
