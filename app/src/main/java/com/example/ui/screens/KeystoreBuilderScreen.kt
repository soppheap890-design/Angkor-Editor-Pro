package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.crypto.GeneratedKeystoreResult
import com.example.crypto.KeystoreAlgorithm
import com.example.data.VaultItemEntity
import com.example.ui.KeystoreFormState
import com.example.ui.components.CategoryBadge
import com.example.ui.components.MonoCodeBox
import com.example.ui.components.SectionTitle
import com.example.ui.components.SegmentedChipRow
import com.example.ui.components.VaultCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KeystoreBuilderScreen(
    state: KeystoreFormState,
    savedVaultItem: VaultItemEntity?,
    onUpdateForm: ((KeystoreFormState) -> KeystoreFormState) -> Unit,
    onGenerateRandomPasswords: () -> Unit,
    onGenerateKeystore: () -> Unit,
    onBuildGitHubSecrets: (GeneratedKeystoreResult) -> String,
    onBuildGradleSnippet: (GeneratedKeystoreResult) -> String,
    onCopyText: (label: String, text: String) -> Unit,
    onGetShareUri: (String) -> android.net.Uri?,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showStorePw by rememberSaveable { mutableStateOf(false) }
    var showKeyPw by rememberSaveable { mutableStateOf(false) }
    var expandSubjectDn by rememberSaveable { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-pkcs12")
    ) { uri ->
        val bytes = state.generatedResult?.keystoreBytes ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            }.onSuccess {
                onShowMessage("Exported .p12 keystore file")
            }.onFailure { err ->
                onShowMessage(err.message ?: "Failed to save keystore")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Hero Banner
        VaultCard(accentBorder = ElectricCyan.copy(alpha = 0.4f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_key_builder_logo_1797419379218),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Android Signing Keystore",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Pure on-device X.509 v3 + PKCS12 builder for Play Console & CI/CD.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Keystore Credentials & Algorithm
        VaultCard {
            SectionTitle(
                title = "Keystore Identity",
                subtitle = "Credentials and cryptographic algorithm"
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.label,
                onValueChange = { value -> onUpdateForm { it.copy(label = value) } },
                label = { Text("Vault Label (optional)") },
                placeholder = { Text("e.g. Production Play Upload") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("keystore_label_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.alias,
                onValueChange = { value -> onUpdateForm { it.copy(alias = value) } },
                label = { Text("Key Alias") },
                placeholder = { Text("upload") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("keystore_alias_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Passwords (min 6 chars)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onGenerateRandomPasswords,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("random_keystore_pw_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Strong Password")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = state.storePassword,
                onValueChange = { value -> onUpdateForm { it.copy(storePassword = value) } },
                label = { Text("Keystore Password") },
                singleLine = true,
                visualTransformation = if (showStorePw) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(
                        onClick = { showStorePw = !showStorePw },
                        modifier = Modifier.testTag("toggle_store_pw_visibility")
                    ) {
                        Icon(
                            imageVector = if (showStorePw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(R.string.cd_toggle_visibility)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("keystore_store_pw_input")
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Use same password for key alias",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = state.matchPasswords,
                    onCheckedChange = { checked ->
                        onUpdateForm { it.copy(matchPasswords = checked) }
                    },
                    modifier = Modifier.testTag("match_passwords_switch")
                )
            }

            AnimatedVisibility(visible = !state.matchPasswords) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.keyPassword,
                        onValueChange = { value -> onUpdateForm { it.copy(keyPassword = value) } },
                        label = { Text("Key Alias Password") },
                        singleLine = true,
                        visualTransformation = if (showKeyPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { showKeyPw = !showKeyPw },
                                modifier = Modifier.testTag("toggle_key_pw_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showKeyPw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(R.string.cd_toggle_visibility)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("keystore_key_pw_input")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Key Algorithm",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            SegmentedChipRow(
                items = KeystoreAlgorithm.entries,
                selectedItem = state.algorithm,
                labelFor = { it.label },
                onSelect = { alg -> onUpdateForm { it.copy(algorithm = alg) } },
                testTagPrefix = "alg_chip"
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Validity Period",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            SegmentedChipRow(
                items = listOf(10, 25, 30),
                selectedItem = state.validityYears,
                labelFor = { "$it Years" },
                onSelect = { years -> onUpdateForm { it.copy(validityYears = years) } },
                testTagPrefix = "validity_chip"
            )
        }

        // Expandable Certificate Subject DN
        VaultCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expandSubjectDn = !expandSubjectDn }
                    .testTag("toggle_subject_dn_section"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Certificate Subject (X.509 DN)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "CN=${state.commonName.ifBlank { "Android Release" }}, O=${state.organization.ifBlank { "Studio" }}, C=${state.countryCode.ifBlank { "US" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expandSubjectDn) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expandSubjectDn) "Collapse Subject DN" else "Expand Subject DN",
                    tint = ElectricCyan
                )
            }

            AnimatedVisibility(visible = expandSubjectDn) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.commonName,
                        onValueChange = { v -> onUpdateForm { it.copy(commonName = v) } },
                        label = { Text("Common Name (CN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("dn_cn_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.organization,
                            onValueChange = { v -> onUpdateForm { it.copy(organization = v) } },
                            label = { Text("Organization (O)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("dn_o_input")
                        )
                        OutlinedTextField(
                            value = state.orgUnit,
                            onValueChange = { v -> onUpdateForm { it.copy(orgUnit = v) } },
                            label = { Text("Org Unit (OU)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("dn_ou_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.locality,
                            onValueChange = { v -> onUpdateForm { it.copy(locality = v) } },
                            label = { Text("City / Locality (L)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("dn_l_input")
                        )
                        OutlinedTextField(
                            value = state.state,
                            onValueChange = { v -> onUpdateForm { it.copy(state = v) } },
                            label = { Text("State (ST)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("dn_st_input")
                        )
                    }
                    OutlinedTextField(
                        value = state.countryCode,
                        onValueChange = { v -> onUpdateForm { it.copy(countryCode = v.take(2)) } },
                        label = { Text("Country Code (2-letter, e.g. US)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("dn_c_input")
                    )
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            VaultCard(accentBorder = CrimsonError) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonError
                )
            }
        }

        // Primary Action Button
        Button(
            onClick = onGenerateKeystore,
            enabled = !state.isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("generate_keystore_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (state.isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Generating Keypair & Certificate…")
            } else {
                Icon(imageVector = Icons.Filled.Key, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate PKCS12 Keystore")
            }
        }

        // Result Card
        state.generatedResult?.let { result ->
            KeystoreResultCard(
                result = result,
                savedFilePath = savedVaultItem?.keystoreFilePath,
                onSaveP12 = {
                    val fileName = "${result.alias.ifBlank { "release" }}.p12"
                    exportLauncher.launch(fileName)
                },
                onShareP12 = { path ->
                    val uri = onGetShareUri(path)
                    if (uri == null) {
                        onShowMessage("Keystore file not available for sharing")
                    } else {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/x-pkcs12"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Keystore (.p12)"))
                    }
                },
                onCopyBase64 = {
                    onCopyText("Keystore Base64", result.keystoreBase64)
                },
                onCopyGitHubSecrets = {
                    onCopyText("GitHub Actions Secrets", onBuildGitHubSecrets(result))
                },
                onCopyGradleSnippet = {
                    onCopyText("Gradle signingConfig", onBuildGradleSnippet(result))
                },
                onCopyFingerprint = { label, fp ->
                    onCopyText(label, fp)
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun KeystoreResultCard(
    result: GeneratedKeystoreResult,
    savedFilePath: String?,
    onSaveP12: () -> Unit,
    onShareP12: (String) -> Unit,
    onCopyBase64: () -> Unit,
    onCopyGitHubSecrets: () -> Unit,
    onCopyGradleSnippet: () -> Unit,
    onCopyFingerprint: (String, String) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    VaultCard(accentBorder = EmeraldVerified.copy(alpha = 0.6f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = EmeraldVerified,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keystore Ready",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            CategoryBadge(
                text = result.algorithmLabel,
                color = EmeraldVerified,
                containerColor = EmeraldContainer
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Alias: ${result.alias} • Valid until ${dateFormat.format(Date(result.validUntilMillis))}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = result.subjectDn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))
        MonoCodeBox(
            label = "SHA-256 FINGERPRINT",
            value = result.sha256Fingerprint,
            onCopy = { onCopyFingerprint("SHA-256 Fingerprint", result.sha256Fingerprint) },
            copyTestTag = "copy_sha256_button",
            accentColor = ElectricCyan,
            maxLines = 3
        )
        Spacer(modifier = Modifier.height(8.dp))
        MonoCodeBox(
            label = "SHA-1 FINGERPRINT",
            value = result.sha1Fingerprint,
            onCopy = { onCopyFingerprint("SHA-1 Fingerprint", result.sha1Fingerprint) },
            copyTestTag = "copy_sha1_button",
            accentColor = AmberGold,
            maxLines = 2
        )
        Spacer(modifier = Modifier.height(8.dp))
        MonoCodeBox(
            label = "RELEASE_KEYSTORE_BASE64 (${result.keystoreBytes.size} bytes)",
            value = result.keystoreBase64,
            onCopy = onCopyBase64,
            copyTestTag = "copy_keystore_base64_button",
            accentColor = EmeraldVerified,
            maxLines = 3
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSaveP12,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("export_p12_button")
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save .p12")
            }
            if (!savedFilePath.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onShareP12(savedFilePath) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_p12_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share .p12")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCopyGitHubSecrets,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("copy_github_secrets_button")
            ) {
                Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("CI Secrets")
            }
            OutlinedButton(
                onClick = onCopyGradleSnippet,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("copy_gradle_snippet_button")
            ) {
                Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gradle DSL")
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        CategoryBadge(
            text = "Stored locally on-device • Private",
            color = AmberGold,
            containerColor = AmberGoldContainer
        )
    }
}
