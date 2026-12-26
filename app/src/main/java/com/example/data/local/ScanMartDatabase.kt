package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProductEntity::class,
        CartItemEntity::class,
        StoreCounterEntity::class,
        ReceiptEntity::class,
        ReceiptLineEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class ScanMartDatabase : RoomDatabase() {
    abstract fun scanMartDao(): ScanMartDao

    companion object {
        @Volatile
        private var instance: ScanMartDatabase? = null

        fun getInstance(context: Context): ScanMartDatabase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }

        private fun buildDatabase(context: Context): ScanMartDatabase {
            return Room.databaseBuilder(
                context,
                ScanMartDatabase::class.java,
                "scanmart_iran.db",
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}
