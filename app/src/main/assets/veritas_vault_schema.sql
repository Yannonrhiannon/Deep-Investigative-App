-- ============================================================================
-- VERITAS INVESTIGATIVE VAULT - ENCRYPTED SQLITE SCHEMA (DDL)
-- ============================================================================
-- Engine: SQLite 3 / Android Room Persistence Layer
-- Security Posture: Zero-Knowledge At Rest
-- All sensitive text columns (titles, summaries, drafts, codenames, subjects,
-- attributions, and notes) store Base64-encoded AES-256-GCM ciphertext with
-- unique 96-bit IVs and 128-bit authentication tags per field.
-- ============================================================================

PRAGMA foreign_keys = ON;

-- 1. Investigation Probes / Cases
CREATE TABLE IF NOT EXISTS investigation_cases (
    id TEXT NOT NULL PRIMARY KEY,
    title TEXT NOT NULL,          -- AES-256-GCM encrypted
    slug TEXT NOT NULL,
    summary TEXT NOT NULL,        -- AES-256-GCM encrypted
    beat TEXT NOT NULL,
    sensitivity TEXT NOT NULL,
    status TEXT NOT NULL,
    lastUpdated INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_cases_updated ON investigation_cases(lastUpdated DESC);

-- 2. Encrypted Evidence Vault Documents Metadata
CREATE TABLE IF NOT EXISTS vault_documents (
    id TEXT NOT NULL PRIMARY KEY,
    caseId TEXT NOT NULL,
    title TEXT NOT NULL,          -- AES-256-GCM encrypted
    fileName TEXT NOT NULL,       -- AES-256-GCM encrypted
    encryptedFileName TEXT NOT NULL,
    mimeType TEXT NOT NULL,
    fileSize INTEGER NOT NULL,
    sha256Checksum TEXT NOT NULL,
    classification TEXT NOT NULL,
    notes TEXT NOT NULL,          -- AES-256-GCM encrypted
    timestamp INTEGER NOT NULL,
    FOREIGN KEY (caseId) REFERENCES investigation_cases(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_vault_docs_case ON vault_documents(caseId);
CREATE INDEX IF NOT EXISTS idx_vault_docs_ts ON vault_documents(timestamp DESC);

-- 3. Whistleblower Protected Source Profiles
CREATE TABLE IF NOT EXISTS whistleblower_sources (
    id TEXT NOT NULL PRIMARY KEY,
    codeName TEXT NOT NULL,       -- AES-256-GCM encrypted
    organization TEXT NOT NULL,   -- AES-256-GCM encrypted
    clearanceLevel TEXT NOT NULL,
    contactProtocol TEXT NOT NULL,-- AES-256-GCM encrypted
    pgpKeyFingerprint TEXT NOT NULL,
    pgpPublicKey TEXT NOT NULL,   -- AES-256-GCM encrypted
    verificationScore INTEGER NOT NULL,
    notes TEXT NOT NULL,          -- AES-256-GCM encrypted
    lastContactDate TEXT NOT NULL -- AES-256-GCM encrypted
);

-- 4. End-to-End Encrypted PGP / Hybrid Dispatches
CREATE TABLE IF NOT EXISTS encrypted_dispatches (
    id TEXT NOT NULL PRIMARY KEY,
    senderName TEXT NOT NULL,     -- AES-256-GCM encrypted
    recipientName TEXT NOT NULL,  -- AES-256-GCM encrypted
    direction TEXT NOT NULL,
    armoredCiphertext TEXT NOT NULL,
    recipientFingerprint TEXT NOT NULL,
    timestamp INTEGER NOT NULL,
    isBurnAfterReading INTEGER NOT NULL DEFAULT 0,
    isBurned INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dispatches_ts ON encrypted_dispatches(timestamp DESC);

-- 5. FOIA / Public Records Requests & Appeals
CREATE TABLE IF NOT EXISTS foia_requests (
    id TEXT NOT NULL PRIMARY KEY,
    caseId TEXT NOT NULL,
    agencyName TEXT NOT NULL,     -- AES-256-GCM encrypted
    subject TEXT NOT NULL,        -- AES-256-GCM encrypted
    trackingNumber TEXT NOT NULL,
    statutoryDeadlineDays INTEGER NOT NULL,
    dateSubmitted INTEGER NOT NULL,
    feeWaiverRequested INTEGER NOT NULL DEFAULT 1,
    status TEXT NOT NULL,
    statutoryBasis TEXT NOT NULL, -- AES-256-GCM encrypted
    notes TEXT NOT NULL,          -- AES-256-GCM encrypted
    FOREIGN KEY (caseId) REFERENCES investigation_cases(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_foia_case ON foia_requests(caseId);

-- 6. Investigative Chronology Timeline Events
CREATE TABLE IF NOT EXISTS timeline_events (
    id TEXT NOT NULL PRIMARY KEY,
    caseId TEXT NOT NULL,
    eventDate TEXT NOT NULL,
    title TEXT NOT NULL,          -- AES-256-GCM encrypted
    description TEXT NOT NULL,    -- AES-256-GCM encrypted
    sourceAttribution TEXT NOT NULL, -- AES-256-GCM encrypted
    corroborationLevel TEXT NOT NULL,
    documentHashRef TEXT,
    FOREIGN KEY (caseId) REFERENCES investigation_cases(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_timeline_case_date ON timeline_events(caseId, eventDate DESC);

-- 7. Pre-Publication Legal Scrub & Defamation Audits
CREATE TABLE IF NOT EXISTS pre_publication_audits (
    id TEXT NOT NULL PRIMARY KEY,
    caseId TEXT NOT NULL,
    headline TEXT NOT NULL,       -- AES-256-GCM encrypted
    storyDraft TEXT NOT NULL,     -- AES-256-GCM encrypted
    ruleOfTwoSourcesVerified INTEGER NOT NULL DEFAULT 0,
    rightOfReplySent INTEGER NOT NULL DEFAULT 0,
    rightOfReplyDeadline TEXT NOT NULL, -- AES-256-GCM encrypted
    defamatoryWordingAuditPassed INTEGER NOT NULL DEFAULT 0,
    primaryDocsSecured INTEGER NOT NULL DEFAULT 0,
    legalCouncilCleared INTEGER NOT NULL DEFAULT 0,
    auditNotes TEXT NOT NULL,     -- AES-256-GCM encrypted
    FOREIGN KEY (caseId) REFERENCES investigation_cases(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_prepub_case ON pre_publication_audits(caseId);

-- 8. Encrypted Project Research Notes (Synced Vault)
CREATE TABLE IF NOT EXISTS research_notes (
    id TEXT NOT NULL PRIMARY KEY,
    projectId TEXT NOT NULL,
    title TEXT NOT NULL,          -- AES-256-GCM encrypted
    content TEXT NOT NULL,        -- AES-256-GCM encrypted
    tags TEXT NOT NULL,           -- AES-256-GCM encrypted
    isEncrypted INTEGER NOT NULL DEFAULT 1,
    syncStatus TEXT NOT NULL DEFAULT 'PENDING',
    createdAt INTEGER NOT NULL,
    updatedAt INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_notes_project ON research_notes(projectId, updatedAt DESC);

-- 9. Encrypted Shell Company & Entity Graph Nodes
CREATE TABLE IF NOT EXISTS network_entities (
    id TEXT NOT NULL PRIMARY KEY,
    caseId TEXT NOT NULL,
    name TEXT NOT NULL,           -- AES-256-GCM encrypted
    entityType TEXT NOT NULL,
    jurisdiction TEXT NOT NULL,   -- AES-256-GCM encrypted
    notes TEXT NOT NULL           -- AES-256-GCM encrypted
);

CREATE INDEX IF NOT EXISTS idx_network_entities_case ON network_entities(caseId);

-- 10. Encrypted Shell Network Financial & Nominee Edges
CREATE TABLE IF NOT EXISTS entity_relations (
    id TEXT NOT NULL PRIMARY KEY,
    caseId TEXT NOT NULL,
    fromId TEXT NOT NULL,
    toId TEXT NOT NULL,
    relationType TEXT NOT NULL,   -- AES-256-GCM encrypted
    transactionAmount TEXT        -- AES-256-GCM encrypted (nullable)
);

CREATE INDEX IF NOT EXISTS idx_entity_relations_case ON entity_relations(caseId);
CREATE INDEX IF NOT EXISTS idx_entity_relations_nodes ON entity_relations(fromId, toId);


-- 9. Encrypted Shell Company & Entity Graph Nodes
CREATE TABLE IF NOT EXISTS network_entities (
    id TEXT NOT NULL PRIMARY KEY,
    caseId TEXT NOT NULL,
    name TEXT NOT NULL,           -- AES-256-GCM encrypted
    entityType TEXT NOT NULL,
    jurisdiction TEXT NOT NULL,   -- AES-256-GCM encrypted
    notes TEXT NOT NULL           -- AES-256-GCM encrypted
);

CREATE INDEX IF NOT EXISTS idx_network_entities_case ON network_entities(caseId);

-- 10. Encrypted Shell Network Financial & Nominee Edges
CREATE TABLE IF NOT EXISTS entity_relations (
    id TEXT NOT NULL PRIMARY KEY,
    caseId TEXT NOT NULL,
    fromId TEXT NOT NULL,
    toId TEXT NOT NULL,
    relationType TEXT NOT NULL,   -- AES-256-GCM encrypted
    transactionAmount TEXT        -- AES-256-GCM encrypted (nullable)
);

CREATE INDEX IF NOT EXISTS idx_entity_relations_case ON entity_relations(caseId);
CREATE INDEX IF NOT EXISTS idx_entity_relations_nodes ON entity_relations(fromId, toId);

