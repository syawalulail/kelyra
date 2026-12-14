package com.example.kelyra.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    suspend fun getAllUsersDirect(): List<UserEntity>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun getUserById(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserByIdDirect(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(TRIM(email)) = LOWER(TRIM(:email)) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET role = :role, updatedAt = :updatedAt WHERE id = :userId")
    suspend fun updateRole(userId: String, role: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE users SET language = :language, updatedAt = :updatedAt WHERE id = :userId")
    suspend fun updateLanguage(userId: String, language: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE users SET tickets = :tickets, crystals = :crystals, updatedAt = :updatedAt WHERE id = :userId")
    suspend fun updateBalance(userId: String, tickets: Int, crystals: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE users SET tickets = tickets + :delta, updatedAt = :updatedAt WHERE id = :userId")
    suspend fun addTickets(userId: String, delta: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE users SET crystals = crystals + :delta, updatedAt = :updatedAt WHERE id = :userId")
    suspend fun addCrystals(userId: String, delta: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUser(userId: String)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: String)
}

@Dao
interface WalletTransactionDao {
    @Query("SELECT * FROM wallet_transactions WHERE userId = :userId ORDER BY timestamp DESC")
    fun getTransactionsForUser(userId: String): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions WHERE userId = :userId ORDER BY timestamp DESC")
    suspend fun getTransactionsForUserDirect(userId: String): List<WalletTransactionEntity>

    @Query("SELECT * FROM wallet_transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<WalletTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txList: List<WalletTransactionEntity>)
}

@Dao
interface PaymentOrderDao {
    @Query("SELECT * FROM payment_orders WHERE userId = :userId ORDER BY timestamp DESC")
    fun getOrdersForUser(userId: String): Flow<List<PaymentOrderEntity>>

    @Query("SELECT * FROM payment_orders ORDER BY timestamp DESC")
    fun getAllOrders(): Flow<List<PaymentOrderEntity>>

    @Query("SELECT * FROM payment_orders ORDER BY timestamp ASC")
    suspend fun getAllOrdersDirect(): List<PaymentOrderEntity>

    @Query("SELECT * FROM payment_orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: String): PaymentOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: PaymentOrderEntity)

    @Update
    suspend fun updateOrder(order: PaymentOrderEntity)
}

@Dao
interface ConsultationDao {
    @Query("SELECT * FROM consultations WHERE userId = :userId ORDER BY timestamp DESC")
    fun getConsultationsForUser(userId: String): Flow<List<ConsultationEntity>>

    @Query("SELECT * FROM consultations WHERE userId = :userId ORDER BY timestamp DESC")
    suspend fun getConsultationsForUserDirect(userId: String): List<ConsultationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsultation(consultation: ConsultationEntity)

    @Update
    suspend fun updateConsultation(consultation: ConsultationEntity)

    @Query("UPDATE consultations SET remainingQuestions = :remainingQuestions WHERE id = :consultationId")
    suspend fun updateRemainingQuestions(consultationId: String, remainingQuestions: Int)

    // FASE 37 (TAHAP XIV) -- persist gerbang_terkunci.isi_terbuka setelah dibuka, lewat
    // re-serialize ReadingResult utuh (bukan kolom baru per-gerbang; hanya SATU gerbang
    // per bacaan di versi pertama ini).
    @Query("UPDATE consultations SET resultJson = :resultJson WHERE id = :consultationId")
    suspend fun updateResultJson(consultationId: String, resultJson: String)

    @Query("SELECT * FROM chat_messages WHERE consultationId = :consultationId ORDER BY timestamp ASC")
    fun getChatMessages(consultationId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE consultationId = :consultationId ORDER BY timestamp ASC")
    suspend fun getChatMessagesDirect(consultationId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(msg: ChatMessageEntity)
}

@Dao
interface PromoCodeDao {
    @Query("SELECT * FROM promo_codes ORDER BY createdAt DESC")
    fun getAllPromos(): Flow<List<PromoCodeEntity>>

    @Query("SELECT * FROM promo_codes WHERE code = :code LIMIT 1")
    suspend fun getPromoByCode(code: String): PromoCodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromo(promo: PromoCodeEntity)

    @Update
    suspend fun updatePromo(promo: PromoCodeEntity)

    @Query("DELETE FROM promo_codes WHERE id = :id")
    suspend fun deletePromoById(id: String)

    @Query("UPDATE promo_codes SET currentUses = currentUses + 1 WHERE id = :id")
    suspend fun incrementUsage(id: String)
}
