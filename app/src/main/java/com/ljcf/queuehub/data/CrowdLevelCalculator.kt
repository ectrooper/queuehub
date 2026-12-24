package com.ljcf.queuehub.data

object CrowdLevelCalculator {

    /**
     * Calcula dinámicamente el nivel de afluencia basado en los tiempos de espera actuales.
     * 
     * Reglas:
     * 1. Solo atracciones abiertas.
     * 2. Promedio de las 10 atracciones con mayor tiempo de espera (Top 10).
     * 3. Si hay menos de 10, usa todas las abiertas.
     */
    fun calculate(allRides: List<Ride>): String {
        val openRides = allRides.filter { it.isOpen }
        if (openRides.isEmpty()) return "BAJA"

        // Nueva lógica: Promedio de las 10 atracciones con más tiempo de espera.
        // Esto evita sesgos por atracciones secundarias o cierres estacionales.
        val targetRides = openRides
            .sortedByDescending { it.waitTime }
            .take(10)

        val averageWait = if (targetRides.isNotEmpty()) {
            targetRides.sumOf { it.waitTime } / targetRides.size
        } else 0

        return when {
            averageWait < 10 -> "MUY BAJA"
            averageWait in 10..19 -> "BAJA"
            averageWait in 20..29 -> "MEDIA"
            averageWait in 30..44 -> "ALTA"
            averageWait in 45..59 -> "MUY ALTA"
            else -> "EXTREMA"
        }
    }
}
