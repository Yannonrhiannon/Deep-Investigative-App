package com.example.data.notes

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Firestore Data Transfer Object (DTO) model for remote storage of encrypted research notes.
 * Complies with Firestore zero-trust standards:
 * - @Keep for R8/ProGuard deserialization safety
 * - Synthetic no-argument constructor via default property values
 * - @DocumentId annotation for automatic Firestore ID mapping (excluded from write payloads)
 * - @ServerTimestamp for trusted server-authoritative timestamps
 * - Non-'is'-prefixed Boolean property `encrypted` matching firestore.rules
 */
@Keep
@IgnoreExtraProperties
data class FirestoreResearchNote(
  @DocumentId
  val id: String = "",
  val userId: String = "",
  val projectId: String = "",
  val title: String = "",
  val content: String = "",
  val tags: List<String> = emptyList(),
  val encrypted: Boolean = true,
  @ServerTimestamp
  val createdAt: Timestamp? = null,
  @ServerTimestamp
  val updatedAt: Timestamp? = null
)
