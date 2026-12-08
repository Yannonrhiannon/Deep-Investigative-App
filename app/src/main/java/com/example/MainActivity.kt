package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.SecureStorageManager
import com.example.crypto.VaultSecurityState
import com.example.data.VeritasRepository
import com.example.ui.components.PanicWipeDialog
import com.example.ui.components.SecurityStatusBar
import com.example.ui.screens.CommunicationsScreen
import com.example.ui.screens.DecoyScreen
import com.example.ui.screens.InvestigationScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.PrePubScrubScreen
import com.example.ui.screens.SourcesScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.CryptCyan
import com.example.ui.theme.NoirBackground
import com.example.ui.theme.NoirSurface
import com.example.ui.theme.NoirTextMuted
import com.example.ui.theme.NoirTextPrimary
import com.example.ui.theme.VeritasTheme

enum class AppTab(val label: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
  VAULT(
    "Vault",
    Icons.Filled.FolderSpecial,
    Icons.Outlined.FolderSpecial
  ),
  COMMS(
    "E2EE Comms",
    Icons.AutoMirrored.Filled.Chat,
    Icons.AutoMirrored.Outlined.Chat
  ),
  SOURCES(
    "Sources",
    Icons.Filled.Groups,
    Icons.Outlined.Groups
  ),
  PROBES(
    "Probes & FOIA",
    Icons.AutoMirrored.Filled.Assignment,
    Icons.AutoMirrored.Outlined.Assignment
  ),
  SCRUB(
    "Fact Scrub",
    Icons.AutoMirrored.Filled.FactCheck,
    Icons.AutoMirrored.Outlined.FactCheck
  )
}

class MainActivity : FragmentActivity() {
  private lateinit var securityState: VaultSecurityState
  private lateinit var storageManager: SecureStorageManager
  private lateinit var repository: VeritasRepository

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    com.example.ai.configureAppCheck(this, intent)
    enableEdgeToEdge()

    storageManager = SecureStorageManager(applicationContext)
    securityState = VaultSecurityState(applicationContext)
    repository = VeritasRepository(applicationContext, securityState, storageManager)

    setContent {
      VeritasTheme {
        MainAppRoot(securityState, storageManager, repository)
      }
    }
  }

  override fun onPause() {
    super.onPause()
    // Auto-lock vault on backgrounding if setup to prevent forensic memory dumps
    if (securityState.isSetup.value && !securityState.isDecoyActive.value) {
      securityState.lockVault()
    }
  }
}

@Composable
fun MainAppRoot(
  securityState: VaultSecurityState,
  storageManager: SecureStorageManager,
  repository: VeritasRepository
) {
  val isUnlocked by securityState.isUnlocked.collectAsState()
  val isDecoyActive by securityState.isDecoyActive.collectAsState()
  var currentTab by remember { mutableStateOf(AppTab.VAULT) }
  var showPanicDialog by remember { mutableStateOf(false) }

  // Decoy Camouflage screen takes complete precedence when triggered under duress
  if (isDecoyActive) {
    DecoyScreen(
      onReturnToVeritas = {
        securityState.exitDecoyMode()
      }
    )
    return
  }

  // If vault is locked or uninitialized, show master passphrase authentication
  if (!isUnlocked) {
    LockScreen(
      securityState = securityState,
      repository = repository,
      onDecoyClick = { securityState.enterDecoyMode() }
    )
    return
  }

  BackHandler(enabled = currentTab != AppTab.VAULT) {
    currentTab = AppTab.VAULT
  }

  Scaffold(
    modifier = Modifier.fillMaxSize().background(NoirBackground),
    containerColor = NoirBackground,
    topBar = {
      Column(modifier = Modifier.statusBarsPadding()) {
        SecurityStatusBar(
          isUnlocked = true,
          onLockClick = { securityState.lockVault() },
          onDecoyClick = { securityState.enterDecoyMode() },
          onPanicClick = { showPanicDialog = true }
        )
      }
    },
    bottomBar = {
      NavigationBar(
        containerColor = NoirSurface,
        modifier = Modifier.testTag("main_navigation_bar")
      ) {
        AppTab.values().forEach { tab ->
          val isSelected = currentTab == tab
          NavigationBarItem(
            selected = isSelected,
            onClick = { currentTab = tab },
            icon = {
              Icon(
                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                modifier = Modifier.size(20.dp)
              )
            },
            label = {
              Text(
                text = tab.label,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
              )
            },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = CryptCyan,
              selectedTextColor = CryptCyan,
              unselectedIconColor = NoirTextMuted,
              unselectedTextColor = NoirTextMuted,
              indicatorColor = NoirSurface
            )
          )
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      when (currentTab) {
        AppTab.VAULT -> VaultScreen(repository, securityState)
        AppTab.COMMS -> CommunicationsScreen(repository, securityState)
        AppTab.SOURCES -> SourcesScreen(repository, securityState, storageManager)
        AppTab.PROBES -> InvestigationScreen(repository)
        AppTab.SCRUB -> PrePubScrubScreen(repository, securityState)
      }
    }
  }

  if (showPanicDialog) {
    PanicWipeDialog(
      onConfirmWipe = {
        securityState.executePanicWipe()
        showPanicDialog = false
      },
      onDismiss = { showPanicDialog = false }
    )
  }
}
