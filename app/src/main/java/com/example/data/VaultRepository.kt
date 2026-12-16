package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.crypto.GeneratedKeyPairResult
import com.example.crypto.GeneratedKeystoreResult
import com.example.crypto.GeneratedSecret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class VaultRepository(
    private val context: Context,
    private val vaultDao: VaultDao
) {
    val vaultItems: Flow<List<VaultItemEntity>> = vaultDao.observeAll()

    suspend fun saveKeystore(
        label: String,
        result: GeneratedKeystoreResult
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "keystores").apply { if (!exists()) mkdirs() }
        val safeAlias = result.alias.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "release" }
        val file = File(dir, "${safeAlias}_${System.currentTimeMillis()}.p12")
        file.writeBytes(result.keystoreBytes)

        val entity = VaultItemEntity(
            category = "KEYSTORE",
            label = label.ifBlank { "${result.alias} (${result.algorithmLabel})" },
            algorithm = result.algorithmLabel,
            alias = result.alias,
            subjectDn = result.subjectDn,
            sha1 = result.sha1Fingerprint,
            sha256 = result.sha256Fingerprint,
            primaryValue = result.keystoreBase64,
            secondaryValue = result.certificatePem,
            keystoreFilePath = file.absolutePath,
            validUntilMillis = result.validUntilMillis
        )
        val id = vaultDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun saveSecret(
        label: String,
        algorithm: String,
        secret: GeneratedSecret
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val entity = VaultItemEntity(
            category = "SECRET",
            label = label.ifBlank { secret.title },
            algorithm = algorithm,
            primaryValue = secret.value,
            secondaryValue = secret.envSnippet
        )
        val id = vaultDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun saveKeyPair(
        label: String,
        pair: GeneratedKeyPairResult
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val entity = VaultItemEntity(
            category = "KEYPAIR",
            label = label.ifBlank { "${pair.algorithmLabel} Keypair" },
            algorithm = pair.algorithmLabel,
            sha256 = pair.sha256Fingerprint,
            primaryValue = pair.publicPem,
            secondaryValue = pair.privatePem
        )
        val id = vaultDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun deleteItem(item: VaultItemEntity) = withContext(Dispatchers.IO) {
        if (item.keystoreFilePath.isNotBlank()) {
            runCatching { File(item.keystoreFilePath).delete() }
        }
        vaultDao.deleteById(item.id)
    }

    fun getShareUriForKeystore(filePath: String): Uri? {
        val file = File(filePath)
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}
