package gr.hua.smartcampus.ui.now

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import gr.hua.smartcampus.data.ApiClient
import gr.hua.smartcampus.data.Reading
import gr.hua.smartcampus.ui.components.Metric
import gr.hua.smartcampus.ui.components.Pill
import kotlin.collections.filterKeys

@Composable
fun NowScreen(modifier: Modifier = Modifier.Companion) {
    var data by remember { mutableStateOf<Map<String, List<Reading>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            data = ApiClient.api.getNow()
        } catch (e: Exception) {
            error = e.message
        }
    }

    Column(
        modifier = modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Αίθουσα 4.9",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        when {
            error != null -> Text("Σφάλμα: $error")
            data == null -> Text("Φόρτωση...")
            else -> {
                val desks = data!!.filterKeys { it.startsWith("occupancy_desk") }
                val free = desks.count { it.value.firstOrNull()?.value == 0.0 }
                val occupied = desks.count { it.value.firstOrNull()?.value == 1.0 }

                val co2 = avg(data!!, "co2_iaq1", "co2_iaq2")
                val temp = avg(data!!, "temperature_iaq1", "temperature_iaq2")
                val hum = avg(data!!, "humidity_iaq1", "humidity_iaq2")

                // Κάρτα 1: Θέσεις
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Θέσεις", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill(Green, "$free ελεύθερες")
                            Pill(Red, "$occupied πιασμένες")
                        }
                        RoomMap(data!!)
                    }
                }

                // Κάρτα 2: Ποιότητα αέρα
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Ποιότητα αέρα", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth()) {
                            Metric("CO₂ ppm", co2?.let { "%.0f".format(it) } ?: "–", Modifier.weight(1f))
                            Metric("°C", temp?.let { "%.1f".format(it) } ?: "–", Modifier.weight(1f))
                            Metric("% υγρασία", hum?.let { "%.0f".format(it) } ?: "–", Modifier.weight(1f))
                        }
                        Text(
                            "Μέσος όρος 2 αισθητήρων",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
private fun avg(data: Map<String, List<Reading>>, a: String, b: String): Double? {
    val values = listOfNotNull(
        data[a]?.firstOrNull()?.value as? Double,
        data[b]?.firstOrNull()?.value as? Double
    )
    return if (values.isEmpty()) null else values.average()
}