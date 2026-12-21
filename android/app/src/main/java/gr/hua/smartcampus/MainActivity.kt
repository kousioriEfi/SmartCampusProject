package gr.hua.smartcampus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import gr.hua.smartcampus.ui.besthours.BestHoursScreen
import gr.hua.smartcampus.ui.history.HistoryScreen
import gr.hua.smartcampus.ui.now.NowScreen
import gr.hua.smartcampus.ui.theme.SmartCampusTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            SmartCampusTheme {
                var selected by remember { mutableIntStateOf(0) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selected == 0,
                                onClick = { selected = 0 },
                                icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                                label = { Text("Τώρα") }
                            )
                            NavigationBarItem(
                                selected = selected == 1,
                                onClick = { selected = 1 },
                                icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                                label = { Text("Καλύτερες ώρες") }
                            )
                            NavigationBarItem(
                                selected = selected == 2,
                                onClick = { selected = 2 },
                                icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                                label = { Text("Ιστορικό") }
                            )
                        }
                    }
                ) { innerPadding ->
                    val m = Modifier.padding(innerPadding)
                    when (selected) {
                        0 -> NowScreen(modifier = m)
                        1 -> BestHoursScreen(modifier = m)
                        else -> HistoryScreen(modifier = m)
                    }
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

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SmartCampusTheme {
        Greeting("Αίθουσα 4.9")
    }
}