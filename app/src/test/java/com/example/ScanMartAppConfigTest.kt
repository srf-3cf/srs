package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScanMartAppConfigTest {

    @Test
    fun `app metadata uses ScanMart Iran applicationId and label`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ir.scanmart.app", context.packageName)
        assertEquals("ScanMart Iran", context.getString(R.string.app_name))
        assertFalse(BuildConfig.APPLICATION_ID.contains("aistudio"))
    }

    @Test
    fun `receipt sample notice is present in both English and Persian resources`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val enContext = base.createConfigurationContext(
            Configuration(base.resources.configuration).apply {
                setLocale(Locale.ENGLISH)
            }
        )
        val faContext = base.createConfigurationContext(
            Configuration(base.resources.configuration).apply {
                setLocale(Locale.forLanguageTag("fa"))
            }
        )
        val enNotice = enContext.getString(R.string.receipt_sample_notice)
        val faNotice = faContext.getString(R.string.receipt_sample_notice)
        assertTrue(enNotice.contains("not an official invoice", ignoreCase = true))
        assertTrue(faNotice.contains("فاکتور رسمی نیست"))
    }
}
