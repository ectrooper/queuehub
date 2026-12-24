package com.ljcf.queuehub.data

import android.content.Context
import android.util.Log

object LongTextProvider {
    fun getParkHistory(
        context: Context,
        park: ThemePark,
        language: AppLanguage
    ): String {
        // Formato esperado: hist_pw_es.txt
        val fileName = "texts/history/hist_${park.id}_${language.code}.txt"
        return try {
            context.assets.open(fileName).bufferedReader().use { it.readText() }.trim()
        } catch (e: Exception) {
            Log.e("LongTextProvider", "Error reading history file: $fileName", e)
            // Fallback: Si no existe el idioma, intentar con español o inglés
            if (language != AppLanguage.ES) {
                try {
                    val fallbackName = "texts/history/hist_${park.id}_es.txt"
                    context.assets.open(fallbackName).bufferedReader().use { it.readText() }.trim()
                } catch (_: Exception) {
                    ""
                }
            } else {
                ""
            }
        }
    }

    fun hasParkHistory(
        context: Context,
        park: ThemePark,
        language: AppLanguage
    ): Boolean {
        val fileName = "texts/history/hist_${park.id}_${language.code}.txt"
        val exists = try {
            context.assets.open(fileName).use { true }
        } catch (_: Exception) {
            false
        }

        if (exists) return true

        // Fallback check: si no existe el idioma, intentar con español
        if (language != AppLanguage.ES) {
            val fallbackName = "texts/history/hist_${park.id}_es.txt"
            return try {
                context.assets.open(fallbackName).use { true }
            } catch (_: Exception) {
                false
            }
        }

        return false
    }

    private fun tryReadAsset(context: Context, path: String): String? {
        return try {
            val raw = context.assets.open(path).bufferedReader().use { it.readText() }.trim().takeIf { it.isNotEmpty() } ?: return null
            var processed = raw.replace("</br>", "<br/>").replace("<br>", "<br/>")
            if (!processed.contains("<br/>")) {
                processed = processed.replace("\r\n", "\n").replace("\n", "<br/>")
            }
            processed
        } catch (_: Exception) {
            null
        }
    }

    fun getParkAccessibilitySummary(
        context: Context,
        park: ThemePark,
        language: AppLanguage
    ): String {
        val ids = if (park == ThemePark.WARNER) listOf(park.id, "pw") else listOf(park.id)

        for (id in ids) {
            val text = tryReadAsset(context, "texts/accessibility/acc_sum_${id}_${language.code}.txt")
            if (text != null) return text
        }

        if (language != AppLanguage.ES) {
            for (id in ids) {
                val text = tryReadAsset(context, "texts/accessibility/acc_sum_${id}_es.txt")
                if (text != null) return text
            }
        }

        return ""
    }

    fun getParkAccessibilityExtended(
        context: Context,
        park: ThemePark,
        language: AppLanguage
    ): String {
        val ids = if (park == ThemePark.WARNER) listOf(park.id, "pw") else listOf(park.id)

        for (id in ids) {
            val text = tryReadAsset(context, "texts/accessibility/acc_ext_${id}_${language.code}.txt")
            if (text != null) return text
        }

        if (language != AppLanguage.ES) {
            for (id in ids) {
                val text = tryReadAsset(context, "texts/accessibility/acc_ext_${id}_es.txt")
                if (text != null) return text
            }
        }

        return ""
    }
}
