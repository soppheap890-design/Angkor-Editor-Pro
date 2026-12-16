package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.crypto.GeneratedSecret
import com.example.crypto.KeystoreAlgorithm
import com.example.crypto.OutputEncoding
import com.example.crypto.SymmetricType
import com.example.ui.CryptoSecretsState
import com.example.ui.SecretStudioMode
import com.example.ui.components.CategoryBadge
import com.example.ui.components.MonoCodeBox
import com.example.ui.components.SectionTitle
import com.example.ui.components.SegmentedChipRow
import com.example.ui.components.VaultCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import kotlin.math.roundToInt

@Composable
fun CryptoSecretsScreen(
    state: CryptoSecretsState,
    onSelectMode: (SecretStudioMode) -> Unit,
    onUpdateApiConfig: ((CryptoSecretsState) -> CryptoSecretsState) -> Unit,
    onRegenerateApi: () -> Unit,
    onUpdatePasswordConfig: (Int, Boolean) -> Unit,
    onRegeneratePassword: () -> Unit,
    onUpdateSymmetricConfig: (SymmetricType, OutputEncoding) -> Unit,
    onRegenerateSymmetric: () -> Unit,
    onSelectKeyPairAlgorithm: (KeystoreAlgorithm) -> Unit,
    onRegenerateKeyPair: () -> Unit,
    onGenerateUuidBatch: (Int) -> Unit,
    onSaveSecretToVault: (label: String, algorithm: String, secret: GeneratedSecret) -> Unit,
    onSaveKeyPairToVault: () -> Unit,
    onCopyText: (label: String, text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionTitle(
            title = "Crypto & API Key Studio",
            subtitle = "Cryptographically secure random keys, tokens, and SSH/PEM keypairs"
        )

        SegmentedChipRow(
            items = SecretStudioMode.entries,
            selectedItem = state.mode,
            labelFor = { it.label },
            onSelect = onSelectMode,
            testTagPrefix = "secret_mode_chip"
        )

        when (state.mode) {
            SecretStudioMode.API_KEY -> {
                ApiKeyAndPasswordSection(
                    state = state,
                    onUpdateApiConfig = onUpdateApiConfig,
                    onRegenerateApi = onRegenerateApi,
                    onUpdatePasswordConfig = onUpdatePasswordConfig,
                    onRegeneratePassword = onRegeneratePassword,
                    onSaveSecretToVault = onSaveSecretToVault,
                    onCopyText = onCopyText
                )
            }

            SecretStudioMode.SYMMETRIC -> {
                SymmetricKeySection(
                    state = state,
                    onUpdateSymmetricConfig = onUpdateSymmetricConfig,
                    onRegenerateSymmetric = onRegenerateSymmetric,
                    onSaveSecretToVault = onSaveSecretToVault,
                    onCopyText = onCopyText
                )
            }

            SecretStudioMode.KEYPAIR -> {
                AsymmetricKeyPairSection(
                    state = state,
                    onSelectKeyPairAlgorithm = onSelectKeyPairAlgorithm,
                    onRegenerateKeyPair = onRegenerateKeyPair,
                    onSaveKeyPairToVault = onSaveKeyPairToVault,
                    onCopyText = onCopyText
                )
            }

            SecretStudioMode.UUIDS -> {
                UuidBatchSection(
                    state = state,
                    onGenerateUuidBatch = onGenerateUuidBatch,
                    onCopyText = onCopyText
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ApiKeyAndPasswordSection(
    state: CryptoSecretsState,
    onUpdateApiConfig: ((CryptoSecretsState) -> CryptoSecretsState) -> Unit,
    onRegenerateApi: () -> Unit,
    onUpdatePasswordConfig: (Int, Boolean) -> Unit,
    onRegeneratePassword: () -> Unit,
    onSaveSecretToVault: (String, String, GeneratedSecret) -> Unit,
    onCopyText: (String, String) -> Unit
) {
    VaultCard(accentBorder = ElectricCyan.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "API Key Generator",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            EntropyBadge(bits = state.currentApiSecret.entropyBits)
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = state.apiPrefix,
            onValueChange = { p -> onUpdateApiConfig { it.copy(apiPrefix = p) } },
            label = { Text("Prefix (e.g. kb_live_, sk_test_)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("api_prefix_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Token Length: ${state.apiLength} chars",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = state.apiLength.toFloat(),
            onValueChange = { v -> onUpdateApiConfig { it.copy(apiLength = v.roundToInt()) } },
            valueRange = 12f..64f,
            modifier = Modifier.testTag("api_length_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.includeUpper,
                onClick = { onUpdateApiConfig { it.copy(includeUpper = !it.includeUpper) } },
                label = { Text("A-Z") },
                modifier = Modifier.heightIn(min = 48.dp).testTag("api_chip_upper")
            )
            FilterChip(
                selected = state.includeLower,
                onClick = { onUpdateApiConfig { it.copy(includeLower = !it.includeLower) } },
                label = { Text("a-z") },
                modifier = Modifier.heightIn(min = 48.dp).testTag("api_chip_lower")
            )
            FilterChip(
                selected = state.includeDigits,
                onClick = { onUpdateApiConfig { it.copy(includeDigits = !it.includeDigits) } },
                label = { Text("0-9") },
                modifier = Modifier.heightIn(min = 48.dp).testTag("api_chip_digits")
            )
            FilterChip(
                selected = state.includeSymbols,
                onClick = { onUpdateApiConfig { it.copy(includeSymbols = !it.includeSymbols) } },
                label = { Text("_-.") },
                modifier = Modifier.heightIn(min = 48.dp).testTag("api_chip_symbols")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        MonoCodeBox(
            label = "GENERATED API KEY",
            value = state.currentApiSecret.value,
            onCopy = { onCopyText("API Key", state.currentApiSecret.value) },
            copyTestTag = "copy_api_key_button",
            maxLines = 3
        )
        Spacer(modifier = Modifier.height(8.dp))
        MonoCodeBox(
            label = ".ENV ENTRY",
            value = state.currentApiSecret.envSnippet,
            onCopy = { onCopyText(".env entry", state.currentApiSecret.envSnippet) },
            copyTestTag = "copy_api_env_button",
            accentColor = AmberGold,
            maxLines = 2
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRegenerateApi,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("regenerate_api_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Regenerate")
            }
            OutlinedButton(
                onClick = {
                    onSaveSecretToVault(
                        state.apiPrefix.ifBlank { "API Key" },
                        "CSPRNG Token",
                        state.currentApiSecret
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("save_api_vault_button")
            ) {
                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Vault")
            }
        }
    }

    // Password Generator
    VaultCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "High-Entropy Password",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            EntropyBadge(bits = state.currentPasswordSecret.entropyBits)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Length: ${state.passwordLength} chars",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = state.passwordLength.toFloat(),
            onValueChange = { onUpdatePasswordConfig(it.roundToInt(), state.passwordIncludeSymbols) },
            valueRange = 8f..48f,
            modifier = Modifier.testTag("password_length_slider")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Include special symbols (!@#\$%^&*)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Switch(
                checked = state.passwordIncludeSymbols,
                onCheckedChange = { onUpdatePasswordConfig(state.passwordLength, it) },
                modifier = Modifier.testTag("password_symbols_switch")
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        MonoCodeBox(
            label = "PASSWORD",
            value = state.currentPasswordSecret.value,
            onCopy = { onCopyText("Password", state.currentPasswordSecret.value) },
            copyTestTag = "copy_password_button",
            accentColor = EmeraldVerified,
            maxLines = 2
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRegeneratePassword,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("regenerate_password_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Password")
            }
            OutlinedButton(
                onClick = {
                    onSaveSecretToVault(
                        "Password (${state.passwordLength}c)",
                        "CSPRNG Password",
                        state.currentPasswordSecret
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("save_password_vault_button")
            ) {
                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Vault")
            }
        }
    }
}

@Composable
private fun SymmetricKeySection(
    state: CryptoSecretsState,
    onUpdateSymmetricConfig: (SymmetricType, OutputEncoding) -> Unit,
    onRegenerateSymmetric: () -> Unit,
    onSaveSecretToVault: (String, String, GeneratedSecret) -> Unit,
    onCopyText: (String, String) -> Unit
) {
    VaultCard(accentBorder = AmberGold.copy(alpha = 0.4f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Symmetric Encryption & Signing",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            EntropyBadge(bits = state.currentSymmetricSecret.entropyBits)
        }
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Key Specification",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        SegmentedChipRow(
            items = SymmetricType.entries,
            selectedItem = state.symmetricType,
            labelFor = { it.label },
            onSelect = { onUpdateSymmetricConfig(it, state.outputEncoding) },
            testTagPrefix = "sym_type_chip"
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Output Encoding",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        SegmentedChipRow(
            items = OutputEncoding.entries,
            selectedItem = state.outputEncoding,
            labelFor = { it.label },
            onSelect = { onUpdateSymmetricConfig(state.symmetricType, it) },
            testTagPrefix = "sym_enc_chip"
        )

        Spacer(modifier = Modifier.height(12.dp))
        MonoCodeBox(
            label = "${state.symmetricType.label} (${state.outputEncoding.label})",
            value = state.currentSymmetricSecret.value,
            onCopy = { onCopyText(state.symmetricType.label, state.currentSymmetricSecret.value) },
            copyTestTag = "copy_symmetric_button",
            accentColor = AmberGold,
            maxLines = 4
        )
        Spacer(modifier = Modifier.height(8.dp))
        MonoCodeBox(
            label = ".ENV SNIPPET",
            value = state.currentSymmetricSecret.envSnippet,
            onCopy = { onCopyText(".env snippet", state.currentSymmetricSecret.envSnippet) },
            copyTestTag = "copy_symmetric_env_button",
            maxLines = 3
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRegenerateSymmetric,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("regenerate_symmetric_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Regenerate")
            }
            OutlinedButton(
                onClick = {
                    onSaveSecretToVault(
                        state.currentSymmetricSecret.title,
                        state.symmetricType.label,
                        state.currentSymmetricSecret
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("save_symmetric_vault_button")
            ) {
                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Vault")
            }
        }
    }
}

@Composable
private fun AsymmetricKeyPairSection(
    state: CryptoSecretsState,
    onSelectKeyPairAlgorithm: (KeystoreAlgorithm) -> Unit,
    onRegenerateKeyPair: () -> Unit,
    onSaveKeyPairToVault: () -> Unit,
    onCopyText: (String, String) -> Unit
) {
    VaultCard(accentBorder = ElectricCyan.copy(alpha = 0.4f)) {
        Text(
            text = "Asymmetric Keypair (SSH & PEM)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        SegmentedChipRow(
            items = KeystoreAlgorithm.entries,
            selectedItem = state.keyPairAlgorithm,
            labelFor = { it.label },
            onSelect = onSelectKeyPairAlgorithm,
            testTagPrefix = "keypair_alg_chip"
        )

        Spacer(modifier = Modifier.height(12.dp))
        if (state.isGeneratingKeyPair) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Generating ${state.keyPairAlgorithm.label} keypair…",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            state.currentKeyPair?.let { pair ->
                MonoCodeBox(
                    label = "SHA-256 FINGERPRINT",
                    value = pair.sha256Fingerprint,
                    onCopy = { onCopyText("Keypair Fingerprint", pair.sha256Fingerprint) },
                    copyTestTag = "copy_kp_fp_button",
                    accentColor = EmeraldVerified,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(8.dp))
                MonoCodeBox(
                    label = "OPENSSH PUBLIC KEY",
                    value = pair.openSshPublic,
                    onCopy = { onCopyText("OpenSSH Public Key", pair.openSshPublic) },
                    copyTestTag = "copy_kp_ssh_button",
                    accentColor = ElectricCyan,
                    maxLines = 4
                )
                Spacer(modifier = Modifier.height(8.dp))
                MonoCodeBox(
                    label = "PEM PUBLIC KEY (X.509 SPKI)",
                    value = pair.publicPem,
                    onCopy = { onCopyText("PEM Public Key", pair.publicPem) },
                    copyTestTag = "copy_kp_pub_pem_button",
                    maxLines = 5
                )
                Spacer(modifier = Modifier.height(8.dp))
                MonoCodeBox(
                    label = "PEM PRIVATE KEY (PKCS#8)",
                    value = pair.privatePem,
                    onCopy = { onCopyText("PEM Private Key", pair.privatePem) },
                    copyTestTag = "copy_kp_priv_pem_button",
                    accentColor = AmberGold,
                    maxLines = 5
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRegenerateKeyPair,
                enabled = !state.isGeneratingKeyPair,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("regenerate_keypair_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Keypair")
            }
            OutlinedButton(
                onClick = onSaveKeyPairToVault,
                enabled = state.currentKeyPair != null && !state.isGeneratingKeyPair,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("save_keypair_vault_button")
            ) {
                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Vault")
            }
        }
    }
}

@Composable
private fun UuidBatchSection(
    state: CryptoSecretsState,
    onGenerateUuidBatch: (Int) -> Unit,
    onCopyText: (String, String) -> Unit
) {
    VaultCard {
        Text(
            text = "UUID v4 Batch Generator",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Count: ${state.uuidCount} UUIDs",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = state.uuidCount.toFloat(),
            onValueChange = { onGenerateUuidBatch(it.roundToInt()) },
            valueRange = 1f..20f,
            modifier = Modifier.testTag("uuid_count_slider")
        )

        val joined = state.uuids.joinToString("\n")
        MonoCodeBox(
            label = "UUID V4 LIST",
            value = joined,
            onCopy = { onCopyText("UUID batch", joined) },
            copyTestTag = "copy_uuid_batch_button",
            maxLines = 12
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onGenerateUuidBatch(state.uuidCount) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("regenerate_uuid_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Generate Batch")
            }
            OutlinedButton(
                onClick = { onCopyText("All UUIDs", joined) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("copy_all_uuid_button")
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy All")
            }
        }
    }
}

@Composable
private fun EntropyBadge(bits: Int) {
    val (color, container) = when {
        bits >= 160 -> EmeraldVerified to EmeraldContainer
        bits >= 100 -> ElectricCyan to ElectricCyanContainer
        else -> AmberGold to AmberGoldContainer
    }
    Column(horizontalAlignment = Alignment.End) {
        CategoryBadge(text = "$bits-bit entropy", color = color, containerColor = container)
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (bits / 256f).coerceIn(0.15f, 1f) },
            color = color,
            modifier = Modifier.width(96.dp)
        )
    }
}
