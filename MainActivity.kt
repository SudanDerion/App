package com.example.parentalmonitor

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Schedule background worker
        SyncWorker.scheduleDailySync(this)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainScreen(
                        hasPermission = checkUsagePermission(this),
                        onRequestPermission = { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                    )
                }
            }
        }
    }

    private fun checkUsagePermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }
}

@Composable
fun MainScreen(hasPermission: Boolean, onRequestPermission: () -> Unit) {
    var pinEntered by remember { mutableStateOf("") }
    var isUnlocked by remember { mutableStateOf(false) }

    if (!hasPermission) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Usage Access Permission Required")
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRequestPermission) {
                Text("Grant Permission")
            }
        }
    } else if (!isUnlocked) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Parent Mode PIN", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = pinEntered,
                onValueChange = { pinEntered = it },
                label = { Text("Enter PIN") },
                visualTransformation = PasswordVisualTransformation()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { if (pinEntered == "1234") isUnlocked = true }) {
                Text("Unlock Dashboard")
            }
        }
    } else {
        ParentDashboard()
    }
}

@Composable
fun ParentDashboard() {
    var logList by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    LaunchedEffect(Unit) {
        // Real-time listener on Firestore for today's document
        FirebaseFirestore.getInstance().collection("logs").document(dateKey)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null && snapshot.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    val events = snapshot.get("events") as? List<Map<String, Any>>
                    if (events != null) {
                        logList = events.sortedByDescending { it["timestamp"] as Long }
                    }
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Usage History ($dateKey)", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn {
            items(logList) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = log["packageName"].toString(), style = MaterialTheme.typography.bodyMedium)
                            Text(text = log["eventType"].toString(), style = MaterialTheme.typography.labelSmall)
                        }
                        Text(text = log["timeFormatted"].toString(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
