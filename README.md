# Task Management System

A backend application for managing tasks, users, roles, and task audit history. The application exposes its core business functionality through three APIs: **REST, GraphQL, and gRPC**.

It uses PostgreSQL for relational data, MongoDB for audit records, Redis for caching, and RabbitMQ for asynchronous task-event processing. Prometheus and Grafana provide application monitoring and metrics visualization.

## Table of Contents

- [Features](#features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Requirements](#requirements)
- [Project Structure](#project-structure)
- [Configuration](#configuration)
- [Running the Application](#running-the-application)
- [Running Locally from IntelliJ IDEA](#running-locally-from-intellij-idea)
- [Running using docker compose](#running-using-docker-compose)
- [Stopping and Restarting](#stopping-and-restarting)
- [Rebuilding the Project](#rebuilding-the-project)
- [Running Tests](#running-tests)
- [Default Users](#default-users)
- [Authentication and Authorization](#authentication-and-authorization)
- [REST API](#rest-api)
- [GraphQL API](#graphql-api)
- [gRPC API](#grpc-api)
- [Swagger and OpenAPI](#swagger-and-openapi)
- [Prometheus and Grafana](#prometheus-and-grafana)
- [Task Statuses and Sorting](#task-statuses-and-sorting)
- [Error Handling](#error-handling)
- [Useful Docker Commands](#useful-docker-commands)
- [Security Notes](#security-notes)

## Features

- User registration and authentication.
- JWT-based stateless authentication.
- Role-based access control (`ROLE_ADMIN` and `ROLE_USER`).
- Task creation, updating, deletion, searching, pagination, and sorting.
- Task assignment to executors.
- Access restrictions based on user roles and task ownership.
- Task audit history.
- Asynchronous task-event processing through RabbitMQ.
- Transactional outbox pattern for reliable event publishing.
- Retry and dead-letter queues for failed message processing.
- Redis caching.
- PostgreSQL persistence with Liquibase database migrations.
- MongoDB storage for task audit records.
- REST API with Swagger/OpenAPI documentation.
- GraphQL API with GraphiQL interface.
- gRPC API with Protocol Buffers and server reflection.
- Application monitoring with Spring Boot Actuator and Micrometer.
- Prometheus metrics collection.
- Grafana dashboards.
- Docker Compose environment for the application and infrastructure.
- Separate Docker-based test environment.

## Technology Stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.6 |
| Build Tool | Maven |
| REST API | Spring Web |
| API Documentation | Springdoc OpenAPI / Swagger UI |
| GraphQL | Spring for GraphQL |
| gRPC | gRPC Java |
| Serialization | Protocol Buffers |
| Security | Spring Security, JWT |
| Relational Database | PostgreSQL 17 |
| ORM | Spring Data JPA, Hibernate |
| Database Migrations | Liquibase |
| Audit Database | MongoDB 8 |
| Caching | Redis 7 |
| Message Broker | RabbitMQ 4 |
| Object Mapping | MapStruct |
| Monitoring | Spring Boot Actuator, Micrometer |
| Metrics Collection | Prometheus |
| Visualization | Grafana |
| Testing | JUnit, Mockito, Spring Boot Test |
| Containerization | Docker, Docker Compose |

## Architecture

The application follows a layered architecture consisting of controllers, services, repositories, DTOs, entities, mappers, security components, and configuration classes.

### Main Components

- **REST Controllers** — expose HTTP endpoints.
- **GraphQL Controllers** — handle GraphQL queries and mutations.
- **gRPC Services** — expose remote procedure calls through Protocol Buffers.
- **Service Layer** — contains business logic and authorization checks.
- **Repositories** — provide access to PostgreSQL and MongoDB.
- **PostgreSQL** — stores users, tasks, and transactional outbox records.
- **MongoDB** — stores task audit records.
- **Redis** — stores application caches.
- **RabbitMQ** — transports asynchronous task events.
- **Outbox Processor** — publishes pending events to RabbitMQ.
- **Prometheus** — collects application metrics.
- **Grafana** — visualizes collected metrics.

### Task Event Processing

Task operations generate events that are published through the transactional outbox infrastructure.

Supported event types:

- `CREATED`
- `UPDATED`
- `STATUS_UPDATED`
- `DELETED`

RabbitMQ configuration includes:

**Exchange:**

- `tasks.exchange`

**Queues:**

- `tasks.events`
- `tasks.events.dlq`
- `tasks.events.retry`

**Routing keys:**

- `service.created`
- `service.updated`
- `service.status_updated`
- `service.deleted`
- `service.dead`

## Requirements

To run the application using Docker Compose:

- Docker Desktop or Docker Engine.
- Docker Compose v2.
- Available local ports:

| Port | Service |
|---|---|
| 8080 | Spring Boot REST / GraphQL / Actuator |
| 9090 | gRPC |
| 5432 | PostgreSQL |
| 27017 | MongoDB |
| 6379 | Redis |
| 5672 | RabbitMQ AMQP |
| 15672 | RabbitMQ Management |
| 9091 | Prometheus |
| 3000 | Grafana |

For local development without Docker:

- JDK 21.
- Maven.

## Project Structure

```text
task-manager-api-spring-boot-rest-graphql-grpc/
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── prometheus/
│   └── prometheus.yml
└── src/
    ├── main/
    │   ├── java/com/example/tasks/
    │   │   ├── config/
    │   │   ├── controller/
    │   │   │   ├── rest/
    │   │   │   ├── graphql/
    │   │   │   └── grpc/
    │   │   ├── dto/
    │   │   ├── entity/
    │   │   ├── enums/
    │   │   ├── events/
    │   │   ├── exceptions/
    │   │   ├── mapper/
    │   │   ├── outbox/
    │   │   ├── repository/
    │   │   ├── service/
    │   │   ├── swagger/
    │   │   └── util/
    │   ├── proto/
    │   └── resources/
    │       ├── db/changelog/
    │       ├── graphql/
    │       └── application.yml
    └── test/
```

## Configuration

The main application configuration is located at:

src/main/resources/application.yml


### Local Configuration

When running the application outside Docker, the default configuration uses:

| Component | Address / Setting |
|---|---|
| Application | `localhost:8080` |
| gRPC | `localhost:9090` |
| PostgreSQL | `localhost:5432` |
| PostgreSQL Database | `taskdb` |
| PostgreSQL Username | `test` |
| PostgreSQL Password | `test` |
| MongoDB | `localhost:27017` |
| MongoDB Database | `taskaudit` |
| Redis | `localhost:6379` |
| RabbitMQ | `localhost:5672` |
| RabbitMQ Management | `http://localhost:15672` |

### Docker Configuration

Docker Compose overrides the application connection settings.

| Component | Docker Configuration |
|---|---|
| PostgreSQL Database | `tasksdb` |
| PostgreSQL Username | `tasks` |
| PostgreSQL Password | `tasks` |
| MongoDB Database | `taskaudit` |
| MongoDB Host | `mongodb` |
| Redis Host | `redis` |
| RabbitMQ Host | `rabbitmq` |

**Important:** Inside Docker containers, use Compose service names instead of `localhost` when connecting to other containers.

### Environment Variables

Grafana reads its administrator password from:

GRAFANA_ADMIN_PASSWORD

Create a `.env` file next to `docker-compose.yml`:

```dotenv
GRAFANA_ADMIN_PASSWORD=ChangeThisPassword123!
```

Do not commit `.env` files or production secrets to Git.

The configured JWT lifetime is 3,600,000 milliseconds (one hour). Replace the development JWT secret with a securely generated secret before deploying outside a local development environment.

## Running the Application

Run all commands from the project root directory.

### Running Locally from IntelliJ IDEA

The application can be started directly from IntelliJ IDEA using its Spring Boot main class, without running the application container in Docker.

In this mode, Docker is used only to run the infrastructure services required by the application.

#### 1. Start Docker Infrastructure Containers

Open a terminal in the project root directory and run:

```bash
docker compose up -d postgres mongodb redis rabbitmq
```

The following containers must be running:

| Container | Purpose | Port |
|---|---|---|
| `postgres` | Relational database | `5432` |
| `mongodb` | Task audit storage | `27017` |
| `redis` | Application caching | `6379` |
| `rabbitmq` | Asynchronous messaging | `5672` |

Check their status:

```bash
docker compose ps
```

All four infrastructure containers should be running before starting the application.

**Important:** Do not start the `task-management-system` container when running the application from IntelliJ IDEA. Both instances would attempt to use ports `8080` and `9090`.

Prometheus and Grafana are optional monitoring services. They are not required to start the application.

#### 2. Configure the JDK

Open the project in IntelliJ IDEA.

Make sure that JDK 21 is selected:

1. Open **File → Project Structure → Project**.
2. Set **SDK** to JDK 21.
3. Set **Language level** to 21.
4. Click **Apply** and **OK**.

Also verify that the Maven runner uses JDK 21:

1. Open **File → Settings → Build, Execution, Deployment → Build Tools → Maven → Runner**.
2. Set **JRE** to JDK 21.

#### 3. Synchronize Maven Dependencies

After opening the project or modifying `pom.xml`, synchronize Maven dependencies.

There are several ways to do this:

**Option 1 — Maven Tool Window**

1. Open **View → Tool Windows → Maven**.
2. Click **Reload All Maven Projects** (the refresh icon).

**Option 2 — pom.xml**

1. Right-click `pom.xml`.
2. Select **Maven → Reload Project**.

IntelliJ IDEA will reload the Maven configuration, resolve dependencies, and update the project structure.

Wait until the synchronization process finishes.

#### 4. Build the Project

Open the Maven Tool Window and expand:

```bash
mvn clean compile
```

To build the application and execute tests:

```bash
mvn clean package
```

To build the application without executing tests:

```bash
mvn clean package -DskipTests
```

**Note:** `-DskipTests` skips test execution but does not skip test compilation.

#### 5. Run the Spring Boot Main Class

Locate the main application class:

```text
src/main/java/com/example/tasks/TaskManagementApplication.java
```

The class is annotated with `@SpringBootApplication`.

To start the application:

1. Open `TaskManagementApplication.java`.
2. Find the `main` method.
3. Click the green Run icon next to the class or the `main` method.
4. Select **Run 'TaskManagementApplication'**.

Alternatively, right-click the main class and select **Run 'TaskManagementApplication'**.

The application will start using the local configuration from:

```text
src/main/resources/application.yml
```

#### 6. Verify the Application

After successful startup, check the application:

```text
http://localhost:8080/actuator/health
```

Other available interfaces:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- GraphQL: `http://localhost:8080/graphql`
- GraphiQL: `http://localhost:8080/graphiql`
- Prometheus metrics: `http://localhost:8080/actuator/prometheus`
- gRPC: `localhost:9090`

#### 7. Stop the Application

Click the red **Stop** button in IntelliJ IDEA.

The Docker infrastructure containers can remain running while you continue development.

To stop the infrastructure when it is no longer needed:

```bash
docker compose stop postgres mongodb redis rabbitmq
```

To start them again:

```bash
docker compose start postgres mongodb redis rabbitmq
```

**Important:** When running locally from IntelliJ IDEA, use `localhost` connection addresses from `application.yml`. Docker service names such as `postgres`, `mongodb`, `redis`, and `rabbitmq` are intended for communication between containers on the Docker Compose network.

### Running using docker compose

#### 1. Validate Docker Compose Configuration

```bash
docker compose config
```

#### 2. Build and Start the Application

```bash
docker compose up -d --build
```

This command builds the application image and starts the application and infrastructure services.

The `tests` service is excluded because it belongs to the `test` Compose profile.

#### 3. Check Container Status

```bash
docker compose ps
```

#### 4. View Application Logs

```bash
docker compose logs -f task-management-system
```

To view logs from all services:

```bash
docker compose logs -f
```

### Application URLs

| Service             | URL |
|---------------------|---|
| Application         | http://localhost:8080 |
| Swagger UI          | http://localhost:8080/swagger-ui/index.html |
| OpenAPI JSON        | http://localhost:8080/v3/api-docs |
| GraphiQL            | http://localhost:8080/graphiql |
| GraphQL             | http://localhost:8080/graphql |
| gRPC                | localhost:9090 | 
| gRPC UI             | grpcui -plaintext localhost:9090 | 
| RabbitMQ Management | http://localhost:15672 |
| Prometheus          | http://localhost:9091 |
| Grafana             | http://localhost:3000 |
| Actuator Health     | http://localhost:8080/actuator/health |
| Prometheus Metrics  | http://localhost:8080/actuator/prometheus |

## Stopping and Restarting

### Stop All Services

```bash
docker compose stop
```

Stops all running containers without removing them.

### Stop Only the Application

```bash
docker compose stop task-management-system
```

Infrastructure containers remain running.

### Start the Application Again

```bash
docker compose start task-management-system
```

### Start All Services Again

```bash
docker compose start
```

### Stop and Remove Containers

```bash
docker compose down
```

This removes containers and the Compose network but preserves named volumes.

**Warning:** Do not use `docker compose down -v` unless you intentionally want to delete persistent database and monitoring data.

## Rebuilding the Project

To rebuild the application image without using Docker build cache:

```bash
docker compose down
docker compose build --no-cache task-management-system
docker compose up -d --force-recreate
```

This rebuilds the application and recreates the containers while preserving named volumes.

For normal code changes, the following command is usually sufficient:

```bash
docker compose up -d --build
```

## Running Tests

The project provides a separate Docker Compose test service.

The test environment uses:

- A separate PostgreSQL database: `taskdb_test`.
- A separate MongoDB database: `taskaudit_test`.
- Redis database index `1`.
- The same RabbitMQ service as the main application.

### 1. Start Infrastructure Services

```bash
docker compose up -d postgres mongodb redis rabbitmq
```

Check that the services are healthy:

```bash
docker compose ps
```

### 2. Create the Test Database (Once)

Run this command only if `taskdb_test` does not already exist:

```bash
docker compose exec postgres psql -U tasks -d tasksdb -c "CREATE DATABASE taskdb_test OWNER tasks;"
```

### 3. Stop the Main Application

```bash
docker compose stop task-management-system
```

This prevents the main application and test execution from interfering with shared infrastructure, especially RabbitMQ.

### 4. Run Tests

```bash
docker compose --profile test run --rm tests
```

The test container executes:

```bash
mvn -B test
```

The container is removed after the tests finish. Maven dependencies are cached in the `maven_data` volume.

### 5. Start the Main Application Again

```bash
docker compose start task-management-system
```

### Troubleshooting Test Failures

To run tests with detailed Maven error output:

```bash
docker compose --profile test run --rm tests mvn -B test -e
```

To display full stack traces:

```bash
docker compose --profile test run --rm tests mvn -B test -DtrimStackTrace=false
```

**Important:** The test service has `SPRING_LIQUIBASE_DROP_FIRST=true`. Its database URL must remain pointed at `taskdb_test`, not the main `tasksdb` database.

## Default Users

The following five accounts are inserted by the Liquibase migration `004-insert-users.yaml` when the database is initialized with the `migrated` context.

| Name | Email / Login | Password | Role |
|---|---|---|---|
| Admin One | `admin1@example.com` | `Admin123!` | `ROLE_ADMIN` |
| Admin Two | `admin2@example.com` | `Admin456!` | `ROLE_ADMIN` |
| John Smith | `john@example.com` | `User123!` | `ROLE_USER` |
| Mike Brown | `mike@example.com` | `User456!` | `ROLE_USER` |
| David Wilson | `david@example.com` | `User789!` | `ROLE_USER` |


## Authentication and Authorization

The application uses stateless JWT authentication.

### Login

Endpoint:

```http
POST /api/users/login
Content-Type: application/json
```

Request:

```json
{
  "login": "admin1@example.com",
  "password": "Admin123!"
}
```

Example response:

```json
{
  "id": 1,
  "name": "Admin One",
  "email": "admin1@example.com",
  "role": "ROLE_ADMIN",
  "token": "<JWT_TOKEN>"
}
```

The generated ID depends on the database state.

### Using JWT

For protected REST endpoints, add the following HTTP header:

```http
Authorization: Bearer <JWT_TOKEN>
```

For GraphQL, use the same HTTP authorization header.

For gRPC, add the following metadata:

```text
authorization: Bearer <JWT_TOKEN>
```

### Roles

**ROLE_ADMIN**

- Manage users.
- Change user roles.
- Create, update, and delete tasks.
- View all tasks.
- View all audit records.
- Delete audit records.

**ROLE_USER**

- View tasks assigned to the current user.
- Search accessible tasks.
- Retrieve assigned tasks.
- Update the status of assigned tasks.
- View audit records for assigned tasks.

A regular user cannot access tasks assigned to another user.

Registration creates a regular `ROLE_USER` account. Clients cannot register themselves as administrators.

## REST API

Base URL:

```text
http://localhost:8080
```

Protected endpoints require:

```http
Authorization: Bearer <JWT_TOKEN>
```

### User Endpoints

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/users/register` | Register a user | Public |
| POST | `/api/users/login` | Authenticate and obtain JWT | Public |
| GET | `/api/users/{id}` | Get user by ID | Authenticated |
| GET | `/api/users/executors` | Get executors | Authenticated |
| PATCH | `/api/users/{userId}/role?newRole=ROLE_ADMIN` | Change user role | Admin |
| DELETE | `/api/users/{id}` | Delete user | Admin |

### Register a User

```http
POST /api/users/register
Content-Type: application/json
```

```json
{
  "name": "Jane Doe",
  "password": "Jane123!",
  "confirmPassword": "Jane123!",
  "email": "jane@example.com"
}
```

A newly registered user receives the `ROLE_USER` role.

### Login

```http
POST /api/users/login
Content-Type: application/json
```

```json
{
  "login": "admin1@example.com",
  "password": "Admin123!"
}
```

### Get User by ID

```http
GET /api/users/1
Authorization: Bearer <JWT_TOKEN>
```

### Get Executors

```http
GET /api/users/executors
Authorization: Bearer <JWT_TOKEN>
```

### Change User Role

```http
PATCH /api/users/3/role?newRole=ROLE_ADMIN
Authorization: Bearer <ADMIN_JWT_TOKEN>
```

Supported roles:

- `ROLE_ADMIN`
- `ROLE_USER`

### Delete User

```http
DELETE /api/users/3
Authorization: Bearer <ADMIN_JWT_TOKEN>
```

Successful response: `204 No Content`.

### Task Endpoints

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/tasks` | Create a task | Admin |
| GET | `/api/tasks` | Get tasks with pagination and sorting | Admin / User |
| POST | `/api/tasks/search` | Search tasks | Admin / User |
| GET | `/api/tasks/{id}` | Get task by ID | Admin / Assigned user |
| PUT | `/api/tasks` | Update a task | Admin |
| PATCH | `/api/tasks/status` | Update task status | Admin / Assigned user |
| DELETE | `/api/tasks/{id}` | Delete a task | Admin |

### Create a Task

```http
POST /api/tasks
Authorization: Bearer <ADMIN_JWT_TOKEN>
Content-Type: application/json
```

```json
{
  "title": "Implement authentication",
  "description": "Implement JWT authentication and authorization.",
  "executor": "john@example.com"
}
```

The `executor` field contains the executor's email address.

### Get All Accessible Tasks

```http
GET /api/tasks
Authorization: Bearer <JWT_TOKEN>
```

Optional query parameters:

- `page` — zero-based page number.
- `size` — page size.
- `sort` — sorting expression.

Example:

```http
GET /api/tasks?page=0&size=10&sort=createdAt,DESC
Authorization: Bearer <JWT_TOKEN>
```

The default sorting order is:

```text
createdAt,DESC
```

If pagination parameters are omitted, the service returns an unpaged result.

### Search Tasks

```http
POST /api/tasks/search?page=0&size=10&sort=createdAt,DESC
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json
```

Example:

```json
{
  "id": 1,
  "title": "authentication",
  "status": "IN_PROGRESS",
  "createdAt": "2026-12-",
  "lastModifiedAt": "2026-12-",
  "executor": "John"
}
```

All search fields are optional.

An empty request object can be used to retrieve all accessible tasks without additional search criteria:

```json
{}
```

### Get Task by ID

```http
GET /api/tasks/1
Authorization: Bearer <JWT_TOKEN>
```

Regular users can retrieve only tasks assigned to them.

### Update Task

```http
PUT /api/tasks
Authorization: Bearer <ADMIN_JWT_TOKEN>
Content-Type: application/json
```

```json
{
  "id": 1,
  "title": "Implement secure authentication",
  "description": "Complete JWT authentication and authorization.",
  "status": "IN_PROGRESS",
  "executor": "john@example.com"
}
```

### Update Task Status

```http
PATCH /api/tasks/status
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json
```

```json
{
  "id": 1,
  "status": "COMPLETED"
}
```

Regular users can update the status only of tasks assigned to them.

### Delete Task

```http
DELETE /api/tasks/1
Authorization: Bearer <ADMIN_JWT_TOKEN>
```

The endpoint returns a boolean result.

### Task Audit Endpoints

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/audits` | Get all audit records | Admin |
| GET | `/api/audits/tasks/{taskId}` | Get audit records for a task | Admin / Assigned user |
| DELETE | `/api/audits/tasks/{taskId}` | Delete audit records for a task | Admin |

### Get All Audit Records

```http
GET /api/audits
Authorization: Bearer <ADMIN_JWT_TOKEN>
```

### Get Audit Records by Task ID

```http
GET /api/audits/tasks/1
Authorization: Bearer <JWT_TOKEN>
```

Audit records are returned in descending `occurredAt` order.

### Delete Audit Records by Task ID

```http
DELETE /api/audits/tasks/1
Authorization: Bearer <ADMIN_JWT_TOKEN>
```

If no audit records exist for the specified task ID, the service raises an audit-not-found error.

## GraphQL API

GraphQL endpoint:

```text
http://localhost:8080/graphql
```

GraphiQL interface:

```text
http://localhost:8080/graphiql
```

For protected operations, provide:

```http
Authorization: Bearer <JWT_TOKEN>
```

### GraphQL Queries

#### Get All Tasks

```graphql
query {
  getAllTasks(page: 0, size: 10, sort: ["createdAt,DESC"]) {
    id
    title
    description
    status
    createdAt
    lastModifiedAt
    executor
  }
}
```

#### Search Tasks

```graphql
query {
  searchTasks(
    criteria: {
      title: "authentication"
      status: "IN_PROGRESS"
      executor: "John"
    }
    page: 0
    size: 10
    sort: ["createdAt,DESC"]
  ) {
    id
    title
    status
    executor
  }
}
```

#### Get Task by ID

```graphql
query {
  getTaskById(id: "1") {
    id
    title
    description
    status
    executor
  }
}
```

#### Get User by ID

```graphql
query {
  userById(id: "1") {
    id
    name
    email
    role
  }
}
```

#### Get Executors

```graphql
query {
  executors {
    id
    name
    email
    role
  }
}
```

#### Get All Audit Records

```graphql
query {
  getAllAudits {
    taskId
    action
    details
    occurredAt
  }
}
```

This operation is restricted to administrators.

#### Get Audit Records by Task ID

```graphql
query {
  getAuditsByTaskId(taskId: "1") {
    taskId
    action
    details
    occurredAt
  }
}
```

### GraphQL Mutations

#### Register User

```graphql
mutation {
  registerUser(input: {
    name: "Jane Doe"
    password: "Jane123!"
    confirmPassword: "Jane123!"
    email: "jane@example.com"
  }) {
    id
    name
    email
    role
    message
  }
}
```

#### Authenticate User

```graphql
mutation {
  authenticateUser(input: {
    login: "admin1@example.com"
    password: "Admin123!"
  }) {
    id
    name
    email
    role
    token
  }
}
```

#### Create Task

```graphql
mutation {
  createTask(input: {
    title: "Implement authentication"
    description: "Implement JWT authentication and authorization."
    executor: "john@example.com"
  }) {
    id
    title
    status
    executor
  }
}
```

#### Update Task

```graphql
mutation {
  updateTask(input: {
    id: "1"
    title: "Implement secure authentication"
    description: "Complete JWT authentication and authorization."
    status: "IN_PROGRESS"
    executor: "john@example.com"
  }) {
    id
    title
    status
    lastModifiedAt
  }
}
```

#### Update Task Status

```graphql
mutation {
  updateTaskStatus(input: {
    id: "1"
    status: "COMPLETED"
  }) {
    id
    title
    status
  }
}
```

#### Delete Task

```graphql
mutation {
  deleteTask(id: "1")
}
```

#### Change User Role

```graphql
mutation {
  changeUserRole(userId: "3", newRole: ROLE_ADMIN) {
    id
    name
    email
    role
  }
}
```

#### Delete User

```graphql
mutation {
  deleteUser(userId: "3")
}
```

#### Delete Audit Records by Task ID

```graphql
mutation {
  deleteAuditsByTaskId(taskId: "1")
}
```

**Implementation note:** The current GraphQL schema declares a `createAudit` mutation, but the uploaded source does not contain a matching `@MutationMapping` resolver. It is therefore not documented as an available operation.

The HTTP security configuration permits requests to `/graphql`, while authorization is enforced by service-level method annotations for protected operations. The current source does not apply the same explicit service-level role checks to every user-related GraphQL query. Review and add explicit authorization where required.

## gRPC API

The gRPC server listens on:

```text
localhost:9090
```

Protocol Buffer definitions are located in:

```text
src/main/proto/
```

Files:

- `common.proto`
- `user.proto`
- `task.proto`
- `audit.proto`

Server reflection is enabled.

### Open gRPC UI

Install `grpcui` and run:

```bash
grpcui -plaintext localhost:9090
```

The command prints the browser URL. Open the exact URL printed in your terminal. The local UI port may be dynamically assigned.

### Authentication

For protected gRPC methods, provide the following metadata:

```text
authorization: Bearer <JWT_TOKEN>
```

Use the JWT returned by `AuthenticateUser`.

### UserGrpcApi

| RPC Method | Request | Response | Description |
|---|---|---|---|
| `RegisterUser` | `UserRegisterRequest` | `UserRegisterReply` | Register a regular user |
| `AuthenticateUser` | `UserLoginRequest` | `UserLoginReply` | Authenticate and return JWT |
| `GetUserById` | `UserIdRequest` | `UserReply` | Get user by ID |
| `ChangeUserRole` | `ChangeUserRoleRequest` | `UserReply` | Change user role |
| `DeleteUser` | `UserIdRequest` | `common.OperationReply` | Delete user |
| `GetAllExecutors` | `common.EmptyRequest` | `UserListReply` | Get executors |

Example login request:

```json
{
  "login": "admin1@example.com",
  "password": "Admin123!"
}
```

Example registration request:

```json
{
  "name": "Jane Doe",
  "password": "Jane123!",
  "confirmPassword": "Jane123!",
  "email": "jane@example.com"
}
```

### TaskGrpcApi

| RPC Method | Request | Response | Description |
|---|---|---|---|
| `GetAllTasks` | `GetTasksRequest` | `TaskListReply` | Get accessible tasks |
| `SearchTasks` | `SearchTasksRequest` | `TaskListReply` | Search tasks |
| `GetTaskById` | `TaskIdRequest` | `TaskReply` | Get task by ID |
| `CreateTask` | `CreateTaskRequest` | `TaskReply` | Create task |
| `UpdateTask` | `UpdateTaskRequest` | `TaskReply` | Update task |
| `UpdateTaskStatus` | `UpdateTaskStatusRequest` | `TaskReply` | Update task status |
| `DeleteTask` | `TaskIdRequest` | `common.OperationReply` | Delete task |

Example create-task request:

```json
{
  "title": "Implement authentication",
  "description": "Implement JWT authentication and authorization.",
  "executor": "john@example.com"
}
```

Example status-update request:

```json
{
  "id": "1",
  "status": "COMPLETED"
}
```

Example get-all-tasks request:

```json
{
  "page": 0,
  "size": 10,
  "sort": ["createdAt,DESC"]
}
```

### AuditGrpcApi

| RPC Method | Request | Response | Description |
|---|---|---|---|
| `GetAllAudits` | `common.EmptyRequest` | `AuditListReply` | Get all audit records |
| `GetAuditsByTaskId` | `task.TaskIdRequest` | `AuditListReply` | Get audit records by task ID |
| `DeleteAuditsByTaskId` | `task.TaskIdRequest` | `common.OperationReply` | Delete audit records by task ID |

Example request:

```json
{
  "id": "1"
}
```

The current `AuditGrpcApi` definition does not declare a `CreateAudit` RPC.

## Swagger and OpenAPI

Swagger UI:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI JSON:

```text
http://localhost:8080/v3/api-docs
```

Swagger UI provides interactive REST API documentation.

Use the **Authorize** button to provide:

```text
Bearer <JWT_TOKEN>
```

when testing protected endpoints.

## Prometheus and Grafana

The application exposes Prometheus-format metrics through Spring Boot Actuator and Micrometer.

### URLs

| Component | URL |
|---|---|
| Application Prometheus Metrics | http://localhost:8080/actuator/prometheus |
| Actuator Health | http://localhost:8080/actuator/health |
| Prometheus UI | http://localhost:9091 |
| Prometheus Targets | http://localhost:9091/targets |
| Prometheus Query | http://localhost:9091/query |
| Grafana | http://localhost:3000 |

The uploaded `prometheus/prometheus.yml` currently scrapes `host.docker.internal:8080` at a 25-second interval. This is suitable for Docker Desktop configurations where Prometheus accesses the application through its host-published port. If the deployment network changes, update the scrape target to an address reachable from the Prometheus container.

### Configure Prometheus as a Grafana Data Source

1. Open Grafana:

   ```text
   http://localhost:3000
   ```

2. Sign in using the configured Grafana administrator credentials.
3. Open **Connections → Data sources**.
4. Click **Add data source**.
5. Select **Prometheus**.
6. Set the Prometheus server URL to:

   ```text
   http://prometheus:9090
   ```

7. Click **Save & test**.

Use `http://prometheus:9090` because Grafana and Prometheus communicate through the internal Docker Compose network.

### Change the Grafana Admin Password

Grafana administrator credentials are configured through environment variables in the `.env` file located in the project root directory:

```dotenv
GRAFANA_ADMIN_PASSWORD=YourNewStrongPassword
```

The Docker Compose configuration passes this variable to Grafana:

```yaml
environment:
  GF_SECURITY_ADMIN_USER: admin
  GF_SECURITY_ADMIN_PASSWORD: ${GRAFANA_ADMIN_PASSWORD}
```

**Important:** Changing `GRAFANA_ADMIN_PASSWORD` in `.env` does not automatically update the password of an existing Grafana administrator. Grafana stores user credentials in its persistent database, which is mounted through the `grafana_data` Docker volume.

Recreating the Grafana container does not reset the existing administrator password.

### Reset the Grafana Admin Password

If you cannot log in to Grafana, reset the administrator password using the Grafana CLI.

**1. Check that the Grafana container is running:**

```powershell
docker compose ps grafana
```

**2. Reset the administrator password:**

```powershell
docker compose exec grafana grafana cli admin reset-admin-password 'NewPassword123!'
```

If necessary, explicitly specify the Grafana home directory:

```powershell
docker compose exec grafana grafana cli --homepath "/usr/share/grafana" admin reset-admin-password "NewPassword123!"
```

If the command reports that the administrator account cannot be found, check the user ID and use the appropriate `--user-id` option supported by the installed Grafana CLI.

**3. Log in to Grafana:**

| Setting | Value |
|---|---|
| URL | `http://localhost:3000` |
| Username | `admin` |
| Password | The new password specified in the reset command |

**4. Verify the credentials using the Grafana API (optional):**

```powershell
curl.exe -i -u 'admin:NewPassword123!' http://localhost:3000/api/org
```

A successful response returns HTTP `200 OK`. An HTTP `401 Unauthorized` response indicates that the credentials were not accepted.

### Important Notes

- Updating `.env` alone does not change an existing Grafana administrator password.
- The `grafana_data` volume stores persistent Grafana data, including dashboards, settings, and user accounts.
- Resetting the administrator password through the Grafana CLI does not require deleting the volume.
- **Do not run `docker compose down -v` to reset the password.** This command removes named volumes and deletes persisted Grafana data.
- Keep `.env` out of source control and use a strong password.

### Create a Grafana Dashboard

1. Open **Dashboards**.
2. Click **New → New dashboard**.
3. Select **Add visualization**.
4. Choose the Prometheus data source.
5. Enter a PromQL query.
6. Click **Run queries**.
7. Select a visualization type, such as **Time series**.
8. Save the dashboard.

### Example PromQL Queries

HTTP server request count:

```promql
http_server_requests_seconds_count
```

JVM memory usage:

```promql
jvm_memory_used_bytes
```

Process CPU usage:

```promql
process_cpu_usage
```

JVM live threads:

```promql
jvm_threads_live_threads
```

Metric availability depends on the meters exposed by the running application and its Micrometer instrumentation.

## Task Statuses and Sorting

Supported task statuses:

- `NEW`
- `IN_PROGRESS`
- `SUSPENDED`
- `COMPLETED`

Default task sorting:

```text
createdAt,DESC
```

Supported sorting fields include:

- `id`
- `title`
- `status`
- `createdAt`
- `lastModifiedAt`
- `executor`

Pagination uses zero-based page numbering.

Example:

```text
page=0&size=10&sort=createdAt,DESC
```

The service validates pagination and sorting parameters.

## Error Handling

The application uses shared exception handling for REST, GraphQL, and gRPC APIs.

Examples of handled errors:

- Invalid request fields.
- Password confirmation mismatch.
- Duplicate user email.
- Invalid login credentials.
- User not found.
- Task not found.
- Access denied.
- Audit records not found.
- Invalid pagination parameters.
- Invalid sorting expressions.

REST errors are handled by the REST exception handler.

GraphQL errors include structured information in the response extensions.

gRPC errors are translated by the gRPC exception handling layer.

## Useful Docker Commands

| Command | Description |
|---|---|
| `docker compose config` | Validate and display Compose configuration |
| `docker compose up -d --build` | Build and start the application and infrastructure |
| `docker compose ps` | Display container status |
| `docker compose logs -f task-management-system` | Follow application logs |
| `docker compose logs -f` | Follow all service logs |
| `docker compose stop` | Stop all services |
| `docker compose start` | Start stopped services |
| `docker compose stop task-management-system` | Stop only the application |
| `docker compose start task-management-system` | Start only the application |
| `docker compose down` | Stop and remove containers and network; preserve named volumes |
| `docker compose build --no-cache task-management-system` | Rebuild application image without cache |
| `docker compose --profile test run --rm tests` | Run tests in the dedicated test container |

## Security Notes

- The listed accounts and passwords are development/test credentials. Change them before deploying the application to a shared or production environment.
- Do not expose PostgreSQL, MongoDB, Redis, RabbitMQ Management, Prometheus, or Grafana publicly without suitable network restrictions and authentication.
- Replace the development JWT secret with a securely generated secret.
- Store Grafana credentials and other secrets outside source control.
- Use HTTPS and secure secret management in production.
- The current Liquibase seed migration creates the five accounts listed as migration-provisioned users.

