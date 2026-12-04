package com.pbpp.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pbpp.mobile.data.PBPPDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = PBPPDatabase(this)
        val databaseReady = try {
            database.writableDatabase
            true
        } catch (_: Exception) {
            false
        }

        setContent {
            MaterialTheme {
                PBPPHome(databaseReady)
            }
        }
    }
}

@Composable
fun PBPPHome(databaseReady: Boolean) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "PBPP MOBILE",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Personal Budget & Payroll Planner",
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider()

            Text(
                text = "Welcome!",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Your personal finance workspace."
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("LOCAL DATABASE")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (databaseReady) "Ready — SQLite initialized"
                        else "Not ready — database error"
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("WORKING MODE")
                    Spacer(Modifier.height(8.dp))
                    Text("Offline-first")
                    Text("Your local data will remain available without internet.")
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("CURRENCY")
                    Spacer(Modifier.height(8.dp))
                    Text("Default: PHP (₱)")
                    Text("Currency settings will be configurable.")
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("PROJECT STATUS")
                    Spacer(Modifier.height(8.dp))
                    Text("Milestone 1 — Native app foundation")
                    Text("Google Sheets sync: Not connected yet")
                }
            }

            Text(
                text = "PBPP Mobile • Version 0.1.0",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
