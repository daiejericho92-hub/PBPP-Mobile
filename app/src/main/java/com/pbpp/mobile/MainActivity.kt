package com.pbpp.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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
import com.pbpp.mobile.data.PBPPDatabase
import com.pbpp.mobile.data.PBPPBackupManager
import com.pbpp.mobile.data.PBPPStorageRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

private val Green = Color(0xFF176B4D)
private val DarkGreen = Color(0xFF104C38)
private val PaleGreen = Color(0xFFE8F4EE)
private val AppBackground = Color(0xFFF6F8F7)
private val TextDark = Color(0xFF172B24)
private val TextMuted = Color(0xFF78867F)

private data class DrawerDestination(
    val title: String,
    val icon: ImageVector,
    val description: String
)

private data class DrawerGroup(
    val title: String,
    val destinations: List<DrawerDestination>
)

private val drawerGroups = listOf(
    DrawerGroup(
        "OVERVIEW",
        listOf(
            DrawerDestination(
                "Dashboard",
                Icons.Outlined.Home,
                "Review your consolidated financial overview, balances, income, expenses and system status."
            )
        )
    ),
    DrawerGroup(
        "EMPLOYMENT SETUP",
        listOf(
            DrawerDestination(
                "Employment Profiles",
                Icons.Outlined.Business,
                "Register employers, employment details, salary arrangements and payroll schedules."
            ),
            DrawerDestination(
                "Move-in & Relocation Costs",
                Icons.Outlined.Luggage,
                "Estimate and record one-time relocation and work-start expenses."
            )
        )
    ),
    DrawerGroup(
        "INCOME & PAYROLL",
        listOf(
            DrawerDestination(
                "Payroll Input",
                Icons.Outlined.Payments,
                "Enter actual payslip earnings, deductions, bonuses and take-home pay."
            ),
            DrawerDestination(
                "Bonus Tracker",
                Icons.Outlined.Star,
                "Track expected, received and cancelled bonuses without double counting."
            ),
            DrawerDestination(
                "Payroll Archive",
                Icons.Outlined.Archive,
                "Review verified and finalized payroll snapshots and their audit history."
            ),
            DrawerDestination(
                "Employment Archive",
                Icons.Outlined.Work,
                "Review previous employment profiles and their related records."
            )
        )
    ),
    DrawerGroup(
        "BUDGET & ALLOCATION",
        listOf(
            DrawerDestination(
                "Budget Allocation",
                Icons.Outlined.PieChart,
                "Allocate available income using fixed amounts or percentages."
            ),
            DrawerDestination(
                "Recurring Obligations",
                Icons.Outlined.Event,
                "Manage recurring bills, payment schedules, due dates and payment history."
            )
        )
    ),
    DrawerGroup(
        "MONEY MANAGEMENT",
        listOf(
            DrawerDestination(
                "Funds Ledger",
                Icons.Outlined.AccountBalanceWallet,
                "Track fund balances, deposits, withdrawals and paired transfers."
            ),
            DrawerDestination(
                "Daily Expense Log",
                Icons.Outlined.ReceiptLong,
                "Record actual daily spending, payment methods, categories and receipts."
            )
        )
    ),
    DrawerGroup(
        "ANALYTICS & REPORTS",
        listOf(
            DrawerDestination(
                "Budget vs Actual",
                Icons.Outlined.Assessment,
                "Compare planned budgets with recorded expenses and remaining amounts."
            ),
            DrawerDestination(
                "Monthly Reports",
                Icons.Outlined.CalendarMonth,
                "Review monthly income, deductions, expenses, savings and cash flow."
            ),
            DrawerDestination(
                "Annual Reports",
                Icons.Outlined.InsertChart,
                "Review annual financial performance and month-by-month comparisons."
            )
        )
    ),
    DrawerGroup(
        "SYSTEM",
        listOf(
            DrawerDestination(
                "Settings",
                Icons.Outlined.Settings,
                "Configure currencies, categories, notifications, backup, recovery and synchronization."
            )
        )
    )
)

private val allDestinations = drawerGroups.flatMap { it.destinations }

class MainActivity : ComponentActivity() {

    private lateinit var database: PBPPDatabase

    private lateinit var createBackupLauncher:
        ActivityResultLauncher<String>

    private lateinit var restoreBackupLauncher:
        ActivityResultLauncher<Array<String>>

    private val storageStatus = mutableStateOf(
        "Local storage tools are ready."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        database = PBPPDatabase(this)

        val databaseReady = try {
            database.writableDatabase
            true
        } catch (_: Exception) {
            false
        }

        createBackupLauncher = registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { uri ->
            if (uri == null) {
                storageStatus.value = "Backup cancelled."
            } else {
                database.close()

                val result = PBPPBackupManager(this).exportBackup(uri)

                val reopened = try {
                    database.writableDatabase
                    true
                } catch (_: Exception) {
                    false
                }

                storageStatus.value = if (reopened) {
                    result.message
                } else {
                    "${result.message} Warning: database could not be reopened."
                }
            }
        }

        restoreBackupLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri == null) {
                storageStatus.value = "Restore cancelled."
            } else {
                database.close()

                val result = PBPPBackupManager(this).restoreBackup(uri)

                val reopened = try {
                    database.writableDatabase
                    true
                } catch (_: Exception) {
                    false
                }

                storageStatus.value = if (reopened) {
                    result.message
                } else {
                    "${result.message} Warning: database could not be reopened."
                }
            }
        }

        setContent {
            PBPPTheme {
                PBPPApp(
                    databaseReady = databaseReady,
                    storageStatus = storageStatus.value,
                    onStorageTestClick = {
                        val repository = PBPPStorageRepository(this)
                        val result = try {
                            repository.runPersistenceSelfTest()
                        } finally {
                            repository.close()
                        }
                        storageStatus.value = result.message
                    },
                    onBackupClick = {
                        createBackupLauncher.launch(
                            "PBPP-Mobile-Backup.pbppbackup"
                        )
                    },
                    onRestoreClick = {
                        restoreBackupLauncher.launch(arrayOf("*/*"))
                    }
                )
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
fun PBPPApp(
    databaseReady: Boolean,
    storageStatus: String,
    onStorageTestClick: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    var showStartupSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1400)
        showStartupSplash = false
    }
    var selectedDestination by remember {
        mutableStateOf("Dashboard")
    }

    val drawerState = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.fillMaxHeight(),
                drawerContainerColor = Color.White
            ) {
                DrawerHeader()

                HorizontalDivider(color = PaleGreen)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    drawerGroups.forEach { group ->
                        Text(
                            text = group.title,
                            modifier = Modifier.padding(
                                start = 14.dp,
                                top = 13.dp,
                                bottom = 5.dp
                            ),
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        group.destinations.forEach { destination ->
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = destination.title,
                                        fontSize = 13.sp,
                                        fontWeight = if (
                                            selectedDestination == destination.title
                                        ) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                selected = selectedDestination == destination.title,
                                onClick = {
                                    selectedDestination = destination.title
                                    scope.launch { drawerState.close() }
                                },
                                icon = {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = destination.title
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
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
                    }
                }

                HorizontalDivider(color = PaleGreen)

                Text(
                    text = "PBPP MOBILE  •  VERSION 0.2.3",
                    modifier = Modifier.padding(
                        horizontal = 22.dp,
                        vertical = 14.dp
                    ),
                    color = TextMuted,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
    ) {
        Scaffold(
            containerColor = AppBackground,
            topBar = {
                AppTopBar(
                    databaseReady = databaseReady,
                    onMenuClick = {
                        scope.launch { drawerState.open() }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (selectedDestination == "Dashboard") {
                    DashboardScreen(databaseReady)
                } else {
                    val destination = allDestinations.firstOrNull {
                        it.title == selectedDestination
                    }

                    if (destination != null) {
                        ModuleScreen(
                            title = destination.title,
                            description = destination.description,
                            storageStatus = storageStatus,
                            onStorageTestClick = onStorageTestClick,
                            onBackupClick = onBackupClick,
                            onRestoreClick = onRestoreClick
                        )
                    } else {
                        DashboardScreen(databaseReady)
                    }
                }
            }
        }
    }

    if (showStartupSplash) {
        PBPPStartupSplash()
    }
    }
}

@Composable
fun PBPPStartupSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.pbpp_logo),
                contentDescription = "PBPP official square logo",
                modifier = Modifier.size(220.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = "PBPP MOBILE",
                color = Green,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "PERSONAL BUDGET & PAYROLL PLANNER",
                color = TextMuted,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
fun DrawerHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
            text = "PERSONAL BUDGET & PAYROLL PLANNER",
            color = Green,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )

        Text(
            text = "Your finances, organized.",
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
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(horizontal = 8.dp),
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
                    .height(40.dp),
                contentScale = ContentScale.Fit
            )

            Surface(
                color = if (databaseReady) PaleGreen else Color(0xFFFFEEEE),
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 8.dp,
                        vertical = 6.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "●",
                        color = if (databaseReady) Green else Color.Red,
                        fontSize = 8.sp
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (databaseReady) "LOCAL" else "ERROR",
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
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Your overview",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                text = "Welcome to your financial workspace.",
                color = TextMuted,
                fontSize = 13.sp
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = DarkGreen
            )
        ) {
            Column(
                modifier = Modifier.padding(21.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "CURRENT AVAILABLE BALANCE",
                    color = Color(0xFFCEE8D9),
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "₱0.00",
                    color = Color.White,
                    fontSize = 33.sp,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.2f)
                )
                Text(
                    text = "No verified financial records yet",
                    color = Color(0xFFCEE8D9),
                    fontSize = 12.sp
                )
            }
        }

        Text(
            text = "FINANCIAL SUMMARY",
            color = TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard(
                title = "Income",
                amount = "₱0.00",
                subtitle = "No payroll records",
                modifier = Modifier.weight(1f)
            )
            SummaryCard(
                title = "Expenses",
                amount = "₱0.00",
                subtitle = "No entries yet",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard(
                title = "Savings",
                amount = "₱0.00",
                subtitle = "No fund records",
                modifier = Modifier.weight(1f)
            )
            SummaryCard(
                title = "Obligations",
                amount = "₱0.00",
                subtitle = "Not configured",
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "SYSTEM STATUS",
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
                StatusRow("Operating mode", "Offline-first foundation", true)
                StatusRow("Primary currency", "PHP (₱) default", true)
                StatusRow("Google Sheets sync", "Not connected", false)
            }
        }

        Text(
            text = "PBPP Mobile • Version 0.2.3",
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = title,
                color = TextMuted,
                fontSize = 12.sp
            )
            Text(
                text = amount,
                color = TextDark,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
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
            text = title,
            color = TextMuted,
            fontSize = 12.sp
        )
        Text(
            text = value,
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
    storageStatus: String = "",
    onStorageTestClick: () -> Unit = {},
    onBackupClick: () -> Unit = {},
    onRestoreClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        Text(
            text = title,
            color = TextDark,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = description,
            color = TextMuted,
            fontSize = 14.sp
        )

        if (title == "Settings") {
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
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Local Data & Recovery",
                        color = TextDark,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Your records are stored locally on this device. Create a backup before restoring another database.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )

                    Button(
                        onClick = onStorageTestClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Test Local Storage")
                    }

                    Button(
                        onClick = onBackupClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Create Backup")
                    }

                    OutlinedButton(
                        onClick = onRestoreClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Restore Backup")
                    }

                    Text(
                        text = storageStatus,
                        color = Green,
                        fontSize = 12.sp
                    )
                }
            }
        }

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
                    text = "Module foundation",
                    color = TextDark,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "This screen is reserved for the approved PBPP workflow. Financial operations will be connected in their implementation milestones.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }
    }
}
