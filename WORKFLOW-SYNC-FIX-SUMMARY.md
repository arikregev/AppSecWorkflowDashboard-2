# Workflow Sync Fix Summary

## Issues Fixed

### 1. **Status Mapping**
   - Added `mapTemporalStatus()` method to properly map Temporal status enums to our database status format
   - Handles: `WORKFLOW_EXECUTION_STATUS_COMPLETED` → `COMPLETED`
   - Handles: `WORKFLOW_EXECUTION_STATUS_RUNNING` → `RUNNING`
   - Handles: `WORKFLOW_EXECUTION_STATUS_FAILED` → `FAILED`
   - And other Temporal statuses

### 2. **Better Error Logging**
   - Added namespace mismatch detection in error messages
   - Improved logging to show when workflows are being synced
   - Added detailed logging when workflows are reloaded

### 3. **Manual Sync Endpoint**
   - Added REST endpoint: `POST /workflows/{workflowId}/sync`
   - Allows manual triggering of workflow sync
   - Useful for forcing a sync when status is out of sync

### 4. **Workflow Reloading**
   - Enhanced reload logic with better logging
   - Ensures QUEUED workflows are tracked on startup

## Current Issue: Namespace Mismatch

**Error**: `NOT_FOUND: Namespace citi is not found`

The workflow exists in Temporal but the backend is looking in the wrong namespace.

### To Fix:

1. **Find the correct namespace**:
   - Check Temporal UI or use Temporal CLI:
     ```bash
     temporal workflow describe --workflow-id "901234:notification-service:build-4516:veracode"
     ```

2. **Update configuration**:
   - Edit `backend/main/resources/application.properties`:
     ```properties
     temporal.namespace=${TEMPORAL_NAMESPACE:default}  # Change from "citi" to actual namespace
     ```
   - Or set environment variable:
     ```bash
     export TEMPORAL_NAMESPACE=default  # or whatever your namespace is
     ```

3. **Restart Quarkus**:
   - The service needs to restart to pick up the new namespace
   - On restart, it will reload all QUEUED workflows into active tracking

4. **Manual Sync (if needed)**:
   - After fixing namespace and restarting, you can manually trigger sync:
     ```bash
     curl -X POST http://localhost:8085/workflows/901234:notification-service:build-4516:veracode/sync
     ```

## How to Verify It's Working

1. **Check logs for reload**:
   ```bash
   tail -f /tmp/quarkus-dev-new.log | grep "Reloaded"
   ```
   Should see: "Reloaded QUEUED workflow into active tracking: 901234:notification-service:build-4516:veracode"

2. **Check logs for sync**:
   ```bash
   tail -f /tmp/quarkus-dev-new.log | grep "Syncing workflow.*901234"
   ```
   Should see: "Syncing workflow 901234:notification-service:build-4516:veracode - Temporal status: WORKFLOW_EXECUTION_STATUS_COMPLETED -> DB status: COMPLETED"

3. **Check database**:
   ```sql
   SELECT workflow_id, status, updated_at 
   FROM workflow 
   WHERE workflow_id = '901234:notification-service:build-4516:veracode';
   ```
   Status should change from QUEUED to COMPLETED

4. **Check activities**:
   ```sql
   SELECT COUNT(*) FROM activity WHERE workflow_id = (
       SELECT id FROM workflow WHERE workflow_id = '901234:notification-service:build-4516:veracode'
   );
   ```
   Should have activity records if workflow has activities

## Expected Behavior After Fix

1. **On Service Start**:
   - Service reloads QUEUED workflow into active tracking
   - Polling starts immediately

2. **During Polling** (every 5 seconds):
   - Service queries Temporal for workflow status
   - If found: Updates status to COMPLETED (or whatever Temporal says)
   - If COMPLETED/RUNNING/FAILED: Syncs activities
   - If terminal state: Stops tracking

3. **Result**:
   - Workflow status updates from QUEUED → COMPLETED
   - Activities are synced
   - UI shows correct status

## Troubleshooting

If workflow still shows QUEUED after fixing namespace:

1. **Check if workflow is in activeWorkflows**:
   - Look for "Reloaded" log message
   - If not reloaded, the workflow might not be QUEUED in database

2. **Manually trigger sync**:
   ```bash
   curl -X POST http://localhost:8085/workflows/901234:notification-service:build-4516:veracode/sync
   ```

3. **Check Temporal connection**:
   - Verify Temporal is running: `temporal cluster health`
   - Verify namespace exists: `temporal namespace list`

4. **Check logs for errors**:
   ```bash
   tail -f /tmp/quarkus-dev-new.log | grep -E "(Error|Exception|901234)"
   ```

