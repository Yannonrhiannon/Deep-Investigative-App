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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.VaultSecurityState
import com.example.data.VeritasRepository
import com.example.ui.theme.BurnRed
import com.example.ui.theme.CryptCyan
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
fun LockScreen(
  securityState: VaultSecurityState,
  repository: VeritasRepository,
  onDecoyClick: () -> Unit
) {
  val isSetup = securityState.isSetup.value
  var passphrase by remember { mutableStateOf("") }
  var confirmPassphrase by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(NoirBackground)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(24.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      // Security Emblem
      Box(
        modifier = Modifier
          .size(80.dp)
          .clip(CircleShape)
          .background(NoirSurfaceElevated)
          .border(2.dp, CryptCyan.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = if (isSetup) Icons.Default.Lock else Icons.Default.Key,
          contentDescription = "Security Lock",
          tint = CryptCyan,
          modifier = Modifier.size(38.dp)
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "VERITAS",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
        color = NoirTextPrimary,
        letterSpacing = 4.sp
      )

      Text(
        text = "SECURE INVESTIGATIVE VAULT",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = InvestigativeGold,
        letterSpacing = 2.sp
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = if (isSetup)
          "Enter your master cryptographic passphrase to derive the AES-256-GCM vault key."
        else
          "Initialize your zero-knowledge master passphrase to protect confidential leaks & sources.",
        style = MaterialTheme.typography.bodySmall,
        color = NoirTextSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp),
        lineHeight = 18.sp
      )

      Spacer(modifier = Modifier.height(28.dp))

      // Passphrase Input
      OutlinedTextField(
        value = passphrase,
        onValueChange = {
          passphrase = it
          errorMessage = null
        },
        label = { Text(if (isSetup) "Master Passphrase / PIN" else "Create Master Passphrase") },
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
          IconButton(onClick = { passwordVisible = !passwordVisible }) {
            Icon(
              imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
              contentDescription = "Toggle Passphrase Visibility",
              tint = NoirTextMuted
            )
          }
        },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("passphrase_input")
      )

      if (!isSetup) {
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
          value = confirmPassphrase,
          onValueChange = {
            confirmPassphrase = it
            errorMessage = null
          },
          label = { Text("Confirm Master Passphrase") },
          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("confirm_passphrase_input")
        )
      }

      if (errorMessage != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = errorMessage!!,
          color = BurnRed,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Unlock / Setup Action Button
      Button(
        onClick = {
          if (!isSetup) {
            if (passphrase.length < 4) {
              errorMessage = "Passphrase must be at least 4 characters."
            } else if (passphrase != confirmPassphrase) {
              errorMessage = "Passphrases do not match."
            } else {
              val success = securityState.setupVault(passphrase)
              if (success) {
                securityState.getActiveMasterKey()?.let {
                  repository.seedInitialDataIfEmpty(it)
                }
              } else {
                errorMessage = "Failed to initialize cryptographic perimeter."
              }
            }
          } else {
            val unlocked = securityState.unlock(passphrase)
            if (unlocked) {
              securityState.getActiveMasterKey()?.let {
                repository.seedInitialDataIfEmpty(it)
              }
            } else {
              errorMessage = "Incorrect master passphrase. Access denied."
            }
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("unlock_submit_button"),
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229)),
        shape = RoundedCornerShape(12.dp)
      ) {
        Icon(
          imageVector = if (isSetup) Icons.Default.Security else Icons.Default.LockOpen,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isSetup) "INITIALIZE ENCRYPTED VAULT" else "UNLOCK INVESTIGATIVE VAULT",
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.sp
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Camouflage Decoy Launcher
      OutlinedButton(
        onClick = onDecoyClick,
        modifier = Modifier
          .fillMaxWidth()
          .height(46.dp)
          .testTag("launch_decoy_button"),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Icon(
          imageVector = Icons.Default.VisibilityOff,
          contentDescription = null,
          tint = NoirTextSecondary,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Open Decoy Cover Screen (Camouflage)",
          color = NoirTextSecondary,
          fontSize = 13.sp
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Cryptographic Assurance Footer
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(
            text = "ZERO-KNOWLEDGE CRYPTOGRAPHY",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = ShieldGreen
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "• Keys are derived in-memory via PBKDF2 (65,536 rounds) & wiped on lock\n• Storage encrypted with AES-256-GCM + 128-bit authentication tag\n• No plaintext ever touches Android flash storage or external cloud",
            fontSize = 11.sp,
            color = NoirTextMuted,
            lineHeight = 16.sp
          )
        }
      }
    }
  }
}
