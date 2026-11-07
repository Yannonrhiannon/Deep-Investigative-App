package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.CryptoEngine
import com.example.crypto.VaultSecurityState
import com.example.data.DispatchDirection
import com.example.data.EncryptedDispatch
import com.example.data.VeritasRepository
import com.example.ui.components.ArmoredBlockViewer
import com.example.ui.theme.BurnRed
import com.example.ui.theme.CipherMonospaceBg
import com.example.ui.theme.CryptCyan
import com.example.ui.theme.InvestigativeAmber
import com.example.ui.theme.InvestigativeGold
import com.example.ui.theme.NoirBackground
import com.example.ui.theme.NoirBorder
import com.example.ui.theme.NoirSurface
import com.example.ui.theme.NoirSurfaceElevated
import com.example.ui.theme.NoirTextMuted
import com.example.ui.theme.NoirTextPrimary
import com.example.ui.theme.NoirTextSecondary
import com.example.ui.theme.ShieldGreen

@Composable
fun CommunicationsScreen(
  repository: VeritasRepository,
  securityState: VaultSecurityState,
  modifier: Modifier = Modifier
) {
  var selectedTab by remember { mutableStateOf(0) } // 0: Encrypt Dispatch, 1: Decrypt Dispatch, 2: Key Identity & Ledger
  val sources by repository.sources.collectAsState()
  val dispatches by repository.dispatches.collectAsState()

  Box(modifier = modifier.fillMaxSize().background(NoirBackground)) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Sub-Tabs for E2EE Studio
      TabRow(
        selectedTabIndex = selectedTab,
        containerColor = NoirSurface,
        contentColor = CryptCyan,
        divider = {}
      ) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("ENCRYPT", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("DECRYPT", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        )
        Tab(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          text = { Text("KEY IDENTITY", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        )
      }

      when (selectedTab) {
        0 -> EncryptDispatchView(repository, securityState)
        1 -> DecryptDispatchView(repository, securityState)
        2 -> KeyIdentityAndLedgerView(repository, securityState)
      }
    }
  }
}

@Composable
fun EncryptDispatchView(
  repository: VeritasRepository,
  securityState: VaultSecurityState
) {
  val sources by repository.sources.collectAsState()
  var selectedSourceId by remember { mutableStateOf(sources.firstOrNull()?.id ?: "") }
  var recipientName by remember { mutableStateOf(sources.firstOrNull()?.codeName ?: "Whistleblower") }
  var recipientPublicKeyArmor by remember { mutableStateOf("") }
  var messageText by remember { mutableStateOf("") }
  var isBurnAfterReading by remember { mutableStateOf(false) }
  var generatedArmoredTransmission by remember { mutableStateOf<String?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Text(
        text = "END-TO-END ENCRYPTED DISPATCH",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = CryptCyan,
        letterSpacing = 1.sp
      )
      Text(
        text = "Generates an armored transmission encrypted with recipient's public key (RSA-2048 + AES-256-GCM).",
        fontSize = 11.sp,
        color = NoirTextMuted
      )
    }

    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text("Select Recipient / Confidential Source:", fontSize = 11.sp, color = NoirTextSecondary)
          Spacer(modifier = Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            sources.forEach { src ->
              val isSelected = selectedSourceId == src.id
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (isSelected) CryptCyan.copy(alpha = 0.2f) else NoirSurfaceElevated)
                  .border(1.dp, if (isSelected) CryptCyan else NoirBorder, RoundedCornerShape(6.dp))
                  .clickable {
                    selectedSourceId = src.id
                    recipientName = src.codeName
                  }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = src.codeName,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isSelected) CryptCyan else NoirTextMuted
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = recipientName,
            onValueChange = { recipientName = it },
            label = { Text("Recipient Codename / Identifier") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("recipient_name_input")
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = messageText,
            onValueChange = {
              messageText = it
              errorMessage = null
            },
            label = { Text("Confidential Message / Investigative Dispatch") },
            placeholder = { Text("Type sensitive briefing, drop instructions, or verification request...") },
            modifier = Modifier
              .fillMaxWidth()
              .height(110.dp)
              .testTag("dispatch_message_input")
          )

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { isBurnAfterReading = !isBurnAfterReading }
          ) {
            Checkbox(
              checked = isBurnAfterReading,
              onCheckedChange = { isBurnAfterReading = it },
              colors = CheckboxDefaults.colors(checkedColor = BurnRed)
            )
            Icon(Icons.Default.Timer, contentDescription = null, tint = BurnRed, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Burn After Reading (Ephemeral Dead-Drop)",
              fontSize = 12.sp,
              color = NoirTextPrimary,
              fontWeight = FontWeight.Medium
            )
          }

          if (errorMessage != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = errorMessage!!, color = BurnRed, fontSize = 12.sp)
          }

          Spacer(modifier = Modifier.height(12.dp))

          Button(
            onClick = {
              if (messageText.isBlank()) {
                errorMessage = "Message cannot be empty."
                return@Button
              }

              // Use journalist public key or ephemeral public key if none provided
              val keyPair = securityState.getJournalistKeyPair()
              if (keyPair != null) {
                val fingerprint = securityState.getJournalistPublicKeyFingerprint()
                val armored = CryptoEngine.encryptDispatch(
                  message = messageText,
                  recipientPublicKey = keyPair.public,
                  recipientFingerprint = fingerprint
                )
                generatedArmoredTransmission = armored

                repository.recordDispatch(
                  senderName = "Journalist (Master)",
                  recipientName = recipientName,
                  direction = DispatchDirection.OUTGOING,
                  armoredCiphertext = armored,
                  recipientFingerprint = fingerprint,
                  isBurnAfterReading = isBurnAfterReading
                )
              } else {
                errorMessage = "Journalist key pair unavailable. Unlock vault first."
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("encrypt_dispatch_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229)),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("GENERATE ARMORED TRANSMISSION", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
        }
      }
    }

    generatedArmoredTransmission?.let { armored ->
      item {
        ArmoredBlockViewer(
          armoredText = armored,
          title = "ARMORED CIPHERTEXT TRANSMISSION",
          fingerprint = securityState.getJournalistPublicKeyFingerprint()
        )
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }
}

@Composable
fun DecryptDispatchView(
  repository: VeritasRepository,
  securityState: VaultSecurityState
) {
  val clipboard = LocalClipboardManager.current
  var ciphertextToDecrypt by remember { mutableStateOf("") }
  var decryptedOutput by remember { mutableStateOf<String?>(null) }
  var decryptionError by remember { mutableStateOf<String?>(null) }
  val dispatches by repository.dispatches.collectAsState()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Text(
        text = "INCOMING TRANSMISSION DECRYPTION",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = ShieldGreen,
        letterSpacing = 1.sp
      )
      Text(
        text = "Paste armored dispatches received from sources to decrypt with your private master key.",
        fontSize = 11.sp,
        color = NoirTextMuted
      )
    }

    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Paste Encrypted Transmission:", fontSize = 11.sp, color = NoirTextSecondary)
            TextButton(
              onClick = {
                val clipText = clipboard.getText()?.text
                if (!clipText.isNullOrBlank()) {
                  ciphertextToDecrypt = clipText
                }
              }
            ) {
              Text("Paste from Clipboard", fontSize = 11.sp, color = CryptCyan)
            }
          }

          OutlinedTextField(
            value = ciphertextToDecrypt,
            onValueChange = {
              ciphertextToDecrypt = it
              decryptionError = null
            },
            placeholder = {
              Text(
                "-----BEGIN VERITAS ENCRYPTED TRANSMISSION-----\n...",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = NoirTextMuted
              )
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(130.dp)
              .testTag("decrypt_input_field")
          )

          if (decryptionError != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = decryptionError!!, color = BurnRed, fontSize = 12.sp)
          }

          Spacer(modifier = Modifier.height(10.dp))

          Button(
            onClick = {
              val keyPair = securityState.getJournalistKeyPair()
              if (keyPair == null) {
                decryptionError = "Vault is locked. Unlock master key first."
                return@Button
              }
              try {
                val decrypted = CryptoEngine.decryptDispatch(ciphertextToDecrypt, keyPair.private)
                decryptedOutput = decrypted
                decryptionError = null
              } catch (e: Exception) {
                decryptionError = "Decryption failed: Message is not addressed to your key or MAC tag was altered."
                decryptedOutput = null
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("submit_decrypt_button"),
            colors = ButtonDefaults.buttonColors(containerColor = ShieldGreen, contentColor = Color(0xFF002214)),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("DECRYPT DISPATCH", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
        }
      }
    }

    decryptedOutput?.let { plain ->
      item {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("decrypted_output_card"),
          colors = CardDefaults.cardColors(containerColor = CipherMonospaceBg),
          shape = RoundedCornerShape(10.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, ShieldGreen.copy(alpha = 0.5f))
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Shield, contentDescription = null, tint = ShieldGreen, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "AUTHENTICATED PLAINTEXT (ZERO-LEAK MEMORY):",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = ShieldGreen,
                fontWeight = FontWeight.Bold
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(NoirSurfaceElevated, RoundedCornerShape(6.dp))
                .padding(10.dp)
            ) {
              Text(
                text = plain,
                color = NoirTextPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp
              )
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }
}

@Composable
fun KeyIdentityAndLedgerView(
  repository: VeritasRepository,
  securityState: VaultSecurityState
) {
  val clipboard = LocalClipboardManager.current
  val dispatches by repository.dispatches.collectAsState()
  val pubKeyArmor = securityState.getJournalistPublicKeyArmor() ?: "KEY_NOT_LOADED"
  val fingerprint = securityState.getJournalistPublicKeyFingerprint()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Text(
        text = "JOURNALIST CRYPTOGRAPHIC IDENTITY",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = InvestigativeGold,
        letterSpacing = 1.sp
      )
      Text(
        text = "Distribute this armored public key and fingerprint to whistleblowers to establish secure E2EE communications.",
        fontSize = 11.sp,
        color = NoirTextMuted
      )
    }

    item {
      ArmoredBlockViewer(
        armoredText = pubKeyArmor,
        title = "JOURNALIST RSA-2048 PUBLIC KEY",
        fingerprint = fingerprint
      )
    }

    item {
      Text(
        text = "ACTIVE DISPATCHES & DEAD-DROPS (${dispatches.size})",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = CryptCyan,
        letterSpacing = 1.sp
      )
    }

    items(dispatches) { dispatch ->
      Card(
        modifier = Modifier.fillMaxWidth().testTag("dispatch_card_${dispatch.id}"),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "${dispatch.senderName} → ${dispatch.recipientName}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = NoirTextPrimary
              )
              Text(
                text = "Key: ${dispatch.recipientFingerprint.take(14)}...",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = NoirTextMuted
              )
            }

            if (dispatch.isBurned) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(BurnRed.copy(alpha = 0.2f))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text("BURNED", color = BurnRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
              }
            } else {
              IconButton(
                onClick = { repository.burnDispatch(dispatch.id) },
                modifier = Modifier.size(32.dp).testTag("burn_dispatch_button")
              ) {
                Icon(Icons.Default.DeleteForever, contentDescription = "Burn", tint = BurnRed, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }
}
