# LinkedIn Clone: Microservices + React

A LinkedIn-style social network: a **Java 21 / Spring Boot / Spring Cloud** microservices backend (REST + **Apache Kafka**) with a **React + Tailwind CSS** frontend and interactive **Swagger UI** documentation for every API. It ships with Docker Compose and Kubernetes manifests.

## Architecture

```
                    ┌──────────────────┐
   React app ─────▶ │   API Gateway    │  JWT validation, routing, CORS,
   (:5173)          │                  │  aggregated Swagger UI (:8080)
                    └────────┬─────────┘
          ┌──────────────────┼───────────────────┐
          ▼                  ▼                   ▼
   ┌─────────────┐   ┌──────────────┐   ┌────────────────────┐
   │ User Service│   │ Posts Service│   │ Connection Service │
   │ PostgreSQL  │   │  PostgreSQL  │   │       Neo4j        │
   └──────┬──────┘   └──────┬───────┘   └─────────┬──────────┘
          │                 │                     │
          └────────────▶  Apache Kafka  ◀─────────┘
                              │
                     ┌────────▼─────────┐
                     │ Notification Svc │
                     │    PostgreSQL    │
                     └──────────────────┘

   Eureka Discovery Server (:8761): all services register here
```

| Service | Responsibility | Storage |
|---|---|---|
| `discovery-server` | Netflix Eureka service registry | n/a |
| `api-gateway` | Routing, JWT authentication filter | n/a |
| `user-service` | Signup / login, JWT issuing | PostgreSQL |
| `posts-service` | Create and read posts; like / unlike | PostgreSQL |
| `connection-service` | Connection requests, first-degree connections (graph) | Neo4j |
| `notification-service` | Consumes events and stores notifications | PostgreSQL |

## Tech Stack

- **Language / Framework:** Java 21, Spring Boot, Spring Web MVC, Spring Data JPA, Spring Data Neo4j
- **Microservices:** Spring Cloud Gateway, Netflix Eureka, OpenFeign
- **Messaging:** Apache Kafka (JSON serialization, consumer groups)
- **Frontend:** React 18, JavaScript (ES2022), Vite, Tailwind CSS 4, React Router, Axios, Framer Motion
- **API docs:** springdoc-openapi, OpenAPI 3, Swagger UI (Bearer JWT security scheme)
- **Databases:** PostgreSQL, Neo4j (Cypher)
- **Security:** JWT (JJWT), password hashing
- **DevOps:** Docker, Docker Compose, Kubernetes (Deployments, Services, Ingress), Maven

## How It Works

- **Auth:** Clients call `/api/v1/users/auth/*` (public). The gateway's `AuthenticationFilter` validates the JWT on `posts` and `connections` routes and forwards the user id to downstream services, where an interceptor stores it in a `UserContextHolder`.
- **Events (Kafka topics):**
  - `user-created-topic`: user-service → connection-service (creates the graph node)
  - `send-connection-request-topic`, `accept-connection-request-topic`: connection-service → notification-service
  - `post-created-topic`, `post-liked-topic`: posts-service → notification-service

## API Overview

All requests go through the gateway at `http://localhost:8080`.

| Method | Path | Description | Access |
|---|---|---|---|
| POST | `/api/v1/users/auth/signup` | Register a user | Public |
| POST | `/api/v1/users/auth/login` | Log in, returns JWT (valid 10 min) | Public |
| POST | `/api/v1/posts/core` | Create a post | Private |
| GET | `/api/v1/posts/core/{postId}` | Get a post | Private |
| PUT | `/api/v1/posts/core/{postId}` | Edit a post | Private |
| DELETE | `/api/v1/posts/core/{postId}` | Delete a post | Private |
| GET | `/api/v1/posts/core/users/{userId}/allPosts` | Get a user's posts | Private |
| POST | `/api/v1/posts/likes/{postId}` | Like a post | Private |
| DELETE | `/api/v1/posts/likes/{postId}` | Unlike a post | Private |
| GET | `/api/v1/connections/core/first-degree` | List first-degree connections | Private |
| POST | `/api/v1/connections/core/request/{userId}` | Send a connection request | Private |
| POST | `/api/v1/connections/core/accept/{userId}` | Accept a request | Private |
| POST | `/api/v1/connections/core/reject/{userId}` | Reject a request | Private |

Send the token as `Authorization: Bearer <jwt>` on protected routes.

## Swagger UI (API Documentation)

Every endpoint is documented with OpenAPI annotations (`@Tag`, `@Operation`, `@ApiResponse`, `@Schema`), and the three services' docs are aggregated by the gateway:

**http://localhost:8080/swagger-ui.html**

By default it shows **All APIs (combined)**: one merged document with every endpoint, built by the gateway at `/api-docs/all` (`CombinedApiDocsController`). Use the dropdown at the top-right to view a single service instead (*User*, *Posts* or *Connections*). A service that is not registered in Eureka is skipped and listed in the description.

**Private routes are protected in Swagger UI:**
- Public endpoints (`signup`, `login`) show no lock icon.
- Private endpoints carry `@SecurityRequirement(name = "bearerAuth")`, so they show a 🔒 icon and are sent without a token until you authorize.
- To try them: call `POST /auth/login`, click **Authorize**, paste the token (no `Bearer ` prefix). The gateway still enforces JWT validation, so unauthorized calls return `401` exactly as for real clients.
- "Try it out" requests go through the gateway (`/api/v1/<service>`), not directly to the services.

The OpenAPI config lives in each service's `config/OpenApiConfig.java`; the aggregation (`springdoc.swagger-ui.urls` + `/api-docs/*` routes) is in `api-gateway/src/main/resources/application.yml`.

## Frontend (React + Tailwind CSS)

Located in [`frontend/`](frontend). It talks only to the API Gateway.

**Features**
- Sign up / sign in with JWT; token kept in `localStorage`, decoded client-side, auto-logout on expiry or `401`
- Private routes (`ProtectedRoute`) that mirror the gateway's rules
- Home feed: your posts plus your first-degree connections' posts, post composer, inline edit & delete for your own posts, like / unlike
- My Network: list connections, send requests, accept / reject requests by user ID
- Light and dark mode with a toggle in the navbar and on the login screens (remembers your choice, follows the system theme on first visit)
- Show/hide (eye) button on the password fields of login and signup
- Loading skeletons, toast notifications, responsive 3-column layout

**Animations (Framer Motion + Tailwind keyframes)**: animated gradient blobs on the auth screens, spring entrance for cards, page fade/slide transitions, staggered post and connection lists, a sliding active-tab pill in the navbar, like-heart burst, button hover/tap micro-interactions, shimmer skeleton loaders and sliding toasts.

**Run it**
```bash
cd frontend
cp .env.example .env     # optional: VITE_API_URL defaults to http://localhost:8080/api/v1
npm install
npm run dev              # http://localhost:5173
```
The gateway allows CORS from `http://localhost:*` (see `globalcors` in its `application.yml`).

**Limitations (the backend has no endpoints for these)**
- No pending-requests list: to accept or reject, enter the sender's user ID (shown on their Network page).
- No like-state or like-count endpoint: liked posts are remembered in the browser's `localStorage`.
- No user search or notifications API: the notification service only consumes Kafka events and stores them.

## Getting Started

### Prerequisites
Java 21, Maven (or the included `mvnw`), Docker and Docker Compose.

### Run with Docker Compose
1. Build each service image (the names in `docker-compose.yml` are `phonsaakshit/linkedin-app/<service>`), for example:
   ```bash
   cd api-gateway && ./mvnw clean package -DskipTests && docker build -t phonsaakshit/linkedin-app/api-gateway .
   ```
   Repeat for the other services.
2. Start everything:
   ```bash
   docker compose up -d
   ```
3. Start the frontend (see above). Useful URLs: App `http://localhost:5173`, Swagger UI `http://localhost:8080/swagger-ui.html`, Gateway `http://localhost:8080`, Eureka `http://localhost:8761`, Kafka UI `http://localhost:8090`, Neo4j Browser `http://localhost:7474`.

### Run locally
Start Kafka and Neo4j with `docker compose -f docker-compose.infra.yml up -d` (Kafka on `localhost:9092`, Neo4j on `bolt://localhost:7687`), and make sure PostgreSQL is running on `:5432` with databases `userDB`, `postsDB` and `notificationDB`, then start `discovery-server` first, then the other services with `./mvnw spring-boot:run`.

### Kubernetes
Manifests are in [`k8s/`](k8s). Apply them with:
```bash
kubectl apply -f k8s/
```

## Project Structure

```
frontend/              api-gateway/           discovery-server/
user-service/
posts-service/         connection-service/    notification-service/
k8s/                   docker-compose*.yml
```

## Security Note

The JWT secret in `api-gateway/src/main/resources/application.yml` and the database credentials in the compose files are development placeholders. Move them to environment variables or a secrets manager before any real deployment.
