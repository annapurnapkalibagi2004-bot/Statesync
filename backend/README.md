# StateSync Backend (Spring Boot 3 + MySQL 8)

## Overview
Provides JWT-secured REST APIs and STOMP WebSocket real-time synchronization notifications for StateSync Web.

## Prerequisites
- Java 21+ (tested on JDK 25)
- Apache Maven 3.9+
- MySQL 8.0+ running with `statesync_db` created (`database/schema.sql` and `database/tables.sql`)

## Configuration
Set environment variables or edit `src/main/resources/application.properties`:
- `DB_URL` (default: `jdbc:mysql://localhost:3306/statesync_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (default: `root`)
- `JWT_SECRET` (at least 32 characters)

## Run Commands
```bash
mvn clean test
mvn spring-boot:run
```
