package com.example

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.KeyBuilderTab
import com.example.ui.KeyBuilderViewModel
import com.example.ui.screens.CryptoSecretsScreen
import com.example.ui.screens.KeystoreBuilderScreen
import com.example.ui.screens.VaultInspectorScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.KeyBuilderTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            KeyBuilderTheme {
                KeyBuilderApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: KeyBuilderTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val destinations = listOf(
    NavDestination(
        tab = KeyBuilderTab.KEYSTORE,
        labelRes = R.string.tab_keystore,
        selectedIcon = Icons.Filled.Key,
        unselectedIcon = Icons.Outlined.Key,
        testTag = "nav_tab_keystore"
    ),
    NavDestination(
        tab = KeyBuilderTab.SECRETS,
        labelRes = R.string.tab_secrets,
        selectedIcon = Icons.Filled.Security,
        unselectedIcon = Icons.Outlined.Security,
        testTag = "nav_tab_secrets"
    ),
    NavDestination(
        tab = KeyBuilderTab.VAULT,
        labelRes = R.string.tab_vault,
        selectedIcon = Icons.Filled.Lock,
        unselectedIcon = Icons.Outlined.Lock,
        testTag = "nav_tab_vault"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyBuilderApp(
    viewModel: KeyBuilderViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val keystoreState by viewModel.keystoreState.collectAsStateWithLifecycle()
    val secretsState by viewModel.secretsState.collectAsStateWithLifecycle()
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    if (selectedTab != KeyBuilderTab.KEYSTORE) {
        BackHandler {
            viewModel.selectTab(KeyBuilderTab.KEYSTORE)
        }
    }

    val copySensitive: (String, String) -> Unit = { label, text ->
        copyToClipboard(context, label, text)
        scope.launch {
            snackbarHostState.showSnackbar("Copied $label")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = ObsidianBg,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        destinations.forEach { dest ->
                            val selected = dest.tab == selectedTab
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyanContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        destinations.forEach { dest ->
                            val selected = dest.tab == selectedTab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyanContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 720.dp)
                    when (selectedTab) {
                        KeyBuilderTab.KEYSTORE -> {
                            val savedItem = vaultItems.firstOrNull { it.id == keystoreState.savedVaultId }
                            KeystoreBuilderScreen(
                                state = keystoreState,
                                savedVaultItem = savedItem,
                                onUpdateForm = viewModel::updateKeystoreForm,
                                onGenerateRandomPasswords = viewModel::generateRandomKeystorePasswords,
                                onGenerateKeystore = viewModel::generateKeystore,
                                onBuildGitHubSecrets = viewModel::buildGitHubSecretsText,
                                onBuildGradleSnippet = viewModel::buildGradleSigningSnippet,
                                onCopyText = copySensitive,
                                onGetShareUri = viewModel::getShareUri,
                                onShowMessage = viewModel::showStatus,
                                modifier = contentModifier
                            )
                        }

                        KeyBuilderTab.SECRETS -> {
                            CryptoSecretsScreen(
                                state = secretsState,
                                onSelectMode = viewModel::selectSecretsMode,
                                onUpdateApiConfig = viewModel::updateApiKeyConfig,
                                onRegenerateApi = viewModel::regenerateApiKey,
                                onUpdatePasswordConfig = viewModel::updatePasswordConfig,
                                onRegeneratePassword = viewModel::regeneratePassword,
                                onUpdateSymmetricConfig = viewModel::updateSymmetricConfig,
                                onRegenerateSymmetric = viewModel::regenerateSymmetric,
                                onSelectKeyPairAlgorithm = viewModel::selectKeyPairAlgorithm,
                                onRegenerateKeyPair = viewModel::generateKeyPair,
                                onGenerateUuidBatch = viewModel::generateUuidBatch,
                                onSaveSecretToVault = viewModel::saveSecretToVault,
                                onSaveKeyPairToVault = viewModel::saveKeyPairToVault,
                                onCopyText = copySensitive,
                                modifier = contentModifier
                            )
                        }

                        KeyBuilderTab.VAULT -> {
                            VaultInspectorScreen(
                                vaultState = vaultState,
                                items = vaultItems,
                                onFilterChange = viewModel::setVaultFilter,
                                onInspectorPasswordChange = viewModel::updateInspectorPassword,
                                onInspectBytes = viewModel::inspectExternalBytes,
                                onClearInspection = viewModel::clearInspection,
                                onDeleteItem = viewModel::deleteVaultItem,
                                onGetShareUri = viewModel::getShareUri,
                                onCopyText = copySensitive,
                                onShowMessage = viewModel::showStatus,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText(label, text)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
}
