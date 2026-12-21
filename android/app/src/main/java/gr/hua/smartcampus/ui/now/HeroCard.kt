package gr.hua.smartcampus.ui.now

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gr.hua.smartcampus.ui.theme.Blue
import gr.hua.smartcampus.ui.theme.BlueDark

@Composable
fun HeroCard(free: Int, total: Int, updated: String) {
    val soft = Color.White.copy(alpha = 0.8f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Blue, BlueDark)))
            .padding(20.dp)
    ) {
        Text("Ελεύθερες θέσεις τώρα", color = soft, style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$free", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
            Text(
                " / $total",
                color = soft,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        Text("Ενημερώθηκε $updated", color = soft, style = MaterialTheme.typography.bodySmall)
    }
}