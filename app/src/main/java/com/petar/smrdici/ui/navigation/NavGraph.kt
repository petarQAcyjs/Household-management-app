package com.petar.smrdici.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.petar.smrdici.data.repository.SettingsRepository
import com.petar.smrdici.games.core.GameStorage
import com.petar.smrdici.games.core.GameType
import com.petar.smrdici.games.engine.sudoku.SudokuConfig
import com.petar.smrdici.games.ui.GamesHubScreen
import com.petar.smrdici.games.ui.blockescape.BlockEscapeScreen
import com.petar.smrdici.games.ui.sudoku.SudokuGameScreen
import com.petar.smrdici.games.ui.takuzu.TakuzuScreen
import com.petar.smrdici.games.ui.wordsearch.WordSearchScreen
import com.petar.smrdici.ui.components.MainLayout
import com.petar.smrdici.ui.screens.addAccount.AddAccountScreen
import com.petar.smrdici.ui.screens.auth.LoginScreen
import com.petar.smrdici.ui.screens.calendar.AddEventScreen
import com.petar.smrdici.ui.screens.calendar.CalendarScreen
import com.petar.smrdici.ui.screens.editAccount.EditAccountScreen
import com.petar.smrdici.ui.screens.finance.AddExpenseScreen
import com.petar.smrdici.ui.screens.finance.AddIncomeScreen
import com.petar.smrdici.ui.screens.finance.EditExpenseScreen
import com.petar.smrdici.ui.screens.finance.EditIncomeScreen
import com.petar.smrdici.ui.screens.finance.FinanceScreen
import com.petar.smrdici.ui.screens.finance.FinanceViewModel
import com.petar.smrdici.ui.screens.finance.ReceiptScannerScreen
import com.petar.smrdici.ui.screens.home.HomeScreen
import com.petar.smrdici.ui.screens.lists.ListDetailsScreen
import com.petar.smrdici.ui.screens.lists.ListsScreen
import com.petar.smrdici.ui.screens.lists.ListsViewModel
import com.petar.smrdici.ui.screens.profile.NotificationSettingsScreen
import com.petar.smrdici.ui.screens.profile.ProfileScreen
import com.petar.smrdici.ui.screens.settings.CategoryType
import com.petar.smrdici.ui.screens.settings.EditCategoryScreen
import com.petar.smrdici.ui.screens.settings.ExpenseCategoriesScreen
import com.petar.smrdici.ui.screens.settings.FinanceSettingsScreen
import com.petar.smrdici.ui.screens.settings.IncomeCategoriesScreen
import com.petar.smrdici.games.ui.quiz.QuizRoute
import com.google.firebase.auth.FirebaseAuth
import com.petar.smrdici.games.engine.quiz.QuizRepository

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Login.route
) {
    val context = LocalContext.current

    // Create repositories and settings view model
    val settingsRepository = remember { SettingsRepository.getInstance(context) }
    val gameStorage = remember { GameStorage(context) }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(route = Screen.Login.route) {
            LoginScreen(navController = navController)
        }

        composable(route = Screen.Home.route) {
            MainLayout(
                navController = navController
            ) {
                HomeScreen(navController = navController)
            }
        }

        composable(route = Screen.Calendar.route) {
            MainLayout(
                navController = navController
            ) {
                CalendarScreen()
            }
        }

        composable(route = Screen.Lists.route) {
            MainLayout(
                navController = navController
            ) {
                ListsScreen(navController = navController)
            }
        }

        composable(route = Screen.Finance.route) {
            MainLayout(
                navController = navController
            ) {
                FinanceScreen(
                    navController = navController,
                    viewModel = viewModel(
                        factory = FinanceViewModel.Factory(settingsRepository)
                    )
                )
            }
        }

        composable(route = Screen.Profile.route) {
            MainLayout(
                navController = navController
            ) {
                ProfileScreen(navController = navController)
            }
        }

        composable(route = Screen.NotificationSettings.route) {
            NotificationSettingsScreen(navController = navController)
        }

        composable(route = Screen.AddEvent.route) {
            AddEventScreen(navController = navController)
        }

        composable(Screen.ReceiptScanner.route) {
            ReceiptScannerScreen(
                onReceiptScanned = { merchant, roundedAmount, category, source ->
                    val previousRoute = navController.previousBackStackEntry?.destination?.route

                    if (previousRoute?.startsWith(Screen.AddExpense.route) == true) {
                        navController.previousBackStackEntry?.savedStateHandle?.apply {
                            set("scanned_merchant", merchant)
                            set("scanned_amount", roundedAmount.toString())
                            set("scanned_category", category)
                            set("scanned_source", source)
                        }
                        navController.popBackStack()
                    } else {
                        navController.popBackStack()
                        navController.navigate(Screen.AddExpense.route) {}
                        navController.currentBackStackEntry?.savedStateHandle?.apply {
                            set("scanned_merchant", merchant)
                            set("scanned_amount", roundedAmount.toString())
                            set("scanned_category", category)
                            set("scanned_source", source)
                        }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.AddExpense.route,
            arguments = listOf(
                navArgument("date") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val date = backStackEntry.arguments?.getString("date")
            AddExpenseScreen(
                onNavigateBack = { navController.popBackStack() },
                navController = navController,
                selectedDate = date
            )
        }

        composable(route = Screen.AddIncome.route) {
            AddIncomeScreen(
                onNavigateBack = { navController.popBackStack() },
                navController = navController
            )
        }

        composable(
            route = Screen.ListDetails.route,
            arguments = listOf(
                navArgument("listId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val listId = backStackEntry.arguments?.getString("listId") ?: ""
            ListDetailsScreen(
                navController = navController,
                listId = listId,
                listsViewModel = viewModel(factory = ListsViewModel.Factory()),
                authViewModel = viewModel()
            )
        }

        composable(Screen.FinanceSettings.route) {
            FinanceSettingsScreen(navController = navController)
        }

        composable(
            route = Screen.EditAccount.route,
            arguments = listOf(
                navArgument("accountId") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getString("accountId") ?: ""
            EditAccountScreen(
                navController = navController,
                accountId = accountId
            )
        }

        composable(Screen.AddAccount.route) {
            AddAccountScreen(navController = navController)
        }

        composable("edit_account/{accountId}") { backStackEntry ->
            val accountId = backStackEntry.arguments?.getString("accountId") ?: ""
            EditAccountScreen(
                navController = navController,
                accountId = accountId
            )
        }

        composable(Screen.ExpenseCategories.route) {
            ExpenseCategoriesScreen(navController = navController)
        }

        composable(Screen.IncomeCategories.route) {
            IncomeCategoriesScreen(navController = navController)
        }

        composable(
            route = Screen.EditCategory.route,
            arguments = listOf(
                navArgument("categoryName") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("categoryType") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
            val categoryType = backStackEntry.arguments?.getString("categoryType") ?: "EXPENSE"

            EditCategoryScreen(
                navController = navController,
                categoryName = if (categoryName == "new") "" else categoryName.replace("_", "/"),
                categoryType = if (categoryType == "EXPENSE") CategoryType.EXPENSE else CategoryType.INCOME
            )
        }

        composable(
            route = Screen.EditExpense.route,
            arguments = listOf(
                navArgument("expenseId") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val expenseId = backStackEntry.arguments?.getString("expenseId") ?: ""
            EditExpenseScreen(
                navController = navController,
                expenseId = expenseId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.EditIncome.route,
            arguments = listOf(
                navArgument("incomeId") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val incomeId = backStackEntry.arguments?.getString("incomeId") ?: ""
            EditIncomeScreen(
                navController = navController,
                incomeId = incomeId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(route = "games_hub") {
            val savedIds by gameStorage.gamesWithSavedState.collectAsState(initial = emptySet())
            val quizRepository = remember { QuizRepository() }
            val activeQuizSession by quizRepository.observeActiveSession().collectAsState(initial = null)
            val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }

            val waitingForPartnerGameIds = remember(activeQuizSession, currentUid) {
                val session = activeQuizSession
                if (session == null || currentUid.isBlank()) {
                    emptySet()
                } else {
                    val partnerJoinedInLobby = session.status == "WAITING_FOR_PARTNER" &&
                            session.joinedUids.any { it != currentUid } &&
                            currentUid !in session.joinedUids

                    val myAnswersCount = session.answers[currentUid]?.size ?: 0
                    val partnerAnswersCount = session.answers
                        .filterKeys { it != currentUid }
                        .values
                        .maxOfOrNull { it.size } ?: 0

                    val partnerAhead = session.status == "ANSWERING" &&
                            session.questionIds.isNotEmpty() &&
                            partnerAnswersCount >= session.questionIds.size &&
                            myAnswersCount < session.questionIds.size

                    if (partnerJoinedInLobby || partnerAhead) setOf(GameType.COUPLE_QUIZ.id) else emptySet()
                }
            }

            GamesHubScreen(
                savedGameIds = savedIds,
                waitingForPartnerGameIds = waitingForPartnerGameIds,
                onBack = { navController.popBackStack() },
                onGameClick = { game -> navController.navigate("game/${game.id}") }
            )
        }
        composable(route = "game/couple_quiz") {
            QuizRoute(
                onBackToHub = { navController.popBackStack() }
            )
        }
        composable(route = "game/{gameId}") { backStackEntry ->
            val gameId = backStackEntry.arguments?.getString("gameId")
            val game = gameId?.let { GameType.fromId(it) } ?: return@composable

            when (game) {
                GameType.SUDOKU -> SudokuGameScreen(
                    gameType = game,
                    config = SudokuConfig.CLASSIC_9X9,
                    gameStorage = gameStorage,
                    onBack = { navController.popBackStack() }
                )
                GameType.MINI_SUDOKU -> SudokuGameScreen(
                    gameType = game,
                    config = SudokuConfig.MINI_6X6,
                    gameStorage = gameStorage,
                    onBack = { navController.popBackStack() }
                )
                GameType.KILLER_SUDOKU -> SudokuGameScreen(
                    gameType = game,
                    config = SudokuConfig.KILLER_9X9,
                    gameStorage = gameStorage,
                    onBack = { navController.popBackStack() }
                )
                GameType.TAKUZU -> TakuzuScreen(
                    gameStorage = gameStorage,
                    onBack = { navController.popBackStack() }
                )
                GameType.WORD_SEARCH -> WordSearchScreen(
                    gameStorage = gameStorage,
                    onBack = { navController.popBackStack() }
                )
                GameType.BLOCK_ESCAPE -> BlockEscapeScreen(
                    gameStorage = gameStorage,
                    onBack = { navController.popBackStack() }
                )
                GameType.COUPLE_QUIZ -> QuizRoute(
                    onBackToHub = { navController.popBackStack() }
                )
            }
        }
    }
}