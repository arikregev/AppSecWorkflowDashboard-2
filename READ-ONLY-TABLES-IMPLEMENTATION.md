# Read-Only Tables Implementation

## Summary

✅ **Removed all write operations to `csi`, `source`, and `request` tables from the backend**

The backend is now **read-only** for these tables. They are managed by the Kafka message producer (the same service that sends Kafka messages).

## Changes Made

### 1. **RequestService.java**
   - **Changed**: `createOrFindRequest()` → `findRequest()`
   - **Behavior**: Now only looks up existing requests (read-only)
   - **Return Type**: Changed from `Request` to `Optional<Request>`
   - **Error Handling**: Logs warning if request not found (doesn't create it)

### 2. **RequestDao.java**
   - **Write Methods**: Marked as `@Deprecated`
     - `insert()`
     - `insertWithId()`
     - `update()`
   - **Documentation**: Added comments that table is read-only
   - **Methods Kept**: For reference only, should not be used

### 3. **WorkflowSyncService.java**
   - **Updated**: Uses `findRequest()` instead of `createOrFindRequest()`
   - **Error Handling**: If request not found:
     - Logs warning
     - Skips workflow creation
     - Returns early
   - **Requirement**: Request must exist before Kafka message is processed

### 4. **Test Script (send-test-message.py)**
   - **Added**: Database setup function `setup_database_data()`
   - **Creates/Updates**:
     - CSI record (with all required fields)
     - Source record (linked to CSI)
     - Request record (linked to Source, using workflow_id as request_id)
   - **Flow**:
     1. Setup database records
     2. Send Kafka message
   - **Simulates**: What the actual Kafka producer does

## Database Schema Requirements

### CSI Table
- `csi_id` (BIGINT, unique, not null)
- `status` (VARCHAR(50))
- `sector` (VARCHAR(50), not null)
- Other optional fields

### Source Table
- `repository_url` (VARCHAR(500), unique)
- `component_id` (VARCHAR(255))
- `csi_id` (UUID, FK to csi.id)
- `alm` (VARCHAR(50))

### Request Table
- `request_id` (VARCHAR(255), unique, not null) - typically the workflow_id
- `source_id` (UUID, FK to source.id, not null)
- `branch_name`, `build_id`, `event_type`, `type`, `git_commit_id`, `scan_type`

## Test Script Usage

### Install Dependencies
```bash
pip install -r mock-kafka/requirements-test-message.txt
```

### Run Test Script
```bash
python3 mock-kafka/send-test-message.py
```

### What It Does
1. **Connects to PostgreSQL** (using default config from application.properties)
2. **Creates/Updates CSI** record for CSI ID 901234
3. **Creates/Updates Source** record for the repository and component
4. **Creates/Updates Request** record using workflow_id as request_id
5. **Sends Kafka message** to workflow-notifications topic

### Database Configuration
The script uses these defaults (matching backend):
- Host: `localhost`
- Port: `5432`
- Database: `workflow_dashboard`
- User: `postgres`
- Password: `postgres@123`

To override, modify `DB_CONFIG` in the script.

## Backend Behavior

### When Processing Kafka Messages

1. **Receives Kafka message** with workflow_id
2. **Extracts request_id** from message (or uses workflow_id as fallback)
3. **Looks up Request** using `RequestService.findRequest()`
4. **If Request not found**:
   - Logs warning
   - Skips workflow creation
   - Returns early
5. **If Request found**:
   - Creates Workflow record
   - Starts tracking for Temporal sync

### Error Messages

If Request is missing, you'll see:
```
WARNING: Request not found with request_id=901234:notification-service:build-4518:veracode. 
Request should be created by the Kafka message producer before sending messages.
```

## Migration Notes

### For Existing Code
- Any code calling `RequestService.createOrFindRequest()` needs to be updated
- Use `RequestService.findRequest()` instead
- Handle `Optional<Request>` return type
- Ensure Request exists before processing workflow

### For Kafka Producers
- Must create CSI, Source, and Request records **before** sending Kafka messages
- Request.request_id should match the workflow_id in the Kafka message
- Use UPSERT logic (ON CONFLICT DO UPDATE) to handle duplicates

## Verification

### Check Backend Doesn't Write
```sql
-- These should return 0 (no writes from backend)
SELECT COUNT(*) FROM csi WHERE created_at > NOW() - INTERVAL '1 hour';
SELECT COUNT(*) FROM source WHERE created_at > NOW() - INTERVAL '1 hour';
SELECT COUNT(*) FROM request WHERE created_at > NOW() - INTERVAL '1 hour';
```

### Check Test Script Works
```bash
# Run test script
python3 mock-kafka/send-test-message.py

# Verify records created
psql -h localhost -U postgres -d workflow_dashboard -c "
SELECT 'CSI' as table_name, COUNT(*) FROM csi WHERE csi_id = 901234
UNION ALL
SELECT 'Source', COUNT(*) FROM source WHERE repository_url LIKE '%901234%'
UNION ALL
SELECT 'Request', COUNT(*) FROM request WHERE request_id LIKE '901234%';
"
```

## Files Modified

1. `backend/main/java/com/appsec/service/RequestService.java`
2. `backend/main/java/com/appsec/dao/RequestDao.java`
3. `backend/main/java/com/appsec/service/WorkflowSyncService.java`
4. `mock-kafka/send-test-message.py`
5. `mock-kafka/requirements-test-message.txt` (new)

## Next Steps

1. ✅ Backend is now read-only for csi, source, request tables
2. ✅ Test script writes to these tables before sending Kafka messages
3. ⚠️ Ensure actual Kafka producer also writes to these tables
4. ⚠️ Update any other services that might be writing to these tables

