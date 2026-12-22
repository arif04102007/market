# Independent Makers Marketplace — Lab 02

Spring Boot application with two persisted modules, **SellerProfile** and **Product**.
Each product (listing) belongs to one seller profile; a profile can own many listings.
Base package: `edu.sst.independentmakersmarketplace`
Entry point: `IndependentMakersMarketplaceApplication`

## Setup & database instructions

Requirements: Java 17+ (developed/tested on Java 24, compiled for 17). No Maven install needed — the Maven wrapper (`mvnw`) is included.

### Option A — default (no setup, file-based relational database)

The default profile uses a file-based **H2** relational database at `./data/marketplace.mv.db`, so records survive a restart:

```bash
./mvnw spring-boot:run
# or: ./mvnw package && java -jar target/independent-makers-marketplace-0.0.1-SNAPSHOT.jar
```

App runs on <http://localhost:8080>. H2 console: <http://localhost:8080/h2-console> (JDBC URL `jdbc:h2:file:./data/marketplace`, user `sa`, empty password).

Delete `./data/` to start from an empty database.

### Option B — PostgreSQL

```bash
docker compose up -d db                     # postgres:16 on localhost:5432, db/user/password = marketplace/postgres/postgres
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
# equivalent: --spring.profiles.active=postgres
```

Config: `src/main/resources/application-postgres.properties` (override with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
`spring.jpa.hibernate.ddl-auto=update` in both profiles, so tables are created/updated automatically and data persists.

### Run the tests

```bash
./mvnw test
```

Tests use an in-memory H2 database (`src/test/resources/application.properties`).

## Project structure

```
src/main/java/edu/sst/independentmakersmarketplace/
  IndependentMakersMarketplaceApplication.java
  entity/        SellerProfile.java, Product.java
  dto/           SellerProfile{Create,Replace,Patch}Request.java, SellerProfileResponse.java
                 Product{Create,Replace,Patch}Request.java,       ProductResponse.java
  repository/    SellerProfileRepository.java, ProductRepository.java
  service/       SellerProfileService.java, ProductService.java
  controller/    SellerProfileController.java, ProductController.java
src/main/resources/  application.properties, application-postgres.properties
postman/             Independent-Makers-Marketplace.postman_collection.json
docker-compose.yml   PostgreSQL for the `postgres` profile
```

## Endpoint examples

Status codes: **201** on create, **200** on reads/updates, empty array `[]` for a list/search with no matches, **400** invalid input, **404** missing record or owner, **409** conflicting contact email. No authentication, pagination, or global error handler (per the brief — services throw `ResponseStatusException` with the status above; Bean Validation failures return 400).

### SellerProfile — `/api/profiles`

| Method | Path | Java method | Success |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag=ceramics` | `searchByTag` | 200 (`?q=` also accepted) |

```bash
curl -i -X POST http://localhost:8080/api/profiles -H 'Content-Type: application/json' \
  -d '{"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}'
# 201 {"id":1,"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}

curl "http://localhost:8080/api/profiles/search?tag=CERAMICS"   # mixed case matches the complete tag
curl -X PATCH http://localhost:8080/api/profiles/1 -H 'Content-Type: application/json' -d '{"tags":["pottery"]}'
```

### Product — `/api/listings`

| Method | Path | Java method | Success |
|---|---|---|---|
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag=drinkware` | `searchByTag` | 200 (`?q=` also accepted) |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200, or 404 if the owner does not exist |

```bash
curl -i -X POST http://localhost:8080/api/listings -H 'Content-Type: application/json' \
  -d '{"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":1}'
# 201 {"id":1,"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":1}

curl http://localhost:8080/api/listings/by-owner/1
curl http://localhost:8080/api/listings/by-owner/999999   # 404
```

## DTO decisions

- Entities never leave the service layer; controllers accept `*CreateRequest` / `*ReplaceRequest` / `*PatchRequest` and return `*Response` DTOs (GET responses contain DTO fields only — no nested owner/profile object, just `ownerId` on products).
- **SellerProfile**: `shopName` (`String`, `@NotBlank`), `email` (`String`, `@NotBlank @Email`, unique case-insensitively), `description` (`String`, optional), `tags` (`List<String>`, optional).
- **Product**: `name` (`String`, `@NotBlank`), `description` (`String`, optional), `tags` (`List<String>`, optional), `ownerId` (`Long`, `@NotNull` on create/replace) — the service verifies the profile exists (404 otherwise).
- Validation (`@Valid` in controllers + explicit checks in services) → **400** for blank names, malformed/missing email, missing `ownerId`; duplicate email (any case) → **409**; missing profile/product/owner → **404**.
- Tags are trimmed, blank tags dropped, duplicates removed (order preserved). Tag search matches a **complete** tag case-insensitively (`LOWER(t) = LOWER(:tag)` with a bound parameter, `SELECT DISTINCT …` so each record appears once).
- **PUT (replace)** supplies the full editable state: every field is overwritten with what was sent (omitted `description` → null, omitted `tags` → `[]`); the generated `id` is preserved. On products, `ownerId` may move the listing to another existing profile.
- **PATCH** changes only supplied fields. **Explicit `null` is treated the same as omitting the field — it is ignored and the stored value is preserved** (e.g. `{"description":null,"shopName":"New"}` changes only the name). To clear tags, send `"tags": []`. To clear a description, PUT with it omitted/null. This is covered by the tests below.
- Repositories extend `JpaRepository<Entity, Long>` and reuse inherited `save`/`findById`/`findAll`. Added methods: `findByEmailIgnoreCase`, `findDistinctByTag` (custom JPQL, bound `:tag` parameter) on both, and `findByOwner_Id` on `ProductRepository` (the relationship field is named `owner`, so the derived query works as specified). `ProductService.findByOwnerId` checks the profile exists before querying (unknown owner → 404; existing owner with no listings → `[]`).
- Relationship: `Product.owner` is a `@ManyToOne` (`owner_id` FK, non-null); `SellerProfile.products` is the inverse `@OneToMany(mappedBy="owner", cascade=ALL, orphanRemoval=true)`. Tags are `@ElementCollection`s in `seller_profile_tags` / `product_tags` tables, fetched eagerly so DTO mapping is safe.

## Verification results

Automated tests (`./mvnw test`, MockMvc against in-memory H2) — **3 tests, all passing**:

1. `sampleWalkthroughCreateSearchAndByOwner` — creates *Clay Studio* (`clay@example.test`, tag `ceramics`) and *Glazed tea mug* (tag `drinkware`) under it; mixed-case tag search (`CERAMICS`, `Drinkware`) finds each; no-match search returns `[]`; `GET /api/listings/by-owner/{id}` returns the mug, unknown owner → 404.
2. `duplicateEmailIs409MissingIs404InvalidIs400` — duplicate email in different case → 409; missing profile/listing → 404; blank name / invalid email → 400; product with unknown `ownerId` → 404.
3. `replaceAndPatchSemantics` — PATCH with `{"description":null,"shopName":"Patched Studio"}` changes only the name (description/tags preserved); PUT replaces the full state; PATCH on a product changes only the description (name/owner preserved).

Also verified live against the packaged jar (default H2 file database): created the Clay Studio sample (201s), searched by tag in mixed case, listed `by-owner/1`, then **restarted the app and confirmed both records were still returned by `GET /api/profiles` and `GET /api/listings`**.

A ready-made request checklist is in `postman/Independent-Makers-Marketplace.postman_collection.json` (import into Postman; set `baseUrl`, `profileId`, `listingId`, `ownerId` collection variables — run "create profile" first).

## Submission

Push this repository to GitHub and submit in the [Lab 02 form](https://docs.google.com/forms/d/e/1FAIpQLSd562wNlUSLi6HcoHojqqeiXZoeogrN7zOeJd2AoJWeo8xQFw/viewform) with your full name, SST email, SST roll number, repository URL, and the full hash of the commit to be graded (`git rev-parse HEAD`).
