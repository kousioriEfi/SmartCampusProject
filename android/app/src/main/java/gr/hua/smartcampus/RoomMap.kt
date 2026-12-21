package gr.hua.smartcampus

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
                    if (desk == null) {
                        Spacer(Modifier.weight(1f).height(h))
                    } else {
                        val value = data["occupancy_desk$desk"]?.firstOrNull()?.value
                        val color = when (value) {
                            0.0 -> Green
                            1.0 -> Red
                            else -> Grey
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(h)
                                .background(color.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .border(2.dp, color, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$desk", color = color, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}