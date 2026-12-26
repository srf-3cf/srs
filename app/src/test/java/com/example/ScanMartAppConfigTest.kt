package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
}
