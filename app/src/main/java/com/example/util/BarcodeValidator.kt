package com.example.util

/**
 * GS1 barcode check-digit validator (Modulo-10) for EAN-13, EAN-8, and UPC-A.
 */
object BarcodeValidator {
    fun normalizeDigits(raw: String): String =
        IranFormat.toLatinDigits(raw).filter { it.isDigit() }

    fun computeEan13CheckDigit(first12Digits: String): Int? {
        if (first12Digits.length != 12 || !first12Digits.all { it.isDigit() }) return null
        var sum = 0
        for (i in 0 until 12) {
            val digit = first12Digits[i] - '0'
            val weight = if (i % 2 == 0) 1 else 3
            sum += digit * weight
        }
        return (10 - (sum % 10)) % 10
    }

    fun isValidEan13(rawBarcode: String): Boolean {
        val digits = normalizeDigits(rawBarcode)
        if (digits.length != 13) return false
        val expected = computeEan13CheckDigit(digits.substring(0, 12)) ?: return false
        return (digits[12] - '0') == expected
    }

    fun isValidEan8(rawBarcode: String): Boolean {
        val digits = normalizeDigits(rawBarcode)
        if (digits.length != 8) return false
        var sum = 0
        for (i in 0 until 7) {
            val digit = digits[i] - '0'
            val weight = if (i % 2 == 0) 3 else 1
            sum += digit * weight
        }
        val expected = (10 - (sum % 10)) % 10
        return (digits[7] - '0') == expected
    }

    fun isValidUpcA(rawBarcode: String): Boolean {
        val digits = normalizeDigits(rawBarcode)
        if (digits.length != 12) return false
        return isValidEan13("0$digits")
    }

    fun isValidRetailBarcode(rawBarcode: String): Boolean {
        val digits = normalizeDigits(rawBarcode)
        return when (digits.length) {
            13 -> isValidEan13(digits)
            12 -> isValidUpcA(digits)
            8 -> isValidEan8(digits)
            else -> false
        }
    }
}
