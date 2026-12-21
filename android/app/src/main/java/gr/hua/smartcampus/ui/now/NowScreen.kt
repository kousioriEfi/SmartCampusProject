package gr.hua.smartcampus.ui.now

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
        modifier = modifier.padding(16.dp),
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
                Card(shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Θέσεις", style = MaterialTheme.typography.titleMedium)
                        Text("Ελεύθερα: $free / ${desks.size}")
                        RoomMap(data!!)
                        Text("CO₂: ${data!!["co2_iaq1"]?.firstOrNull()?.value} ppm")
                    }
                }
            }
        }
    }
}