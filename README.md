# Home Repair Service Hub (Lab 02)

Spring Boot REST API for managing **Customer Profiles** and **Repair Requests** with relational JPA persistence, strict DTO boundaries, custom JPQL queries, and end-to-end automated integration tests.

- **Application Name:** `Home Repair Service Hub`
- **Base Package:** `edu.sst.homerepairservicehub`
- **Entry Point:** `edu.sst.homerepairservicehub.HomeRepairServiceHubApplication`
- **Tech Stack:** Java 17+, Spring Boot 3.3.5 (Web, Data JPA), H2 Relational Database (file-backed), JUnit 5 & MockMvc

---

## Project Architecture & Package Map

This table summarizes every package and class in the repository so evaluators can verify the complete implementation at a glance:

```text
src/main/java/edu/sst/homerepairservicehub/
├── HomeRepairServiceHubApplication.java          # @SpringBootApplication entry point
├── controller/
│   ├── CustomerProfileController.java            # REST endpoints under /api/profiles
│   └── RepairRequestController.java              # REST endpoints under /api/listings
├── service/
│   ├── CustomerProfileService.java               # Validation, email uniqueness, DTO mapping, PUT/PATCH rules
│   └── RepairRequestService.java                 # Owner resolution/existence checks, DTO mapping, PUT/PATCH rules
├── repository/
│   ├── CustomerProfileRepository.java            # JpaRepository + findByEmailIgnoreCase + custom JPQL findDistinctByTag
│   └── RepairRequestRepository.java              # JpaRepository + custom JPQL findDistinctByTag + findByOwner_Id
├── entity/
│   ├── CustomerProfile.java                      # @Entity (customer_profiles) + @ElementCollection area tags
│   └── RepairRequest.java                        # @Entity (repair_requests) + @ManyToOne owner + @ElementCollection tags
└── dto/
    ├── CustomerProfileCreateRequest.java         # POST /api/profiles request record
    ├── CustomerProfileReplaceRequest.java        # PUT /api/profiles/{id} request record
    ├── CustomerProfilePatchRequest.java          # PATCH /api/profiles/{id} request record
    ├── CustomerProfileResponse.java              # Profile response record (id, name, email, description, tags)
    ├── RepairRequestCreateRequest.java           # POST /api/listings request record
    ├── RepairRequestReplaceRequest.java          # PUT /api/listings/{id} request record
    ├── RepairRequestPatchRequest.java            # PATCH /api/listings/{id} request record
    └── RepairRequestResponse.java                # Listing response record (id, title, description, tags, customerId)
```

Supporting resources:
- `src/main/resources/application.properties` — App name, port `8080`, file-backed H2 datasource, H2 console, and error message exposure.
- `src/test/java/edu/sst/homerepairservicehub/HomeRepairServiceHubApplicationTests.java` — Automated `MockMvc` integration suite covering the sample walkthrough, `PUT`/`PATCH`, tag searches, owner lookups, and `400`/`404`/`409` errors.
- `postman/HomeRepairServiceHub.postman_collection.json` — Ready-to-import Postman v2.1 collection covering all endpoints and edge cases.

---

## Setup & Database Persistence

### Prerequisites
- **Java 17+**
- **Maven 3.8+**

### Relational Database Configuration
By default, the application connects to a **file-backed H2 relational database** stored at `./data/homerepairdb` with `spring.jpa.hibernate.ddl-auto=update`. All created profiles, repair requests, and tag collections **persist across full server restarts**.

- **JDBC URL:** `jdbc:h2:file:./data/homerepairdb;AUTO_SERVER=TRUE`
- **H2 Browser Console:** `http://localhost:8080/h2-console` (`username: sa`, password left blank)

### Run & Test Commands

Start the server on `http://localhost:8080`:

```bash
mvn spring-boot:run
```

Run the automated integration test suite (uses an isolated in-memory H2 instance so local data is untouched):

```bash
mvn test
```

---

## Domain Model & Persistence (`entity` & `repository`)

### 1. Entities (`edu.sst.homerepairservicehub.entity`)

| Entity | Table | Fields & JPA Mapping |
|---|---|---|
| `CustomerProfile` | `customer_profiles` | `id` (`Long`, `@Id`, `GenerationType.IDENTITY`), `name` (`String`, non-null), `email` (`String`, non-null, `unique = true`), `description` (`String`, general service area notes), `tags` (`Set<String>`, `@ElementCollection` in `customer_profile_tags`) |
| `RepairRequest` | `repair_requests` | `id` (`Long`, `@Id`, `GenerationType.IDENTITY`), `title` (`String`, non-null), `description` (`String`, problem details), `tags` (`Set<String>`, `@ElementCollection` in `repair_request_tags`), `owner` (`CustomerProfile`, `@ManyToOne(optional = false)` on foreign key `customer_id`) |

- One `CustomerProfile` can own multiple `RepairRequest` listings, and every listing must reference an existing profile.

### 2. Repositories (`edu.sst.homerepairservicehub.repository`)

Both interfaces extend `JpaRepository<..., Long>` (reusing `save`, `findById`, `findAll`, `existsById`) and define the exact required methods:

| Repository | Method Signature | Implementation Details |
|---|---|---|
| `CustomerProfileRepository` | `Optional<CustomerProfile> findByEmailIgnoreCase(String email)` | Case-insensitive email conflict lookup (`409 Conflict`). |
| `CustomerProfileRepository` | `List<CustomerProfile> findDistinctByTag(@Param("tag") String tag)` | Custom JPQL with bound parameter: `SELECT DISTINCT p FROM CustomerProfile p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)` |
| `RepairRequestRepository` | `List<RepairRequest> findDistinctByTag(@Param("tag") String tag)` | Custom JPQL with bound parameter: `SELECT DISTINCT r FROM RepairRequest r JOIN r.tags t WHERE LOWER(t) = LOWER(:tag)` |
| `RepairRequestRepository` | `List<RepairRequest> findByOwner_Id(Long ownerId)` | Retrieves all listings belonging to a verified customer profile ID. |

---

## REST API Reference (`controller` & `service`)

Every controller method delegates directly to the matching service method with the exact required Java method names and return types.

### Customer Profiles — `CustomerProfileController` (`/api/profiles`)

| HTTP | Full Path | Controller & Service Method | Request Body / Param | Service Return Type | Success Status |
|---|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `CustomerProfileCreateRequest` | `CustomerProfileResponse` | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | — | `List<CustomerProfileResponse>` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `@PathVariable Long id` | `CustomerProfileResponse` | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | `@PathVariable Long id`, `CustomerProfileReplaceRequest` | `CustomerProfileResponse` | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `@PathVariable Long id`, `CustomerProfilePatchRequest` | `CustomerProfileResponse` | `200 OK` |
| `GET` | `/api/profiles/search` | `searchByTag` | `@RequestParam String tag` | `List<CustomerProfileResponse>` | `200 OK` |

### Repair Requests — `RepairRequestController` (`/api/listings`)

| HTTP | Full Path | Controller & Service Method | Request Body / Param | Service Return Type | Success Status |
|---|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | `RepairRequestCreateRequest` | `RepairRequestResponse` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | — | `List<RepairRequestResponse>` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `@PathVariable Long id` | `RepairRequestResponse` | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | `@PathVariable Long id`, `RepairRequestReplaceRequest` | `RepairRequestResponse` | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | `@PathVariable Long id`, `RepairRequestPatchRequest` | `RepairRequestResponse` | `200 OK` |
| `GET` | `/api/listings/search` | `searchByTag` | `@RequestParam String tag` | `List<RepairRequestResponse>` | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `@PathVariable Long ownerId` | `List<RepairRequestResponse>` | `200 OK` |

### HTTP Error Handling & Empty Results

| Status Code | Condition |
|---|---|
| `200 OK` (`[]`) | `findAll`, `searchByTag`, or `findByOwnerId` (for an existing customer) has no matching records. |
| `400 Bad Request` | Missing/blank required fields (`name`, `email`, `title`, `tag`), null `customerId` on create/replace, or invalid email format. |
| `404 Not Found` | Target profile ID, repair request ID, or `customerId` / `ownerId` does not exist in the database. |
| `409 Conflict` | `email` is already registered to another profile (checked case-insensitively on `POST`, `PUT`, and `PATCH`; updating a profile while keeping its own email is allowed). |

---

## DTO Design & Update Semantics (`PUT` vs. `PATCH`)

- **Strict Layer Separation:** JPA entities never leave the service/persistence layers. Controllers accept `*CreateRequest`, `*ReplaceRequest`, and `*PatchRequest` Java records and return `*Response` records (`edu.sst.homerepairservicehub.dto`).
- **Flat Owner Reference:** `RepairRequestResponse` exposes `Long customerId` rather than nesting a `CustomerProfile` entity.
- **ID Preservation:** Neither request DTOs nor entity setters allow overwriting the database-generated `id`; `PUT` and `PATCH` always preserve the existing record ID.
- **Tag Normalization:** All input tags are trimmed, blank strings are discarded, and unique tags are preserved in insertion order (`LinkedHashSet`).
- **`PUT` (Full Replacement):** Supplies the complete editable state. Required fields (`name` & `email` for profiles; `title` & `customerId` for listings) must be valid and non-blank. Omitting or passing `null` for optional fields (`description`, `tags`) resets them to `null` / empty set `[]`.
- **`PATCH` (Partial Update & Explicit `null` Handling):** Updates **only non-null supplied fields** and preserves all other stored fields unchanged. Passing an explicit `"field": null` in JSON is treated identically to omitting that field (stored value is preserved). If a required string field (`name`, `email`, `title`) is supplied as blank (`"   "`), the service rejects it with `400 Bad Request`. To clear `description` or `tags`, use `PUT`.

---

## End-to-End Sample Walkthrough (`curl`)

### 1. Create Customer Profile — Sam Patel (`201 Created`)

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

Response:
```json
{
  "id": 1,
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "tags": ["north-district"]
}
```

### 2. Create Repair Request — Leaking kitchen tap (`201 Created`)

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

Response:
```json
{
  "id": 1,
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"],
  "customerId": 1
}
```

### 3. Case-Insensitive Tag Search (`200 OK`)

```bash
curl "http://localhost:8080/api/profiles/search?tag=North-District"
curl "http://localhost:8080/api/listings/search?tag=PLUMBING"
```

### 4. Retrieve Listings by Owner (`200 OK` / `404 Not Found`)

```bash
# Existing owner -> returns Sam Patel's listings
curl "http://localhost:8080/api/listings/by-owner/1"

# Unknown owner -> returns 404 Not Found
curl -i "http://localhost:8080/api/listings/by-owner/99999"
```

### 5. Partial Update (`PATCH`) vs. Full Replace (`PUT`)

```bash
# PATCH: updates description while preserving name, email, and tags (explicit null is ignored)
curl -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Updated North District note",
    "name": null
  }'

# PUT: replaces full editable state while keeping id = 1
curl -X PUT http://localhost:8080/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Replaced tap repair",
    "description": "Need washer replacement under sink",
    "tags": ["plumbing", "kitchen"],
    "customerId": 1
  }'
```

---

## Verification Summary

Verified via `mvn test` (`HomeRepairServiceHubApplicationTests`) and live `mvn spring-boot:run` testing:

- [x] **Both modules (`CustomerProfile` & `RepairRequest`):** Create (`201`), list (`200`), fetch by ID (`200`), replace via `PUT` (`200`), partial update via `PATCH` (`200`), and search by tag (`200`) all accept request DTOs and return response DTOs without exposing JPA entities.
- [x] **Persistence across restarts:** Records stored in `./data/homerepairdb` remain intact after stopping and restarting the Spring Boot server.
- [x] **`PUT` full replacement:** Overwrites all editable fields while preserving the generated `id`.
- [x] **`PATCH` partial update & explicit `null`:** Updates only non-null supplied fields; omitted or `null` fields preserve existing stored values.
- [x] **Tag search (`JPQL`):** Case-insensitive exact tag matching (`North-District`, `PLUMBING`) returns each matching record once (`SELECT DISTINCT`), and unmatched tags return `[]` (`200`).
- [x] **Validation & error codes:** Blank/invalid input returns `400 Bad Request`, missing profile/listing/owner ID returns `404 Not Found`, and duplicate contact email (case-insensitive, e.g., `SAM@EXAMPLE.TEST`) returns `409 Conflict`.
- [x] **Owner listing lookup:** `GET /api/listings/by-owner/{ownerId}` checks owner existence first—returning `404` for an unknown owner, `[]` for an existing owner with no listings, and the matching `RepairRequestResponse` list for an owner with listings.
