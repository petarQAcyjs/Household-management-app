package com.petar.smrdici.data.model

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.petar.smrdici.data.repository.TransactionRepository
import com.petar.smrdici.utils.LogUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/**
 * Menadžer za kategorije rashoda i prihoda (nazivi, ikonice, boje)
 * sa sinhronizacijom na Firestore i lokalnim SharedPreferences kešom.
 */
class CategoryManager private constructor(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val transactionRepository = TransactionRepository.getInstance()
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    // Set za praćenje svih dodatnih kategorija troškova
    private val customExpenseCategories: MutableSet<String>
        get() = prefs.getStringSet(KEY_CUSTOM_EXPENSE_CATEGORIES, mutableSetOf()) ?: mutableSetOf()

    // Set za praćenje svih dodatnih kategorija prihoda
    private val customIncomeCategories: MutableSet<String>
        get() = prefs.getStringSet(KEY_CUSTOM_INCOME_CATEGORIES, mutableSetOf()) ?: mutableSetOf()

    // Firestore references
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val expenseCategoriesRef: CollectionReference = firestore.collection("expenseCategories")
    private val incomeCategoriesRef: CollectionReference = firestore.collection("incomeCategories")

    // Realtime listeners & sync state
    private var expenseListener: ListenerRegistration? = null
    private var incomeListener: ListenerRegistration? = null
    @Volatile
    private var hasSyncedWithFirestore = false

    private val _categoriesVersion = MutableStateFlow(0L)
    val categoriesVersion: StateFlow<Long> = _categoriesVersion.asStateFlow()

    private fun bumpVersion() {
        _categoriesVersion.value = _categoriesVersion.value + 1L
    }

    private fun getDeletedExpenseEnums(): Set<String> {
        return prefs.getStringSet(KEY_DELETED_EXPENSE_ENUMS, setOf()) ?: setOf()
    }

    private fun getDeletedIncomeEnums(): Set<String> {
        return prefs.getStringSet(KEY_DELETED_INCOME_ENUMS, setOf()) ?: setOf()
    }

    private fun saveDeletedExpenseEnums(deleted: Set<String>) {
        prefs.edit {
            putStringSet(KEY_DELETED_EXPENSE_ENUMS, deleted)
        }
    }

    private fun saveDeletedIncomeEnums(deleted: Set<String>) {
        prefs.edit {
            putStringSet(KEY_DELETED_INCOME_ENUMS, deleted)
        }
    }

    private fun addToDeletedExpenseEnums(categoryName: String) {
        val current = getDeletedExpenseEnums().toMutableSet()
        current.add(categoryName)
        saveDeletedExpenseEnums(current)
        Log.d(TAG, "Added $categoryName to deleted expense enums list")
    }

    private fun addToDeletedIncomeEnums(categoryName: String) {
        val current = getDeletedIncomeEnums().toMutableSet()
        current.add(categoryName)
        saveDeletedIncomeEnums(current)
        Log.d(TAG, "Added $categoryName to deleted income enums list")
    }

    // Storage for category colors
    private fun getCategoryColorKey(categoryName: String, isExpense: Boolean): String {
        val prefix = if (isExpense) "expense_color_" else "income_color_"
        return prefix + categoryName
    }

    private fun saveCategoryColorLocal(categoryName: String, colorValue: Long, isExpense: Boolean) {
        val key = getCategoryColorKey(categoryName, isExpense)
        prefs.edit {
            putLong(key, colorValue)
        }
    }

    fun saveCategoryColor(categoryName: String, colorValue: Long, isExpense: Boolean) {
        saveCategoryColorLocal(categoryName, colorValue, isExpense)
        Log.d(TAG, "Saved color for category: $categoryName, isExpense: $isExpense, color: $colorValue")
        bumpVersion()

        if (auth.currentUser != null && categoryName.isNotBlank()) {
            managerScope.launch {
                try {
                    val ref = if (isExpense) expenseCategoriesRef else incomeCategoriesRef
                    val safeDocId = sanitizeDocumentId(categoryName)
                    ref.document(safeDocId).set(
                        mapOf("name" to categoryName, "color" to colorValue, "deleted" to false),
                        SetOptions.merge()
                    ).await()
                } catch (e: Exception) {
                    Log.e(TAG, "Error syncing color to Firestore for $categoryName", e)
                }
            }
        }
    }

    fun getCategoryColor(categoryName: String, isExpense: Boolean): Long? {
        val key = getCategoryColorKey(categoryName, isExpense)
        if (!prefs.contains(key)) {
            LogUtils.v(TAG, "No saved color for category: $categoryName, isExpense: $isExpense", category = "category")
            return null
        }

        val colorValue = prefs.getLong(key, 0)
        LogUtils.v(TAG, "Retrieved color for category: $categoryName, isExpense: $isExpense, color: $colorValue", category = "category")
        return colorValue
    }

    /**
     * Returns all predefined colors as Compose Color objects
     */
    fun getAllComposeColors(): List<Color> {
        return CATEGORY_COLORS.map { Color(it) }
    }

    fun updateCategoryColor(oldName: String, newName: String, isExpense: Boolean) {
        val oldKey = getCategoryColorKey(oldName, isExpense)
        if (prefs.contains(oldKey)) {
            val colorValue = prefs.getLong(oldKey, 0)
            val newKey = getCategoryColorKey(newName, isExpense)
            prefs.edit {
                putLong(newKey, colorValue)
                remove(oldKey)
            }
            Log.d(TAG, "Updated color key from $oldName to $newName")
        }
    }

    // Storage for category icons
    private fun getCategoryIconKey(categoryName: String, isExpense: Boolean): String {
        val prefix = if (isExpense) "expense_icon_" else "income_icon_"
        return prefix + categoryName
    }

    private fun sanitizeIconName(iconName: String, isExpense: Boolean): String {
        return if (iconName.startsWith("ImageVector@")) {
            if (isExpense) "ShoppingCart" else "AttachMoney"
        } else {
            iconName
        }
    }

    private fun saveCategoryIconLocal(categoryName: String, iconName: String, isExpense: Boolean) {
        val cleanIconName = sanitizeIconName(iconName, isExpense)
        val key = getCategoryIconKey(categoryName, isExpense)
        prefs.edit {
            putString(key, cleanIconName)
        }
    }

    fun saveCategoryIcon(categoryName: String, iconName: String, isExpense: Boolean) {
        val cleanIconName = sanitizeIconName(iconName, isExpense)
        saveCategoryIconLocal(categoryName, cleanIconName, isExpense)
        Log.d(TAG, "Saved icon for category: $categoryName, isExpense: $isExpense, icon: $cleanIconName")
        bumpVersion()

        if (auth.currentUser != null && categoryName.isNotBlank()) {
            managerScope.launch {
                try {
                    val ref = if (isExpense) expenseCategoriesRef else incomeCategoriesRef
                    val safeDocId = sanitizeDocumentId(categoryName)
                    ref.document(safeDocId).set(
                        mapOf("name" to categoryName, "iconName" to cleanIconName, "deleted" to false),
                        SetOptions.merge()
                    ).await()
                } catch (e: Exception) {
                    Log.e(TAG, "Error syncing icon to Firestore for $categoryName", e)
                }
            }
        }
    }

    fun getCategoryIcon(categoryName: String, isExpense: Boolean): String? {
        val key = getCategoryIconKey(categoryName, isExpense)
        if (!prefs.contains(key)) {
            return null
        }

        return prefs.getString(key, null)
    }

    fun updateCategoryIcon(oldName: String, newName: String, isExpense: Boolean) {
        val oldKey = getCategoryIconKey(oldName, isExpense)
        if (prefs.contains(oldKey)) {
            val iconName = prefs.getString(oldKey, null)
            if (iconName != null) {
                val newKey = getCategoryIconKey(newName, isExpense)
                prefs.edit {
                    putString(newKey, iconName)
                    remove(oldKey)
                }
                Log.d(TAG, "Updated icon key from $oldName to $newName")
            }
        }
    }

    private fun removeCategoryAppearanceLocal(categoryName: String, isExpense: Boolean) {
        prefs.edit {
            remove(getCategoryColorKey(categoryName, isExpense))
            remove(getCategoryIconKey(categoryName, isExpense))
        }
    }

    /**
     * Vraća sve kategorije troškova iz lokalnog keša
     */
    fun getAllExpenseCategories(): List<String> {
        return customExpenseCategories.toList()
    }

    /**
     * Vraća sve kategorije prihoda iz lokalnog keša
     */
    fun getAllIncomeCategories(): List<String> {
        return customIncomeCategories.toList()
    }

    /**
     * Praćenje da li kategorija već postoji kao aktivna (enum ili custom)
     */
    fun hasExpenseCategory(categoryName: String): Boolean {
        val deletedEnums = getDeletedExpenseEnums()
        val isActiveEnum = try {
            ExpenseCategory.valueOf(categoryName)
            !deletedEnums.contains(categoryName)
        } catch (_: IllegalArgumentException) {
            false
        }
        return isActiveEnum || customExpenseCategories.contains(categoryName)
    }

    /**
     * Praćenje da li kategorija već postoji kao aktivna (enum ili custom)
     */
    fun hasIncomeCategory(categoryName: String): Boolean {
        val deletedEnums = getDeletedIncomeEnums()
        val isActiveEnum = try {
            IncomeCategory.valueOf(categoryName)
            !deletedEnums.contains(categoryName)
        } catch (_: IllegalArgumentException) {
            false
        }
        return isActiveEnum || customIncomeCategories.contains(categoryName)
    }

    // Helper method to sanitize document IDs for Firestore
    private fun sanitizeDocumentId(id: String): String {
        return id.replace("/", "_")
    }

    /**
     * Ensures categories, icons, and colors are synced from Firestore and
     * registers real-time snapshot listeners so updates from other users appear automatically.
     */
    suspend fun ensureCategoriesSynced(forceRefresh: Boolean = false) {
        if (auth.currentUser == null) return

        startRealtimeListenersIfNeeded()

        if (hasSyncedWithFirestore && !forceRefresh) return

        syncMutex.withLock {
            if (hasSyncedWithFirestore && !forceRefresh) return
            try {
                syncCollectionFromFirestore(isExpense = true)
                syncCollectionFromFirestore(isExpense = false)
                hasSyncedWithFirestore = true
            } catch (e: Exception) {
                Log.e(TAG, "Error syncing categories from Firestore", e)
            }
        }
    }

    private fun startRealtimeListenersIfNeeded() {
        if (auth.currentUser == null) return

        synchronized(this) {
            if (expenseListener == null) {
                expenseListener = expenseCategoriesRef.addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val docs = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(FirestoreCategory::class.java)?.let { cat ->
                            if (cat.name.isBlank()) cat.copy(name = doc.id) else cat
                        }
                    }
                    managerScope.launch {
                        applyFirestoreSnapshot(docs, isExpense = true, backfillMissing = false)
                    }
                }
            }

            if (incomeListener == null) {
                incomeListener = incomeCategoriesRef.addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val docs = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(FirestoreCategory::class.java)?.let { cat ->
                            if (cat.name.isBlank()) cat.copy(name = doc.id) else cat
                        }
                    }
                    managerScope.launch {
                        applyFirestoreSnapshot(docs, isExpense = false, backfillMissing = false)
                    }
                }
            }
        }
    }

    private suspend fun syncCollectionFromFirestore(isExpense: Boolean): List<String> {
        val ref = if (isExpense) expenseCategoriesRef else incomeCategoriesRef
        val snapshot = ref.get().await()
        val docs = snapshot.documents.mapNotNull { doc ->
            doc.toObject(FirestoreCategory::class.java)?.let { cat ->
                if (cat.name.isBlank()) cat.copy(name = doc.id) else cat
            }
        }
        return applyFirestoreSnapshot(docs, isExpense = isExpense, backfillMissing = true)
    }

    private suspend fun applyFirestoreSnapshot(
        docs: List<FirestoreCategory>,
        isExpense: Boolean,
        backfillMissing: Boolean
    ): List<String> {
        val ref = if (isExpense) expenseCategoriesRef else incomeCategoriesRef
        val localDeletedEnums = if (isExpense) getDeletedExpenseEnums() else getDeletedIncomeEnums()

        // Deleted enums recorded in Firestore override local cache so all users stay consistent
        val firestoreDeletedNames = docs.filter { it.deleted }.map { it.name }.toSet()
        val mergedDeletedEnums = (localDeletedEnums + firestoreDeletedNames).toMutableSet()
        // If an enum was explicitly restored/active in Firestore (deleted == false), keep it active
        docs.filter { !it.deleted }.forEach { mergedDeletedEnums.remove(it.name) }

        if (isExpense) {
            saveDeletedExpenseEnums(mergedDeletedEnums)
        } else {
            saveDeletedIncomeEnums(mergedDeletedEnums)
        }

        val activeCategories = mutableListOf<String>()
        val seenNames = mutableSetOf<String>()

        for (doc in docs) {
            if (doc.deleted || doc.name.isBlank()) continue
            if (mergedDeletedEnums.contains(doc.name)) continue

            if (seenNames.add(doc.name)) {
                activeCategories.add(doc.name)
            }

            val resolvedIcon = doc.iconName?.takeIf { it.isNotBlank() }
                ?: getCategoryIcon(doc.name, isExpense)
                ?: CategoryIcons.getDefaultIconName(doc.name, isExpense)

            val resolvedColor = doc.color
                ?: getCategoryColor(doc.name, isExpense)
                ?: CategoryIcons.getDefaultCategoryColorValue(doc.name, isExpense)

            // Cache Firestore values locally (Firestore takes precedence when present)
            val iconToCache = doc.iconName?.takeIf { it.isNotBlank() } ?: resolvedIcon
            val colorToCache = doc.color ?: resolvedColor
            saveCategoryIconLocal(doc.name, iconToCache, isExpense)
            saveCategoryColorLocal(doc.name, colorToCache, isExpense)

            // Backfill missing iconName/color to Firestore once so all users share identical metadata
            if (backfillMissing && (doc.iconName.isNullOrBlank() || doc.color == null)) {
                try {
                    ref.document(sanitizeDocumentId(doc.name)).set(
                        FirestoreCategory(
                            name = doc.name,
                            iconName = iconToCache,
                            color = colorToCache,
                            deleted = false
                        ),
                        SetOptions.merge()
                    ).await()
                } catch (e: Exception) {
                    Log.e(TAG, "Error backfilling category metadata for ${doc.name}", e)
                }
            }
        }

        // Ensure all non-deleted enum categories exist and have consistent metadata on Firestore
        val enumNames = if (isExpense) {
            ExpenseCategory.entries.map { it.name }
        } else {
            IncomeCategory.entries.map { it.name }
        }

        for (enumName in enumNames) {
            if (mergedDeletedEnums.contains(enumName)) continue
            if (!seenNames.contains(enumName)) {
                seenNames.add(enumName)
                activeCategories.add(enumName)

                val iconName = getCategoryIcon(enumName, isExpense)
                    ?: CategoryIcons.getDefaultIconName(enumName, isExpense)
                val colorValue = getCategoryColor(enumName, isExpense)
                    ?: CategoryIcons.getDefaultCategoryColorValue(enumName, isExpense)

                saveCategoryIconLocal(enumName, iconName, isExpense)
                saveCategoryColorLocal(enumName, colorValue, isExpense)

                if (backfillMissing && auth.currentUser != null) {
                    try {
                        ref.document(sanitizeDocumentId(enumName)).set(
                            FirestoreCategory(
                                name = enumName,
                                iconName = iconName,
                                color = colorValue,
                                deleted = false
                            ),
                            SetOptions.merge()
                        ).await()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error migrating missing enum $enumName to Firestore", e)
                    }
                }
            }
        }

        if (isExpense) {
            saveExpenseCategoriesToLocal(activeCategories)
        } else {
            saveIncomeCategoriesToLocal(activeCategories)
        }

        bumpVersion()
        return activeCategories
    }

    // Firestore: Fetch all expense categories
    suspend fun fetchAllExpenseCategoriesFromFirestore(): List<String> {
        val snapshot = expenseCategoriesRef.get().await()
        return snapshot.documents.mapNotNull {
            val cat = it.toObject(FirestoreCategory::class.java)
            if (cat != null && !cat.deleted) cat.name else null
        }
    }

    // Firestore: Fetch all income categories
    suspend fun fetchAllIncomeCategoriesFromFirestore(): List<String> {
        val snapshot = incomeCategoriesRef.get().await()
        return snapshot.documents.mapNotNull {
            val cat = it.toObject(FirestoreCategory::class.java)
            if (cat != null && !cat.deleted) cat.name else null
        }
    }

    // Firestore: Add expense category (with icon and color)
    suspend fun addExpenseCategoryToFirestore(
        categoryName: String,
        iconName: String = getCategoryIcon(categoryName, true) ?: CategoryIcons.getDefaultIconName(categoryName, true),
        colorValue: Long = getCategoryColor(categoryName, true) ?: CategoryIcons.getDefaultCategoryColorValue(categoryName, true)
    ) {
        val safeDocId = sanitizeDocumentId(categoryName)
        expenseCategoriesRef.document(safeDocId).set(
            FirestoreCategory(
                name = categoryName,
                iconName = sanitizeIconName(iconName, true),
                color = colorValue,
                deleted = false
            )
        ).await()
    }

    // Firestore: Add income category (with icon and color)
    suspend fun addIncomeCategoryToFirestore(
        categoryName: String,
        iconName: String = getCategoryIcon(categoryName, false) ?: CategoryIcons.getDefaultIconName(categoryName, false),
        colorValue: Long = getCategoryColor(categoryName, false) ?: CategoryIcons.getDefaultCategoryColorValue(categoryName, false)
    ) {
        val safeDocId = sanitizeDocumentId(categoryName)
        incomeCategoriesRef.document(safeDocId).set(
            FirestoreCategory(
                name = categoryName,
                iconName = sanitizeIconName(iconName, false),
                color = colorValue,
                deleted = false
            )
        ).await()
    }

    // Firestore: Update expense category (name, icon, color)
    suspend fun updateExpenseCategoryInFirestore(
        oldName: String,
        newName: String,
        iconName: String? = null,
        colorValue: Long? = null
    ) {
        try {
            val resolvedIcon = iconName?.let { sanitizeIconName(it, true) }
                ?: getCategoryIcon(newName, true)
                ?: getCategoryIcon(oldName, true)
                ?: CategoryIcons.getDefaultIconName(newName, true)
            val resolvedColor = colorValue
                ?: getCategoryColor(newName, true)
                ?: getCategoryColor(oldName, true)
                ?: CategoryIcons.getDefaultCategoryColorValue(newName, true)

            if (oldName == newName) {
                expenseCategoriesRef.document(sanitizeDocumentId(newName)).set(
                    FirestoreCategory(
                        name = newName,
                        iconName = resolvedIcon,
                        color = resolvedColor,
                        deleted = false
                    ),
                    SetOptions.merge()
                ).await()
                return
            }

            val newDocRef = expenseCategoriesRef.document(sanitizeDocumentId(newName))
            newDocRef.set(
                FirestoreCategory(
                    name = newName,
                    iconName = resolvedIcon,
                    color = resolvedColor,
                    deleted = false
                )
            ).await()
            Log.d(TAG, "Created/updated expense category: $newName")

            val isOldEnum = try {
                ExpenseCategory.valueOf(oldName)
                true
            } catch (_: IllegalArgumentException) {
                false
            }

            val oldDocRef = expenseCategoriesRef.document(sanitizeDocumentId(oldName))
            if (isOldEnum) {
                // Keep tombstone so other clients don't re-add the renamed enum
                oldDocRef.set(FirestoreCategory(name = oldName, deleted = true)).await()
                addToDeletedExpenseEnums(oldName)
            } else {
                val oldDocSnapshot = oldDocRef.get().await()
                if (oldDocSnapshot.exists()) {
                    oldDocRef.delete().await()
                }
            }

            Log.d(TAG, "Successfully updated expense category from $oldName to $newName")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating expense category: ${e.message}", e)
            throw e
        }
    }

    // Firestore: Update income category (name, icon, color)
    suspend fun updateIncomeCategoryInFirestore(
        oldName: String,
        newName: String,
        iconName: String? = null,
        colorValue: Long? = null
    ) {
        try {
            val resolvedIcon = iconName?.let { sanitizeIconName(it, false) }
                ?: getCategoryIcon(newName, false)
                ?: getCategoryIcon(oldName, false)
                ?: CategoryIcons.getDefaultIconName(newName, false)
            val resolvedColor = colorValue
                ?: getCategoryColor(newName, false)
                ?: getCategoryColor(oldName, false)
                ?: CategoryIcons.getDefaultCategoryColorValue(newName, false)

            if (oldName == newName) {
                incomeCategoriesRef.document(sanitizeDocumentId(newName)).set(
                    FirestoreCategory(
                        name = newName,
                        iconName = resolvedIcon,
                        color = resolvedColor,
                        deleted = false
                    ),
                    SetOptions.merge()
                ).await()
                return
            }

            val newDocRef = incomeCategoriesRef.document(sanitizeDocumentId(newName))
            newDocRef.set(
                FirestoreCategory(
                    name = newName,
                    iconName = resolvedIcon,
                    color = resolvedColor,
                    deleted = false
                )
            ).await()
            Log.d(TAG, "Created/updated income category: $newName")

            val isOldEnum = try {
                IncomeCategory.valueOf(oldName)
                true
            } catch (_: IllegalArgumentException) {
                false
            }

            val oldDocRef = incomeCategoriesRef.document(sanitizeDocumentId(oldName))
            if (isOldEnum) {
                oldDocRef.set(FirestoreCategory(name = oldName, deleted = true)).await()
                addToDeletedIncomeEnums(oldName)
            } else {
                val oldDocSnapshot = oldDocRef.get().await()
                if (oldDocSnapshot.exists()) {
                    oldDocRef.delete().await()
                }
            }

            Log.d(TAG, "Successfully updated income category from $oldName to $newName")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating income category: ${e.message}", e)
            throw e
        }
    }

    // Firestore: Delete expense category
    suspend fun deleteExpenseCategoryFromFirestore(categoryName: String) {
        try {
            val isEnum = try {
                ExpenseCategory.valueOf(categoryName)
                true
            } catch (_: IllegalArgumentException) {
                false
            }

            val docRef = expenseCategoriesRef.document(sanitizeDocumentId(categoryName))
            if (isEnum) {
                docRef.set(FirestoreCategory(name = categoryName, deleted = true)).await()
            } else {
                docRef.delete().await()
            }
            Log.d(TAG, "Successfully deleted expense category: $categoryName")
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting expense category: ${e.message}", e)
            throw e
        }
    }

    // Firestore: Delete income category
    suspend fun deleteIncomeCategoryFromFirestore(categoryName: String) {
        try {
            val isEnum = try {
                IncomeCategory.valueOf(categoryName)
                true
            } catch (_: IllegalArgumentException) {
                false
            }

            val docRef = incomeCategoriesRef.document(sanitizeDocumentId(categoryName))
            if (isEnum) {
                docRef.set(FirestoreCategory(name = categoryName, deleted = true)).await()
            } else {
                docRef.delete().await()
            }
            Log.d(TAG, "Successfully deleted income category: $categoryName")
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting income category: ${e.message}", e)
            throw e
        }
    }

    // Firestore: Migrate all enum categories (with icons & colors) to Firestore
    suspend fun migrateEnumCategoriesToFirestore() {
        ensureCategoriesSynced(forceRefresh = true)
    }

    // Save categories to local storage
    fun saveExpenseCategoriesToLocal(categories: List<String>) {
        prefs.edit {
            putStringSet(KEY_CUSTOM_EXPENSE_CATEGORIES, categories.toSet())
        }
    }

    fun saveIncomeCategoriesToLocal(categories: List<String>) {
        prefs.edit {
            putStringSet(KEY_CUSTOM_INCOME_CATEGORIES, categories.toSet())
        }
    }

    // Fetch categories with offline fallback
    suspend fun getExpenseCategoriesWithFallback(): List<String> {
        startRealtimeListenersIfNeeded()
        val deletedEnums = getDeletedExpenseEnums()

        return try {
            val synced = syncCollectionFromFirestore(isExpense = true)
            hasSyncedWithFirestore = true
            synced
        } catch (_: Exception) {
            Log.d(TAG, "Firestore unavailable, loading expense categories from local cache.")
            val allCategories = getAllExpenseCategories().toMutableList()
            for (enumCategory in ExpenseCategory.entries) {
                if (!allCategories.contains(enumCategory.name) && !deletedEnums.contains(enumCategory.name)) {
                    allCategories.add(enumCategory.name)
                }
            }
            allCategories.filter { !deletedEnums.contains(it) }
        }
    }

    suspend fun getIncomeCategoriesWithFallback(): List<String> {
        startRealtimeListenersIfNeeded()
        val deletedEnums = getDeletedIncomeEnums()

        return try {
            val synced = syncCollectionFromFirestore(isExpense = false)
            hasSyncedWithFirestore = true
            synced
        } catch (_: Exception) {
            Log.d(TAG, "Firestore unavailable, loading income categories from local cache.")
            val allCategories = getAllIncomeCategories().toMutableList()
            for (enumCategory in IncomeCategory.entries) {
                if (!allCategories.contains(enumCategory.name) && !deletedEnums.contains(enumCategory.name)) {
                    allCategories.add(enumCategory.name)
                }
            }
            allCategories.filter { !deletedEnums.contains(it) }
        }
    }

    // Add category (updates both Firestore and local atomically)
    suspend fun addExpenseCategoryBoth(
        categoryName: String,
        iconName: String = getCategoryIcon(categoryName, true) ?: CategoryIcons.getDefaultIconName(categoryName, true),
        colorValue: Long = getCategoryColor(categoryName, true) ?: CategoryIcons.getDefaultCategoryColorValue(categoryName, true)
    ) {
        val cleanIcon = sanitizeIconName(iconName, true)
        saveCategoryIconLocal(categoryName, cleanIcon, true)
        saveCategoryColorLocal(categoryName, colorValue, true)

        // If re-adding a previously deleted enum, clear it from deleted enums
        val deleted = getDeletedExpenseEnums().toMutableSet()
        if (deleted.remove(categoryName)) {
            saveDeletedExpenseEnums(deleted)
        }

        addExpenseCategoryToFirestore(categoryName, cleanIcon, colorValue)
        val updated = getExpenseCategoriesWithFallback()
        saveExpenseCategoriesToLocal(updated)
        bumpVersion()
    }

    suspend fun addIncomeCategoryBoth(
        categoryName: String,
        iconName: String = getCategoryIcon(categoryName, false) ?: CategoryIcons.getDefaultIconName(categoryName, false),
        colorValue: Long = getCategoryColor(categoryName, false) ?: CategoryIcons.getDefaultCategoryColorValue(categoryName, false)
    ) {
        val cleanIcon = sanitizeIconName(iconName, false)
        saveCategoryIconLocal(categoryName, cleanIcon, false)
        saveCategoryColorLocal(categoryName, colorValue, false)

        val deleted = getDeletedIncomeEnums().toMutableSet()
        if (deleted.remove(categoryName)) {
            saveDeletedIncomeEnums(deleted)
        }

        addIncomeCategoryToFirestore(categoryName, cleanIcon, colorValue)
        val updated = getIncomeCategoriesWithFallback()
        saveIncomeCategoriesToLocal(updated)
        bumpVersion()
    }

    // Edit category (updates both Firestore and local)
    suspend fun updateExpenseCategoryBoth(
        oldName: String,
        newName: String,
        iconName: String? = null,
        colorValue: Long? = null
    ) {
        try {
            val resolvedIcon = iconName?.let { sanitizeIconName(it, true) }
                ?: getCategoryIcon(newName, true)
                ?: getCategoryIcon(oldName, true)
                ?: CategoryIcons.getDefaultIconName(newName, true)
            val resolvedColor = colorValue
                ?: getCategoryColor(newName, true)
                ?: getCategoryColor(oldName, true)
                ?: CategoryIcons.getDefaultCategoryColorValue(newName, true)

            if (oldName != newName) {
                removeCategoryAppearanceLocal(oldName, true)
                val deleted = getDeletedExpenseEnums().toMutableSet()
                if (deleted.remove(newName)) {
                    saveDeletedExpenseEnums(deleted)
                }
            }
            saveCategoryIconLocal(newName, resolvedIcon, true)
            saveCategoryColorLocal(newName, resolvedColor, true)

            updateExpenseCategoryInFirestore(oldName, newName, resolvedIcon, resolvedColor)

            val currentCategories = customExpenseCategories.toMutableSet()
            if (currentCategories.contains(oldName)) {
                currentCategories.remove(oldName)
                currentCategories.add(newName)
                prefs.edit {
                    putStringSet(KEY_CUSTOM_EXPENSE_CATEGORIES, currentCategories)
                }
            }

            val updated = getExpenseCategoriesWithFallback()
            saveExpenseCategoriesToLocal(updated)

            if (oldName != newName) {
                transactionRepository.updateTransactionCategory(oldName, newName, true)
            }
            bumpVersion()
        } catch (e: Exception) {
            Log.e(TAG, "Error in updateExpenseCategoryBoth: ${e.message}", e)
            throw e
        }
    }

    suspend fun updateIncomeCategoryBoth(
        oldName: String,
        newName: String,
        iconName: String? = null,
        colorValue: Long? = null
    ) {
        try {
            val resolvedIcon = iconName?.let { sanitizeIconName(it, false) }
                ?: getCategoryIcon(newName, false)
                ?: getCategoryIcon(oldName, false)
                ?: CategoryIcons.getDefaultIconName(newName, false)
            val resolvedColor = colorValue
                ?: getCategoryColor(newName, false)
                ?: getCategoryColor(oldName, false)
                ?: CategoryIcons.getDefaultCategoryColorValue(newName, false)

            if (oldName != newName) {
                removeCategoryAppearanceLocal(oldName, false)
                val deleted = getDeletedIncomeEnums().toMutableSet()
                if (deleted.remove(newName)) {
                    saveDeletedIncomeEnums(deleted)
                }
            }
            saveCategoryIconLocal(newName, resolvedIcon, false)
            saveCategoryColorLocal(newName, resolvedColor, false)

            updateIncomeCategoryInFirestore(oldName, newName, resolvedIcon, resolvedColor)

            val currentCategories = customIncomeCategories.toMutableSet()
            if (currentCategories.contains(oldName)) {
                currentCategories.remove(oldName)
                currentCategories.add(newName)
                prefs.edit {
                    putStringSet(KEY_CUSTOM_INCOME_CATEGORIES, currentCategories)
                }
            }

            val updated = getIncomeCategoriesWithFallback()
            saveIncomeCategoriesToLocal(updated)

            if (oldName != newName) {
                transactionRepository.updateTransactionCategory(oldName, newName, false)
            }
            bumpVersion()
        } catch (e: Exception) {
            Log.e(TAG, "Error in updateIncomeCategoryBoth: ${e.message}", e)
            throw e
        }
    }

    // Delete category (updates both Firestore and local)
    suspend fun deleteExpenseCategoryBoth(categoryName: String) {
        Log.d(TAG, "Starting deletion of expense category: $categoryName")

        val isEnum = try {
            ExpenseCategory.valueOf(categoryName)
            true
        } catch (_: IllegalArgumentException) {
            false
        }

        try {
            deleteExpenseCategoryFromFirestore(categoryName)

            if (isEnum) {
                addToDeletedExpenseEnums(categoryName)
            }
            removeCategoryAppearanceLocal(categoryName, true)

            val updated = getExpenseCategoriesWithFallback()
            saveExpenseCategoriesToLocal(updated)
            bumpVersion()
        } catch (e: Exception) {
            Log.e(TAG, "Error during deleteExpenseCategoryBoth: ${e.message}", e)
            throw e
        }
    }

    suspend fun deleteIncomeCategoryBoth(categoryName: String) {
        Log.d(TAG, "Starting deletion of income category: $categoryName")

        val isEnum = try {
            IncomeCategory.valueOf(categoryName)
            true
        } catch (_: IllegalArgumentException) {
            false
        }

        try {
            deleteIncomeCategoryFromFirestore(categoryName)

            if (isEnum) {
                addToDeletedIncomeEnums(categoryName)
            }
            removeCategoryAppearanceLocal(categoryName, false)

            val updated = getIncomeCategoriesWithFallback()
            saveIncomeCategoriesToLocal(updated)
            bumpVersion()
        } catch (e: Exception) {
            Log.e(TAG, "Error during deleteIncomeCategoryBoth: ${e.message}", e)
            throw e
        }
    }

    companion object {
        private const val TAG = "CategoryManager"
        private const val PREFS_NAME = "category_manager_prefs"
        private const val KEY_CUSTOM_EXPENSE_CATEGORIES = "custom_expense_categories"
        private const val KEY_CUSTOM_INCOME_CATEGORIES = "custom_income_categories"
        private const val KEY_DELETED_EXPENSE_ENUMS = "deleted_expense_enums"
        private const val KEY_DELETED_INCOME_ENUMS = "deleted_income_enums"

        // Predefined category colors (as Long values for easy storage in SharedPreferences & Firestore)
        val CATEGORY_COLORS = listOf(
            // Material Design primary colors
            0xFF4285F4, // Google Blue
            0xFFEA4335, // Google Red
            0xFFFBBC05, // Google Yellow
            0xFF34A853, // Google Green

            // Vibrant colors
            0xFFE91E63, // Pink
            0xFF9C27B0, // Purple
            0xFF673AB7, // Deep Purple
            0xFF3F51B5, // Indigo
            0xFF2196F3, // Blue
            0xFF00BCD4, // Cyan
            0xFF009688, // Teal
            0xFF4CAF50, // Green
            0xFF8BC34A, // Light Green
            0xFFCDDC39, // Lime
            0xFFFFEB3B, // Yellow
            0xFFFFC107, // Amber
            0xFFFF9800, // Orange
            0xFFFF5722, // Deep Orange
            0xFF795548, // Brown

            // Dark and rich colors
            0xFF6A1B9A, // Rich Purple
            0xFF1A237E, // Deep Blue
            0xFF1B5E20, // Forest Green
            0xFFB71C1C, // Dark Red
            0xFF880E4F, // Dark Pink
            0xFF4A148C, // Dark Purple
            0xFF006064, // Dark Cyan
            0xFF33691E, // Dark Green
            0xFFBF360C, // Rust

            // Pastel colors
            0xFFBBDEFB, // Pastel Blue
            0xFFF8BBD0, // Pastel Pink
            0xFFD1C4E9, // Pastel Purple
            0xFFC8E6C9, // Pastel Green
            0xFFFFF9C4, // Pastel Yellow
            0xFFFFE0B2, // Pastel Orange
            0xFFFFCCBC  // Pastel Red
        )

        @Volatile
        private var instance: CategoryManager? = null

        fun getInstance(context: Context): CategoryManager {
            return instance ?: synchronized(this) {
                instance ?: CategoryManager(context.applicationContext).also {
                    instance = it
                    it.cleanupInvalidIconReferences()
                    it.managerScope.launch {
                        try {
                            it.migrateProblematicDocumentIds()
                        } catch (e: Exception) {
                            Log.e(TAG, "Error migrating problematic document IDs", e)
                        }
                    }
                }
            }
        }
    }

    /**
     * Migrate any problematic document IDs in Firestore (containing slashes)
     */
    private suspend fun migrateProblematicDocumentIds() {
        if (auth.currentUser == null) return
        try {
            Log.d(TAG, "Starting migration of problematic document IDs")

            val expenseSnapshot = firestore.collection("expenseCategories").get().await()
            for (document in expenseSnapshot.documents) {
                val docId = document.id
                if (docId.contains("/")) {
                    val category = document.toObject(FirestoreCategory::class.java)
                    if (category != null) {
                        val safeDocId = sanitizeDocumentId(docId)
                        firestore.collection("expenseCategories").document(safeDocId)
                            .set(category).await()
                        try {
                            firestore.runTransaction { transaction ->
                                transaction.delete(document.reference)
                            }.await()
                        } catch (e: Exception) {
                            Log.e(TAG, "Could not delete original document with ID $docId: ${e.message}")
                        }
                    }
                }
            }

            val incomeSnapshot = firestore.collection("incomeCategories").get().await()
            for (document in incomeSnapshot.documents) {
                val docId = document.id
                if (docId.contains("/")) {
                    val category = document.toObject(FirestoreCategory::class.java)
                    if (category != null) {
                        val safeDocId = sanitizeDocumentId(docId)
                        firestore.collection("incomeCategories").document(safeDocId)
                            .set(category).await()
                        try {
                            firestore.runTransaction { transaction ->
                                transaction.delete(document.reference)
                            }.await()
                        } catch (e: Exception) {
                            Log.e(TAG, "Could not delete original document with ID $docId: ${e.message}")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during document ID migration: ${e.message}", e)
        }
    }

    /**
     * Cleanup any invalid icon references that might be stored
     */
    private fun cleanupInvalidIconReferences() {
        val allKeys = prefs.all.keys
        val iconKeys = allKeys.filter { it.startsWith("expense_icon_") || it.startsWith("income_icon_") }

        for (key in iconKeys) {
            val iconName = prefs.getString(key, null)
            if (iconName?.startsWith("ImageVector@") == true) {
                val isExpense = key.startsWith("expense_icon_")
                val defaultName = if (isExpense) "ShoppingCart" else "AttachMoney"
                prefs.edit {
                    putString(key, defaultName)
                }
            }
        }
    }
}

data class FirestoreCategory(
    val name: String = "",
    val iconName: String? = null,
    val color: Long? = null,
    val deleted: Boolean = false
)
