# Technical Assessment - Bank and Gradebook Systems

This directory contains the completed source code, JAR artifacts, and comprehensive documentation for both the Bank Account Management System (Assignment 1) and the Student Gradebook System (Assignment 2).

## Quick Start (How to Run Locally)

You don't need compilation tools like Maven or Gradle to test the functionality. Both systems have been pre-packaged as executable JARs.

> **Note on Java**: You must have Java 17+ installed. If you get a "Unable to locate a Java Runtime" error on Mac, ensure your terminal is loaded with the correct path (e.g., run `source ~/.zshrc` if we just installed it via Homebrew).

### 1. Run the Bank System Demo
Navigate to the root of the project in your terminal and execute:
```bash
java -jar assignment1-bank/bank-system.jar
```

### 2. Run the Gradebook System Demo
Navigate to the root of the project in your terminal and execute:
```bash
java -jar assignment2-gradebook/gradebook-system.jar
```

---

## Documentation

The full architectural breakdown, API endpoints, and production deployment plans are available in the `docs/` directory:

1. [API Documentation & Class Diagrams](docs/api_documentation.md)
   - Contains UML diagrams, public surface areas, and business rule descriptions.
2. [Deployment Plan](docs/deployment_plan.md)
   - Contains containerization strategies, Spring Boot REST mappings, database migration plans, and logging strategies.

## Key Engineering Decisions

* **Thread Safety & ACID**: The Bank System employs canonical Lock Ordering (preventing deadlocks in transfers) and Rollback semantics entirely in-memory using `ReentrantLock` and `ConcurrentHashMap`.
* **Clean Code & SOLID**: All rule constants are strictly typed inside enum classes (`AccountType`, `GradingCategory`) preventing magic number scatter.
* **Resilience**: Full constructor-based validation (`Objects.requireNonNull()`, parameter sanity checks) causing application to fail-fast on malformed initialization.
* **Production Observability**: Standard `java.util.logging.Logger` is used in service-layer logic to communicate domain events instead of `System.out.println`.
