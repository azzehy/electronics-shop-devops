# Electronics Shop – Microservices Architecture

[![CI](https://github.com/azzehy/electronics-shop-devops/actions/workflows/ci.yml/badge.svg)](https://github.com/azzehy/electronics-shop-devops/actions/workflows/ci.yml)

## Project Overview

This project is an **electronics e-commerce platform** (phones, PCs, accessories, etc.) implemented using a **microservices architecture** based on **Spring Boot** and an **Angular frontend**.

It integrates service discovery, an API gateway, JWT authentication, asynchronous messaging and a circuit breaker on the order flow. It is built, tested and delivered with a **DevOps pipeline** (Docker, GitHub Actions, Testcontainers; see [DevOps](#devops) and the [roadmap](#devops-roadmap)).

<p align="center">
  <img
    width="100%"
    alt="CI/CD Test Automation"
    src="./assets/ci-cd-test-automation.png"
  />
</p>

---

## Global Architecture

The application follows a **Spring Cloud microservices architecture** composed of:

- Independent business microservices
- Centralized service discovery using Eureka
- API Gateway as a single entry point
- Authentication and authorization
- Asynchronous communication using Kafka
- A circuit breaker on Commande's calls to Catalogue and Produit
- Angular frontend
- Cloud-based storage for product images

---

## Microservices Description

### Eureka Server
- Service registry for all backend microservices
- Enables dynamic service discovery
- Eliminates hardcoded service URLs

---

### Auth Service
- Register / login, passwords hashed with BCrypt
- Issues signed JWT tokens (HS256) carrying the user's role (USER / ADMIN)
- Creates a default admin account at startup from environment variables

---

### API Gateway
- Single entry point for all frontend requests
- Routes traffic to backend microservices
- Validates JWT tokens and enforces role-based access (only ADMIN can manage products and stock)
- Blocks the internal stock-reservation endpoints from outside, even for admins
- Simplifies frontend-backend communication

---

### Commande Service
- Places orders: reads the real prices from Produit (the browser's prices are never trusted), reserves the stock in Catalogue (all items or none), saves the order, publishes a `commande_etablie` event to Kafka
- Honest errors: `409` when an item is out of stock (with the products concerned), `503` when the stock cannot be checked, `400` for an invalid order
- Circuit breaker (Resilience4j) on the Catalogue call; "out of stock" answers do not trip it
- If saving the order fails, the reserved stock is released (compensation)

---

### Catalogue Service
- Stock per product (keyed by the product id), set by an admin
- Reserves stock with a conditional SQL update, so two orders can never take the last unit twice
- Reservations are idempotent per order number (safe to retry), and can be released

---

### Produit Service
- Manages electronic products (name, description, price, image) in MongoDB
- Uploads product images to **Cloudinary** and stores only their URL
- Create / update / delete are admin-only (enforced at the gateway)
- Commande reads the real prices from it when an order is placed

---


### Notification Service (Kafka-based)
- Consumes the `commande_etablie` Kafka event and emails an order confirmation to the customer
- Commande does not wait for it: if the email fails, the order is still placed

---

## Authentication & Security

The system uses **JWT** for authentication and authorization:

- The Auth service issues the tokens (own implementation, no external identity provider)
- The API Gateway validates every token and enforces the roles (USER / ADMIN)
- The business services trust the gateway: they are not published outside the Docker network / cluster

---

## Communication Patterns

- **Synchronous communication**: REST (via API Gateway)
- **Asynchronous communication**: Kafka (notifications)
- **Service discovery**: Eureka
- **Fault tolerance**: Circuit Breaker (Spring Cloud / Resilience4j)

---

## Resilience & Reliability

The architecture implements several resilience patterns:

- Circuit breaker (Resilience4j) on Commande's calls to Catalogue and Produit, with 3 s timeouts
- All-or-nothing stock reservation, released again if saving the order fails
- Email sending decoupled through Kafka
- Health checks via Spring Boot Actuator (Docker health checks, Kubernetes probes)

---

## Monitoring & Observability

- Every Spring service exposes Micrometer metrics (`/actuator/prometheus`: requests, latency histograms, JVM) and health probes on an **internal management port** that no Service or Ingress exposes
- **Prometheus** scrapes them through a `PodMonitor` shipped in the Helm chart; **Grafana** comes with the Kubernetes dashboards
- An **Electronics Shop dashboard** kept as code in the Helm chart ([shop.json](helm/electronics-shop/dashboards/shop.json)): traffic, errors and p95 latency per service, orders by result, memory, circuit breakers
- **Alertmanager** posts to Discord when a service is down, requests fail, answers are slow, a circuit breaker opens or memory runs out. The [alert rules](helm/electronics-shop/alerts/shop.rules.yaml) have unit tests (`promtool`)
- The stack (kube-prometheus-stack) is deployed by Argo CD from this repository ([setup](k8s/README.md#monitoring))

- **Loki** stores the logs of every service for 3 days and **Grafana Alloy** collects them: one place to search, next to the metrics. Login tokens are masked before storage

---

## Frontend (Angular)

- Developed using **Angular**
- Communicates exclusively through the API Gateway
- Secured with JWT authentication (login / register pages, Auth service)
- Displays:
  - Product list with images
  - Cart and checkout (clear messages when an item is out of stock or a service is down)
  - Admin page: create / edit / delete products and set their stock

---

## Cloud Storage

- Product images are uploaded to Cloudinary
- MongoDB stores only the image URL, so the database stays small

---

## Technologies Used

### Backend
- Java 17+
- Spring Boot 4 (Spring Framework 7)
- Spring Cloud 2025.1 (Eureka, Gateway)
- Spring Security
- Spring Boot Actuator
- Apache Kafka
- Resilience4j
- Micrometer (Prometheus metrics)

### Frontend
- Angular
- TypeScript
- REST APIs

### Infrastructure & DevOps
- Docker (multi-stage images, non-root), Docker Compose
- GitHub Actions, Dependabot
- Jenkins (Configuration as Code, Job DSL), SonarQube, JaCoCo, Trivy
- Testcontainers (MySQL, MongoDB), JUnit 5
- Gitleaks (secret scanning)
- Cloudinary (image storage)

---

## DevOps

### CI pipeline (GitHub Actions)
Runs on every push and pull request to `main`:

1. **Detect changed services** (path filters): only what changed is tested
2. **Test** each changed service in parallel (`mvn verify`): integration tests run against real MySQL / MongoDB started by **Testcontainers**
3. **Build** the Angular frontend
4. **Scan** the full Git history for leaked secrets (**Gitleaks**)
5. **Check the infrastructure code**: Terraform (`fmt`, `validate`, Trivy security scan), Helm lint, ShellCheck; no AWS login needed
6. **CI result**: one summary check, required by branch protection before merging

### Delivery pipeline (Jenkins)
Runs on `main` ([Jenkinsfile](Jenkinsfile)); Jenkins itself is configured as code ([jenkins/casc.yaml](jenkins/casc.yaml)):

1. **Detect changes** since the last successful build: only changed services go through the pipeline
2. **Test** with JaCoCo coverage, two parallel lanes
3. **SonarQube** analysis per service + **quality gate** (the build stops if it fails)
4. **Build** the Docker images, tagged with the commit SHA
5. **Trivy** scan: any fixable CRITICAL vulnerability fails the build (a risk can only be accepted with a reason and an expiry date in [.trivyignore.yaml](.trivyignore.yaml); currently no vulnerability accepted)
6. **Push** to GitHub Container Registry, only if every previous check passed

Run the tooling locally:
```bash
docker compose -f docker-compose.jenkins.yml up -d --build   # Jenkins :8080, SonarQube :9000
bash jenkins/sonar-setup.sh                                   # one-time SonarQube setup (gate, webhook, token)
docker compose -f docker-compose.jenkins.yml up -d jenkins    # reload Jenkins with the token
```

### Security practices
- Secrets live in a git-ignored `.env` (template: `.env.example`), never in code or images
- Containers run as non-root; only the frontend, gateway, Eureka and Kafka are published
- Role-based access enforced at the gateway, covered by automated tests (forged / expired tokens, user vs admin)
- Least-privilege CI token (`contents: read`)
- Images scanned by Trivy before publishing; dependencies kept on patched versions (security overrides documented in each `pom.xml`)

### DevOps roadmap
- [x] **Phase 0**: Git repository, secrets moved to `.env`, health endpoints
- [x] **Phase 1**: Dockerized services + full-stack Docker Compose
- [x] **Phase 2a**: CI with GitHub Actions, Testcontainers tests, Gitleaks, Dependabot
- [x] **Phase 2b**: Jenkins delivery pipeline (JCasC, SonarQube quality gate, image build, Trivy scan, push to registry)
- [x] **Spring Boot 4 migration**: all services on Spring Boot 4.0 / Spring Cloud 2025.1 (Spring Framework 7, Jackson 3, Testcontainers 2); no accepted Trivy risks left
- [x] **Phase 3**: Kubernetes + Helm: local kind cluster, the whole app as one Helm chart ([`helm/electronics-shop`](helm/electronics-shop)), MySQL/MongoDB/Kafka as StatefulSets with persistent volumes, Traefik Ingress at `localhost:8000`, startup/liveness/readiness probes, non-root frontend ([how to run it](k8s/README.md))
- [x] **Phase 4**: GitOps with Argo CD: the cluster follows `main` (auto-sync, prune, self-heal); deploying is merging a PR, rolling back is reverting one ([setup](k8s/README.md))
- [x] **Phase 5**: Observability: Prometheus, Grafana, the shop dashboard, Discord alerts and centralized logs (Loki)
- [ ] **Phase 6**: Cloud infrastructure with Terraform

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
3. Start, in order: Eureka-Server → Auth, Produit, Catalogue, Commande, Notification → GateWay
4. Frontend: `cd electronics-shop-frontend && npm install && npm start`

Secrets are read from the `.env` file at the project root in both modes.

---

## License

This project is licensed under the **MIT License**. (view LICENSE file)
