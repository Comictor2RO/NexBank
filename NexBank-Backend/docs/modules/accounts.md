# Module: accounts

Handover notes for the `accounts` module. Goal: if one backend developer is blocked, the other can pick up the work from here.

- **Branch:** `feat/virtual-cards`
- **Author:** mcecchel
- **Last updated:** 2026-12-03
- **Status:** service layer done and tested. No REST controller yet.

## 1. What the module does

Each user has exactly one bank account, created at registration. The account is the owner of the user's virtual cards. Balance and currency do **not** live on the account: they live on each card (added later by the `cards` module).

Model: `User 1 -> 1 Account 1 -> N Cards`.

## 2. Files touched

| File | Visibility | Purpose |
|---|---|---|
| `accounts/AccountService.java` | public | Contract used by other modules |
| `accounts/AccountDto.java` | public | Record returned to other modules |
| `accounts/internal/Account.java` | private | JPA entity, table `accounts` |
| `accounts/internal/AccountStatus.java` | private | Enum: `ACTIVE`, `FROZEN`, `CLOSED` |
| `accounts/internal/AccountRepository.java` | private | Spring Data JPA repository |
| `accounts/internal/AccountMapper.java` | private | MapStruct mapper, entity to DTO |
| `accounts/internal/AccountServiceImpl.java` | private | Business logic, `@Transactional` |
| `db/migration/V1__accounts_create_accounts.sql` | - | Creates the `accounts` table |
| `src/test/.../AccountServiceIntegrationTest.java` | test | 4 integration tests on real PostgreSQL |

Paths are relative to `src/main/java/com/nextbank/nexbankbackend/` (code), `src/main/resources/` (migration) and `src/test/java/com/nextbank/nexbankbackend/` (test).

No existing file written by others was modified.

## 3. Public API (what other modules may call)

```java
AccountDto createAccountFor(UUID ownerUserId);
Optional<AccountDto> findByOwnerUserId(UUID ownerUserId);
```

`AccountDto` fields: `id`, `ownerUserId`, `status` (String), `createdAt`.

- `createAccountFor` throws `ConflictException` (HTTP 409) if the user already has an account.
- `status` is a `String` on purpose: the enum is private to `internal`, and a public type cannot expose a private one.

## 4. Technical decisions

1. **One account per user.** Enforced by a `UNIQUE` constraint on `owner_user_id`, not only in Java.
2. **Duplicate protection under concurrency.** `existsByOwnerUserId` alone is not safe: two simultaneous requests can both pass the check. The `UNIQUE` constraint is the real guarantee. The service uses `saveAndFlush` inside a `try` and converts `DataIntegrityViolationException` into `ConflictException`. With a plain `save` the violation would surface at commit, outside the `try`.
3. **No foreign key to users.** The README forbids sharing tables across modules. `owner_user_id` is just an ID.
4. **UUID for all IDs.** Generated in Java (`UUID.randomUUID()`), not by the database.
5. **Optimistic locking.** `@Version` on the entity, `version` column in the table.
6. **Status stored as text.** `@Enumerated(EnumType.STRING)`, so reordering the enum cannot corrupt data.
7. **Entity is package-private** and never leaves the module. Other modules receive `AccountDto` only.
8. **Immutable fields.** `ownerUserId` and `createdAt` have `updatable = false`.
9. **Migration numbering.** `V1` belongs to accounts. The next migration (cards or others) must use `V2` or higher. Never edit a merged migration.

## 5. Assumptions to confirm

- **User ID type is UUID.** The JWT subject is a `String` (see `JwtAuthFilter`), so callers must use `UUID.fromString(...)`. If the users module picks another type, add a new migration. Do not edit `V1`.

## 6. Tests

`AccountServiceIntegrationTest` (real PostgreSQL via Testcontainers) covers:

- account creation returns `ACTIVE`
- second account for the same user throws `ConflictException`
- lookup of a user without an account returns empty
- lookup of a user with an account returns it

It sets `jwt.secret` itself, so it does not need the `JWT_SECRET` environment variable.

## 7. How to run locally

- JDK **25** is required. Installed with SDKMAN: `sdk install java 25.0.5.1+2-tem`.
- Docker must be running (Testcontainers).
- `export JWT_SECRET="<at least 32 bytes>"` before `./mvnw test`. See the open issue below.

```bash
./mvnw test
./mvnw test -Dtest=AccountServiceIntegrationTest
```

## 8. Open points and handover

| Point | Owner | Notes |
|---|---|---|
| Call `AccountService.createAccountFor(userId)` at registration | auth/users developer | Needs the user ID after the user is saved |
| Delete the empty stubs `auth/AccountService.java` and `auth/internal/AccountController.java` | auth/users developer | Same class name as `accounts.AccountService`, confusing |
| `NexBankBackendApplicationTests.contextLoads` fails without `JWT_SECRET` | auth/users developer | Add `jwt.secret` in `src/test/resources`. The README says tests do not depend on environment variables, but this one does |
| REST endpoint to read the authenticated user's account | accounts developer | Not built. Use `authentication.getName()` as the user ID, never a request parameter |
| Balance and currency | cards module | Planned for migration `V2` in the `cards` module, as `NUMERIC` / `BigDecimal` |

## 9. Next: cards module

Planned structure: `cards/CardService`, `cards/CardDto`, and `cards/internal/*`. Each card belongs to an account (stored as `account_id`, no foreign key across modules), has its own currency and balance, a Luhn-valid number, an encrypted PAN, and a status.