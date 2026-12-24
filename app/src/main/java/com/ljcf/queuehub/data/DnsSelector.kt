package com.ljcf.queuehub.data

import androidx.annotation.Keep
import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Implementación de resolución DNS en cascada para evitar puntos únicos de fallo
 * ante bloqueos de red o caídas de proveedores específicos.
 */
@Keep
class FallbackDns(private val providers: List<Dns>) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        var lastException: Exception? = null
        
        for (provider in providers) {
            try {
                val addresses = provider.lookup(hostname)
                if (addresses.isNotEmpty()) {
                    return addresses
                }
            } catch (e: Exception) {
                lastException = e
                // Continuar intentando con el siguiente proveedor de la lista
            }
        }
        
        // Si los proveedores personalizados fallan (o la lista está vacía),
        // intentamos con el DNS del sistema como último recurso.
        return try {
            Dns.SYSTEM.lookup(hostname)
        } catch (_: Exception) {
            val errorMsg = "No se pudo resolver el host '$hostname' tras intentar con ${providers.size} proveedores DNS y el sistema."
            throw UnknownHostException(errorMsg).apply {
                initCause(lastException)
            }
        }
    }
}
