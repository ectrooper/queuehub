package com.ljcf.weather.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ljcf.weather.api.AirQualityResponse
import com.ljcf.weather.api.FullWeatherResponse
import com.ljcf.weather.api.OpenMeteoWeatherApi
import com.ljcf.weather.ui.map.MapMode
import com.ljcf.weather.ui.map.WeatherMapPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

enum class WeatherMetric {
    SENSACION, UV, VIENTO, HUMEDAD, AQI, PRESION, ROCIO, POLEN
}

data class WeatherUiState(
    val isLoading: Boolean = false,
    val weather: FullWeatherResponse? = null,
    val airQuality: AirQualityResponse? = null,
    val precipitationGrid: List<List<WeatherMapPoint>> = emptyList(), // Index 0-9 para las 10 horas
    val cloudGrid: List<List<WeatherMapPoint>> = emptyList(), // Index 0-9 para las 10 horas
    val mapMode: MapMode = MapMode.RAIN,
    val selectedHourIndex: Float = 9f, // Última hora por defecto
    val selectedDayIndex: Int? = null, // Día seleccionado para el desglose horario
    val selectedMetric: WeatherMetric? = null, // Métrica seleccionada para desglose horario
    val error: String? = null
)

class WeatherViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    private val api = retrofit.create(OpenMeteoWeatherApi::class.java)

    private val airQualityRetrofit = Retrofit.Builder()
        .baseUrl("https://air-quality-api.open-meteo.com/")
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    private val airQualityApi = airQualityRetrofit.create(OpenMeteoWeatherApi::class.java)

    fun loadWeather(lat: Double, lon: Double) {
        // Reseteamos el estado para que cada vez que se abra sea una experiencia limpia
        _uiState.value = WeatherUiState(isLoading = true)
        
        viewModelScope.launch {
            try {
                // Generamos rejilla 9x9 (81 puntos) con paso de 0.45 (~50km) para cobertura regional (~400km)
                // Aumentado el paso para captar frentes climáticos en mayor aproximación.
                val gridLats = mutableListOf<Double>()
                val gridLons = mutableListOf<Double>()
                val gridPoints = mutableListOf<Pair<Double, Double>>()
                
                for (i in -4..4) {
                    for (j in -4..4) {
                        val pLat = lat + i * 0.45
                        val pLon = lon + j * 0.45
                        gridLats.add(pLat)
                        gridLons.add(pLon)
                        gridPoints.add(pLat to pLon)
                    }
                }

                val latQuery = gridLats.joinToString(",") { it.toString() }
                val lonQuery = gridLons.joinToString(",") { it.toString() }

                val responses = api.getFullWeather(latQuery, lonQuery)
                val air = airQualityApi.getAirQuality(lat, lon)
                
                var weather = responses.getOrNull(40) ?: responses.first()

                val currentTime = weather.current?.time
                val allTimes = weather.hourly?.time ?: emptyList()
                
                val currentIndex = if (currentTime != null) {
                    val currentHourPrefix = currentTime.take(13)
                    allTimes.indexOfFirst { it.startsWith(currentHourPrefix) }
                } else -1

                // Fallback para UV Index si viene nulo en current pero existe en hourly
                if (weather.current?.uvIndex == null && currentIndex != -1) {
                    val hourlyUv = weather.hourly?.uvIndex?.getOrNull(currentIndex)
                    if (hourlyUv != null) {
                        weather = weather.copy(
                            current = weather.current?.copy(uvIndex = hourlyUv)
                        )
                    }
                }
                
                // Construimos las rejillas de 10 horas con DATOS REALES
                val grids = List(10) { hourOffset ->
                    val hourIdx = if (currentIndex != -1) {
                        (currentIndex - 9 + hourOffset).coerceIn(0, allTimes.size - 1)
                    } else hourOffset
                    
                    val rainPoints = mutableListOf<WeatherMapPoint>()
                    val cloudPoints = mutableListOf<WeatherMapPoint>()
                    
                    responses.forEachIndexed { pointIdx, resp ->
                        val h = resp.hourly
                        val c = resp.current
                        
                        // Procesar Lluvia
                        val rainVal = if (hourOffset == 9 && c != null && c.time.startsWith(currentTime?.take(13) ?: "")) {
                            maxOf(c.precipitation ?: 0.0, (c.rain ?: 0.0) + (c.showers ?: 0.0))
                        } else {
                            val p = h?.precipitation?.getOrNull(hourIdx) ?: 0.0
                            val r = h?.rain?.getOrNull(hourIdx) ?: 0.0
                            val s = h?.showers?.getOrNull(hourIdx) ?: 0.0
                            maxOf(p, r + s)
                        }
                        
                        // Procesar Nubes
                        val cloudVal = if (hourOffset == 9 && c != null && c.time.startsWith(currentTime?.take(13) ?: "")) {
                            c.cloudCover ?: 0.0
                        } else {
                            h?.cloudCover?.getOrNull(hourIdx)?.toDouble() ?: 0.0
                        }

                        rainPoints.add(WeatherMapPoint(gridPoints[pointIdx].first, gridPoints[pointIdx].second, rainVal))
                        cloudPoints.add(WeatherMapPoint(gridPoints[pointIdx].first, gridPoints[pointIdx].second, cloudVal))
                    }
                    
                    rainPoints to cloudPoints
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    weather = weather,
                    airQuality = air,
                    precipitationGrid = grids.map { it.first },
                    cloudGrid = grids.map { it.second }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun updateSelectedHour(index: Float) {
        _uiState.value = _uiState.value.copy(selectedHourIndex = index)
    }

    fun toggleSelectedDay(index: Int) {
        val current = _uiState.value.selectedDayIndex
        _uiState.value = _uiState.value.copy(
            selectedDayIndex = if (current == index) null else index
        )
    }

    fun toggleMapMode(mode: MapMode) {
        _uiState.value = _uiState.value.copy(mapMode = mode)
    }

    fun toggleSelectedMetric(metric: WeatherMetric) {
        if (metric == WeatherMetric.AQI) return
        val current = _uiState.value.selectedMetric
        _uiState.value = _uiState.value.copy(
            selectedMetric = if (current == metric) null else metric
        )
    }
}
