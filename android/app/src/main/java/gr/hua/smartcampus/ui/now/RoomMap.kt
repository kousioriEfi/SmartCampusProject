package gr.hua.smartcampus.ui.now

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gr.hua.smartcampus.data.Reading

val Green = Color(0xFF22C55E)
val Red = Color(0xFFEF4444)
val Grey = Color(0xFF64748B)

// Ίδια λογική με το lab1.html: (σειρά, στήλη) για κάθε θρανίο
fun deskPosition(i: Int): Pair<Int, Int> = when {
    i <= 5 -> Pair(2, i + 5)
    i <= 10 -> Pair(3, i)
    i <= 14 -> Pair(4, i - 10)
    i <= 23 -> Pair(6, i - 13)
    else -> Pair(7, i - 22)
}

@Composable
fun RoomMap(data: Map<String, List<Reading>>) {
    val cells = (1..32).associateBy { deskPosition(it) }
    val openings = mapOf(
        Pair(1, 5) to "mc4",
        Pair(1, 8) to "mc3",
        Pair(1, 10) to "mc2",
        Pair(8, 11) to "mc1"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, Color(0xFF1E88C7), RoundedCornerShape(8.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (row in 1..8) {
            val h = when (row) {
                1, 8 -> 10.dp
                5 -> 16.dp
                else -> 32.dp
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 1..12) {
                    val desk = cells[Pair(row, col)]
                    val opening = openings[Pair(row, col)]   // ΝΕΟ

                    when {                                    // ΝΕΟ: αντί για if/else
                        desk != null -> {
                            val value = data["occupancy_desk$desk"]?.firstOrNull()?.value
                            val color = when (value) {
                                0.0 -> Green
                                1.0 -> Red
                                else -> Grey
                            }
                            val north = desk <= 5 || desk in 15..23

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (north) Chair(color)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(h)
                                        .background(color.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                        .border(2.dp, color, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$desk", color = color, fontSize = 9.sp)
                                }
                                if (!north) Chair(color)
                            }
                        }
                        opening != null -> {                  // ΝΕΟ: παράθυρο ή πόρτα
                            val value = data["magnet_status_$opening"]?.firstOrNull()?.value
                            val color = when (value) {
                                0.0 -> Red
                                1.0 -> Green
                                else -> Grey
                            }
                            val width = if (opening == "mc1") 2f else 1f
                            Box(
                                modifier = Modifier
                                    .weight(width)
                                    .height(h)
                                    .background(color.copy(alpha = 0.15f))
                                    .border(2.dp, color)
                            )
                        }
                        row == 8 && col == 12 -> {            // ΝΕΟ
                            // την πιάνει ήδη η πόρτα
                        }
                        else -> Spacer(Modifier.weight(1f).height(h))
                    }
                }
            }
        }
    }
}
@Composable
fun Chair(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.6f)
            .height(6.dp)
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(3.dp))
            .border(1.5.dp, color, RoundedCornerShape(3.dp))
    )
}