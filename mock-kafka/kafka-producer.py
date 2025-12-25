#!/usr/bin/env python3
"""
Kafka Producer for Workflow Notifications
Sends mock workflow notification messages to Kafka for testing the workflow dashboard.
"""

import json
import time
import uuid
import argparse
import random
from datetime import datetime
from kafka import KafkaProducer
from kafka.errors import KafkaError


class WorkflowNotificationProducer:
    """Producer for sending workflow notification messages to Kafka."""
    
    def __init__(self, bootstrap_servers='localhost:9092', topic='workflow-notifications'):
        """
        Initialize the Kafka producer.
        
        Args:
            bootstrap_servers: Kafka broker address (default: localhost:9092)
            topic: Kafka topic name (default: workflow-notifications)
        """
        self.topic = topic
        self.producer = KafkaProducer(
            bootstrap_servers=bootstrap_servers,
            value_serializer=lambda v: json.dumps(v).encode('utf-8'),
            key_serializer=lambda k: k.encode('utf-8') if k else None,
            acks='all',  # Wait for all replicas to acknowledge
            retries=3,
            max_in_flight_requests_per_connection=1
        )
        print(f"✓ Connected to Kafka at {bootstrap_servers}")
        print(f"✓ Topic: {self.topic}")
    
    def generate_mock_notification(self, workflow_id=None, run_id=None, **overrides):
        """
        Generate a mock workflow notification message.
        
        Args:
            workflow_id: Optional workflow ID (generated if not provided)
            run_id: Optional run ID (generated if not provided)
            **overrides: Override any field in the notification
        
        Returns:
            dict: Mock workflow notification
        """
        # Mock CSI IDs and components
        csi_ids = ['179880', '123456', '789012', '345678', '901234']
        components = ['auth-service', 'payment-service', 'user-service', 'api-gateway', 'notification-service']
        branches = ['main', 'develop', 'feature/new-feature', 'hotfix/critical-fix', 'release/v1.2.0']
        scan_types = ['CDXGen', 'SAST', 'DAST', 'SCA', 'SECRET_SCAN', 'CONTAINER_SCAN']
        event_types = ['scan', 'push', 'pull_request', 'scheduled', 'manual']
        types = ['security_scan', 'compliance_check', 'vulnerability_assessment']
        scanning_tools = ['checkmarx', 'veracode', 'sonarqube', 'snyk']
        
        # Select random values
        csi_id = random.choice(csi_ids)
        component_id = random.choice(components)
        
        # Generate IDs if not provided
        # Workflow ID format: CSI:ComponentName:BuildID:ScanningTool
        if not workflow_id:
            build_id = f"build-{random.randint(1000, 9999)}"
            scanning_tool = random.choice(scanning_tools)
            workflow_id = f"{csi_id}:{component_id}:{build_id}:{scanning_tool}"
        if not run_id:
            run_id = f"run-{uuid.uuid4().hex[:12]}"
        branch_name = random.choice(branches)
        scan_type = random.choice(scan_types)
        event_type = random.choice(event_types)
        notification_type = random.choice(types)
        
        # Extract build_id and scanning_tool from workflow_id if it was generated
        if ':' in workflow_id:
            parts = workflow_id.split(':')
            if len(parts) == 4:
                # Override with values from workflow_id
                csi_id = parts[0]
                component_id = parts[1]
                build_id_from_workflow = parts[2]
                scanning_tool_from_workflow = parts[3]
        
        # Build notification
        # Repository URL format must match Source table: csi-{csi_id}-{component_id}
        repository_url = f'https://github.com/company/csi-{csi_id}-{component_id}.git'
        notification = {
            'workflow_id': workflow_id,
            'run_id': run_id,
            'repository_url': repository_url,
            'branch_name': branch_name,
            'build_id': build_id,
            'component_id': component_id,
            'event_type': event_type,
            'git_commit_id': uuid.uuid4().hex[:40],  # Simulate 40-char git commit hash
            'scan_type': scan_type,
            'type': notification_type,
            'input': {
                'csi_id': csi_id,
                'component_name': component_id,
                'scan_config': {
                    'tool': random.choice(['checkmarx', 'veracode', 'sonarqube', 'snyk']),
                    'severity_threshold': random.choice(['high', 'medium', 'low']),
                    'timeout_minutes': random.randint(30, 120)
                },
                'metadata': {
                    'triggered_by': random.choice(['user@example.com', 'ci-system', 'scheduler']),
                    'environment': random.choice(['dev', 'staging', 'prod']),
                    'timestamp': datetime.utcnow().isoformat()
                }
            }
        }
        
        # Apply overrides
        notification.update(overrides)
        
        return notification
    
    def send_notification(self, notification, key=None):
        """
        Send a workflow notification to Kafka.
        
        Args:
            notification: Notification dictionary
            key: Optional message key (uses workflow_id if not provided)
        
        Returns:
            Future: Kafka send future
        """
        if key is None:
            key = notification.get('workflow_id')
        
        try:
            future = self.producer.send(
                self.topic,
                key=key,
                value=notification
            )
            
            # Wait for the message to be sent
            record_metadata = future.get(timeout=10)
            print(f"✓ Sent message: workflow_id={notification['workflow_id']}, "
                  f"partition={record_metadata.partition}, offset={record_metadata.offset}")
            return future
        except KafkaError as e:
            print(f"✗ Error sending message: {e}")
            raise
    
    def send_batch(self, count=1, interval=1.0):
        """
        Send a batch of mock notifications.
        
        Args:
            count: Number of notifications to send
            interval: Seconds between messages
        """
        print(f"\n📤 Sending {count} mock notification(s)...\n")
        
        for i in range(count):
            notification = self.generate_mock_notification()
            print(f"[{i+1}/{count}] Generating notification for workflow_id={notification['workflow_id']}")
            self.send_notification(notification)
            
            if i < count - 1:  # Don't sleep after last message
                time.sleep(interval)
        
        # Flush to ensure all messages are sent
        self.producer.flush()
        print(f"\n✓ Successfully sent {count} notification(s)")
    
    def close(self):
        """Close the producer connection."""
        self.producer.close()
        print("✓ Producer closed")


def main():
    """Main entry point."""
    parser = argparse.ArgumentParser(
        description='Kafka Producer for Workflow Notifications',
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="""
Examples:
  # Send a single mock notification
  python kafka-producer.py

  # Send 10 notifications with 2 second intervals
  python kafka-producer.py --count 10 --interval 2

  # Use custom Kafka server and topic
  python kafka-producer.py --bootstrap-servers localhost:9092 --topic my-topic

  # Send a custom notification
  python kafka-producer.py --workflow-id my-workflow-123 --run-id my-run-456
        """
    )
    
    parser.add_argument(
        '--bootstrap-servers',
        default='localhost:9092',
        help='Kafka bootstrap servers (default: localhost:9092)'
    )
    parser.add_argument(
        '--topic',
        default='workflow-notifications',
        help='Kafka topic name (default: workflow-notifications)'
    )
    parser.add_argument(
        '--count',
        type=int,
        default=1,
        help='Number of notifications to send (default: 1)'
    )
    parser.add_argument(
        '--interval',
        type=float,
        default=1.0,
        help='Interval between messages in seconds (default: 1.0)'
    )
    parser.add_argument(
        '--workflow-id',
        help='Custom workflow ID (overrides generated ID)'
    )
    parser.add_argument(
        '--run-id',
        help='Custom run ID (overrides generated ID)'
    )
    parser.add_argument(
        '--component-id',
        help='Custom component ID'
    )
    parser.add_argument(
        '--csi-id',
        help='Custom CSI ID (will be set in input.csi_id)'
    )
    parser.add_argument(
        '--scan-type',
        choices=['SAST', 'DAST', 'SCA', 'SECRET_SCAN', 'CONTAINER_SCAN'],
        help='Custom scan type'
    )
    
    args = parser.parse_args()
    
    # Build overrides
    overrides = {}
    if args.workflow_id:
        overrides['workflow_id'] = args.workflow_id
    if args.run_id:
        overrides['run_id'] = args.run_id
    if args.component_id:
        overrides['component_id'] = args.component_id
    if args.scan_type:
        overrides['scan_type'] = args.scan_type
    if args.csi_id:
        if 'input' not in overrides:
            overrides['input'] = {}
        overrides['input']['csi_id'] = args.csi_id
    
    try:
        # Create producer
        producer = WorkflowNotificationProducer(
            bootstrap_servers=args.bootstrap_servers,
            topic=args.topic
        )
        
        # Send notifications
        if args.count == 1 and (args.workflow_id or args.run_id or args.component_id or args.scan_type or args.csi_id):
            # Single custom notification
            notification = producer.generate_mock_notification(**overrides)
            print(f"\n📤 Sending custom notification...\n")
            print(f"Notification: {json.dumps(notification, indent=2)}")
            producer.send_notification(notification)
            producer.producer.flush()
            print(f"\n✓ Successfully sent notification")
        else:
            # Batch notifications
            producer.send_batch(count=args.count, interval=args.interval)
        
        # Close producer
        producer.close()
        
    except KeyboardInterrupt:
        print("\n\n⚠ Interrupted by user")
    except Exception as e:
        print(f"\n✗ Error: {e}")
        import traceback
        traceback.print_exc()
        return 1
    
    return 0


if __name__ == '__main__':
    exit(main())

