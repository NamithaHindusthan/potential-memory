package com.spendpop.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
class PopupActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val amount = intent.getDoubleExtra("amount", 0.0)
        val payee = intent.getStringExtra("payee") ?: "Unknown"
        val db = Db(this)

        setContent {
            MaterialTheme {
                var selected by remember { mutableStateOf<String?>(null) }

                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Add this to your tracker?", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "₹${"%,.2f".format(amount)}  •  $payee",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("Pick a category", style = MaterialTheme.typography.labelLarge)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CATEGORIES.forEach { cat ->
                                    FilterChip(
                                        selected = selected == cat,
                                        onClick = { selected = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }

                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { finish() },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Skip") }
                                Button(
                                    enabled = selected != null,
                                    onClick = {
                                        db.add(amount, payee, selected!!)
                                        finish()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Add") }
                            }
                        }
                    }
                }
            }
        }
    }
}
