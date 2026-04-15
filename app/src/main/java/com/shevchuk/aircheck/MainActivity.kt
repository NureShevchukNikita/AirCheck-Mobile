package com.shevchuk.aircheck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import android.util.Log
import kotlinx.coroutines.delay

data class AirQuality(
    val avg_temp: Double,
    val avg_humidity: Double,
    val max_co2: Int,
    val max_pm25: Int,
    val max_voc: Int,
    val status: String,
    val summary: String,
    val recommendations: List<String>
)

interface AirCheckApi {
    @GET("api/v1/devices/{mac}/analysis")
    suspend fun getAnalysis(@Path("mac") mac: String): AirQuality
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var airData by remember { mutableStateOf<AirQuality?>(null) }
            val macAddress = "AABBCCDDEEFF"
            LaunchedEffect(Unit) {
                val retrofit = Retrofit.Builder()
                    .baseUrl("https://nikita-aircheck.serveousercontent.com")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                val api = retrofit.create(AirCheckApi::class.java)

                while(true) {
                    try {
                        val response = api.getAnalysis(macAddress)
                        airData = response
                        Log.d("AirCheck", "Дані оновлено: ${response.max_co2}")
                    } catch (e: Exception) {
                        Log.e("AirCheck", "Помилка мережі: ${e.message}")
                    }
                    delay(5000)
                }
            }

            airData?.let { data ->
                AirScreen(data)
            } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

    }
}

@Composable
fun AirScreen(data: AirQuality) {
    val statusColor = when (data.status) {
        "Danger" -> Color(0xFFFFCDD2)
        "Warning" -> Color(0xFFFFF9C4)
        else -> Color(0xFFC8E6C9)
    }

    val contentColor = when (data.status) {
        "Danger" -> Color(0xFFB71C1C)
        "Warning" -> Color(0xFFFBC02D)
        else -> Color(0xFF2E7D32)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = statusColor)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = data.status.uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black,
                    color = contentColor
                )
                Text(
                    text = data.summary,
                    style = MaterialTheme.typography.titleLarge,
                    color = contentColor.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Поточні заміри (Wokwi)",
            style = MaterialTheme.typography.titleMedium,
            color = Color.Gray,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        SensorCard("CO2 Concentration", "${data.max_co2} ppm", "🌬️")
        SensorCard("Temperature", "${data.avg_temp} °C", "🌡️")
        SensorCard("Humidity", "${data.avg_humidity} %", "💧")
        SensorCard("PM 2.5 (Dust)", "${data.max_pm25} µg/m³", "🌫️")
        SensorCard("VOC (Chemicals)", "${data.max_voc}", "🧪")

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Рекомендації",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        data.recommendations.forEach { rec ->
            Card(
                modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Text(
                    text = "• $rec",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 24.sp
                )
            }
        }
    }
}

@Composable
fun SensorCard(label: String, value: String, icon: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = icon, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = label, style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                Text(text = value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}
