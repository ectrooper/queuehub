package com.ljcf.queuehub.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.ljcf.queuehub.MainActivity
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.CountdownCalculator
import com.ljcf.queuehub.data.TranslationProvider
import com.ljcf.queuehub.data.TripCountdownEvent
import com.ljcf.queuehub.data.TripCountdownRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Estado resuelto del evento vinculado a una instancia concreta del widget 2×2.
 */
sealed class ResolvedWidgetEvent {
    data class Active(val event: TripCountdownEvent) : ResolvedWidgetEvent()
    data class Deleted(val missingEventId: String) : ResolvedWidgetEvent()
    data object Unconfigured : ResolvedWidgetEvent()
}

fun resolveWidgetEvent(
    selectedEventId: String?,
    events: List<TripCountdownEvent>
): ResolvedWidgetEvent {
    if (selectedEventId.isNullOrBlank()) return ResolvedWidgetEvent.Unconfigured
    val match = events.find { it.id == selectedEventId }
    return if (match != null) {
        ResolvedWidgetEvent.Active(match)
    } else {
        ResolvedWidgetEvent.Deleted(selectedEventId)
    }
}

/**
 * Widget 2×2 de pantalla de inicio para «Días para....».
 * Renderiza 1 único Bitmap optimizado (cumpliendo el límite 6 * W * H de Android 17)
 * con paridad visual 1:1 respecto a TripCountdownCard2x2 y fallback sin bitmaps en error.
 */
class TripCountdownWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = try {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        } catch (_: Exception) {
            AppWidgetManager.INVALID_APPWIDGET_ID
        }

        val targetSizePx = resolveTargetWidgetPx(context, appWidgetId)
        val targetW = targetSizePx.first
        val targetH = targetSizePx.second

        // Caché de 1 sola entrada por sesión activa de Glance para evitar decodificaciones duplicadas
        var lastKey: String? = null
        var lastRender: Pair<Bitmap, ResolvedWidgetEvent>? = null

        fun renderForState(eventId: String?, revision: Long): Pair<Bitmap, ResolvedWidgetEvent> {
            val lang = AppLanguage.getSelectedLanguage(context)
            val todayIso = CountdownCalculator.todayIso()
            val cacheKey = "$eventId|$revision|$todayIso|${lang.code}|$targetW|$targetH"
            val cached = lastRender
            if (lastKey == cacheKey && cached != null && !cached.first.isRecycled) {
                return cached
            }

            val events = TripCountdownRepository.loadEventsStatic(context)
            val resolved = resolveWidgetEvent(eventId, events)
            val bitmap = when (resolved) {
                is ResolvedWidgetEvent.Active -> TripCountdownWidgetRenderer.renderEventCard(
                    context = context,
                    event = resolved.event,
                    lang = lang,
                    targetWidthPx = targetW,
                    targetHeightPx = targetH
                )
                is ResolvedWidgetEvent.Deleted -> TripCountdownWidgetRenderer.renderPlaceholderCard(
                    context = context,
                    lang = lang,
                    isDeletedEvent = true,
                    targetWidthPx = targetW,
                    targetHeightPx = targetH
                )
                ResolvedWidgetEvent.Unconfigured -> TripCountdownWidgetRenderer.renderPlaceholderCard(
                    context = context,
                    lang = lang,
                    isDeletedEvent = false,
                    targetWidthPx = targetW,
                    targetHeightPx = targetH
                )
            }
            lastKey = cacheKey
            val result = bitmap to resolved
            lastRender = result
            return result
        }

        // Precalentar los datos iniciales en Dispatchers.IO antes de proporcionar contenido
        withContext(Dispatchers.IO) {
            TripCountdownRepository.loadEventsStatic(context)
        }
        val initialLang = AppLanguage.getSelectedLanguage(context)
        val openCountdownsIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.ljcf.queuehub.ACTION_OPEN_COUNTDOWNS_$appWidgetId"
            putExtra(TripCountdownWidgetUpdater.EXTRA_OPEN_COUNTDOWNS, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val reconfigureIntent = Intent(context, TripCountdownWidgetConfigActivity::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            val prefs = currentState<Preferences>()
            val selectedEventId = prefs[TripCountdownWidgetUpdater.KEY_EVENT_ID]
            val revision = prefs[TripCountdownWidgetUpdater.KEY_REVISION] ?: 0L
            val todayIso = CountdownCalculator.todayIso()

            val rendered = remember(selectedEventId, revision, todayIso) {
                renderForState(selectedEventId, revision)
            }
            val cardBitmap = rendered.first
            val resolved = rendered.second

            val contentDescription = when (resolved) {
                is ResolvedWidgetEvent.Active -> resolved.event.resolveDisplayName(
                    TranslationProvider.translate("COUNTDOWN_CUSTOM_PARK_OPTION", initialLang)
                )
                is ResolvedWidgetEvent.Deleted ->
                    TranslationProvider.translate("COUNTDOWN_WIDGET_DELETED_TITLE", initialLang)
                ResolvedWidgetEvent.Unconfigured ->
                    TranslationProvider.translate("COUNTDOWN_TITLE", initialLang)
            }

            // Si el evento está activo, abrir Queue Hub directamente en «Días para....».
            // Si fue eliminado o no está configurado, abrir el selector de evento del widget.
            val clickIntent = if (resolved is ResolvedWidgetEvent.Active || appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                openCountdownsIntent
            } else {
                reconfigureIntent
            }

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .clickable(actionStartActivity(clickIntent)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(cardBitmap),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                )
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        try {
            val lang = AppLanguage.getSelectedLanguage(context)
            val fallbackViews = RemoteViews(context.packageName, R.layout.trip_countdown_widget_fallback).apply {
                setTextViewText(
                    R.id.countdown_fallback_title,
                    TranslationProvider.translate("COUNTDOWN_TITLE", lang)
                )
                setTextViewText(
                    R.id.countdown_fallback_subtitle,
                    TranslationProvider.translate("COUNTDOWN_WIDGET_EMPTY_SUBTITLE", lang)
                )
                val openIntent = Intent(context, MainActivity::class.java).apply {
                    putExtra(TripCountdownWidgetUpdater.EXTRA_OPEN_COUNTDOWNS, true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    appWidgetId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.countdown_fallback_root, pendingIntent)
            }
            AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallbackViews)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun resolveTargetWidgetPx(context: Context, appWidgetId: Int): Pair<Int, Int> {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val defaultSidePx = (180f * density).roundToInt()
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return defaultSidePx to defaultSidePx
        }
        return try {
            val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
            val maxWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
            val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val maxHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)

            val widthDp = maxOf(maxWidthDp, minWidthDp).takeIf { it > 0 } ?: 180
            val heightDp = maxOf(maxHeightDp, minHeightDp).takeIf { it > 0 } ?: 180
            (widthDp * density).roundToInt() to (heightDp * density).roundToInt()
        } catch (_: Exception) {
            defaultSidePx to defaultSidePx
        }
    }
}
