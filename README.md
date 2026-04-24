# 🏥 MediTrack Pro — Intelligent Healthcare Management Platform

> A production-grade **Spring Boot Microservices** project featuring JWT Security, AI-powered symptom analysis, event-driven notifications, and multi-database architecture.

[![Java](https://img.shields.io/badge/Java-21-orange)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.0-green)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.0--M6-blue)](https://spring.io/projects/spring-ai)
[![Kafka](https://img.shields.io/badge/Apache%20Kafka-3.7-black)](https://kafka.apache.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)](https://www.mysql.com/)
[![MongoDB](https://img.shields.io/badge/MongoDB-7.0-green)](https://www.mongodb.com/)
[![Redis](https://img.shields.io/badge/Redis-7.2-red)](https://redis.io/)

---

## 📖 Project Purpose

Millions of patients worldwide struggle with understanding their symptoms before seeing a doctor — leading to delayed care or unnecessary panic. **MediTrack Pro** solves this by providing:

- A **secure patient registration and management** system
- An **AI-powered symptom checker** that gives structured preliminary insights using OpenAI GPT-4o-mini via **Spring AI**
- A **real-time appointment booking** system with conflict detection
- **Instant event-driven notifications** via Apache Kafka for every critical action
- **Redis caching** for high-speed data retrieval
- **JWT-based security** with refresh token rotation

---

## 🏗️ Architecture Overview

```
Client Requests
      │
      ▼
┌─────────────────┐      ┌──────────────────┐
│   API Gateway   │◄────►│ Service Registry  │
│   Port: 8080    │      │ Eureka: Port 8761 │
│ JWT Validation  │      └──────────────────┘
└────────┬────────┘
         │ Routes
    ┌────┴──────────────────────────────┐
    │            │            │         │
    ▼            ▼            ▼         ▼
┌────────┐ ┌─────────┐ ┌──────────┐ ┌──────────────┐
│  Auth  │ │ Patient │ │ Appoint- │ │  AI Diagnosis│
│ :8081  │ │  :8082  │ │  :8083   │ │    :8084     │
│MySQL   │ │MySQL    │ │MySQL     │ │  MongoDB     │
│Redis   │ │Redis    │ │Redis     │ │  Spring AI   │
└────────┘ └────┬────┘ └────┬─────┘ └──────┬───────┘
                │            │              │
                └────────────┴──────────────┘
                           Kafka Events
                                │
                                ▼
                    ┌───────────────────────┐
                    │  Notification Service  │
                    │       Port: 8085       │
                    │  Kafka Consumer        │
                    │  MongoDB               │
                    └───────────────────────┘
```

See [ARCHITECTURE.md](./ARCHITECTURE.md) for the full detailed architecture, data flows, and database design.

---

## Microservices

| Service | Port | Tech Stack | Responsibility |
|---|---|---|---|
| **service-registry** | 8761 | Eureka Server | Service discovery |
| **api-gateway** | 8080 | Spring Cloud Gateway | Routing, JWT validation |
| **auth-service** | 8081 | Spring Security, MySQL, Redis | Register, login, JWT tokens |
| **patient-service** | 8082 | JPA, MySQL, Redis, Kafka | Patient profile management |
| **appointment-service** | 8083 | JPA, MySQL, Redis, Kafka | Appointment booking & lifecycle |
| **ai-diagnosis-service** | 8084 | Spring AI, MongoDB, Kafka | AI symptom analysis |
| **notification-service** | 8085 | Kafka Consumer, MongoDB | Event-driven notifications |

---

## Tech Stack

| Category | Technology |
|---|---|
| **Language** | Java 21 |
| **Framework** | Spring Boot 3.3.0 |
| **AI** | Spring AI 1.0.0-M6 (OpenAI GPT-4o-mini) |
| **Security** | Spring Security + JWT (JJWT 0.12.3) |
| **Service Discovery** | Spring Cloud Netflix Eureka |
| **API Gateway** | Spring Cloud Gateway |
| **ORM** | Hibernate / Spring Data JPA |
| **Relational DB** | MySQL 8.0 |
| **Document DB** | MongoDB 7.0 |
| **Cache** | Redis 7.2 |
| **Messaging** | Apache Kafka 3.7 |
| **Build** | Apache Maven (multi-module) |
| **Boilerplate** | Lombok |
| **Containerization** | Docker Compose |

---

## Prerequisites

Make sure you have these installed:

- **Java 21** (JDK) — `java -version`
- **Maven 3.9+** — `mvn -version`
- **Docker & Docker Compose** — `docker -v`
- **OpenAI API Key** — [Get one here](https://platform.openai.com/api-keys)

---

##  Quick Start

### Step 1 — Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/meditrack-pro.git
cd meditrack-pro
```

### Step 2 — Start Infrastructure (Docker)

```bash
docker-compose up -d
```

This starts: MySQL, MongoDB, Redis, Zookeeper, Kafka, and Kafka UI.

Verify all containers are healthy:
```bash
docker-compose ps
```

Kafka UI available at: `http://localhost:9090`

### Step 3 — Set Your OpenAI API Key

**Linux / macOS:**
```bash
export OPENAI_API_KEY=sk-your-actual-key-here
```

**Windows (CMD):**
```cmd
set OPENAI_API_KEY=sk-your-actual-key-here
```

> **No OpenAI key?** The other 6 services work independently. Only `ai-diagnosis-service` needs it.

### Step 4 — Build All Services

```bash
mvn clean install -DskipTests
```

### Step 5 — Start Services (in order)

Open **8 separate terminals** and run each:

```bash
# Terminal 1 — Service Registry (start this FIRST)
cd service-registry && mvn spring-boot:run

# Terminal 2 — API Gateway
cd api-gateway && mvn spring-boot:run

# Terminal 3 — Auth Service
cd auth-service && mvn spring-boot:run

# Terminal 4 — Patient Service
cd patient-service && mvn spring-boot:run

# Terminal 5 — Appointment Service
cd appointment-service && mvn spring-boot:run

# Terminal 6 — AI Diagnosis Service
cd ai-diagnosis-service && mvn spring-boot:run

# Terminal 7 — Notification Service
cd notification-service && mvn spring-boot:run
```

Eureka Dashboard: `http://localhost:8761` — wait until all services appear as `UP`.

---

## API Reference

All requests go through the **API Gateway at port 8080**.

### Auth Endpoints (No token required)

#### Register a new user
```http
POST http://localhost:8080/api/auth/register
Content-Type: application/json

{
  "fullName": "Rahul Sharma",
  "email": "rahul@example.com",
  "password": "password123",
  "role": "PATIENT"
}
```

**Roles:** `PATIENT`, `DOCTOR`, `ADMIN`

#### Login
```http
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "email": "rahul@example.com",
  "password": "password123"
}
```

**Response:**
```json
{
  "accessToken": "eyJhbGci...",
  "refreshToken": "eyJhbGci...",
  "tokenType": "Bearer",
  "email": "rahul@example.com",
  "role": "PATIENT",
  "fullName": "Rahul Sharma"
}
```

> Copy the `accessToken`. Add it as `Authorization: Bearer <token>` for all subsequent requests.

#### Refresh Token
```http
POST http://localhost:8080/api/auth/refresh
Content-Type: application/json

{ "refreshToken": "eyJhbGci..." }
```

#### Logout
```http
POST http://localhost:8080/api/auth/logout
Authorization: Bearer <your-token>
```

---

### Patient Endpoints

#### Register a Patient Profile
```http
POST http://localhost:8080/api/patients
Authorization: Bearer <token>
Content-Type: application/json

{
  "fullName": "Rahul Sharma",
  "email": "rahul@example.com",
  "phone": "+91-9876543210",
  "dateOfBirth": "1995-06-15",
  "gender": "MALE",
  "bloodGroup": "O+",
  "allergies": "Penicillin",
  "chronicConditions": "Hypertension",
  "emergencyContactName": "Priya Sharma",
  "emergencyContactPhone": "+91-9876543211",
  "address": "123 MG Road, Bangalore, Karnataka"
}
```

#### Get Patient by ID
```http
GET http://localhost:8080/api/patients/1
Authorization: Bearer <token>
```

#### Search Patients
```http
GET http://localhost:8080/api/patients/search?keyword=rahul
Authorization: Bearer <token>
```

#### Update Patient
```http
PUT http://localhost:8080/api/patients/1
Authorization: Bearer <token>
Content-Type: application/json

{
  "phone": "+91-9999999999",
  "allergies": "Penicillin, Sulfa drugs"
}
```

---

### Appointment Endpoints

#### Book an Appointment
```http
POST http://localhost:8080/api/appointments
Authorization: Bearer <token>
Content-Type: application/json

{
  "patientId": 1,
  "patientName": "Rahul Sharma",
  "patientEmail": "rahul@example.com",
  "doctorId": 101,
  "doctorName": "Dr. Anjali Gupta",
  "specialization": "Cardiology",
  "appointmentDateTime": "2026-05-15T10:00:00",
  "durationMinutes": 30,
  "type": "IN_PERSON",
  "reasonForVisit": "Chest pain and shortness of breath"
}
```

**Types:** `IN_PERSON`, `VIRTUAL`, `HOME_VISIT`

#### Get Doctor's Schedule
```http
GET http://localhost:8080/api/appointments/doctor/101/schedule?start=2026-05-15T00:00:00&end=2026-05-15T23:59:59
Authorization: Bearer <token>
```

#### Update Appointment Status
```http
PATCH http://localhost:8080/api/appointments/1/status
Authorization: Bearer <token>
Content-Type: application/json

{
  "status": "COMPLETED",
  "doctorNotes": "Patient showed signs of mild hypertension. Prescribed medication and follow-up in 2 weeks."
}
```

**Statuses:** `SCHEDULED`, `CONFIRMED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`, `NO_SHOW`

---

### AI Diagnosis Endpoints

#### Run AI Symptom Analysis
```http
POST http://localhost:8080/api/diagnosis/analyze
Authorization: Bearer <token>
Content-Type: application/json

{
  "patientId": 1,
  "patientName": "Rahul Sharma",
  "symptoms": ["persistent headache", "blurred vision", "high blood pressure reading 150/90"],
  "age": "30",
  "gender": "Male",
  "existingConditions": "None",
  "currentMedications": "None",
  "additionalNotes": "Symptoms started 3 days ago"
}
```

**Sample AI Response:**
```json
{
  "id": "665a1b2c3d4e5f6a7b8c9d0e",
  "patientId": 1,
  "reportedSymptoms": ["persistent headache", "blurred vision", "high blood pressure reading 150/90"],
  "aiAnalysis": "The reported symptoms of persistent headache, blurred vision, and elevated blood pressure readings may indicate hypertensive urgency or early-stage hypertension...",
  "possibleConditions": ["Hypertensive Urgency", "Essential Hypertension", "Tension Headache"],
  "urgencyLevel": "HIGH",
  "recommendedTests": ["Complete Blood Count", "Kidney Function Test", "ECG", "Fundoscopy"],
  "lifestyleAdvice": "Reduce sodium intake, avoid stress, regular 30-min walks, monitor BP daily...",
  "disclaimer": "This is an AI-generated preliminary analysis and NOT a medical diagnosis. Please consult a licensed healthcare professional.",
  "status": "COMPLETED"
}
```

#### Get Patient Diagnosis History
```http
GET http://localhost:8080/api/diagnosis/patient/1
Authorization: Bearer <token>
```

#### Get All Critical Cases (Admin/Doctor)
```http
GET http://localhost:8080/api/diagnosis/critical
Authorization: Bearer <token>
```

---

## 📁 Project Structure

```
meditrack-pro/
├── pom.xml                         ← Root multi-module POM
├── docker-compose.yml              ← All infrastructure
├── README.md
├── ARCHITECTURE.md
│
├── service-registry/               ← Eureka Server (Port 8761)
│   └── src/main/
│       ├── java/.../ServiceRegistryApplication.java
│       └── resources/application.yml
│
├── api-gateway/                    ← Spring Cloud Gateway (Port 8080)
│   └── src/main/java/.../
│       ├── ApiGatewayApplication.java
│       └── filter/
│           ├── AuthenticationFilter.java
│           └── JwtUtil.java
│
├── auth-service/                   ← JWT Auth (Port 8081)
│   └── src/main/java/.../
│       ├── config/SecurityConfig.java
│       ├── config/RedisConfig.java
│       ├── controller/AuthController.java
│       ├── dto/AuthDto.java
│       ├── entity/User.java + Role.java
│       ├── repository/UserRepository.java
│       ├── service/AuthService.java
│       └── util/JwtUtil.java
│
├── patient-service/                ← Patient CRUD (Port 8082)
│   └── src/main/java/.../
│       ├── config/KafkaProducerConfig.java
│       ├── config/RedisConfig.java
│       ├── controller/PatientController.java
│       ├── dto/PatientDto.java
│       ├── entity/Patient.java + enums
│       ├── exception/GlobalExceptionHandler.java
│       ├── kafka/PatientEvent.java + PatientEventProducer.java
│       ├── repository/PatientRepository.java
│       └── service/PatientService.java
│
├── appointment-service/            ← Appointments (Port 8083)
│   └── src/main/java/.../
│       ├── config/KafkaProducerConfig.java + RedisConfig.java
│       ├── controller/AppointmentController.java
│       ├── dto/AppointmentDto.java
│       ├── entity/Appointment.java + enums
│       ├── exception/GlobalExceptionHandler.java
│       ├── kafka/AppointmentEvent.java + AppointmentEventProducer.java
│       ├── repository/AppointmentRepository.java
│       └── service/AppointmentService.java
│
├── ai-diagnosis-service/           ← Spring AI (Port 8084)
│   └── src/main/java/.../
│       ├── config/SpringAiConfig.java + KafkaProducerConfig.java
│       ├── controller/DiagnosisController.java
│       ├── dto/DiagnosisDto.java
│       ├── entity/DiagnosisReport.java + DiagnosisStatus.java
│       ├── kafka/DiagnosisEvent.java + DiagnosisEventProducer.java
│       ├── repository/DiagnosisReportRepository.java
│       └── service/DiagnosisService.java
│
└── notification-service/           ← Kafka Consumer (Port 8085)
    └── src/main/java/.../
        ├── config/KafkaConsumerConfig.java
        ├── consumer/NotificationConsumer.java
        ├── entity/Notification.java
        ├── repository/NotificationRepository.java
        └── service/NotificationService.java
```

---

## 🔧 Configuration

### Database Credentials (default)
```yaml
MySQL:
  username: root
  password: root

MongoDB:
  uri: mongodb://localhost:27017

Redis:
  host: localhost
  port: 6379
```

To change, update the respective `application.yml` in each service.

### JWT Configuration
```yaml
# Shared across auth-service and api-gateway
jwt:
  secret: meditrackPro2025SecretKeyForJWTTokenGenerationAndValidation
  access-token-expiry: 900000     # 15 minutes
  refresh-token-expiry: 604800000 # 7 days
```

---

## 💡 Key Interview Discussion Points

These are excellent topics to discuss during your interview:

1. **Why microservices?** — Independent deployability, technology flexibility, team scalability
2. **Why Kafka over REST for notifications?** — Decoupling, async processing, guaranteed delivery, replay capability
3. **Why Redis for caching?** — Sub-millisecond read latency, reduces MySQL load on hot data (patient profiles)
4. **Why MongoDB for AI reports?** — Flexible schema (AI output varies), no joins needed, native JSON documents
5. **JWT refresh token rotation** — Access tokens expire in 15 min (security), refresh tokens live in Redis (easy invalidation on logout)
6. **Gateway JWT validation** — Centralised auth check avoids duplicating security logic in every service
7. **Spring AI prompt engineering** — Structured JSON output prompting + temperature 0.3 for factual, reproducible medical responses
8. **Idempotent Kafka producer** — `ENABLE_IDEMPOTENCE_CONFIG=true` prevents duplicate messages on retries
9. **@CacheEvict strategy** — Cache invalidated on every update to prevent stale data
10. **@Transactional** — All multi-step DB operations are atomic to prevent partial writes

---

## 🐛 Troubleshooting

| Issue | Solution |
|---|---|
| Service not showing in Eureka | Wait 30s after startup; check `spring.application.name` |
| `401 Unauthorized` | Token expired (15 min); use `/api/auth/refresh` |
| `409 Conflict` on appointment | Doctor slot already booked at that time |
| AI service returns default response | Check `OPENAI_API_KEY` env var is set |
| Kafka consumer not receiving | Ensure Kafka container is healthy: `docker logs meditrack-kafka` |
| Redis connection refused | Check Redis container: `docker-compose ps` |
| MySQL table not created | JPA `ddl-auto: update` creates on first startup |

---

## contributing

1. Fork the project
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

---

> ⭐ If this project helped you, please give it a star on GitHub!
