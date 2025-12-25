# Test Port Configuration

This document explains how to configure the port used by Quarkus test containers.

## Default Behavior

By default, Quarkus integration tests (`@QuarkusIntegrationTest`) use port **8080**. This can conflict with:
- A running Quarkus dev server
- Other services using port 8080
- Multiple test runs in parallel

## Configuration Options

### Option 1: Using `application-test.properties` (Recommended)

The file `backend/main/resources/application-test.properties` is automatically loaded during tests and configures:

```properties
quarkus.http.test-port=8888
```

This sets the test port to **8888** (or any port you prefer).

### Option 2: Using System Properties

You can override the test port when running tests:

```bash
# Set test port to 8888
mvn test -Dquarkus.http.test-port=8888

# Or use a random port (0 = random available port)
mvn test -Dquarkus.http.test-port=0
```

### Option 3: Using Environment Variables

```bash
export QUARKUS_HTTP_TEST_PORT=8888
mvn test
```

### Option 4: Random Port (Automatic)

To use a random available port, set:

```properties
quarkus.http.test-port=0
```

This is useful when running tests in parallel or CI/CD environments.

## Current Configuration

The current test configuration uses port **8888** as defined in:
- `backend/main/resources/application-test.properties`

## Port Selection Guide

| Port | Usage | Notes |
|------|-------|-------|
| 8080 | Default Quarkus test port | May conflict with dev server |
| 8085 | Production/dev server | Used by `application.properties` |
| 8888 | Test port (current) | Recommended for tests |
| 0 | Random port | Best for parallel test execution |

## Running Tests

### Standard Test Run
```bash
cd backend
mvn test
```

### With Custom Port
```bash
cd backend
mvn test -Dquarkus.http.test-port=9999
```

### Integration Tests Only
```bash
cd backend
mvn verify  # Runs integration tests via failsafe plugin
```

## Troubleshooting

### Port Already in Use

If you get a "port already in use" error:

1. **Check what's using the port:**
   ```bash
   lsof -i :8888
   ```

2. **Kill the process or use a different port:**
   ```bash
   mvn test -Dquarkus.http.test-port=9999
   ```

3. **Use random port:**
   ```bash
   mvn test -Dquarkus.http.test-port=0
   ```

### Tests Still Using Port 8080

If tests are still using 8080:

1. Verify `application-test.properties` exists and has the correct configuration
2. Check that the file is in `src/main/resources/` (or `main/resources/` depending on your structure)
3. Ensure the property name is exactly `quarkus.http.test-port`
4. Try running with explicit system property: `mvn test -Dquarkus.http.test-port=8888`

## Example Test Class

```java
@QuarkusIntegrationTest
class WorkflowResourceIT {
    
    @Test
    void testGetWorkflows() {
        // RestAssured will automatically use the configured test port
        given()
            .when().get("/workflows")
            .then()
            .statusCode(200);
    }
}
```

RestAssured will automatically use the port configured in `application-test.properties` or via system properties.

