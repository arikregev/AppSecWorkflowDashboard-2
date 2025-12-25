#!/usr/bin/env python3
"""
Send a test Kafka message matching the curl request format.
Matches: curl --location 'http://localhost:8090/sbom/generate' ...

This script also writes to csi, source, and request tables to simulate
what the actual Kafka message producer does before sending messages.
"""

import json
import sys
import uuid
import psycopg2
from datetime import datetime
from kafka import KafkaProducer

# Database configuration (matches backend application.properties defaults)
# Using postgres user for write access to csi, source, and request tables
DB_CONFIG = {
    'host': 'localhost',
    'port': 5432,
    'database': 'workflow_dashboard',
    'user': 'postgres',  # Changed from 'temporal' - postgres has write permissions
    'password': 'postgres@123'  # Changed from 'temporal@123'
}

# Data from curl request
curl_data = {
    "repository": "https://github.com/arikregev/appsec-workflow-dashboard.git",
    "branch": "main",
    "dt_project_name": "notification-service",
    "dt_project_version": "build-4520",
    "commit_id": "koejfoje039j29j101390jf3",
    "csi": "901234"
}

# Generate workflow_id: CSI:ComponentName:BuildID:ScanningTool
workflow_id = f"{curl_data['csi']}:{curl_data['dt_project_name']}:{curl_data['dt_project_version']}:veracode"

# Repository URL must match Source table format: csi-{csi_id}-{component_id}
repository_url = f"https://github.com/company/csi-{curl_data['csi']}-{curl_data['dt_project_name']}.git"

def setup_database_data():
    """Create/update CSI, Source, and Request records in the database."""
    conn = None
    cur = None
    try:
        print("\n" + "=" * 60)
        print("Setting up database records (CSI, Source, Request)")
        print("=" * 60)
        print(f"Database: {DB_CONFIG['host']}:{DB_CONFIG['port']}/{DB_CONFIG['database']}")
        print(f"User: {DB_CONFIG['user']}")
        
        conn = psycopg2.connect(**DB_CONFIG)
        print("✓ Connected to database")
        cur = conn.cursor()
        
        # 1. Insert or update CSI
        csi_id = int(curl_data['csi'])
        print(f"\n1. Creating/updating CSI record: csi_id={csi_id}")
        cur.execute("""
            INSERT INTO csi (id, csi_id, status, sector, operating_env, hosting_model, 
                           development_model, cvm_exemption_indicator, cvm_required_indicator,
                           pci_inscope_indicator, ava_required_indicator, sast_required_indicator,
                           dast_required_indicator, sast_exemption_indicator, created_at, updated_at)
            VALUES (gen_random_uuid(), %s, 'ACTIVE', 'FINANCE', 'PROD', 'CLOUD', 'AGILE',
                   FALSE, TRUE, FALSE, TRUE, TRUE, TRUE, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (csi_id) DO UPDATE
            SET updated_at = CURRENT_TIMESTAMP
            RETURNING id
        """, (csi_id,))
        result = cur.fetchone()
        if result:
            csi_uuid = result[0]
            print(f"✓ CSI record: csi_id={csi_id}, uuid={csi_uuid}")
        else:
            print("✗ Failed to create/fetch CSI record")
            return False
        
        # 2. Insert or update Source
        print(f"\n2. Creating/updating Source record: repository_url={repository_url}")
        cur.execute("""
            INSERT INTO source (id, csi_id, repository_url, component_id, alm, created_at, updated_at)
            VALUES (gen_random_uuid(), %s, %s, %s, 'JIRA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (repository_url) DO UPDATE
            SET component_id = EXCLUDED.component_id,
                alm = EXCLUDED.alm,
                updated_at = CURRENT_TIMESTAMP
            RETURNING id
        """, (csi_uuid, repository_url, curl_data['dt_project_name']))
        result = cur.fetchone()
        if result:
            source_uuid = result[0]
            print(f"✓ Source record: repository_url={repository_url}, component_id={curl_data['dt_project_name']}, uuid={source_uuid}")
        else:
            print("✗ Failed to create/fetch Source record")
            return False
        
        # 3. Insert or update Request
        # Use workflow_id as request_id
        request_id = workflow_id
        print(f"\n3. Creating/updating Request record: request_id={request_id}")
        print(f"   Workflow ID: {workflow_id}")
        cur.execute("""
            INSERT INTO request (id, source_id, request_id, branch_name, build_id, 
                               source_download_url, event_type, type, git_commit_id, 
                               scan_type, created_at, updated_at)
            VALUES (gen_random_uuid(), %s, %s, %s, %s, NULL, %s, %s, %s, %s, 
                   CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (request_id) DO UPDATE
            SET branch_name = EXCLUDED.branch_name,
                build_id = EXCLUDED.build_id,
                event_type = EXCLUDED.event_type,
                type = EXCLUDED.type,
                git_commit_id = EXCLUDED.git_commit_id,
                scan_type = EXCLUDED.scan_type,
                updated_at = CURRENT_TIMESTAMP
            RETURNING id, request_id
        """, (source_uuid, request_id, curl_data['branch'], curl_data['dt_project_version'],
              'scan', 'security_scan', curl_data['commit_id'], 'SAST'))
        result = cur.fetchone()
        if result:
            request_uuid = result[0]
            actual_request_id = result[1]
            print(f"✓ Request record: request_id={actual_request_id}, uuid={request_uuid}")
        else:
            print("✗ Failed to create/fetch Request record")
            return False
        
        # Verify the Request was created
        cur.execute("SELECT id, request_id FROM request WHERE request_id = %s", (request_id,))
        verify_result = cur.fetchone()
        if verify_result:
            print(f"✓ Verified Request exists: request_id={verify_result[1]}, uuid={verify_result[0]}")
        else:
            print(f"✗ WARNING: Request verification failed - request_id={request_id} not found after insert!")
            return False
        
        conn.commit()
        print("\n✓ All database records committed successfully")
        print("=" * 60)
        return True
        
    except psycopg2.Error as e:
        print(f"\n✗ Database error: {e}", file=sys.stderr)
        if conn:
            conn.rollback()
            print("Rolled back transaction", file=sys.stderr)
        import traceback
        traceback.print_exc()
        return False
    except Exception as e:
        print(f"\n✗ Error setting up database: {e}", file=sys.stderr)
        if conn:
            conn.rollback()
        import traceback
        traceback.print_exc()
        return False
    finally:
        if cur:
            cur.close()
        if conn:
            conn.close()

def send_message():
    """Send the test message to Kafka."""
    try:
        producer = KafkaProducer(
            bootstrap_servers='localhost:9092',
            value_serializer=lambda v: json.dumps(v).encode('utf-8'),
            key_serializer=lambda k: k.encode('utf-8') if k else None,
            acks='all',
            retries=3
        )
        
        # Build Kafka notification message
        notification = {
            'workflow_id': workflow_id,
            # run_id is NOT included - will be fetched from Temporal
            'repository_url': repository_url,
            'branch_name': curl_data['branch'],
            'build_id': curl_data['dt_project_version'],
            'component_id': curl_data['dt_project_name'],
            'event_type': 'scan',
            'git_commit_id': curl_data['commit_id'],
            'scan_type': 'SAST',
            'type': 'security_scan',
            'input': {
                'csi_id': curl_data['csi'],
                'component_name': curl_data['dt_project_name'],
                'scan_config': {
                    'tool': 'veracode',
                    'severity_threshold': 'high',
                    'timeout_minutes': 60
                },
                'metadata': {
                    'triggered_by': 'test-user',
                    'environment': 'dev',
                    'timestamp': '2024-12-25T00:00:00Z'
                }
            }
        }
        
        print("\n" + "=" * 60)
        print("Sending test Kafka message matching curl request")
        print("=" * 60)
        print(f"Workflow ID: {workflow_id}")
        print(f"Repository URL: {repository_url}")
        print(f"Branch: {curl_data['branch']}")
        print(f"Build ID: {curl_data['dt_project_version']}")
        print(f"Component: {curl_data['dt_project_name']}")
        print(f"CSI: {curl_data['csi']}")
        print(f"Scanning Tool: veracode")
        print("=" * 60)
        print("\nMessage JSON:")
        print(json.dumps(notification, indent=2))
        print("\n" + "=" * 60)
        
        future = producer.send('workflow-notifications', 
                             key=workflow_id,
                             value=notification)
        
        # Wait for the message to be sent
        record_metadata = future.get(timeout=10)
        
        print(f"\n✓ Message sent successfully!")
        print(f"  Topic: {record_metadata.topic}")
        print(f"  Partition: {record_metadata.partition}")
        print(f"  Offset: {record_metadata.offset}")
        print("\nNext steps:")
        print("1. Check backend logs for Kafka consumption")
        print("2. Wait 5-10 seconds for sync cycle")
        print("3. Check database: SELECT * FROM workflow WHERE workflow_id = '{}'".format(workflow_id))
        print("4. Check UI: http://localhost:3000")
        
        producer.close()
        return 0
        
    except Exception as e:
        print(f"\n✗ Error sending message: {e}", file=sys.stderr)
        import traceback
        traceback.print_exc()
        return 1

if __name__ == '__main__':
    # First, set up database records
    if not setup_database_data():
        print("\n⚠ Warning: Database setup failed, but continuing with Kafka message...")
    
    # Then, send Kafka message
    sys.exit(send_message())
