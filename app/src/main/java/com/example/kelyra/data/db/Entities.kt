package com.example.kelyra.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.kelyra.data.model.*
import kotlinx.serialization.Serializable

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true)
    ]
)
@Serializable
data class UserEntity(
    @PrimaryKey
    val id: String,
    val email: String,
    val name: String,
    val role: String = "user", // "user" or "admin"
    val tickets: Int = 2,
    val crystals: Int = 0,
    val language: String = "id",
    val passwordHash: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toUser(): User {
        return User(
            id = id,
            email = email,
            name = name,
            role = role,
            tickets = tickets,
            crystals = crystals,
            language = language
        )
    }

    companion object {
        fun fromUser(user: User, passwordHash: String = "", createdAt: Long = System.currentTimeMillis()): UserEntity {
            return UserEntity(
                id = user.id,
                email = user.email.trim().lowercase(),
                name = user.name,
                role = user.role,
                tickets = user.tickets,
                crystals = user.crystals,
                language = user.language,
                passwordHash = passwordHash,
                createdAt = createdAt,
                updatedAt = System.currentTimeMillis()
            )
        }
    }
}

@Entity(
    tableName = "wallet_transactions",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["timestamp"])
    ]
)
@Serializable
data class WalletTransactionEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val type: String, // "credit" or "debit"
    val currency: String, // "tiket" or "kristal"
    val amount: Int,
    val reason: String,
    val createdAt: String,
    val timestamp: Long = System.currentTimeMillis(),
    val adminSender: String = ""
) {
    fun toWalletTransaction(): WalletTransaction {
        return WalletTransaction(
            id = id,
            type = type,
            currency = currency,
            amount = amount,
            reason = reason,
            createdAt = createdAt
        )
    }
}

@Entity(
    tableName = "payment_orders",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["status"])
    ]
)
@Serializable
data class PaymentOrderEntity(
    @PrimaryKey
    val orderId: String,
    val userId: String,
    val packageId: String,
    val packageName: String,
    val crystals: Int,
    val amount: Double,
    val currency: String = "IDR",
    val gateway: String,
    val channel: String,
    val status: String,
    val snapToken: String = "",
    val qrCodePayload: String = "",
    val vaNumber: String = "",
    val bankName: String = "",
    val deepLinkUrl: String = "",
    val createdAt: String,
    val completedAt: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    // TAHAP XXIV (FASE 82) -- baru: entity ini sudah ada sejak awal proyek, tapi
    // tidak pernah punya konversi balik ke model (konsisten dengan celah T2 yang
    // ditemukan fase ini -- entity-nya juga tidak pernah benar-benar ditulis/dibaca).
    fun toPaymentOrder(): PaymentOrder {
        return PaymentOrder(
            orderId = orderId,
            packageId = packageId,
            packageName = packageName,
            crystals = crystals,
            amount = amount,
            currency = currency,
            gateway = gateway,
            channel = channel,
            status = status,
            snapToken = snapToken,
            qrCodePayload = qrCodePayload,
            vaNumber = vaNumber,
            bankName = bankName,
            deepLinkUrl = deepLinkUrl,
            createdAt = createdAt,
            completedAt = completedAt
        )
    }
}

@Entity(
    tableName = "promo_codes",
    indices = [
        Index(value = ["code"], unique = true)
    ]
)
@Serializable
data class PromoCodeEntity(
    @PrimaryKey
    val id: String,
    val code: String,
    val discountPct: Int,
    val expiryTimestamp: Long,
    val maxUses: Int,
    val currentUses: Int = 0,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toPromoCode(): PromoCode {
        return PromoCode(
            id = id,
            code = code,
            discountPct = discountPct,
            expiryTimestamp = expiryTimestamp,
            maxUses = maxUses,
            currentUses = currentUses,
            active = active
        )
    }
}

@Entity(
    tableName = "consultations",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["timestamp"])
    ]
)
@Serializable
data class ConsultationEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val dukunId: String,
    val dukunHost: String,
    val birthDate: String,
    val birthTime: String = "",
    val targetBirthDate: String = "",
    val gender: String = "",
    val question: String = "",
    val resultJson: String,
    val currencyUsed: String = "tiket",
    val tokensUsed: Int = 1,
    val language: String = "id",
    val remainingQuestions: Int = 0,
    val createdAt: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toConsultation(): Consultation? {
        return try {
            val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
            val parsedResult = json.decodeFromString<com.example.kelyra.data.model.ReadingResult>(resultJson)
            Consultation(
                id = id,
                dukunId = dukunId,
                dukunHost = dukunHost,
                birthDate = birthDate,
                birthTime = birthTime,
                targetBirthDate = targetBirthDate,
                gender = gender,
                question = question,
                result = parsedResult,
                createdAt = createdAt,
                currencyUsed = currencyUsed,
                tokensUsed = tokensUsed,
                language = language,
                remainingQuestions = remainingQuestions
            )
        } catch (e: Exception) {
            null
        }
    }
}

@Entity(
    tableName = "chat_messages",
    indices = [
        Index(value = ["consultationId"]),
        Index(value = ["timestamp"])
    ]
)
@Serializable
data class ChatMessageEntity(
    @PrimaryKey
    val id: String,
    val consultationId: String,
    val role: String,
    val content: String,
    val emotion: String = "normal",
    val createdAt: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toChatMessage(): ChatMessage {
        return ChatMessage(
            id = id,
            consultationId = consultationId,
            role = role,
            content = content,
            emotion = emotion,
            createdAt = createdAt,
            timestamp = timestamp
        )
    }
}

