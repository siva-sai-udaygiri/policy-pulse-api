# Policy Pulse API — Policy Service

Policy Pulse API is the core insurance policy management microservice within the Policy Pulse platform. Built using Java and Spring Boot, it provides RESTful APIs for managing insurance policies, policyholder information, premium amounts, and policy documents.

The service integrates with PostgreSQL for relational data persistence, Amazon S3 for document storage, and Apache Kafka for asynchronous event-driven communication.

Policy Pulse consists of four independently maintained backend microservices and a React frontend.

## Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Java 21 |
| Backend Framework | Spring Boot 3.4.2 |
| REST APIs | Spring Web |
| ORM | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Database Migration | Flyway |
| Event-Driven Messaging | Apache Kafka |
| Cloud Storage | Amazon S3 |
| AWS Integration | AWS SDK v2 |
| Input Validation | Jakarta Bean Validation |
| Testing | JUnit, Mockito, Testcontainers |
| Build Tool | Maven |
| Version Control | Git, GitHub |

### Platform-Level Technologies

The wider Policy Pulse platform also incorporates:

- React, TypeScript and Vite
- GraphQL
- gRPC and Protocol Buffers
- Spring Security, Keycloak, OAuth2 and JWT
- Stripe payment integration
- Transactional Outbox Pattern
- Docker and Nginx
- GitHub Actions

## Overall System Architecture

```mermaid
flowchart TD
    U[User] --> UI[React TypeScript UI]
    UI --> G[Vite Proxy / Nginx]

    G -->|REST| P[Policy Service]
    G -->|GraphQL| C[Customer Service]
    G -->|REST| B[Billing Service]
    G -->|REST| N[Notification Service]

    P --> PDB[(Policy Database)]
    C --> CDB[(Customer Database)]
    B --> BDB[(Billing Database)]
    N --> NDB[(Notification Database)]

    P --> S3[Amazon S3]

    B -->|Payment Requests| S[Stripe]
    S -->|Webhooks| B

    P -->|Document Events| K[Apache Kafka]
    B -->|Billing Events| K
    K -->|Consume Billing Events| N

    C -->|REST| P
    N -->|GraphQL| C

    GC[gRPC Client / grpcurl] -->|gRPC| N
```

The platform follows a distributed microservices architecture in which each backend service maintains its own business responsibilities, application configuration, database responsibilities, and independent source repository.

## Policy Service Internal Architecture

```mermaid
flowchart TD
    Client[React UI / API Client] --> Controller[REST Controller]
    Controller --> Service[Business Logic Layer]
    Service --> Repository[Spring Data JPA Repository]
    Repository --> Hibernate[Hibernate ORM]
    Hibernate --> DB[(PostgreSQL)]

    Service --> Storage[Document Storage Integration]
    Storage --> S3[Amazon S3]

    Service --> Producer[Kafka Producer]
    Producer --> Kafka[Apache Kafka]
```

### Application Layers

| Layer | Responsibility |
|---|---|
| Controller | Handles incoming HTTP requests and responses |
| Service | Implements insurance policy business logic |
| Repository | Performs database operations |
| Domain | Represents persistent business entities |
| DTO | Transfers data between application layers |
| Configuration | Manages application and integration settings |
| Storage Integration | Handles policy documents |
| Messaging | Publishes asynchronous events |

This layered architecture separates business logic, persistence, HTTP communication, and external service integrations.

## Core Features

### Insurance Policy Management

- Create insurance policies.
- Retrieve individual policy records.
- Update existing policy information.
- Delete insurance policies.
- Search and filter policies by status.
- Retrieve paginated policy records.
- Manage policyholder information.
- Maintain insurance premium amounts.
- Track creation and modification timestamps.

### Document Management

- Upload insurance policy documents.
- Download previously uploaded documents.
- Store document files in Amazon S3.
- Associate stored documents with policy records.
- Persist document references in PostgreSQL.
- Support multipart file uploads.

### Database Management

- Relational data persistence using PostgreSQL.
- Object-relational mapping through Hibernate.
- Repository-based data access using Spring Data JPA.
- Version-controlled database schema migrations using Flyway.
- Request validation using Jakarta Bean Validation.

### Event-Driven Communication

- Publish document-upload events through Apache Kafka.
- Support asynchronous communication with downstream consumers.
- Enable loosely coupled integration with other application components.

## Policy Domain Model

| Field | Description |
|---|---|
| `id` | Internal policy identifier |
| `policyNumber` | Insurance policy reference number |
| `holderName` | Name of the policyholder |
| `status` | Current policy status |
| `premium` | Insurance premium amount |
| `documentKey` | Reference to the document stored in S3 |
| `createdAt` | Record creation timestamp |
| `updatedAt` | Record modification timestamp |

### Policy Status

- `ACTIVE`
- `PENDING`
- `EXPIRED`

## REST API Endpoints

Base URL: `http://localhost:8080`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/policies` | Create an insurance policy |
| GET | `/api/policies` | Retrieve policies with pagination |
| GET | `/api/policies/{id}` | Retrieve a specific policy |
| PUT | `/api/policies/{id}` | Update an existing policy |
| DELETE | `/api/policies/{id}` | Delete a policy |
| GET | `/api/policies/search` | Search policies by status |
| POST | `/api/policies/{id}/document` | Upload a policy document |
| GET | `/api/policies/{id}/document` | Download a policy document |

## Sample API Requests

### Create a Policy

```http
POST /api/policies
Content-Type: application/json
```

```json
{
  "policyNumber": "POL1001",
  "holderName": "John Smith",
  "status": "ACTIVE",
  "premium": 750.00
}
```

### Retrieve Paginated Policies

```http
GET /api/policies?page=0&size=10
```

### Search Policies by Status

```http
GET /api/policies/search?status=ACTIVE&page=0&size=10
```

### Retrieve a Specific Policy

```http
GET /api/policies/1
```

### Upload a Policy Document

```http
POST /api/policies/1/document
Content-Type: multipart/form-data
```

Multipart field: `file`

### Download a Policy Document

```http
GET /api/policies/1/document
```

## Document Storage and Kafka Event Flow

```mermaid
sequenceDiagram
    participant UI as React UI
    participant P as Policy Service
    participant S3 as Amazon S3
    participant DB as PostgreSQL
    participant K as Kafka

    UI->>P: Upload policy document
    P->>S3: Store document
    S3-->>P: Return storage result
    P->>DB: Persist document reference
    P->>K: Publish document-upload event
    P-->>UI: Return API response
```

Document binaries are stored in Amazon S3, while PostgreSQL maintains the associated policy data and document references.

Kafka provides asynchronous integration opportunities for downstream document-processing, reporting, notification, and auditing components.

## Microservices Communication

The Policy Pulse platform uses different communication mechanisms based on business and technical requirements.

| Source | Destination | Communication |
|---|---|---|
| React UI | Policy Service | REST |
| React UI | Customer Service | GraphQL |
| React UI | Billing Service | REST |
| React UI | Notification Service | REST |
| Customer Service | Policy Service | REST |
| Notification Service | Customer Service | GraphQL |
| Policy Service | Apache Kafka | Document events |
| Billing Service | Notification Service | Kafka |
| gRPC Client | Notification Service | gRPC |
| Billing Service | Stripe | HTTPS REST API |
| Stripe | Billing Service | Webhooks |
| Policy Service | Amazon S3 | AWS SDK |

### REST

Used for resource-oriented API communication, including policy management, payment operations, and notification retrieval.

### GraphQL

Used by Customer Service to expose customer information and notification preferences.

### Apache Kafka

Used for asynchronous event-driven communication between application components.

### gRPC

Notification Service exposes strongly typed gRPC operations using Protocol Buffers for notification submission and status retrieval.

The gRPC interface can be independently tested using `grpcurl`.

### Webhooks

Stripe uses asynchronous webhook notifications to communicate payment outcomes to Billing Service.

## Security Architecture

The locally developed Policy Pulse platform incorporates Keycloak and Spring Security for authentication, authorization, and secure service communication.

```mermaid
flowchart TD
    U[User] --> UI[React Application]
    UI <-->|Authentication| KC[Keycloak]
    UI -->|Bearer JWT| API[Protected Backend APIs]

    API --> SS[Spring Security]
    SS --> JWT[JWT Validation]
    JWT --> RBAC[Role-Based Authorization]

    S1[Backend Service] -->|OAuth2 Client Credentials| KC
    KC -->|Access Token| S1
    S1 -->|Authenticated Request| S2[Target Backend Service]
```

Platform security capabilities include:

- OAuth2 authentication.
- JWT token validation.
- Role-based access control.
- Protected backend endpoints.
- Service-to-service authentication.
- OAuth2 client credentials flow.
- Externalized application configuration.

Security availability depends on the repository version and application profile. The local development platform may contain security changes newer than the published Policy Service source.

## Billing and Notification Integration

```mermaid
flowchart LR
    UI[React UI] -->|REST| B[Billing Service]
    B <-->|Payment API / Webhooks| S[Stripe]
    B --> DB[(Billing Database)]
    B --> O[Transactional Outbox]
    O --> K[Apache Kafka]
    K --> N[Notification Service]
    N -->|GraphQL| C[Customer Service]
    N --> NDB[(Notification Database)]
    GC[gRPC Client] -->|gRPC| N
```

The Billing Service supports premium payment processing, payment reconciliation, retries, and asynchronous payment-event publishing.

The Notification Service consumes billing events and manages notification delivery independently.

These responsibilities are implemented in their respective microservices rather than inside the Policy Service.

## Getting Started

### Prerequisites

- Java Development Kit 21
- Maven or Maven Wrapper
- PostgreSQL
- Apache Kafka
- Amazon S3 configuration
- Git
- Docker for container-based testing

### Clone the Repository

```bash
git clone https://github.com/siva-sai-udaygiri/policy-pulse-api.git

cd policy-pulse-api
```

### Database Setup

Create the PostgreSQL database:

```sql
CREATE DATABASE policypulse;
```

Configure the database connection in `src/main/resources/application.yml` or through environment-specific configuration.

Flyway manages database schema migrations during application startup.

### Application Configuration

Configure the following dependencies before running the service:

| Configuration | Example |
|---|---|
| Application Port | `8080` |
| PostgreSQL Host | `localhost` |
| PostgreSQL Port | `5432` |
| Database Name | `policypulse` |
| Kafka Bootstrap Server | `localhost:9092` |
| AWS Region | `us-east-1` |
| S3 Bucket | Environment-specific bucket |

Refer to `application.yml` for the exact property names and active configuration.

Never commit production credentials, AWS secret access keys, database passwords, or OAuth2 client secrets.

### Run on Windows

```powershell
.\mvnw.cmd spring-boot:run
```

### Run on Linux or macOS

```bash
./mvnw spring-boot:run
```

The application is available at:

http://localhost:8080

## Testing and Verification

The project includes Maven testing dependencies for unit and integration testing.

| Technology | Purpose |
|---|---|
| JUnit | Automated Java testing |
| Mockito | Mocking external dependencies |
| Spring Boot Test | Application integration testing |
| MockMvc | REST API testing where configured |
| Testcontainers | Container-based integration testing |
| Postman | Manual REST API verification |

### Run Tests

```bash
mvn test
```

### Build the Application

```bash
mvn clean package
```

### Run Build Verification

```bash
mvn clean verify
```

Integration tests may require Docker and the appropriate external service configuration.

## Engineering Highlights

- Microservices architecture.
- Layered Spring Boot application design.
- RESTful API development.
- Separation of concerns.
- Spring Data JPA and Hibernate persistence.
- Pagination and filtering.
- Request validation.
- Relational database schema management.
- Cloud-based document storage.
- Event-driven communication.
- Externalized configuration.
- Independent microservice version control.
- Automated testing and regression verification.

## Related Microservices

| Component | Responsibility | Repository |
|---|---|---|
| Policy Service | Insurance policy and document management | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-api) |
| Customer Service | Customer management, GraphQL and preferences | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-customer-service) |
| Billing Service | Stripe payments, reconciliation and transactional outbox | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-billing-service) |
| Notification Service | Kafka, gRPC, notification delivery and retries | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-notification-service) |
| React UI | Centralized insurance management interface | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-ui) |

## Production Readiness Considerations

Additional production verification should cover:

- End-to-end authentication and authorization.
- Secure credential management.
- API documentation and standardized error responses.
- Distributed tracing, logging and monitoring.
- Dependency and container vulnerability remediation.
- Performance and concurrency testing.
- Resilience and failure recovery.
- Automated infrastructure deployment.
- Database backup and disaster recovery.

## Project Objective

Policy Pulse demonstrates full-stack software engineering through a distributed insurance management platform incorporating microservices architecture, REST APIs, GraphQL, gRPC, Apache Kafka, Spring Boot, React, PostgreSQL, cloud storage, payment integration, security, and automated testing.

The project is maintained for hands-on software engineering practice and portfolio development.
