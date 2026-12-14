package com.petar.smrdici.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.petar.smrdici.data.model.CategoryIcons
import com.petar.smrdici.data.model.CategoryManager
import com.petar.smrdici.ui.components.AppHeader
import com.petar.smrdici.ui.navigation.Screen
import kotlinx.coroutines.launch

class CategoryMigrationViewModel(context: Context) : ViewModel() {
    private val categoryManager = CategoryManager.getInstance(context)
    private val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    fun migrateIfNeeded() {
        val migrated = prefs.getBoolean("categories_migrated", false)
        if (!migrated) {
            viewModelScope.launch {
                categoryManager.migrateEnumCategoriesToFirestore()
                prefs.edit {
                    putBoolean("categories_migrated", true)
                }
            }
        }
    }
}

private fun getExpenseCategoryColor(categoryManager: CategoryManager, categoryName: String): Color {
    val savedColor = categoryManager.getCategoryColor(categoryName, true)
    return if (savedColor != null) {
        Color(savedColor)
    } else {
        CategoryIcons.getDefaultCategoryColor(categoryName, true)
    }
}

private fun getExpenseCategoryIcon(categoryManager: CategoryManager, categoryName: String): ImageVector {
    val iconName = categoryManager.getCategoryIcon(categoryName, true)
        ?: CategoryIcons.getDefaultIconName(categoryName, true)
    return CategoryIcons.findIconByName(iconName) ?: Icons.Default.ShoppingCart
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseCategoriesScreen(
    navController: NavController
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val expenseCategories = remember { mutableStateListOf<String>() }

    val context = LocalContext.current
    val categoryManager = remember { CategoryManager.getInstance(context) }
    val categoriesVersion by categoryManager.categoriesVersion.collectAsState()

    val isLoading = remember { mutableStateOf(true) }
    var hasInitialLoaded by remember { mutableStateOf(false) }

    val migrationViewModel: CategoryMigrationViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return CategoryMigrationViewModel(context) as T
            }
        }
    )

    LaunchedEffect(Unit) {
        migrationViewModel.migrateIfNeeded()
        isLoading.value = true
        val categories = categoryManager.getExpenseCategoriesWithFallback()
        expenseCategories.clear()
        expenseCategories.addAll(categories)
        isLoading.value = false
        hasInitialLoaded = true
    }

    LaunchedEffect(categoriesVersion) {
        if (hasInitialLoaded) {
            val updated = categoryManager.getAllExpenseCategories()
            if (updated.isNotEmpty() && updated.toSet() != expenseCategories.toSet()) {
                expenseCategories.clear()
                expenseCategories.addAll(updated)
            }
        }
    }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            Box(modifier = Modifier.statusBarsPadding()) {
                AppHeader(
                    title = "Категорије расхода",
                    navController = navController,
                    showBackButton = true,
                    showProfileIcon = false
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (isLoading.value) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Tab switcher for EXPENSES/INCOME
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "EXPENSES",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        // Underline for active tab
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(MaterialTheme.colorScheme.primary)
                                .align(Alignment.BottomCenter)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(4.dp)
                            .clickable {
                                navController.navigate("income_categories") {
                                    popUpTo("expense_categories") { inclusive = true }
                                }
                            }
                    ) {
                        Text(
                            text = "INCOME",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Grid of categories (keyed on categoriesVersion so icon/color updates re-read immediately)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    contentPadding = PaddingValues(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    items(expenseCategories, key = { "${it}_$categoriesVersion" }) { category ->
                        CategoryItem(
                            name = category,
                            icon = getExpenseCategoryIcon(categoryManager, category),
                            color = getExpenseCategoryColor(categoryManager, category),
                            onEdit = {
                                navController.navigate(Screen.EditCategory.createRoute(category, "EXPENSE"))
                            }
                        )
                    }

                    // Add "Create" item at the end
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(Color(0xFF9E9E9E))
                                .clickable {
                                    navController.navigate(Screen.EditCategory.createRoute("", "EXPENSE"))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Create",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Обриши категорију") },
            text = { Text("Да ли сте сигурни да желите да обришете категорију '$selectedCategory'?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        if (selectedCategory.isNotBlank()) {
                            isLoading.value = true
                            categoryManager.deleteExpenseCategoryBoth(selectedCategory)
                            val categories = categoryManager.getExpenseCategoriesWithFallback()
                            expenseCategories.clear()
                            expenseCategories.addAll(categories)
                            isLoading.value = false
                            showDeleteDialog = false
                        }
                    }
                }) {
                    Text("Обриши")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Откажи")
                }
            }
        )
    }
}

@Composable
fun CategoryItem(
    name: String,
    icon: ImageVector,
    color: Color,
    onEdit: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .clickable { onEdit() },
                color = color
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(1.dp))

        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
