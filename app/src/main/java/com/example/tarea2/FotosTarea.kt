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
        val foto = decodificar(ruta, 1200) ?: return false
        imagen.setImageBitmap(foto)
        imagen.visibility = View.VISIBLE
        return true
    }

    internal fun decodificar(ruta: String, limite: Int): Bitmap? {
        return try {
            val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(ruta, opciones)
            if (opciones.outWidth <= 0 || opciones.outHeight <= 0) return null

            var escala = 1
            while (opciones.outWidth / escala > limite || opciones.outHeight / escala > limite) {
                escala *= 2
            }

            opciones.inJustDecodeBounds = false
            opciones.inSampleSize = escala
            val foto = BitmapFactory.decodeFile(ruta, opciones) ?: return null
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
            if (grados == 0f) foto else {
                val matriz = Matrix().apply { postRotate(grados) }
                Bitmap.createBitmap(foto, 0, 0, foto.width, foto.height, matriz, true)
            }
        } catch (_: Exception) {
            null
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
