# MediTrack Pro — Architecture Document

## Overview

MediTrack Pro is an **Intelligent Healthcare Management Platform** built with a microservices architecture. It allows patients to register, book appointments with doctors, and receive AI-powered preliminary symptom analysis — all secured by JWT-based authentication and event-driven communication.

---

## System Architecture Diagram

```
                         ┌─────────────────────────────┐
                         │         CLIENT / UI          │
                         │  (Postman / Web Frontend)    │
                         └──────────────┬──────────────┘
                                        │ HTTP Requests
                                        ▼
                         ┌─────────────────────────────┐
                         │         API GATEWAY          │  ← Port 8080
                         │  Spring Cloud Gateway        │
                         │  JWT Filter (validates token) │
                         │  Load Balancer (Eureka LB)   │
                         └──────────────┬──────────────┘
                                        │ Routes to Services
              ┌─────────────────────────┼───────────────────────────┐
              │                         │                           │
              ▼                         ▼                           ▼
 ┌────────────────────┐   ┌────────────────────┐   ┌────────────────────────┐
 │   AUTH SERVICE     │   │  PATIENT SERVICE   │   │ APPOINTMENT SERVICE    │
 │   Port: 8081       │   │   Port: 8082       │   │    Port: 8083          │
 │                    │   │                    │   │                        │
 │  - Register        │   │  - CRUD patients   │   │  - Book appointment    │
 │  - Login / Logout  │   │  - Search patients │   │  - Doctor schedule     │
 │  - Refresh token   │   │  - Redis Cache     │   │  - Status updates      │
 │                    │   │  - Kafka producer  │   │  - Kafka producer      │
 │  MySQL (auth DB)   │   │  MySQL (patient DB)│   │  MySQL (appt DB)       │
 │  Redis (tokens)    │   │  Redis (cache)     │   │  Redis (cache)         │
 └────────────────────┘   └────────────────────┘   └────────────────────────┘

              ┌─────────────────────────────────────────────┐
              │                                             │
              ▼                                             ▼
 ┌────────────────────────┐              ┌──────────────────────────────┐
 │  AI DIAGNOSIS SERVICE  │              │    NOTIFICATION SERVICE      │
 │     Port: 8084         │              │       Port: 8085             │
 │                        │              │                              │
 │  - Symptom analysis    │              │  - Kafka consumer (3 topics) │
 │  - Spring AI + GPT-4o  │              │  - patient-events            │
 │  - Report generation   │              │  - appointment-events        │
 │  - MongoDB (reports)   │              │  - diagnosis-events          │
 │  - Kafka producer      │              │  - MongoDB (notifications)   │
 └────────────────────────┘              └──────────────────────────────┘

                         ┌─────────────────────────────┐
                         │      SERVICE REGISTRY        │  ← Port 8761
                         │      Eureka Server           │
                         │  (All services register here)│
                         └─────────────────────────────┘

═══════════════════════════ INFRASTRUCTURE ═══════════════════════════

┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────────────────────┐
│  MySQL   │  │ MongoDB  │  │  Redis   │  │   Apache Kafka           │
│ Port 3306│  │Port 27017│  │Port 6379 │  │   Port 9092              │
│          │  │          │  │          │  │  Topics:                  │
│ 3 DBs:   │  │ 2 DBs:   │  │ Uses:    │  │  - patient-events        │
│ auth     │  │diagnosis │  │ JWT      │  │  - appointment-events    │
│ patients │  │notifs    │  │ caching  │  │  - diagnosis-events      │
│ appts    │  │          │  │          │  │                          │
└──────────┘  └──────────┘  └──────────┘  └──────────────────────────┘
```

---

## Service Breakdown

### 1. Service Registry (Port 8761)
- **Technology:** Spring Cloud Netflix Eureka Server
- **Purpose:** Central registry where all microservices register themselves and discover each other. The API Gateway uses Eureka to load-balance requests.

### 2. API Gateway (Port 8080)
- **Technology:** Spring Cloud Gateway (WebFlux-based)
- **Purpose:** Single entry point for all client requests. Validates JWT tokens via a custom `AuthenticationFilter` before routing. Injects `X-User-Name` and `X-User-Role` headers into downstream requests.
- **Open Endpoints:** `/api/auth/register`, `/api/auth/login`, `/api/auth/refresh`

### 3. Auth Service (Port 8081)
- **Technology:** Spring Boot, Spring Security, JPA, MySQL, Redis, JJWT
- **Purpose:** Handles user registration, login, and token management.
- **Redis Usage:** Stores refresh tokens (7-day TTL) and blacklisted logout tokens (24-hour TTL).
- **Database:** `meditrack_auth` (MySQL)

### 4. Patient Service (Port 8082)
- **Technology:** Spring Boot, JPA/Hibernate, MySQL, Redis Cache, Kafka Producer
- **Purpose:** Full CRUD management for patient profiles including medical history, allergies, chronic conditions, and emergency contacts.
- **Redis Usage:** `@Cacheable` / `@CacheEvict` for patient lookups (10-minute TTL).
- **Kafka:** Publishes `patient-events` (REGISTERED, UPDATED, DEACTIVATED) for async notification.
- **Database:** `meditrack_patients` (MySQL)

### 5. Appointment Service (Port 8083)
- **Technology:** Spring Boot, JPA/Hibernate, MySQL, Redis Cache, Kafka Producer
- **Purpose:** Manages appointment lifecycle — booking, confirming, completing, cancelling. Validates doctor slot conflicts. Generates virtual meeting links for VIRTUAL appointments.
- **Redis Usage:** Caches individual appointment records (5-minute TTL).
- **Kafka:** Publishes `appointment-events` for notifications.
- **Database:** `meditrack_appointments` (MySQL)

### 6. AI Diagnosis Service (Port 8084)
- **Technology:** Spring Boot, Spring AI (OpenAI GPT-4o-mini), MongoDB, Kafka Producer
- **Purpose:** The most unique service — patients submit symptoms and patient context. Spring AI constructs a structured prompt and sends it to OpenAI. The JSON response is parsed and persisted in MongoDB. Critical cases are flagged immediately via Kafka.
- **Database:** `meditrack_diagnosis` (MongoDB)
- **AI Model:** GPT-4o-mini (temperature 0.3 for factual output)

### 7. Notification Service (Port 8085)
- **Technology:** Spring Boot, Kafka Consumer (3 topics), MongoDB
- **Purpose:** Listens to all 3 Kafka topics and generates contextual notification messages for each event type. Persists notification history to MongoDB. Designed to be extended with JavaMailSender / SendGrid / Twilio.
- **Retry:** 3 retries with 2-second back-off on consumer errors.
- **Database:** `meditrack_notifications` (MongoDB)

---

## Data Flow Examples

### Flow 1: Patient Books an Appointment
```
Client → API Gateway (JWT validated)
       → Appointment Service (POST /api/appointments)
         → Checks doctor slot availability (DB query)
         → Saves appointment to MySQL
         → Publishes "BOOKED" event to Kafka topic: appointment-events
         ← Returns appointment response to client
       → Notification Service (Kafka consumer)
         → Reads "BOOKED" event
         → Creates notification document in MongoDB
         → Simulates email send to patient
```

### Flow 2: AI Symptom Analysis
```
Client → API Gateway (JWT validated)
       → AI Diagnosis Service (POST /api/diagnosis/analyze)
         → Builds structured prompt with patient context + symptoms
         → Calls OpenAI GPT-4o-mini via Spring AI ChatClient
         → Parses JSON response (possibleConditions, urgencyLevel, etc.)
         → Persists DiagnosisReport to MongoDB
         → Publishes "DIAGNOSIS_COMPLETED" event to Kafka
         ← Returns structured report to client
       → Notification Service (Kafka consumer)
         → If urgencyLevel = CRITICAL → sends critical alert notification
         → Else → sends "report ready" notification
```

### Flow 3: User Login & Request
```
Client → POST /api/auth/login (open endpoint, no JWT needed)
       → Auth Service validates credentials
         → Generates accessToken (15 min) + refreshToken (7 days)
         → Stores refreshToken in Redis
         ← Returns tokens to client
Client → GET /api/patients/1 (with Bearer token)
       → API Gateway extracts and validates JWT
         → Injects X-User-Name, X-User-Role headers
         → Routes to Patient Service
         → Patient Service checks Redis cache
           → Cache HIT: returns from Redis instantly
           → Cache MISS: queries MySQL, stores in Redis, returns
```

---

## Technology Stack Summary

| Technology     | Used In                              | Purpose                          |
|----------------|--------------------------------------|----------------------------------|
| Spring Boot 3.3| All services                         | Core framework                   |
| Spring Security| Auth Service                         | Authentication configuration     |
| Spring AI 1.0  | AI Diagnosis Service                 | OpenAI ChatClient integration    |
| Spring Cloud   | Gateway, Registry, all services      | Service discovery & routing      |
| Hibernate/JPA  | Auth, Patient, Appointment services  | ORM for MySQL                    |
| MySQL 8.0      | Auth, Patient, Appointment services  | Relational data storage          |
| MongoDB 7.0    | AI Diagnosis, Notification services  | Document storage (flexible schema)|
| Redis 7.2      | Auth, Patient, Appointment services  | Token store & response cache     |
| Apache Kafka   | Patient, Appointment, Diagnosis (P)  | Async event-driven communication |
|                | Notification (Consumer)              |                                  |
| Lombok         | All services                         | Boilerplate code reduction       |
| Eureka         | service-registry + all clients       | Service discovery                |
| Docker Compose | Infrastructure                       | Local dev environment            |

---

## Database Design

### MySQL Databases
- **meditrack_auth** → `users` table (id, email, password, fullName, role, enabled)
- **meditrack_patients** → `patients` table (id, fullName, email, phone, dob, gender, bloodGroup, allergies, chronicConditions, ...)
- **meditrack_appointments** → `appointments` table (id, patientId, doctorId, dateTime, status, type, reasonForVisit, ...)

### MongoDB Collections
- **meditrack_diagnosis.diagnosis_reports** → { id, patientId, symptoms[], aiAnalysis, possibleConditions[], urgencyLevel, ... }
- **meditrack_notifications.notifications** → { id, patientId, eventType, title, message, sent, sentAt, ... }

### Redis Keys
- `refresh:{email}` → refresh token string (7-day TTL)
- `blacklist:{token}` → "true" string (24-hour TTL)
- `patients::{id}` → cached Patient JSON (10-min TTL)
- `appointments::{id}` → cached Appointment JSON (5-min TTL)

---

## Security Architecture

```
Request → API Gateway AuthenticationFilter
         → Extracts "Bearer <token>" from Authorization header
         → Validates JWT signature + expiry using JwtUtil
         → Checks token not blacklisted (Redis lookup)
         → Injects X-User-Name and X-User-Role headers
         → Forwards to appropriate microservice
```

All microservices trust the headers injected by the Gateway. The JWT secret is shared between the Auth Service (token generator) and the API Gateway (token validator).

---

## Kafka Topics

| Topic                | Producers             | Consumers            | Events                           |
|----------------------|-----------------------|----------------------|----------------------------------|
| `patient-events`     | Patient Service       | Notification Service | REGISTERED, UPDATED, DEACTIVATED |
| `appointment-events` | Appointment Service   | Notification Service | BOOKED, CONFIRMED, CANCELLED, COMPLETED |
| `diagnosis-events`   | AI Diagnosis Service  | Notification Service | DIAGNOSIS_COMPLETED              |

---

## Startup Order

Start services in this order for correct initialization:

1. `docker-compose up` (MySQL, MongoDB, Redis, Kafka, Zookeeper)
2. `service-registry` (Eureka — port 8761)
3. `api-gateway` (port 8080)
4. `auth-service` (port 8081)
5. `patient-service` (port 8082)
6. `appointment-service` (port 8083)
7. `ai-diagnosis-service` (port 8084) — requires `OPENAI_API_KEY` env var
8. `notification-service` (port 8085)
