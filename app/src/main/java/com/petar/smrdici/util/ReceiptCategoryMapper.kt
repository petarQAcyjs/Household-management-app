package com.petar.smrdici.util

object ReceiptCategoryMapper {
    /**
     * Vraća predloženu naziv kategorije na osnovu imena prodavnice/trgovca
     */
    fun mapMerchantToCategory(merchantName: String): String {
        val uppercaseName = merchantName.uppercase()
        return when {
            uppercaseName.contains("MAXI") ||
                    uppercaseName.contains("IDEA") ||
                    uppercaseName.contains("LIDL") ||
                    uppercaseName.contains("RODA") ||
                    uppercaseName.contains("VERO") ||
                    uppercaseName.contains("AROMA") ||
                    uppercaseName.contains("MERCATOR") ||
                    uppercaseName.contains("UNIVEREXPORT") -> "FOOD" // ili naziv vaše kategorije za hranu

            uppercaseName.contains("NIS") ||
                    uppercaseName.contains("GAZPROM") ||
                    uppercaseName.contains("SHELL") ||
                    uppercaseName.contains("LUKOIL") ||
                    uppercaseName.contains("EKO") ||
                    uppercaseName.contains("PETROL") -> "TRANSPORT"

            uppercaseName.contains("LILLY") ||
                    uppercaseName.contains("DM") -> "HEALTH"

            else -> "OTHER"
        }
    }
}