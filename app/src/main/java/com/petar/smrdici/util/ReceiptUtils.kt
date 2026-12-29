package com.petar.smrdici.util

import kotlin.math.ceil

object ReceiptUtils {
    /**
     * Zaokružuje iznos na prvu sledeću desetinu.
     * Npr. 139.00 -> 150.00
     *      130.00 -> 130.00
     *      1242.50 -> 1250.00
     */
    fun roundUpToNextTen(amount: Double): Double {
        if (amount <= 0) return 0.0
        return ceil(amount / 10.0) * 10.0
    }
}