# Temporal Sync Service Fixes

## Issues Fixed

### 1. **Activity Fetching Implementation**
   - **Problem**: `getWorkflowActivities()` was returning empty list (placeholder)
   - **Fix**: Implemented full workflow history parsing to extract activity information
   - **Details**: 
     - Fetches workflow execution history from Temporal
     - Parses history events (ActivityTaskScheduled, ActivityTaskStarted, ActivityTaskCompleted, ActivityTaskFailed)
     - Maps activities with proper status, timestamps, and results

### 2. **Workflow Reloading on Startup**
   - **Problem**: If service restarts, existing workflows in database weren't being tracked
   - **Fix**: Added `reloadActiveWorkflows()` method that runs on startup
   - **Details**: 
     - Reloads all QUEUED and RUNNING workflows from database into `activeWorkflows` map
     - Ensures workflows continue to be polled after service restart

### 3. **Activity ID Matching**
   - **Problem**: Activity matching logic was incorrect
   - **Fix**: Use event ID map to properly track activities through their lifecycle
   - **Details**: 
     - Store activities by scheduled event ID
     - Update activities when started/completed/failed events occur

## Current Issue: Temporal Namespace

**Error**: `NOT_FOUND: Namespace citi is not found`

The workflow exists in Temporal, but the backend is configured to look in the wrong namespace.

### Solution

1. **Find the correct namespace**:
   - Check your Temporal UI or CLI to see what namespace the workflow is in
   - Common namespaces: `default`, `production`, `development`, etc.

2. **Update configuration**:
   - Edit `backend/main/resources/application.properties`
   - Update `temporal.namespace` to match your actual Temporal namespace:
   ```properties
   temporal.namespace=${TEMPORAL_NAMESPACE:default}
   ```

3. **Restart the service**:
   - After updating the namespace, restart Quarkus
   - The service will now find workflows in the correct namespace

## How It Works Now

1. **On Startup**:
   - Service reloads all QUEUED and RUNNING workflows from database
   - Adds them to `activeWorkflows` map for tracking

2. **Polling Loop** (every 5 seconds):
   - For each active workflow:
     - Try to fetch from Temporal
     - If NOT_FOUND → Keep status as QUEUED
     - If found → Update status to Temporal status (RUNNING, COMPLETED, etc.)
     - If RUNNING/COMPLETED/FAILED → Fetch and sync activities

3. **Activity Syncing**:
   - Fetches workflow execution history
   - Parses activity events
   - Creates/updates activity records in database

## Testing

After fixing the namespace:

1. **Check if workflow is being tracked**:
   ```bash
   # Look for "Reloaded X workflows" in logs
   tail -f /tmp/quarkus-dev-new.log | grep "Reloaded"
   ```

2. **Check if workflow is found in Temporal**:
   ```bash
   # Look for workflow sync logs
   tail -f /tmp/quarkus-dev-new.log | grep "Synced workflow"
   ```

3. **Check if activities are being synced**:
   ```sql
   SELECT * FROM activity WHERE workflow_id = (
       SELECT id FROM workflow WHERE workflow_id = '901234:notification-service:build-4516:veracode'
   );
   ```

4. **Verify workflow status updates**:
   ```sql
   SELECT workflow_id, status, updated_at 
   FROM workflow 
   WHERE workflow_id = '901234:notification-service:build-4516:veracode'
   ORDER BY updated_at DESC;
   ```

## Next Steps

1. **Fix Temporal namespace** in `application.properties`
2. **Restart Quarkus** to reload workflows
3. **Monitor logs** to see workflows being synced
4. **Check database** to see status updates and activities

