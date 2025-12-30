# CoworKX Backend (Spring Boot)

Backend API for **CoworKX** coworking spaces platform.

---

## 🚀 Stack
- Java 17
- Spring Boot 3.2.x
- Spring Security + JWT
- PostgreSQL
- Flyway
- Swagger (springdoc-openapi)

---

## 📁 Project Structure

```txt
src/main/java/ma/coworkx/
├── auth/                    # JWT authentication
├── config/                  # Configuration (Security, OpenAPI, ExceptionHandler)
├── coworking/
│   ├── payment/             # Payment module
│   ├── reservation/         # Reservation module
│   ├── room/                # Room module
│   └── space/               # CoworkingSpace module
└── user/                    # User module

src/main/resources/
├── db/migration/            # Flyway migrations
└── application.properties   # Configuration
````

---

## 🐳 Run with Docker

### Option A: Database only (PostgreSQL)

Start PostgreSQL:

```bash
docker compose up -d
```

Stop:

```bash
docker compose down
```

---

### Option B: Full stack (PostgreSQL + Backend)

Build and start everything:

```bash
docker compose -f docker-compose.full.yml up -d --build
```

Stop:

```bash
docker compose -f docker-compose.full.yml down
```

---

## 📖 API Documentation (Swagger)

Once the app is running:

* Swagger UI: `http://localhost:8080/swagger-ui.html`
* OpenAPI JSON: `http://localhost:8080/v3/api-docs`

---

## 🔐 Environment Variables

The backend uses environment variables (recommended for Docker & CI):

| Variable                     | Description          | Example                                   |
| ---------------------------- | -------------------- | ----------------------------------------- |
| `SPRING_DATASOURCE_URL`      | PostgreSQL JDBC URL  | `jdbc:postgresql://postgres:5432/coworkx` |
| `SPRING_DATASOURCE_USERNAME` | DB username          | `postgres`                                |
| `SPRING_DATASOURCE_PASSWORD` | DB password          | `postgres`                                |
| `SECURITY_JWT_SECRET_KEY`    | JWT secret key       | `change_me_super_secret_value`            |
| `SECURITY_JWT_EXPIRATION_MS` | JWT expiration in ms | `86400000`                                |

> ⚠️ Do NOT commit real secrets to GitHub.
> Use `.env` locally and keep it ignored by git.

---

## 🧩 Flyway Migrations

Migrations are located in:

* `src/main/resources/db/migration/`

Flyway runs automatically on application startup.

---

## 🏗 Build

If you have Maven installed:

```bash
mvn clean package
```

The JAR will be generated in:

* `target/coworkx-1.0.0.jar`

---

## 🛠 Troubleshooting

### Backend cannot connect to DB

Make sure you use the correct host:

* **Inside Docker Compose**: use `postgres`
  Example: `jdbc:postgresql://postgres:5432/coworkx`
* **From your PC (outside Docker)**: use `localhost`

### JWT placeholder not found error

Make sure you provide:

* `SECURITY_JWT_SECRET_KEY`
* `SECURITY_JWT_EXPIRATION_MS`

---

## 📄 License

MIT (update if needed)

```
