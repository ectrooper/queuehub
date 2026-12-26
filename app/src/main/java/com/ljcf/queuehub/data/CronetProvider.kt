package com.ljcf.queuehub.data

import android.content.Context
import android.util.Log
import com.google.android.gms.net.CronetProviderInstaller
import org.chromium.net.CronetEngine
import java.io.File

/**
 * Proveedor de motor Cronet para habilitar HTTP/3 (QUIC) como fallback ante bloqueos de red.
 * Utiliza la versión de Google Play Services para evitar aumentar el tamaño de la app.
 */
object CronetProvider {
    private const val TAG = "CronetProvider"
    private var cronetEngine: CronetEngine? = null

    /**
     * Instala el proveedor de Cronet de Google Play Services de forma asíncrona.
     */
    fun install(context: Context) {
        CronetProviderInstaller.installProvider(context).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Log.d(TAG, "Cronet instalado con éxito desde Play Services")
                initializeEngine(context)
            } else {
                Log.e(TAG, "Fallo al instalar Cronet", task.exception)
            }
        }
    }

    private fun initializeEngine(context: Context) {
        try {
            val cacheDir = File(context.cacheDir, "cronet_cache")
            if (!cacheDir.exists()) cacheDir.mkdir()

            cronetEngine = CronetEngine.Builder(context)
                .enableQuic(true)
                .enableHttp2(true)
                .addQuicHint("api.themeparks.wiki", 443, 443)
                .addQuicHint("queue-times.com", 443, 443)
                .addQuicHint("firestore.googleapis.com", 443, 443)
                .addQuicHint("maps.googleapis.com", 443, 443)
                .setStoragePath(cacheDir.absolutePath)
                .enableHttpCache(CronetEngine.Builder.HTTP_CACHE_DISK, 10 * 1024 * 1024L) // 10MB caché
                .build()
            
            Log.d(TAG, "CronetEngine inicializado con soporte HTTP/3")
        } catch (e: Exception) {
            Log.e(TAG, "Error al inicializar CronetEngine", e)
        }
    }

    fun getEngine(): CronetEngine? = cronetEngine
}
