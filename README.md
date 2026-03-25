# Interbank Payment Service

A robust microservice built with Spring Boot that handles interbank payment operations. This service leverages PostgreSQL for persistent data storage, Redis for caching, and Apache Kafka for asynchronous, event-driven messaging.

## Tech Stack

- **Java 17**
- **Spring Boot 4.0.3**
- **PostgreSQL** (Database)
- **Redis** (Data caching & serialization)
- **Apache Kafka** (Event messaging)
- **Maven** (Build Tool)
- **Docker & Docker Compose** (Containerization & Local Infrastructure)

## Prerequisites

- **Java 17** or higher
- **Docker** and **Docker Compose**
- **Maven** (or simply use the provided `./mvnw` wrapper)

## Getting Started

### 1. Start Infrastructure Services
The service depends on Postgres, Redis, and Kafka. A Docker Compose file is provided to run these dependencies locally.

Start the infrastructure containers in the background:
```bash
docker-compose up -d
```

### 2. Run the Application
You can build and run the Spring Boot application using the embedded Maven wrapper:

```bash
./mvnw spring-boot:run
```

The application will start and automatically connect to the local Docker infrastructure components.

### 3. API Endpoints & Testing
A Postman collection (`interbank-payment-service.postman_collection.json`) is included in the root directory to facilitate local API testing.
- Open Postman.
- Import the collection file.
- Use the predefined requests to interact with the service endpoints (e.g., fetching payments, updating transfer statuses).

## Monitoring (Kafka UI)
Depending on your `docker-compose.yml` configuration, Kafka UI or similar monitoring tools might be available to inspect the messaging queues.

## License
This project is for internal use.
