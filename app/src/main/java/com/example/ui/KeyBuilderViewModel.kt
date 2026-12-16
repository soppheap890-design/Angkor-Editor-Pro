package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.crypto.CryptoKeyGenerator
import com.example.crypto.GeneratedKeyPairResult
import com.example.crypto.GeneratedKeystoreResult
import com.example.crypto.GeneratedSecret
import com.example.crypto.InspectedKeystoreInfo
import com.example.crypto.KeystoreAlgorithm
import com.example.crypto.KeystoreEngine
import com.example.crypto.KeystoreInspector
import com.example.crypto.KeystoreRequest
import com.example.crypto.OutputEncoding
import com.example.crypto.SymmetricType
import com.example.data.AppDatabase
import com.example.data.VaultItemEntity
import com.example.data.VaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class KeyBuilderTab {
    KEYSTORE,
    SECRETS,
    VAULT
}

enum class SecretStudioMode(val label: String) {
    API_KEY("API / Pass"),
    SYMMETRIC("AES / HMAC"),
    KEYPAIR("SSH / PEM"),
    UUIDS("UUID v4")
}

enum class VaultFilter(val label: String) {
    ALL("All"),
    KEYSTORE("Keystores"),
    SECRET("Secrets"),
    KEYPAIR("Keypairs")
}

data class KeystoreFormState(
    val label: String = "",
    val alias: String = "upload",
    val storePassword: String = "",
    val keyPassword: String = "",
    val matchPasswords: Boolean = true,
    val algorithm: KeystoreAlgorithm = KeystoreAlgorithm.RSA_2048,
    val validityYears: Int = 25,
    val commonName: String = "Android Release",
    val orgUnit: String = "Mobile Engineering",
    val organization: String = "Key Builder Studio",
    val locality: String = "",
    val state: String = "",
    val countryCode: String = "US",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val generatedResult: GeneratedKeystoreResult? = null,
    val savedVaultId: Long? = null
)

data class CryptoSecretsState(
    val mode: SecretStudioMode = SecretStudioMode.API_KEY,
    val apiPrefix: String = "kb_live_",
    val apiLength: Int = 32,
    val includeUpper: Boolean = true,
    val includeLower: Boolean = true,
    val includeDigits: Boolean = true,
    val includeSymbols: Boolean = false,
    val currentApiSecret: GeneratedSecret = CryptoKeyGenerator.generateApiKey(
        prefix = "kb_live_",
        tokenLength = 32,
        includeUpper = true,
        includeLower = true,
        includeDigits = true,
        includeSymbols = false
    ),
    val passwordLength: Int = 20,
    val passwordIncludeSymbols: Boolean = true,
    val currentPasswordSecret: GeneratedSecret = CryptoKeyGenerator.generateStrongPassword(
        length = 20,
        includeSymbols = true
    ),
    val symmetricType: SymmetricType = SymmetricType.AES_256,
    val outputEncoding: OutputEncoding = OutputEncoding.HEX,
    val currentSymmetricSecret: GeneratedSecret = CryptoKeyGenerator.generateSymmetricKey(
        SymmetricType.AES_256,
        OutputEncoding.HEX
    ),
    val keyPairAlgorithm: KeystoreAlgorithm = KeystoreAlgorithm.EC_P256,
    val currentKeyPair: GeneratedKeyPairResult? = null,
    val isGeneratingKeyPair: Boolean = false,
    val uuidCount: Int = 5,
    val uuids: List<String> = CryptoKeyGenerator.generateUuidBatch(5)
)

data class VaultScreenState(
    val filter: VaultFilter = VaultFilter.ALL,
    val inspectorPassword: String = "",
    val inspectedFileName: String = "",
    val inspectedInfo: InspectedKeystoreInfo? = null,
    val inspectorError: String? = null,
    val isInspecting: Boolean = false
)

class KeyBuilderViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VaultRepository(
        application,
        AppDatabase.getInstance(application).vaultDao()
    )

    val vaultItems: StateFlow<List<VaultItemEntity>> = repository.vaultItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(KeyBuilderTab.KEYSTORE)
    val selectedTab: StateFlow<KeyBuilderTab> = _selectedTab.asStateFlow()

    private val _keystoreState = MutableStateFlow(KeystoreFormState())
    val keystoreState: StateFlow<KeystoreFormState> = _keystoreState.asStateFlow()

    private val _secretsState = MutableStateFlow(CryptoSecretsState())
    val secretsState: StateFlow<CryptoSecretsState> = _secretsState.asStateFlow()

    private val _vaultState = MutableStateFlow(VaultScreenState())
    val vaultState: StateFlow<VaultScreenState> = _vaultState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        generateKeyPair()
    }

    fun selectTab(tab: KeyBuilderTab) {
        _selectedTab.value = tab
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun showStatus(message: String) {
        _statusMessage.value = message
    }

    // --- Keystore Builder ---

    fun updateKeystoreForm(transform: (KeystoreFormState) -> KeystoreFormState) {
        _keystoreState.update { current ->
            val updated = transform(current).copy(errorMessage = null)
            if (updated.matchPasswords) {
                updated.copy(keyPassword = updated.storePassword)
            } else {
                updated
            }
        }
    }

    fun generateRandomKeystorePasswords() {
        val generated = CryptoKeyGenerator.generateStrongPassword(
            length = 20,
            includeSymbols = false
        ).value
        _keystoreState.update {
            it.copy(
                storePassword = generated,
                keyPassword = if (it.matchPasswords) generated else it.keyPassword,
                errorMessage = null
            )
        }
    }

    fun generateKeystore() {
        val state = _keystoreState.value
        if (state.isGenerating) return

        val effectiveKeyPw = if (state.matchPasswords) state.storePassword else state.keyPassword
        if (state.alias.trim().isEmpty()) {
            _keystoreState.update { it.copy(errorMessage = "Key alias cannot be blank.") }
            return
        }
        if (state.storePassword.length < 6 || effectiveKeyPw.length < 6) {
            _keystoreState.update {
                it.copy(errorMessage = "Keystore and key passwords must be at least 6 characters.")
            }
            return
        }

        _keystoreState.update { it.copy(isGenerating = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val request = KeystoreRequest(
                    alias = state.alias,
                    storePassword = state.storePassword,
                    keyPassword = effectiveKeyPw,
                    algorithm = state.algorithm,
                    validityYears = state.validityYears,
                    commonName = state.commonName,
                    orgUnit = state.orgUnit,
                    organization = state.organization,
                    locality = state.locality,
                    state = state.state,
                    countryCode = state.countryCode
                )
                val result = withContext(Dispatchers.Default) {
                    KeystoreEngine.generateKeystore(request)
                }
                val saved = repository.saveKeystore(
                    label = state.label.ifBlank { "${result.alias} (${result.algorithmLabel})" },
                    result = result
                )
                _keystoreState.update {
                    it.copy(
                        isGenerating = false,
                        generatedResult = result,
                        savedVaultId = saved.id
                    )
                }
                _statusMessage.value = "Keystore generated & saved to Vault"
            } catch (e: Exception) {
                _keystoreState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.message ?: "Failed to generate keystore."
                    )
                }
            }
        }
    }

    fun buildGitHubSecretsText(result: GeneratedKeystoreResult): String {
        val state = _keystoreState.value
        val keyPw = if (state.matchPasswords) state.storePassword else state.keyPassword
        return buildString {
            appendLine("RELEASE_KEYSTORE_BASE64=${result.keystoreBase64}")
            appendLine("RELEASE_KEYSTORE_PASSWORD=${state.storePassword}")
            appendLine("RELEASE_KEY_PASSWORD=$keyPw")
            appendLine("RELEASE_KEY_ALIAS=${result.alias}")
        }.trimEnd()
    }

    fun buildGradleSigningSnippet(result: GeneratedKeystoreResult): String = """
        signingConfigs {
            create("release") {
                storeFile = file("${result.alias}.p12")
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = "${result.alias}"
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    """.trimIndent()

    // --- Crypto & API Studio ---

    fun selectSecretsMode(mode: SecretStudioMode) {
        _secretsState.update { it.copy(mode = mode) }
    }

    fun updateApiKeyConfig(transform: (CryptoSecretsState) -> CryptoSecretsState) {
        _secretsState.update { current ->
            val next = transform(current)
            next.copy(
                currentApiSecret = CryptoKeyGenerator.generateApiKey(
                    prefix = next.apiPrefix,
                    tokenLength = next.apiLength,
                    includeUpper = next.includeUpper,
                    includeLower = next.includeLower,
                    includeDigits = next.includeDigits,
                    includeSymbols = next.includeSymbols
                )
            )
        }
    }

    fun regenerateApiKey() {
        updateApiKeyConfig { it }
    }

    fun updatePasswordConfig(length: Int, includeSymbols: Boolean) {
        _secretsState.update {
            it.copy(
                passwordLength = length.coerceIn(8, 64),
                passwordIncludeSymbols = includeSymbols,
                currentPasswordSecret = CryptoKeyGenerator.generateStrongPassword(
                    length = length.coerceIn(8, 64),
                    includeSymbols = includeSymbols
                )
            )
        }
    }

    fun regeneratePassword() {
        val s = _secretsState.value
        updatePasswordConfig(s.passwordLength, s.passwordIncludeSymbols)
    }

    fun updateSymmetricConfig(type: SymmetricType, encoding: OutputEncoding) {
        _secretsState.update {
            it.copy(
                symmetricType = type,
                outputEncoding = encoding,
                currentSymmetricSecret = CryptoKeyGenerator.generateSymmetricKey(type, encoding)
            )
        }
    }

    fun regenerateSymmetric() {
        val s = _secretsState.value
        updateSymmetricConfig(s.symmetricType, s.outputEncoding)
    }

    fun selectKeyPairAlgorithm(algorithm: KeystoreAlgorithm) {
        _secretsState.update { it.copy(keyPairAlgorithm = algorithm) }
        generateKeyPair()
    }

    fun generateKeyPair() {
        val alg = _secretsState.value.keyPairAlgorithm
        _secretsState.update { it.copy(isGeneratingKeyPair = true) }
        viewModelScope.launch {
            val pair = withContext(Dispatchers.Default) {
                CryptoKeyGenerator.generateAsymmetricKeyPair(alg)
            }
            _secretsState.update {
                it.copy(isGeneratingKeyPair = false, currentKeyPair = pair)
            }
        }
    }

    fun generateUuidBatch(count: Int = _secretsState.value.uuidCount) {
        val safeCount = count.coerceIn(1, 20)
        _secretsState.update {
            it.copy(
                uuidCount = safeCount,
                uuids = CryptoKeyGenerator.generateUuidBatch(safeCount)
            )
        }
    }

    fun saveSecretToVault(label: String, algorithm: String, secret: GeneratedSecret) {
        viewModelScope.launch {
            repository.saveSecret(label, algorithm, secret)
            _statusMessage.value = "Saved secret to Vault"
        }
    }

    fun saveKeyPairToVault() {
        val pair = _secretsState.value.currentKeyPair ?: return
        viewModelScope.launch {
            repository.saveKeyPair("${pair.algorithmLabel} Keypair", pair)
            _statusMessage.value = "Saved keypair to Vault"
        }
    }

    // --- Vault & External File Inspector ---

    fun setVaultFilter(filter: VaultFilter) {
        _vaultState.update { it.copy(filter = filter) }
    }

    fun updateInspectorPassword(password: String) {
        _vaultState.update { it.copy(inspectorPassword = password, inspectorError = null) }
    }

    fun inspectExternalBytes(fileName: String, bytes: ByteArray) {
        val password = _vaultState.value.inspectorPassword
        _vaultState.update {
            it.copy(
                isInspecting = true,
                inspectedFileName = fileName,
                inspectorError = null
            )
        }
        viewModelScope.launch {
            try {
                val info = withContext(Dispatchers.Default) {
                    KeystoreInspector.inspect(bytes, password)
                }
                _vaultState.update {
                    it.copy(
                        isInspecting = false,
                        inspectedInfo = info,
                        inspectorError = null
                    )
                }
            } catch (e: Exception) {
                _vaultState.update {
                    it.copy(
                        isInspecting = false,
                        inspectedInfo = null,
                        inspectorError = e.message ?: "Unable to read keystore or certificate."
                    )
                }
            }
        }
    }

    fun clearInspection() {
        _vaultState.update {
            it.copy(inspectedInfo = null, inspectorError = null, inspectedFileName = "")
        }
    }

    fun deleteVaultItem(item: VaultItemEntity) {
        viewModelScope.launch {
            repository.deleteItem(item)
            _statusMessage.value = "Removed from Vault"
        }
    }

    fun getShareUri(filePath: String): Uri? = repository.getShareUriForKeystore(filePath)
}
