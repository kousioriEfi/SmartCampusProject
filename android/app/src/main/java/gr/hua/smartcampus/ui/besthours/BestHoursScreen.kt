package gr.hua.smartcampus.ui.besthours

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import gr.hua.smartcampus.data.Usual
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.ui.graphics.Color
@Composable
fun BestHoursScreen(modifier: Modifier = Modifier) {
    var data by remember { mutableStateOf<Usual?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedDay by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        try {
            data = ApiClient.api.getUsual()
            error = null

        } catch (e: Exception) {
            error = e.message
        }
    }
    when {
        error != null -> Text("Σφάλμα: $error")
        data == null -> Text("Φόρτωση...")
        else -> {
            val weight1 = data!!.weight_min_over_80
            val weight2 = data!!.weight_avg_co2
            val weight3 = data!!.weight_avg_occupancy
            val weight4 = data!!.weight_min_over_1000
            val days = listOf("Δευ", "Τρι", "Τετ", "Πεμ", "Παρ")

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Καλύτερες ώρες",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    days.forEachIndexed { i, day ->
                        FilterChip(
                            selected = selectedDay == i,
                            onClick = { selectedDay = i },
                            label = { Text(day) }
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (hour in 9..20) {
                            val index = pressureIndex(data!!, "${selectedDay}_$hour")
                            Text("${pressureColor(index)}  $hour:00   ${"%.2f".format(index)}")
                        }
                    }
                }
            }

        }

    }
}
fun pressureIndex(usual: Usual, key: String): Double {
    // 1. Τα 4 υλικά για αυτή τη μέρα+ώρα
    val over80 = usual.profile_min_over_80[key] ?: 0.0
    val over1000 = usual.profile_min_over_1000[key] ?: 0.0
    val co2 = usual.profile_avg_co2[key] ?: 0.0
    val occupancy = usual.profile_avg_occupancy[key] ?: 0.0

    // 2. Κανονικοποίηση σε 0–1 (πίνακας στο SmartCampusDesign)
    val n80 = over80 / 60
    val n1000 = over1000 / 60
    val nCo2 = ((co2 - 440) / (1000 - 440)).coerceIn(0.0, 1.0)
    val nOcc = occupancy

    // 3. Βάρη × υλικά, άθροισμα
    return usual.weight_min_over_80 * n80 +
            usual.weight_min_over_1000 * n1000 +
            usual.weight_avg_co2 * nCo2 +
            usual.weight_avg_occupancy * nOcc
}
fun pressureColor(index: Double): String {
    return when {
        index < 0.33 -> "🟢"
        index < 0.66 -> "🟡"
        else -> "\uD83D\uDD34"
    }
}