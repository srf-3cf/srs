package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.RiceBowl
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.util.AppLanguage

enum class ProductCategory(
    val id: String,
    val labelFa: String,
    val labelEn: String,
    val icon: ImageVector,
) {
    ALL("all", "همه", "All", Icons.Rounded.GridView),
    DAIRY("dairy", "لبنیات", "Dairy", Icons.Rounded.LocalDrink),
    STAPLES("staples", "کالاهای اساسی", "Staples", Icons.Rounded.RiceBowl),
    BEVERAGES("beverages", "نوشیدنی و چای", "Beverages", Icons.Rounded.LocalCafe),
    SNACKS("snacks", "تنقلات", "Snacks", Icons.Rounded.Cookie),
    SPICES("spices", "زعفران و ادویه", "Saffron & Spices", Icons.Rounded.AutoAwesome),
    HOME_CARE("home_care", "شوینده و بهداشتی", "Home Care", Icons.Rounded.CleaningServices);

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.FA) labelFa else labelEn

    companion object {
        fun fromId(id: String?): ProductCategory =
            entries.find { it.id == id } ?: STAPLES
    }
}
