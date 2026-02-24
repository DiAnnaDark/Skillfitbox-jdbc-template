# SkillFitBox – JDBC Template Refactor

SkillFitBox is a Spring Boot application for managing a fitness center.  
The system provides both REST API and a web UI for managing clients, trainers, lockers, and additional services.

## Project Overview

This version includes a full refactor of the persistence layer:

- Migration from Native JDBC to Spring JDBC Template
- Implementation of RowMapper for entity mapping
- Removal of legacy DatabaseConfig and FlywayConfig
- Transaction management using @Transactional
- Flyway migration V3 for adding a price field to additional services
- UI updates to display service prices

## Entity Relationships

- Trainer → Client (One-to-Many)
- Client → Locker (One-to-One)
- Client → AdditionalService (Many-to-Many)

## Technology Stack

- Java 17
- Spring Boot 3
- Spring JDBC Template
- PostgreSQL
- Flyway
- FreeMarker
- Maven

## Running the Application

Build the project:


mvn clean compile


Run the application:


mvn spring-boot:run


Application URL:


http://localhost:8090


Swagger UI:


http://localhost:8090/swagger-ui.html


## Database Configuration

Default configuration:

- Database: postgres
- Schema: public
- Username: postgres

Flyway automatically executes database migrations.

## Features

- Full CRUD support for all entities
- Transaction-safe operations
- Price support for additional services (INTEGER, NOT NULL, default 0)
- REST API and Web UI support
