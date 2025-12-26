# Database Write Fix

## Problem
The backend consumed Kafka messages but never wrote workflows to the database. The test script also failed to create CSI, Source, and Request records.

## Root Cause
The Python test script (`send-test-message.py`) was using the `temporal` database user, which doesn't have INSERT permissions on the `csi`, `source`, and `request` tables. This caused:
1. Test script failed to create Request records
2. Backend couldn't find Request when processing Kafka messages
3. Backend skipped workflow creation (early return)

## Fix

### 1. Updated Python Script Database User
Changed `send-test-message.py` to use `postgres` user instead of `temporal`:

```python
DB_CONFIG = {
    'host': 'localhost',
    'port': 5432,
    'database': 'workflow_dashboard',
    'user': 'postgres',  # Changed from 'temporal'
    'password': 'postgres@123'  # Changed from 'temporal@123'
}
```

### 2. Enhanced Error Handling and Logging
- Added detailed logging in `WorkflowSyncService.startTrackingWorkflow()`:
  - Logs Request lookup attempts
  - Logs workflow insert operations
  - Logs success/failure with detailed error messages
- Enhanced Python script error handling:
  - Better database connection error handling
  - Verification step after Request creation
  - Rollback on errors

## Verification Steps

1. **Run the test script:**
   ```bash
   python3 mock-kafka/send-test-message.py
   ```

2. **Verify database records were created:**
   ```sql
   -- Check Request exists
   SELECT request_id, id FROM request WHERE request_id LIKE '901234%';
   
   -- Check Workflow was created
   SELECT workflow_id, status, run_id FROM workflow WHERE workflow_id LIKE '901234%';
   ```

3. **Check backend logs** for:
   - "✓ Found Request: request_id=..."
   - "✓ Successfully created workflow in database: workflow_id=..."
   - Any error messages

## Expected Behavior

1. **Test Script:**
   - ✓ Creates CSI record
   - ✓ Creates Source record
   - ✓ Creates Request record
   - ✓ Verifies Request exists
   - ✓ Sends Kafka message

2. **Backend:**
   - ✓ Consumes Kafka message
   - ✓ Finds Request record
   - ✓ Creates Workflow record with status "QUEUED"
   - ✓ Starts tracking workflow for sync

## Notes

- The backend uses `postgres` user (default from `application.properties`)
- The test script now matches the backend's database user
- All database writes for `csi`, `source`, and `request` tables should use `postgres` user
- The backend is read-only for these tables (only reads, never writes)


