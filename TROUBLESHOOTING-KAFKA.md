# Kafka Consumer Troubleshooting Guide

## Issue: Messages not being consumed

If you're sending messages via the Python producer but not seeing consumption in the backend, check the following:

### 1. Verify Kafka is Running

```bash
# Check if Kafka is running
kafka-topics.sh --list --bootstrap-server localhost:9092
```

### 2. Verify Topic Exists

```bash
# List topics
kafka-topics.sh --list --bootstrap-server localhost:9092

# Create topic if it doesn't exist
kafka-topics.sh --create \
  --topic workflow-notifications \
  --bootstrap-server localhost:9092 \
  --partitions 3 \
  --replication-factor 1
```

### 3. Check Consumer Group

```bash
# Check consumer group status
kafka-consumer-groups.sh --bootstrap-server localhost:9092 \
  --group workflow-dashboard-consumer --describe
```

### 4. Verify Backend Configuration

Check `backend/main/resources/application.properties`:

```properties
# Kafka Configuration
kafka.bootstrap.servers=localhost:9092
kafka.workflow-notifications.topic=workflow-notifications
mp.messaging.incoming.workflow-notifications.topic=workflow-notifications
mp.messaging.incoming.workflow-notifications.connector=smallrye-kafka
mp.messaging.incoming.workflow-notifications.bootstrap.servers=localhost:9092
mp.messaging.incoming.workflow-notifications.group.id=workflow-dashboard-consumer
mp.messaging.incoming.workflow-notifications.auto.offset.reset=earliest
mp.messaging.incoming.workflow-notifications.enable.auto.commit=false
```

### 5. Check Backend Logs

Look for Kafka consumer initialization:

```bash
# Check Quarkus logs for Kafka consumer
tail -f /tmp/quarkus-dev.log | grep -i kafka
```

You should see:
- Consumer group registration
- Topic subscription
- Message consumption logs

### 6. Test Message Consumption

```bash
# Send a test message
python3 mock-kafka/kafka-producer.py --count 1

# Check backend logs immediately after
tail -20 /tmp/quarkus-dev.log | grep -E "(Kafka|workflow|Received)"
```

### 7. Verify Consumer Annotations

The `KafkaWorkflowConsumer` class should have:

```java
@Incoming("workflow-notifications")
@Blocking
public void consume(String message) {
    // ...
}
```

### 8. Check Dependencies

Verify `pom.xml` includes:

```xml
<dependency>
  <groupId>io.quarkus</groupId>
  <artifactId>quarkus-messaging-kafka</artifactId>
</dependency>
```

### 9. Common Issues

#### Issue: Consumer not starting
- **Solution**: Restart Quarkus dev mode after adding Kafka dependency
- **Check**: Look for "Kafka consumer" or "workflow-notifications" in startup logs

#### Issue: Wrong topic name
- **Solution**: Ensure Python producer and backend use the same topic name
- **Default**: `workflow-notifications`

#### Issue: Consumer group offset
- **Solution**: Reset consumer group if needed:
  ```bash
  kafka-consumer-groups.sh --bootstrap-server localhost:9092 \
    --group workflow-dashboard-consumer --reset-offsets \
    --to-earliest --topic workflow-notifications --execute
  ```

#### Issue: Messages in wrong format
- **Solution**: Verify Python producer sends JSON matching `KafkaWorkflowNotification` DTO
- **Required fields**: `workflow_id`, `run_id`

### 10. Debug Steps

1. **Verify producer sends messages**:
   ```bash
   kafka-console-consumer.sh \
     --topic workflow-notifications \
     --from-beginning \
     --bootstrap-server localhost:9092
   ```

2. **Check backend health**:
   ```bash
   curl http://localhost:8085/q/health
   ```
   Look for Kafka connection health check

3. **Enable debug logging**:
   Add to `application.properties`:
   ```properties
   quarkus.log.category."io.smallrye.reactive.messaging".level=DEBUG
   quarkus.log.category."org.apache.kafka".level=DEBUG
   ```

### 11. Expected Log Output

When working correctly, you should see:

```
INFO  [com.app.sec.service.KafkaWorkflowConsumer] Received Kafka message: {...}
INFO  [com.app.sec.service.KafkaWorkflowConsumer] Processed workflow notification for: workflow-abc123
```

If you see errors, check the exception stack trace in the logs.

