# P03 Library Lending System

[![Java CI](https://github.com/LeoBrcina/library-lending-system/actions/workflows/ci.yml/badge.svg)](https://github.com/LeoBrcina/library-lending-system/actions/workflows/ci.yml)

**Course:** Rapid Development of Java Applications Using Programming Frameworks  
**Academic year:** 2026/27  
**University:** Algebra Bernays University  
**Project:** P03 - Library Lending System

## 1. Project Overview

The Library Lending System is a Spring Boot web application being developed to manage a public library's book catalog, physical copies, members, loans, reservations, overdue fines and purchase suggestions.

The application follows a hybrid lending workflow: members will be able to browse the catalog, manage eligible renewals, request reservations and submit purchase suggestions, while librarians will handle physical checkout and return.

Development follows the course milestones M1-M4 and the final submission requirements.

**Current status:** M1 foundation and design completed. M2 persistence, parent-child catalog management, physical-copy management and high-fidelity Figma design have been implemented. C.6 hosting feasibility is verified on Render and Neon, including secure administrator creation, persistent data, root navigation and natural idle-wake recovery. Phase C engineering foundations are verified, including shared REST pagination and sorting. The developer reports successful local automated verification and manual smoke tests, with an expected cumulative baseline of 1,957 tests. Java CI #69 passed. Current JaCoCo line coverage is 97.70% for the service layer and 95.69% for the entire application. D.1 circulation transaction and lock-order design is next. Circulation, scheduled jobs, full localization and public live AI remain outstanding.

The application includes PostgreSQL persistence managed through Flyway, Book Title and Physical Copy management, user and role mappings, circulation persistence mappings and purchase-suggestion persistence. Spring MVC and Thymeleaf provide the web interface. Spring Security provides database-backed authentication, public member registration, HTTP-level role checks and service-level authorization for catalog and physical-copy administration. ADMIN-only user listing and account enable/disable functionality are implemented through separate service and web layers.

Step 28.1a passed CI #34, Step 28.1b passed CI #35 and Step 28.2 passed CI #36. Step 28.3a passed [Java CI #37](https://github.com/LeoBrcina/library-lending-system/actions/runs/50431643346) at `2a91141`. The developer reported 678 passing tests after Steps 28.3b–28.3c: 603 baseline plus 26 staff MVC tests, 27 PostgreSQL analysis-history integration tests and 22 AI MVC tests. That increment passed [Java CI #38](https://github.com/LeoBrcina/library-lending-system/actions/runs/50475001722) at `d1e0450`.

Step 28.3d passed [Java CI #39](https://github.com/LeoBrcina/library-lending-system/actions/runs/50478711522) at `d8ad26b`. Step 28.3e passed [Java CI #40](https://github.com/LeoBrcina/library-lending-system/actions/runs/51160248356) at `0506c6c` with 1,088 locally passing tests (289 added since Step 28.3d). Step 28.3f passed [Java CI #41](https://github.com/LeoBrcina/library-lending-system/actions/runs/51167955611) at `9fcade5` with 1,096 locally passing tests. Step 28.3g passed [Java CI #42](https://github.com/LeoBrcina/library-lending-system/actions/runs/51172489175) at `bc2fa02` with 1,106 locally passing tests. Step 28.4a.1 passed [Java CI #43](https://github.com/LeoBrcina/library-lending-system/actions/runs/51374244134) at `6c088bd` with 1,134 locally passing tests. Step 28.4b.1 passed [Java CI #44](https://github.com/LeoBrcina/library-lending-system/actions/runs/51377581462) at `4ea4fea` with 1,159 locally passing tests. Step 28.4b.2a passed [Java CI #45](https://github.com/LeoBrcina/library-lending-system/actions/runs/51381089458) at `4675cbf` with 1,277 locally passing tests. Step 28.4b.2b passed [Java CI #46](https://github.com/LeoBrcina/library-lending-system/actions/runs/51384102156) at `2f57792` with 1,328 locally passing tests. Step 28.4c.1 passed [Java CI #47](https://github.com/LeoBrcina/library-lending-system/actions/runs/51385969725) at `974b8b6` with 1,361 locally passing tests. Steps 28.4c.2–28.4d.2b passed [Java CI #48](https://github.com/LeoBrcina/library-lending-system/actions/runs/51393647036) at `1169fac` with 1,504 locally passing tests (143 additional cases). Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved. Acquisition REST and Swagger workflows are locally verified with the deterministic stub; protected operations require the appropriate authenticated role.

The M2 Figma work includes reusable components, high-fidelity desktop and mobile screens, a tested clickable prototype and an accessibility design review.

Circulation services, further member/librarian workflows, role assignment, full internationalization and scheduled jobs remain future work. The public Render deployment uses Neon PostgreSQL and has passed migration, demonstration-data, administrator provisioning, redeployment and idle-wake checks. Public live-AI deployment remains unresolved. Disabled-account sessions are rejected and invalidated on their next request; this is not instantaneous server-wide session revocation.

## 2. Technology Stack

| Area | Technology |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.1.2 |
| Web layer | Spring MVC |
| Server-side templates | Thymeleaf with the Spring Security dialect |
| Persistence | Spring Data JPA / Hibernate 7 |
| Database | PostgreSQL 17 locally; Neon PostgreSQL 18.7 for the public demo |
| Database migrations | Flyway |
| Connection pooling | HikariCP |
| Security | Spring Security 7, form login, BCrypt, CSRF, HTTP authorization and `@PreAuthorize` method security |
| Build tool | Maven Wrapper 3.10.0 |
| Testing | JUnit 6, Mockito, Spring Boot testing, Testcontainers 2.0.5 and JaCoCo 0.8.16 |
| API documentation | Springdoc OpenAPI 3.3.0, OpenAPI 3.1 and Swagger UI |
| Continuous integration | GitHub Actions |
| Local development | Docker Compose, IntelliJ IDEA |
| AI provider | Provider-independent interface; deterministic stub (default); configurable Gemini adapter; one local live Gemini workflow verified |
| Hosting | Render Free (public demonstration deployment) |
| Managed database | Neon Free (public demonstration database) |
| UI/UX design | Figma |

## 3. Application Features

The following sections distinguish implemented functionality from planned application features.

### Library Catalog

Implemented:

- Browse the library catalog.
- Search, filter, sort and paginate book titles.
- View book details, authors, categories and physical-copy information.
- Create and edit book titles.
- Deactivate eligible book titles.
- Delete eligible book titles when no physical copies or reservation history exist.
- Assign categories and select a primary category.
- Validate book title forms and display appropriate errors.
- Display empty catalog results.
- Manage individual physical copies through librarian-facing screens.
- Create, edit, withdraw and delete eligible physical copies.
- Release eligible copies from maintenance.
- Display physical-copy conditions, circulation statuses and inventory counts.
- Provide responsive catalog and physical-copy management interfaces.

The catalog and physical-copy workflows use Spring MVC controllers, service classes, DTOs, form objects and Spring Data JPA repositories.

Book Title deactivation and deletion are available through confirmation pages and POST actions. The service layer checks existing physical copies, reservations and circulation state before permitting these operations.

### Internationalization foundation (C.3)

English is the default language. Croatian and English message bundles use UTF-8, with system-locale fallback disabled. The language switcher stores the selected language in a cookie and is available in desktop and mobile shared navigation. Language links retain safe catalog search parameters without duplicating the language parameter. Existing role-based navigation and CSRF-protected logout are preserved.

The developer reported 1,676 passing tests and successful manual navigation checks. C.3 passed [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156) at `201bd3e`. Individual screen content, validation messages and localized date, number and currency formatting still require further work.

### Shared REST pagination and sorting (C.4)

Operational REST collections use database-level pagination, dedicated
immutable response DTOs and shared validation through `PaginationSupport`,
`PaginationCriteria` and `PageResponse`.

| GET endpoint | Ordering | Scope |
|---|---|---|
| `/api/v1/book-titles` | Allowlisted sorting, default title ascending, ID ascending tie-breaker | Existing catalog filters |
| `/api/v1/book-titles/{bookTitleId}/copies` | Allowlisted sorting, default inventoryCode ascending, ID ascending tie-breaker | Physical copies of the requested title |
| `/api/v1/member/purchase-suggestions` | submittedAt DESC, id DESC | Authenticated MEMBER account |
| `/api/v1/staff/acquisitions` | submittedAt ASC, id ASC | Global pending queue, active LIBRARIAN or ADMIN |
| `/api/v1/staff/acquisitions/{id}/analyses` | createdAt DESC, id DESC | Analysis attempts for the requested suggestion, active LIBRARIAN or ADMIN |

Common pagination contract:

- `page` is zero-based and defaults to 0.
- `size` defaults to 10 and must be between 1 and 100.
- Negative pages, unsupported sorting fields, invalid parameter types
  and offsets exceeding the supported integer range produce HTTP 400
  with `ProblemDetail`.
- An out-of-range page returns empty content while preserving the
  correctly scoped total count.
- An existing parent without child records returns an empty page;
  a nonexistent parent produces HTTP 404 for valid pagination.
- Fixed-order collections accept only page and size as documented
  pagination controls. Unrecognized query parameters do not override
  server-controlled scope, status or ordering.
- Sortable catalog collections validate their permitted fields.
  Physical-copy acquisition-date null ordering follows PostgreSQL.
- Pagination uses database queries rather than in-memory slicing.

The response envelope contains `content`, `page`, `size`,
`totalElements`, `totalPages`, `first` and `last`.

Dedicated response types are `BookTitlePageResponse`,
`BookCopyPageResponse`, `PurchaseSuggestionPageResponse`,
`AcquisitionPageResponse` and `AcquisitionAnalysisPageResponse`.

Physical-copy, member-suggestion, staff-queue and analysis-history
collection endpoints intentionally changed from JSON arrays to page
objects during development. Individual resource and write responses
remain unchanged. Acquisition categories remain an unpaginated
reference array.

Existing MVC methods and Thymeleaf workflows retain their original
collection contracts. Analysis pagination preserves provider provenance,
processing status and stored recommendations without executing AI.
Pending and failed attempts retain empty recommendation arrays.
Reviewed purchase suggestions remain individually accessible, but are
excluded from pending queue content and totals.

Offset pagination preserves deterministic ordering for unchanged data;
it does not provide a consistent snapshot across separate HTTP requests
when records are concurrently added, removed or reviewed.

C.4 adds regression coverage for repository queries, scoped counts,
ordering, pagination boundaries, authorization, response mapping,
OpenAPI contracts and existing end-to-end acquisition workflows.

All C.4 implementation and correction CI runs #59-69 passed.
The developer confirmed successful local regression and manual smoke
verification. The expected cumulative test baseline is 1,957.
No new database migrations or dependencies were required.

### Library clock and calendar policy (C.5)

A shared Java `Clock` bean uses Europe/Zagreb for business calendar dates. Physical-copy acquisition date validation and new demo loan due dates use constructor-injected time. Existing UTC persistence timestamps and database mappings remain unchanged. Calendar arithmetic uses `LocalDate` rather than elapsed 24-hour periods.

Fixed-clock tests cover midnight, seasonal offsets, daylight-saving transitions and acquisition date boundaries. The developer reported 1,707 passing tests and successful manual copy creation and editing checks. Circulation deadlines, reservation expiration and scheduled fine processing remain planned.

### Authentication and Member Registration

Implemented:

- Database-backed authentication using Spring Security and the existing user and role model.
- BCrypt password hashing and form-based login and logout.
- CSRF protection for state-changing requests.
- Public catalog browsing with librarian and administrator access to management operations.
- Role-aware catalog navigation, management controls and a custom 403 page.
- Public member registration with required-field validation and password confirmation.
- Case-insensitive email uniqueness, including translation of database unique-constraint violations.
- Assignment of the MEMBER role to newly registered accounts.
- Redirect to login after registration.
- Enable Spring method security with `@EnableMethodSecurity` and enforce LIBRARIAN or ADMIN access on Book Title and Physical Copy service write operations.
- Keep catalog and physical-copy read methods callable by anonymous visitors and members.
- Test service-level access directly using anonymous, MEMBER, LIBRARIAN and ADMIN contexts.
- Use Thymeleaf Spring Security dialect attributes (`sec:authorize` and `sec:authentication`) for role-aware catalog action buttons, shared navigation and account information.
- Preserve title and copy lifecycle visibility conditions alongside role checks.
- Restrict `/admin/**` endpoints and `AdminUserService` methods to ADMIN. Provide role-aware ADMIN navigation and CSRF-protected account actions.
- On every request authenticated with a database-backed `LibraryUserPrincipal`, check that the account is still enabled. If disabled or missing, clear authentication, invalidate that HTTP session and redirect to `/login?error` before protected functionality executes.

Administrator user listing and enable/disable operations are implemented. An administrator cannot disable their own account, and accounts with the ADMIN role cannot be enabled or disabled through this workflow. Disabling an account blocks new logins and causes its existing database-authenticated sessions to be rejected and invalidated on their next HTTP request. This is per-request revocation, not immediate invalidation of every session at the moment of deactivation. Role reassignment and other role-specific workflows remain planned. Hidden controls are not substitutes for HTTP and service authorization.

### Book Title and Physical Copy REST API (Steps 25–26)

The versioned REST endpoints return JSON without exposing JPA entities. They reuse the existing Book Title and Physical Copy service methods, validation, ownership checks and catalog sorting rules.

| Method | Path | Purpose | Access |
|---|---|---|---|
| `GET` | `/api/v1/book-titles` | Search/filter titles with page, size and allowed sort fields | Public |
| `GET` | `/api/v1/book-titles/{id}` | Retrieve title metadata and category identifiers | Public |
| `GET` | `/api/v1/book-titles/{bookTitleId}/copies` | List a title's physical copies, sorted by inventory code | Public |
| `GET` | `/api/v1/book-titles/{bookTitleId}/copies/{copyId}` | Retrieve a copy, checking ownership of the requested title | Public |

The following write endpoints require an authenticated LIBRARIAN or ADMIN and a valid CSRF token. Spring Security enforces the same role restrictions again through service-level `@PreAuthorize`.

| Method | Path | Purpose | Successful response |
|---|---|---|---|
| `POST` | `/api/v1/book-titles` | Create a Book Title | `201 Created` with JSON and `Location` |
| `PUT` | `/api/v1/book-titles/{id}` | Update Book Title metadata | `200 OK` with JSON |
| `POST` | `/api/v1/book-titles/{id}/deactivate` | Deactivate an eligible Book Title | `204 No Content` |
| `DELETE` | `/api/v1/book-titles/{id}` | Permanently delete an eligible Book Title | `204 No Content` |
| `POST` | `/api/v1/book-titles/{bookTitleId}/copies` | Create a Physical Copy | `201 Created` with JSON and `Location` |
| `PUT` | `/api/v1/book-titles/{bookTitleId}/copies/{copyId}` | Update editable copy metadata | `200 OK` with JSON |
| `POST` | `/api/v1/book-titles/{bookTitleId}/copies/{copyId}/release` | Release a repaired copy from maintenance | `200 OK` with JSON |
| `POST` | `/api/v1/book-titles/{bookTitleId}/copies/{copyId}/withdraw` | Withdraw a copy from circulation | `200 OK` with JSON |
| `DELETE` | `/api/v1/book-titles/{bookTitleId}/copies/{copyId}` | Permanently delete an eligible copy | `204 No Content` |

Search parameters are `searchText`, `categoryId`, `active`, `page`, `size`, `sortBy` and `ascending`. The service enforces a page size from 1 through 100 and an allowlist of sort fields. The list response uses stable pagination metadata (`content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`); physical-copy collections use the same pagination metadata through a dedicated named response DTO.

API-specific exception handling returns `application/problem+json` for invalid input (400), missing Book Titles or Physical Copies (404) and conflicts (409), including duplicate inventory codes and prohibited lifecycle transitions. Non-positive numeric identifiers are treated as not found by the services; malformed nonnumeric identifiers produce 400. JSON request DTOs use Bean Validation; cross-field and lifecycle rules remain in the service layer. REST write requests use the existing form-login session and CSRF mechanism (no bearer-token authentication is implemented). Anonymous write attempts currently redirect to `/login`; this is not yet a fully API-native 401 response.

**OpenAPI and Swagger UI (Step 27):** Springdoc OpenAPI 3.3.0 generates OpenAPI 3.1 documentation for the 13 REST operations on seven paths, excluding Thymeleaf and administration routes. The Swagger UI is available at `/swagger-ui.html`; JSON at `/v3/api-docs` and YAML at `/v3/api-docs.yaml`. Documentation is publicly readable. The specification provides API identity/version 1.0.0, Book Titles and Physical Copies groups, request schema descriptions, allowed conditions/statuses, accurate success and error codes and a session-cookie security scheme. Protected operations document the `X-CSRF-TOKEN` header, LIBRARIAN/ADMIN authorization and the existing login redirect behavior. The API uses `JSESSIONID`, not JWT; Swagger UI does not bypass login, roles or CSRF. The developer verified an authenticated POST for Physical Copy creation from Swagger UI.

### Member Features

Implemented:

- Submit book purchase suggestions.
- View personal suggestion history and review decisions.

Planned:

- View active and historical loans.
- Request eligible loan renewals.
- View overdue fines.
- Reserve titles when no borrowable copies are available.
- Track reservations and pickup deadlines.

Members can submit a title (255 characters) and description (4,000 characters) at `/member/purchase-suggestions` and view their own history, status, timestamps and librarian feedback. History requires MEMBER authority and an enabled database account still holding MEMBER; member identity is resolved from the principal, never from request data. Results are ordered by submission timestamp descending, then ID descending. A dedicated DTO excludes reviewer identity and AI data. The MVC form uses validation, CSRF, Post/Redirect/Get and success flash messages; desktop and mobile navigation are role-aware.

### Librarian Features

Implemented:

- Manage book titles and their categories.
- Deactivate or delete eligible book titles.
- Manage physical-copy inventory.
- Create and edit eligible physical copies.
- Withdraw or delete eligible copies.
- Release repaired copies from maintenance.
- View physical-copy conditions and circulation statuses.
- Inspect pending purchase suggestions and their details; run offline AI analysis explicitly and inspect current and historical recommendations. Confirm or override recommendations and submit the final acquisition decision through the staff interface.

Planned:

- Perform physical checkout and return.
- Manage reservations and copy allocation.
- Process loan renewals.

Catalog management endpoints and corresponding Book Title and Physical Copy service write methods require LIBRARIAN or ADMIN. The catalog also hides management actions from members and anonymous visitors. The method restrictions prevent unauthorized direct service invocations, independently of HTTP routing.

### Administrator Features

Implemented:

- View registered accounts with names, email addresses, roles and enabled status through the ADMIN-only `/admin/users` page. No password hashes are exposed through service DTOs.
- Enable and disable eligible MEMBER and LIBRARIAN accounts using CSRF-protected POST actions. ADMIN accounts are protected, including against self-disable.
- Restrict account administration at both the HTTP filter chain and the service boundary. Use database row locking for account status updates.
- Present a desktop account table and dedicated mobile account cards with account actions. Shared role-aware mobile navigation replaces the earlier ADMIN-only catalog shortcut.

- Provision the initial administrator through an explicitly enabled startup bootstrap. It is disabled by default, BCrypt-encodes the supplied password, preserves an existing enabled ADMIN unchanged and refuses to elevate non-ADMIN accounts or reactivate disabled accounts.

Planned: administrator role assignment and additional account administration features. The implemented filter revokes each database-authenticated session when it next sends a request; it does not proactively locate and invalidate all open sessions at disable time.

### AI-Assisted Purchase Suggestions

The application will use Google Gemini to help librarians review member purchase suggestions.

The planned AI workflow will:

1. Analyze the submitted suggestion.
2. Recommend subject categories from the library's existing categories.
3. Identify potentially duplicate titles from relevant catalog candidates.
4. Present the results to a librarian.
5. Allow the librarian to confirm or override recommendations and make the final decision.

AI recommendations will be advisory. Purchase decisions will remain under human control.

The persistence layer currently includes `PurchaseSuggestion` and `AiSuggestionResult` entities with their repositories and integration tests.

Step 28.1a adds `PurchaseSuggestionService.submit`, a validated service command and an immutable result DTO. Submission is limited to authenticated users with MEMBER authority, uses the database account associated with the security principal, rejects disabled/missing accounts and initially records PENDING. Suggested titles allow up to 255 characters and descriptions up to 4,000. It passed CI #34 with 18 added service tests.

Step 28.1b adds staff-only `findPendingForReview`, `findReviewDetails` and `review` operations, with validated APPROVED/REJECTED decisions and optional notes of up to 2,000 characters. Flyway V5 adds review notes and a check constraint requiring consistent final reviewer/timestamp data. The review transaction locks the suggestion row and rejects a second decision; unit, integration and concurrent-review tests passed locally. A librarian may decide without a successful AI analysis. No purchase is made and no catalog record is created by a review decision. Queue, details and final decision submission are exposed through staff MVC screens; REST exposure passed CI #40 in Step 28.3e.

AI recommendations are stored separately from the librarian's review information. Multiple analysis results can be associated with the same purchase suggestion.

The `AiSuggestionResult` entity uses Hibernate JSON mapping for PostgreSQL JSONB columns containing category recommendations and potential duplicate candidates.

The Figma prototype illustrates the intended review interface using sample data.

Step 28.2 implements a provider-independent AI interface, immutable typed contracts and a deterministic offline stub (default via `library.ai.provider`). The input factory loads database categories and up to 30 relevant catalog titles, including inactive titles. PostgreSQL ranks exact normalized matches before shared-word matches. The validator rejects unknown or repeated identifiers, non-finite/out-of-range scores, excessive recommendations and invalid explanations. Empty recommendations are valid.

Staff can explicitly analyze pending suggestions. Short transactions lock the parent suggestion when creating and finishing an attempt; provider execution occurs outside a database transaction. Valid results are persisted as COMPLETED JSONB snapshots; failures are recorded as FAILED without recommendations. Prior attempts are retained, retries are explicit and a subsequent request can recover a PENDING attempt after five minutes. Late results cannot overwrite recovered attempts. AI never changes catalog records or makes the final purchase decision.

The developer reported all 562 tests passing locally: 517 baseline plus 12 stub unit tests, 12 validator unit tests, six PostgreSQL input-factory integration tests and 15 workflow integration tests. Step 28.2 passed [Java CI #36](https://github.com/LeoBrcina/library-lending-system/actions/runs/50385846715) at `7fd3a84`. No live provider calls, new dependencies or database migrations were introduced.

Lexical candidate retrieval cannot guarantee translated or semantic matches. Stub scores are heuristic, not calibrated probabilities. AI workflow tests simulate interleaved requests, not a parallel load test. Live Gemini, provider/model provenance, privacy and request controls, ADR-002 and formal evaluation remain outstanding.

Members can submit a title (255 characters) and description (4,000 characters) at `/member/purchase-suggestions` and view their own history, status, timestamps and librarian feedback. History requires MEMBER authority and an enabled database account still holding MEMBER; member identity is resolved from the principal, never from request data. Results are ordered by submission timestamp descending, then ID descending. A dedicated DTO excludes reviewer identity and AI data. The MVC form uses validation, CSRF, Post/Redirect/Get and success flash messages; desktop and mobile navigation are role-aware.

Step 28.3a adds 12 Spring/PostgreSQL history integration tests and 29 MVC tests (24 controller and five navigation tests). The developer confirmed all 603 tests passing locally; Step 28.3a passed [Java CI #37](https://github.com/LeoBrcina/library-lending-system/actions/runs/50431643346) at `2a91141`.

The developer verified submission, history, access rules and responsive presentation in the browser. Review notes are member-visible feedback, not confidential internal notes. Step 28.3d harmonizes submission authorization with the persisted-role check used by history. Full localization and final Figma alignment remain pending.

#### Staff acquisition and AI analysis interface

Staff can open the pending acquisition queue at `/staff/acquisitions` and inspect a suggestion at `/staff/acquisitions/{id}`. The queue retains oldest-first service ordering. LIBRARIAN and ADMIN authority is required for `/staff/**`; desktop and mobile navigation is role-aware. Details remain accessible after a decision. Staff can explicitly submit a CSRF-protected POST to `/staff/acquisitions/{id}/analyze`; the controller uses Post/Redirect/Get with outcome messages. A GET or refresh only retrieves persisted results. Analysis history requires an enabled database account still holding a staff role. Immutable DTOs present original JSONB category and title snapshots, scores and explanations, newest attempt first with descending ID as tie-breaker. Pending and failed attempts expose no recommendations. Prior results remain available after a failed retry or final human decision. The newest attempt expands by default, with responsive category and duplicate displays, catalog links and advisory notices. Retry eligibility remains enforced by the existing analysis service.

The developer reported 678 passing tests after Steps 28.3b–28.3c: 603 baseline plus 26 staff MVC tests, 27 PostgreSQL analysis-history integration tests and 22 AI MVC tests. That increment passed [Java CI #38](https://github.com/LeoBrcina/library-lending-system/actions/runs/50475001722) at `d1e0450`.

The developer reported successful desktop/mobile and manual workflow checks. A local screenshot of Clean Code suggestion #961 shows two analysis attempts, latest attempt #629 COMPLETED, Technology & Computing (`TECHNOLOGY_COMPUTING`) at 90.0% heuristic confidence and no identified duplicates. This is offline stub evidence, not live Gemini evaluation or an accuracy measurement. The screenshot does not establish that the catalog contains no duplicate. The developer corrected misplaced acquisition HTML templates after 68 initial rendering errors, then reported all 629 tests passing for Step 28.3b. No new dependencies or migrations were introduced.

At the end of Step 28.3c, human confirmation and persisted-role harmonization were still pending; Step 28.3d completes both. The existing MVC history remains unpaginated; the REST history is paginated from C.4. Malformed stored essential fields cause a mapping error and the MVC panel degrades to an unavailable notice. The current controller catches IllegalStateException for that fallback. Historical catalog links may return 404 if titles are deleted.

### Step 28.3d — Human confirmation and final acquisition decision

Shared Flyway V6 adds `ReviewedAiResultId`, `ConfirmedCategories` and `ConfirmedDuplicates` to purchase suggestions. A composite foreign key ensures the referenced attempt belongs to the same suggestion and prevents its deletion while referenced. JSONB arrays distinguish explicit empty selections from null legacy/pending data; the existing V5 review constraints remain intact. Human snapshots are independent of original AI output.

The confirmation resolver executes within the locked review transaction. It validates completed analysis ownership, category codes, duplicate identifiers and membership in the selected attempt; it resolves snapshot names from current reference/catalog data rather than request text. Manual reviews may select existing catalog titles through the service. Inactive titles remain eligible; nonexistent titles are rejected. Staff and member purchase-suggestion operations now check enabled persisted accounts and roles in addition to method security. The final decision, reviewer, timestamp, notes and confirmation are persisted atomically; second decisions remain conflicts. No purchases or catalog modifications are performed.

The acquisition page supports server-rendered selection of a completed attempt (latest completed by default) or independent manual review, unchecked category/duplicate choices, alternative categories, optional member-visible notes, validation feedback and CSRF-protected final submission to `/staff/acquisitions/{id}/review`. Post/Redirect/Get displays the saved decision and historical confirmation read-only. The review command retains a two-argument manual-review constructor with explicit empty collections. No new dependencies were introduced.

Developer-provided PostgreSQL output confirms V6 applied successfully and all four new purchase-suggestion constraints present. Suggestion #961 (Clean Code) was APPROVED by reviewer #1094 on 2026-12-19 at 10:45:17.455287 UTC, with analysis #629, category `TECHNOLOGY_COMPUTING` (Technology & Computing), an empty confirmed-duplicates array and notes “Relevant addition to the library's software development collection.” Original completed attempts #628 and #629 both retained their 0.9 stub confidence and empty duplicate candidates. This is actual offline workflow evidence, not live model evaluation. The developer reported successful manual checks; individual manual scenarios were not independently observed by AI.

Step 28.3d adds 121 tests: 20 persistence, 26 confirmation-resolver integration, 19 transactional review, 23 form/category and 33 review MVC tests. The developer confirmed all 799 tests passing locally and successful manual browser checks. Step 28.3d passed [Java CI #39](https://github.com/LeoBrcina/library-lending-system/actions/runs/50478711522) at `d8ad26b`.

Remaining work includes live Gemini with provider/model provenance and privacy/request controls, formal evaluation, localization and final Figma/PDF acceptance. The MVC analysis history remains unpaginated, while REST history supports database-level pagination from C.4; malformed stored AI history allows intentional manual review; an unresolved submitted AI basis requires explicit reselection before resubmission. Malformed stored human-confirmation snapshots may cause a mapping error. Switching review basis clears unsaved selections and notes; manual duplicate searching is not exposed in the MVC form. Historical catalog links may return 404 if titles are deleted. The database allows legacy reviews without confirmation, but the review service records both collections for every new decision.

### Step 28.3e — Acquisition REST and security error contract (2026-12-22)

Ten acquisition operations extend the existing thirteen catalog operations: 23 operations across 15 paths, with four public reads, seven protected reads and twelve protected writes. Session login and CSRF remain in place. All acquisition requests use dedicated DTOs and existing service-layer authorization; member identity is resolved from the authenticated account, and a member cannot retrieve another member's suggestion. A persisted analysis is retrieved by its exact suggestion/analysis pair. Submission timestamps are normalized to PostgreSQL microsecond precision so immediate creation and subsequent retrieval agree.

| Method | Path (relative to `/api/v1`) | Success |
|---|---|---|
| POST | `/member/purchase-suggestions` | 201 + Location |
| GET | `/member/purchase-suggestions` | 200 |
| GET | `/member/purchase-suggestions/{id}` | 200 |
| GET | `/staff/acquisitions` | 200 |
| GET | `/staff/acquisitions/{id}` | 200 |
| GET | `/staff/acquisitions/categories` | 200 |
| POST | `/staff/acquisitions/{id}/analyses` | 201 + Location |
| GET | `/staff/acquisitions/{id}/analyses` | 200 |
| GET | `/staff/acquisitions/{id}/analyses/{analysisId}` | 200 |
| POST | `/staff/acquisitions/{id}/review` | 200 |

Analysis creation returns the exact persisted attempt, including a FAILED attempt when processing fails; GET requests never execute AI. Member responses exclude reviewer identity, internal analysis data and staff confirmation snapshots. Staff review requires explicit confirmation arrays (empty permitted), optionally selects a completed analysis and records the final decision without purchasing or modifying catalog records. Structural validation returns 400, missing resources 404, state conflicts 409 and unacceptable but structurally valid business confirmation selections 422. Strict Jackson 3 integer deserialization is scoped to the review request's selected analysis ID and duplicate title ID elements; no global coercion change. API access denials (including missing/invalid CSRF and service authorization) return 403 with `application/problem+json` and explicit type, title, status, detail and instance fields. Other MVC access denials retain default handling. Anonymous protected requests retain login redirects when CSRF requirements are satisfied. OpenAPI documents all 19 protected operations with the 403 ProblemDetail schema.

| Increment | Added tests | Local passing total |
|---|---:|---:|
| 28.3d baseline | — | 799 |
| 28.3e.1 request DTOs | 34 | 833 |
| 28.3e.2a owner-scoped retrieval | 21 | 854 |
| 28.3e.2b member API | 35 | 889 |
| 28.3e.3a staff reads | 29 | 918 |
| 28.3e.3b.1 exact analysis retrieval | 27 | 945 |
| 28.3e.3b.2 analysis API | 33 | 978 |
| 28.3e.3c.1 semantic confirmation errors | 19 | 997 |
| 28.3e.3c.2 final review API | 39 | 1,036 |
| 28.3e.4a PostgreSQL REST workflow | 7 | 1,043 |
| 28.3e.4b.1 strict JSON contract | 26 | 1,069 |
| 28.3e.4b.3a.1 security error contract | 18 | 1,087 |
| 28.3e.4b.3a.2 OpenAPI contract | 1 | 1,088 |

The developer confirmed all 1,088 tests passing locally. The seven full REST workflow integration tests use PostgreSQL and form-authenticated sessions with the offline stub. The JSON contract suite initially exposed ten unexpected successful requests; scoped strict integer handling corrected them. The security suite initially failed thirteen assertions for the missing type field; explicitly mapping the standard ProblemDetail properties resolved the failures without relaxing assertions. The OpenAPI integration suite now has ten tests. No new migration or dependency was needed.

Authenticated Swagger verification: suggestion #4978 (Clean Code), member #1093, submitted 2026-12-22 18:21:46.895710 UTC. Stub analysis #2403 completed at 18:26:08.638145 UTC and recommended Technology & Computing (`TECHNOLOGY_COMPUTING`) with heuristic confidence 0.9 and no duplicate candidates. Reviewer #1094 approved at 18:29:39.541103 UTC, confirmed analysis #2403 and the technology category with empty confirmed duplicates, and recorded notes: “Relevant addition to the library's software development collection.” Member history exposed the decision and notes without staff-only details. Member-to-staff access and invalid CSRF returned the generic 403 ProblemDetail; fractional analysis/duplicate IDs returned 400; valid integer replay and repeated analysis returned 409; an unknown category returned 422. The initial Swagger fractional-ID discrepancy was traced to the submitted default example body; the corrected request was rejected with 400. The final pending queue excluded #4978, the recorded review remained unchanged and original analysis #2403 remained intact. Creation Location headers are covered by automated tests; they were not included in the pasted manual evidence. Missing CSRF was reported blocked, with the exact body not supplied; invalid CSRF was explicitly verified. No live Gemini calls or model accuracy claims are made.

C.4 provides consistent database-level REST pagination for catalog titles, physical copies, member purchase suggestions, the pending staff acquisition queue and AI analysis history. The category reference list remains an unpaginated array. Existing MVC collection methods remain compatible. Actual circulation, scheduling, full localization, final deployment acceptance and performance evidence remain outstanding. Step 28.3e passed CI #40. The bounded acquisition UI/Figma alignment in Step 28.3f passed CI #41. Step 28.3g resolved the login redirect defect and passed CI #42. Step 28.4a.1 passed CI #43 with 1,134 locally passing tests. Step 28.4b.1 adds the versioned prompt, structured schema and request factory, with 1,159 locally passing tests. Step 28.4b.1 passed CI #44. Step 28.4b.2a passed CI #45 with 1,277 locally passing tests. Step 28.4b.2b adds HTTP transport with 1,328 locally passing tests and passed CI #46. Step 28.4c.1 passed CI #47 with 1,361 locally passing tests. Steps 28.4c.2–28.4d.2b add network safeguards and backend provenance with 1,504 locally passing tests. CI #48 passed. Staff provenance presentation and conditional provider activation are now locally verified. Next: permitted live verification and ten genuine evaluation cases, followed by early engineering foundations and circulation.

### Step 28.3f — Explicit review basis and bounded UI alignment (2026-12-22)

An invalid MVC review submission previously risked losing its selected AI analysis when the form was redisplayed. The controller now distinguishes unresolved or invalid submitted analysis identifiers from intentional manual reviews. If a submitted basis cannot be resolved, the interface displays an explicit warning and requires the librarian to load a review basis before presenting the final review form again. Reloading clears unsaved selections and notes. Initial manual review and intentional manual selection remain available, including when AI history is unavailable. The service remains the authority for business validation and authorization; no REST contract, dependency or schema change was introduced.

The developer ran eight new `AcquisitionReviewBasisTests`: six initially failed and two positive controls passed, with no execution errors. After the correction, the developer reported the focused and full suites passing, bringing the local baseline from 1,088 to 1,096. Temporary updater removed. Step 28.3f passed [Java CI #41](https://github.com/LeoBrcina/library-lending-system/actions/runs/51167955611) at `9fcade5`.

The developer applied an engineered Figma AI prompt to the existing AI-Assisted Purchase Suggestion Review frame. Read-only MCP inspection confirmed the updated content and preserved frame ID `40:1494`, 1440px width and increased height from 2747 to 2983px. The six desktop screens and two 390px mobile variants remain represented. The prototype now shows explicit analysis execution and review-basis selection, optional category confirmation without a primary category, individual duplicate confirmation, member-visible notes and final decision warnings. Google Gemini remains labeled as the intended provider and findings as illustrative. The developer confirmed the implemented acquisition review at 1440 × 900 and 390 × 844; the mobile console check `document.documentElement.scrollWidth <= window.innerWidth` returned `true`. No new contrast measurement or comprehensive visual/accessibility audit is claimed. The existing prototype PDF predates this alignment and must be regenerated at final design acceptance.

An intermittent post-login 404 was observed during account switching at `/.well-known/appspecific/com.chrome.devtools.json?continue`. The saved-request mechanism was subsequently confirmed and corrected in Step 28.3g, preserving intentional protected-page login redirects. No live AI call or evaluation result is claimed.

### Step 28.3g — Chrome DevTools saved-request correction (2026-12-22)

The developer observed intermittent post-login 404 responses when switching accounts with DevTools open. Ten new `LoginSavedRequestIntegrationTests` use real PostgreSQL-backed accounts, BCrypt form login and HTTP sessions. The initial run produced six failures and four passes, with no errors or skips. An anonymous GET to `/.well-known/appspecific/com.chrome.devtools.json` returned 302 rather than 404, became the saved login destination for both member and librarian accounts, and overwrote legitimate saved member/staff destinations. Account switching after logout reproduced the same redirect ending in `?continue`.

`WebSecurityConfig` now permits anonymous GET requests to that exact discovery path only. There is no new endpoint: the missing resource can return 404 without becoming a saved login destination. The existing default success URL `/catalog` and legitimate saved-request navigation remain intact; no broad `/.well-known/**` exception, new dependency, migration or change to CSRF, role restrictions or disabled-account enforcement was introduced.

The developer confirmed all 1,106 tests passing after the correction (ten added since Step 28.3f) and successful manual account switching with DevTools open. A harmless background discovery 404 may still occur; it must not become the main login destination. This is a targeted regression correction, not a comprehensive security audit. Step 28.3g passed CI #42. Next: Gemini integration and ten genuine evaluation cases.

### Step 28.4a — Gemini architecture and validated configuration (2026-12-23)

The selected model is `gemini-3.5-flash-lite`, with Spring RestClient and the stateless Gemini Interactions API planned. The developer's Google AI Studio project showed Free tier with billing not configured, and the selected model displayed 15 requests/minute, 250,000 tokens/minute and 500 requests/day. These are account-specific limits observed on that date, not guaranteed future quotas. Zero AI expenditure is a project constraint: do not activate billing or intentionally use paid services. Free-tier usage must comply with provider terms; public EEA deployment with live AI remains an unresolved constraint.

`GeminiProperties` and `GeminiConfiguration` register immutable, validated configuration. `application.properties` retains `library.ai.provider=stub` and defines environment-backed Gemini settings: `GEMINI_API_KEY` (empty by default), `GEMINI_MODEL` (gemini-3.5-flash-lite), `GEMINI_CONNECT_TIMEOUT` (5s), `GEMINI_READ_TIMEOUT` (30s), `GEMINI_MAX_OUTPUT_TOKENS` (2048), `GEMINI_MAX_CONCURRENT_REQUESTS` (2), `GEMINI_MAX_REQUESTS_PER_MINUTE` (5) and `GEMINI_MAX_REQUESTS_PER_DAY` (50). Bounds and cross-property checks reject invalid configuration; the properties record redacts its key in `toString()`. A missing key is allowed in stub mode. Live activation must require a key. The developer obtained a free-tier key separately; no secret is included in source or documentation.

The developer reported all 1,134 tests passing after the increment, including 28 configuration tests for binding, key handling, model syntax, timeouts, limits and consistency. No HTTP transport, prompt implementation, actual rate enforcement, live provider activation, provenance migration, live evaluation or new dependency is introduced. Step 28.4a.1 subsequently passed [Java CI #43](https://github.com/LeoBrcina/library-lending-system/actions/runs/51374244134) at `6c088bd`. Prompt construction and structured response schema were subsequently implemented in Step 28.4b.1.

### Step 28.4b.1 — Gemini prompt and structured request construction (2026-12-23)

`GeminiPromptFactory` defines the versioned `acquisition-v1` system instruction and uses Jackson to serialize the existing analysis input separately as untrusted data. The prompt limits recommendations to supplied category codes and catalog candidate IDs, requires evidence-based scores and concise English duplicate explanations, permits empty arrays and retains human decision authority. Separating instructions from data reduces prompt-injection risk but does not eliminate it. The input excludes separate member account fields; free-text descriptions can still contain personal information.

`GeminiResponseSchema` defines a static JSON schema with both required recommendation arrays, zero to three categories, zero to five duplicate candidates, positive integer title IDs, scores in the range 0–1 and no extra object fields. The existing business validator remains authoritative for permitted identifiers, uniqueness and explanation length. `GeminiRequestFactory` assembles the configured model and output-token limit, JSON response format, separate system instruction and serialized input. Requests specify `store: false`, `stream: false`, `background: false` and an empty tools list; no prior interaction ID or API key is included in the body. The provider-default thinking behavior is unchanged.

The developer confirmed all 1,159 tests passing locally (1,134 baseline plus 25 new `GeminiRequestFactoryTests`). Tests verify instruction content, serialization including Croatian characters and embedded instructions, separate account-field exclusion, request settings, key exclusion and schema structure. These are offline request-construction tests, not evidence of live API acceptance, prompt-injection immunity or model accuracy. No external API requests, dependencies, migrations or changes to the existing provider interface were introduced. The stub remains active; HTTP transport, strict response parsing, actual request-limit enforcement, provenance, provider activation and genuine evaluation remain outstanding. Billing remains disabled and no AI expenditure is intended. Step 28.4b.1 passed [Java CI #44](https://github.com/LeoBrcina/library-lending-system/actions/runs/51377581462). Strict response parsing and HTTP transport were subsequently implemented in Steps 28.4b.2a and 28.4b.2b.

### Step 28.4b.2a — Strict Gemini response parsing (2026-12-23)

`GeminiResponseParser` parses the expected completed Interactions API envelope and extracts text fragments from one `model_output` step. Thought and user-input steps are ignored; unexpected step types, multiple output steps and absent output are rejected. `GeminiParsedResponse` retains the typed recommendations and nullable provider-reported model identifier. A dedicated Jackson mapper rejects duplicate keys and trailing JSON documents without changing global serialization. The parser checks exact recommendation fields, JSON primitive types, positive integral IDs within the Long range, finite scores in [0, 1], collection limits and text lengths. The existing business validator remains responsible for allowed and repeated category codes and catalog identifiers.

Parser limits are 262,144 characters for the envelope and 32,768 characters for generated text. These are post-receipt character limits, not transport-level byte or memory bounds. `GeminiProviderException` exposes fixed failure reasons and messages without retaining raw provider content or nested causes. The developer corrected an initial exception-class package placement issue without changing the original exception implementation.

The developer confirmed 1,277 passing tests (1,159 baseline plus 118 parser cases, including parameterized cases). Tests use synthetic responses and exercise structural failures, strict types, bounds, sanitized errors and compatibility with the business validator. No live API response, provider compatibility, model accuracy, transport timeout or quota enforcement is verified. No dependency, migration, active provider change or external call was introduced. Billing remains disabled; zero expenditure remains the project constraint. Step 28.4b.2a passed [Java CI #45](https://github.com/LeoBrcina/library-lending-system/actions/runs/51381089458) at `4675cbf` with 1,277 locally passing tests. HTTP transport was subsequently implemented in Step 28.4b.2b.

### Step 28.4b.2b — Gemini HTTP transport (2026-12-23)

`GeminiHttpClient` uses Spring RestClient with a fixed HTTPS POST destination (`https://generativelanguage.googleapis.com/v1/interactions`), the `x-goog-api-key` header and the existing request factory and strict response parser. `GeminiHttpConfiguration` constructs a dedicated JDK-backed client with redirects disabled and configured connection/read timeouts. Property registration remains separate. The key is required before a request is attempted, not for stub-mode startup. There is no application-level automatic retry or fallback to another provider.

The client checks HTTP status and JSON content type, rejects declared bodies over 256 KiB and reads at most 262,145 bytes before rejecting oversized input. Strict UTF-8 decoding precedes parsing. External error bodies are not parsed or attached to exceptions. HTTP 401/403 map to authentication failure, 429 to rate limiting, 408/5xx to service unavailability, other 4xx to request rejection, and unexpected redirects to invalid response. Communication exceptions become sanitized transport failures; parser failure categories are preserved.

The developer confirmed all 1,328 tests passing locally (1,277 baseline plus 51 HTTP test cases). `MockRestServiceServer` exercises request construction, response parsing, status mapping, missing credentials, simulated transport failures, no application-level retries, response byte limits and malformed UTF-8. These tests replace the actual request factory and do not establish real network timeout behavior, actual redirect prevention, bounded transport cleanup or an end-to-end execution deadline. In particular, underlying response cleanup can consume more bytes than the application reader accepts. Actual concurrency/quota enforcement, transport hardening, provenance, provider activation and live compatibility remain outstanding. No live Gemini calls, new dependencies or migrations were introduced; the stub remains active and billing remains disabled. Step 28.4b.2b passed [Java CI #46](https://github.com/LeoBrcina/library-lending-system/actions/runs/51384102156) at `2f57792` with 1,328 locally passing tests. Request admission safeguards were subsequently implemented in Step 28.4c.1.

### Step 28.4c.1 — Gemini concurrency and rolling quotas (2026-12-23)

The singleton Gemini HTTP client owns an in-memory request limiter. Synchronized admission atomically checks concurrent requests and rolling 60-second and 24-hour quotas using monotonic elapsed time. Defaults are two concurrent requests, five admissions per minute and 50 per 24 hours. Every admitted attempt consumes quota even if it fails; rejected admissions do not consume quota. Null input and missing credentials fail before admission. Try-with-resources releases concurrency capacity without refunding quota, and repeated permit closure is harmless. No automatic retries or new dependencies are introduced.

The developer reported all 1,361 tests passing (1,328 baseline plus 23 limiter and ten mocked HTTP safeguard tests). Tests cover window boundaries, concurrent admission races, permit release and failure accounting. The preceding transport commit passed CI #46; Step 28.4c.1 passed [Java CI #47](https://github.com/LeoBrcina/library-lending-system/actions/runs/51385969725) at `974b8b6` with 1,361 locally passing tests. The limits are per client instance and reset at restart; they do not enforce a project-wide token quota or distinguish local rejection from Google HTTP 429. Local network safeguards and backend provenance were subsequently implemented in Steps 28.4c.2–28.4d.2b. The stub remains active; no live Gemini calls or expenditure are reported.

### Steps 28.4c.2–28.4d.2b — Transport safeguards and analysis provenance (2026-12-23)

Step 28.4c.2 registers the dedicated JDK HTTP client with a Spring-managed shutdown lifecycle and tests the production request factory through a loopback HTTP server. The developer reported passing network tests covering withheld headers, stalled and continuously slow bodies, redirects, oversized and unfinished responses, and concurrency recovery. The suite uses synthetic credentials and no external network calls. These results establish behavior in the tested scenarios, not a hard deadline covering JVM stalls or a bound on all underlying network buffering. Local cancellation does not guarantee remote cancellation. The developer corrected test-source placement and the Jackson 3 JsonMapper import during integration. The reported baseline after this step was expected to be 1,378; the subsequent confirmed totals are consistent with 17 additional cases.

Step 28.4d.1 introduces Flyway V7 and nullable provider, requested model, reported model and prompt version columns with PostgreSQL combination and processing-state constraints. Historical rows retain unknown provenance without backfill. STUB has no model or prompt metadata; GEMINI requires requested model and prompt version, with optional reported model. Initial provenance is immutable through the entity API and Hibernate update mappings, not arbitrary SQL. Reported model is write-once through the entity API and must be finalized before flush. The developer reported 1,449 passing tests (71 additional entity and persistence cases).

Step 28.4d.2a adds immutable provider metadata and execution-result contracts. The stub explicitly identifies itself and the default execute method delegates to analyze, preserving existing recommendation behavior. The developer reported 1,485 passing tests (36 additional cases). Step 28.4d.2b records initial metadata in the pending-attempt transaction, executes outside database transactions and finalizes under the existing suggestion lock. Successful responses and business-validation failures retain available reported model metadata; invalid recommendations are never persisted. Failed transport/parser executions may lack reported model metadata. Late responses cannot alter recovered stale attempts. Historical provenance remains unknown. The developer reported 1,504 passing tests (19 additional lifecycle cases), including the existing regression suite.

The combined backend checkpoint adds 143 cases over the 1,361-test CI #47 baseline. The stub remains active; no live Gemini calls or expenditure are reported. Per-instance volatile quotas and provider-side token enforcement remain limitations. The database permits entirely unknown provenance for compatibility; the application analysis service now records explicit provenance on new attempts. Staff-facing DTO/MVC/REST presentation and provider activation were subsequently implemented. No independent local test execution by the assistant is claimed. Steps 28.4c.2–28.4d.2b passed [Java CI #48](https://github.com/LeoBrcina/library-lending-system/actions/runs/51393647036) at `1169fac` with 1,504 locally passing tests (143 additional cases).

### Steps 28.4d.2c–28.4e.2 — Staff provenance and configurable Gemini provider (2026-12-23)

Step 28.4d.2c.1 exposes provider, requested model, reported model and prompt version in staff history DTOs and REST responses, including explicit nulls for unavailable metadata. Existing POST and GET routes reuse the history mapping. Recommendations remain restricted to completed attempts. Seventeen PostgreSQL/REST integration cases were added. Two existing exact response-schema assertions were updated to accommodate the four fields after the initial regression run identified the mismatch. The developer confirmed 1,521 passing tests after correction.

Step 28.4d.2c.2 adds a reusable Thymeleaf provenance fragment and presents provider identity in the latest analysis, history and independently selected review basis. Historical rows display “Provenance not recorded”; stub rows display “Local deterministic stub”; model and prompt details are shown only for Gemini. Twelve MVC cases cover rendering, unavailable metadata and escaping. The developer confirmed 1,533 passing tests and manually verified historical attempt #2513, newly executed stub attempt #4339, selection of #2513 while #4339 remained latest, and no horizontal overflow at the 390 × 844 viewport. Gemini rendering uses synthetic fixtures; live browser verification remains outstanding.

Step 28.4e.1 implements `GeminiPurchaseSuggestionAiProvider` as a thin adapter around `GeminiHttpClient`. It captures immutable requested-model/prompt metadata, delegates one execution and preserves the nullable reported model. It does not retry, fall back, modify recommendations or own database operations. Twenty-four offline unit cases were added, including propagation of all ten sanitized failure reasons. The developer reported all tests passing; expected cumulative total 1,557.

Step 28.4e.2 selects the provider through `AI_PROVIDER` (default `stub`), accepts only lowercase `stub` and `gemini`, and conditionally constructs the Gemini HTTP transport and adapter. Missing or blank credentials prevent Gemini startup. Gemini properties remain validated in stub mode, but no Gemini HTTP client is created. CI explicitly selects the stub and clears the key. Nineteen context cases verify selection, configuration, singleton scope and shutdown. The developer reported all tests passing, with an expected cumulative total of 1,576 (72 cases added since CI #48). Manual IntelliJ checks confirmed successful stub startup without a key, Gemini startup failure without a key (`Gemini API configuration is incomplete.`), and unsupported-provider startup failure (`Unsupported AI provider. Use 'stub' or 'gemini'.`). Both negative runs exited with code 1 and closed Tomcat and HikariCP; Flyway validated schema V7. The assistant reviewed both failure logs. No independent local test execution by the assistant is claimed.

The default operating mode remains offline. For permitted local Gemini verification only, select `AI_PROVIDER=gemini` and provide `GEMINI_API_KEY` through an unshared runtime environment; never commit the key. Startup verifies presence, not validity, of credentials. Do not enable billing. Before any external execution verify current provider terms, model availability, free-tier eligibility and request/response compatibility; use synthetic non-personal inputs. Public EEA live-AI deployment remains unresolved. In-memory request quotas are per instance and reset at restart; they do not guarantee zero cost. At the end of Step 28.4e.2 no live calls had been made. Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved. Final prototype alignment remains outstanding.

## 4. Key Business Rules

The current project design includes the following policies:

| Rule | Value |
|---|---|
| Standard loan period | 21 days |
| Maximum active loans per member | 5 |
| Renewal extension | 14 days |
| Maximum renewals per loan | 2 |
| Overdue renewal | Not permitted |
| Renewal when another member has reserved the title | Not permitted |
| Overdue fine | €0.20 per overdue calendar day per loan |
| Reservation eligibility | Only when no borrowable copies exist |
| Reservation order | First-in-first-out (FIFO) |
| Reservation pickup deadline | 3 days |

Outstanding unpaid fines do not independently prevent borrowing.

Physical-copy management follows additional rules:

- Physical condition and circulation status are separate properties.
- Accepted conditions are `NEW`, `GOOD`, `FAIR`, `POOR` and `DAMAGED`.
- Accepted statuses are `AVAILABLE`, `ON_LOAN`, `ON_HOLD`, `MAINTENANCE` and `WITHDRAWN`.
- Copies in `POOR` or `DAMAGED` condition must be placed in maintenance.
- Inventory metadata can be edited only when a copy is available or in maintenance.
- Withdrawal preserves the physical-copy record and its history.
- Permanent deletion is prohibited when relevant loan or reservation-allocation history exists.
- Releasing a copy from maintenance requires an active title, acceptable condition and no conflicting circulation or reservation state.
- Acquisition dates are optional but cannot be in the future.

Book Title management follows additional rules:

- A title cannot be deactivated when active loans, active reservations or copies in `ON_LOAN` or `ON_HOLD` status exist.
- Deactivation preserves the Book Title record and its relationships.
- Permanent deletion is permitted only when a title has no physical copies and no reservation history.
- Category records shared with other titles are preserved when a Book Title is deleted.
- Physical Copy creation and Book Title deactivation use the same parent-row locking strategy to prevent conflicting concurrent operations.

Book Title and Physical Copy administrative operations use service-level validation, role authorization, database integrity constraints and appropriate locking.

These policies are documented in greater detail in [docs/decisions.md](docs/decisions.md) and [ADR-001](docs/adr/001-persistence-model.md).

**Implementation note:** Book Title and Physical Copy administration rules have been implemented and tested. Loan renewals, reservation allocation, overdue fine calculation and other circulation policies remain planned business rules until their services are implemented and verified.

## 5. M1 Deliverables

The following materials were prepared for the first milestone.

| Deliverable | Status | Location |
|---|---|---|
| Project topic selection | Confirmed | P03 Library Lending System |
| Domain ER diagram | Completed | [PNG](docs/diagrams/LibraryLendingSystem_ERD.drawio.png), [PDF](docs/diagrams/LibraryLendingSystem_ERD.drawio.pdf), [draw.io](docs/diagrams/LibraryLendingSystem_ERD.drawio) |
| Architecture Decision Record | Completed | [ADR-001](docs/adr/001-persistence-model.md) |
| Initial Spring Boot application | Generated and started locally | [src/main](src/main) |
| PostgreSQL database configuration | Created and verified locally | [compose.yaml](compose.yaml) |
| Low-fidelity Figma wireframes | Generated and reviewed | [docs/wireframes-m1](docs/wireframes-m1) |
| AI provider selection | Google Gemini | [docs/decisions.md](docs/decisions.md) |
| Hosting provider selection | Render Free + Neon Free | [docs/decisions.md](docs/decisions.md) |
| AI usage documentation | Maintained | [docs/ai-usage.md](docs/ai-usage.md) |

### Domain Model

The initial ER diagram defines 12 application tables organized around:

- Book titles, physical copies and categories.
- Users and roles.
- Loans, reservations and fine accruals.
- Member purchase suggestions and AI analysis results.

The diagram includes a parent-child relationship between book titles and physical copies, an attributed many-to-many relationship for categories and optional relationships for reservation allocation.

The ER diagram is available as a [single-image PNG](docs/diagrams/LibraryLendingSystem_ERD.drawio.png), a [PDF](docs/diagrams/LibraryLendingSystem_ERD.drawio.pdf) and an [editable draw.io file](docs/diagrams/LibraryLendingSystem_ERD.drawio).

### M1 Low-Fidelity Figma Wireframes

The low-fidelity wireframes contain 11 main screen layouts and three state variations.

The screens cover public and member workflows, librarian operations, administrator user management and application feedback states.

**Figma design file:**

[View P03 Library Lending System UI/UX Prototype](https://www.figma.com/design/PiQSnO17vQGKHeqz3ktlb1/P03-Library-Lending-System---UI-UX-Prototype)

**M1 wireframe PDF exports:**

- [Public and Member](docs/wireframes-m1/A%20-%20Public%20and%20Member.pdf)
- [Librarian](docs/wireframes-m1/B%20-%20Librarian.pdf)
- [Administrator](docs/wireframes-m1/C%20-%20Administrator.pdf)
- [State Variations](docs/wireframes-m1/D%20-%20State%20Variations.pdf)

The grayscale M1 wireframes are preserved separately from the M2 high-fidelity designs.

## 6. M2 Persistence and Catalog Implementation

### Database Schema and Migrations

PostgreSQL 17 is used as the application's relational database. Flyway manages versioned schema changes and reference data.

The following migrations have been implemented and applied successfully:

| Migration | Purpose |
|---|---|
| `V1__create_library_schema.sql` | Creates the 12 application tables, relationships, constraints and initial indexes |
| `V2__strengthen_reservation_constraints.sql` | Strengthens reservation consistency, copy allocation and loan-return integrity |
| `V3__seed_reference_data.sql` | Seeds three application roles and ten library categories |

Hibernate is configured with `ddl-auto=validate`, meaning Flyway owns schema creation while Hibernate validates the JPA mappings.

Applied Flyway migrations are not modified. Subsequent database changes will use new migrations.

No additional migration was necessary for the M2 entity and repository implementations.

### Implemented JPA Entities

The persistence layer includes:

**Catalog:**

- `BookTitle`
- `BookCopy`
- `Category`
- `BookCategory`
- `BookCategoryId`

**Users and roles:**

- `AppUser`
- `Role`

**Circulation:**

- `Reservation`
- `ReservationStatus`
- `Loan`
- `FineAccrual`

**Purchase suggestions:**

- `PurchaseSuggestion`
- `PurchaseSuggestionStatus`
- `AiSuggestionResult`
- `AiProcessingStatus`

Additional domain enums include `BookCopyCondition` and `BookCopyStatus`.

The mappings demonstrate:

- A one-to-many relationship between book titles and physical copies.
- An attributed many-to-many relationship between book titles and categories.
- A many-to-many relationship between users and roles.
- Optional relationships for reservation allocation, loan fulfillment and librarian review.
- Relationships between loans and fine accruals.
- Relationships between purchase suggestions and AI analysis results.

`BookCategoryId` provides the composite identifier for the attributed book-category association.

User-role assignments use the existing `UserRoles` join table without a separate association entity.

The database schema also provides constraints for active loans, active reservations, reservation allocations, fine accrual uniqueness and other integrity requirements.

Actual circulation transitions and scheduled processing remain future service-layer work.

### Spring Data Repositories

The implemented repositories are:

**Catalog:**

- `BookTitleRepository`
- `BookCopyRepository`
- `CategoryRepository`
- `BookCategoryRepository`

**Users and roles:**

- `AppUserRepository`
- `RoleRepository`

**Circulation:**

- `ReservationRepository`
- `LoanRepository`
- `FineAccrualRepository`

**Purchase suggestions:**

- `PurchaseSuggestionRepository`
- `AiSuggestionResultRepository`

Repositories provide the required persistence operations and selected queries for catalog searching, role lookup, member records, reservation ordering, active loans, fine accruals and purchase suggestion history.

An entity graph is used for retrieving application users together with their assigned roles.

The Book Title repository also provides locking and existence checks used by title lifecycle operations and Physical Copy creation.

The required measured N+1 demonstration and SQL comparison remain pending.

### Book Title Management

The application includes Spring MVC and Thymeleaf workflows for:

- Listing book titles.
- Searching, filtering, sorting and pagination.
- Creating book titles.
- Viewing book title details.
- Editing book title information.
- Deactivating eligible book titles.
- Deleting eligible book titles.
- Assigning and updating categories.
- Selecting the primary category.
- Handling invalid form submissions.
- Handling missing book titles.
- Displaying flash messages after successful operations.

The implementation uses:

- `BookCatalogQueryService`
- `BookTitleService`
- `BookTitleServiceImpl`
- `CategoryQueryService`
- `BookCatalogController`
- `BookTitleManagementController`

Form objects and service DTOs separate the web layer from JPA entities.

Deactivation and deletion have separate confirmation workflows. State-changing actions use POST requests and invoke the corresponding service operations.

The service layer prevents deactivation when active loans, active reservations or copies in protected circulation states exist.

Permanent deletion is restricted to titles without physical copies or reservation history. Existing category records are preserved.

The lifecycle operations use a pessimistic lock on the Book Title row. Physical Copy creation locks the same parent row before checking whether the title is active.

The workflows were verified with integration tests, MVC tests, a concurrency test and manual application testing.

### Physical Copy Management

The application includes physical-copy administration through the Book Title Details interface.

Implemented operations include:

- Add Physical Copy.
- Edit Physical Copy.
- Withdraw Physical Copy.
- Delete eligible Physical Copy.
- Release Physical Copy from Maintenance.

The implementation includes:

- `BookCopyService`
- `BookCopyServiceImpl`
- `BookCopyManagementController`
- `BookCopyForm`
- `BookCopyCommand`
- `BookCopyDetails`

The service layer enforces inventory validation, permitted administrative operations, historical-reference restrictions and maintenance-release conditions.

Physical-copy modifications use pessimistic locking where appropriate.

Creation also locks the parent Book Title row before checking whether the title is active. This coordinates creation with Book Title deactivation.

Withdrawal and deletion use separate confirmation pages. State-changing operations use POST requests.

Physical-copy inventory is displayed in a table with horizontal scrolling on narrow screens.

The user interface was manually reviewed for creation, editing, release, withdrawal, deletion, validation, protected statuses and responsive behavior.

### Persistence and Application Tests

The project contains automated tests covering:

- Catalog entity relationships and database constraints.
- Book Title creation, editing, deactivation and deletion.
- Book Title lifecycle restrictions and category preservation.
- Book Title services and MVC workflows.
- Physical-copy validation.
- Physical-copy creation and retrieval.
- Physical-copy metadata updates.
- Withdrawal and deletion restrictions.
- Maintenance release.
- Acquisition-date validation.
- Concurrent Book Title deactivation and Physical Copy creation.
- User and role persistence.
- Circulation persistence and constraints.
- Purchase suggestion persistence.
- AI analysis result history and PostgreSQL JSONB mapping.

The circulation persistence tests include duplicate active-loan rejection, reservation ordering, fine accrual uniqueness and optimistic-lock behavior.

The purchase suggestion tests verify member ownership, librarian review information, status queries, multiple AI results and JSONB serialization and retrieval.

The Book Title lifecycle tests cover service-level restrictions, web confirmation and POST workflows, successful and rejected operations and synchronization with Physical Copy creation.

**M2 Book Title lifecycle checkpoint:** `./mvnw clean verify` completed successfully with 181 passing tests. Later verification results are recorded in the project status section.

These tests establish the functionality currently implemented. They do not establish that the planned circulation, security or live AI workflows are complete.

Repository slice tests, full Testcontainers integration tests, deterministic AI stub tests and service-package coverage measurement are implemented. Continue extending tests with new business functionality.

## 7. M2 High-Fidelity Figma Prototype

The M2 UI/UX work builds on the preserved M1 wireframes and provides a visual foundation for the Spring MVC and Thymeleaf application.

The Figma file contains three main pages:

1. `01 - Low-Fidelity Wireframes`
2. `02 - Components`
3. `03 - High-Fidelity Screens`

The high-fidelity designs use forest green (`#163A39`), warm ivory (`#F6F5F1`), muted gold (`#C78E52`), Inter typography, Auto Layout and reusable Figma components.

### Reusable Component Library

Eight native reusable component families were created:

- Button
- Text Input
- Select
- Status Badge
- Alert
- Navigation Item
- Catalog Table Row
- Category Badge

The component library contains 36 component variants. The components use consistent visual states, spacing and typography.

### High-Fidelity Screens

Six desktop frames at 1440px width were prepared and inspected:

| Figma frame | Purpose |
|---|---|
| Book Catalog | Search, filtering and management of bibliographic titles |
| Edit Book Title | Editing title information and categories |
| Book Title Details & Physical Copies | Displaying title information and managing physical copies |
| Book Catalog — Empty Results | Showing an unsuccessful catalog search |
| Edit Book Title — Validation Errors | Demonstrating required-field validation and preserved form values |
| AI-Assisted Purchase Suggestion Review | Reviewing AI category suggestions and possible duplicates before a human decision |

Two responsive frames at 390px width were also prepared:

- Book Catalog — Mobile 390
- Edit Book Title — Mobile 390

The mobile catalog replaces the desktop table with stacked book cards. The mobile edit form uses a single-column layout while retaining the original fields and classification controls.

### Clickable Prototype

A native Figma prototype demonstrates the librarian's catalog-management workflow:

1. Open the Book Catalog.
2. Select View for a book title.
3. Open the title details and select Edit Title.
4. Use Save to return to the title details with success feedback.
5. Return to the catalog using the breadcrumb.

Cancel navigation was also connected. The developer tested the main navigation flow successfully in Figma presentation mode.

The prototype demonstrates intended navigation rather than working backend functionality. Form submissions inside Figma do not persist records.

The corresponding catalog and physical-copy workflows have since been implemented separately in the Spring Boot application.

### Thymeleaf Template Mapping

The following table maps the approved Figma designs to the current or planned Thymeleaf implementation.

| Figma frame | Thymeleaf implementation | Status |
|---|---|---|
| Book Catalog | `templates/catalog/list.html` | Implemented |
| Edit Book Title | `templates/catalog/edit.html` | Implemented |
| Book Title Details & Physical Copies | `templates/catalog/details.html` | Implemented |
| Book Catalog — Empty Results | `templates/catalog/list.html` | Implemented |
| Edit Book Title — Validation Errors | `templates/catalog/edit.html` | Implemented |
| AI-Assisted Purchase Suggestion Review | `/staff/acquisitions/{id}` | Queue/details, offline AI and final human review implemented; final Figma alignment pending |
| Book Catalog — Mobile 390 | Responsive catalog layout | Implemented |
| Edit Book Title — Mobile 390 | Responsive Book Title form | Implemented |

Additional Book Title lifecycle templates include:

- `templates/catalog/deactivate.html`
- `templates/catalog/delete.html`

Additional Physical Copy templates include:

- `templates/catalog/copies/create.html`
- `templates/catalog/copies/edit.html`
- `templates/catalog/copies/withdraw.html`
- `templates/catalog/copies/delete.html`

The actual application uses a shared catalog workspace and reusable layout fragments.

The implementation follows the approved visual design while adapting certain interactions to the requirements of the working application.

The Physical Copy inventory retains a horizontally scrollable table on mobile instead of introducing a separate card layout.

### Accessibility Review

A read-only inspection of the desktop and mobile Figma screens extracted foreground and background colors for numerical WCAG contrast analysis.

All 20 distinct text/background combinations identified by that inspection met the WCAG AA minimum contrast ratio of 4.5:1 for normal text.

Representative results include:

| Combination | Contrast ratio |
|---|---:|
| Primary text on white | 13.20:1 |
| Secondary text on white | 5.79:1 |
| Secondary text on ivory | 5.30:1 |
| White text on forest green | 12.36:1 |
| Error text on pale red | 6.55:1 |
| Input border on white | 3.64:1 |
| Focus outline on white | 4.77:1 |

Some light decorative colors fall below the 3:1 non-text contrast target and must not be the sole meaningful control or status indicators.

The review does not establish full WCAG compliance. Keyboard navigation, screen-reader behavior, browser-rendered contrast and other accessibility requirements must be verified after implementation.

### Figma Deliverables

- [Figma design and prototype file](https://www.figma.com/design/PiQSnO17vQGKHeqz3ktlb1/P03-Library-Lending-System---UI-UX-Prototype)
- [High-fidelity prototype PDF](docs/prototype.pdf)
- [UI/UX design rationale and accessibility review](docs/design-rationale.md)
- [AI usage and verification log](docs/ai-usage.md)

The developer exported an eight-page high-fidelity prototype PDF and visually checked the two mobile frames on its final pages.

The Figma link is recorded, but anonymous or public viewing permissions still require verification.

## 8. Local Development Setup

### Prerequisites

- JDK 25
- Docker Desktop with Docker Compose
- Git

The repository includes Maven Wrapper, so a separate Maven installation is not required.

### Start PostgreSQL

Create a local `.env` file using `.env.example` as a reference.

Configure the PostgreSQL database name, username and a local password.

The `.env` file is ignored by Git and must not be committed.

Start PostgreSQL:

```bash
docker compose up -d
```

Check the database container:

```bash
docker compose ps
```

The development configuration exposes PostgreSQL on:

```text
127.0.0.1:5433
```

PostgreSQL runs on its standard port 5432 inside the Docker container. Port 5433 is used for the Windows host connection.

### Configure the Application

The Spring Boot application reads its database password from the `DB_PASSWORD` environment variable.

The local datasource defaults to:

```text
jdbc:postgresql://localhost:5433/library_lending
```

The default database username is `library_app`.

Set `DB_PASSWORD` in your local environment or in a local IntelliJ IDEA Run Configuration before starting the application.

Do not commit passwords, API keys or other credentials.

### Build and Test

From the repository root, run:

```bash
./mvnw clean verify
```

The developer reported all 562 tests passing locally: 517 baseline plus 12 stub unit tests, 12 validator unit tests, six PostgreSQL input-factory integration tests and 15 workflow integration tests. Step 28.2 passed [Java CI #36](https://github.com/LeoBrcina/library-lending-system/actions/runs/50385846715) at `7fd3a84`. No live provider calls, new dependencies or database migrations were introduced. The earlier review concurrency test verifies that exactly one of two competing final decisions succeeds. Step 28.3a adds 12 Spring/PostgreSQL history integration tests and 29 MVC tests (24 controller and five navigation tests). The developer confirmed all 603 tests passing locally; Step 28.3a passed [Java CI #37](https://github.com/LeoBrcina/library-lending-system/actions/runs/50431643346) at `2a91141`. The developer reported 678 passing tests after Steps 28.3b–28.3c: 603 baseline plus 26 staff MVC tests, 27 PostgreSQL analysis-history integration tests and 22 AI MVC tests. That increment passed [Java CI #38](https://github.com/LeoBrcina/library-lending-system/actions/runs/50475001722) at `d1e0450`. Step 28.3d adds 121 tests: 20 persistence, 26 confirmation-resolver integration, 19 transactional review, 23 form/category and 33 review MVC tests. The developer confirmed all 799 tests passing locally and successful manual browser checks. Step 28.3d passed [Java CI #39](https://github.com/LeoBrcina/library-lending-system/actions/runs/50478711522) at `d8ad26b`. The C.1-C.2 checkpoint establishes measured service coverage (see below).

The existing integration tests require a running PostgreSQL database and a valid `DB_PASSWORD` environment variable. Docker must also be running for Testcontainers. New container-based tests use separate PostgreSQL 17 instances managed by Spring Boot through `@ServiceConnection`, with Flyway migrations and Hibernate schema validation. Automated AI testing uses the stub.

### Testing infrastructure and coverage (2026-12-25)

JaCoCo 0.8.16 generates HTML, XML and CSV reports in `target/site/jacoco/` during `verify`. The build enforces at least 80% aggregate line coverage for the service package and its subpackages. The complete application is included in the report. The developer verified that the 80% check succeeds and a temporary 100% threshold fails.

The developer reported 1,597 passing tests after adding eight PostgreSQL `@DataJpaTest` cases and four full-context `@SpringBootTest` cases with MockMvc. The tests verify fresh database initialization, relationships, uniqueness constraints, registration, login, authorized catalog writes, public reads and forbidden member writes. The full-context tests use committed transactions in a disposable database. Existing integration tests remain unchanged.

| Coverage scope | Covered lines | Total lines | Line coverage |
|---|---:|---:|---:|
| Service package and subpackages | 1,819 | 1,864 | 97.59% |
| Entire application | 3,419 | 3,580 | 95.50% |

The counters were checked against the generated XML. The checkpoint report is preserved in [docs/coverage/index.html](docs/coverage/index.html) (open locally) and [jacoco.xml](docs/coverage/jacoco.xml). Refresh the report after the final regression run. To run only the new tests, use `./mvnw -Dtest=PostgresRepositorySliceTests,PostgresApplicationIntegrationTests test`; use `clean verify` for the full suite and coverage gate. The subsequent combined regression build passed [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156) at `201bd3e`.

The full suite has passed locally through Maven.

### Run the Application

Start the application using:

```bash
./mvnw spring-boot:run
```

Alternatively, run `LibraryLendingSystemApplication` from IntelliJ IDEA.

The application uses port `8080`.

The catalog is available at:

```text
http://localhost:8080/catalog
```

The application supports public catalog browsing, role-restricted Book Title and Physical Copy management and member registration. The login and registration pages are available at `/login` and `/register`. Catalog management requires LIBRARIAN or ADMIN; members and anonymous visitors can browse the catalog.

### Containerized application (C.6)

The existing `compose.yaml` starts PostgreSQL only. With the IntelliJ application stopped and the local `.env` configured, build and run the complete application using:

```bash
docker compose -f compose.yaml -f compose.app.yaml up -d --build
docker compose -f compose.yaml -f compose.app.yaml ps
```

Open `http://localhost:8080/catalog`. The application connects to `postgres:5432` on the Compose network. Stop only the application with `docker compose -f compose.yaml -f compose.app.yaml stop app` to return to IntelliJ development. Do not remove the persistent database volume.

The multi-stage Dockerfile uses Java 25 Temurin, Maven Wrapper and a non-root runtime user (UID/GID 10001). The `prod` profile requires `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`, supports `PORT` (default 8080) and uses a five-connection HikariCP maximum with zero minimum idle connections. Flyway and Hibernate validation remain enabled. The initial JVM heap is 64 MiB with a 256 MiB maximum. Runtime secrets are not built into the image. Secure session cookies default to enabled; local HTTP Compose explicitly disables the secure flag. Forwarded headers are disabled until the hosting proxy boundary is verified. Local Compose selects the deterministic AI stub.

For the local hosting resource experiment, recreate only the application with the additional overlay:

```bash
docker compose -f compose.yaml -f compose.app.yaml -f compose.render-test.yaml up -d --force-recreate --no-deps app
```

The overlay limits the application to 0.1 CPU and 512 MiB memory without additional swap. PostgreSQL remains a separate local container. The developer verified the limits, healthy containers, HTTP responses, authentication and application workflows. The initial image build took 52.2 seconds; the reported image disk usage was 559 MB and content size 164 MB.

| Local measurement | Unrestricted | Constrained |
|---|---:|---:|
| Spring Boot startup | 7.454 s | 134.187 s |
| Memory after manual checks | 415.2 MiB | 357.2 MiB |
| Mean catalog response (five requests) | 238.68 ms | 744.96 ms |
| Mean login page response (five requests) | Not measured | 311.19 ms |
| Mean Book Title API response (five requests) | Not measured | 535.79 ms |

All sampled HTTP requests returned 200. Actual constrained authentication took approximately five seconds according to the developer. No unexpected restarts or OOM termination were observed in the inspected containers. The constrained startup exceeded the provisional 120-second target. These are short local measurements using an initialized local database, not peak memory, sustained-load or public hosting results. The public Render/Neon deployment and fresh remote migrations were subsequently verified under C.6d. Public request measurements and remaining deployment checks are recorded in the following section. The deployed real AI provider requirement remains unresolved.

### Public deployment (C.6d)

The application is publicly available at [https://library-lending-system-dfjo.onrender.com](https://library-lending-system-dfjo.onrender.com). The public root redirects to `/catalog`. The Book Title API is available at `/api/v1/book-titles`, Swagger UI at `/swagger-ui/index.html` and OpenAPI JSON at `/v3/api-docs`. Documentation GET endpoints are public; protected API operations retain role authorization.

Render Free runs the Dockerfile from GitHub `main` in Frankfurt, with manual deployment and `/catalog` as the health check. Neon Free provides PostgreSQL 18.7 in Frankfurt. The cloud `library_lending_demo` database is independent of the local PostgreSQL 17 Docker database.

On December 26, the initial normal cloud database deployment applied six migrations (V1–V3 and V5–V7). On December 27, a separate fresh demonstration database applied all seven migrations, V1–V7, including demo-only V4. Both reached schema V7. The fresh demo database avoids applying V4 out of order to the normal database.

#### Runtime configuration and redeployment

Set the following environment variables in Render. Supply real database credentials through the dashboard, not source code or documentation.

| Variable | Value |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod,demo` |
| `DB_URL`, `DEMO_DB_URL` | Same direct Neon JDBC URL for `library_lending_demo` |
| `DB_USERNAME`, `DB_PASSWORD` | Database role and secret supplied at runtime |
| `DB_POOL_MAX_SIZE` | `5` (minimum idle 0, connection timeout 30 seconds in the production profile) |
| `SESSION_COOKIE_SECURE` | `true` |
| `FORWARD_HEADERS_STRATEGY` | `framework` |
| `AI_PROVIDER` | `stub` |
| `LIBRARY_DEMODATA_ENABLED` | `false` |
| `LIBRARY_ADMINBOOTSTRAP_ENABLED` | `false` |

JDBC URL pattern:

```text
jdbc:postgresql://<neon-direct-host>/library_lending_demo?sslmode=verify-full&channelBinding=require&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory
```

The initial TLS connection failed because the default pgJDBC SSL factory expected a local root certificate file. Using the JVM trust store through `DefaultJavaSSLFactory` resolved the failure while retaining certificate and hostname verification and required channel binding. Do not disable TLS verification. Render supplies `PORT` (10000 in the observed deployments); the production profile binds to it. The bounded JVM heap is 64–256 MiB.

For a fresh demonstration database, temporarily enable `LIBRARY_DEMODATA_ENABLED=true` and supply `DEMO_MEMBER_PASSWORD` and `DEMO_LIBRARIAN_PASSWORD`. For initial administrator creation, temporarily enable `LIBRARY_ADMINBOOTSTRAP_ENABLED=true` and supply `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`, `BOOTSTRAP_ADMIN_FIRST_NAME` and `BOOTSTRAP_ADMIN_LAST_NAME`. Use unique strong credentials; the administrator password must contain at least 12 characters and at most 72 UTF-8 bytes. Verify account creation and login, set both flags back to `false` and remove all six temporary variables. Keep the `demo` profile active so Flyway continues to recognize V4. Never enable the `dev` profile on Render.

For subsequent releases, verify CI for the intended commit, select Manual Deploy / Deploy latest commit in Render, confirm the commit, inspect startup and Flyway logs, and check the catalog, REST API and role-specific login. Keep both provisioning flags disabled and preserve the database configuration. Application replacement must not recreate or erase existing data.

#### Verified deployment and persistence (December 29, 2026)

The administrator was created on Render using the opt-in bootstrap. After disabling both provisioning mechanisms and removing their temporary variables, the developer redeployed and verified unchanged account IDs, emails, roles and enabled status. SQL counts before and after the redeployment were identical: four users, four user-role rows, ten titles, twenty copies, three unreturned loans, zero reservations and zero purchase suggestions. The accounts are two MEMBER accounts, one LIBRARIAN and one ADMIN. The earlier demo loan verification found two active non-overdue loans and one overdue loan; member-facing loan history and circulation workflows are not implemented yet.

| Demonstration account | Role |
|---|---|
| `demo.member.one@library.test` | MEMBER |
| `demo.member.two@library.test` | MEMBER |
| `demo.librarian@library.test` | LIBRARIAN |
| `demo.admin@library.test` | ADMIN |

Passwords are not published in the repository at this checkpoint. Provide approved demonstration access for final assessment through the agreed secure submission procedure.

A first visit to `/` previously produced a saved-request redirect to `/?continue` after login and HTTP 404. `HomeController` now redirects the public GET root to `/catalog`; `WebSecurityConfig` permits that route without changing legitimate saved-request behavior or protected-route authorization. Seven new integration test cases cover root navigation, all three roles and administrator saved-request login. The developer confirmed 1,728 passing local tests, local browser checks and successful deployed regression checks for all roles and the public API. The deployed fix is `0323f4e`. Flyway validated all seven migrations at V7 without reapplying them; neither bootstrap execution was observed.

#### Observed hosting performance

Initial populated public catalog and API samples (five sequential requests each, all HTTP 200):

| Endpoint | Mean response time | Observed range |
|---|---:|---:|
| `/catalog` | 437.51 ms | 240.25–612.58 ms |
| `/api/v1/book-titles` | 215.17 ms | 93.31–640.13 ms |

| Deployment | Spring Boot startup |
|---|---:|
| Normal database | 147.300 s |
| Fresh demo database | 147.903 s |
| Administrator provisioning | 160.702 s |
| Provisioning disabled | 149.296 s |
| Root navigation fix | 149.098 s |

On December 29, a natural idle-wake experiment used five warm catalog requests, approximately 25 minutes without intentional application traffic, one cold request and five further warm requests. The cold request began at 18:41:13 CET and completed at 18:44:27 CET without a retry. All eleven requests returned HTTP 200.

| Metric | Observed result |
|---|---:|
| Warm mean before inactivity | 527.51 ms |
| Warm range before inactivity | 320.64–855.66 ms |
| Cold TCP connection | 74.86 ms |
| Cold time to first byte | 193.424084 s |
| Cold total response | 193.432226 s |
| Spring Boot wake-up startup | 142.999 s |
| JVM process runtime at startup completion | 153.731 s |
| Warm mean after recovery | 911.66 ms |
| Warm range after recovery | 587.20–1189.09 ms |

Runtime logs confirm fresh application startup, successful Neon connectivity, seven validated migrations and schema V7. They do not independently establish whether Neon compute had also suspended. These are small sequential samples, not sustained-load benchmarks or evidence of a measured optimization. Cold access can take more than three minutes. The free host cannot be treated as an always-running scheduler: future jobs must recover missed work, coordinate through persistent database state, remain idempotent and enforce deadlines within business operations independently of job execution.

C.6 establishes hosting feasibility, not final deployment acceptance. Public verification used the deterministic AI stub. A compliant real AI provider on the deployed application remains an unresolved mandatory requirement under the zero-expenditure constraint. Preserve the verified local Gemini integration and resolve public eligibility or obtain professor clarification before final acceptance. Final performance improvement evidence, scheduling, security exposure review and deployment acceptance remain outstanding.

### Demo Database

A separate demonstration database is available for testing and presenting the application with sample data.

The `demo` profile uses `library_lending_demo` and applies the standard Flyway migrations followed by `V4__seed_demo_catalog.sql`.

The demo catalog contains ten book titles and twenty physical copies, including available inventory and copies under maintenance.

Create the demo database:

```bash
docker exec library-postgres psql -U library_app -d postgres -c "CREATE DATABASE library_lending_demo OWNER library_app;"
```

Start the application with the `demo` profile to initialize the catalog.

Demo accounts and loans can be enabled by setting `DEMO_MEMBER_PASSWORD` and `DEMO_LIBRARIAN_PASSWORD` in the local environment and supplying:

```text
--library.demo-data.enabled=true
```

When enabled, the application provisions two member accounts, one librarian account and three active loans. One loan has an overdue due date for demonstration purposes.

The provisioning process checks existing accounts and loan history to avoid recreating records on subsequent startups. Demo passwords are supplied through environment variables and encoded with BCrypt.

The demo database is separate from the normal development database. Demonstration data is not included in production migrations.

The public Render deployment uses a separate Neon database with this name. Its initial migration run and demonstration accounts and loans were verified independently of the local Docker database.

**Profile warning:** Removing `--library.demo-data.enabled=true` stops optional demo account and loan provisioning, but does **not** disable the Spring `demo` profile or change its datasource. To sign in with `member@library.test`, `librarian@library.test` or `admin@library.test`, run against the normal `library_lending` database with the `demo` profile disabled. Development account passwords come from `DEV_MEMBER_PASSWORD`, `DEV_LIBRARIAN_PASSWORD` and `DEV_ADMIN_PASSWORD` when provisioning is explicitly enabled; existing accounts are not overwritten on later startups. Passwords are stored as BCrypt hashes and cannot be recovered as plaintext.

## 9. Continuous Integration

GitHub Actions automatically builds and tests the project on every push and pull request.

Workflow file:

[`.github/workflows/ci.yml`](.github/workflows/ci.yml)

The workflow:

1. Checks out the repository.
2. Configures Eclipse Temurin Java 25.
3. Starts a PostgreSQL 17 service container.
4. Supplies temporary CI-only database connection settings.
5. Runs Maven verification using the project Maven Wrapper.
6. Reports the build and test results in GitHub Actions.

The PostgreSQL service uses port 5432 in the GitHub Actions environment. The application datasource URL is overridden through `DB_URL`, so the workflow does not require changes to the local port 5433 configuration.

**Latest verified implementation CI checkpoint:** [Java CI #69](https://github.com/LeoBrcina/library-lending-system/actions/runs/52835150388) at `817fec7` passed. All C.4 implementation and correction runs #59-69 passed. The developer reported successful local regression and manual smoke verification. Earlier checkpoints are retained in the project status and AI usage log.

The current workflow performs continuous integration only. Render deployment is manual after successful CI; automatic production deployment is not required for this checkpoint.

[View GitHub Actions runs](https://github.com/LeoBrcina/library-lending-system/actions)

## 10. Project Structure

```text
library-lending-system/
├── .github/
│   └── workflows/
│       └── ci.yml
├── .mvn/
├── docs/
│   ├── adr/
│   │   └── 001-persistence-model.md
│   ├── diagrams/
│   │   └── LibraryLendingSystem_ERD.drawio
│   ├── wireframes-m1/
│   │   ├── A - Public and Member.pdf
│   │   ├── B - Librarian.pdf
│   │   ├── C - Administrator.pdf
│   │   └── D - State Variations.pdf
│   ├── ai-usage.md
│   ├── decisions.md
│   ├── design-rationale.md
│   └── prototype.pdf
├── src/
│   ├── main/
│   │   ├── java/hr/algebra/librarylendingsystem/
│   │   │   ├── domain/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   └── web/
│   │   └── resources/
│   │       ├── db/migration/
│   │       ├── static/css/
│   │       ├── templates/
│   │       │   ├── catalog/
│   │       │   │   └── copies/
│   │       │   └── fragments/
│   │       └── application.properties
│   └── test/
│       └── java/hr/algebra/librarylendingsystem/
├── .env.example
├── compose.yaml
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

The structure contains the implemented persistence, security, service and web application packages. REST, AI integration, containerization and deployment components have been added incrementally. Circulation, scheduling and remaining localization work are upcoming.

## 11. Development Roadmap

### M1 — Foundation and Design

- Define the public library domain and business rules.
- Prepare the ER diagram and first ADR.
- Initialize the Spring Boot application.
- Configure local PostgreSQL through Docker.
- Prepare low-fidelity Figma wireframes.
- Select AI and hosting providers.

**Status:** Completed as the initial design and technical foundation.

### M2 — Persistence and Catalog CRUD

Implemented:

- Flyway V1-V3 database migrations and reference data.
- Catalog JPA entities and repositories.
- User and role persistence.
- Loan, reservation and fine persistence mappings.
- Purchase suggestion and AI analysis result persistence.
- Catalog browsing, searching, filtering, sorting and pagination.
- Book Title creation, details and editing.
- Book Title deactivation and safe deletion.
- Physical Copy creation, editing, maintenance release, withdrawal and deletion.
- Domain validation and service-layer business rules for Book Title and Physical Copy administration.
- Parent-row locking for Book Title lifecycle changes and Physical Copy creation.
- MVC, concurrency and PostgreSQL integration tests.
- GitHub Actions build-and-test workflow.
- High-fidelity Figma screens and reusable components.
- Responsive desktop and mobile design variants.
- Clickable librarian catalog-management prototype.
- Design contrast review and rationale.
- Eight-page prototype PDF export.

Remaining M2 checks:

- Verify anonymous or public access to the Figma prototype.
- Complete the final visual review of the exported prototype PDF.
- Confirm that the required milestone deliverables are ready for submission.
- Keep documentation synchronized with the final verified implementation.

**Status:** Core persistence and parent-child CRUD implementation completed and verified. Final deliverable checks remain.

### M3 — Security, REST API and AI

Implemented:

- Spring Security 7 with database-backed form authentication, BCrypt and CSRF.
- MEMBER, LIBRARIAN and ADMIN roles with HTTP authorization for catalog management.
- Public member registration and role-aware catalog screens.
- `@EnableMethodSecurity` and service-level `@PreAuthorize` restrictions for Book Title and Physical Copy management.
- Direct authorization tests covering all catalog service write operations and public reads.
- Thymeleaf Spring Security dialect for catalog action visibility, shared staff navigation, authentication-aware account header and Book Title Details copy-management controls.
- MVC tests of rendered role visibility for anonymous visitors, MEMBER, LIBRARIAN and ADMIN, including title/copy state-dependent controls.
- ADMIN-only user listing and enable/disable service operations, backed by DTOs and protected with `@PreAuthorize`, row locking and administrator-account safeguards.
- `/admin/users` page, role-restricted HTTP endpoints and CSRF-protected POST actions, with desktop account table and responsive mobile account cards.
- Service and MVC tests for anonymous, MEMBER, LIBRARIAN and ADMIN access, account-state rules and response behavior.
- Shared mobile header navigation using native `<details>`/`<summary>`, role-restricted links, anonymous sign-in/registration and authenticated sign-out; the desktop sidebar remains unchanged.
- Six MVC tests for mobile-menu markup and role-dependent destinations, plus manual browser verification of the responsive behavior.
- Per-request `ActiveAccountSessionFilter`, dedicated `LibraryUserPrincipal` and an enabled-account repository check to invalidate the current session when its database account has been disabled or removed.
- Six filter tests and three PostgreSQL-backed MockMvc session tests covering authenticated login, administrator deactivation, old-session rejection, fresh login denial and re-enablement. Manual two-browser-session verification passed.
- Four public, versioned GET REST endpoints for Book Title search/details and nested Physical Copy listing/details, with dedicated response DTOs, pagination metadata and scoped `ProblemDetail` error handling.
- Twenty-five `@WebMvcTest` cases across the three read-only REST increments, plus manual JSON/error-response and existing-catalog checks.
- Nine role-restricted, CSRF-protected REST write endpoints for Book Title and Physical Copy creation, updates, deactivation, maintenance release, withdrawal and deletion.
- 103 new Step 26 write-endpoint MVC tests, plus developer manual checks of successful writes, state-conflict responses and persisted results.
- Springdoc OpenAPI 3.3.0 integration with public Swagger UI and generated OpenAPI 3.1 JSON/YAML restricted to `/api/v1/**`.
- Detailed documentation of all 13 API operations, response statuses, validation, roles, session cookies and CSRF; nine OpenAPI integration tests and a successful authenticated Swagger UI copy-creation check.
- Step 28.1a MEMBER-only purchase-suggestion submission service, 18 tests and successful CI #34.
- Step 28.1b LIBRARIAN/ADMIN review service, V5 constraints and pessimistic locking; 517 local tests and CI #35 passed.
- Step 28.2 offline provider abstraction, catalog context, validation and persisted analysis workflow; 45 added tests, 562 locally passing and CI #36 successful.
- Step 28.3a secure member history and submission interface; 41 added tests, 603 locally passing and CI #37 successful.
- Steps 28.3b–28.3c staff acquisition interface, persisted AI history and explicit offline analysis UI; 75 added tests, 678 locally passing and developer-reported manual checks successful; CI #38 passed.
- Step 28.3d human confirmation persistence, validation, transactional review and final review UI; 121 added tests, 799 locally passing and developer-reported manual/database checks successful; CI #39 passed.
- Step 28.3e acquisition REST, strict JSON IDs, semantic 422, security ProblemDetail and OpenAPI; 289 additional tests, 1,088 locally passing; authenticated Swagger checked, CI #40 passed.
- Step 28.3f review-basis correction and prototype alignment; eight additional tests, 1,096 locally passing, CI #41 passed.
- Step 28.3g targeted login redirect correction; ten additional tests, 1,106 locally passing, browser check passed, CI #42 passed.
- Step 28.4a.1 validated Gemini configuration; 28 additional tests, 1,134 locally passing; provider remains stub, CI #43 passed.
- Step 28.4b.1 versioned Gemini prompt, structured schema and request factory; 25 additional tests, 1,159 locally passing; no live calls, CI #44 passed.
- Step 28.4b.2a strict response parser and sanitized exceptions; 118 additional test cases, 1,277 locally passing; CI #45 passed.
- Step 28.4b.2b isolated Gemini HTTP transport; 51 additional cases, 1,328 locally passing; CI #46 passed.
- Step 28.4c.1 concurrency and rolling quotas; 33 additional tests, 1,361 locally passing; CI #47 passed.
- Steps 28.4c.2–28.4d.2b network safeguards and backend provenance (V7, provider contract and lifecycle); 143 additional cases, 1,504 locally passing; CI #48 passed.
- Steps 28.4d.2c–28.4e.2 staff provenance and configurable provider activation; 72 additional cases, expected 1,576 locally passing; CI #49 passed.
- Steps 28.4f–28.4g: local live Gemini workflow and loading feedback verified; nine additional MVC cases and a shutdown-test timing correction; 1,585 locally passing; CI #50 passed.
- Step 28.5: ten live evaluation cases completed and documented; ADR-002 prepared.

Planned:

- Additional member, librarian and administrator workflows, including administrator role assignment.
- Further permitted live Gemini evaluation and compatibility checks.
- Initial AI evaluation cases.

Circulation services and member workflows will also be scheduled according to their dependencies.

### M4 — Testing, Scheduling and Deployment

Planned:

- Complete remaining circulation, reservation and fine-processing workflows.
- Extend service, MVC and repository tests with new workflows.
- Testcontainers integration tests (locally verified).
- JaCoCo verification of at least 80% service-package line coverage (locally verified; maintain and refresh final evidence).
- Complete Croatian and English internationalization beyond shared navigation.
- Two scheduled jobs with safe execution and recovery behavior.
- Persistence performance analysis and measured optimization.
- Docker application packaging and full application/database Compose configuration (locally verified).
- Public HTTPS deployment with a managed PostgreSQL database.

### Final Submission

Planned:

- Complete documentation and three ADRs.
- AI evaluation documentation with ten real test cases (completed).
- Final review of the Figma prototype PDF and design rationale.
- Refresh the committed coverage report for final submission.
- Measured performance improvement evidence.
- Working deployment and demo accounts.
- Ten-minute application recording.
- Defense preparation.

### Steps 28.4f–28.4g — Live Gemini verification and loading feedback (2026-12-23)

Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved.

On 2026-12-23, the developer enabled `AI_PROVIDER=gemini` in IntelliJ with a runtime-only key and model `gemini-3.5-flash-lite`. Existing synthetic suggestion #5201, Clean Code, used the description: “A practical book by Robert C. Martin about software development, clean coding principles, refactoring and writing maintainable Java applications. It would be a valuable addition to the library's technology and computing collection.” Analysis #4710 was created at 2026-12-23T18:15:49.762711Z and completed. PostgreSQL, the staff page and the staff REST detail response showed GEMINI, requested and reported model `gemini-3.5-flash-lite`, prompt `acquisition-v1`, category `TECHNOLOGY_COMPUTING` (Technology & Computing) at 0.95 confidence and an empty duplicate list. The developer reported approximately 10–15 seconds elapsed and 758 input / 51 output tokens. These are one observed request's reported values, not a latency benchmark, total billed-token measurement or accuracy estimate. Duplicate absence was not independently checked against the candidate set.

The librarian approved #5201 at 2026-12-23T18:24:31.930089Z (reviewer #1094), recording analysis #4710 as the review basis, the technology category, no confirmed duplicates and no review notes. The developer confirmed the member-facing approval. After restoring `AI_PROVIDER=stub` and removing the runtime key, the reviewed suggestion remained read-only with all three attempts (#4710 Gemini, #4339 stub, #2513 unknown historical provenance) and the human decision intact. The REST detail payload did not expose raw provider data or credentials. Queue removal, member-payload privacy and absence of catalog mutations were not independently rechecked for this particular live case. No expenditure was reported; billing must remain disabled. Local compatibility for one request does not establish general model quality, quota guarantees or permission for public EEA live-AI deployment. Use only permitted synthetic inputs and check current provider terms before further live requests.

The existing synchronous Thymeleaf POST/Redirect/GET form now uses a small external JavaScript file and dedicated stylesheet for progressive loading feedback. On submission it shows “Analyzing...”, a spinner and an accessible status message, disables the submit button and prevents repeated submit events. The pageshow handler resets the state on browser navigation. The normal form action and CSRF token remain intact; reviewed suggestions have no loading controls. No asynchronous backend, dependency, migration or provider change was introduced.

The developer manually verified loading feedback, prevention of repeated clicks, normal state after completion, back navigation and the 390 × 844 mobile layout (overflow check true), using the stub. A short freeze/slow refresh under 3G throttling was observed and accepted. Exact network request counts were not supplied. Reduced-motion styling was retained, but reduced-motion and JavaScript-disabled behavior were not manually checked. Nine MVC cases cover resource references, form hooks/CSRF, initial markup, status attributes, existing button labels and reviewed states; these do not execute JavaScript. Live Gemini loading feedback has not yet been rechecked.

The first full run executed 1,585 tests with one failure in `AiProviderActivationTests.geminiHttpClientIsShutDownWhenContextCloses`: immediate termination was false. The test now uses `awaitTermination(Duration.ofSeconds(5))` before checking `isTerminated()`, retaining the existing Spring-managed shutdown behavior. The developer subsequently reported all 1,585 tests passing. No production shutdown change or independent local suite execution by the assistant is claimed.

### Phase C final coverage checkpoint (2026-12-30)

The developer refreshed the JaCoCo report after the C.4 maintenance
release lookup correction at `817fec7`. Local regression and smoke
checks passed, and Java CI #69 completed successfully.

| Coverage metric | Entire application | Service layer |
|---|---:|---:|
| Line | 3,684/3,850 (95.69%) | 1,870/1,914 (97.70%) |
| Branch | 935/1,118 (83.63%) | 634/718 (88.30%) |
| Instruction | 13,247/13,911 (95.23%) | 6,890/7,086 (97.23%) |
| Method | 767/793 (96.72%) | 303/305 (99.34%) |

| Service package | Line coverage |
|---|---:|
| service | 96.62% |
| service/ai | 97.79% |
| service/ai/gemini | 99.75% |
| service/dto | 98.31% |
| service/exception | 100.00% |

The aggregate service line coverage is 17.70 percentage points
above the enforced 80% minimum. The previous C.1-C.2 measurement
was 97.59% service and 95.50% application line coverage.

The refreshed report is available at
[docs/coverage/index.html](docs/coverage/index.html).
These measurements describe the verified Phase C implementation,
not future circulation or scheduled-job functionality.

Coverage is refreshed after major regression checkpoints.
Routine development uses automated regression tests and representative
manual smoke checks rather than manually repeating every automated
edge case. New business workflows and final milestone acceptance
require broader end-to-end verification.

## 12. Architecture and AI Documentation

Key development documents:

- [Project Decision Register](docs/decisions.md)
- [ADR-001: Persistence Model and Transactional Consistency](docs/adr/001-persistence-model.md)
- [ADR-002: AI Integration and Human Review](docs/adr/002-ai-integration-and-human-review.md)
- [AI Evaluation](docs/ai-evaluation.md)
- [AI Usage Log](docs/ai-usage.md)
- [UI/UX Design Rationale](docs/design-rationale.md)

The project uses AI assistance for requirements analysis, architectural planning, documentation, persistence implementation guidance, testing and UI design.

AI-generated material is reviewed by the developer. Implementation details, test results and milestone evidence are documented only when actually verified.

ADR-002 records the implemented AI architecture and the AI evaluation document records the local live test cases. ADR-003 remains planned.

ADR-003 will address reliable scheduled processing, locking and recovery behavior.

## 13. Current Project Status

C.1-C.2: 1,597 locally passing tests, 97.59% service line coverage and the 80% Maven coverage gate verified. PostgreSQL repository slices and full application Testcontainers tests implemented. C.3 establishes persistent language selection and bilingual shared navigation, with 1,676 locally passing tests and successful [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156) at `201bd3e`, including the preceding testing infrastructure. C.5 establishes the shared clock and library calendar policy, with 1,707 locally passing tests and successful manual regression checks. C.5 passed [Java CI #54](https://github.com/LeoBrcina/library-lending-system/actions/runs/51956367697) at `c952ebf`. C.6a-C.6c establish Docker packaging, a production profile and locally verified resource-constrained operation. C.6d establishes a public Render deployment with a Neon demonstration database, seven successful migrations and verified demonstration records. C.6d.4c adds opt-in administrator provisioning, with 1,721 locally passing tests after 14 new cases. Cloud administrator provisioning, bootstrap deactivation, redeployment persistence, root navigation regression and cold-start measurements are verified. The hosting implementation and correction passed [Java CI #55](https://github.com/LeoBrcina/library-lending-system/actions/runs/51970281712) at `9b64956`, [Java CI #56](https://github.com/LeoBrcina/library-lending-system/actions/runs/52110041650) at `adfc52b` and [Java CI #57](https://github.com/LeoBrcina/library-lending-system/actions/runs/52569518392) at `0323f4e`. The pre-pagination local baseline was 1,728 passing tests. C.4 reusable REST pagination and sorting is verified, with successful local regression and smoke tests and an expected cumulative baseline of 1,957 tests. Java CI #59-69 passed. Phase D circulation design is next. Public live-AI deployment eligibility remains unresolved.

**Milestone:** M2 core implementation verified; final Figma/PDF review remains. M3 security, catalog REST/OpenAPI and acquisition and human review are CI-verified through #50 (including Gemini configuration, request construction, response parsing, HTTP transport, request admission and backend provenance). Step 28.3e passed [Java CI #40](https://github.com/LeoBrcina/library-lending-system/actions/runs/51160248356) at `0506c6c` with 1,088 locally passing tests (289 added since Step 28.3d). Step 28.3f passed [Java CI #41](https://github.com/LeoBrcina/library-lending-system/actions/runs/51167955611) at `9fcade5` with 1,096 locally passing tests. Step 28.3g passed [Java CI #42](https://github.com/LeoBrcina/library-lending-system/actions/runs/51172489175) at `bc2fa02` with 1,106 locally passing tests. Step 28.4a.1 passed [Java CI #43](https://github.com/LeoBrcina/library-lending-system/actions/runs/51374244134) at `6c088bd` with 1,134 locally passing tests. Step 28.4b.1 passed [Java CI #44](https://github.com/LeoBrcina/library-lending-system/actions/runs/51377581462) at `4ea4fea` with 1,159 locally passing tests. Step 28.4b.2a passed [Java CI #45](https://github.com/LeoBrcina/library-lending-system/actions/runs/51381089458) at `4675cbf` with 1,277 locally passing tests. Step 28.4b.2b passed [Java CI #46](https://github.com/LeoBrcina/library-lending-system/actions/runs/51384102156) at `2f57792` with 1,328 locally passing tests. Step 28.4c.1 passed [Java CI #47](https://github.com/LeoBrcina/library-lending-system/actions/runs/51385969725) at `974b8b6` with 1,361 locally passing tests. Steps 28.4c.2–28.4d.2b passed [Java CI #48](https://github.com/LeoBrcina/library-lending-system/actions/runs/51393647036) at `1169fac` with 1,504 locally passing tests (143 additional cases). Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved.

**Implemented and verified:**

- Java 25, Spring Boot 4.1.2 and Maven Wrapper.
- PostgreSQL 17 through Docker Compose.
- Spring Boot datasource configuration and startup.
- Twelve application tables through Flyway.
- Flyway shared migrations V1–V3, V5–V7, including reference data, review integrity, confirmation and AI provenance constraints; demo-only V4 remains separate.
- Catalog JPA entities and repositories.
- User and role persistence mappings and repositories.
- Loan, reservation and fine persistence mappings and repositories.
- Purchase suggestion and AI analysis result persistence.
- PostgreSQL JSONB mapping for AI recommendations.
- Catalog query functionality with search, filtering, sorting and pagination.
- Book Title creation, details, editing, deactivation and safe deletion.
- Book Title lifecycle restrictions and category preservation.
- Physical Copy creation, editing, withdrawal, safe deletion and maintenance release.
- Service-level validation and locking for Book Title and Physical Copy administration.
- Concurrency protection between Book Title deactivation and Physical Copy creation.
- Spring MVC and Thymeleaf catalog management interfaces.
- Responsive catalog and physical-copy management layouts.
- Database-backed authentication, login, logout and CSRF protection.
- Role-restricted management endpoints and role-aware catalog navigation.
- Thymeleaf Security dialect on catalog list, shared sidebar, shared account header and Book Title Details management controls.
- Service-level method authorization for all four Book Title management operations and all five Physical Copy management operations, with public service reads preserved.
- Direct MEMBER/anonymous denial and LIBRARIAN/ADMIN authorization tests, plus a security-context-aware concurrency test.
- Public member registration, BCrypt storage and MEMBER-only role assignment.
- Case-insensitive email uniqueness and duplicate-registration error handling.
- ADMIN-only account summaries, locked status updates, protection of administrator accounts and CSRF-protected management screens, with desktop/mobile presentations.
- Shared role-aware mobile navigation across workspace pages; desktop sidebar unchanged and temporary catalog ADMIN shortcut removed.
- Database-backed account-status checks for established sessions; disabled or removed users are redirected and their current session invalidated on the next request.
- Four public read-only REST routes for Book Title search/details and nested Physical Copy list/details, using API DTOs and `ProblemDetail` errors.
- Nine authenticated, CSRF-protected REST write routes for Book Title and Physical Copy metadata and lifecycle operations, reusing existing business services.
- Springdoc OpenAPI 3.3.0 and Swagger UI document 23 operations on 15 `/api/v1` paths, using precise statuses, input schema constraints and session/CSRF requirements.
- MEMBER purchase-suggestion submission service, validated DTOs, enabled-account enforcement and PENDING persistence; Step 28.1a passed CI #34.
- LIBRARIAN/ADMIN purchase-suggestion review service with pending queue/details, final decisions, reviewer identity, timestamp, optional notes, row locking, conflict handling and AI-independent manual review. V5 schema and new tests passed locally.
- The developer reported 799 passing tests after Step 28.3d (121 additional tests since CI #38). Member/staff suggestion interfaces, offline analysis and human review were manually checked by the developer. Step 27 OpenAPI remains CI-verified with nine dedicated integration tests and the documented authenticated Swagger UI check.
- Step 28.3d passed [Java CI #39](https://github.com/LeoBrcina/library-lending-system/actions/runs/50478711522) at `d8ad26b`.
- Step 28.3e passed [Java CI #40](https://github.com/LeoBrcina/library-lending-system/actions/runs/51160248356) at `0506c6c` with 1,088 locally passing tests (289 added since Step 28.3d). Step 28.3f passed [Java CI #41](https://github.com/LeoBrcina/library-lending-system/actions/runs/51167955611) at `9fcade5` with 1,096 locally passing tests. Step 28.3g passed [Java CI #42](https://github.com/LeoBrcina/library-lending-system/actions/runs/51172489175) at `bc2fa02` with 1,106 locally passing tests. Step 28.4a.1 passed [Java CI #43](https://github.com/LeoBrcina/library-lending-system/actions/runs/51374244134) at `6c088bd` with 1,134 locally passing tests. Step 28.4b.1 passed [Java CI #44](https://github.com/LeoBrcina/library-lending-system/actions/runs/51377581462) at `4ea4fea` with 1,159 locally passing tests. Step 28.4b.2a passed [Java CI #45](https://github.com/LeoBrcina/library-lending-system/actions/runs/51381089458) at `4675cbf` with 1,277 locally passing tests. Step 28.4b.2b passed [Java CI #46](https://github.com/LeoBrcina/library-lending-system/actions/runs/51384102156) at `2f57792` with 1,328 locally passing tests. Step 28.4c.1 passed [Java CI #47](https://github.com/LeoBrcina/library-lending-system/actions/runs/51385969725) at `974b8b6` with 1,361 locally passing tests. Steps 28.4c.2–28.4d.2b passed [Java CI #48](https://github.com/LeoBrcina/library-lending-system/actions/runs/51393647036) at `1169fac` with 1,504 locally passing tests (143 additional cases). Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved.

**Prepared and reviewed:**

- Domain ER diagram.
- Persistence ADR.
- Project decision register.
- Low-fidelity Figma wireframes.
- Eight high-fidelity Figma screens, including two mobile variants.
- Reusable component library and clickable prototype.
- Numerical contrast audit and design rationale.
- Eight-page prototype PDF export.
- AI provider and deployment decisions.

**Remaining M2 checks:**

- Figma share link and clickable prototype flow were previously verified by the developer; final access confirmation can be repeated before submission.
- Complete final prototype PDF visual verification.
- Confirm milestone submission readiness.
- Synchronize documentation with the verified implementation.

**Not yet implemented:**

- Administrator role assignment, further role-specific workflows and optional proactive revocation of all open sessions at disable time.
- API-native unauthenticated-response handling (currently login redirects), if required in a future security refinement.
- Member dashboard and account management workflows.
- Librarian checkout and return.
- Loan renewal services.
- Reservation allocation and expiration.
- Overdue fine calculation and reconciliation.
- Resolution of public live-AI deployment eligibility.
- Scheduled processing.
- Full application internationalization, including validation and locale-aware formatting.
- Final deployment acceptance, including compliant public live AI, scheduling and security exposure review.
- Maintain Testcontainers tests and coverage reports; complete performance evidence.

The project is developed incrementally. Implemented persistence mappings are not treated as completed business workflows, and prepared designs are not presented as verified application functionality.
