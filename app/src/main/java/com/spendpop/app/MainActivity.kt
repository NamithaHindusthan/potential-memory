package com.spendpop.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        val db = Db(this)

        setContent {
            MaterialTheme {
                var expenses by remember { mutableStateOf(db.all()) }
                var showAdd by remember { mutableStateOf(false) }
                var listenerOn by remember { mutableStateOf(true) }
                var overlayOn by remember { mutableStateOf(true) }
                val ctx = LocalContext.current

                // Refresh data + permission status whenever the app comes to the front
                val owner = LocalLifecycleOwner.current
                DisposableEffect(owner) {
                    val obs = LifecycleEventObserver { _, e ->
                        if (e == Lifecycle.Event.ON_RESUME) {
                            expenses = db.all()
                            listenerOn = NotificationManagerCompat
                                .getEnabledListenerPackages(ctx).contains(ctx.packageName)
                            overlayOn = Settings.canDrawOverlays(ctx)
                        }
                    }
                    owner.lifecycle.addObserver(obs)
                    onDispose { owner.lifecycle.removeObserver(obs) }
                }

                val cal = Calendar.getInstance()
                val month = cal.get(Calendar.MONTH); val year = cal.get(Calendar.YEAR)
                val thisMonth = expenses.filter {
                    val c = Calendar.getInstance().apply { timeInMillis = it.time }
                    c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year
                }
                val total = thisMonth.sumOf { it.amount }
                val byCat = thisMonth.groupBy { it.category }
                    .mapValues { e -> e.value.sumOf { it.amount } }
                    .toList().sortedByDescending { it.second }

                Scaffold(
                    topBar = { TopAppBar(title = { Text("My Spending") }) },
                    floatingActionButton = {
                        FloatingActionButton(onClick = { showAdd = true }) { Text("+") }
                    }
                ) { pad ->
                    LazyColumn(
                        Modifier.padding(pad).padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!listenerOn) item {
                            SetupCard(
                                "Turn on GPay detection",
                                "Allow SpendPop to read notifications so it can spot Google Pay payments.",
                                "Open settings"
                            ) { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        }
                        if (listenerOn && !overlayOn) item {
                            SetupCard(
                                "Show popup instantly (optional)",
                                "Allow 'Display over other apps' so the popup appears right after paying instead of as a notification.",
                                "Allow"
                            ) {
                                startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:$packageName")
                                    )
                                )
                            }
                        }

                        item {
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(
                                        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        "₹${"%,.0f".format(total)}",
                                        style = MaterialTheme.typography.displaySmall
                                    )
                                    Text("${thisMonth.size} payments tracked")
                                }
                            }
                        }

                        if (byCat.isNotEmpty()) item {
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("By category", style = MaterialTheme.typography.titleMedium)
                                    byCat.forEach { (cat, amt) ->
                                        Column {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(cat); Text("₹${"%,.0f".format(amt)}")
                                            }
                                            Box(
                                                Modifier.fillMaxWidth().height(8.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                                            ) {
                                                Box(
                                                    Modifier.fillMaxWidth((amt / total).toFloat().coerceIn(0.02f, 1f))
                                                        .height(8.dp)
                                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item { Text("All payments", style = MaterialTheme.typography.titleMedium) }
                        if (expenses.isEmpty()) item {
                            Text("Nothing yet. Pay with Google Pay and the popup will appear.")
                        }
                        items(expenses, key = { it.id }) { e ->
                            Card(Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.padding(14.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(e.payee, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${e.category} • " +
                                                SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(e.time)),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text("₹${"%,.0f".format(e.amount)}", style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = { db.delete(e.id); expenses = db.all() }) { Text("✕") }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }

                if (showAdd) {
                    var amt by remember { mutableStateOf("") }
                    var who by remember { mutableStateOf("") }
                    var cat by remember { mutableStateOf(CATEGORIES.last()) }
                    AlertDialog(
                        onDismissRequest = { showAdd = false },
                        title = { Text("Add manually") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(amt, { amt = it }, label = { Text("Amount ₹") }, singleLine = true)
                                OutlinedTextField(who, { who = it }, label = { Text("Paid to") }, singleLine = true)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CATEGORIES.forEach {
                                        FilterChip(selected = cat == it, onClick = { cat = it }, label = { Text(it) })
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                amt.toDoubleOrNull()?.let {
                                    db.add(it, who.ifBlank { "Unknown" }, cat)
                                    expenses = db.all(); showAdd = false
                                }
                            }) { Text("Save") }
                        },
                        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupCard(title: String, body: String, button: String, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body)
            Button(onClick = onClick) { Text(button) }
        }
    }
}
