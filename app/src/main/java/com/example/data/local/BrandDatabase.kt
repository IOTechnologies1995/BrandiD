package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BrandScanEntity

@Database(entities = [BrandScanEntity::class], version = 1, exportSchema = false)
abstract class BrandDatabase : RoomDatabase() {
    abstract fun brandScanDao(): BrandScanDao

    companion object {
        @Volatile
        private var instance: BrandDatabase? = null

        fun getInstance(context: Context): BrandDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrandDatabase::class.java,
                    "brandid_scans.db"
                ).build().also { instance = it }
            }
        }
    }
}
