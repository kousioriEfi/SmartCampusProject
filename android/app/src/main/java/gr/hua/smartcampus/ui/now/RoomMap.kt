package gr.hua.smartcampus.ui.now

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gr.hua.smartcampus.data.Reading
import gr.hua.smartcampus.ui.theme.Blue

// Χρώματα για προειδοποιήσεις και ετικέτες
val Green = Color(0xFF22C55E)
val Red = Color(0xFFEF4444)
val Grey = Color(0xFF64748B)
val Yellow = Color(0xFFEAB308)

// Χρώματα χάρτη
val Slate = Color(0xFFCBD5E1)      // πιασμένη / κλειστό
val SlateText = Color(0xFF475569)  // νούμερο πιασμένης
val SlateFaint = Color(0xFF94A3B8) // νούμερο χωρίς δεδομένα

// Πώς φαίνεται ένα θρανίο
data class DeskStyle(val fill: Color, val text: Color, val chair: Color, val border: Color?)

fun deskStyle(value: Any?): DeskStyle = when (value) {
    0.0 -> DeskStyle(Blue.copy(alpha = 0.15f), Blue, Blue.copy(alpha = 0.35f), null)
    1.0 -> DeskStyle(Slate, SlateText, Slate, null)
    else -> DeskStyle(Color.Transparent, SlateFaint, Slate.copy(alpha = 0.5f), Slate)
}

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
    val deskShape = RoundedCornerShape(8.dp)

    // ΝΕΟ: κατάσταση του zoom
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    val zoomState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 3f)
        val maxX = (scale - 1) * size.width / 2
        val maxY = (scale - 1) * size.height / 2
        offset = Offset(
            (offset.x + panChange.x).coerceIn(-maxX, maxX),
            (offset.y + panChange.y).coerceIn(-maxY, maxY)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ΝΕΟ: «παράθυρο» που κόβει ό,τι βγαίνει έξω όταν μεγεθύνεις
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.background)
                .onSizeChanged { size = it }
                .transformable(zoomState, canPan = { scale > 1f })
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        scale = 1f
                        offset = Offset.Zero
                    })
                }
        ) {
            // Η αίθουσα
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (row in 1..8) {
                    val h = when (row) {
                        1, 8 -> 5.dp
                        5 -> 12.dp
                        else -> 40.dp
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (col in 1..11) {
                            val desk = cells[Pair(row, col)]
                            val opening = openings[Pair(row, col)]

                            when {
                                desk != null -> {
                                    val style = deskStyle(data["occupancy_desk$desk"]?.firstOrNull()?.value)
                                    val north = desk <= 5 || desk in 15..23

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (north) Chair(style.chair)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(h)
                                                .background(style.fill, deskShape)
                                                .then(
                                                    if (style.border != null) Modifier.border(1.dp, style.border, deskShape)
                                                    else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "$desk",
                                                color = style.text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (!north) Chair(style.chair)
                                    }
                                }
                                opening != null -> {
                                    val value = data["magnet_status_$opening"]?.firstOrNull()?.value
                                    val color = when (value) {
                                        1.0 -> Blue                      // ανοιχτό
                                        0.0 -> Slate                     // κλειστό
                                        else -> Slate.copy(alpha = 0.4f) // χωρίς δεδομένα
                                    }
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(h)
                                            .background(color, RoundedCornerShape(50))
                                    )
                                }
                                else -> Spacer(Modifier.weight(1f).height(h))
                            }
                        }
                    }
                }
            }
        }

        // Υπόμνημα
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(deskStyle(0.0), "Ελεύθερη")
            LegendDot(deskStyle(1.0), "Πιασμένη")
            LegendDot(deskStyle(null), "Χωρίς δεδομένα")
        }
        Text(
            "Τσίμπησε με δύο δάχτυλα για μεγέθυνση · διπλό πάτημα για επαναφορά",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun Chair(color: Color) {
    Box(
        Modifier
            .fillMaxWidth(0.5f)
            .height(5.dp)
            .background(color, RoundedCornerShape(50))
    )
}

@Composable
fun LegendDot(style: DeskStyle, text: String) {
    val shape = RoundedCornerShape(3.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(10.dp)
                .background(if (style.fill == Color.Transparent) style.fill else style.text.copy(alpha = 0.6f), shape)
                .then(if (style.border != null) Modifier.border(1.dp, style.border, shape) else Modifier)
        )
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}