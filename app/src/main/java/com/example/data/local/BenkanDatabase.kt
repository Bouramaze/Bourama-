package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        SellerApplicationEntity::class,
        ShopEntity::class,
        ProductEntity::class,
        CartItemEntity::class,
        FavoriteEntity::class,
        OrderEntity::class,
        OrderMessageEntity::class,
        ReviewEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class,
        PlatformConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BenkanDatabase : RoomDatabase() {
    abstract fun dao(): BenkanDao

    companion object {
        @Volatile
        private var INSTANCE: BenkanDatabase? = null

        fun getInstance(context: Context): BenkanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BenkanDatabase::class.java,
                    "benkan_marketplace.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
