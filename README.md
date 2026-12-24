# Home Repair Service Hub (Lab 02)

Spring Boot REST API for managing customer profiles and repair requests with JPA persistence and DTO-based endpoints.

## Setup and database

- Java 17+
- Maven 3.8+

By default, the app uses a file-backed H2 database at `./data/homerepairdb` (`spring.jpa.hibernate.ddl-auto=update`), so records remain available after stopping and restarting the server. The H2 console is enabled at `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/homerepairdb;AUTO_SERVER=TRUE`, username: `sa`, blank password).

Run the application:

```bash
mvn spring-boot:run
```

Run tests:

```bash
mvn test
```

## Endpoints

### Customer profiles (`/api/profiles`)

| Method | Path | Service method | Status |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag=...` | `searchByTag` | 200 |

### Repair requests (`/api/listings`)

| Method | Path | Service method | Status |
|---|---|---|---|
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag=...` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

Error status codes are thrown with `ResponseStatusException`: `400` for invalid/blank input, `404` for a missing record or owner, and `409` for a duplicate contact email (case-insensitive). Searches and lists with no matches return `[]`.

## DTO design and update rules

- All DTOs live in `edu.sst.homerepairservicehub.dto` as Java records, separated into `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` for both resources.
- Entities never leave the service layer; `RepairRequestResponse` exposes `customerId` instead of nesting the `CustomerProfile` entity.
- **`PUT` (replace):** requires the full editable state. Required fields (`name`, `email` for profiles; `title`, `customerId` for listings) must be valid, and omitted/null optional fields (`description`, `tags`) overwrite existing values with `null` or an empty set.
- **`PATCH` (partial update):** updates only non-null supplied fields. An explicit `null` in JSON is treated the same as an omitted field and preserves the stored value. Passing a blank string for a required field returns `400`. To clear `description` or `tags`, use `PUT`.
- Tags are trimmed, de-duplicated in insertion order (`LinkedHashSet`), and queried with case-insensitive exact-tag JPQL (`SELECT DISTINCT ... WHERE LOWER(t) = LOWER(:tag)`).

## Quick walkthrough (curl)

1. Create Sam Patel:

```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Sam Patel",
    "email": "sam@example.test",
    "description": "Customer in North District",
    "tags": ["north-district"]
  }'
```

2. Create a repair request under profile `1`:

```bash
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Leaking kitchen tap",
    "description": "Kitchen tap leaks at the base",
    "tags": ["plumbing"],
    "customerId": 1
  }'
```

3. Search by tag (mixed case):

```bash
curl "http://localhost:8080/api/profiles/search?tag=North-District"
curl "http://localhost:8080/api/listings/search?tag=PLUMBING"
```

4. Retrieve listings by owner:

```bash
curl "http://localhost:8080/api/listings/by-owner/1"
```

A full Postman collection with happy paths and error cases is included at `postman/HomeRepairServiceHub.postman_collection.json`.

## Verification results

Verified with `mvn test` (automated `MockMvc` integration suite) and live `mvn spring-boot:run` server checks:

- [x] **Both modules (`CustomerProfile` & `RepairRequest`):** Create (`201`), list (`200`), fetch by ID (`200`), replace via `PUT` (`200`), partial update via `PATCH` (`200`), and search by tag (`200`) all accept request DTOs and return response DTOs (`CustomerProfileResponse`, `RepairRequestResponse`) without exposing JPA entities.
- [x] **Persistence across restarts:** Created records are persisted in the file-backed H2 database (`./data/homerepairdb`) and remain intact after stopping and restarting the Spring Boot server.
- [x] **`PUT` full replacement:** Overwrites all editable fields (resetting omitted/null optional `description` or `tags`) while preserving the generated `id`.
- [x] **`PATCH` partial update & explicit `null`:** Updates only non-null supplied fields; omitting a field or passing an explicit `null` (e.g., `"name": null`) preserves the existing stored value.
- [x] **Tag search (`JPQL`):** Case-insensitive exact tag matching (`North-District`, `PLUMBING`) returns each matching record once (`SELECT DISTINCT`), and unmatched tags return `[]` (`200`).
- [x] **Validation & error codes:** Blank/invalid input returns `400 Bad Request`, missing profile/listing/owner ID returns `404 Not Found`, and duplicate contact email (case-insensitive, e.g., `SAM@EXAMPLE.TEST`) returns `409 Conflict`.
- [x] **Owner listing lookup:** `GET /api/listings/by-owner/{ownerId}` checks owner existence first—returning `404` for an unknown owner, `[]` for an existing owner with no listings, and the matching `RepairRequestResponse` list for an owner with listings.

## GitHub submission steps

1. Push this project to a **public** GitHub repository (or confirm your instructor has access).
2. Run `git rev-parse HEAD` to copy the full 40-character commit hash of the pushed commit.
3. Fill out the Lab 2 submission form with your exact SST **Name**, **SST Email**, **SST Roll No.**, **GitHub URL**, and **Full Commit Hash**.
