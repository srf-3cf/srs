package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.StoreProfile
import com.example.util.AppLanguage
import com.example.util.CurrencyUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.scanMartDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "scanmart_iran_prefs",
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.FA,
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val usePersianDigits: Boolean = true,
    val darkMode: Boolean = false,
    val storeProfile: StoreProfile = StoreProfile(),
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val STORE_NAME_FA = stringPreferencesKey("store_name_fa")
        val STORE_NAME_EN = stringPreferencesKey("store_name_en")
        val STORE_BRANCH_FA = stringPreferencesKey("store_branch_fa")
        val STORE_BRANCH_EN = stringPreferencesKey("store_branch_en")
    }

    val preferences: Flow<UserPreferences> = context.scanMartDataStore.data.map { prefs ->
        val language = when (prefs[Keys.LANGUAGE]) {
            AppLanguage.EN.code -> AppLanguage.EN
            else -> AppLanguage.FA
        }
        val currency = when (prefs[Keys.CURRENCY]) {
            CurrencyUnit.RIAL.name -> CurrencyUnit.RIAL
            else -> CurrencyUnit.TOMAN
        }
        val profile = StoreProfile(
            id = StoreProfile.DEFAULT_STORE_ID,
            nameFa = prefs[Keys.STORE_NAME_FA]?.takeIf { it.isNotBlank() }
                ?: StoreProfile.DEFAULT_NAME_FA,
            nameEn = prefs[Keys.STORE_NAME_EN]?.takeIf { it.isNotBlank() }
                ?: StoreProfile.DEFAULT_NAME_EN,
            branchFa = prefs[Keys.STORE_BRANCH_FA] ?: StoreProfile.DEFAULT_BRANCH_FA,
            branchEn = prefs[Keys.STORE_BRANCH_EN] ?: StoreProfile.DEFAULT_BRANCH_EN,
        )
        UserPreferences(
            language = language,
            currency = currency,
            usePersianDigits = prefs[Keys.PERSIAN_DIGITS] ?: (language == AppLanguage.FA),
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            storeProfile = profile,
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
            prefs[Keys.PERSIAN_DIGITS] = (language == AppLanguage.FA)
        }
    }

    suspend fun setCurrency(currency: CurrencyUnit) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.CURRENCY] = currency.name
        }
    }

    suspend fun setUsePersianDigits(enabled: Boolean) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.PERSIAN_DIGITS] = enabled
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setStoreProfile(name: String, branch: String, language: AppLanguage) {
        context.scanMartDataStore.edit { prefs ->
            val cleanName = name.trim()
            val cleanBranch = branch.trim()
            if (cleanName.isNotEmpty()) {
                if (language == AppLanguage.FA) {
                    prefs[Keys.STORE_NAME_FA] = cleanName
                } else {
                    prefs[Keys.STORE_NAME_EN] = cleanName
                }
            }
            if (language == AppLanguage.FA) {
                prefs[Keys.STORE_BRANCH_FA] = cleanBranch
            } else {
                prefs[Keys.STORE_BRANCH_EN] = cleanBranch
            }
        }
    }
}
