---
name: AppSec Workflow Dashboard Backend Service
overview: Complete backend service implementation for AppSec Workflow Dashboard including database schema with new tables (singular table names), JDBI data access with SQL queries, REST API endpoints matching frontend, Kafka consumer for workflow notifications, Temporal SDK integration, OIDC/OAuth security with PingFederate, and group-based authorization. Built with Java 21, Quarkus 3.27.1, PostgreSQL, JDBI, and Liquibase.
todos:
  - id: setup-project-config
    content: Create pom.xml with Quarkus 3.27.1, Java 21, and all required dependencies (JDBI instead of Hibernate, PostgreSQL, Liquibase, Kafka, OIDC, Temporal SDK, Health, OpenAPI, Cache, Metrics enabled)
    status: pending
  - id: create-application-properties
    content: Create application.properties with all configuration (server port 8085, database, Kafka topic configurable, Temporal namespace configurable default citi, OIDC, polling interval 5s, security groups, CORS, health checks, connection pooling, metrics enabled)
    status: pending
  - id: create-local-profile
    content: Create application-local.properties to bypass OIDC for local development
    status: pending
  - id: create-liquibase-changelog
    content: Create Liquibase changelog file with initial schema definition for all new tables (csi with sast_exemption_indicator, source, request with type varchar(50) not null, workflow, activity, scan_reference_config) with singular table names
    status: pending
  - id: create-csi-entity
    content: Create Csi.java POJO model and JDBI row mapper for new csi table with all specified fields (csi_id bigint unique, status, sector, operating_env, hosting_model, development_model, sast_exemption_indicator, and all indicator booleans)
    status: pending
    dependencies:
      - create-liquibase-changelog
  - id: create-source-entity
    content: Create Source.java POJO model and JDBI row mapper for new source table with fields (csi_id UUID FK to Csi, component_id, ALM varchar(50), repository_url, created_at, updated_at)
    status: pending
    dependencies:
      - create-liquibase-changelog
  - id: create-request-entity
    content: Create Request.java POJO model and JDBI row mapper for new request table with fields (source_id FK, request_id, branch_name, build_id, source_download_url, event_type, type varchar(50) not null, git_commit_id, scan_type, created_at, updated_at)
    status: pending
    dependencies:
      - create-liquibase-changelog
  - id: create-workflow-entity
    content: Create Workflow.java POJO model and JDBI row mapper for new workflow table with fields (request_id FK, workflow_id, run_id, scanning_tool, scan_type, status, result JSONB, input JSONB, timestamps, duration_seconds) with JSONB handling
    status: pending
    dependencies:
      - create-liquibase-changelog
  - id: create-activity-entity
    content: Create Activity.java POJO model and JDBI row mapper for new activity table with all activity execution fields and JSONB result field
    status: pending
    dependencies:
      - create-liquibase-changelog
  - id: create-scan-reference-config-entity
    content: Create ScanReferenceConfig.java POJO model and JDBI row mapper for new scan_reference_config table
    status: pending
    dependencies:
      - create-liquibase-changelog
  - id: create-repositories
    content: Create JDBI DAO interfaces for all models using SQL queries (CsiDao, SourceDao - read-only, RequestDao, WorkflowDao, ActivityDao, ScanReferenceConfigDao)
    status: pending
    dependencies:
      - create-csi-entity
      - create-source-entity
      - create-request-entity
      - create-workflow-entity
      - create-activity-entity
      - create-scan-reference-config-entity
  - id: create-dtos-mappers
    content: Create DTOs (WorkflowDTO, PaginatedResponseDTO, StatisticsDTO, KafkaWorkflowNotification) and WorkflowMapper to denormalize entity data for API responses
    status: pending
    dependencies:
      - create-workflow-entity
      - create-request-entity
  - id: create-workflow-id-parser
    content: Create WorkflowIdParser service to parse workflow_id format {CSI}:{ComponentName}:{BuildID}:{ScanningTool} and extract components
    status: pending
  - id: create-source-lookup-service
    content: Create SourceLookupService to handle read-only Source and CSI lookups using JDBI SQL queries, gracefully handle missing entities
    status: pending
    dependencies:
      - create-repositories
  - id: create-request-service
    content: Create RequestService to create Request entities from Kafka message data using JDBI SQL INSERT with transaction management
    status: pending
    dependencies:
      - create-source-lookup-service
      - create-request-entity
  - id: create-temporal-config
    content: Create TemporalConfig to configure Temporal client as CDI bean with namespace and connection settings from application.properties
    status: pending
  - id: create-temporal-service
    content: Create TemporalService to interact with Temporal SDK, fetch workflow execution, input, activities, and exceptions
    status: pending
    dependencies:
      - create-temporal-config
  - id: create-activity-mapping-service
    content: Create ActivityMappingService to map Temporal ActivityExecutionInfo to Activity entities
    status: pending
    dependencies:
      - create-temporal-service
      - create-activity-entity
  - id: create-workflow-sync-service
    content: Create WorkflowSyncService to manage active workflow polling, sync data from Temporal to database using JDBI SQL, handle transactions, use WorkflowIdParser
    status: pending
    dependencies:
      - create-temporal-service
      - create-workflow-entity
      - create-activity-entity
      - create-activity-mapping-service
      - create-workflow-id-parser
      - create-request-service
  - id: create-kafka-consumer
    content: Create KafkaWorkflowConsumer to consume workflow notifications, parse KafkaWorkflowNotification DTO, and trigger synchronization
    status: pending
    dependencies:
      - create-workflow-sync-service
      - create-dtos-mappers
  - id: create-validation
    content: Create input validation with Bean Validation annotations for REST endpoints, DTOs, and query parameters
    status: pending
    dependencies:
      - create-dtos-mappers
  - id: create-rest-endpoints
    content: Create REST API endpoints (WorkflowResource, CsiResource, ComponentResource, BuildIdResource, ScanningToolResource, StatisticsResource) with OpenAPI annotations matching frontend expectations
    status: pending
    dependencies:
      - create-dtos-mappers
      - create-repositories
      - create-validation
  - id: create-security-authorization
    content: Create AuthorizationFilter and configure OIDC security with group-based access control (admin, va-group, CSI-specific groups)
    status: pending
  - id: create-query-statistics-services
    content: Create WorkflowQueryService for complex filtering using JDBI SQL and StatisticsService for aggregations with ScanReferenceConfig caching support
    status: pending
    dependencies:
      - create-repositories
  - id: create-error-handling
    content: Create GlobalExceptionHandler for REST error responses, handle Temporal/Kafka/database exceptions, and configure logging
    status: pending
  - id: configure-cors
    content: Configure CORS in application.properties for frontend communication (origins, headers, methods, credentials)
    status: pending
    dependencies:
      - create-application-properties
  - id: create-health-checks
    content: Create health checks (DatabaseHealthCheck, KafkaHealthCheck, TemporalHealthCheck) and enable health UI
    status: pending
    dependencies:
      - setup-project-config
  - id: configure-uuid-generation
    content: Configure UUID generation strategy using PostgreSQL gen_random_uuid() or application-level UUID.randomUUID() for all entities
    status: pending
    dependencies:
      - create-csi-entity
      - create-source-entity
      - create-request-entity
      - create-workflow-entity
      - create-activity-entity
      - create-scan-reference-config-entity
  - id: create-scan-reference-config-cache
    content: Create ScanReferenceConfigCacheService for caching scan reference config lookups (CSI caching removed)
    status: pending
    dependencies:
      - create-repositories
  - id: enable-metrics-observability
    content: Enable metrics and observability with Prometheus (quarkus.micrometer.enabled=true, quarkus.micrometer.export.prometheus.enabled=true)
    status: pending
    dependencies:
      - setup-project-config
  - id: create-startup-validator
    content: Create StartupValidator to validate configuration and dependencies (database, Kafka, Temporal) on application startup
    status: pending
    dependencies:
      - create-application-properties
---

# AppSec Workflow Dashboard Backend Service Implementation Plan

## Overview

This plan implements a complete backend service for the AppSec Workflow Dashboard that:

- **Database Layer**: Creates new schema with singular table names, new `csi` table, and all related tables with proper relationships
- **REST API**: Provides endpoints matching frontend expectations (`/workflows`, `/csis`, `/components`, `/buildIds`, `/scanningTools`, `/statistics`)
- **Kafka Integration**: Consumes workflow notifications and triggers synchronization
- **Temporal Integration**: Uses Temporal SDK to fetch workflow execution details, activities, and results
- **Security**: Implements OIDC/OAuth with PingFederate, group-based authorization (admin, va-group, CSI-specific groups)
- **Local Development**: Includes local profile to bypass OIDC for development
- **Configuration**: All settings configurable via `application.properties`

## Architecture Overview

```mermaid
graph TB
    subgraph External
        KAFKA[Kafka Broker]
        TEMPORAL[Temporal Server]
        OIDC[PingFederate OIDC]
        FRONTEND[Frontend React App :3000]
    end
    
    subgraph Backend Service :8085
        KAFKA_CONSUMER[KafkaConsumerService]
        WORKFLOW_SYNC[WorkflowSyncService]
        TEMPORAL_CLIENT[TemporalService]
        REST_API[REST API Endpoints]
        AUTH[OIDC Security Filter]
        DB[(PostgreSQL)]
    end
    
    KAFKA -->|Workflow Notifications| KAFKA_CONSUMER
    KAFKA_CONSUMER -->|Trigger Sync| WORKFLOW_SYNC
    WORKFLOW_SYNC -->|Fetch Data| TEMPORAL_CLIENT
    TEMPORAL_CLIENT <-->|SDK| TEMPORAL
    WORKFLOW_SYNC -->|Store| DB
    FRONTEND -->|API Calls| REST_API
    REST_API -->|Auth Check| AUTH
    AUTH <-->|Token Validation| OIDC
    REST_API -->|Query| DB
```

## Technology Stack

- **Java**: 21
- **Build Tool**: Maven
- **Framework**: Quarkus 3.27.1
- **Database**: PostgreSQL with Liquibase migrations
- **Data Access**: JDBI (replaces Hibernate ORM Panache) with SQL queries
- **Messaging**: Kafka (SmallRye Reactive Messaging)
- **Workflow Engine**: Temporal Java SDK
- **Security**: Quarkus OIDC extension (PingFederate)
- **Port**: 8085 (backend), 3000 (frontend - already running)

## Finalized Entity Relationship Diagram

```mermaid
erDiagram
    CSI ||--o{ SOURCE : "has many"
    SOURCE ||--o{ REQUEST : "has many"
    REQUEST ||--o{ WORKFLOW : "has many"
    WORKFLOW ||--o{ ACTIVITY : "has many"
    SCAN_REFERENCE_CONFIG ||--o{ WORKFLOW : "references"
    
    CSI {
        uuid id PK
        bigint csi_id UK "unique index, not null"
        varchar status "ToDo: Index"
        varchar sector "ToDo: Index, remove not null"
        varchar operating_env
        varchar hosting_model
        varchar development_model
        boolean cvm_exemption_indicator
        boolean cvm_required_indicator
        boolean pci_inscope_indicator
        boolean ava_required_indicator
        boolean sast_required_indicator
        boolean sast_exemption_indicator
        boolean dast_required_indicator
        timestamp created_at
        timestamp updated_at
    }
    
    SOURCE {
        uuid id PK
        uuid csi_id FK "UUID of CSI table - Todo: add index"
        varchar repository_url "Todo: add index"
        varchar component_id "Todo: add index"
        varchar alm
        timestamp created_at
        timestamp updated_at
    }
    
    REQUEST {
        uuid id PK
        uuid source_id FK "Todo: add index"
        varchar request_id "Todo: add uniqe not nullable index"
        varchar branch_name "Todo: add index"
        varchar build_id "Todo: add index"
        varchar source_download_url "Todo: add index"
        varchar event_type "RestScan / CI / CD"
        varchar type "not null - Scan / Republish / rescan"
        varchar git_commit_id "Todo: add index"
        varchar scan_type "comma seperated values of scan types "
        int expected_workflow_count
        timestamp created_at
        timestamp updated_at
    }
    
    WORKFLOW {
        uuid id PK
        uuid request_id FK "Todo: add index"
        varchar workflow_id "Todo: add index"
        varchar run_id "Todo: add index"
        varchar scanning_tool "Todo: add index"
        varchar scan_type "Todo: add index"
        varchar status "Todo: add index"
        jsonb result
        jsonb input
        timestamp started_at "Todo: add index"
        timestamp completed_at
        integer duration_seconds
        timestamp created_at
        timestamp updated_at
    }
    
    ACTIVITY {
        uuid id PK
        uuid workflow_id FK "Todo: add index"
        varchar activity_id "Todo: add index"
        varchar activity_type
        varchar status "Todo: add index"
        jsonb result
        text exception
        timestamp started_at
        timestamp completed_at
        integer duration_seconds
        timestamp created_at
        timestamp updated_at
    }
    
    SCAN_REFERENCE_CONFIG {
        uuid id PK
        varchar csi "Todo: add index"
        varchar sector "Todo: add index"
        varchar tool_name "Todo: add index"
        varchar hub_url
        timestamp created_at
        timestamp updated_at
    }
```

## Implementation Steps

### 1. Project Setup and Configuration

**File: `pom.xml`**

- Quarkus 3.27.1 BOM
- Core Dependencies:
- `quarkus-jdbi` - JDBI for SQL-based data access (replaces Hibernate ORM Panache)
- `quarkus-jdbc-postgresql` - PostgreSQL driver
- `quarkus-liquibase` - Database migrations
- `quarkus-smallrye-reactive-messaging-kafka` - Kafka messaging
- `quarkus-oidc` - OIDC/OAuth security
- `quarkus-resteasy-reactive-jackson` - REST API with JSON
- `io.temporal:temporal-sdk` - Temporal workflow SDK
- Additional Dependencies:
- `quarkus-smallrye-health` - Health checks
- `quarkus-smallrye-openapi` - OpenAPI/Swagger documentation
- `quarkus-cache` - Caching support
- `quarkus-micrometer-registry-prometheus` - Metrics and observability (enabled)
- `quarkus-hibernate-validator` - Bean Validation
- Java 21 compiler configuration

**File: `src/main/resources/application.properties`**

- Server port: `quarkus.http.port=8085`
- Database connection settings
- Liquibase configuration
- Kafka consumer configuration (topic name configurable)
- Temporal connection settings (namespace configurable, default: citi)
- OIDC/PingFederate configuration
- Polling interval: `workflow.sync.poll-interval-seconds=5` (configurable)
- Group names: `security.admin-groups`, `security.va-group`, `security.csi-group-pattern`
- Local profile settings to bypass OIDC

**File: `src/main/resources/application-local.properties`**

- Override OIDC to disabled/mock mode
- Development database settings if needed

### 2. Create Liquibase Migration Files

**File: `src/main/resources/db/changelog/db.changelog-master.xml`**

- Master changelog file referencing all change sets

**File: `src/main/resources/db/changelog/changes/001-create-initial-schema.xml`**

- Create all new tables in their final state
- Define indexes and constraints as specified
- Set up foreign key relationships with CASCADE DELETE where appropriate

**Key Migration Details:**

- `csi` table: Create new table with `id` (UUID PK), `csi_id` (bigint, unique index, not null), `status`, `sector` (not null), `operating_env`, `hosting_model`, `development_model`, `cvm_exemption_indicator`, `cvm_required_indicator`, `pci_inscope_indicator`, `ava_required_indicator`, `sast_required_indicator`, `sast_exemption_indicator`, `dast_required_indicator`, `created_at`, `updated_at`
- `source` table: Create new table with `id` (UUID PK), `csi_id` (UUID FK to `csi.id`), `repository_url`, `component_id`, `ALM` (varchar(50)), `created_at`, `updated_at`
- `request` table: Create new table with `id` (UUID PK), `source_id` (UUID FK to `source.id`), `request_id`, `branch_name`, `build_id`, `source_download_url`, `event_type`, `type` (varchar(50), not null), `git_commit_id`, `scan_type`, `created_at`, `updated_at`
- `workflow` table: Create new table with `id` (UUID PK), `request_id` (UUID FK to `request.id`), `workflow_id`, `run_id`, `scanning_tool`, `scan_type`, `status`, `result` (JSONB), `input` (JSONB), `started_at`, `completed_at`, `duration_seconds`, `created_at`, `updated_at`
- `activity` table: Create new table with `id` (UUID PK), `workflow_id` (UUID FK to `workflow.id`), `activity_id`, `activity_type`, `status`, `result` (JSONB), `exception` (TEXT), `started_at`, `completed_at`, `duration_seconds`, `created_at`, `updated_at`
- `scan_reference_config` table: Create new table with `id` (UUID PK), `csi`, `sector`, `tool_name`, `hub_url`, `created_at`, `updated_at`

### 3. Create Data Models (JDBI Row Mappers)

**Note**: Using JDBI instead of JPA/Hibernate. Create POJO classes with JDBI row mappers for data mapping.

**File: `src/main/java/com/appsec/model/Csi.java`**

- POJO class for `csi` table
- Fields: `id` (UUID), `csiId` (Long), `status`, `sector`, `operatingEnv`, `hostingModel`, `developmentModel`, `cvmExemptionIndicator`, `cvmRequiredIndicator`, `pciInscopeIndicator`, `avaRequiredIndicator`, `sastRequiredIndicator`, `sastExemptionIndicator`, `dastRequiredIndicator`, `createdAt`, `updatedAt`
- JDBI row mapper for mapping ResultSet to Csi object

**File: `src/main/java/com/appsec/model/Source.java`**

- POJO class for `source` table
- Fields: `id`, `csiId` (UUID), `repositoryUrl`, `componentId`, `alm`, `createdAt`, `updatedAt`
- JDBI row mapper for mapping ResultSet to Source object

**File: `src/main/java/com/appsec/model/Request.java`**

- POJO class for `request` table
- Fields: `id`, `sourceId`, `requestId`, `branchName`, `buildId`, `sourceDownloadUrl`, `eventType`, `type` (varchar(50), not null), `gitCommitId`, `scanType`, `createdAt`, `updatedAt`
- JDBI row mapper for mapping ResultSet to Request object

**File: `src/main/java/com/appsec/model/Workflow.java`**

- POJO class for `workflow` table
- Fields: `id`, `requestId`, `workflowId`, `runId`, `scanningTool`, `scanType`, `status`, `result` (JSONB as String/Map), `input` (JSONB as String/Map), `startedAt`, `completedAt`, `durationSeconds`, `createdAt`, `updatedAt`
- JDBI row mapper with JSONB handling (parse JSONB to Map/Object)
- Ensure `result` field can store exceptions wrapped in JSON structure

**File: `src/main/java/com/appsec/model/Activity.java`**

- POJO class for `activity` table
- Fields: `id`, `workflowId`, `activityId`, `activityType`, `status`, `result` (JSONB as String/Map), `exception` (TEXT), `startedAt`, `completedAt`, `durationSeconds`, `createdAt`, `updatedAt`
- JDBI row mapper with JSONB handling

**File: `src/main/java/com/appsec/model/ScanReferenceConfig.java`**

- POJO class for `scan_reference_config` table
- Fields: `id`, `csi`, `sector`, `toolName`, `hubUrl`, `createdAt`, `updatedAt`
- JDBI row mapper for mapping ResultSet to ScanReferenceConfig object

### 4. Create JDBI DAO Interfaces

**Files:**

- `src/main/java/com/appsec/dao/CsiDao.java` - JDBI DAO for Csi (read-only methods using SQL queries)
- `src/main/java/com/appsec/dao/SourceDao.java` - JDBI DAO for Source (read-only methods using SQL queries)
- `src/main/java/com/appsec/dao/RequestDao.java` - JDBI DAO for Request (read/write using SQL queries)
- `src/main/java/com/appsec/dao/WorkflowDao.java` - JDBI DAO for Workflow (read/write using SQL queries with filtering)
- `src/main/java/com/appsec/dao/ActivityDao.java` - JDBI DAO for Activity (read/write using SQL queries)
- `src/main/java/com/appsec/dao/ScanReferenceConfigDao.java` - JDBI DAO for ScanReferenceConfig (read/write using SQL queries)

**Implementation Notes:**

- Use `@SqlQuery`, `@SqlUpdate`, `@SqlBatch` annotations for SQL operations
- Use row mappers for ResultSet to POJO mapping
- Handle JSONB fields by parsing JSON strings to Map/Object
- CsiDao and SourceDao should only expose read methods (findById, findAll, etc.) - no save/delete methods since these tables are managed by another service
- All queries use native SQL instead of JPA/Hibernate

### 5. Create DTOs and Mappers

**File: `src/main/java/com/appsec/dto/WorkflowDTO.java`**

- DTO matching frontend `Workflow` type expectations
- Includes denormalized fields (csi, componentName, buildId, repositoryUrl, branchName, gitCommitId) computed from relationships
- Snake_case JSON serialization for API responses

**File: `src/main/java/com/appsec/dto/PaginatedResponseDTO.java`**

- Generic paginated response wrapper

**File: `src/main/java/com/appsec/dto/StatisticsDTO.java`**

- Statistics response matching frontend expectations

**File: `src/main/java/com/appsec/mapper/WorkflowMapper.java`**

- Map Entity to DTO with denormalization logic
- Extract csi, componentName, buildId from request → source → csi relationships
- Extract repositoryUrl, branchName, gitCommitId from request and workflow.input

### 6. Create Temporal Service

**File: `src/main/java/com/appsec/service/TemporalService.java`**

- Inject Temporal client (configured via application.properties)
- Methods:
- `getWorkflowExecution(workflowId, runId)`: Fetch workflow execution info
- `getWorkflowInput(workflowId, runId)`: Extract input from workflow history
- `getWorkflowStatus(workflowId, runId)`: Get current status
- `getWorkflowException(workflowId, runId)`: Extract exception from failed workflows
- `getWorkflowActivities(workflowId, runId)`: Fetch all activities with their status and results
- Handle Temporal exceptions gracefully
- Parse workflow history events to extract data

### 7. Create Workflow Sync Service

**File: `src/main/java/com/appsec/service/WorkflowSyncService.java`**

- Manages active workflow synchronization
- Maintains in-memory map of active workflows being polled
- Methods:
- `startTrackingWorkflow(workflowId, kafkaData)`: Initialize tracking
- `syncWorkflow(workflowId, runId)`: Fetch from Temporal and update database
- `stopTrackingWorkflow(workflowId)`: Stop polling when workflow completes/fails
- Uses `@Scheduled` or scheduled executor to poll every N seconds (configurable)
- Transaction management for database updates
- Create/update Request, Workflow, Activity entities
- Store exceptions in workflow.result JSONB field

### 8. Create Kafka Consumer

**File: `src/main/java/com/appsec/service/KafkaWorkflowConsumer.java`**

- `@Incoming("workflow-notifications")` annotation
- Consume workflow notification messages
- Parse JSON message (expect workflow_id, input, etc.)
- Call WorkflowSyncService to start tracking
- Handle deserialization errors gracefully

**File: `src/main/resources/application.properties` (Kafka section)**

- Configure Kafka consumer group, bootstrap servers
- Topic name: `kafka.workflow-notifications.topic` (configurable)

### 9. Create REST API Endpoints

**File: `src/main/java/com/appsec/resource/WorkflowResource.java`**

- `GET /api/workflows`: Paginated list with filters (csi, componentName, buildId, scanningTool, status, scanType, branchName, search)
- `GET /api/workflows/{id}`: Single workflow details with activities
- Query parameters: page, pageSize, filters
- Apply authorization filter (check user groups)
- Return snake_case JSON

**File: `src/main/java/com/appsec/resource/CsiResource.java`**

- `GET /api/csis`: List all CSIs (read-only, filtered by user access)

**File: `src/main/java/com/appsec/resource/ComponentResource.java`**

- `GET /api/components?csiId={csiId}`: List components for a CSI

**File: `src/main/java/com/appsec/resource/BuildIdResource.java`**

- `GET /api/buildIds?csiId={csiId}&componentName={componentName}`: List build IDs

**File: `src/main/java/com/appsec/resource/ScanningToolResource.java`**

- `GET /api/scanningTools?csiId={csiId}&componentName={componentName}`: List scanning tools

**File: `src/main/java/com/appsec/resource/StatisticsResource.java`**

- `GET /api/statistics?csiIds={csiIds}&timeRange={timeRange}`: Aggregate statistics
- Filter by accessible CSIs based on user groups

### 10. Create Security and Authorization

**File: `src/main/java/com/appsec/security/AuthorizationFilter.java`**

- Intercept REST API requests
- Extract OIDC token and groups from security context
- Check if user has access:
- Admin groups: full access
- VA group: full access
- CSI-specific groups: access only to their CSI
- Filter query results based on accessible CSIs
- Return 403 if unauthorized

**File: `src/main/resources/application.properties` (Security section)**

- OIDC issuer URL (PingFederate)
- Client ID and secret
- Group claim name
- Admin groups list: `security.admin-groups=appsec-admins,platform-admins,security-admins`
- VA group: `security.va-group=va-group`
- CSI group pattern: `security.csi-group-pattern={CSI}-appsec-workflows`

**File: `src/main/resources/application-local.properties`**

- `quarkus.oidc.enabled=false` or mock OIDC
- Allow all requests in local profile

### 11. Create Service Layer for Business Logic

**File: `src/main/java/com/appsec/service/WorkflowQueryService.java`**

- Complex query logic for filtering workflows using JDBI SQL queries
- Join Request → Source → Csi to filter by CSI using SQL JOINs
- Extract denormalized fields for DTO mapping
- Handle search across multiple fields with SQL WHERE clauses
- Pagination support using SQL LIMIT/OFFSET

**File: `src/main/java/com/appsec/service/StatisticsService.java`**

- Aggregate statistics from workflows using JDBI SQL aggregation queries
- Group by status, CSI, component, scanning tool, scan type
- Time series data for workflows over time
- Filter by accessible CSIs
- Use ScanReferenceConfigCacheService for caching scan reference config lookups

### 12. Error Handling and Logging

**File: `src/main/java/com/appsec/exception/GlobalExceptionHandler.java`**

- `@ServerExceptionMapper` for REST exceptions
- Handle 401, 403, 404, 500 errors
- Return appropriate JSON error responses
- Handle Temporal exceptions
- Handle Kafka consumer errors
- Handle database constraint violations

**File: `src/main/resources/application.properties` (Logging)**

- Configure logging levels
- Log workflow sync operations
- Log authorization decisions
- Structured logging format

### 13. CORS Configuration

**File: `src/main/resources/application.properties` (CORS section)**

- Configure CORS for frontend on port 3000
- Allow credentials for OIDC token transmission
- Configure allowed origins (configurable)
- Allow methods: GET, POST, OPTIONS
- Allow headers: Authorization, Content-Type

**Note**: Frontend uses Vite proxy in development, but CORS needed for production

### 14. Health Checks and Monitoring

**File: `src/main/java/com/appsec/health/DatabaseHealthCheck.java`**

- Quarkus health check for database connectivity
- Verify Liquibase migrations completed

**File: `src/main/java/com/appsec/health/KafkaHealthCheck.java`**

- Health check for Kafka connectivity (optional)

**File: `src/main/java/com/appsec/health/TemporalHealthCheck.java`**

- Health check for Temporal connectivity (optional)

**File: `pom.xml`**

- Add `quarkus-smallrye-health` dependency

**File: `src/main/resources/application.properties`**

- Enable health endpoints: `quarkus.smallrye-health.ui.enable=true`

### 15. API Documentation

**File: `pom.xml`**

- Add `quarkus-smallrye-openapi` dependency for Swagger/OpenAPI

**File: `src/main/resources/application.properties`**

- Enable OpenAPI: `quarkus.smallrye-openapi.path=/openapi`
- Swagger UI: `quarkus.swagger-ui.always-include=true`

**File: `src/main/java/com/appsec/resource/*.java`**

- Add OpenAPI annotations (`@Tag`, `@Operation`, `@Parameter`, `@ApiResponse`) to all REST endpoints
- Document request/response schemas

### 16. Workflow ID Parsing Service

**File: `src/main/java/com/appsec/service/WorkflowIdParser.java`**

- Parse workflow_id format: `{CSI}:{ComponentName}:{BuildID}:{ScanningTool}`
- Extract components: `parseWorkflowId(String workflowId)`
- Return parsed components or handle invalid format
- Used by WorkflowSyncService to extract CSI, component, buildId, scanningTool

### 17. Source and CSI Lookup Service

**File: `src/main/java/com/appsec/service/SourceLookupService.java`**

- Lookup Source by repository_url and component_id using JDBI SQL queries
- Lookup CSI by csi_id (Long) from Csi table using JDBI SQL queries
- Handle missing Source/CSI gracefully (log warning, may need to skip workflow)
- Since Source/CSI are read-only, cannot create them - must exist
- No caching for CSI (removed per requirements)

### 18. Request Creation Logic

**File: `src/main/java/com/appsec/service/RequestService.java`**

- Create Request entity from Kafka message data using JDBI SQL INSERT
- Extract: request_id, branch_name, build_id, source_download_url, event_type, type (varchar(50), not null), git_commit_id, scan_type
- Lookup Source by repository_url and component_id
- Handle duplicate request_id (find existing or create new)
- Transaction management

### 19. Activity Mapping Service

**File: `src/main/java/com/appsec/service/ActivityMappingService.java`**

- Map Temporal ActivityExecutionInfo to Activity entity
- Extract: activity_id, activity_type, status, result, exception, timestamps, duration
- Handle different activity statuses (SCHEDULED, STARTED, COMPLETED, FAILED, etc.)
- Parse activity result/exception from Temporal history

### 20. Input Validation

**File: `src/main/java/com/appsec/validation/WorkflowFilterValidator.java`**

- Validate query parameters for workflow filters
- Validate pagination parameters (page > 0, pageSize within limits)
- Validate UUID format for workflow ID
- Use Bean Validation annotations (`@Valid`, `@Min`, `@Max`, `@Pattern`)

**File: `src/main/java/com/appsec/dto/*.java`**

- Add validation annotations to DTOs
- `@NotNull`, `@Size`, `@Pattern` where appropriate

### 21. JSONB Handling Configuration

**File: `src/main/java/com/appsec/dao/WorkflowDao.java` and `ActivityDao.java`**

- Use JDBI row mappers to handle JSONB fields
- Parse JSONB columns from ResultSet as String, then deserialize to Map/Object using Jackson
- Use `@ColumnMapper` or custom row mapper for JSONB fields
- Store JSONB as String in POJO, convert to Map/Object when needed
- Use Jackson `ObjectMapper` for JSON serialization/deserialization

**File: `src/main/java/com/appsec/mapper/JsonbMapper.java` (Optional)**

- Custom JDBI column mapper for JSONB fields
- Handles conversion between PostgreSQL JSONB and Java Map/Object

### 22. UUID Generation Strategy

**File: `src/main/java/com/appsec/dao/*Dao.java`**

- Generate UUIDs in application code using `UUID.randomUUID()` before INSERT
- Use PostgreSQL `gen_random_uuid()` function in SQL INSERT statements
- Ensure consistent UUID generation: either application-generated or database-generated
- Example SQL: `INSERT INTO table (id, ...) VALUES (gen_random_uuid(), ...)`

### 23. Transaction Management

**File: `src/main/java/com/appsec/service/WorkflowSyncService.java`**

- Use JDBI `@Transaction` annotation or `Handle.begin()/commit()/rollback()` for transaction management
- Use `@Transaction` on DAO methods for automatic transaction handling
- Handle transaction rollback on errors
- Separate transactions for different operations if needed
- Use `Handle` for manual transaction control when needed

### 24. Async Processing

**File: `src/main/java/com/appsec/service/KafkaWorkflowConsumer.java`**

- Use `@Blocking` or `@NonBlocking` appropriately
- Handle async processing of workflow notifications
- Consider using `@Async` for long-running sync operations
- Use reactive messaging for Kafka consumption

### 25. Database Connection Pooling

**File: `src/main/resources/application.properties`**

- Configure HikariCP connection pool settings
- `quarkus.datasource.jdbc.max-size=20`
- `quarkus.datasource.jdbc.min-size=5`
- `quarkus.datasource.jdbc.idle-timeout=PT30M`

### 26. Kafka Message Schema

**File: `src/main/java/com/appsec/dto/KafkaWorkflowNotification.java`**

- Define expected Kafka message structure
- Fields: `workflow_id`, `run_id` (optional), `input` (JSON), `repository_url`, `branch_name`, etc.
- Handle both formats if Kafka messages vary
- Add validation for required fields

### 27. Temporal Client Configuration

**File: `src/main/java/com/appsec/config/TemporalConfig.java`**

- Configure Temporal client bean
- Set namespace from application.properties
- Configure connection settings (address, TLS, etc.)
- Handle client lifecycle (start/stop)
- Inject as CDI bean for use in services

### 28. Caching Strategy

**File: `src/main/java/com/appsec/service/ScanReferenceConfigCacheService.java`**

- Cache ScanReferenceConfig lookups by csi, sector, and tool_name
- Use Quarkus Cache API (`@CacheResult`, `@CacheInvalidate`)
- Cache statistics for short duration
- Invalidate cache when needed
- Remove CSI caching (CSI lookups are read-only and don't need caching)

**File: `pom.xml`**

- Add `quarkus-cache` dependency

### 29. Metrics and Observability

**File: `pom.xml`**

- Add `quarkus-micrometer-registry-prometheus` for metrics

**File: `src/main/resources/application.properties`**

- Enable metrics: `quarkus.micrometer.enabled=true`
- Enable Prometheus export: `quarkus.micrometer.export.prometheus.enabled=true`
- Metrics endpoint: `quarkus.micrometer.export.prometheus.path=/metrics`
- Track: workflow sync count, API request count, error rates, sync duration, database query performance, Kafka consumer lag

### 30. Startup Validation

**File: `src/main/java/com/appsec/StartupValidator.java`**

- `@Observes StartupEvent` to validate configuration on startup
- Check database connectivity
- Verify Kafka connectivity (optional)
- Verify Temporal connectivity (optional)
- Log configuration summary
- Fail fast if critical dependencies unavailable

## Configuration Properties Reference

All configuration should be in `application.properties`:

```properties
# Server
quarkus.http.port=8085

# Database
quarkus.datasource.db-kind=postgresql
quarkus.datasource.username=${DB_USERNAME}
quarkus.datasource.password=${DB_PASSWORD}
quarkus.datasource.jdbc.url=jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}

# Liquibase
quarkus.liquibase.migrate-at-start=true
quarkus.liquibase.change-log=db/changelog/db.changelog-master.xml

# Kafka
kafka.bootstrap.servers=${KAFKA_BOOTSTRAP_SERVERS}
kafka.workflow-notifications.topic=${WORKFLOW_NOTIFICATIONS_TOPIC:workflow-notifications}
mp.messaging.incoming.workflow-notifications.topic=${kafka.workflow-notifications.topic}

# Temporal
temporal.namespace=${TEMPORAL_NAMESPACE:citi}
temporal.address=${TEMPORAL_ADDRESS:localhost:7233}

# Workflow Sync
workflow.sync.poll-interval-seconds=${WORKFLOW_SYNC_POLL_INTERVAL:5}
workflow.sync.enabled=${WORKFLOW_SYNC_ENABLED:true}

# Security
quarkus.oidc.auth-server-url=${OIDC_ISSUER_URL}
quarkus.oidc.client-id=${OIDC_CLIENT_ID}
quarkus.oidc.credentials.secret=${OIDC_CLIENT_SECRET}
security.admin-groups=${ADMIN_GROUPS:appsec-admins,platform-admins,security-admins}
security.va-group=${VA_GROUP:va-group}
security.csi-group-pattern=${CSI_GROUP_PATTERN:{CSI}-appsec-workflows}

# CORS
quarkus.http.cors=true
quarkus.http.cors.origins=${CORS_ORIGINS:http://localhost:3000}
quarkus.http.cors.headers=Authorization,Content-Type
quarkus.http.cors.methods=GET,POST,OPTIONS
quarkus.http.cors.credentials=true

# Health Checks
quarkus.smallrye-health.ui.enable=true
quarkus.smallrye-health.ui.path=/health-ui

# OpenAPI/Swagger
quarkus.smallrye-openapi.path=/openapi
quarkus.swagger-ui.always-include=true
quarkus.swagger-ui.path=/swagger-ui

# Database Connection Pool
quarkus.datasource.jdbc.max-size=20
quarkus.datasource.jdbc.min-size=5
quarkus.datasource.jdbc.idle-timeout=PT30M

# Metrics and Observability (Enabled)
quarkus.micrometer.enabled=true
quarkus.micrometer.export.prometheus.enabled=true
quarkus.micrometer.export.prometheus.path=/metrics
```

## Key Implementation Notes

### Database

- All tables are new tables being created from scratch
- All table names use singular form for consistency
- The `csi` table stores comprehensive CSI metadata including security scanning requirements (SAST, DAST, AVA, CVM, PCI)
- The `source.csi_id` is a UUID foreign key referencing `csi.id`
- The `workflow.result` field should store exceptions in a structured JSON format, e.g., `{"exception": {"type": "...", "message": "...", "stackTrace": "..."}}`
- The `workflow.input` field should store all workflow parameters
- **CSI and Source tables are READ-ONLY** - DAOs should not expose save/delete methods
- **JDBI instead of JPA/Hibernate** - All data access uses SQL queries via JDBI DAOs
- **JSONB Handling** - Parse JSONB columns using JDBI row mappers and Jackson for serialization

### API Design

- All endpoints return snake_case JSON to match frontend expectations
- Workflow DTOs include denormalized fields (csi, componentName, buildId, repositoryUrl, branchName, gitCommitId) computed from relationships
- Pagination uses `page`, `pageSize`, `total`, `totalPages` format
- Filtering supports multiple query parameters with AND logic

### Security

- OIDC token validation via Quarkus OIDC extension
- Group-based authorization:
- Admin groups: full access to all CSIs
- VA group: full access to all CSIs
- CSI-specific groups: access only to workflows for their CSI
- Local profile bypasses OIDC for development
- Authorization filter applies to all REST endpoints

### Workflow Synchronization

- Kafka consumer triggers workflow tracking
- Polling interval configurable (default: 5 seconds)
- Stop polling when workflow reaches terminal state (COMPLETED, FAILED, CANCELLED, TIMED_OUT)
- Store workflow data, activities, and exceptions in database

### Temporal Integration

- Extract workflow input from execution history
- Parse activity events to get status and results
- Extract exceptions from failed workflows
- Handle Temporal namespace (configurable, default: citi)

## Suggested Additions Summary

The following components have been added to enhance the plan:

1. **CORS Configuration** - Required for frontend-backend communication in production
2. **Health Checks** - Database, Kafka, and Temporal connectivity monitoring
3. **API Documentation** - OpenAPI/Swagger for API documentation
4. **Workflow ID Parsing** - Service to parse workflow_id format and extract components
5. **Source/CSI Lookup** - Service to handle read-only Source and CSI lookups
6. **Request Creation Logic** - Service to create Request entities from Kafka messages