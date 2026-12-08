package com.example.tarea2

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.net.URISyntaxException

object GoogleMapsTarea {
    const val EXTRA_ENLACE = "enlace_maps"
    private val enlaces = Regex("""https://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private val identificador = Regex("/[A-Za-z0-9_-]+/?")

    fun extraerEnlace(texto: CharSequence?): String? {
        if (texto == null || texto.length > 8192) return null
        return enlaces.findAll(texto).mapNotNull {
            validarEnlace(it.value.trimEnd('.', ',', ')'))
        }.firstOrNull()
    }

    private fun validarEnlace(enlace: String): String? {
        val uri = try {
            URI(enlace)
        } catch (_: URISyntaxException) {
            return null
        }
        if (!uri.scheme.equals("https", ignoreCase = true) ||
            uri.rawUserInfo != null || uri.port != -1) return null

        val ruta = uri.rawPath.orEmpty()
        val admitido = when (uri.host?.lowercase()) {
            "maps.app.goo.gl" -> identificador.matches(ruta)
            "goo.gl" -> ruta.startsWith("/maps/") && identificador.matches(ruta.removePrefix("/maps"))
            "google.com", "www.google.com", "maps.google.com" ->
                ruta == "/maps" || ruta.startsWith("/maps/") || (uri.host == "maps.google.com" && ruta == "/")
            else -> false
        }
        return enlace.takeIf { admitido }
    }

    fun abrir(contexto: Context, ubicacion: UbicacionTarea? = null, enlace: String? = null): Boolean {
        val enlaceValidado = enlace?.let(::validarEnlace)
        val coordenadas = ubicacion?.let { "${it.latitud},${it.longitud}" }
        val destino = enlaceValidado ?: coordenadas?.let { "geo:$it?q=$it" } ?: "geo:0,0"
        try {
            contexto.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(destino)).setPackage("com.google.android.apps.maps")
            )
            return true
        } catch (_: ActivityNotFoundException) {
            val web = enlaceValidado ?: coordenadas?.let {
                "https://www.google.com/maps/search/?api=1&query=${Uri.encode(it)}"
            } ?: "https://www.google.com/maps/"
            return try {
                contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(web)))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }
}
