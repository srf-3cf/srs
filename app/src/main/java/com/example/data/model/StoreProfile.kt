package com.example.data.model

import com.example.util.AppLanguage

/**
 * Single configurable store profile for the active supermarket location.
 * Replaces fabricated multi-chain comparisons and invented discount tiers.
 */
data class StoreProfile(
    val id: String = DEFAULT_STORE_ID,
    val nameFa: String = DEFAULT_NAME_FA,
    val nameEn: String = DEFAULT_NAME_EN,
    val branchFa: String = DEFAULT_BRANCH_FA,
    val branchEn: String = DEFAULT_BRANCH_EN,
) {
    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.FA) nameFa else nameEn

    fun displayBranch(language: AppLanguage): String =
        if (language == AppLanguage.FA) branchFa else branchEn

    fun displayFullName(language: AppLanguage): String {
        val name = displayName(language)
        val branch = displayBranch(language)
        return if (branch.isBlank()) name else "$name ($branch)"
    }

    companion object {
        const val DEFAULT_STORE_ID = "local_sample_store"
        const val DEFAULT_NAME_FA = "فروشگاه نمونه"
        const val DEFAULT_NAME_EN = "Sample Store"
        const val DEFAULT_BRANCH_FA = "شعبه مرکزی"
        const val DEFAULT_BRANCH_EN = "Central Branch"
    }
}
