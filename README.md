# Electronics Shop – Microservices Architecture

[![CI](https://github.com/azzehy/electronics-shop-devops/actions/workflows/ci.yml/badge.svg)](https://github.com/azzehy/electronics-shop-devops/actions/workflows/ci.yml)

## Project Overview

This project is an **electronics e-commerce platform** (phones, PCs, accessories, etc.) implemented using a **microservices architecture** based on **Spring Boot** and an **Angular frontend**.

The system is designed to be **scalable, resilient, secure, and observable**, integrating service discovery, API gateway, authentication with Keycloak, asynchronous messaging, circuit breakers, and centralized monitoring.

<p align="center">
  <img width="300" height="300" alt="Image" src="https://github.com/user-attachments/assets/3f5e3dc7-f5f7-4615-9d70-fb3dc93e1849" />
</p>


---

## Global Architecture

The application follows a **Spring Cloud microservices architecture** composed of:

- Independent business microservices
- Centralized service discovery using Eureka
- API Gateway as a single entry point
- Authentication and authorization
- Asynchronous communication using Kafka
- Resilience mechanisms (Circuit Breaker)
- Angular frontend
- Cloud-based storage for product images

---

## Microservices Description

### Eureka Server
- Service registry for all backend microservices
- Enables dynamic service discovery
- Eliminates hardcoded service URLs

---

### API Gateway
- Single entry point for all frontend requests
- Routes traffic to backend microservices
- Integrates authentication with Keycloak
- Implements circuit breaker and fault tolerance
- Simplifies frontend-backend communication

---

### Commande Service
- Manages customer orders
- Handles order creation, retrieval, and lifecycle
- Communicates with Product and Client services
- Exposes secured REST APIs
- Fully monitored via Spring Boot Actuator and Micrometer

---

### Client Service
- Manages customer accounts and profiles
- Handles client-related operations
- Secured with Keycloak
- Exposes REST endpoints

---

### Produit Service
- Manages electronic products (phones, PCs, etc.)
- Handles product details, pricing, and availability
- Stores product images in **cloud storage**
- Exposes REST APIs consumed by Catalogue and Commande services

---

### Catalogue Service
- Provides product listing and search functionalities
- Aggregates product data for frontend display
- Optimized for read operations

---

### Notification Service (Kafka-based)
- Handles asynchronous notifications
- Uses **Apache Kafka** for message consumption
- Triggered by events such as:
  - Order creation
  - Order status changes
- Ensures loose coupling between microservices

---

## Authentication & Security

The system uses **JWT** for authentication and authorization:

- Centralized identity and access management
- Token-based security (JWT)
- API Gateway validates access tokens
- Role-based access control can be enforced per service

---

## Communication Patterns

- **Synchronous communication**: REST (via API Gateway)
- **Asynchronous communication**: Kafka (notifications)
- **Service discovery**: Eureka
- **Fault tolerance**: Circuit Breaker (Spring Cloud / Resilience4j)

---

## Resilience & Reliability

The architecture implements several resilience patterns:

- Circuit Breaker to prevent cascading failures
- Gateway-level fault isolation
- Kafka-based asynchronous processing
- Health checks via Spring Boot Actuator

---

## Monitoring & Observability

The project includes a complete monitoring stack:

- **Spring Boot Actuator** for exposing metrics
- **Micrometer** for metric collection
- **Prometheus** for metrics scraping
- **Grafana** for visualization dashboards

Monitored metrics include:
- HTTP request count and latency
- JVM memory usage
- CPU usage
- Thread activity
- Error rates

---

## Frontend (Angular)

- Developed using **Angular**
- Communicates exclusively through the API Gateway
- Secured with JWT authentication (login / register pages, Auth service)
- Displays:
  - Product catalogue
  - Product details with images
  - Order creation and tracking

---

## Cloud Storage

- Product images are stored in cloud object storage
- Backend services store only image URLs
- Improves scalability and performance

---

## Technologies Used

### Backend
- Java 17+
- Spring Boot
- Spring Cloud (Eureka, Gateway)
- Spring Security
- Spring Boot Actuator
- Micrometer
- Apache Kafka
- Resilience4j

### Frontend
- Angular
- TypeScript
- REST APIs

### Infrastructure
- Docker
- Prometheus
- Grafana
- Cloud Object Storage

---

## How to Run the Project

### Option 1: everything in Docker (one command)

Requirements: Docker Desktop.

```bash
cp .env.example .env        # then fill in your own values
docker compose up -d --build
```

| What | URL |
|---|---|
| Shop (Angular) | http://localhost:4200 |
| API Gateway | http://localhost:8888 |
| Eureka dashboard | http://localhost:8761 |

`docker compose ps` shows the health of every container; `docker compose down` stops everything (`-v` also deletes the databases).

Only the frontend, the gateway, Eureka and Kafka are published on your machine. MySQL, MongoDB and the business services are reachable only inside the Docker network.

### Option 2: run the services from IntelliJ (development)

1. Start Kafka only: `docker compose up -d kafka`
2. Start MySQL (port 3306) and MongoDB (port 27017) locally
3. Start, in order: Eureka-Server → Auth, Produit, Client, Catalogue, Commande, Notification → GateWay
4. Frontend: `cd electronics-shop-frontend && npm install && npm start`

Secrets are read from the `.env` file at the project root in both modes.

---

## License

This project is licensed under the **MIT License**. (view LICENSE file)
