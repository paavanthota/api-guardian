-- ============================================================================
-- API GUARDIAN DATABASE SCHEMA MIGRATION V1
-- ============================================================================

CREATE TABLE IF NOT EXISTS api_collections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    is_demo BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS saved_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    collection_id BIGINT NULL,
    name VARCHAR(200) NOT NULL,
    method VARCHAR(10) NOT NULL,
    url VARCHAR(2048) NOT NULL,
    headers_json TEXT,
    query_params_json TEXT,
    body LONGTEXT,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_saved_req_collection FOREIGN KEY (collection_id) REFERENCES api_collections(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS request_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    method VARCHAR(10) NOT NULL,
    url VARCHAR(2048) NOT NULL,
    request_headers_json TEXT,
    request_body LONGTEXT,
    status_code INT NOT NULL,
    status_text VARCHAR(100),
    response_headers_json TEXT,
    response_body LONGTEXT,
    response_time_ms BIGINT NOT NULL,
    response_size_bytes BIGINT NOT NULL,
    is_error BOOLEAN DEFAULT FALSE,
    error_message TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rh_created_at (created_at DESC),
    INDEX idx_rh_status_code (status_code),
    INDEX idx_rh_method (method)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS test_suites (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    collection_id BIGINT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_test_suite_collection FOREIGN KEY (collection_id) REFERENCES api_collections(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS test_cases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_suite_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    method VARCHAR(10) NOT NULL,
    url VARCHAR(2048) NOT NULL,
    headers_json TEXT,
    query_params_json TEXT,
    body LONGTEXT,
    execution_order INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_test_case_suite FOREIGN KEY (test_suite_id) REFERENCES test_suites(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS test_assertions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_case_id BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,
    target_property VARCHAR(255),
    operator VARCHAR(50) NOT NULL,
    expected_value VARCHAR(1000),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_test_assertion_case FOREIGN KEY (test_case_id) REFERENCES test_cases(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS test_runs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_suite_id BIGINT NULL,
    suite_name VARCHAR(200) NOT NULL,
    total_tests INT NOT NULL DEFAULT 0,
    passed_tests INT NOT NULL DEFAULT 0,
    failed_tests INT NOT NULL DEFAULT 0,
    total_assertions INT NOT NULL DEFAULT 0,
    passed_assertions INT NOT NULL DEFAULT 0,
    failed_assertions INT NOT NULL DEFAULT 0,
    total_duration_ms BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_tr_created_at (created_at DESC),
    CONSTRAINT fk_test_run_suite FOREIGN KEY (test_suite_id) REFERENCES test_suites(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS test_assertion_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_run_id BIGINT NOT NULL,
    test_case_id BIGINT NULL,
    test_case_name VARCHAR(200) NOT NULL,
    assertion_type VARCHAR(50) NOT NULL,
    target_property VARCHAR(255),
    operator VARCHAR(50) NOT NULL,
    expected_value VARCHAR(1000),
    actual_value VARCHAR(1000),
    passed BOOLEAN NOT NULL,
    message TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assertion_result_run FOREIGN KEY (test_run_id) REFERENCES test_runs(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ai_analysis_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    status_code INT,
    error_message TEXT,
    request_url VARCHAR(2048),
    provider_used VARCHAR(50) NOT NULL,
    summary TEXT NOT NULL,
    likely_causes_json TEXT,
    suggested_fixes_json TEXT,
    beginner_explanation TEXT,
    corrected_request_json TEXT,
    suggested_assertions_json TEXT,
    confidence_score DOUBLE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
