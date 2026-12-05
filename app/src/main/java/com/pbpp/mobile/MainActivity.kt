package com.pbpp.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.launch
import com.pbpp.mobile.data.PBPPDatabase

private val Green = Color(0xFF176B4D)
private val DarkGreen = Color(0xFF104C38)
private val PaleGreen = Color(0xFFE8F4EE)
private val AppBackground = Color(0xFFF6F8F7)
private val TextDark = Color(0xFF172B24)
private val TextMuted = Color(0xFF78867F)

private data class DrawerDestination(
    val title: String,
    val icon: ImageVector
)

private val destinations = listOf(
    DrawerDestination("Dashboard", Icons.Outlined.Home),
    DrawerDestination("Employment Profiles", Icons.Outlined.Person),
    DrawerDestination("Payroll", Icons.Outlined.Payments),
    DrawerDestination("Funds", Icons.Outlined.AccountBalanceWallet),
    DrawerDestination("Daily Expenses", Icons.Outlined.Receipt),
    DrawerDestination("Recurring Obligations", Icons.Outlined.Event),
    DrawerDestination("Bonus Tracker", Icons.Outlined.Star),
    DrawerDestination("Payroll Archive", Icons.Outlined.Archive),
    DrawerDestination("Employment Archive", Icons.Outlined.Work),
    DrawerDestination("Reports", Icons.Outlined.Assessment),
    DrawerDestination("Currency Settings", Icons.Outlined.Settings),
    DrawerDestination("Backup and Recovery", Icons.Outlined.Build)
)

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
    var selectedDestination by remember {
        mutableStateOf("Dashboard")
    }

    val drawerState = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch {
            drawerState.close()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color.White
            ) {
                DrawerHeader()

                HorizontalDivider(
                    color = PaleGreen,
                    thickness = 1.dp
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "PLANNER MENU",
                        modifier = Modifier.padding(
                            start = 14.dp,
                            top = 8.dp,
                            bottom = 8.dp
                        ),
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )

                    destinations.forEach { destination ->
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    destination.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (
                                        selectedDestination == destination.title
                                    ) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            selected = selectedDestination == destination.title,
                            onClick = {
                                selectedDestination = destination.title
                                scope.launch {
                                    drawerState.close()
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.title
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = PaleGreen,
                                selectedIconColor = Green,
                                selectedTextColor = Green,
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextDark
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "PBPP MOBILE  •  VERSION 0.1.0",
                        modifier = Modifier.padding(
                            start = 14.dp,
                            top = 8.dp,
                            bottom = 12.dp
                        ),
                        color = TextMuted,
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = AppBackground,
            topBar = {
                AppTopBar(
                    databaseReady = databaseReady,
                    onMenuClick = {
                        scope.launch {
                            drawerState.open()
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (selectedDestination) {
                    "Dashboard" -> DashboardScreen(databaseReady)

                    "Payroll" -> ModuleScreen(
                        "Payroll",
                        "Manage employment profiles, payroll schedules and actual payslips.",
                        "Payroll features will be introduced in a future milestone."
                    )

                    "Funds" -> ModuleScreen(
                        "Funds",
                        "Track fund deposits, savings balances and withdrawals.",
                        "The Funds Ledger is not configured yet."
                    )

                    "Daily Expenses" -> ModuleScreen(
                        "Daily Expenses",
                        "Record and review your actual daily spending.",
                        "Expense recording will be introduced in a future milestone."
                    )

                    "Employment Profiles" -> ModuleScreen(
                        "Employment Profiles",
                        "Register employers and manage employment information.",
                        "Employment profile management is not yet available."
                    )

                    "Recurring Obligations" -> ModuleScreen(
                        "Recurring Obligations",
                        "Monitor recurring bills, payments and due dates.",
                        "Obligation tracking is not yet available."
                    )

                    "Bonus Tracker" -> ModuleScreen(
                        "Bonus Tracker",
                        "Track bonuses and other additional income.",
                        "Bonus tracking is not yet available."
                    )

                    "Payroll Archive" -> ModuleScreen(
                        "Payroll Archive",
                        "Review finalized and archived payroll snapshots.",
                        "Payroll archiving is not yet available."
                    )

                    "Employment Archive" -> ModuleScreen(
                        "Employment Archive",
                        "Review archived employment records.",
                        "Employment archiving is not yet available."
                    )

                    "Reports" -> ModuleScreen(
                        "Reports",
                        "Review monthly and annual financial reports.",
                        "Reporting features are not yet available."
                    )

                    "Currency Settings" -> ModuleScreen(
                        "Currency Settings",
                        "Configure your primary currency and transaction display preferences.",
                        "Currency configuration is not yet available."
                    )

                    "Backup and Recovery" -> ModuleScreen(
                        "Backup and Recovery",
                        "Protect your local records and prepare for data recovery.",
                        "Backup and recovery tools are not yet available."
                    )

                    else -> DashboardScreen(databaseReady)
                }
            }
        }
    }
}

@Composable
fun DrawerHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.pbpp_logo),
            contentDescription = "PBPP official logo",
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp),
            contentScale = ContentScale.Fit
        )

        Text(
            "PERSONAL BUDGET & PAYROLL PLANNER",
            color = Green,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )

        Text(
            "Your finances, organized.",
            color = TextMuted,
            fontSize = 12.sp
        )
    }
}

@Composable
fun AppTopBar(
    databaseReady: Boolean,
    onMenuClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = "Open navigation menu",
                    tint = Green
                )
            }

            Image(
                painter = painterResource(id = R.drawable.pbpp_logo),
                contentDescription = "PBPP",
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                contentScale = ContentScale.Fit
            )

            Surface(
                color = if (databaseReady) PaleGreen else Color(0xFFFFEEEE),
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 9.dp,
                        vertical = 7.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "●",
                        color = if (databaseReady) Green else Color.Red,
                        fontSize = 8.sp
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (databaseReady) "READY" else "ERROR",
                        color = if (databaseReady) Green else Color.Red,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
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
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
        Text(
            title,
            color = TextMuted,
            fontSize = 12.sp
        )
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
                Icon(
                    imageVector = Icons.Outlined.Construction,
                    contentDescription = null,
                    tint = Green,
                    modifier = Modifier.size(34.dp)
                )

                Text(
                    "Coming in a future milestone",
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
