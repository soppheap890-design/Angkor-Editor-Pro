package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String, // "KEYSTORE", "SECRET", "KEYPAIR"
    val label: String,
    val algorithm: String,
    val alias: String = "",
    val subjectDn: String = "",
    val sha1: String = "",
    val sha256: String = "",
    val primaryValue: String = "",
    val secondaryValue: String = "",
    val keystoreFilePath: String = "",
    val validUntilMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)
