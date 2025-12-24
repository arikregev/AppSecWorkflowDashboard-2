# Kafka Workflow Notification Producer

Python script to send mock workflow notification messages to Kafka for testing the workflow dashboard.

## Installation

Install the required Python package:

```bash
pip install -r requirements-kafka-producer.txt
```

Or install directly:

```bash
pip install kafka-python
```

## Usage

### Basic Usage

Send a single mock notification:

```bash
python kafka-producer.py
```

### Send Multiple Notifications

Send 10 notifications with 2 second intervals:

```bash
python kafka-producer.py --count 10 --interval 2
```

### Custom Kafka Configuration

Use custom Kafka server and topic:

```bash
python kafka-producer.py --bootstrap-servers localhost:9092 --topic my-topic
```

### Custom Notification

Send a notification with custom values:

```bash
python kafka-producer.py \
  --workflow-id my-workflow-123 \
  --run-id my-run-456 \
  --component-id payment-service \
  --csi-id 123456 \
  --scan-type SAST
```

## Command Line Options

- `--bootstrap-servers`: Kafka bootstrap servers (default: `localhost:9092`)
- `--topic`: Kafka topic name (default: `workflow-notifications`)
- `--count`: Number of notifications to send (default: `1`)
- `--interval`: Interval between messages in seconds (default: `1.0`)
- `--workflow-id`: Custom workflow ID (overrides generated ID)
- `--run-id`: Custom run ID (overrides generated ID)
- `--component-id`: Custom component ID
- `--csi-id`: Custom CSI ID (will be set in `input.csi_id`)
- `--scan-type`: Custom scan type (choices: `SAST`, `DAST`, `SCA`, `SECRET_SCAN`, `CONTAINER_SCAN`)

## Message Format

The producer sends JSON messages with the following structure:

```json
{
  "workflow_id": "workflow-abc123",
  "run_id": "run-def456",
  "repository_url": "https://github.com/company/payment-service.git",
  "branch_name": "main",
  "build_id": "build-1234",
  "component_id": "payment-service",
  "event_type": "push",
  "git_commit_id": "abc123def456...",
  "scan_type": "SAST",
  "type": "security_scan",
  "input": {
    "csi_id": "123456",
    "component_name": "payment-service",
    "scan_config": {
      "tool": "checkmarx",
      "severity_threshold": "high",
      "timeout_minutes": 60
    },
    "metadata": {
      "triggered_by": "user@example.com",
      "environment": "dev",
      "timestamp": "2025-12-24T13:30:00.000000"
    }
  }
}
```

## Examples

### Continuous Testing

Send notifications every 5 seconds:

```bash
while true; do
  python kafka-producer.py --count 1 --interval 5
done
```

### Load Testing

Send 100 notifications rapidly:

```bash
python kafka-producer.py --count 100 --interval 0.1
```

### Testing Specific Component

Send notifications for a specific component:

```bash
python kafka-producer.py \
  --count 5 \
  --component-id payment-service \
  --csi-id 123456
```

## Troubleshooting

### Connection Error

If you get a connection error, make sure Kafka is running:

```bash
# Check if Kafka is running
kafka-topics.sh --list --bootstrap-server localhost:9092
```

### Topic Not Found

If the topic doesn't exist, create it:

```bash
kafka-topics.sh --create \
  --topic workflow-notifications \
  --bootstrap-server localhost:9092 \
  --partitions 3 \
  --replication-factor 1
```

### Verify Messages

Check if messages are being sent:

```bash
kafka-console-consumer.sh \
  --topic workflow-notifications \
  --from-beginning \
  --bootstrap-server localhost:9092
```

