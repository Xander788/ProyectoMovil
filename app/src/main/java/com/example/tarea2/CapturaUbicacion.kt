package com.example.tarea2

import android.Manifest
import android.content.Context
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

class CapturaUbicacion(context: Context) {
    private val gestor = context.getSystemService(LocationManager::class.java)
    private val ejecutor = ContextCompat.getMainExecutor(context)
    private val temporizador = Handler(Looper.getMainLooper())
    private var solicitud: CancellationSignal? = null
    private var vencimiento: Runnable? = null

    fun estaActivada(): Boolean = gestor?.let(LocationManagerCompat::isLocationEnabled) == true

    @RequiresPermission(anyOf = [
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ])
    fun obtener(permisoPreciso: Boolean, entregar: (UbicacionTarea?) -> Unit) {
        cancelar()
        val manager = gestor
        if (manager == null) {
            entregar(null)
            return
        }
        val disponibles = manager.allProviders
        val proveedores = listOfNotNull(
            LocationManager.GPS_PROVIDER.takeIf { permisoPreciso },
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationManager.FUSED_PROVIDER else null,
            LocationManager.NETWORK_PROVIDER
        ).filter { proveedor -> proveedor in disponibles && manager.isProviderEnabled(proveedor) }
        consultar(manager, proveedores.iterator(), entregar)
    }

    @RequiresPermission(anyOf = [
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ])
    private fun consultar(
        manager: LocationManager,
        proveedores: Iterator<String>,
        entregar: (UbicacionTarea?) -> Unit
    ) {
        if (!proveedores.hasNext()) {
            entregar(null)
            return
        }
        val proveedor = proveedores.next()
        val actual = CancellationSignal()
        solicitud = actual
        val intentarSiguiente = Runnable {
            if (solicitud === actual) {
                cancelar()
                consultar(manager, proveedores, entregar)
            }
        }
        vencimiento = intentarSiguiente
        temporizador.postDelayed(
            intentarSiguiente, if (proveedor == LocationManager.GPS_PROVIDER) 18_000L else 6_000L
        )

        try {
            LocationManagerCompat.getCurrentLocation(manager, proveedor, actual, ejecutor) { lectura ->
                if (solicitud === actual) {
                    val ubicacion = lectura?.let { UbicacionTarea.desde(it.latitude, it.longitude) }
                    if (ubicacion == null) {
                        intentarSiguiente.run()
                    } else {
                        cancelar()
                        entregar(ubicacion)
                    }
                }
            }
        } catch (_: IllegalArgumentException) {
            intentarSiguiente.run()
        } catch (_: SecurityException) {
            cancelar()
            entregar(null)
        }
    }

    fun cancelar() {
        vencimiento?.let(temporizador::removeCallbacks)
        vencimiento = null
        val anterior = solicitud
        solicitud = null
        anterior?.cancel()
    }
}
