# Workflow Sync Issues and Fixes

## Issues Fixed

### 1. WorkflowSyncService Not Initialized
**Problem**: The scheduler was never started, so workflows weren't being polled from Temporal.

**Fix**: Added `@PostConstruct` annotation to `init()` method so it's called automatically on startup.

```java
@jakarta.annotation.PostConstruct
public void init() {
    // ... scheduler initialization
}
```

### 2. Workflow ID Format Mismatch
**Problem**: Python producer was generating workflow IDs like `workflow-{uuid}`, but the backend expects format `CSI:ComponentName:BuildID:ScanningTool`.

**Fix**: Updated `kafka-producer.py` to generate workflow IDs in the correct format:
```python
workflow_id = f"{csi_id}:{component_id}:{build_id}:{scanning_tool}"
```

### 3. Source Records Must Exist
**Problem**: The `Source` table is read-only and managed by another service. If a Source doesn't exist for the repository_url and component_id, the workflow creation fails silently.

**Solution**: Ensure Source and CSI records exist in the database before sending Kafka messages.

## Current Status

✅ **Fixed**:
- WorkflowSyncService initialization
- Workflow ID format in Python producer
- Better error logging

⚠️ **Requires Action**:
- Kafka must be running on `localhost:9092`
- Source and CSI records must exist in the database
- The Source must match the repository_url and component_id from the Kafka message

## Testing Workflow

1. **Ensure Kafka is running**:
   ```bash
   # Check if Kafka is running
   kafka-topics.sh --list --bootstrap-server localhost:9092
   ```

2. **Ensure Source/CSI data exists**:
   ```sql
   -- Check if CSI exists
   SELECT * FROM csi WHERE csi_id = 789012;
   
   -- Check if Source exists
   SELECT * FROM source WHERE repository_url LIKE '%notification-service%' AND component_id = 'notification-service';
   ```

3. **Send test message**:
   ```bash
   python3 mock-kafka/kafka-producer.py --count 1
   ```

4. **Check logs**:
   ```bash
   tail -f /tmp/quarkus-dev-output.log | grep -E "(Received|startTracking|Created|Error)"
   ```

5. **Verify in database**:
   ```sql
   SELECT * FROM workflow ORDER BY created_at DESC LIMIT 5;
   SELECT * FROM request ORDER BY created_at DESC LIMIT 5;
   ```

## Expected Flow

1. Kafka message received → `KafkaWorkflowConsumer.consume()`
2. Parse workflow ID → `WorkflowIdParser.parseWorkflowId()`
3. Lookup Source → `SourceLookupService.lookupSource()`
4. Create Request → `RequestService.createOrFindRequest()`
5. Create Workflow → `WorkflowDao.insertWithId()`
6. Start tracking → Add to `activeWorkflows` map
7. Poll Temporal → `pollActiveWorkflows()` every 5 seconds
8. Update workflow status → `syncWorkflow()`
9. Stop tracking when terminal state reached

## Common Issues

### Issue: "Source not found"
**Cause**: Source record doesn't exist in database for the repository_url and component_id.

**Solution**: Insert Source record (or ensure the other service creates it):
```sql
-- First ensure CSI exists
INSERT INTO csi (id, csi_id, status, sector, created_at, updated_at)
VALUES (gen_random_uuid(), 789012, 'ACTIVE', 'IT', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (csi_id) DO NOTHING;

-- Then create Source
INSERT INTO source (id, csi_id, repository_url, component_id, ALM, created_at, updated_at)
SELECT gen_random_uuid(), c.id, 'https://github.com/company/notification-service.git', 
       'notification-service', 'GitHub', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM csi c WHERE c.csi_id = 789012;
```

### Issue: "Invalid workflow ID format"
**Cause**: Workflow ID doesn't match `CSI:ComponentName:BuildID:ScanningTool` format.

**Solution**: Use the updated Python producer which generates correct format.

### Issue: Kafka messages not received
**Cause**: Kafka not running or consumer not connected.

**Solution**: 
- Start Kafka
- Check consumer group: `kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group workflow-dashboard-consumer --describe`
- Check topic: `kafka-topics.sh --list --bootstrap-server localhost:9092`

### Issue: Workflows not appearing in dashboard
**Cause**: 
- Workflow not created (check logs for errors)
- Source/CSI missing
- Database connection issues

**Solution**: Check all logs and verify database records exist.

