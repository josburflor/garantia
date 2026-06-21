package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val brand: String,
    val purchaseDate: Long,
    val price: Double,
    val category: String,
    val imageUrl: String? = null,
    val status: String = "Vigente",
    val warrantyDurationYears: Int = 3,
    val warrantyEndDate: Long = purchaseDate + (warrantyDurationYears * 365L * 24 * 60 * 60 * 1000),
    val serialNumber: String? = null,
    val seller: String? = null,
    val coverageType: String? = null
)

@Entity(tableName = "claims")
data class Claim(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val productId: String,
    val status: String = "Borrador",
    val reason: String,
    val message: String,
    val createdAt: Long = System.currentTimeMillis(),
    val attachmentName: String? = null
)

@Entity(tableName = "repairs")
data class Repair(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val productId: String,
    val description: String,
    val cost: Double,
    val repairDate: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sender: String, // "usuario" or "asistente"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val productIdLink: String? = null
)
