@file:OptIn(ExperimentalMaterialApi::class)
package com.petar.smrdici.ui.screens.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.petar.smrdici.R
import com.petar.smrdici.data.model.Event
import com.petar.smrdici.games.ui.SecretUnlockOverlay
import com.petar.smrdici.games.ui.secretGamesTrigger
import com.petar.smrdici.ui.auth.AuthState
import com.petar.smrdici.ui.auth.AuthViewModel
import com.petar.smrdici.ui.components.LocalBottomBarPadding
import com.petar.smrdici.ui.components.PieChart
import com.petar.smrdici.ui.components.PieChartData
import com.petar.smrdici.ui.navigation.Screen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.ceil

// Data classes for stacked bar chart
data class CategoryExpense(
    val categoryName: String,
    val color: Color,
    val amount: Double,
    val percentage: Double
)

data class PeriodExpenses(
    val periodName: String,
    val totalAmount: Double,
    val categoryExpenses: List<CategoryExpense>
)

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel()
) {
    val authState = authViewModel.authState.collectAsState().value
    val context = LocalContext.current
    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(context))
    val todayEvents = homeViewModel.todayEvents.collectAsState().value
    val syncStatus = homeViewModel.syncStatus.collectAsState().value

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var isRefreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            homeViewModel.syncEvents()
        }
    )
    var showSecretAnimation by remember { mutableStateOf(false) }

    LaunchedEffect(syncStatus) {
        when (syncStatus) {
            is SyncStatus.Success -> {
                scope.launch {
                    snackbarHostState.showSnackbar(syncStatus.message)
                }
                isRefreshing = false
            }
            is SyncStatus.Error -> {
                scope.launch {
                    snackbarHostState.showSnackbar(syncStatus.message)
                }
                isRefreshing = false
            }
            else -> {}
        }
    }

    val bottomBarPadding = LocalBottomBarPadding.current

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomBarPadding)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .pullRefresh(pullRefreshState)
        ) {
            if (authState !is AuthState.Authenticated) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Пријавите се да бисте видели садржај",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(modifier = Modifier.height(16.dp))

                    TodayActivitiesCard(
                        events = todayEvents,
                        onEventClick = { event ->
                            event.id?.let { _ ->
                                navController.navigate(Screen.Calendar.route)
                            }
                        },
                        onSecretUnlock = {
                            showSecretAnimation = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .padding(vertical = 8.dp)
                    )

                    ExpensePieChartCard(
                        expenseData = homeViewModel.expenseChartData.collectAsState().value,
                        isLoading = homeViewModel.isLoadingExpenseData.collectAsState().value,
                        onCardClick = {
                            navController.navigate(Screen.Finance.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 300.dp, max = 360.dp)
                            .padding(vertical = 8.dp)
                    )

                    ExpenseHistoryCard(
                        historyData = homeViewModel.expenseHistoryData.collectAsState().value,
                        isLoading = homeViewModel.isLoadingHistoryData.collectAsState().value,
                        onCardClick = {
                            navController.navigate(Screen.Finance.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .padding(vertical = 8.dp)
                    )

                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                homeViewModel.loadExpenseData()
                                homeViewModel.loadExpenseHistoryData()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    Spacer(modifier = Modifier.height(bottomBarPadding + 16.dp))
                }
            }

            androidx.compose.material.pullrefresh.PullRefreshIndicator(
                refreshing = isRefreshing,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            if (showSecretAnimation) {
                SecretUnlockOverlay(
                    imageResId = R.drawable.home_image,
                    onAnimationFinished = {
                        showSecretAnimation = false
                        navController.navigate("games_hub")
                    }
                )
            }
        }
    }
}

@Composable
fun TodayActivitiesCard(
    events: List<Event>,
    onEventClick: (Event) -> Unit,
    modifier: Modifier = Modifier,
    imageResId: Int = R.drawable.home_image,
    onSecretUnlock: () -> Unit = {}
) {
    val cardColor = Color(0xFF3F8CFF)
    val textColor = Color.White

    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardColor
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            // Slika je pozicionirana desno pozadi (može se delimično ili potpuno preklopiti)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.6f)
                    .align(Alignment.CenterEnd),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = imageResId),
                    contentDescription = "Home Image",
                    modifier = Modifier
                        .fillMaxSize()
                        .secretGamesTrigger(onUnlock = onSecretUnlock)
                )
            }

            // Sadržaj (naslov i stavke) ide preko slike ako zatreba
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                Text(
                    text = "Данашње активности",
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Kolona za događaje ograničena na levu stranu
                Column(
                    modifier = Modifier.fillMaxWidth(0.55f)
                ) {
                    if (events.isEmpty()) {
                        Text(
                            text = "Нема активности за данас",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.9f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        val eventsToShow = events.take(3)
                        eventsToShow.forEach { event ->
                            EventItemCompact(
                                event = event,
                                onClick = { onEventClick(event) },
                                textColor = textColor
                            )
                        }

                        if (events.size > 3) {
                            Text(
                                text = "Још ${events.size - 3} догађаја...",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.9f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventItemCompact(
    event: Event,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(event.color.toColorInt()))
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            event.startTime?.let { startTime ->
                val timeFormat = SimpleDateFormat("HH:mm", LocalLocale.current.platformLocale)
                val timeText = if (event.allDay) {
                    "Цео дан"
                } else {
                    val startTimeText = timeFormat.format(Date(startTime.seconds * 1000))
                    val endTimeText = event.endTime?.let {
                        timeFormat.format(Date(it.seconds * 1000))
                    } ?: ""

                    if (endTimeText.isNotEmpty()) {
                        "$startTimeText - $endTimeText"
                    } else {
                        startTimeText
                    }
                }

                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun ExpensePieChartCard(
    expenseData: List<CategorySummary>,
    isLoading: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedCategories by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Трошкови у тренутном периоду",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (expenseData.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Нема података за приказ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val totalExpenses = expenseData.sumOf { it.amount }

                val pieChartData = expenseData.map { category ->
                    PieChartData.Slice(
                        value = category.amount.toFloat(),
                        color = category.color,
                        label = category.categoryName
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val formattedCenterText = remember(totalExpenses) {
                            val srLocale = java.util.Locale.Builder()
                                .setLanguage("sr")
                                .setScript("Cyrl")
                                .setRegion("RS")
                                .build()

                            val formatter = java.text.NumberFormat.getInstance(srLocale).apply {
                                isGroupingUsed = true
                            }
                            formatter.format(totalExpenses.toInt())
                        }

                        PieChart(
                            data = pieChartData,
                            centerText = formattedCenterText,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.8f)
                            .fillMaxHeight()
                            .padding(start = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            val categoriesToShow = if (expandedCategories) expenseData else expenseData.take(7)

                            categoriesToShow.forEach { category ->
                                CompactCategoryLegendItem(
                                    category = category,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (expenseData.size > 5 && !expandedCategories) {
                                Text(
                                    text = "... и још ${expenseData.size - 5}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .padding(top = 4.dp)
                                        .clickable { expandedCategories = true }
                                )
                            } else if (expandedCategories && expenseData.size > 5) {
                                Text(
                                    text = "Прикажи мање",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .padding(top = 4.dp)
                                        .clickable { expandedCategories = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCategoryLegendItem(
    category: CategorySummary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(
                    color = category.color,
                    shape = CircleShape
                )
        )

        Spacer(modifier = Modifier.width(4.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = category.categoryName,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(LocalLocale.current.platformLocale, "%.1f%%", category.percentage),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = String.format(LocalLocale.current.platformLocale, "%.0f", category.amount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ExpenseHistoryCard(
    historyData: List<PeriodExpenses>,
    isLoading: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Историја трошкова",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (historyData.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Нема података за приказ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val maxExpenseInHistory = historyData.maxOfOrNull { it.totalAmount } ?: 100000.0
                val step = when {
                    maxExpenseInHistory > 1000000 -> 200000
                    maxExpenseInHistory > 500000 -> 100000
                    else -> 50000
                }

                val maxGridValue = (ceil(maxExpenseInHistory / step) * step).coerceAtLeast(100000.0)

                val gridLineValues = mutableListOf<Int>()
                var currentValue = 0
                while (currentValue <= maxGridValue) {
                    gridLineValues.add(currentValue)
                    currentValue += step
                }

                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(54.dp)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            gridLineValues.reversed().forEach { value ->
                                Text(
                                    text = formatNumber(value),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp),
                                    color = Color.Gray,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 6.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Canvas(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                val chartHeight = size.height
                                val gridLineColor = Color.Gray.copy(alpha = 0.2f)

                                gridLineValues.forEach { value ->
                                    val yRatio = value.toFloat() / maxGridValue.toFloat()
                                    val y = chartHeight - (chartHeight * yRatio)

                                    drawLine(
                                        color = gridLineColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 1f
                                    )
                                }
                            }

                            val animationProgress = remember { Animatable(0f) }

                            LaunchedEffect(false, historyData) {
                                if (!isLoading && historyData.isNotEmpty()) {
                                    animationProgress.snapTo(0f)
                                    animationProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = 1000,
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                historyData.forEach { periodData ->
                                    val targetPercentage = if (maxGridValue > 0) {
                                        (periodData.totalAmount / maxGridValue).toFloat().coerceIn(0f, 1f)
                                    } else 0f

                                    val animatedHeight = targetPercentage * animationProgress.value

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 6.dp)
                                            .fillMaxHeight(animatedHeight)
                                            .background(
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                            )
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 54.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        historyData.forEach { periodData ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = periodData.periodName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = formatNumber(periodData.totalAmount.toInt()),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatNumber(value: Int): String {
    return if (value >= 1000) {
        val thousands = value / 1000
        val remainder = value % 1000
        if (remainder == 0) {
            "$thousands.000"
        } else {
            "$thousands.${remainder.toString().padStart(3, '0')}"
        }
    } else {
        value.toString()
    }
}