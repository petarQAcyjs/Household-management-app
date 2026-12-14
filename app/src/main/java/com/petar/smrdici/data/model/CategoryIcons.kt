package com.petar.smrdici.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.abs

/**
 * Shared icon collections, name lookups, and default icon/color helpers
 * for expense and income categories.
 */
object CategoryIcons {

    // Icons for expense categories
    val expenseIcons = listOf(
        Icons.Default.Receipt,
        Icons.Default.DirectionsCar,
        Icons.Default.ShoppingCart,
        Icons.Default.Pets,
        Icons.Default.Home,
        Icons.Default.LocalHospital,
        Icons.Default.Restaurant,
        Icons.Default.School,
        Icons.Default.Devices,
        Icons.Default.Fastfood,
        Icons.Default.ChildCare,
        Icons.Default.LocalCafe,
        Icons.Default.SmokingRooms,
        Icons.Default.LocalGroceryStore,
        Icons.Default.CreditCard,
        Icons.Default.Celebration,
        Icons.Default.SportsEsports,
        Icons.Default.CardGiftcard,
        Icons.Default.Apartment,
        Icons.Default.Checkroom,
        Icons.Default.Commute,
        Icons.Default.Face,
        Icons.Default.Favorite,
        Icons.Default.FitnessCenter,
        Icons.Default.Flight,
        Icons.Default.Grass,
        Icons.Default.Handyman,
        Icons.Default.LocalBar,
        Icons.Default.Movie,
        Icons.Default.MusicNote,
        Icons.Default.Security,
        Icons.Default.Smartphone,
        Icons.Default.SportsBasketball,
        Icons.Default.Subscriptions,
        Icons.Default.WaterDrop,
        Icons.Default.Wifi,
        Icons.AutoMirrored.Filled.MenuBook,
        Icons.AutoMirrored.Filled.TrendingUp,
        // New icons - only include ones that are definitely available
        Icons.Default.LocalMall,
        Icons.Default.ShoppingBag,
        Icons.Default.LocalDining,
        Icons.Default.LocalPizza,
        Icons.Default.RiceBowl,
        Icons.Default.FoodBank,
        Icons.Default.Cookie,
        Icons.Default.Cake,
        Icons.Default.LocalPharmacy,
        Icons.Default.MedicalServices,
        Icons.Default.Medication,
        Icons.Default.Vaccines,
        Icons.Default.Bolt,
        Icons.Default.WaterDrop,
        Icons.Default.Lightbulb,
        Icons.Default.House,
        Icons.Default.BedroomParent,
        Icons.Default.Kitchen,
        Icons.Default.Chair,
        Icons.Default.Bathtub,
        Icons.Default.Iron,
        Icons.Default.CleaningServices,
        Icons.Default.Microwave,
        Icons.Default.Tv,
        Icons.Default.Laptop,
        Icons.Default.Computer,
        Icons.Default.Call,
        Icons.Default.CameraAlt,
        Icons.Default.Train,
        Icons.Default.Luggage,
        Icons.Default.FlightTakeoff,
        Icons.Default.AirplanemodeActive,
        Icons.Default.LocalShipping,
        Icons.Default.Garage,
        Icons.Default.SportsSoccer,
        Icons.Default.SportsBar,
        Icons.Default.Pool,
        Icons.Default.Spa,
        Icons.Default.SelfImprovement,
        Icons.Default.Brush,
        Icons.Default.Palette,
        Icons.Default.Nightlife,
        Icons.Default.Park,
        Icons.Default.Deck,
        Icons.Default.Yard,
        Icons.Default.Forest,
        Icons.Default.Toys,
        Icons.Default.ChildFriendly,
        Icons.Default.Backpack,
        Icons.Default.Build,
        Icons.Default.Construction,
        Icons.Default.Hardware,
        Icons.Default.Umbrella,
        Icons.Default.Dry,
        Icons.Default.CalendarMonth,
        Icons.Default.Cloud
    )

    // Icons for income categories
    val incomeIcons = listOf(
        Icons.Default.AttachMoney,
        Icons.Default.Payments,
        Icons.Default.AccountBalance,
        Icons.Default.MoneyOff,
        Icons.Default.Work,
        Icons.Default.Savings,
        Icons.Default.LocalAtm,
        Icons.Default.CardGiftcard,
        Icons.Default.BusinessCenter,
        Icons.Default.Casino,
        Icons.Default.Copyright,
        Icons.Default.EmojiEvents,
        Icons.Default.EventSeat,
        Icons.Default.FamilyRestroom,
        Icons.Default.Gavel,
        Icons.Default.Handshake,
        Icons.Default.HealthAndSafety,
        Icons.Default.House,
        Icons.Default.PersonOff,
        Icons.Default.PieChart,
        Icons.Default.Receipt,
        Icons.Default.School,
        Icons.AutoMirrored.Filled.TrendingUp,
        Icons.Default.Computer,
        Icons.Default.AutoAwesome,
        // New icons
        Icons.Default.AccountBalanceWallet,
        Icons.Default.Wallet,
        Icons.Default.CreditScore,
        Icons.Default.Calculate,
        Icons.AutoMirrored.Filled.ReceiptLong,
        Icons.Default.Insights,
        Icons.Default.Diamond,
        Icons.Default.Agriculture,
        Icons.Default.Science,
        Icons.Default.Biotech,
        Icons.Default.Psychology,
        Icons.Default.Flood
    )

    // Explicit R8-safe map of icon names to ImageVector instances
    private val iconsByName: Map<String, ImageVector> by lazy {
        buildMap {
            (expenseIcons + incomeIcons).forEach { icon ->
                val shortName = icon.name.substringAfterLast('.')
                if (shortName.isNotBlank()) {
                    put(shortName, icon)
                }
            }
            // Extra icons used in default category fallbacks
            put("Business", Icons.Default.Business)
            put("MonetizationOn", Icons.Default.MonetizationOn)
            put("CurrencyExchange", Icons.Default.CurrencyExchange)
            put("MoreHoriz", Icons.Default.MoreHoriz)
            put("ShoppingCart", Icons.Default.ShoppingCart)
            put("AttachMoney", Icons.Default.AttachMoney)
        }
    }

    private val namesByIcon: Map<ImageVector, String> by lazy {
        buildMap {
            iconsByName.forEach { (name, icon) ->
                putIfAbsent(icon, name)
            }
        }
    }

    private val defaultExpensePalette = listOf(
        0xFFE57373L, // Red
        0xFF64B5F6L, // Blue
        0xFFFFD54FL, // Yellow
        0xFF81C784L, // Green
        0xFFBA68C8L, // Purple
        0xFF4FC3F7L, // Light Blue
        0xFFFF8A65L, // Orange
        0xFF9575CDL, // Deep Purple
        0xFF4DB6ACL, // Teal
        0xFFF06292L, // Pink
        0xFF7986CBL, // Indigo
        0xFFA1887FL, // Brown
        0xFF90A4AEL, // Blue Grey
        0xFFFFB74DL, // Amber
        0xFFAED581L  // Light Green
    )

    private val defaultIncomePalette = listOf(
        0xFF4CAF50L, // Green
        0xFF009688L, // Teal
        0xFF00BCD4L, // Cyan
        0xFF2196F3L, // Blue
        0xFF3F51B5L, // Indigo
        0xFFFF9800L, // Orange
        0xFFE91E63L, // Pink
        0xFF9C27B0L, // Purple
        0xFF4FC3F7L, // Light Blue
        0xFF81C784L  // Light Green
    )

    /**
     * Returns a stable, R8-safe string name for the given [ImageVector].
     */
    fun getIconName(icon: ImageVector, isExpense: Boolean): String {
        namesByIcon[icon]?.let { return it }

        val shortFromVector = icon.name.substringAfterLast('.').trim()
        if (shortFromVector.isNotEmpty() && !shortFromVector.startsWith("ImageVector@")) {
            return shortFromVector
        }

        val icons = if (isExpense) expenseIcons else incomeIcons
        val index = icons.indexOf(icon)
        if (index != -1) {
            return if (isExpense) "ExpenseIcon_$index" else "IncomeIcon_$index"
        }

        return if (isExpense) "ShoppingCart" else "AttachMoney"
    }

    /**
     * Returns the default icon name for a category when no custom icon is saved.
     */
    fun getDefaultIconName(categoryName: String, isExpense: Boolean): String {
        val normalized = categoryName.trim().lowercase()
        return if (isExpense) {
            when (normalized) {
                "groceries", "намирнице", "namirnice" -> "LocalGroceryStore"
                "utilities", "bills", "рачуни", "računi", "racuni", "taxes", "порези", "porezi", "services", "услуге", "usluge", "other", "остало", "ostalo" -> "Receipt"
                "комуналије", "komunalije" -> "WaterDrop"
                "rent", "кирија", "kirija", "станарина", "stanarina" -> "Apartment"
                "transportation", "car", "ауто", "auto", "превоз", "prevoz", "rampa", "рампа", "parking", "паркинг" -> "DirectionsCar"
                "transport", "commute" -> "Commute"
                "entertainment", "забава", "zabava" -> "SportsEsports"
                "health", "здравље", "zdravlje" -> "LocalHospital"
                "education", "образовање", "obrazovanje" -> "School"
                "books", "књиге", "knjige" -> "MenuBook"
                "clothing", "одећа", "odeća", "odeca" -> "Checkroom"
                "travel", "путовање", "putovanje" -> "Flight"
                "food", "храна", "hrana", "restaurant", "ресторан", "restoran" -> "Restaurant"
                "coffee", "cafe", "кафа", "kafa" -> "LocalCafe"
                "alcohol", "алкохол", "alkohol" -> "LocalBar"
                "cigarettes", "цигарете", "cigarete" -> "SmokingRooms"
                "gifts", "поклони", "pokloni" -> "CardGiftcard"
                "subscriptions", "претплате", "pretplate" -> "Subscriptions"
                "electronics", "електроника", "elektronika" -> "Devices"
                "home", "кућа", "kuća", "kuca" -> "Home"
                "beauty", "лепота", "lepota", "personal_care", "лична нега", "licna nega" -> "Face"
                "pets", "љубимци", "ljubimci", "кућни љубимци", "kucni ljubimci" -> "Pets"
                "sports", "спорт", "sport", "fitness", "фитнес", "fitnes" -> "FitnessCenter"
                "investments", "инвестиције", "investicije" -> "TrendingUp"
                "debt", "дуг", "dug", "loan", "кредит", "kredit" -> "CreditCard"
                "insurance", "осигурање", "osiguranje" -> "Security"
                "charity", "добротворно", "dobrotvorno", "донације", "donacije" -> "Favorite"
                "business", "пословни трошкови", "poslovni troskovi" -> "BusinessCenter"
                "children", "деца", "deca" -> "ChildCare"
                "shopping", "куповина", "kupovina" -> "ShoppingCart"
                "maintenance", "одржавање", "održavanje", "odrzavanje" -> "Handyman"
                "savings", "штедња", "stednja" -> "Savings"
                "celebration", "прослава", "proslava" -> "Celebration"
                "games", "игре", "igre" -> "Casino"
                "music", "музика", "muzika" -> "MusicNote"
                "movies", "филмови", "filmovi" -> "Movie"
                "internet", "интернет" -> "Wifi"
                "phone", "телефон", "telefon" -> "Smartphone"
                "mortgage", "хипотека", "hipoteka" -> "AccountBalance"
                "furniture", "намештај", "nameštaj" -> "Chair"
                "garden", "башта", "bašta" -> "Grass"
                else -> "ShoppingCart"
            }
        } else {
            when (normalized) {
                "salary", "плата", "plata", "зарада", "zarada" -> "Work"
                "paycheck" -> "Payments"
                "bonus", "бонус" -> "EmojiEvents"
                "dividend", "дивиденда", "dividenda" -> "PieChart"
                "rent", "rental", "закуп", "zakup", "рентал" -> "House"
                "gift", "поклон", "poklon" -> "CardGiftcard"
                "interest", "камата", "kamata" -> "AccountBalance"
                "refund", "повраћај", "povraćaj", "повраћај новца", "povracaj novca" -> "MoneyOff"
                "side_job", "side hustle", "додатни посао", "dodatni posao" -> "BusinessCenter"
                "sale", "продаја", "prodaja" -> "LocalAtm"
                "savings", "уштеђевина", "ušteđevina" -> "Savings"
                "cash", "готовина", "gotovina" -> "LocalAtm"
                "investment", "инвестиција", "investicija" -> "TrendingUp"
                "freelance", "фриленс", "frilens" -> "Computer"
                "commission", "провизија", "provizija" -> "Handshake"
                "royalty", "ројалти", "rojalty" -> "Copyright"
                "pension", "пензија", "penzija" -> "EventSeat"
                "alimony", "алиментација", "alimentacija" -> "FamilyRestroom"
                "child support", "издржавање детета", "izdržavanje deteta" -> "ChildCare"
                "tax return", "повраћај пореза", "povraćaj poreza" -> "Receipt"
                "inheritance", "наследство", "nasledstvo" -> "AutoAwesome"
                "lottery", "лутрија", "lutrija" -> "Casino"
                "scholarship", "стипендија", "stipendija" -> "School"
                "grant", "грант" -> "Gavel"
                "social security", "социјална помоћ" -> "HealthAndSafety"
                "unemployment", "накнада за незапосленост" -> "PersonOff"
                "other", "друго", "drugo", "остало", "ostalo" -> "AccountBalanceWallet"
                else -> "AttachMoney"
            }
        }
    }

    /**
     * Returns a deterministic default ARGB color value for a category.
     */
    fun getDefaultCategoryColorValue(categoryName: String, isExpense: Boolean): Long {
        val palette = if (isExpense) defaultExpensePalette else defaultIncomePalette
        val index = abs(categoryName.hashCode()) % palette.size
        return palette[index]
    }

    fun getDefaultCategoryColor(categoryName: String, isExpense: Boolean): Color {
        return Color(getDefaultCategoryColorValue(categoryName, isExpense))
    }

    /**
     * Find an icon by name in all icon collections.
     */
    fun findIconByName(iconName: String): ImageVector? {
        if (iconName.isBlank()) return null

        iconsByName[iconName]?.let { return it }

        // Handle indexed formats
        if (iconName.startsWith("ExpenseIcon_")) {
            val index = iconName.removePrefix("ExpenseIcon_").toIntOrNull()
            if (index != null && index in expenseIcons.indices) {
                return expenseIcons[index]
            }
        }

        if (iconName.startsWith("IncomeIcon_")) {
            val index = iconName.removePrefix("IncomeIcon_").toIntOrNull()
            if (index != null && index in incomeIcons.indices) {
                return incomeIcons[index]
            }
        }

        // Reflection fallback for any icon not in the prebuilt map
        try {
            val field = Icons.Default::class.java.getDeclaredField(iconName)
            field.isAccessible = true
            (field.get(Icons.Default) as? ImageVector)?.let { return it }
        } catch (_: Exception) {
        }

        try {
            val field = Icons.AutoMirrored.Filled::class.java.getDeclaredField(iconName)
            field.isAccessible = true
            (field.get(Icons.AutoMirrored.Filled) as? ImageVector)?.let { return it }
        } catch (_: Exception) {
        }

        try {
            val field = Icons.Filled::class.java.getDeclaredField(iconName)
            field.isAccessible = true
            (field.get(Icons.Filled) as? ImageVector)?.let { return it }
        } catch (_: Exception) {
        }

        return null
    }
}
