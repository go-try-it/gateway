# Dynamic API Service

A Java Spring Boot application that dynamically defines and implements API endpoints through configuration stored in a database.

## Features

### Core Capabilities
- **Dynamic Endpoint Definition**: Define API endpoints at runtime via database configuration
- **Multiple Root Contexts**: Support for multiple API contexts with independent version control (e.g., `/api/v1`, `/api/v2`)
- **HTTP Method Support**: GET, POST, PUT, DELETE, PATCH, HEAD, OPTIONS
- **Parameter Types**: Path parameters, query parameters, HTTP headers, and request body fields
- **Regex Validation**: Configurable regex-based validation for all parameter types
- **Upstream Service Mapping**: Forward requests to upstream services with two modes:
  - **Proxy Pass-Through**: Direct forwarding without transformation
  - **Schema Transformation**: Support for request/response mapping between APIs (framework in place for future implementation)

### Database Schema
The application uses MongoDB document store to store endpoint configurations:
- `ApiContext`: Root context documents with embedded endpoints and version control
- `EndpointConfig`: Endpoint definitions embedded within contexts (path, method, upstream mapping)
- `PathParameter`: Path variable definitions with validation (embedded in endpoints)
- `QueryParameter`: Query string parameter definitions with validation (embedded in endpoints)
- `HeaderConfig`: HTTP header requirements with validation (embedded in endpoints)
- `BodyFieldConfig`: JSON body field definitions with validation (embedded in endpoints)

The document-based structure provides natural support for nested configurations and schema flexibility.

## Technology Stack
- Java 17
- Spring Boot 3.1.5
- Spring Data MongoDB
- Embedded MongoDB (for testing and local development)
- Lombok
- Jackson (JSON processing)
- Swagger Parser (for OAS import/export)
- Maven

## Getting Started

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Build and Run
```bash
# Build the project
mvn clean package

# Run the application
java -jar target/dynamic-api-service-1.0-SNAPSHOT.jar
```

The application will start on port 8080. Embedded MongoDB will start automatically on port 27017.

### MongoDB Setup

For local development, the application uses embedded MongoDB which starts automatically. For production deployment, configure external MongoDB in `application.properties`:

```properties
spring.data.mongodb.host=your-mongodb-host
spring.data.mongodb.port=27017
spring.data.mongodb.database=dynamicapi
```

## Sample Endpoints

The application initializes with 5 sample endpoints:

### 1. Get User by ID (Local Endpoint)
- **Path**: `GET /api/v1/users/{userId}`
- **Validation**: userId must be numeric
- **Query Params**: `includeDetails` (optional, true/false)

```bash
curl -X GET "http://localhost:8080/api/v1/users/123?includeDetails=true"
```

### 2. Create User (Local Endpoint)
- **Path**: `POST /api/v1/users`
- **Required Headers**: `Content-Type: application/json`
- **Required Body Fields**:
  - `email` (must match email regex)
  - `name` (2-50 characters, letters and spaces only)

```bash
curl -X POST http://localhost:8080/api/v1/users \
  -H "Content-Type: application/json" \
  -d '{"email": "test@example.com", "name": "Test User"}'
```

### 3. Search Products (Local Endpoint - v2 Context)
- **Path**: `GET /api/v2/products/search`
- **Query Params**: 
  - `q` (required, 3-100 characters)
  - `limit` (optional, 1-100, default: 10)

```bash
curl -X GET "http://localhost:8080/api/v2/products/search?q=electronics&limit=10"
```

### 4. Proxy Todos (Upstream Pass-Through)
- **Path**: `GET /api/v1/proxy/todos/{id}`
- **Upstream**: `https://jsonplaceholder.typicode.com/todos/{id}`
- **Mode**: Proxy pass-through (no transformation)
- **Validation**: id must be numeric

```bash
curl -X GET http://localhost:8080/api/v1/proxy/todos/1
```

### 5. Get Post (Upstream with Transformation Framework)
- **Path**: `GET /api/v2/posts/{postId}`
- **Upstream**: `https://jsonplaceholder.typicode.com/posts/{postId}`
- **Mode**: Transformation (scripts are placeholders for future implementation)
- **Validation**: postId must be numeric

```bash
curl -X GET http://localhost:8080/api/v2/posts/1
```

## Testing Validation

### Test Invalid Path Parameter
```bash
curl -X GET http://localhost:8080/api/v1/users/abc
# Response: {"errors":["User ID must be a positive number"]}
```

### Test Invalid Email and Name
```bash
curl -X POST http://localhost:8080/api/v1/users \
  -H "Content-Type: application/json" \
  -d '{"email": "invalid-email", "name": "A"}'
# Response: {"errors":["Invalid email format","Name must be 2-50 characters and contain only letters and spaces"]}
```

### Test Short Search Query
```bash
curl -X GET "http://localhost:8080/api/v2/products/search?q=ab"
# Response: {"errors":["Search query must be 3-100 characters"]}
```

## Architecture

### Dynamic Endpoint Handling
The `DynamicRequestHandler` controller uses a catch-all route (`/**`) to intercept all requests. It then:
1. Matches the request path and method against configured endpoints in the database
2. Extracts path variables, query parameters, headers, and body
3. Validates all parameters against configured regex patterns
4. Either forwards to an upstream service or handles locally based on configuration

### Upstream Service Mapping
Endpoints can be configured to forward requests to upstream services:
- **Proxy Pass-Through** (`proxyPassThrough=true`): Forwards request as-is to upstream
- **Schema Transformation** (`proxyPassThrough=false`): Allows for request/response mapping via scripts (framework in place)

The `requestMappingScript` and `responseMappingScript` fields are placeholders for future transformation logic implementation (e.g., JavaScript, JSONPath, or other transformation engines).

### Header Case-Insensitivity
HTTP headers are normalized to lowercase internally to ensure case-insensitive matching, as per HTTP specification.

## Configuration Import/Export

### JSON Configuration Export/Import

Export all endpoint configurations as JSON:
```bash
curl http://localhost:8080/api/admin/config/export > config.json
```

Import configurations from JSON:
```bash
curl -X POST http://localhost:8080/api/admin/config/import \
  -H "Content-Type: application/json" \
  -d @config.json
```

**Note**: Import replaces existing contexts with matching `contextPath`.

### OpenAPI Specification (OAS) Export/Import

Export a context as OpenAPI 3.0.1 specification:
```bash
# Get context ID from exported config or MongoDB
curl "http://localhost:8080/api/admin/oas/export/{contextId}" > openapi.json
```

Import from OpenAPI specification to create a new context:
```bash
curl -X POST "http://localhost:8080/api/admin/oas/import?contextPath=/api/v3" \
  -H "Content-Type: application/json" \
  -d @openapi.json
```

Example OpenAPI import file:
```json
{
  "openapi": "3.0.1",
  "info": {
    "title": "My API",
    "version": "1.0.0"
  },
  "paths": {
    "/orders/{orderId}": {
      "get": {
        "summary": "Get order by ID",
        "parameters": [
          {
            "name": "orderId",
            "in": "path",
            "required": true,
            "schema": {
              "type": "string",
              "pattern": "^ORD-[0-9]+$"
            }
          }
        ]
      }
    }
  }
}
```

### Admin API Endpoints

- `GET /api/admin/config/export` - Export all configurations as JSON
- `POST /api/admin/config/import` - Import configurations from JSON
- `GET /api/admin/oas/export/{contextId}` - Export context as OpenAPI spec
- `POST /api/admin/oas/import?contextPath={path}` - Import from OpenAPI spec

## Future Enhancements

1. **UI for Configuration**: Build a web interface to manage endpoint configurations
2. **Schema Transformation Engine**: Implement JavaScript/JSONPath transformation for request/response mapping
3. **Authentication/Authorization**: Add security layer for endpoints and admin API
4. **Rate Limiting**: Add configurable rate limiting per endpoint
5. **Metrics and Monitoring**: Add endpoint usage metrics and monitoring
6. **Advanced OAS Features**: Support for request/response bodies, authentication schemes in OAS import
7. **Webhook Support**: Add webhook configuration for async operations
8. **Version Migration**: Add tools for migrating between configuration versions

## Project Structure

```
src/main/java/com/dynamicapi/
├── DynamicApiApplication.java         # Main application entry point
├── config/
│   └── DataInitializer.java          # Sample data initialization
├── controller/
│   └── AdminController.java          # Admin API for import/export
├── model/
│   ├── ApiContext.java               # API context document (MongoDB)
│   ├── EndpointConfig.java           # Endpoint POJO (embedded in context)
│   ├── PathParameter.java            # Path parameter POJO
│   ├── QueryParameter.java           # Query parameter POJO
│   ├── HeaderConfig.java             # Header configuration POJO
│   └── BodyFieldConfig.java          # Body field configuration POJO
├── repository/
│   └── ApiContextRepository.java     # MongoDB repository for contexts
└── service/
    ├── ConfigImportExportService.java # JSON import/export service
    ├── OasImportExportService.java    # OAS import/export service
    ├── DynamicEndpointService.java    # Endpoint registration service
    └── DynamicRequestHandler.java     # Request handling controller
```

## License

This is a proof-of-concept project for demonstration purposes.
