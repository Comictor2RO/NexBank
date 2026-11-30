# NexBank Backend: Architecture and Dependencies

This document explains how the backend is organised (a **modular monolith**) and what each dependency in `pom.xml` is for. Read it before creating your first class.

---

## 1. What is a modular monolith?

The backend is **one Spring Boot application**, started as one process and connected to **one PostgreSQL database**. The code is split into **modules**, one per business domain. Each module has a public part that other modules may use and a private part that they may not.

**Why not microservices?**
- Simpler to develop and debug for a team of 4.
- A bank transfer stays inside a single database transaction (`@Transactional`), with no eventual consistency between services.
- If a module grows too large, it can be extracted into its own service later, because its dependencies are already explicit.

The only separate service is **face recognition** (Python, outside this repository). The backend calls it over HTTP inside the internal Docker network.

We use **Spring Modulith** to enforce the boundaries automatically.

---

## 2. Package layout

Base package: `com.nextbank.nexbankbackend`
Path: `src/main/java/com/nextbank/nexbankbackend/`

> **Rule:** Spring Modulith treats every **direct sub-package** of the base package as a module.

```
com.nextbank.nexbankbackend
├── NexBankBackendApplication.java
├── auth/            login, registration, JWT, 2FA
├── users/           profile and settings
├── accounts/        bank accounts
├── cards/           virtual cards
├── transactions/    transfers and history
├── savings/         savings accounts and goals
├── split/           expense groups (Tricount-like)
├── statements/      PDF statements
├── notifications/   emails and alerts
├── aichat/          AI assistant
└── shared/          common code (exceptions, security config, utilities)
```

`aichat` has no hyphen because Java package names cannot contain one.

### Structure of a single module (example: `accounts`)

```
accounts/
├── AccountService.java        public API (the only thing other modules call)
├── AccountDto.java            public DTOs
├── AccountOpened.java         public event (record)
└── internal/
    ├── Account.java           JPA entity
    ├── AccountRepository.java
    ├── AccountServiceImpl.java
    ├── AccountController.java
    └── AccountMapper.java     MapStruct mapper
```

**Convention we use:**
- Classes in the **module root package** (`accounts`) are **public**: services, DTOs, events.
- Classes in **sub-packages** (`accounts.internal`) are **private** to the module.
- Controllers, repositories, entities and mappers always go in `internal`.

---

## 3. Rules

1. **No cross-module access to internals.** `transactions` must never use `AccountRepository` or the `Account` entity. It calls `AccountService`.
2. **Modules talk through public services or events.**
   - Direct call: `transactions` -> `AccountService.debit(...)`.
   - Event: `transactions` publishes `TransferCompleted`; `notifications` listens with `@ApplicationModuleListener`. The publisher does not know the listener exists.
3. **Each module owns its tables.** No SQL `JOIN` across tables of different modules. Keep only ID references and load the data through the other module's API.
4. **No circular dependencies.** If `accounts` depends on `users`, then `users` must not depend on `accounts`. Modulith detects cycles.
5. **Money is always `BigDecimal`** (`NUMERIC` in the database), never `float` or `double`.
6. **Financial operations are atomic** (`@Transactional`) and protected against double submission with an idempotency key.
7. **Never expose entities in controllers.** Use DTOs, mapped with MapStruct, validated with Bean Validation.

### Automatic verification

A test fails the build if someone breaks the boundaries. Place it in `src/test/java/com/nextbank/nexbankbackend/`:

```java
class ModularityTests {
    @Test
    void verifyModules() {
        ApplicationModules.of(NexBankBackendApplication.class).verify();
    }
}
```

---

## 4. Database migrations (Flyway)

Migrations live in one place, because there is one database:

```
src/main/resources/db/migration/
```

Naming: `V<number>__<module>_<description>.sql`, for example:
- `V1__auth_create_users.sql`
- `V2__accounts_create_accounts.sql`

Never edit a migration that was already merged. Add a new one instead.

---

## 5. Configuration

We do **not** use `application.properties`. All configuration comes from **environment variables**, injected by Docker from a `.env` file.

- Spring Boot maps variables automatically: `SPRING_DATASOURCE_URL` -> `spring.datasource.url`, `SPRING_MAIL_HOST` -> `spring.mail.host`, and so on.
- Custom properties use the same relaxed binding: `JWT_SECRET` is read with `@Value("${jwt.secret}")`.
- `.env` must be in `.gitignore`. Only `.env.example` (without real values) goes into the repository.
- To run from IntelliJ without Docker, set the variables in the Run Configuration (`Environment variables`).
- Tests use Testcontainers (a real PostgreSQL started automatically), so they do not depend on your environment variables.

---

## 6. Dependencies

Java version: **25**. Parent: **Spring Boot 4.1.3**. Spring Modulith version: **2.1.1** (BOM imported in `dependencyManagement`).

### 6.1 Application (compile scope)

| Dependency | Purpose |
|---|---|
| `spring-boot-starter-webmvc` | REST API (controllers, JSON) |
| `spring-boot-starter-security` | Authentication, authorization, endpoint protection |
| `spring-boot-starter-validation` | Bean Validation on DTOs |
| `spring-boot-starter-data-jpa` | Spring Data JPA with Hibernate (ORM) |
| `spring-boot-starter-flyway` | Flyway integration with Spring Boot |
| `flyway-database-postgresql` | Flyway support for PostgreSQL |
| `spring-boot-starter-mail` | Java Mail Sender, verification emails |
| `spring-boot-starter-actuator` | Health and metrics endpoints |
| `springdoc-openapi-starter-webmvc-ui` (3.2.0) | OpenAPI docs and Swagger UI (**development only, disabled in production**) |
| `jjwt-api` (0.13.0) | JWT API (access and refresh tokens) |
| `bucket4j_jdk17-core` (8.23.0) | Rate limiting on login, verification codes and transfers |
| `caffeine` | In-memory cache (used for rate-limit buckets and short-lived data) |
| `mapstruct` (1.6.3) | Entity <-> DTO mapping (annotations) |
| `openpdf` (3.0.6) | PDF statement generation |

### 6.2 Spring Modulith

| Dependency | Scope | Purpose |
|---|---|---|
| `spring-modulith-starter-core` | compile | Module detection and verification |
| `spring-modulith-starter-jpa` | compile | Event publication registry persisted with JPA |
| `spring-modulith-observability-api` | compile | Observability API |
| `spring-modulith-actuator` | runtime | Actuator endpoint describing modules |
| `spring-modulith-observability-core` | runtime | Tracing of module interactions |
| `spring-modulith-runtime` | runtime | Runtime support for the above |
| `spring-modulith-starter-test` | test | Module tests and `ApplicationModules.verify()` |

### 6.3 Runtime only

| Dependency | Purpose |
|---|---|
| `postgresql` | JDBC driver |
| `jjwt-impl` (0.13.0) | JWT implementation |
| `jjwt-gson` (0.13.0) | JSON serialization for JJWT |
| `spring-boot-devtools` (optional) | Automatic restart during development |

**Why `jjwt-gson` and not `jjwt-jackson`?** Spring Boot 4 uses Jackson 3 (`tools.jackson`). `jjwt-jackson` depends on Jackson 2 (`com.fasterxml`), which would put two Jackson versions on the classpath. Gson avoids that.

### 6.4 Build-time only

| Dependency | Purpose |
|---|---|
| `lombok` (optional) | Reduces boilerplate (`@Getter`, `@Builder`, ...) |
| `mapstruct-processor` | Generates MapStruct mappers |
| `lombok-mapstruct-binding` (0.2.0) | Makes Lombok and MapStruct work together |

The processors are declared in `annotationProcessorPaths` of `maven-compiler-plugin`, in this order: **Lombok, lombok-mapstruct-binding, mapstruct-processor**. Do not move `mapstruct-processor` back into `<dependencies>`: when `annotationProcessorPaths` is set, Maven ignores processors found on the classpath.

### 6.5 Test

| Dependency | Purpose |
|---|---|
| `spring-boot-starter-*-test` (actuator, data-jpa, flyway, mail, security, validation, webmvc) | JUnit 5, Mockito, MockMvc and slice-test support |
| `spring-boot-testcontainers` | Testcontainers integration with Spring Boot |
| `testcontainers-junit-jupiter` | Testcontainers with JUnit 5 |
| `testcontainers-postgresql` | PostgreSQL container for integration tests |

Test priority: **money logic** (transfers, balances, Split calculation).

---

## 7. Known warnings

When reloading Maven you may see `401` warnings for `flyway-community-db-support` (GitHub Packages) and `MavenFeed` (Redgate). They are Flyway's optional repositories that require authentication. They are harmless: all our dependencies come from Maven Central.

---

## 8. Getting started checklist

1. Install JDK 25 and set it as the project SDK in IntelliJ.
2. Reload Maven (`Ctrl+Shift+O` in `pom.xml`).
3. Create your module package under `com.nextbank.nexbankbackend`, with an `internal` sub-package.
4. Add your Flyway migration in `db/migration`, prefixed with the module name.
5. Run `ModularityTests` before pushing.
