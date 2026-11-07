package com.example.data.notes

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Firestore Data Transfer Object (DTO) model for remote storage of research notes.
 * Complies with Firestore zero-trust standards:
 * - Synthetic no-argument constructor via default property values
 * - @DocumentId annotation for automatic Firestore ID mapping
 * - @ServerTimestamp for trusted server-authoritative timestamps
 * - Scoped to authenticated user ID
 */
@IgnoreExtraProperties
data class FirestoreResearchNote(
  @DocumentId
  val id: String = "",
  val userId: String = "",
  val projectId: String = "",
  val title: String = "",
  val content: String = "",
  val tags: List<String> = emptyList(),
  val isEncrypted: Boolean = false,
  @ServerTimestamp
  val createdAt: Timestamp? = null,
  @ServerTimestamp
  val updatedAt: Timestamp? = null
)
