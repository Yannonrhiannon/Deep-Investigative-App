package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.SensitivityLevel
import com.example.ui.theme.BurnRed
import com.example.ui.theme.BurnRedContainer
import com.example.ui.theme.CipherMonospaceBg
import com.example.ui.theme.CryptCyan
import com.example.ui.theme.InvestigativeAmber
import com.example.ui.theme.InvestigativeGold
import com.example.ui.theme.NoirBorder
import com.example.ui.theme.NoirSurface
import com.example.ui.theme.NoirSurfaceElevated
import com.example.ui.theme.NoirTextMuted
import com.example.ui.theme.NoirTextPrimary
import com.example.ui.theme.NoirTextSecondary
import com.example.ui.theme.ShieldGreen

@Composable
fun SecurityStatusBar(
  isUnlocked: Boolean,
  onLockClick: () -> Unit,
  onDecoyClick: () -> Unit,
  onPanicClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp)
      .testTag("security_status_bar"),
    colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
    shape = RoundedCornerShape(12.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (isUnlocked) ShieldGreen else BurnRed)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = if (isUnlocked) "VAULT ACTIVE // AES-256-GCM" else "VAULT LOCKED",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isUnlocked) ShieldGreen else BurnRed,
            letterSpacing = 1.sp
          )
          Text(
            text = "E2EE Zero-Knowledge Perimeter",
            style = MaterialTheme.typography.bodySmall,
            color = NoirTextMuted,
            fontSize = 10.sp
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        // Camouflage Decoy Button
        IconButton(
          onClick = onDecoyClick,
          modifier = Modifier
            .size(38.dp)
            .testTag("decoy_mode_button")
        ) {
          Icon(
            imageVector = Icons.Default.VisibilityOff,
            contentDescription = "Decoy Camouflage Mode",
            tint = NoirTextSecondary,
            modifier = Modifier.size(18.dp)
          )
        }

        // Lock Vault Button
        IconButton(
          onClick = onLockClick,
          modifier = Modifier
            .size(38.dp)
            .testTag("lock_vault_button")
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Lock Vault",
            tint = CryptCyan,
            modifier = Modifier.size(18.dp)
          )
        }

        // Panic Wipe Button
        IconButton(
          onClick = onPanicClick,
          modifier = Modifier
            .size(38.dp)
            .testTag("panic_wipe_button")
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = "Emergency Panic Shred",
            tint = BurnRed,
            modifier = Modifier.size(20.dp)
          )
        }
      }
    }
  }
}

@Composable
fun SensitivityBadge(
  level: SensitivityLevel,
  modifier: Modifier = Modifier
) {
  val (color, bgColor) = when (level) {
    SensitivityLevel.CONFIDENTIAL -> Pair(CryptCyan, Color(0xFF003844))
    SensitivityLevel.SECRET -> Pair(InvestigativeGold, Color(0xFF4D3800))
    SensitivityLevel.TOP_SECRET -> Pair(BurnRed, BurnRedContainer)
  }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(6.dp))
      .background(bgColor)
      .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
      .padding(horizontal = 8.dp, vertical = 3.dp)
  ) {
    Text(
      text = level.label.uppercase(),
      color = color,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.5.sp
    )
  }
}

@Composable
fun ArmoredBlockViewer(
  armoredText: String,
  title: String = "CRYPTOGRAPHIC TRANSMISSION",
  fingerprint: String? = null,
  modifier: Modifier = Modifier
) {
  val clipboardManager = LocalClipboardManager.current
  var copied by remember { mutableStateOf(false) }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("armored_block_card"),
    colors = CardDefaults.cardColors(containerColor = CipherMonospaceBg),
    shape = RoundedCornerShape(10.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = CryptCyan,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = CryptCyan,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          )
        }

        IconButton(
          onClick = {
            clipboardManager.setText(AnnotatedString(armoredText))
            copied = true
          },
          modifier = Modifier.size(32.dp).testTag("copy_armored_button")
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy Armor",
            tint = if (copied) ShieldGreen else NoirTextSecondary,
            modifier = Modifier.size(16.dp)
          )
        }
      }

      if (fingerprint != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "FINGERPRINT: $fingerprint",
          fontFamily = FontFamily.Monospace,
          fontSize = 10.sp,
          color = InvestigativeAmber
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF030508), RoundedCornerShape(6.dp))
          .padding(8.dp)
      ) {
        Text(
          text = armoredText,
          fontFamily = FontFamily.Monospace,
          fontSize = 11.sp,
          color = NoirTextPrimary,
          lineHeight = 15.sp
        )
      }
    }
  }
}

@Composable
fun PanicWipeDialog(
  onConfirmWipe: () -> Unit,
  onDismiss: () -> Unit
) {
  var confirmationInput by remember { mutableStateOf("") }
  val targetWord = "SHRED"

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Warning,
          contentDescription = null,
          tint = BurnRed,
          modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "EMERGENCY PANIC PURGE",
          color = BurnRed,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp
        )
      }
    },
    text = {
      Column {
        Text(
          text = "This action immediately overwrites all encrypted evidence files with multi-pass cryptorandom noise, destroys journalist private keys, and wipes whistleblower contacts.",
          color = NoirTextSecondary,
          fontSize = 13.sp,
          lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "To confirm immediate unrecoverable destruction, type SHRED below:",
          color = NoirTextPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
          value = confirmationInput,
          onValueChange = { confirmationInput = it.uppercase() },
          placeholder = { Text("SHRED", color = NoirTextMuted) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("panic_confirm_input")
        )
      }
    },
    confirmButton = {
      FilledTonalButton(
        onClick = onConfirmWipe,
        enabled = confirmationInput == targetWord,
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = BurnRed,
          contentColor = Color.White
        ),
        modifier = Modifier.testTag("execute_shred_button")
      ) {
        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("EXECUTE SHRED")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = NoirTextSecondary)
      }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}
