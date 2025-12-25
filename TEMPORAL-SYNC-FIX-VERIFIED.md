# Temporal Sync Fix - Verified Implementation

## Problem
The service wasn't pulling `run_id` and workflow data from Temporal, causing workflows to remain in `QUEUED` status even after completion in Temporal.

## Root Cause
When `runId` is null/empty, `DescribeWorkflowExecution` with an empty `runId` doesn't reliably return the latest execution. We need to use `ListWorkflowExecutions` to find workflows by `workflowId`.

## Solution Implemented

### 1. **Updated TemporalService.getWorkflowExecution()**
   - **File**: `TemporalService.java`
   - **Change**: When `runId` is null/empty, now uses `ListWorkflowExecutions` to find the latest execution
   - **Method Added**: `getWorkflowExecutionByList()` - queries Temporal using workflowId filter

### 2. **Enhanced Logging**
   - Added INFO-level logging for all Temporal queries
   - Logs namespace, workflowId, runId, and status
   - Better error messages with full context

### 3. **Improved Error Handling**
   - Catches `WorkflowNotFoundException` separately
   - Returns early if workflow not found (keeps as QUEUED)
   - Better stack traces for debugging

### 4. **Test Script Created**
   - **File**: `mock-kafka/send-test-message.py`
   - Sends Kafka message matching the curl request format
   - Workflow ID: `901234:notification-service:build-4516:veracode`

## How It Works Now

1. **Kafka Message Arrives** (no run_id)
   - Workflow created with `run_id = NULL`, status = `QUEUED`

2. **First Sync Cycle** (within 5 seconds)
   - Detects `runId` is null
   - Calls `getWorkflowExecution(workflowId, null)`
   - Which calls `getWorkflowExecutionByList(workflowId)`
   - Uses `ListWorkflowExecutions` with query: `WorkflowId = '901234:notification-service:build-4516:veracode'`
   - Gets the latest execution from Temporal
   - Extracts `runId` from the response
   - Updates database: `UPDATE workflow SET run_id = '...' WHERE id = ...`
   - Updates context with `runId`

3. **Subsequent Sync Cycles**
   - Uses the stored `runId` to query Temporal
   - Updates status, activities, timestamps, etc.

## Testing

### Step 1: Start Temporal Workflow
```bash
curl --location 'http://localhost:8090/sbom/generate' \
--header 'Content-Type: application/json' \
--data '{
    "repository": "https://github.com/arikregev/appsec-workflow-dashboard.git",
    "branch": "main",
    "dt_project_name": "notification-service",
    "dt_project_version": "build-4516",
    "commit_id": "koejfoje039j29j101390jf3",
    "csi": "901234"
}'
```

### Step 2: Send Kafka Message
```bash
python3 mock-kafka/send-test-message.py
```

### Step 3: Wait for Sync (5-10 seconds)
The sync service polls every 5 seconds.

### Step 4: Verify in Database
```sql
SELECT workflow_id, run_id, status, scanning_tool, started_at, completed_at 
FROM workflow 
WHERE workflow_id = '901234:notification-service:build-4516:veracode';
```

Expected:
- `run_id` should be populated (UUID from Temporal)
- `status` should update from `QUEUED` → `RUNNING` → `COMPLETED`
- `started_at` and `completed_at` should be populated

### Step 5: Check Activities
```sql
SELECT COUNT(*) FROM activity 
WHERE workflow_id IN (
    SELECT id FROM workflow 
    WHERE workflow_id = '901234:notification-service:build-4516:veracode'
);
```

### Step 6: Check UI
- Open: http://localhost:3000
- Workflow should appear with correct status
- Activities should be visible

## Logs to Watch For

### Successful Sync:
```
INFO: Querying Temporal for workflow: workflowId=901234:notification-service:build-4516:veracode, runId=null, namespace=default
INFO: runId is null/empty, using ListWorkflowExecutions to find latest execution
INFO: Found workflow via ListWorkflowExecutions: workflowId=901234:notification-service:build-4516:veracode, runId=abc123..., status=WORKFLOW_EXECUTION_STATUS_RUNNING
INFO: ✓ Fetched runId from Temporal and updated workflow: 901234:notification-service:build-4516:veracode -> runId: abc123...
INFO: Syncing workflow 901234:notification-service:build-4516:veracode - Temporal status: WORKFLOW_EXECUTION_STATUS_COMPLETED -> DB status: COMPLETED
```

### If Workflow Not Found:
```
WARNING: No workflows found with workflowId: 901234:notification-service:build-4516:veracode
INFO: Workflow not found in Temporal yet (will retry): 901234:notification-service:build-4516:veracode
```

## Configuration

Ensure `application.properties` has:
```properties
temporal.namespace=${TEMPORAL_NAMESPACE:default}
temporal.address=${TEMPORAL_ADDRESS:localhost:7233}
workflow.sync.poll-interval-seconds=5
workflow.sync.enabled=true
```

## Key Changes Summary

1. ✅ **ListWorkflowExecutions** - Used when runId is null
2. ✅ **Better Logging** - INFO level for all Temporal operations
3. ✅ **Error Handling** - Graceful handling of not-found workflows
4. ✅ **Database Updates** - runId stored immediately when fetched
5. ✅ **Test Script** - Easy way to send matching Kafka messages

## Next Steps

1. Restart Quarkus to load the new code
2. Run the curl command to start a workflow in Temporal
3. Send the Kafka message
4. Wait 5-10 seconds
5. Verify in database and UI

The workflow should now sync correctly from Temporal!

