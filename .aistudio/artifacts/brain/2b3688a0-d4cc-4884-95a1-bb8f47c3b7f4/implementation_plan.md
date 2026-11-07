# Veritas Secure Journalism: Biometric Authentication & Investigative Tooling

A zero-knowledge defense suite for investigative reporters that pairs Android hardware-backed Biometric authentication with master passphrase protection, Gemini 3.8 Flash statutory FOIA appeal generation (5 U.S.C. § 552(a)(8)(A)), and forensic interview debriefing with automated cross-examination checklists.

### User Review & Critical Decisions

> [!IMPORTANT]
> The following decisions were confirmed during the alignment interview and govern this implementation cycle:
> - **Top Priority Implementation**: Hardware Biometric Authentication (BiometricPrompt / Android KeyStore) integrated seamlessly alongside the Zero-Knowledge Master Passphrase.
> - **FOIA Appellate Posture**: Formal administrative appeal letters rigorously invoking the Foreseeable Harm Standard under the FOIA Improvement Act of 2016 (5 U.S.C. § 552(a)(8)(A)), segregability demands (5 U.S.C. § 552(b)), and Supreme Court/Circuit precedent (*Argus Leader*, *Mead Data Central*, *Vaughn* index).
> - **Interview Forensics Export**: High-impact Forensic Dossier format compiling key admissions, identified contradictions, and ready-to-use cross-examination checklists.

---

### 1. Overview & Core Concept

- **What It Does**: Upgrades Veritas into a rapid-response, field-ready investigative terminal. Reporters can unlock the encrypted vault instantly via biometric authentication (fingerprint/face) backed by the Android KeyStore while retaining the plausible deniability duress decoy PIN. Furthermore, it equips journalists to dismantle agency stonewalling through automated statutory FOIA appeals and extract truth from whistleblowers with structured interview cross-examination intelligence.
- **Target Audience / Persona**: Investigative reporters, human rights researchers, and national security journalists operating in hostile environments or covering sensitive corruption probes.
- **Key Value**: Lowers authentication friction in the field without degrading the zero-knowledge threat model; turns FOIA rejections into immediate statutory appeals within minutes; and transforms raw interview audio/notes into actionable forensic dossiers.

---

### 2. User Experience & Visual Design

#### Key User Flows
1. **Biometric Vault Unlock**:
   - On the Lock Screen, when biometric credentials are enrolled, a glowing Biometric Touch Target appears beside the Passphrase field.
   - Tapping it triggers Android's system `BiometricPrompt`.
   - Successful hardware authentication unwraps the master key in memory and transitions immediately into the secure workspace.
   - A dedicated **Biometric Lockout / Duress Switch** allows reporters to instantly disable biometric unlock during border crossings or search scenarios, forcing cold passphrase entry.
2. **Statutory FOIA Appeal Generator (FOIA & Appeals Tab)**:
   - Each public records card featuring heavy redactions or denials displays an **"APPEAL WITH GEMINI"** action button.
   - Tapping it opens an interactive legal workbench pre-populated with tracking IDs, target agency names, and cited exemptions (e.g., b(4), b(5), b(7)(C)).
   - Gemini 3.8 Flash evaluates the withholding against the 2016 FOIA Improvement Act's foreseeable harm standard and precedent (*Argus Leader*).
   - Generates an exportable, formal administrative appeal letter with demand for a Vaughn Index and segregable disclosures.
3. **Forensic Interview Debrief & Interrogation Workbench (Sources Tab)**:
   - Within the Whistleblower Ledger, tapping **"INTERVIEW DEBRIEF"** opens the Forensic Workbench.
   - Journalists input raw audio transcriptions or debrief statements.
   - Optionally encrypts the raw transcript directly into the AES-256-GCM `/vault/evidence` folder.
   - Generates a structured **Forensic Dossier** categorizing explicit admissions, chronological contradictions, evasive cues, and razor-sharp cross-examination questions for follow-up confrontations.

#### Visual Identity & Theme
- **Aesthetic Direction**: High-contrast cryptographic noir with sleek utility aesthetics.
- **Color Palette**:
  - `NoirBackground` (`#07090E`): Deep obsidian terminal ground.
  - `NoirSurface` (`#101520`): Structured container card backing.
  - `CryptCyan` (`#00F2FF`): Primary cryptographic accent and interactive focus indicator.
  - `InvestigativeGold` (`#FFB703`): Status indicators, whistleblower clearance levels, and legal actions.
  - `BurnRed` (`#FF3B30`): Emergency burn protocols and redaction warnings.
  - `ShieldGreen` (`#00E676`): Documented evidence, verified sources, and vault security confirmations.
- **Typography**: Jetpack Compose standard scalable type hierarchy using monospace typography (`FontFamily.Monospace`) for cryptographic hashes, PGP fingerprints, FOIA docket IDs, and statutory citations.

---

### 3. Key Product Decisions & Trade-Offs

- **Biometric Key Derivation & Storage Architecture**:
  - *Chosen Approach*: Hardware-backed Android KeyStore key (`MasterKeyProvider`) encrypting the master PBKDF2 vault token, gated behind `BiometricPrompt.CryptoObject` or `BiometricManager.Authenticators.BIOMETRIC_STRONG`.
  - *Why*: Ensures biometric authentication never weakens the zero-knowledge posture; if biometrics fail or device is rebooted, the user can always fall back to the raw master passphrase.
  - *Alternatives Considered*: Storing the plaintext master key in `EncryptedSharedPreferences` (rejected as insecure against privileged root access).
- **Statutory FOIA Prompt Design**:
  - *Chosen Approach*: Strict structured JSON output specifying statutory citations (5 U.S.C. § 552(a)(6)(A)(ii), § 552(a)(8)(A)), case law citations, segregability demands, and the full administrative appeal text.
  - *Why*: Eliminates hallucinated case names and ensures the generated letter is legally binding and ready to file with the agency's appellate office.
- **Dual-Layer Interview Audio Security**:
  - *Chosen Approach*: Interview text/audio payloads are encrypted with authenticated AES-256-GCM before Room persistence or cloud sync; Gemini inference runs over ephemeral memory streams without leaving plaintext temp files on Android storage.

---

### 4. Technical Architecture & Data Strategy

```
┌────────────────────────────────────────────────────────────────────────┐
│                        VERITAS ANDROID APPLET                          │
├────────────────────────────────────────────────────────────────────────┤
│                                                                        │
│   ┌─────────────────────┐          ┌───────────────────────────────┐   │
│   │   BiometricPrompt   │◄─────────┤     VaultSecurityState        │   │
│   │   (KeyStore Strong) │          │  (Passphrase + Hardware Bio)  │   │
│   └──────────┬──────────┘          └───────────────┬───────────────┘   │
│              │ (AES-GCM Unwrap)                    │                   │
│              ▼                                     ▼                   │
│   ┌────────────────────────────────────────────────────────────────┐   │
│   │                 Master SecretKey (AES-256)                     │   │
│   └──────────┬─────────────────────────────┬───────────────────────┘   │
│              │                             │                           │
│              ▼                             ▼                           │
│   ┌───────────────────────┐   ┌────────────────────────────┐           │
│   │  Room DB (Encrypted)  │   │     SecureStorageManager   │           │
│   │  - Notes & Probes     │   │   - Zero-Trace Media Vault │           │
│   │  - Timeline Events    │   │   - AES-256-GCM Encrypted  │           │
│   │  - Sources & Ledgers  │   │     Interview Audio Memos  │           │
│   └──────────┬────────────┘   └────────────┬───────────────┘           │
│              │ (Ciphertext Blobs)          │                           │
│              ▼                             ▼                           │
│   ┌────────────────────────────────────────────────────────┐           │
│   │     Firestore (Zero-Knowledge AES-GCM Encrypted)       │           │
│   └────────────────────────────────────────────────────────┘           │
│                                                                        │
│   ┌────────────────────────────────────────────────────────┐           │
│   │                Gemini 3.8 Flash (Firebase AI)          │           │
│   │  - FactCheckService: Source & Claim Verification       │           │
│   │  - FoiaAppealService: 5 U.S.C. § 552 Foreseeable Harm  │           │
│   │  - InterviewAudioService: Forensic Cross-Exam Dossier  │           │
│   └────────────────────────────────────────────────────────┘           │
│                                                                        │
└────────────────────────────────────────────────────────────────────────┘
```

#### Core Components & Lifecycle
1. **`BiometricAuthManager`**:
   - Evaluates hardware biometric capability (`BiometricManager.BIOMETRIC_SUCCESS`).
   - Launches `BiometricPrompt` on the hosting `FragmentActivity` / `ComponentActivity`.
   - Unwraps the vault credential to populate `VaultSecurityState.unlockWithKey()`.
2. **`LockScreen.kt` Integration**:
   - Presents the Biometric prompt icon if device hardware supports it and user has enabled biometrics.
   - Maintains the fallback to Master Passphrase and the Decoy Duress PIN.
3. **`InvestigationScreen.kt` (FOIA & Appeals Tab)**:
   - Integrates the `FoiaAppealDialog` invoking `FoiaAppealService.analyzeRedactionsAndGenerateAppeal()`.
   - Renders interactive appeal preview with case law citations, segregability clauses, and one-tap intent sharing.
4. **`SourcesScreen.kt` (Interview Debrief Workbench)**:
   - Implements the `InterviewDebriefDialog` connected to `InterviewAudioService`.
   - Performs automated admission extraction, contradiction mapping, cross-examination question generation, and optional encrypted vault storage.
