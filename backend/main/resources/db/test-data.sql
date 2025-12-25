-- Test data for CSI and Source tables
-- These tables are read-only for the backend, but we need test data for development

-- Insert test CSI records
INSERT INTO csi (id, csi_id, status, sector, created_at, updated_at)
VALUES 
    (gen_random_uuid(), 179880, 'ACTIVE', 'IT', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), 123456, 'ACTIVE', 'IT', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), 789012, 'ACTIVE', 'IT', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), 345678, 'ACTIVE', 'IT', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (gen_random_uuid(), 901234, 'ACTIVE', 'IT', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (csi_id) DO NOTHING;

-- Insert test Source records
-- These match the components used by the Python producer
INSERT INTO source (id, csi_id, repository_url, component_id, ALM, created_at, updated_at)
SELECT 
    gen_random_uuid(),
    c.id,
    'https://github.com/company/auth-service.git',
    'auth-service',
    'GitHub',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM csi c WHERE c.csi_id = 179880
ON CONFLICT DO NOTHING;

INSERT INTO source (id, csi_id, repository_url, component_id, ALM, created_at, updated_at)
SELECT 
    gen_random_uuid(),
    c.id,
    'https://github.com/company/payment-service.git',
    'payment-service',
    'GitHub',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM csi c WHERE c.csi_id = 123456
ON CONFLICT DO NOTHING;

INSERT INTO source (id, csi_id, repository_url, component_id, ALM, created_at, updated_at)
SELECT 
    gen_random_uuid(),
    c.id,
    'https://github.com/company/user-service.git',
    'user-service',
    'GitHub',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM csi c WHERE c.csi_id = 789012
ON CONFLICT DO NOTHING;

INSERT INTO source (id, csi_id, repository_url, component_id, ALM, created_at, updated_at)
SELECT 
    gen_random_uuid(),
    c.id,
    'https://github.com/company/api-gateway.git',
    'api-gateway',
    'GitHub',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM csi c WHERE c.csi_id = 345678
ON CONFLICT DO NOTHING;

INSERT INTO source (id, csi_id, repository_url, component_id, ALM, created_at, updated_at)
SELECT 
    gen_random_uuid(),
    c.id,
    'https://github.com/company/notification-service.git',
    'notification-service',
    'GitHub',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM csi c WHERE c.csi_id = 901234
ON CONFLICT DO NOTHING;

-- Verify data
SELECT 'CSI records:' as info, COUNT(*) as count FROM csi
UNION ALL
SELECT 'Source records:', COUNT(*) FROM source;

