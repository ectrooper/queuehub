package com.ljcf.queuehub

import android.app.Application
import com.ljcf.queuehub.data.CronetProvider
import com.ljcf.queuehub.notifications.FcmTopicManager
import com.ljcf.queuehub.notifications.NotificationHelper
import com.ljcf.queuehub.ui.components.clearCustomCardBitmapCache

class QueueHubApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Instalar Cronet al iniciar la app para que esté listo cuando se necesite
        CronetProvider.install(this)
        // Registrar canales de notificaciones (alertas + anuncios FCM) lo antes posible
        NotificationHelper(this).createNotificationChannels()
        // Sincronizar suscripciones a topics FCM (idioma, plataforma y debug)
        FcmTopicManager.syncSubscriptions(this)
        FcmTopicManager.logDebugTokenIfEnabled()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Liberar cachés de bitmaps en memoria cuando la UI se oculta o hay presión de RAM
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            clearCustomCardBitmapCache()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        clearCustomCardBitmapCache()
    }
}
