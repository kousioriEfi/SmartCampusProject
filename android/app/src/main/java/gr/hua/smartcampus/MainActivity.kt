package gr.hua.smartcampus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import gr.hua.smartcampus.ui.theme.SmartCampusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartCampusTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NowScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "$name",
        modifier = modifier
    )
}

@Composable
fun NowScreen(modifier: Modifier = Modifier) {
    var data by remember { mutableStateOf<Map<String, List<Reading>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            data = ApiClient.api.getNow()
        } catch (e: Exception) {
            error = e.message
        }
    }

    Column(modifier) {
        Text("Αίθουσα 4.9")
        when {
            error != null -> Text("Σφάλμα: $error")
            data == null -> Text("Φόρτωση...")
            else -> {
                val desks = data!!.filterKeys { it.startsWith("occupancy_desk") }
                val free = desks.count { it.value.firstOrNull()?.value == 0.0 }

                Text("Ελεύθερα: $free / ${desks.size}")
                RoomMap(data!!)
                Text("CO₂: ${data!!["co2_iaq1"]?.firstOrNull()?.value} ppm")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SmartCampusTheme {
        Greeting("Αίθουσα 4.9")
    }
}