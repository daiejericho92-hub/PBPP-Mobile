package com.pbpp.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pbpp.mobile.data.PBPPDatabase

private val Green = Color(0xFF176B4D)
private val DarkGreen = Color(0xFF104C38)
private val PaleGreen = Color(0xFFE8F4EE)
private val AppBackground = Color(0xFFF6F8F7)
private val TextDark = Color(0xFF172B24)
private val TextMuted = Color(0xFF78867F)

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
            PBPPTheme {
                PBPPApp(databaseReady)
            }
        }
    }
}

@Composable
fun PBPPTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Green,
            onPrimary = Color.White,
            secondary = DarkGreen,
            background = AppBackground,
            surface = Color.White,
            onSurface = TextDark
        ),
        content = content
    )
}

@Composable
fun PBPPApp(databaseReady: Boolean) {
    var selectedTab by remember { mutableStateOf("Dashboard") }

    val tabs = listOf(
        "Dashboard", "Payroll", "Funds", "Expenses", "More"
    )

    Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Text(
                                text = when (tab) {
                                    "Dashboard" -> "⌂"
                                    "Payroll" -> "▤"
                                    "Funds" -> "◉"
                                    "Expenses" -> "↗"
                                    else -> "•••"
                                },
                                fontSize = 21.sp
                            )
                        },
                        label = {
                            Text(tab, fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Green,
                            selectedTextColor = Green,
                            indicatorColor = PaleGreen,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AppHeader(databaseReady)

            when (selectedTab) {
                "Dashboard" -> DashboardScreen(databaseReady)
                "Payroll" -> ModuleScreen(
                    "Payroll",
                    "Manage employment profiles, payroll schedules and payslips.",
                    "Payroll records will appear here."
                )
                "Funds" -> ModuleScreen(
                    "Funds",
                    "Track your savings, fund deposits and withdrawals.",
                    "Your funds ledger is not configured yet."
                )
                "Expenses" -> ModuleScreen(
                    "Expenses",
                    "Record and review your actual daily expenses.",
                    "Your expense records will appear here."
                )
                else -> MoreScreen(databaseReady)
            }
        }
    }
}

@Composable
fun AppHeader(databaseReady: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                "PBPP",
                color = Green,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Text(
                "PERSONAL FINANCE PLANNER",
                color = TextMuted,
                fontSize = 9.sp,
                letterSpacing = 1.2.sp
            )
        }

        Surface(
            color = if (databaseReady) PaleGreen else Color(0xFFFFEEEE),
            shape = RoundedCornerShape(50)
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = 11.dp,
                    vertical = 7.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (databaseReady) "●" else "●",
                    color = if (databaseReady) Green else Color.Red,
                    fontSize = 9.sp
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (databaseReady) "OFFLINE READY" else "DB ERROR",
                    color = if (databaseReady) Green else Color.Red,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(databaseReady: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Your overview",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                "Welcome to your financial workspace.",
                color = TextMuted,
                fontSize = 13.sp
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = DarkGreen
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "CURRENT AVAILABLE BALANCE",
                    color = Color(0xFFCEE8D9),
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "₱0.00",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.2f)
                )
                Text(
                    "No verified financial records yet",
                    color = Color(0xFFCEE8D9),
                    fontSize = 12.sp
                )
            }
        }

        Text(
            "FINANCIAL SUMMARY",
            color = TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard(
                "Income",
                "₱0.00",
                "No payroll records",
                Modifier.weight(1f)
            )
            SummaryCard(
                "Expenses",
                "₱0.00",
                "No entries yet",
                Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard(
                "Savings",
                "₱0.00",
                "No fund records",
                Modifier.weight(1f)
            )
            SummaryCard(
                "Obligations",
                "₱0.00",
                "Not configured",
                Modifier.weight(1f)
            )
        }

        Text(
            "SYSTEM STATUS",
            color = TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                StatusRow(
                    "Local database",
                    if (databaseReady) "Ready" else "Error",
                    databaseReady
                )
                StatusRow("Operating mode", "Offline-first", true)
                StatusRow("Primary currency", "PHP (₱)", true)
                StatusRow("Google Sheets sync", "Not connected", false)
            }
        }

        Text(
            "PBPP Mobile • Version 0.1.0",
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            color = TextMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
fun SummaryCard(
    title: String,
    amount: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                color = TextMuted,
                fontSize = 12.sp
            )
            Text(
                amount,
                color = TextDark,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                subtitle,
                color = TextMuted,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun StatusRow(
    title: String,
    value: String,
    good: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextMuted, fontSize = 12.sp)
        Text(
            value,
            color = if (good) Green else TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ModuleScreen(
    title: String,
    description: String,
    emptyMessage: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            title,
            color = TextDark,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            description,
            color = TextMuted,
            fontSize = 14.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "＋",
                    color = Green,
                    fontSize = 32.sp
                )
                Text(
                    "Coming in the next milestone",
                    color = TextDark,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    emptyMessage,
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun MoreScreen(databaseReady: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "More",
            color = TextDark,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Planner tools and application settings",
            color = TextMuted,
            fontSize = 13.sp
        )

        listOf(
            "Employment Profiles",
            "Recurring Obligations",
            "Bonus Tracker",
            "Payroll Archive",
            "Employment Archive",
            "Reports",
            "Currency Settings",
            "Backup and Recovery"
        ).forEach { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(17.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        item,
                        color = TextDark,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Text("›", color = Green, fontSize = 23.sp)
                }
            }
        }

        Text(
            if (databaseReady) "Local database: Ready"
            else "Local database: Error",
            color = if (databaseReady) Green else Color.Red,
            fontSize = 12.sp
        )
    }
}
