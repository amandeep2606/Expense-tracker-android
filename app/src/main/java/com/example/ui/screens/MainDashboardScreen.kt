package com.example.ui.screens

import android.Manifest
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.pdf.PdfExportUtil
import com.example.ui.ExpenseViewModel
import com.example.ui.components.AnimatedPieChart
import com.example.ui.components.SimpleBarChart
import com.example.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import java.text.SimpleDateFormat
import java.util.*

fun getIconVector(name: String): ImageVector {
    return when (name.lowercase()) {
        "restaurant" -> Icons.Default.Restaurant
        "receipt" -> Icons.Default.Receipt
        "shopping_bag" -> Icons.Default.ShoppingBag
        "movie" -> Icons.Default.Movie
        "directions_car" -> Icons.Default.DirectionsCar
        "shopping" -> Icons.Default.ShoppingCart
        "school" -> Icons.Default.School
        "medical" -> Icons.Default.MedicalServices
        "fitness" -> Icons.Default.FitnessCenter
        "home" -> Icons.Default.Home
        "build" -> Icons.Default.Build
        else -> Icons.Default.Category
    }
}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    // Database Flow States
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadCurrency(context)
    }

    // Interactive switch states
    var currentTab by remember { mutableStateOf(0) } // 0: Expenses, 1: Analytics, 2: Categories
    var monthOffset by remember { mutableStateOf(0) } // 0 = Current Month, 1 = Past etc.

    // Modal Sheet controllers
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }

    // Multi-Permissions requested for SMS scanner integration
    val smsPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
    )

    // Current Date offset parser computations
    val selectedMonthLabel = remember(monthOffset) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -monthOffset)
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        sdf.format(cal.time)
    }

    val selectedYear = remember(monthOffset) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -monthOffset)
        cal.get(Calendar.YEAR)
    }

    val selectedMonthIndex = remember(monthOffset) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -monthOffset)
        cal.get(Calendar.MONTH)
    }

    // List filtration matching offset dates bounds
    val filteredExpenses = remember(expenses, monthOffset) {
        expenses.filter { exp ->
            val expCal = Calendar.getInstance().apply { timeInMillis = exp.date }
            expCal.get(Calendar.YEAR) == selectedYear && expCal.get(Calendar.MONTH) == selectedMonthIndex
        }
    }

    val totalSpentInFilteredMonth = remember(filteredExpenses) {
        filteredExpenses.sumOf { it.amount }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(ElectricTeal.copy(alpha = 0.15f), CircleShape)
                                .border(1.dp, ElectricTeal, CircleShape)
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = "Active Money Wallet Icon",
                                tint = ElectricTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Monthly Splurge",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SmoothWhite
                            )
                            Text(
                                text = "Luxe Expense Monitor",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = LavenderGlow
                            )
                        }
                    }
                },
                actions = {
                    // Currency Selection Dropdown Menu
                    var currencyMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .padding(end = 4.dp),
                            onClick = { currencyMenuExpanded = true }
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(ElectricTeal.copy(alpha = 0.12f), CircleShape)
                                    .border(1.dp, ElectricTeal.copy(alpha = 0.4f), CircleShape)
                                    .size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = selectedCurrency.symbol,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = ElectricTeal
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = currencyMenuExpanded,
                            onDismissRequest = { currencyMenuExpanded = false },
                            modifier = Modifier.background(SlateMedium)
                        ) {
                            com.example.ui.Currency.values().forEach { curr ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = curr.symbol,
                                                fontWeight = FontWeight.Black,
                                                color = ElectricTeal,
                                                fontSize = 16.sp
                                            )
                                            Text(
                                                text = "${curr.code} (${curr.symbol})",
                                                color = SmoothWhite,
                                                fontWeight = if (curr == selectedCurrency) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.setCurrency(context, curr)
                                        currencyMenuExpanded = false
                                        Toast.makeText(context, "Currency set to ${curr.code}", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }

                    // Sync bank transactions icon tool
                    IconButton(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(end = 4.dp),
                        onClick = {
                            if (smsPermissionsState.allPermissionsGranted) {
                                viewModel.syncInboxSms(context) { count ->
                                    if (count > 0) {
                                        Toast.makeText(context, "Loot acquired! Synchronized $count new transactions.", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "No new receipts in inbox.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                smsPermissionsState.launchMultiplePermissionRequest()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Sync SMS statements scanner launcher",
                            tint = ElectricTeal
                        )
                    }

                    // Export PDF Report icon tool
                    IconButton(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(end = 6.dp),
                        onClick = {
                            PdfExportUtil.exportToPdf(context, expenses, categories, selectedCurrency.symbol)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = "Save and export PDF dashboard sheet",
                            tint = HotRed
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SlateDark
                )
            )
        },
        floatingActionButton = {
            if (currentTab != 1) {
                ExtendedFloatingActionButton(
                    text = { Text(if (currentTab == 0) "Add Expense" else "Add Category", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Insert Trigger Button", modifier = Modifier.size(20.dp)) },
                    onClick = {
                        if (currentTab == 0) {
                            showAddExpenseDialog = true
                        } else {
                            showAddCategoryDialog = true
                        }
                    },
                    containerColor = ElectricTeal,
                    contentColor = OnyxBlack,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        bottomBar = {
            // Elegant Glassmorphic bottom navigation wrapper
            NavigationBar(
                containerColor = SlateDark,
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == 0) Icons.Default.ReceiptLong else Icons.Outlined.ReceiptLong,
                            contentDescription = "Dashboard receipts listing pane selector"
                        ) 
                    },
                    label = { Text("Expenses", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = OnyxBlack,
                        selectedTextColor = ElectricTeal,
                        indicatorColor = ElectricTeal,
                        unselectedIconColor = MutedSlate,
                        unselectedTextColor = MutedSlate
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == 1) Icons.Default.PieChart else Icons.Outlined.PieChart,
                            contentDescription = "Analytics graphics stats sheet toggle"
                        ) 
                    },
                    label = { Text("Analytics", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = OnyxBlack,
                        selectedTextColor = ElectricTeal,
                        indicatorColor = ElectricTeal,
                        unselectedIconColor = MutedSlate,
                        unselectedTextColor = MutedSlate
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == 2) Icons.Default.FolderOpen else Icons.Outlined.FolderOpen,
                            contentDescription = "Manage Custom and Base Categories pane"
                        ) 
                    },
                    label = { Text("Categories", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = OnyxBlack,
                        selectedTextColor = ElectricTeal,
                        indicatorColor = ElectricTeal,
                        unselectedIconColor = MutedSlate,
                        unselectedTextColor = MutedSlate
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(OnyxBlack)
        ) {
            // High-fidelity SMS Auto-Receipt Status Banner Banner
            if (!smsPermissionsState.allPermissionsGranted) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SlateDark
                    ),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HotRed.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(HotRed.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmsFailed,
                                contentDescription = "Active Permission Missing Notify indicator",
                                tint = HotRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1.0f)) {
                            Text(
                                text = "SMS AUTO-SYNC OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = HotRed,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Automatic banking receipt tracking is deactivated.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SmoothWhite.copy(alpha = 0.8f)
                            )
                        }
                        Button(
                            onClick = { smsPermissionsState.launchMultiplePermissionRequest() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HotRed,
                                contentColor = SmoothWhite
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Activate", fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            } else {
                // High contrast "Connected scanner engine active" Luxury Card widget
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SlateDark
                    ),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(EmeraldNeon.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Success tick icon",
                                tint = EmeraldNeon,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1.0f)) {
                            Text(
                                text = "SMS TRACKER ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldNeon,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Smart scanning banking transaction slips.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.syncInboxSms(context) { count ->
                                    if (count > 0) {
                                        Toast.makeText(context, "$count transactions imported successfully!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Expenses database up to date.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, ElectricTeal),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Sync Now", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ElectricTeal)
                        }
                    }
                }
            }

            // Beautiful Obsidian Months Switcher Widget Panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, SlateMedium, CircleShape),
                    onClick = { monthOffset += 1 }
                ) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Go back one month", tint = SmoothWhite, modifier = Modifier.size(16.dp))
                }
                
                Box(
                    modifier = Modifier
                        .background(SlateDark, RoundedCornerShape(12.dp))
                        .border(1.dp, SlateMedium, RoundedCornerShape(12.dp))
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = selectedMonthLabel.uppercase(),
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        color = ElectricTeal
                    )
                }

                IconButton(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, if (monthOffset > 0) SlateMedium else SlateMedium.copy(alpha = 0.3f), CircleShape),
                    onClick = { if (monthOffset > 0) monthOffset -= 1 },
                    enabled = monthOffset > 0
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowForwardIos,
                        contentDescription = "Go forward one month",
                        tint = if (monthOffset > 0) SmoothWhite else MutedSlate.copy(alpha = 0.3f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Switch layout blocks associated with current navigation panel indices
            when (currentTab) {
                0 -> {
                    // Expenses TAB
                    Column(modifier = Modifier.weight(1.0f)) {
                        // spending Dashboard Dual Gradient Card Panel
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.4f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(DeepBlueOverlay, OnyxBlack)
                                        )
                                    )
                                    .padding(24.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "OUTFLOW CONSOLIDATION",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.5.sp,
                                        color = LavenderGlow
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = selectedCurrency.symbol,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = EmeraldNeon,
                                            modifier = Modifier.padding(end = 2.dp, top = 4.dp)
                                        )
                                        Text(
                                            text = String.format("%,.2f", totalSpentInFilteredMonth),
                                            fontSize = 38.sp,
                                            fontWeight = FontWeight.Black,
                                            color = EmeraldNeon,
                                            letterSpacing = (-0.5).sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(ElectricTeal.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                                            .border(0.5.dp, ElectricTeal.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                                            .padding(horizontal = 14.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${filteredExpenses.size} dynamic postings accounted",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ElectricTeal
                                        )
                                    }
                                }
                            }
                        }

                        // Expenses records lists
                        if (filteredExpenses.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1.0f)
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.ReceiptLong,
                                        contentDescription = "Empty list icon decoration",
                                        tint = SlateMedium,
                                        modifier = Modifier.size(72.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "No postings recorded here",
                                        fontWeight = FontWeight.Bold,
                                        color = SmoothWhite,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Insert a transaction using the floating trigger or perform an inbox read statement sync.",
                                        color = MutedSlate,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        } else {
                            val categoryMap = remember(categories) { categories.associateBy { it.id } }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1.0f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(filteredExpenses) { exp ->
                                    val cat = categoryMap[exp.categoryId]
                                    val catName = cat?.name ?: "Others"
                                    val catColorHex = cat?.colorHex ?: "#A1887F"
                                    val catIcon = cat?.iconName ?: "category"
                                    
                                    val dateValue = Date(exp.date)
                                    val formatTime = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(dateValue)
                                    val color = try {
                                        Color(android.graphics.Color.parseColor(catColorHex))
                                    } catch (e: Exception) {
                                        Color.Gray
                                    }

                                    // Handcrafted list row styled with neon outline borders and category color indicators
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = SlateDark
                                        ),
                                        border = BorderStroke(0.5.dp, SlateMedium)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Dynamic Category Color strip indicators on the left side
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .height(44.dp)
                                                    .background(color, RoundedCornerShape(4.dp))
                                            )
                                            
                                            Spacer(modifier = Modifier.width(10.dp))

                                            // Category Luminous Bubble Icon Backing
                                            Box(
                                                modifier = Modifier
                                                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                                    .padding(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = getIconVector(catIcon),
                                                    contentDescription = catName,
                                                    tint = color,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(12.dp))

                                            // Details and properties metadata
                                            Column(modifier = Modifier.weight(1.0f)) {
                                                Text(
                                                    text = exp.description,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SmoothWhite,
                                                    fontSize = 14.sp,
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    // Beautiful translucent chip indicating origin source
                                                    val isSms = exp.source.uppercase() == "SMS"
                                                    val sourceColor = if (isSms) EmeraldNeon else ElectricTeal
                                                    Box(
                                                        modifier = Modifier
                                                            .background(sourceColor.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                                                            .border(0.5.dp, sourceColor.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = exp.source.uppercase(),
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = sourceColor
                                                        )
                                                    }
                                                    Text(
                                                        text = formatTime,
                                                        fontSize = 10.sp,
                                                        color = MutedSlate
                                                    )
                                                }
                                            }

                                            // Ledger amount statistics and trash action bin
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(
                                                horizontalAlignment = Alignment.End,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = "${selectedCurrency.symbol}${String.format("%.2f", exp.amount)}",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 15.sp,
                                                    color = color
                                                )
                                                IconButton(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .minimumInteractiveComponentSize(),
                                                    onClick = { 
                                                        viewModel.deleteExpense(exp.id)
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Trash active item posting",
                                                        tint = HotRed.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Analytics TAB
                    val shares = remember(filteredExpenses, categories) {
                        viewModel.getCategorySharesForMonth(expenses, categories, monthOffset)
                    }
                    val trend = remember(expenses) {
                        viewModel.get13MonthsTrend(expenses)
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1.0f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = SlateDark
                                ),
                                border = BorderStroke(0.5.dp, SlateMedium)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Category Shares",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        color = ElectricTeal
                                    )
                                    Text(
                                        text = "Expenditures split across classification categories.",
                                        fontSize = 10.sp,
                                        color = MutedSlate,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
                                    AnimatedPieChart(shares = shares, currencySymbol = selectedCurrency.symbol)
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = SlateDark
                                ),
                                border = BorderStroke(0.5.dp, SlateMedium)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Splurge Trend (13 Months)",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        color = ElectricTeal
                                    )
                                    Text(
                                        text = "Historical monthly outflow compare stats.",
                                        fontSize = 10.sp,
                                        color = MutedSlate,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
                                    SimpleBarChart(trend = trend, currencySymbol = selectedCurrency.symbol)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Category Management TAB
                    LazyColumn(
                        modifier = Modifier
                            .weight(1.0f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp)
                    ) {
                        items(categories) { category ->
                            val color = try {
                                Color(android.graphics.Color.parseColor(category.colorHex))
                            } catch (e: Exception) {
                                Color.Gray
                            }
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = SlateDark
                                ),
                                border = BorderStroke(0.5.dp, SlateMedium)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                            .padding(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = getIconVector(category.iconName),
                                            contentDescription = category.name,
                                            tint = color,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = category.name,
                                        fontWeight = FontWeight.Bold,
                                        color = SmoothWhite,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1.0f)
                                    )
                                    
                                    // Let users delete only custom categories safely (base ones are locked)
                                    if (category.id > 6) {
                                        IconButton(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize(),
                                            onClick = { 
                                                viewModel.deleteCategory(category.id) 
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete custom category",
                                                tint = HotRed.copy(alpha = 0.8f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .background(MutedSlate.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Locked",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MutedSlate
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Expense Dialog Sheet UI
    if (showAddExpenseDialog) {
        var inputAmt by remember { mutableStateOf("") }
        var inputDesc by remember { mutableStateOf("") }
        var selectedCatId by remember { mutableStateOf(if (categories.isNotEmpty()) categories[0].id else 1) }
        var selectedEpochDate by remember { mutableStateOf(System.currentTimeMillis()) }

        Dialog(onDismissRequest = { showAddExpenseDialog = false }) {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SlateDark
                ),
                border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Add Custom Outflow",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = ElectricTeal
                    )

                    OutlinedTextField(
                        value = inputAmt,
                        onValueChange = { inputAmt = it },
                        label = { Text("Amount (${selectedCurrency.symbol})", color = MutedSlate) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricTeal,
                            unfocusedBorderColor = SlateMedium,
                            focusedTextColor = SmoothWhite,
                            unfocusedTextColor = SmoothWhite,
                            focusedLabelColor = ElectricTeal
                        )
                    )

                    OutlinedTextField(
                        value = inputDesc,
                        onValueChange = { inputDesc = it },
                        label = { Text("Description", color = MutedSlate) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricTeal,
                            unfocusedBorderColor = SlateMedium,
                            focusedTextColor = SmoothWhite,
                            unfocusedTextColor = SmoothWhite,
                            focusedLabelColor = ElectricTeal
                        )
                    )

                    // Pick Category carousel rows
                    Text(
                        text = "Category Association", 
                        fontWeight = FontWeight.Bold, 
                        fontSize = 12.sp,
                        color = LavenderGlow
                    )
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val catCol = try {
                                Color(android.graphics.Color.parseColor(cat.colorHex))
                            } catch (e: Exception) {
                                Color.Gray
                            }
                            val isSelected = selectedCatId == cat.id
                            
                            Card(
                                modifier = Modifier
                                    .clickable { selectedCatId = cat.id }
                                    .height(38.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) catCol.copy(alpha = 0.15f) else SlateMedium,
                                    contentColor = if (isSelected) catCol else SmoothWhite
                                ),
                                border = BorderStroke(1.dp, if (isSelected) catCol else Color.Transparent)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = getIconVector(cat.iconName),
                                        contentDescription = cat.name,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = cat.name, 
                                        fontSize = 11.sp, 
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAddExpenseDialog = false },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Cancel", color = MutedSlate, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val amtDouble = inputAmt.toDoubleOrNull()
                                if (amtDouble == null || amtDouble <= 0.0) {
                                    Toast.makeText(context, "Enter a valid outflow amount", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (inputDesc.isBlank()) {
                                    Toast.makeText(context, "Input description cannot be empty", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.addExpense(
                                    amount = amtDouble,
                                    description = inputDesc.trim(),
                                    date = selectedEpochDate,
                                    categoryId = selectedCatId,
                                    source = "Manual"
                                )
                                showAddExpenseDialog = false
                                Toast.makeText(context, "Ledger outflow registered!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricTeal,
                                contentColor = OnyxBlack
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Save Entry", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }

    // Add Category Dialog Sheet UI
    if (showAddCategoryDialog) {
        var catNameInput by remember { mutableStateOf("") }
        val colorsList = listOf("#00E5FF", "#00F5A0", "#BA68C8", "#FF2A54", "#FFA726", "#29B6F6", "#AB47BC", "#26A69A")
        val iconsList = listOf("restaurant", "receipt", "shopping_bag", "movie", "directions_car", "shopping", "school", "medical", "fitness", "home", "build")
        
        var selectedColor by remember { mutableStateOf(colorsList[0]) }
        var selectedIcon by remember { mutableStateOf(iconsList[0]) }

        Dialog(onDismissRequest = { showAddCategoryDialog = false }) {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SlateDark
                ),
                border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Add Custom Category",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = ElectricTeal
                    )

                    OutlinedTextField(
                        value = catNameInput,
                        onValueChange = { catNameInput = it },
                        label = { Text("Category Name", color = MutedSlate) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricTeal,
                            unfocusedBorderColor = SlateMedium,
                            focusedTextColor = SmoothWhite,
                            unfocusedTextColor = SmoothWhite,
                            focusedLabelColor = ElectricTeal
                        )
                    )

                    // Pick Color palette options
                    Text(
                        text = "Pick Aesthetics Color", 
                        fontWeight = FontWeight.Bold, 
                        fontSize = 12.sp,
                        color = LavenderGlow
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        colorsList.forEach { colString ->
                            val colHex = try { Color(android.graphics.Color.parseColor(colString)) } catch (e: Exception) { Color.Gray }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(colHex, CircleShape)
                                    .clickable { selectedColor = colString }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedColor == colString) {
                                    Icon(
                                        imageVector = Icons.Default.Check, 
                                        contentDescription = "Active tick", 
                                        tint = OnyxBlack, 
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Pick Icon options
                    Text(
                        text = "Pick Vector Representation", 
                        fontWeight = FontWeight.Bold, 
                        fontSize = 12.sp,
                        color = LavenderGlow
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iconsList.forEach { iconString ->
                            val isSelected = selectedIcon == iconString
                            val colTheme = try { Color(android.graphics.Color.parseColor(selectedColor)) } catch (e: Exception) { Color.Gray }
                            Box(
                                modifier = Modifier
                                    .background(if (isSelected) colTheme.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable { selectedIcon = iconString }
                                    .padding(8.dp)
                            ) {
                                Icon(
                                    imageVector = getIconVector(iconString),
                                    contentDescription = iconString,
                                    tint = if (isSelected) colTheme else MutedSlate,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAddCategoryDialog = false },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Cancel", color = MutedSlate, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (catNameInput.isBlank()) {
                                    Toast.makeText(context, "Category name cannot be empty", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.addCategory(
                                    name = catNameInput.trim(),
                                    colorHex = selectedColor,
                                    iconName = selectedIcon
                                )
                                showAddCategoryDialog = false
                                Toast.makeText(context, "New category registered!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricTeal,
                                contentColor = OnyxBlack
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Create Category", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}
