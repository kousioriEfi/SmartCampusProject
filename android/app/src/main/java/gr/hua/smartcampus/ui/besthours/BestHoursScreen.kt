package gr.hua.smartcampus.ui.besthours

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import android.content.Context
import androidx.compose.ui.platform.LocalContext
@Composable
fun BestHoursScreen(modifier: Modifier = Modifier) {
    var data by remember { mutableStateOf<Usual?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedDay by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("preferences", Context.MODE_PRIVATE) }
    val defaultPriorities = listOf(
        "Να βρίσκω εύκολα θέση",
        "Να μη γίνεται βαρύς ο αέρας",
        "Να έχει γενικά καθαρό αέρα",
        "Να έχει λίγο κόσμο"
    )
    var showEditor by remember { mutableStateOf(false) }
    var usePersonal by remember { mutableStateOf(prefs.getBoolean("use_personal", false)) }
    var bothers by remember {
        mutableStateOf(prefs.getStringSet("bothers", emptySet())!!.toSet())
    }
    var priorities by remember {
        val saved = prefs.getString("priorities", null)?.split("|")
        mutableStateOf(
            if (saved != null && saved.toSet() == defaultPriorities.toSet()) saved else defaultPriorities
        )
    }
    LaunchedEffect(Unit) {
        try {
            data = ApiClient.api.getUsual()
            error = null

        } catch (e: Exception) {
            error = e.message
        }
    }
    LaunchedEffect(usePersonal, bothers, priorities) {
        prefs.edit()
            .putBoolean("use_personal", usePersonal)
            .putStringSet("bothers", bothers)
            .putString("priorities", priorities.joinToString("|"))
            .apply()
    }
    when {
        error != null -> Text("Σφάλμα: $error", modifier = modifier.padding(16.dp))
        data == null -> Text("Φόρτωση...", modifier = modifier.padding(16.dp))
        else -> {
            val defaultWeights = Weights(
                over80 = data!!.weight_min_over_80,
                over1000 = data!!.weight_min_over_1000,
                co2 = data!!.weight_avg_co2,
                occupancy = data!!.weight_avg_occupancy

            )
            val points = listOf(0.4, 0.3, 0.2, 0.1)
            val personalWeights = Weights(
                over80 = points[priorities.indexOf("Να βρίσκω εύκολα θέση")],
                over1000 = points[priorities.indexOf("Να μη γίνεται βαρύς ο αέρας")],
                co2 = points[priorities.indexOf("Να έχει γενικά καθαρό αέρα")],
                occupancy = points[priorities.indexOf("Να έχει λίγο κόσμο")]
            )
            val weights = if (usePersonal) personalWeights else defaultWeights
            val days = listOf("Δευ", "Τρι", "Τετ", "Πεμ", "Παρ")
            val goodHours = (9..20).filter { hour ->
                val key = "${selectedDay}_$hour"
                pressureIndex(data!!, key, weights) < 0.33 &&
                    !(usePersonal && botherReason(data!!, key, bothers) != null)
            }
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
                            modifier = Modifier.weight(1f),
                            selected = selectedDay == i,
                            onClick = { selectedDay = i },
                            label = { Text(day, Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(containerColor = Color.White),
                        )
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Οι προτιμήσεις μου", modifier = Modifier.weight(1f))
                        TextButton(onClick = { showEditor = true }) { Text("Αλλαγή") }
                        Switch(checked = usePersonal, onCheckedChange = { usePersonal = it })
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Column( modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF2D8CFF), Color(0xFF1565C0))))
                            .padding(20.dp))
                    {
                        Text("Πιο άνετες ώρες", style = MaterialTheme.typography.bodyMedium)

                        if (goodHours.isEmpty()) {
                            Text("Δεν υπάρχει άνετη ώρα αυτή τη μέρα")
                        } else {
                            for (range in hourRanges(goodHours)) {
                                Text(
                                    range,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            "Με βάση τις τελευταίες 4 εβδομάδες",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 8.dp)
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
                        Text("Πίεση ανά ώρα", style = MaterialTheme.typography.titleMedium)
                        for (hour in 9..20) {
                            val key = "${selectedDay}_$hour"
                            val index = pressureIndex(data!!, key, weights)
                            val reason = if (usePersonal) botherReason(data!!, key, bothers) else null
                            HourRow(hour, index, reason)
                        }
                        Text(
                            "Όσο πιο γεμάτη η μπάρα, τόσο πιο πιεσμένη είναι συνήθως η αίθουσα. Υπολογίζεται από τις πιασμένες θέσεις και το CO₂.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (showEditor) {
                AlertDialog(
                    onDismissRequest = { showEditor = false },
                    containerColor = Color.White,
                    title = { Text("Οι προτιμήσεις μου") },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Τι σε νοιάζει περισσότερο;", fontWeight = FontWeight.Bold)
                            priorities.forEachIndexed { i, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFF1F5FD))
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${i + 1}. $item",
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FilledTonalIconButton(
                                        enabled = i > 0,
                                        onClick = { priorities = moveUp(priorities, i) }
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Πιο πάνω")
                                    }
                                    FilledTonalIconButton(
                                        enabled = i < priorities.size - 1,
                                        onClick = { priorities = moveUp(priorities, i + 1) }
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Πιο κάτω")
                                    }
                                }
                            }

                            Text("Τι σε ενοχλεί;", fontWeight = FontWeight.Bold)
                            listOf("Ζέστη", "Κρύο", "Υγρασία", "Ξηρότητα").chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { item ->
                                        FilterChip(
                                            modifier = Modifier.weight(1f),
                                            selected = item in bothers,
                                            onClick = {
                                                bothers = if (item in bothers) bothers - item else bothers + item
                                            },
                                            label = { Text(item) }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showEditor = false }) { Text("Έτοιμο") }
                    }
                )
            }

        }

    }
}
data class Weights(
    val over80: Double,
    val over1000: Double,
    val co2: Double,
    val occupancy: Double
)
fun pressureIndex(usual: Usual, key: String, weights: Weights): Double {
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
    return weights.over80 * n80 +
            weights.over1000 * n1000 +
            weights.co2 * nCo2 +
            weights.occupancy * nOcc
}
fun pressureColor(index: Double): Color {
    return when {
        index < 0.33 -> Color(0xFF43B581)
        index < 0.66 -> Color(0xFFF5B83D)
        else -> Color(0xFFE5575B)
    }
}

fun pressureLabel(index: Double): String {
    return when {
        index < 0.33 -> "Άνετα"
        index < 0.66 -> "Μέτρια"
        else -> "Πιεσμένα"
    }
}

@Composable
fun HourRow(hour: Int, index: Double, reason: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$hour:00", modifier = Modifier.width(56.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFFEDF1F7))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(index.toFloat().coerceIn(0.04f, 1f))
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (reason != null) Color(0xFFB0BAC9) else pressureColor(index))
            )
        }
        Text(
            reason ?: pressureLabel(index),
            modifier = Modifier.width(84.dp),
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
fun hourRanges(hours: List<Int>): List<String> {
    val ranges = mutableListOf<String>()
    var start = 0
    for (hour in hours) {
        if ((hour - 1) !in hours) {
            start = hour
        }
        if ((hour + 1) !in hours) {
            ranges.add("$start:00–${hour + 1}:00")
        }
    }
    return ranges
}
fun moveUp(list: List<String>, i: Int): List<String> {
    val copy = list.toMutableList()
    val item = copy.removeAt(i)
    copy.add(i - 1, item)
    return copy
}
fun botherReason(usual: Usual, key: String, bothers: Set<String>): String? {
    val temp = usual.profile_avg_temperature[key] ?: return null
    val humidity = usual.profile_avg_humidity[key] ?: return null
    return when {
        "Ζέστη" in bothers && temp > 24.0 -> "Ζέστη"
        "Κρύο" in bothers && temp < 18.0 -> "Κρύο"
        "Υγρασία" in bothers && humidity > 60.0 -> "Υγρασία"
        "Ξηρότητα" in bothers && humidity < 30.0 -> "Ξηρότητα"
        else -> null
    }
}