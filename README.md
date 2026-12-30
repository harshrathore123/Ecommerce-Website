# Shopping Microservices

A backend-based Shopping application built using Java, Spring Boot, Spring Cloud, and Microservices Architecture.

## Tech Stack

- Java 17
- Spring Boot
- Spring Cloud
- Spring Cloud Gateway
- Netflix Eureka
- Spring Security
- JWT Authentication
- Apache Kafka
- MySQL
- Maven
- Docker

## Microservices Architecture

| Service | Port | Responsibility |
|---|---:|---|
| Eureka Server | 8761 | Service Discovery |
| API Gateway | 8080 | Routing and JWT Validation |
| User Service | 8081 | User Management |
| Product Service | 8082 | Product Management |
| Order Service | 8083 | Order Management |
| Auth Service | 8085 | Authentication and Authorization |
| Email Service | 8086 | Email Notifications |

## Key Features

- Microservices-based architecture.
- Centralized API Gateway.
- Service registration and discovery using Eureka.
- JWT-based authentication and authorization.
- User registration and login.
- Access token and refresh token management.
- Logout and refresh token revocation.
- Role-based authorization.
- Forgot password and OTP-based password reset.
- Kafka-based asynchronous event communication.
- Docker-based service deployment.

## API Gateway Security

Protected routes require a valid JWT Bearer token.

- Requests without a token are rejected.
- Valid JWT tokens are accepted.
- Invalid JWT tokens are rejected.

## Configuration

Configure the following environment variable in Auth Service and API Gateway:

`JWT_SECRET_BASE64`

Both services must use the same Base64-encoded secret.

Do not commit passwords, JWT secrets, API keys, or other credentials.

## Running the Project

1. Start Eureka Server.
2. Start the required infrastructure services such as MySQL and Kafka.
3. Start User, Product, Order, Email, and Auth services.
4. Start API Gateway.
5. Access application APIs through the API Gateway at `http://localhost:8080`.

## Testing

API endpoints can be tested using Postman.

Authentication, refresh token, logout, revoked refresh token, and Gateway JWT validation flows have been tested.

## Author

Shopping Microservices Project
