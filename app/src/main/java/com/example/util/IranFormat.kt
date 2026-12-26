package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    FA("fa", true),
    EN("en", false),
}

enum class CurrencyUnit {
    TOMAN,
    RIAL,
}

data class BarcodeOrigin(
    val isIranian: Boolean,
    val countryFa: String,
    val countryEn: String,
    val prefix: String,
)

object IranFormat {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    private val numberFormat: DecimalFormat by lazy {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
        }
        DecimalFormat("#,###", symbols)
    }

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val pIdx = persianDigits.indexOf(ch)
            val aIdx = arabicDigits.indexOf(ch)
            when {
                pIdx >= 0 -> sb.append(('0' + pIdx))
                aIdx >= 0 -> sb.append(('0' + aIdx))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDigits(input: String, usePersian: Boolean): String =
        if (usePersian) toPersianDigits(input) else toLatinDigits(input)

    fun formatInt(value: Long, usePersian: Boolean): String {
        val formatted = numberFormat.format(value)
        return formatDigits(formatted, usePersian)
    }

    fun formatPrice(
        tomanAmount: Long,
        currency: CurrencyUnit,
        language: AppLanguage,
        usePersianDigits: Boolean,
    ): String {
        val value = if (currency == CurrencyUnit.RIAL) tomanAmount * 10L else tomanAmount
        val unit = when (currency) {
            CurrencyUnit.TOMAN -> if (language == AppLanguage.FA) "تومان" else "Toman"
            CurrencyUnit.RIAL -> if (language == AppLanguage.FA) "ریال" else "Rial"
        }
        return "${formatInt(value, usePersianDigits)} $unit"
    }

    fun formatPriceNumberOnly(
        tomanAmount: Long,
        currency: CurrencyUnit,
        usePersianDigits: Boolean,
    ): String {
        val value = if (currency == CurrencyUnit.RIAL) tomanAmount * 10L else tomanAmount
        return formatInt(value, usePersianDigits)
    }

    fun currencyLabel(currency: CurrencyUnit, language: AppLanguage): String = when (currency) {
        CurrencyUnit.TOMAN -> if (language == AppLanguage.FA) "تومان" else "Toman"
        CurrencyUnit.RIAL -> if (language == AppLanguage.FA) "ریال" else "Rial"
    }

    /**
     * Exact Gregorian to Jalali (Solar Hijri / Shamsi) date conversion.
     */
    fun formatDateTime(
        epochMillis: Long,
        language: AppLanguage,
        usePersianDigits: Boolean,
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val hh = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val mm = cal.get(Calendar.MINUTE).toString().padStart(2, '0')

        val raw = if (language == AppLanguage.FA) {
            val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
            val jmStr = jm.toString().padStart(2, '0')
            val jdStr = jd.toString().padStart(2, '0')
            "$jy/$jmStr/$jdStr - $hh:$mm"
        } else {
            val gmStr = gm.toString().padStart(2, '0')
            val gdStr = gd.toString().padStart(2, '0')
            "$gy-$gmStr-$gdStr $hh:$mm"
        }
        return formatDigits(raw, usePersianDigits)
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }

    /**
     * Detects GS1 country origin prefix — 626 represents Iran (ایران‌کد / GS1 Iran).
     */
    fun detectBarcodeOrigin(rawBarcode: String): BarcodeOrigin {
        val digits = toLatinDigits(rawBarcode).filter { it.isDigit() }
        val prefix = digits.take(3)
        return when {
            digits.startsWith("626") -> BarcodeOrigin(true, "تولید ایران", "Made in Iran", "626")
            digits.startsWith("869") -> BarcodeOrigin(false, "ترکیه", "Turkey", "869")
            digits.startsWith("629") -> BarcodeOrigin(false, "امارات", "UAE", "629")
            digits.startsWith("400") || digits.startsWith("401") || digits.startsWith("402") ||
                digits.startsWith("403") || digits.startsWith("404") || digits.startsWith("405") ->
                BarcodeOrigin(false, "آلمان", "Germany", prefix)
            digits.startsWith("50") -> BarcodeOrigin(false, "انگلستان", "UK", prefix)
            digits.startsWith("80") || digits.startsWith("81") || digits.startsWith("82") ||
                digits.startsWith("83") -> BarcodeOrigin(false, "ایتالیا", "Italy", prefix)
            digits.startsWith("30") || digits.startsWith("31") || digits.startsWith("32") ||
                digits.startsWith("33") -> BarcodeOrigin(false, "فرانسه", "France", prefix)
            digits.startsWith("690") || digits.startsWith("691") || digits.startsWith("692") ||
                digits.startsWith("693") || digits.startsWith("694") || digits.startsWith("695") ->
                BarcodeOrigin(false, "چین", "China", prefix)
            else -> BarcodeOrigin(false, "وارداتی", "Imported", prefix.ifEmpty { "---" })
        }
    }
}
