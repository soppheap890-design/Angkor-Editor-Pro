package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VaultItemEntity
import com.example.ui.VaultFilter
import com.example.ui.VaultScreenState
import com.example.ui.components.CategoryBadge
import com.example.ui.components.MonoCodeBox
import com.example.ui.components.SectionTitle
import com.example.ui.components.SegmentedChipRow
import com.example.ui.components.VaultCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultInspectorScreen(
    vaultState: VaultScreenState,
    items: List<VaultItemEntity>,
    onFilterChange: (VaultFilter) -> Unit,
    onInspectorPasswordChange: (String) -> Unit,
    onInspectBytes: (fileName: String, bytes: ByteArray) -> Unit,
    onClearInspection: () -> Unit,
    onDeleteItem: (VaultItemEntity) -> Unit,
    onGetShareUri: (String) -> Uri?,
    onCopyText: (label: String, text: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showInspectorPw by rememberSaveable { mutableStateOf(false) }
    var pendingInspectBytes by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }
    var selectedItem by remember { mutableStateOf<VaultItemEntity?>(null) }
    var itemToExportBytes by remember { mutableStateOf<ByteArray?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val name = resolveFileName(context, uri)
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: ByteArray(0)
                name to bytes
            }.onSuccess { pair ->
                pendingInspectBytes = pair
                onInspectBytes(pair.first, pair.second)
            }.onFailure { err ->
                onShowMessage(err.message ?: "Could not open file")
            }
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-pkcs12")
    ) { uri ->
        val bytes = itemToExportBytes ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            }.onSuccess {
                onShowMessage("Exported .p12 file")
            }.onFailure { err ->
                onShowMessage(err.message ?: "Failed to export .p12")
            }
        }
        itemToExportBytes = null
    }

    val filteredItems = remember(items, vaultState.filter) {
        when (vaultState.filter) {
            VaultFilter.ALL -> items
            VaultFilter.KEYSTORE -> items.filter { it.category == "KEYSTORE" }
            VaultFilter.SECRET -> items.filter { it.category == "SECRET" }
            VaultFilter.KEYPAIR -> items.filter { it.category == "KEYPAIR" }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionTitle(
                title = "Vault & Keystore Inspector",
                subtitle = "Inspect external .p12 / .keystore / .pem files or manage saved keys"
            )
        }

        // External File Inspector Card
        item {
            VaultCard(accentBorder = ElectricCyan.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Inspect External Keystore / Cert",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (vaultState.inspectedInfo != null || vaultState.inspectedFileName.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                pendingInspectBytes = null
                                onClearInspection()
                            },
                            modifier = Modifier.testTag("clear_inspection_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear inspection"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = vaultState.inspectorPassword,
                    onValueChange = onInspectorPasswordChange,
                    label = { Text("Store Password (for .p12 / .bks)") },
                    singleLine = true,
                    visualTransformation = if (showInspectorPw) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(
                            onClick = { showInspectorPw = !showInspectorPw },
                            modifier = Modifier.testTag("toggle_inspector_pw_visibility")
                        ) {
                            Icon(
                                imageVector = if (showInspectorPw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_visibility)
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inspector_password_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                        enabled = !vaultState.isInspecting,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_keystore_file_button")
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open File")
                    }
                    if (pendingInspectBytes != null) {
                        OutlinedButton(
                            onClick = {
                                pendingInspectBytes?.let { onInspectBytes(it.first, it.second) }
                            },
                            enabled = !vaultState.isInspecting,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reinspect_file_button")
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }

                if (vaultState.isInspecting) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Inspecting ${vaultState.inspectedFileName}…")
                    }
                }

                vaultState.inspectorError?.let { err ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonError
                    )
                }

                vaultState.inspectedInfo?.let { info ->
                    val df = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
                    Spacer(modifier = Modifier.height(12.dp))
                    CategoryBadge(
                        text = "${info.format} • ${info.algorithm}",
                        color = EmeraldVerified,
                        containerColor = EmeraldContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "File: ${vaultState.inspectedFileName} • Alias: ${info.primaryAlias}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Subject: ${info.subjectDn}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Valid: ${df.format(Date(info.validFromMillis))} -> ${df.format(Date(info.validUntilMillis))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoCodeBox(
                        label = "SHA-256 FINGERPRINT",
                        value = info.sha256Fingerprint,
                        onCopy = { onCopyText("SHA-256", info.sha256Fingerprint) },
                        copyTestTag = "inspected_copy_sha256_button",
                        maxLines = 3
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    MonoCodeBox(
                        label = "SHA-1 FINGERPRINT",
                        value = info.sha1Fingerprint,
                        onCopy = { onCopyText("SHA-1", info.sha1Fingerprint) },
                        copyTestTag = "inspected_copy_sha1_button",
                        accentColor = AmberGold,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    MonoCodeBox(
                        label = "FILE BASE64",
                        value = info.base64Content,
                        onCopy = { onCopyText("Keystore Base64", info.base64Content) },
                        copyTestTag = "inspected_copy_base64_button",
                        accentColor = EmeraldVerified,
                        maxLines = 2
                    )
                }
            }
        }

        item {
            SegmentedChipRow(
                items = VaultFilter.entries,
                selectedItem = vaultState.filter,
                labelFor = { it.label },
                onSelect = onFilterChange,
                testTagPrefix = "vault_filter_chip"
            )
        }

        if (filteredItems.isEmpty()) {
            item {
                VaultCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Local Vault Empty",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Generate a PKCS12 keystore or save an API key/keypair to access it offline here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                VaultListItemCard(
                    item = item,
                    onClick = { selectedItem = item },
                    onCopyPrimary = { onCopyText(item.label, item.primaryValue) },
                    onDelete = { onDeleteItem(item) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    selectedItem?.let { item ->
        VaultItemDetailDialog(
            item = item,
            onDismiss = { selectedItem = null },
            onCopyText = onCopyText,
            onExportP12 = { filePath ->
                val f = File(filePath)
                if (f.exists()) {
                    itemToExportBytes = f.readBytes()
                    exportDocLauncher.launch("${item.alias.ifBlank { "release" }}.p12")
                } else {
                    onShowMessage("Keystore file missing on disk")
                }
            },
            onShareP12 = { filePath ->
                val uri = onGetShareUri(filePath)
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
            onDelete = {
                selectedItem = null
                onDeleteItem(item)
            }
        )
    }
}

@Composable
private fun VaultListItemCard(
    item: VaultItemEntity,
    onClick: () -> Unit,
    onCopyPrimary: () -> Unit,
    onDelete: () -> Unit
) {
    val (badgeColor, badgeContainer) = when (item.category) {
        "KEYSTORE" -> ElectricCyan to ElectricCyanContainer
        "KEYPAIR" -> EmeraldVerified to EmeraldContainer
        else -> AmberGold to AmberGoldContainer
    }
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    VaultCard(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("vault_item_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CategoryBadge(text = item.category, color = badgeColor, containerColor = badgeContainer)
            Text(
                text = dateFormat.format(Date(item.createdAtMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                append(item.algorithm)
                if (item.alias.isNotBlank()) append(" • alias: ${item.alias}")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (item.sha256.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "SHA-256: ${item.sha256}",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(
                onClick = onCopyPrimary,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vault_copy_${item.id}")
            ) {
                Text(if (item.category == "KEYSTORE") "Copy Base64" else "Copy")
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("vault_delete_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = CrimsonError
                )
            }
        }
    }
}

@Composable
private fun VaultItemDetailDialog(
    item: VaultItemEntity,
    onDismiss: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onExportP12: (String) -> Unit,
    onShareP12: (String) -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = item.label,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${item.category} • ${item.algorithm}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCyan
                )
                if (item.subjectDn.isNotBlank()) {
                    Text(
                        text = item.subjectDn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.sha256.isNotBlank()) {
                    MonoCodeBox(
                        label = "SHA-256",
                        value = item.sha256,
                        onCopy = { onCopyText("SHA-256", item.sha256) },
                        copyTestTag = "dialog_copy_sha256",
                        maxLines = 3
                    )
                }
                if (item.sha1.isNotBlank()) {
                    MonoCodeBox(
                        label = "SHA-1",
                        value = item.sha1,
                        onCopy = { onCopyText("SHA-1", item.sha1) },
                        copyTestTag = "dialog_copy_sha1",
                        accentColor = AmberGold,
                        maxLines = 2
                    )
                }
                if (item.primaryValue.isNotBlank()) {
                    val primaryLabel = when (item.category) {
                        "KEYSTORE" -> "KEYSTORE BASE64"
                        "KEYPAIR" -> "PUBLIC KEY (PEM)"
                        else -> "SECRET VALUE"
                    }
                    MonoCodeBox(
                        label = primaryLabel,
                        value = item.primaryValue,
                        onCopy = { onCopyText(primaryLabel, item.primaryValue) },
                        copyTestTag = "dialog_copy_primary",
                        maxLines = 5
                    )
                }
                if (item.secondaryValue.isNotBlank()) {
                    val secondaryLabel = when (item.category) {
                        "KEYSTORE" -> "CERTIFICATE (PEM)"
                        "KEYPAIR" -> "PRIVATE KEY (PKCS#8 PEM)"
                        else -> ".ENV ENTRY"
                    }
                    MonoCodeBox(
                        label = secondaryLabel,
                        value = item.secondaryValue,
                        onCopy = { onCopyText(secondaryLabel, item.secondaryValue) },
                        copyTestTag = "dialog_copy_secondary",
                        accentColor = EmeraldVerified,
                        maxLines = 5
                    )
                }
                if (item.keystoreFilePath.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onExportP12(item.keystoreFilePath) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dialog_export_p12")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save .p12")
                        }
                        OutlinedButton(
                            onClick = { onShareP12(item.keystoreFilePath) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dialog_share_p12")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Delete", color = CrimsonError)
            }
        }
    )
}

private fun resolveFileName(context: android.content.Context, uri: Uri): String {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) {
            return cursor.getString(idx) ?: "selected_file"
        }
    }
    return uri.lastPathSegment ?: "selected_file"
}
