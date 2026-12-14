package com.example.kelyra.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        WalletTransactionEntity::class,
        PaymentOrderEntity::class,
        ConsultationEntity::class,
        ChatMessageEntity::class,
        PromoCodeEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class KelyraDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun walletTransactionDao(): WalletTransactionDao
    abstract fun paymentOrderDao(): PaymentOrderDao
    abstract fun consultationDao(): ConsultationDao
    abstract fun promoCodeDao(): PromoCodeDao

    companion object {
        @Volatile
        private var INSTANCE: KelyraDatabase? = null

        fun getDatabase(context: Context): KelyraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KelyraDatabase::class.java,
                    "kelyra_master_database.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
