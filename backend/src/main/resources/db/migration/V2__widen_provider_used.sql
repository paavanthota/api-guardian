-- ============================================================================
-- API GUARDIAN DATABASE SCHEMA MIGRATION V2
-- Widen provider_used to safely store external provider + model identifiers
-- ============================================================================

ALTER TABLE ai_analysis_history
    MODIFY COLUMN provider_used VARCHAR(120) NOT NULL;
