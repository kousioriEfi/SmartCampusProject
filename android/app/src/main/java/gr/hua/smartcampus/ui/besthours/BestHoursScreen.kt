package gr.hua.smartcampus.ui.besthours

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gr.hua.smartcampus.data.ApiClient
import gr.hua.smartcampus.data.Usual

@Composable
fun BestHoursScreen(modifier: Modifier = Modifier) {
    var data by remember { mutableStateOf<Usual?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            data = ApiClient.api.getUsual()
            error = null
        } catch (e: Exception) {
            error = e.message
        }
    }
    when{
        error != null -> Text("Σφάλμα: $error")
        data == null -> Text("Φόρτωση...")
        else->{
            val weight1= data!!.weight_min_over_80
            val weight2= data!!.weight_avg_co2
            val weight3= data!!.weight_avg_occupancy
            val weight4= data!!.weight_min_over_1000
            Text("Βάρη: $weight1, $weight2, $weight3, $weight4", modifier = modifier.padding(16.dp))        }
    }

}