package com.petar.smrdici.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.petar.smrdici.data.model.CategoryIcons
import com.petar.smrdici.data.model.CategoryManager
import com.petar.smrdici.ui.auth.AuthState
import com.petar.smrdici.ui.auth.AuthViewModel
import com.petar.smrdici.ui.components.AppHeader
import com.petar.smrdici.utils.LogUtils
import kotlinx.coroutines.launch

enum class CategoryType {
    EXPENSE, INCOME
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCategoryScreen(
    navController: NavController,
    categoryName: String,
    categoryType: CategoryType,
    authViewModel: AuthViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val categoryManager = remember { CategoryManager.getInstance(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isExpense = categoryType == CategoryType.EXPENSE

    var currentCategoryName by remember { mutableStateOf(categoryName) }
    val isNewCategory = categoryName.isEmpty()
    var isSaving by remember { mutableStateOf(false) }

    var selectedIcon by remember {
        mutableStateOf(
            if (isExpense) Icons.Default.ShoppingCart else Icons.Default.AttachMoney
        )
    }
    var selectedColor by remember {
        mutableStateOf(categoryManager.getAllComposeColors()[0])
    }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var iconSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(categoryName, categoryType) {
        categoryManager.ensureCategoriesSynced()
        if (!isNewCategory) {
            val iconName = categoryManager.getCategoryIcon(categoryName, isExpense)
                ?: CategoryIcons.getDefaultIconName(categoryName, isExpense)
            selectedIcon = CategoryIcons.findIconByName(iconName)
                ?: if (isExpense) Icons.Default.ShoppingCart else Icons.Default.AttachMoney

            val colorValue = categoryManager.getCategoryColor(categoryName, isExpense)
            selectedColor = if (colorValue != null) {
                Color(colorValue)
            } else {
                CategoryIcons.getDefaultCategoryColor(categoryName, isExpense)
            }

            LogUtils.d("EditCategoryScreen", "Initialized with icon=$iconName, color=$selectedColor for category=$categoryName")
        }
    }

    val authState by authViewModel.authState.collectAsState()
    val user = (authState as? AuthState.Authenticated)?.user

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Обриши категорију") },
            text = { Text("Да ли сте сигурни да желите да обришете категорију '$categoryName'?") },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        scope.launch {
                            isSaving = true
                            try {
                                LogUtils.i("EditCategoryScreen", "Deleting category: $categoryName, type: $categoryType")
                                if (isExpense) {
                                    categoryManager.deleteExpenseCategoryBoth(categoryName)
                                } else {
                                    categoryManager.deleteIncomeCategoryBoth(categoryName)
                                }
                                LogUtils.i("EditCategoryScreen", "Successfully deleted category: $categoryName")
                                showDeleteDialog = false
                                navController.popBackStack()
                            } catch (e: Exception) {
                                LogUtils.e("EditCategoryScreen", "Failed to delete category: $categoryName", e)
                                snackbarHostState.showSnackbar("Error: ${e.message}")
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                ) {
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

    Scaffold(
        topBar = {
            Box(modifier = Modifier.statusBarsPadding()) {
                AppHeader(
                    title = if (isNewCategory) "Додај категорију" else "Измени категорију",
                    navController = navController,
                    showBackButton = true,
                    user = user,
                    showProfileIcon = false,
                    actions = {
                        IconButton(
                            enabled = !isSaving,
                            onClick = {
                                val targetName = currentCategoryName.trim()
                                if (targetName.isBlank()) {
                                    scope.launch {
                                        LogUtils.w("EditCategoryScreen", "Attempted to save with empty category name")
                                        snackbarHostState.showSnackbar("Category name cannot be empty")
                                    }
                                    return@IconButton
                                }

                                scope.launch {
                                    isSaving = true
                                    try {
                                        val colorValue = selectedColor.toArgb().toLong() and 0xFFFFFFFFL
                                        val iconName = CategoryIcons.getIconName(selectedIcon, isExpense)

                                        LogUtils.i(
                                            "EditCategoryScreen",
                                            "Saving category: $targetName, type: $categoryType, isNew: $isNewCategory, icon: $iconName, color: $colorValue"
                                        )

                                        if (isNewCategory) {
                                            val exists = if (isExpense) {
                                                categoryManager.hasExpenseCategory(targetName)
                                            } else {
                                                categoryManager.hasIncomeCategory(targetName)
                                            }

                                            if (!exists) {
                                                if (isExpense) {
                                                    categoryManager.addExpenseCategoryBoth(targetName, iconName, colorValue)
                                                } else {
                                                    categoryManager.addIncomeCategoryBoth(targetName, iconName, colorValue)
                                                }
                                                navController.popBackStack()
                                            } else {
                                                LogUtils.w("EditCategoryScreen", "Category already exists: $targetName")
                                                snackbarHostState.showSnackbar("Category already exists")
                                            }
                                        } else {
                                            val exists = if (isExpense) {
                                                categoryManager.hasExpenseCategory(targetName)
                                            } else {
                                                categoryManager.hasIncomeCategory(targetName)
                                            }

                                            if (!exists || targetName == categoryName) {
                                                if (isExpense) {
                                                    categoryManager.updateExpenseCategoryBoth(
                                                        oldName = categoryName,
                                                        newName = targetName,
                                                        iconName = iconName,
                                                        colorValue = colorValue
                                                    )
                                                } else {
                                                    categoryManager.updateIncomeCategoryBoth(
                                                        oldName = categoryName,
                                                        newName = targetName,
                                                        iconName = iconName,
                                                        colorValue = colorValue
                                                    )
                                                }
                                                navController.popBackStack()
                                            } else {
                                                LogUtils.w("EditCategoryScreen", "Category already exists: $targetName")
                                                snackbarHostState.showSnackbar("Category already exists")
                                            }
                                        }
                                    } catch (e: Exception) {
                                        LogUtils.e("EditCategoryScreen", "Error saving category", e)
                                        snackbarHostState.showSnackbar("Error: ${e.message ?: "Unknown error"}")
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Сачувај",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (!isNewCategory) {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = { showDeleteDialog = true },
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text(text = "Delete")
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        val scrollState = rememberScrollState()
        val icons = if (isExpense) CategoryIcons.expenseIcons else CategoryIcons.incomeIcons
        val filteredIcons = remember(icons, iconSearchQuery, isExpense) {
            if (iconSearchQuery.isBlank()) {
                icons
            } else {
                val query = iconSearchQuery.trim().lowercase()
                icons.filter { icon ->
                    val rawName = CategoryIcons.getIconName(icon, isExpense)
                    val readableName = rawName
                        .replace(Regex("([a-z])([A-Z])"), "$1 $2")
                        .replace("_", " ")
                        .lowercase()
                    query in readableName || query in rawName.lowercase()
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = currentCategoryName,
                onValueChange = { currentCategoryName = it },
                label = { Text("Category Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )

            Text(
                text = "Type",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            Text(
                text = if (isExpense) "Expenses" else "Income",
                modifier = Modifier.padding(start = 4.dp)
            )

            OutlinedTextField(
                value = iconSearchQuery,
                onValueChange = { iconSearchQuery = it },
                label = { Text("Search Icons") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search"
                    )
                },
                trailingIcon = {
                    if (iconSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { iconSearchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear"
                            )
                        }
                    }
                }
            )

            Text(
                text = "Icons",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                contentPadding = PaddingValues(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                items(filteredIcons) { icon ->
                    IconSelectionItem(
                        icon = icon,
                        isSelected = selectedIcon == icon,
                        onSelect = { selectedIcon = icon }
                    )
                }
            }

            Text(
                text = "Color",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 56.dp),
                contentPadding = PaddingValues(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                items(categoryManager.getAllComposeColors()) { color ->
                    ColorSelectionItem(
                        color = color,
                        isSelected = selectedColor == color,
                        onSelect = { selectedColor = color }
                    )
                }
            }
        }
    }
}

@Composable
fun IconSelectionItem(
    icon: ImageVector,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = if (isSelected) 2.dp else 0.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = CircleShape
                )
                .clickable(onClick = onSelect),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun ColorSelectionItem(
    color: Color,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (isSelected) 2.dp else 0.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = CircleShape
                )
                .clickable(onClick = onSelect)
        )
    }
}
