# Real-World Deployment Plan

This document outlines the deployment strategy for transitioning the **Bank Account Management System** and the **Student Gradebook System** from standalone console applications to production-ready deployed services.

## 1. Current Packaging State

Both applications have been packaged as executable Java JARs. This is the first step toward containerization and deployment.

- **Bank System**: `assignment1-bank/bank-system.jar`
- **Gradebook System**: `assignment2-gradebook/gradebook-system.jar`

### Running the Artifacts Locally
To run the packaged systems locally:
```bash
# Bank System
java -jar assignment1-bank/bank-system.jar

# Gradebook System
java -jar assignment2-gradebook/gradebook-system.jar
```

*Note: Both applications are configured with `java.util.logging` out of the box. You will see structured `INFO`, `WARNING`, and `SEVERE` logs emitted to standard error by default.*

---

## 2. API Integration Strategy (Spring Boot REST)

To make these systems available for real-world use (e.g., front-end web apps, mobile apps, other microservices), they should be wrapped in a REST API. We recommend **Spring Boot 3.x**.

### Why the architecture is ready for REST
The core logic resides entirely in `BankService` and `GradeBookService`. These services use standard Java types, throw `IllegalArgumentException` on invalid inputs, and return clear domain objects (`Transaction`, `CourseGradeResult`). This makes wrapping them in HTTP controllers trivial.

### Mapping Services to Endpoints

#### Bank System Endpoints (Example)
1. **POST** `/api/v1/accounts` -> `@RequestBody AccountCreationDto` -> Calls `BankService.openAccount(name, type, amount)`
2. **POST** `/api/v1/transactions/deposit` -> Calls `BankService.deposit(accountId, amount)`
3. **POST** `/api/v1/transactions/withdraw` -> Calls `BankService.withdraw(accountId, amount)`
4. **POST** `/api/v1/transactions/transfer` -> Calls `BankService.transfer(fromAcct, toAcct, amount)`
5. **GET** `/api/v1/accounts/{id}/statement` -> Calls `BankService.generateMonthlyStatement()` (Returns text/plain or JSON mapped response)

#### Global Exception Handling
A `@ControllerAdvice` in Spring Boot can cleanly catch `IllegalArgumentException` thrown by our Service classes and translate them into `HTTP 400 Bad Request` responses, preventing internal server errors (`HTTP 500`) for user mistakes.

```java
@ExceptionHandler(IllegalArgumentException.class)
public ResponseEntity<String> handleValidationErrors(IllegalArgumentException ex) {
    return ResponseEntity.badRequest().body(ex.getMessage());
}
```

---

## 3. Persistent Data Storage Strategy

Currently, state is held in memory (e.g., `ConcurrentHashMap` for accounts). 

### Bank System Phase 2
- **Database**: PostgreSQL or MySQL for ACID compliance.
- **ORM**: JPA / Hibernate. 
- **Migration**: Replacing `ConcurrentHashMap` with a Spring Data JPA `AccountRepository`. The `ReentrantLock` logic can be replaced by Database-level Row Locks (`SELECT ... FOR UPDATE` via JPA `@Lock(LockModeType.PESSIMISTIC_WRITE)`) to maintain the exact same concurrent safety and deadlock-prevention order achieved in the memory model.

### Gradebook System Phase 2
- **Database**: PostgreSQL (relational structure maps perfectly to Student -> Course -> Assignments).
- **Migration**: Entities will need `@Entity` annotations. The `getPercentage()` calculations can remain in Java, but complex GPA aggregations could potentially be moved to SQL views for performance on large student bodies.

---

## 4. Containerization (Docker)

To ensure consistent environments across Dev, Staging, and Production, the JARs should be containerized.

### Dockerfile Template
```dockerfile
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY target/bank-system.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

## 5. Observability and Logging

- **Logging**: We have integrated `java.util.logging`. In production, this should be routed to a centralized log aggregator (e.g., ELK stack, Datadog, Splunk) allowing alerting on `SEVERE` or frequent `WARNING` logs (like failed transfers).
- **Metrics**: Expose Java metrics using Micrometer / Spring Boot Actuator to monitor transfer failure rates, total account balances, and thread contentions.
