# Project Decision Register

**Project:** P03 Library Lending System  
**Course:** Rapid Development of Java Applications Using Programming Frameworks (2026/27)  
**Last updated:** 2026-12-25

The professor's official assignment takes precedence over project decisions. An accepted decision does not necessarily mean that the corresponding feature has been implemented.

## 1. Domain and user experience

| ID | Accepted decision | Implementation status / notes |
|---|---|---|
| D-001 | Model a public library rather than a commercial lending service. | Accepted domain. |
| D-002 | Use a hybrid physical-lending workflow: librarians perform checkout and return; members can browse, reserve and renew online. | Catalog browsing implemented. Checkout, return, renewal and reservation services pending. |
| D-003 | Provide a member dashboard showing active and previous loans, reservations, fine information and purchase suggestions. | M1 wireframe prepared; persistence mappings implemented; dashboard pending. |
| D-004 | Provide three roles: `MEMBER`, `LIBRARIAN` and `ADMIN`, with different permissions. Staff may also borrow when assigned the `MEMBER` role. | Roles seeded in V3. User-role persistence, authentication and catalog authorization implemented. ADMIN-only account listing and eligible account activation/deactivation implemented and locally verified. Other role-specific features pending. |
| D-005 | Track the issuing librarian and, when a loan is returned, the returning librarian. | Foreign keys created in V1. V2 requires return timestamp and returning staff to be recorded together. Loan entity and repository implemented; checkout and return services pending. |

## 2. Borrowing, renewals and fines

| ID | Accepted decision | Implementation status / notes |
|---|---|---|
| D-006 | Standard loan period: **21 days**. | Loan persistence implemented. Checkout service pending. |
| D-007 | Maximum **five simultaneously active loans** per member. | Active-loan count repository query implemented. Service-level enforcement pending. |
| D-008 | A renewal extends the current due date by **14 days**; maximum **two renewals** per loan. | V1 constrains renewal count to 0–2. Loan entity supports renewal count and due date. Renewal service pending. |
| D-009 | Do not renew overdue loans or loans whose title has an active reservation by another member. | Supporting repository queries implemented. Renewal eligibility service pending. |
| D-010 | Fine: **€0.20 per loan per overdue calendar date** in `Europe/Zagreb`; a book is due through the end of its due date. Returning on an overdue date incurs that date's charge. | Fine accrual persistence implemented. Fine calculation and reconciliation pending. |
| D-011 | Outstanding unpaid fines do **not independently** block new borrowing. | Service implementation pending. |
| D-012 | Store fines as daily `FineAccrual` records, unique on (`LoanId`, `AccrualDate`). Nightly calculation and return processing reconcile missing charges without duplicates. | Table and unique constraint implemented in V1. Entity, repository and duplicate-accrual integration tests implemented. Scheduling and reconciliation pending. |

## 3. Reservations and inventory

| ID | Accepted decision | Implementation status / notes |
|---|---|---|
| D-013 | Members can reserve a title **only when no borrowable copies are available**. Reservations are created at title level. | Reservation entity and repository implemented. Eligibility service pending. |
| D-014 | Waiting-list order uses `RequestedAt`, then `Id`, for deterministic FIFO ordering. | Supporting index created in V1. Repository ordering and integration test implemented. Allocation algorithm pending. |
| D-015 | Automatically allocate an available copy to the first eligible waiting reservation. | Reservation persistence and allocation constraints implemented. Transactional allocation service pending. |
| D-016 | Allocated reservations have a **three-day pickup deadline**. Expired holds release the copy and promote the next eligible member. | Deadline fields mapped. Expiration and promotion logic pending. |
| D-017 | If an allocated copy becomes damaged or unavailable before pickup, the reservation retains its original queue priority while allocation is reconsidered. | Service implementation pending. |
| D-018 | Keep `BookCopy.CopyCondition` separate from `BookCopy.Status`. Condition represents physical quality with the accepted values `NEW`, `GOOD`, `FAIR`, `POOR` and `DAMAGED`. Status represents circulation state with the accepted values `AVAILABLE`, `ON_LOAN`, `ON_HOLD`, `MAINTENANCE` and `WITHDRAWN`. | Separate columns implemented in V1. Java enums and entity-level validation implemented. Creating or updating a copy to `POOR` or `DAMAGED` places it in `MAINTENANCE`. String-based JPA mappings retained. Database allowed-value constraints and full circulation transitions pending. |
| D-019 | Store `BookTitle.Authors` as text and allow ISBN to be optional. | Implemented in V1 and Book Title management. |
| D-020 | Link fulfilled reservations to loans using nullable, unique `Loans.ReservationId`. | Foreign key and unique constraint implemented in V1. Loan relationship mapped and tested. Fulfillment logic pending. |
| D-054 | Separate physical-copy administration from circulation. Allow metadata changes only for available or maintenance copies. Preserve loan and reservation history during withdrawal or deletion. Maintenance release requires an active title, acceptable physical condition and no conflicting loan, hold or waiting reservation. | Service operations, integration tests and librarian-facing Add, Edit, Withdraw, Delete and Release workflows implemented and verified in M2 Steps 19.1 and 19.2. Withdrawal retains the copy record; deletion is refused when history exists. |
| D-055 | Acquisition dates are optional but cannot be in the future. Keep this validation at the form and service layers. | Implemented for physical-copy creation and editing. Future dates are rejected; missing dates remain valid. |
| D-056 | Require confirmation before withdrawal and permanent deletion. Use POST for state changes, show meaningful errors and keep service-layer rules authoritative. | Separate Thymeleaf confirmation pages and MVC endpoints implemented and tested. Release uses POST. |
| D-057 | Use the existing responsive inventory table for physical copies, with horizontal scrolling on narrow screens. | Implemented and manually checked on mobile. A separate physical-copy card view was considered but not adopted. |
| D-058 | Allow Book Title deactivation only when no active loans, active reservations or copies in `ON_LOAN` or `ON_HOLD` status exist. Allow permanent deletion only when no physical copies or reservation history exist. Preserve shared category records. Require confirmation and use POST for both actions. | Implemented through `BookTitleServiceImpl`, repository checks and Spring MVC/Thymeleaf workflows. Integration tests, MVC tests and manual checks passed. |
| D-059 | Coordinate Book Title lifecycle operations and Physical Copy creation by acquiring a pessimistic lock on the parent Book Title row before checking its state. | Implemented in Book Title deactivation and deletion and Physical Copy creation. A PostgreSQL concurrency test passed. Other circulation-related locking remains future work. |
| D-060 | Enforce LIBRARIAN or ADMIN authorization directly on catalog service write methods using Spring Security `@PreAuthorize`; keep catalog read operations publicly callable. HTTP restrictions remain in place as an additional security boundary. | `@EnableMethodSecurity` enabled. All four Book Title and five Physical Copy management methods protected. Direct service authorization tests passed for anonymous, MEMBER, LIBRARIAN and ADMIN contexts. |
| D-061 | Use the Thymeleaf Spring Security dialect to render catalog management controls based on roles and login state. Keep lifecycle/state checks in templates, and enforce real security through HTTP and service authorization rather than hidden buttons. | Implemented `sec:authorize` and `sec:authentication` in the catalog list, shared sidebar/header and Book Title Details page. Role-visibility MVC tests passed. `canManageCatalog` remains for workspace wording; it is no longer the security check for catalog action visibility. |
| D-062 | Restrict user-account administration to ADMIN at both HTTP and service layers. Allow listing and enabling/disabling eligible accounts; preserve roles and history; lock status updates; prohibit changes to ADMIN accounts and self-disable. | Service DTOs exclude password hashes. `/admin/users` provides CSRF-protected actions with desktop/table and mobile/card presentation. Listing/status tests passed. Step 24 adds per-request revocation of disabled users' existing database-authenticated sessions. |
| D-063 | Use a shared native HTML `<details>`/`<summary>` mobile menu in the workspace header. Keep the desktop sidebar unchanged, render only permitted role-based links and reuse the existing logout form with CSRF protection. | Implemented shared mobile menu with anonymous account links, MEMBER catalog access, LIBRARIAN/ADMIN staff placeholders and ADMIN-only User Management; the interim mobile catalog shortcut was removed. Mobile behavior manually checked; six MVC tests added. |
| D-064 | Enforce disabled-account status on each request authenticated through `LibraryUserPrincipal`. Resolve the current account-enabled flag from PostgreSQL; if absent or disabled, invalidate that HTTP session, clear authentication and redirect to login before authorization. Avoid adding session infrastructure for this requirement. | Implemented through a Spring Security chain filter placed before authorization and a lightweight repository existence check. Revocation occurs on the next request, not immediately across all sessions. Six filter tests, three real-login session integration tests, the full 332-test suite and a two-browser-session manual check passed. |
| D-065 | Introduce the Book Title/Physical Copy API under `/api/v1` as a thin adapter around existing services. Use dedicated immutable JSON response DTOs rather than JPA entities or raw Spring Data `Page` serialization. Keep catalog reads public, restrict writes separately and scope `ProblemDetail` error handling to API controllers. | Four public GET endpoints implemented for paginated title search, title details, nested copy listing and copy details. Validation, allowed sorting, title existence and copy ownership reuse service rules. Twenty-five MVC tests and manual JSON/error checks completed. REST writes are tracked in D-066; OpenAPI pending. |
| D-066 | Provide REST writes for the Book Title/Physical Copy aggregate through existing services, with dedicated validated JSON request DTOs, LIBRARIAN/ADMIN authorization at HTTP and service layers, session CSRF protection and state-sensitive responses. Return 201 plus `Location` for creations, 200 for updates and copy transitions, 204 for deletions/title deactivation, 400 for malformed/invalid data, 404 for missing resources and 409 for uniqueness or lifecycle conflicts. | Nine protected write endpoints implemented locally in Step 26, with 103 new MVC tests across six increments. Developer confirmed the full Maven verification passed (expected total 460). Manual create, update, maintenance, withdrawal, deletion and persistence checks passed. Step 26 committed as `a41ea89` and passed GitHub Actions CI #32. API-native 401 handling remains a separate future decision; see D-067 for OpenAPI. |

| D-067 | Use Springdoc OpenAPI 3.3.0 with Spring Boot 4.1.2 to generate OpenAPI 3.1 docs and Swagger UI for only `/api/v1/**`. Make documentation GET routes public but preserve session-based login, CSRF and all write permissions. Document the existing JSESSIONID cookie, required X-CSRF-TOKEN header and actual 302 login redirect rather than inventing JWT or 401 behavior. Add explicit operation descriptions, status codes, schema constraints and integration tests. | Step 27.1 added Springdoc, route filtering, public documentation access and four integration tests. Step 27.2 documented all 13 operations, valid response statuses, session/CSRF contract and request schemas, and added five more tests. Developer confirmed 469 tests locally and authenticated Swagger UI copy creation. Commit `3769b33` passed GitHub Actions CI #33. |

## 4. Persistence and integrity

| ID | Accepted decision | Implementation status / notes |
|---|---|---|
| D-021 | Use PostgreSQL with Spring Data JPA, Hibernate 7, Flyway and HikariCP. | PostgreSQL 17.11 and Flyway V1–V3 verified. JPA mappings and repositories implemented for all application tables. See ADR-001. |
| D-022 | Use 12 application tables: `BookTitles`, `BookCopies`, `Categories`, `BookCategories`, `AppUsers`, `Roles`, `UserRoles`, `Loans`, `FineAccruals`, `Reservations`, `PurchaseSuggestions` and `AiSuggestionResults`. | All 12 tables created by V1 and verified in PostgreSQL. JPA persistence mappings completed through M2 Step 19.3C. `UserRoles` uses a many-to-many association without a separate entity. |
| D-023 | Use singular PascalCase Java entities, plural PascalCase logical SQL table names and PascalCase logical column names. PostgreSQL lowercase folding is accepted; JPA mappings must match. | SQL naming and JPA mappings implemented and verified against PostgreSQL. |
| D-024 | Model `BookCategories` as an attributed association entity with `IsPrimary`. Allow at most one primary category per title. | Composite primary key and partial unique index implemented in V1. JPA mapping and repository tests implemented. |
| D-025 | Preserve loans, fine accruals and important reservation history. Allow physical deletion where safe; use withdrawal or deactivation when history must be retained. | Restrictive foreign keys implemented in V1–V2. Book Copy deletion and withdrawal restrictions implemented and tested. Book Title deletion and deactivation restrictions implemented and tested. Remaining circulation history handling will be addressed in the corresponding services. |
| D-026 | Use service-level transactions, database constraints and suitable locking for checkout, renewal, return and reservation allocation. | Selected constraints implemented in V1–V2. Book Copy administrative operations use pessimistic row locking. Book Title lifecycle operations and copy creation coordinate through parent-row locking. Loan optimistic locking and active-loan uniqueness tested. Circulation transactions and their concurrency tests remain pending. |
| D-027 | Prefer lazy JPA fetching and use fetch joins or entity graphs when needed. Document an N+1 problem and its before/after SQL. | Lazy mappings implemented throughout the persistence model. Entity graph implemented for loading users with roles. N+1 measurement and optimization evidence pending. |
| D-028 | Separate controllers, services and repositories. Use constructor injection, DTOs/forms, validation and appropriate exception handling. | Applied to Book Title and Physical Copy management, including lifecycle confirmation workflows, service DTOs and administrative actions. Additional persistence mappings completed. Remaining application services and interfaces pending. |
| D-052 | Keep applied Flyway versioned migrations unchanged. Use new migrations for later schema modifications. | Applied throughout M2. V1–V3 remain unchanged; Steps 19.3A–19.3C and Book Title lifecycle completion required no new migrations. |
| D-053 | Separate permanent reference data from development-only demonstration data. Do not include default user credentials or date-dependent demonstration records in production migrations. | V3 contains three roles and ten categories. Separate development-only catalog fixtures implemented. |

## 5. AI purchase suggestions and scheduling

| ID | Accepted decision | Implementation status / notes |
|---|---|---|
| D-029 | Members submit free-text purchase suggestions. AI proposes categories and possible duplicate titles; an acquisitions librarian makes the final decision. | Member/staff MVC and REST workflows implemented; live human review verified on December 23. Ten evaluation cases documented. |
| D-030 | Retain multiple AI analysis results for a purchase suggestion and keep AI output separate from the librarian's decision. | Multiple attempts and separate human decisions implemented in Step 28.2c; CI #36 passed. |
| D-031 | Nightly fine accrual must be idempotent and safe across multiple application instances. Use Quartz JDBC persistence or documented distributed locking. | Fine accrual entity, repository and database uniqueness constraint implemented. Scheduler design pending ADR-003. |
| D-039 | Use **Google Gemini API** as the primary AI provider. | Implemented and locally verified with the Interactions API. Stub remains the default; public live deployment unresolved. |
| D-040 | Initially consider Gemini 2.5 Flash-Lite and Gemini 2.5 Flash. Keep the model configurable and select the available model for evaluation. | `gemini-3.5-flash-lite` used for local live verification and all ten evaluation cases; earlier provisional selection superseded. |
| D-041 | Supply Gemini with the member's suggestion, permitted categories and relevant existing catalog titles. Do not assume the model knows the library inventory. | Implemented using bounded lexical retrieval (30 candidates). Translated-title limitation observed in E10. |
| D-042 | Require structured AI output containing category suggestions and possible duplicate candidates. Validate category and title identifiers before accepting results. | Implemented and tested; live results persisted. Semantic errors remain possible; see ADR-002 and evaluation. |
| D-043 | Separate AI integration from business logic through a provider-independent Java interface and a deterministic test stub. | Implemented; configurable Gemini adapter and default stub verified. CI uses stub. |
| D-044 | AI output is advisory. A librarian must confirm the final decision; AI must not independently approve purchases or change catalog records. | Human confirmation and review implemented; live review verified on December 23. E09 retained PENDING despite embedded approval instructions. |
| D-045 | Keep AI credentials outside Git, limit personal data, control request volume and handle timeouts, quotas and invalid responses. | Runtime configuration, bounded transport, sanitized failures and per-instance limits implemented. Free-text privacy and public deployment eligibility remain limitations. |
| D-046 | Evaluate the live AI integration with at least ten documented cases, including English/Croatian suggestions, duplicates, ambiguous inputs and unmatched titles. | Completed on December 25: six passes, four partial passes, 12 attempts including two failures. See `docs/ai-evaluation.md`. |
| D-068 | Accept new purchase suggestions only from authenticated MEMBER accounts that still exist and are enabled in PostgreSQL. Resolve member identity from the security context, not a request field. Require a title (up to 255 characters) and description (up to 4,000 characters), trim input, and persist the suggestion as PENDING in a service transaction. Keep submission independent of AI execution and human review. | Step 28.1a implemented with 12 unit and six Spring/PostgreSQL tests; commit `74772ba` passed GitHub Actions CI #34. |
| D-069 | Add optional review notes (up to 2,000 characters); accept only APPROVED or REJECTED as final staff decisions and never reopen a reviewed suggestion automatically. Use shared Flyway V5 for review notes and database constraints requiring final reviewer and timestamp, leaving pending suggestions unreviewed. Preserve demo-only V4 separately. | Step 28.1b.1 applied Flyway V5 and updated JPA/repository tests; developer verified V5 in Flyway history and 489 local tests passing. Review history remains stored on the suggestion; no separate audit table was introduced. |
| D-070 | Let only LIBRARIAN/ADMIN review purchase suggestions; derive the reviewer from the active database-backed identity, hold a pessimistic write lock until the decision transaction commits, and reject second decisions as conflicts. Permit manual decisions when AI processing is pending, failed or absent; do not modify catalog data. | Step 28.1b.2 added 28 tests including independent-transaction concurrency; 517 local tests and CI #35 passed. Queue, details and final decision screens implemented; REST locally verified in Step 28.3e. |

| D-071 | Use immutable typed AI input/output records and an interchangeable provider interface. Default to an offline deterministic English/Croatian keyword and normalized-title stub; scores are advisory heuristics. Limit output to three categories and five duplicates. | Step 28.2a: 12 new tests, 529 locally passing. |
| D-072 | Retrieve actual category codes/names and up to 30 relevant catalog titles, including inactive records. Rank exact normalized title matches then shared words and ID. Reject the entire invalid output: unknown/repeated identifiers, non-finite or out-of-range scores, excessive recommendations or missing/over-500-character duplicate reasons. Empty output is valid. | Step 28.2b: 18 new tests, 547 locally passing. Lexical retrieval and normalization limitations remain. |
| D-073 | Allow active staff to analyze pending suggestions explicitly. Serialize attempt creation/completion through parent-row locks, run providers outside transactions, persist validated JSONB snapshots or FAILED without recommendations, retain history and allow explicit retry. Recover stale PENDING attempts on a new request after five minutes; reject late writes to recovered attempts. Keep human decisions independent. | Step 28.2c: 15 new integration tests, 562 locally passing; CI #36 passed at `7fd3a84`. No new migration or external API calls. |
| D-074 | Provide member history through a MEMBER-only read-only service with no caller-supplied member ID. Resolve the enabled account and persisted MEMBER role from the principal, query only its suggestions, sort by submission timestamp then ID descending and return a dedicated immutable DTO without reviewer identity or AI internals. | Step 28.3a.1: 12 new integration tests; developer reported 574 passing locally. Initial history is unpaginated. |
| D-075 | Expose member submission and history through GET/POST `/member/purchase-suggestions`, protect `/member/**` with MEMBER authority and CSRF, validate a two-field form, use Post/Redirect/Get and role-aware responsive navigation. Review notes are member-visible feedback. | Step 28.3a.2: 24 controller and five navigation tests; 603 total locally passing and developer-reported manual verification. CI #37 passed. Persisted-role checks for submission/review operations implemented in Step 28.3d. |
| D-076 | Expose pending acquisition queue and individual details through GET `/staff/acquisitions` and `/staff/acquisitions/{id}`. Require LIBRARIAN or ADMIN for `/staff/**`; preserve oldest-first queue ordering and role-aware responsive navigation. Map missing and invalid identifiers to 404 and 400. | Step 28.3b: 26 new MVC tests, 629 passing locally; developer reported successful browser checks. |
| D-077 | Read persisted analysis attempts through an authorized read-only service; require an enabled account still holding a staff role. Return immutable typed snapshots ordered by creation time and ID descending, with no recommendations for pending/failed attempts. Preserve older attempts and tolerate missing legacy display metadata without fabricating scores. | Step 28.3c.1: 27 new PostgreSQL integration tests, 656 passing locally. Initial MVC history is unpaginated; REST history supports pagination from C.4. |
| D-078 | Invoke AI only on explicit CSRF-protected POST; redirect to the details page and retrieve persisted history. Present advisory scores, duplicate links, attempt status and expandable history; preserve failed attempts and delegate retry eligibility to the execution service. Keep reviewed suggestions read-only for analysis. Degrade the panel if stored recommendation mapping fails. | Step 28.3c.2: 22 new MVC tests, 678 passing locally; developer-reported browser checks and screenshot of offline analysis #629. CI #38 passed. |
| D-079 | Store human confirmation separately on the purchase suggestion using shared V6 JSONB arrays and a nullable analysis ID; enforce same-suggestion ownership through a composite foreign key. Preserve null legacy confirmations and explicit empty arrays. | Step 28.3d.1: 20 new persistence tests, 698 passing locally; developer verified V6 and constraints in PostgreSQL. |
| D-080 | Resolve category and duplicate snapshots from catalog data inside the locked review transaction; validate selected completed attempt and duplicate membership, allow category overrides and independent manual reviews, reject repeated/unknown identifiers. | Step 28.3d.2a: 26 tests, 724 passing locally. |
| D-081 | Record confirmation atomically with the final decision; require persisted enabled member/staff roles on all purchase-suggestion service operations, retain original AI results and reject repeat decisions. | Step 28.3d.2b: 19 new tests, 743 passing locally. |
| D-082 | Use a server-rendered review basis selector, unchecked recommendation choices, all category options, CSRF-protected final review POST, validation feedback and read-only human snapshots. Default to the latest completed attempt, with independent manual review available. | Steps 28.3d.3a–b: 56 new tests, 799 passing locally; developer reported manual checks and provided persisted #961/#629 evidence. CI #39 passed. |
| D-083 | Expose acquisition through member-owned and staff-only REST DTOs, with exact parent-scoped analysis retrieval and microsecond submission timestamps. Preserve human-only final review and privacy boundaries. | Step 28.3e.1–3 locally verified; ten new acquisition operations. |
| D-084 | Distinguish structural 400, missing 404, state conflict 409 and unacceptable confirmation 422. Use scoped strict JSON integer deserialization for review analysis and duplicate IDs, not global mapper coercion changes. | Real PostgreSQL REST workflow and 26 JSON-contract tests; manual fractional-ID retests returned 400 and unknown category returned 422. |
| D-085 | Use a shared API-scoped access-denied handler for role, CSRF and service denials. Explicitly serialize five standard ProblemDetail fields; delegate non-API errors to default handling and preserve anonymous login redirects. | 18 security tests and manual role/invalid-CSRF 403 checks passed. |
| D-086 | Document the actual 403 ProblemDetail schema for every protected REST operation and keep existing session/CSRF requirements. | 19 annotations updated; ten OpenAPI integration tests; 23 operations across 15 paths. |

### AI provider rationale

Google Gemini was selected for the purchase-suggestion feature because the task involves text classification and comparison against a limited set of catalog records.

The application will provide valid library categories and relevant existing titles to the model. The result will be checked against application data before storage, and a librarian will make the final decision.

A custom-trained model or vector database is not required for the initial scope. Exact model availability, free-tier limits and classification quality will be checked during implementation.

The planned workflow is:

1. A member submits a title and description.
2. The application stores the suggestion and retrieves relevant catalog candidates.
3. The AI adapter sends the permitted categories and candidate titles with the suggestion.
4. The response is validated and saved.
5. A librarian reviews the suggested categories and duplicate candidates.
6. The librarian records the decision independently.

The AI feature must be accessible through both a Thymeleaf screen and a REST endpoint.

ADR-002 documents the provider interface, structured output, error handling and verification approach.

| D-087 | Preserve the submitted AI review basis across MVC validation failures. If the identifier is invalid or its completed analysis is unavailable, require explicit reselection and suppress final review submission. Intentional manual review remains available. | Step 28.3f: eight regression tests, six reproduced failures corrected, 1,096 local tests passing; CI #41 passed. |
| D-088 | Permit anonymous GET only to the exact Chrome DevTools discovery path so a missing resource cannot overwrite a legitimate saved login request. Preserve the existing default success URL and all other authorization rules. | Step 28.3g: six reproduced failures corrected, ten regression tests, 1,106 local tests passing; developer confirmed browser account switching; CI #42 passed. |
| D-089 | Use Gemini 3.5 Flash Lite via Spring RestClient and stateless Interactions API, with structured JSON, no remote interaction storage or grounding, no automatic retries and zero AI expenditure. Keep billing disabled, default to the offline stub and use live AI only where free-tier terms permit. | Architecture agreed; developer observed free-tier quota of 15 RPM, 250K TPM and 500 RPD. Live transport and deployment eligibility remain pending. |
| D-090 | Register immutable validated Gemini configuration with environment-backed secrets, redacted string representation, bounded timeouts and consistent configurable request limits. Allow missing key in stub mode and require key before live activation. | Step 28.4a.1: 28 configuration tests; 1,134 local tests passing; CI #43 passed. Actual request enforcement and live activation pending. |
| D-091 | Separate trusted, versioned Gemini system instructions from serialized untrusted input. Use a static structured JSON schema with bounded recommendation arrays and keep the existing business validator authoritative. Disable remote interaction storage, streaming, background processing and external tools; retain human decision authority. | Step 28.4b.1: 25 offline request-construction tests; 1,159 local tests passing. Live API acceptance and accuracy not yet verified; CI #44 passed. |

| D-092 | Strictly parse completed Gemini interactions using a dedicated Jackson mapper, reject ambiguous or malformed output without coercion, retain nullable reported-model metadata and expose fixed sanitized errors. Keep business validation separate and bound response text lengths. | Step 28.4b.2a: 118 new offline cases; 1,277 local tests passing. CI #45 passed; HTTP transport implemented in Step 28.4b.2b. Live compatibility pending. |
| D-093 | Use a dedicated JDK-backed Spring RestClient with a fixed HTTPS Google endpoint, header-only API authentication, redirects disabled, configured timeouts, bounded application response reads and sanitized HTTP failures. Do not retry automatically or fall back silently. | Step 28.4b.2b: 51 offline HTTP cases; 1,328 local tests passing. CI #46 passed; quota admission implemented in Step 28.4c.1. Actual network bounds and live compatibility pending. |
| D-094 | Enforce per-instance concurrency and rolling 60-second/24-hour admission quotas atomically using a monotonic time source. Count all admitted attempts, reject excess requests without queuing, and release concurrency permits on exit without refunding quota. | Step 28.4c.1: 33 additional tests; 1,361 locally passing. Default 2 concurrent, 5/minute, 50/24 hours. Volatile per-instance counters; no token quota enforcement. CI #47 passed. |
| D-095 | Manage the dedicated JDK HTTP client's shutdown lifecycle and verify the actual request factory on loopback before activating live AI. Retain synchronous transport and avoid unnecessary deadline infrastructure. | Step 28.4c.2: 17 expected network cases, developer reported passing; tested timeout, redirect and cleanup behavior, not a universal hard deadline. |
| D-096 | Store nullable historical provenance and explicit provider/requested model/prompt version snapshots for new analyses, with optional reported model and PostgreSQL consistency constraints. Stub metadata has no model or prompt. | Step 28.4d.1: V7 and 71 additional cases; 1,449 locally passing. Historical rows unchanged. |
| D-097 | Keep provider metadata separate from recommendations; capture initial metadata before execution and finalize only the original pending attempt. Preserve available reported model on business-validation failure without retaining invalid recommendations. | Steps 28.4d.2a–b: 36 contract and 19 lifecycle cases; 1,504 locally passing. CI #48 passed. |
| D-098 | Expose nullable provenance only through staff analysis DTOs and show historical unknown provenance without inventing provider identity. Preserve independent review-basis selection. | Steps 28.4d.2c.1–2: 29 added cases; 1,533 locally passing; browser checks passed. |
| D-099 | Keep the Gemini adapter thin and activate it explicitly with environment configuration; require credentials at startup and reject unsupported providers without fallback. Default to stub and explicitly use stub in CI. | Steps 28.4e.1–2: 43 added cases; expected 1,576 locally passing; manual startup checks passed; CI #49 passed; one local live request verified in Step 28.4f. |
| D-100 | Retain synchronous form submission and add progressive client-side loading feedback, duplicate-submit prevention and navigation reset. | Step 28.4g: nine MVC cases and manual stub checks; no backend change. |
| D-101 | Verify eventual HTTP client termination within a bounded wait rather than require immediate termination after shutdown initiation. | Existing activation test corrected after one regression failure; full suite subsequently passed. |

## 6. Technology, repository and workflow

| ID | Accepted decision | Implementation status / notes |
|---|---|---|
| D-032 | Use Java 25, Spring Boot 4.1, Maven Wrapper and IntelliJ IDEA. | Java 25.0.5, Spring Boot 4.1.2, Maven Wrapper 3.10.0 and IntelliJ IDEA 2026.2.3 verified. |
| D-033 | Run PostgreSQL 17 through Docker Compose locally, bound to `127.0.0.1:5433`, with a persistent named volume. | PostgreSQL 17.11 and V1–V3 migrations verified. |
| D-034 | Use ignored `.env` files and local IntelliJ environment settings for credentials. Commit only placeholders in `.env.example`. | Applied locally. |
| D-035 | Use `LeoBrcina/library-lending-system` and small descriptive commits without conventional prefixes. | Repository active. M2 catalog management, physical-copy management, persistence mappings and Book Title lifecycle completion committed and pushed to `main`. GitHub Actions passed after commit `2da618f`, as reported by the developer. |
| D-036 | Maintain three ADRs, `docs/ai-usage.md`, `docs/ai-evaluation.md` and Figma documentation. | ADR-001, ADR-002 and AI evaluation completed. ADR-003 and final prototype review remain pending. |
| D-037 | Use the professor's assignment and uploaded lectures/demos as primary references. Only the two authorized professor GitHub repositories may be used as external code references. | Ongoing policy. |
| D-038 | Implement one major phase at a time, inspect current files before changing them and verify work before committing. | Ongoing workflow policy. |
| D-047 | Deploy Spring Boot to **Render Free** through Docker with GitHub integration and HTTPS. | Selected; deployment pending. |
| D-048 | Use **Neon Free** for production PostgreSQL with TLS and environment-supplied credentials. | Selected; setup pending. |
| D-049 | Keep deployment spending at **€0** with no payment card or paid service. | Accepted; actual free-tier limits to be checked before deployment. |
| D-050 | Support normal calendar-based scheduling and a short demonstration interval. Scheduling frequency must not change daily fine calculations. | Planned. |
| D-051 | Account for Render Free sleep by reconciling missed fine dates and coordinating execution across instances. A short demonstration interval does not prove overnight reliability. | Planned; ADR-003 pending. |

### Hosting rationale

Render Free and Neon Free were chosen as the intended no-cost deployment combination for the course project.

The application will be packaged in Docker, deployed through GitHub and connected to Neon PostgreSQL using environment-based credentials and TLS. Production setup will also require health checks and a public HTTPS endpoint.

Render Free instances may sleep when inactive, so scheduled fine processing cannot depend solely on the application remaining awake. The job must reconcile missed dates after resuming, avoid duplicate charges and coordinate execution safely.

A short interval can demonstrate repeated scheduling during the defense, but it does not establish reliable unattended overnight execution.

## 7. Remaining course requirements

| Requirement | Current position |
|---|---|
| Spring Security 7, BCrypt, CSRF, three roles and service-level authorization | Authentication, BCrypt, CSRF, HTTP/service authorization, public member registration, Thymeleaf Security dialect and ADMIN-only user management implemented. Disabled database-authenticated sessions are invalidated on their next request; further member/admin workflows remain. |
| REST API with DTOs, pagination, sorting, status codes and ProblemDetail | Catalog and acquisition APIs: 23 operations across 15 paths, with 200/201+Location/204/400/403/404/409/422 contracts verified locally. OpenAPI documents all 19 protected operations with 403 ProblemDetail. C.4 implements paging for all five operational REST collections, preserving authorization, scoped totals, validated parameters and deterministic ordering. Anonymous login redirects are preserved. |
| AI feature through screen and endpoint | Offline analysis screen CI #38 passed; human confirmation screen locally verified. REST endpoint locally verified with stub; live Gemini pending. |
| AI provider abstraction and deterministic stub tests | Implemented in Step 28.2 (45 added tests); CI #36 passed. |
| JUnit 6, Mockito, MVC/repository/Testcontainers tests and JaCoCo coverage | PostgreSQL repository slices and full application Testcontainers tests are implemented. The C.1-C.2 baseline was 1,597 tests and 97.59% service line coverage. Phase C closure has successful local verification, an expected cumulative baseline of 1,957 tests, 97.70% service line coverage and 95.69% application line coverage. The 80% gate remains verified. Refresh final report and maintain tests for remaining functionality. Subsequent combined regression build passed [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156). |
| Croatian/English internationalization, validation, date and number formatting | Shared navigation and persistent language selection implemented; full translation and formatting pending for LO7. |
| Two scheduled jobs and persistent coordination | Planned for LO7. |
| Figma prototypes and reusable components | M1 wireframes and M2 high-fidelity prototype prepared. Final sharing and PDF checks pending. |
| AI evaluation with at least ten real cases | Pending. |
| Managed database, HTTPS deployment, CI, performance measurements and recording | CI implemented and passing as reported by the developer; deployment, recording and performance evidence pending. |

## 8. Implementation checkpoints

### M1 technical baseline — 2026-10-29

- Git repository initialized and synchronized with GitHub.
- Java 25.0.5 and Maven Wrapper 3.10.0 verified.
- Spring Boot 4.1.2 package build succeeded with tests skipped.
- PostgreSQL 17.11 started in Docker Compose.
- Spring Boot connected through HikariCP and initialized Flyway and Hibernate.
- Tomcat started on port 8080.
- HTTP request to `/` returned the expected 404 before controllers were added.
- Git history was rewritten after a password was found in `.env.example`. The password was not rotated.

### M2 database foundation — 2026-11-05

- V1 created all 12 application tables.
- PostgreSQL inspection confirmed the expected table count and selected uniqueness indexes.
- V2 added reservation status and lifecycle checks, active-reservation indexes, copy/title consistency and loan-return constraints.
- PostgreSQL inspection confirmed the V2 constraints.
- The developer reported six negative SQL tests passing. Individual test-output logs were not supplied.
- V3 added three user roles and ten library categories, verified through SQL queries.
- All three Flyway migration files were committed to GitHub.
- The original manually prepared M1 ER diagram was retained unchanged.
- JPA entities, repositories, services, CRUD screens and development fixtures had not yet been implemented at this checkpoint.

### Accepted but not implemented

- Google Gemini integration and model evaluation.
- Render and Neon deployment.
- Security and permission matrix.
- Transactional circulation and reservation workflows.
- Persistent scheduled jobs and catch-up processing.

### M2 catalog management and physical-copy validation — 2026-11-12

- Catalog persistence, service operations and Thymeleaf management screens were implemented incrementally after the M2 database foundation.
- Book Title creation, details, editing, validation, category selection and catalog navigation were implemented and manually verified.
- MVC tests were added for successful submissions, invalid input, book details, edit-form prepopulation and missing book titles.
- The developer reported 42 automated tests passing after completing the Book Title management workflow.
- The Book Title details and editing implementation was committed and pushed as `9990882` (`implement and test book title details and editing`). The commit was inspected on GitHub.
- M2 Step 19.1A introduced `BookCopyCondition` and `BookCopyStatus` with five accepted values each.
- `BookCopy` validates inventory codes, physical conditions and circulation statuses through its constructor and setters.
- Inventory codes are trimmed and checked for required content and maximum length. Invalid condition and status values are rejected.
- The existing string-based JPA fields and PostgreSQL columns were retained for compatibility with the working catalog implementation.
- Nine focused `BookCopyValidationTests` tests were added.
- The developer reported all 51 tests passing with `./mvnw verify`, including the nine new validation tests.
- No Flyway migration was introduced in Step 19.1A. Reservation statuses remain constrained by the existing V2 migration.
- Java validation does not protect direct SQL writes or enforce full circulation state transitions.

### M2 physical-copy service operations — 2026-11-12

- Steps 19.1B–19.1E introduced the `BookCopyService`, DTOs, business exceptions and PostgreSQL integration tests.
- Creation requires an active parent title, valid physical condition and globally unique inventory code.
- Copies are retrieved by parent Book Title and returned as DTOs.
- Metadata updates allow changes to the inventory code, condition and acquisition date while preserving the parent relationship.
- Editing is restricted to `AVAILABLE` and `MAINTENANCE` copies. Other circulation states cannot be changed through ordinary inventory editing.
- Withdrawal retains the physical-copy record and prevents further circulation. Active loans and allocated reservations block withdrawal.
- Physical deletion is allowed only when no loan or reservation history references the copy. PostgreSQL foreign keys provide additional protection.
- Administrative update, withdrawal, deletion and maintenance release use pessimistic locking on the physical-copy record.
- A repaired copy may be released from maintenance only if its title is active, its condition is `NEW`, `GOOD` or `FAIR`, and there is no active loan, allocated reservation or waiting reservation for the title.
- Seven create/list integration tests, eight update tests, ten lifecycle tests and nine maintenance-release tests were added.
- The developer reported 58 passing tests after Step 19.1B, 66 after 19.1C, 76 after 19.1D and 85 after 19.1E.
- The `POOR` creation/update condition handling was corrected and regression-tested. `POOR` and `DAMAGED` copies enter maintenance.
- No new Flyway migrations were introduced.
- Database allowed-value constraints, complete circulation locking and concurrent duplicate-code handling remain future work.
- The service implementation was committed and pushed in `e3fc57a`; the developer reported that GitHub Actions passed.

### M2 physical-copy web management — 2026-11-12 to 2026-11-13

- Step 19.2A added a read-only physical-copy inventory table to Book Title Details, showing inventory codes, conditions, circulation statuses, acquisition dates and total/available counts.
- Step 19.2B added an Add Physical Copy form with validation, duplicate-code feedback and service-driven initial circulation status.
- Future acquisition dates are rejected in the form and service; acquisition dates remain optional.
- Step 19.2C added prepopulated Edit forms and title-scoped copy lookup. Editing is restricted to available or maintenance copies.
- Physical Copy Create and Edit validation summaries were refined so field-level errors are not repeated at the top of the page.
- Step 19.2D.1 added Release from Maintenance through POST. The service checks current condition, active title and conflicting circulation or waiting reservations.
- Step 19.2D.2 added Withdraw with a dedicated confirmation page. Withdrawn copies remain recorded but are not available for circulation.
- Step 19.2D.3 added Delete with a separate confirmation page. The service blocks deletion of copies with loan or reservation-allocation history.
- The Delete action uses red danger styling. The application retains the desktop inventory table with horizontal scrolling on mobile.
- The developer manually verified creation, editing, maintenance release, withdrawal, safe deletion, confirmation and cancellation, restricted-status actions, validation errors and responsive behavior.
- The developer reported the full Maven build passing after completing the deletion workflow and the final button styling correction.
- The complete physical-copy management implementation was committed and pushed in `93d529d` (`complete and document physical copy management`).
- A read-only SQL join between physical copies and loans returned no rows in the local database, so rejection of deletion due to historical loans could not be demonstrated manually with the available data. Historical restrictions are covered by service integration tests; they were not established through that manual browser test.
- No new Flyway migration was required.

### M2 user and role persistence — 2026-11-13

- Step 19.3A added `AppUser` and `Role` entities and their Spring Data JPA repositories.
- User-role assignments use the existing `UserRoles` join table through a many-to-many JPA relationship.
- User emails are normalized to lowercase. PostgreSQL enforces case-insensitive uniqueness.
- The user repository supports email lookup, existence checks and entity-graph loading of assigned roles.
- Eight PostgreSQL integration tests covered user persistence, case-insensitive email handling, seeded roles, role assignments and entity-graph retrieval.
- The developer reported successful local verification and GitHub Actions passed after commit `9838fdd`.
- No database migration was necessary.
- Authentication, authorization and user administration remain pending.

### M2 circulation persistence — 2026-11-13

- Step 19.3B added `ReservationStatus`, `Reservation`, `Loan` and `FineAccrual` mappings.
- Repositories support FIFO reservation lookup, active reservations, active loans, overdue loans and daily fine accrual history.
- Loans store issuing and returning librarians separately and support optimistic locking through `@Version`.
- Fine amounts use `BigDecimal`. The database prevents duplicate accrual records for the same loan and date.
- Nine PostgreSQL integration tests verified reservation persistence, FIFO ordering, active-loan restrictions, optimistic locking and fine accrual uniqueness.
- The developer reported successful local verification and GitHub Actions passed after commit `54775c2`.
- No database migration was necessary.
- Checkout, return, renewal, reservation allocation, fine calculation and scheduling remain pending.

### M2 purchase suggestion and AI result persistence — 2026-11-14

- Step 19.3C added `PurchaseSuggestion`, `PurchaseSuggestionStatus`, `AiSuggestionResult` and `AiProcessingStatus`.
- Purchase suggestions store member ownership, optional reviewer information, submitted content and review status.
- AI results store processing status and structured category and duplicate-candidate recommendations in PostgreSQL JSONB columns.
- Multiple AI analysis results can belong to the same purchase suggestion.
- The JSONB mapping uses Hibernate's `@JdbcTypeCode(SqlTypes.JSON)` with Java collections. The initial Jackson 2 `JsonNode` approach was replaced after reviewing the project's Spring Boot 4 dependencies.
- Two Spring Data JPA repositories provide purchase suggestion history, review queries and AI analysis history.
- Eight PostgreSQL integration tests were added. The review timestamp test was corrected to account for PostgreSQL microsecond precision.
- The developer reported all 158 automated tests passing with `./mvnw clean verify`.
- The implementation was committed and pushed as `507ec60` (`implement and test purchase suggestion and AI result persistence`).
- The developer reported that GitHub Actions passed.
- No Flyway migration or additional dependency was necessary.
- At this persistence checkpoint, member submission, AI processing and librarian review services were still pending; see later checkpoints for implementation.

### M2 Book Title lifecycle completion — 2026-11-14

- The final parent-child CRUD review identified Book Title deactivation and deletion as the remaining catalog-management operations.
- Book Title deactivation and deletion were implemented through service methods, repository checks, Spring MVC endpoints and Thymeleaf confirmation screens.
- Deactivation is blocked when a title has active loans, active reservations or copies in `ON_LOAN` or `ON_HOLD` status.
- Deactivation retains the Book Title and its existing relationships.
- Permanent deletion is permitted only when no physical copies and no reservation history exist.
- Eligible deletion removes the title and its book-category associations without deleting shared categories.
- Both lifecycle operations use pessimistic locking on the Book Title row.
- Physical Copy creation was updated to lock the same parent row before checking that the title is active.
- The shared locking approach prevents a copy-creation transaction from bypassing a concurrent deactivation check.
- The implementation added integration and MVC tests for lifecycle rules, confirmation workflows, category preservation and rejected operations.
- A dedicated concurrency test covered coordination between Book Title deactivation and Physical Copy creation.
- The concurrency-test implementation was corrected to use the existing Book Title repository existence query.
- The additional tests increased the suite from 158 to 181.
- The developer reported all 181 tests passing with `./mvnw clean verify`.
- The developer also manually tested the deactivation and deletion workflows and reported that all scenarios passed.
- The implementation was committed and pushed as `2da618f` (`implement and test book title deletion and deactivation`).
- GitHub Actions passed after the commit, as reported by the developer.
- No new Flyway migration was required.
- The Book Title and Physical Copy management workflows now cover the parent-child CRUD functionality planned for M2.
- Authentication and circulation transactions remain separate future work.

### Authentication and HTTP security — 2026-12-11

- Spring Security 7 uses database-backed authentication through the existing `AppUser` and `Role` mappings.
- Passwords are encoded with BCrypt. Login uses server-side sessions and logout invalidates the session.
- CSRF protection remains enabled for state-changing requests.
- Anonymous visitors can browse the catalog. Catalog management requires LIBRARIAN or ADMIN.
- Role-aware navigation hides management actions from members and anonymous visitors. HTTP authorization remains the access-control boundary.
- A custom 403 page replaces the default error presentation.
- Development accounts are provisioned only in the explicitly enabled development configuration, with passwords supplied through environment variables.
- The security implementation and role-aware catalog were committed as `a342e09`.

### Public member registration — 2026-12-11

- Public registration creates enabled users with the MEMBER role only. Role selection is not exposed.
- Registration collects first name, last name, email and a password with confirmation.
- Passwords must contain at least 12 characters and no more than 72 UTF-8 bytes.
- Email addresses are normalized to lowercase. A case-insensitive database unique index prevents duplicate accounts.
- The registration service checks for existing emails and translates a violation of `uq_appusers_email_lower` to `DuplicateEmailException`.
- Successful registration redirects to login. Automatic login after registration is not implemented.
- The developer verified registration through unit tests, MVC tests, PostgreSQL integration tests and manual browser checks.
- At the public-registration checkpoint, the developer reported 247 passing Maven tests.
- The database-conflict tests simulate named constraint violations; a dedicated concurrent-registration stress test has not been performed.
- No new Flyway migration was necessary.

### M1 and M2 professor feedback — 2026-12-12

- The M1 review confirmed that all milestone requirements were in place.
- The ER diagram PNG is linked from the README to provide a single-image alternative to the six-page PDF.
- PostgreSQL's lowercase handling of unquoted table identifiers remains documented. Existing JPA mappings use the corresponding physical table and column names.
- The M2 review confirmed completion of the Book Title and Physical Copy CRUD workflows.
- A separate demo database and Spring `demo` profile were introduced to provide realistic demonstration records.
- The existing V1-V3 migrations remain unchanged.
- Demo catalog records are inserted through a Flyway migration that is loaded only with the demo profile.
- Demo accounts and loans are provisioned through a separate application bootstrap, activated by an explicit configuration property.
- Demo credentials are supplied through environment variables and are not committed.
- Demo loan creation updates the associated physical-copy statuses to ON_LOAN.
- Provisioning checks for existing account and loan records to avoid duplication during repeated startup.
- The developer verified the demo database, authentication and repeated application startup.
- The full Maven test suite passed with 251 tests after adding the demo provisioning integration test.
- The demo database remains separate from the normal development database and future production environments.

### Catalog service-level authorization — 2026-12-15

- Enabled method authorization through Spring Security `@EnableMethodSecurity`. The HTTP role restrictions and CSRF protection remain unchanged.
- Added `@PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")` to Book Title `create`, `update`, `deactivate` and `delete` and Physical Copy `create`, `update`, `withdraw`, `delete` and `releaseFromMaintenance`.
- Kept Book Title `findById` and `search` and Physical Copy `findById` and `findByBookTitleId` callable without authentication.
- Retained transactional business rules, database constraints, locking and repository separation. No new Flyway migration was necessary.
- Existing service integration tests run as a librarian when they exercise management methods. The concurrent title-deactivation test uses `DelegatingSecurityContextExecutorService` to propagate the test user's security context to worker threads.
- New service-level security tests verify unauthenticated and MEMBER denials, LIBRARIAN and ADMIN success, and public reads. A same-persistence-context title-deletion test error was corrected by flushing and clearing the `EntityManager` before deletion; production code was not changed for this test issue.
- The developer reported full Maven verification checkpoints of 254, 260, 264, 268 and finally **274 passing tests**, with no failures or errors at the final checkpoint.
- The developer reported manual browser checks for anonymous catalog access and MEMBER, LIBRARIAN and ADMIN roles. A login issue was traced to an unintentionally active `demo` profile, which uses the separate `library_lending_demo` datasource. Switching to the normal database restored expected behavior; no authentication-code defect was established.
- Existing development account passwords were reset locally using BCrypt hashes in PostgreSQL. Plaintext credentials are not documented or committed, and the development provisioning process remains create-if-missing.
- This security increment was locally verified before documentation synchronization. A new GitHub Actions run and commit are not claimed here.

### Thymeleaf Security dialect on catalog interfaces — 2026-12-15

- Added `thymeleaf-extras-springsecurity6` through the Spring Boot-managed Maven dependency version. Existing Spring Security 7 HTTP and method restrictions were retained.
- Used `sec:authorize` on the catalog Add Book Title control, staff-only sidebar items, Book Title Details management actions and physical-copy action columns. Added `sec:authentication="name"` and authentication-based conditions to the shared header.
- Kept state-dependent conditions, including active-title requirements, maintenance-release eligibility and copy statuses. The `canManageCatalog` model attribute remains for display labels, not access control.
- Extended `CatalogRoleVisibilityTests` and added `BookTitleDetailsRoleVisibilityTests` for rendered HTML checks covering anonymous visitors, MEMBER, LIBRARIAN, ADMIN and restricted book/copy statuses.
- One initially supplied test class contained excess closing parentheses in chained MockMvc expectations. The developer identified the compilation issue, and a complete corrected class was provided.
- Full local Maven verification was reported passing at 276, then 280, then **286 tests**. The developer also confirmed the catalog and shared navigation/header role-visibility checks manually. The book-details role/state visibility was verified by MVC tests; a separate manual browser check is not claimed.
- The preceding catalog method-authorization increment was committed as `d3ee6afb`, with GitHub Actions run #26 passing. The subsequent Thymeleaf changes are locally verified but not yet CI-verified. No database migration or production security rule was changed.

### ADMIN-only account management — 2026-12-15

- Added `AdminUserService` and ADMIN-protected account listing with `UserAccountSummary` DTOs. The repository loads roles with each account and returns ordered records.
- Added a pessimistically locked account lookup and `setAccountEnabled` method. Eligible MEMBER/LIBRARIAN accounts can be enabled or disabled while retaining their roles, profile information and related history. ADMIN accounts cannot be changed through this workflow, and self-disable is explicitly refused.
- Added `/admin/users` with HTTP ADMIN role enforcement, `@PreAuthorize` on the service, POST-only status changes, CSRF protection and flash messages for valid or rejected operations. Missing accounts return 404.
- Created role-aware navigation. After the developer identified that the existing catalog table is hidden by CSS on mobile, the ADMIN screen gained dedicated responsive account cards and a temporary standalone mobile shortcut. Shared mobile navigation remains the next separate increment.
- Tests for listing authorization, status changes and MVC access were added. The developer reported 291 passing tests after the listing service, 300 after status changes and **317** after the web/responsive increment. One initial listing test compared PostgreSQL email collation with Java string sorting; it was corrected to check relative ordering without changing production code.
- The developer manually inspected the ADMIN catalog and account management screens and reported the responsive corrections satisfactory. No claim is made that an existing session is immediately revoked when disabling an account. No database migration or production deployment occurred.
- The prior Thymeleaf commit `993d358` passed GitHub Actions run #27; this newer ADMIN increment awaits its own CI run after push.

### Shared mobile navigation — 2026-12-15

- Added a native `<details>`/`<summary>` disclosure menu to the shared workspace header. The desktop sidebar and desktop account controls remain unchanged; mobile account links and logout are grouped in the menu.
- Role-dependent links are rendered through the Thymeleaf Security dialect. Anonymous visitors see catalog, sign-in and registration; MEMBER sees catalog and sign-out; LIBRARIAN and ADMIN also see non-clickable circulation/acquisitions placeholders, while only ADMIN sees the User Management link.
- Added `mobile-navigation.css`, imported by the shared stylesheet, and removed the temporary ADMIN catalog shortcut and its styling. No backend authorization, database model or account state rule changed.
- Added six MVC tests for shared markup and role visibility. The developer reported satisfactory manual browser behavior and 323 tests passing after the full Maven verification. This increment awaits its own push/CI run.

### Disabled-account session enforcement — 2026-12-16

- Introduced `LibraryUserPrincipal` returned by `LibraryUserDetailsService`. This distinguishes actual database-authenticated library sessions from synthetic test principals used by existing MVC tests.
- Added an enabled-account lookup to `AppUserRepository` and an `ActiveAccountSessionFilter` to the Spring Security chain before authorization. Each request from a database-backed principal checks account state. A missing or disabled account causes `SecurityContextLogoutHandler` to clear authentication and invalidate the current HTTP session, followed by `/login?error`.
- The repository check is performed on each authenticated library request. The design prioritizes immediate enforcement on the next request without proactively managing every live session. It adds a database query per authenticated request; that performance trade-off can be revisited if justified. Existing HTTP role restrictions, CSRF rules and ADMIN-account safeguards were preserved.
- Six unit tests cover active, disabled and removed accounts, anonymous/synthetic test principals and context-path redirects. Three PostgreSQL-backed MockMvc tests verify a real login, administrator disable action, reuse of the original session, login rejection and re-enablement.
- During implementation, a repository interface was accidentally pasted into the new principal file and one test declared a `UserDetails` result as `User`; both compilation problems were corrected without changing the intended security policy. The developer reported 329 passing tests after the filter increment and 332 after the integration tests.
- The developer manually verified the same behavior in separate normal and Private Brave sessions after identifying that two regular windows share cookies. Disabling a librarian blocked their active session and fresh login; re-enabling restored login.
- Step 24 was committed as `de208e8`, with GitHub Actions run #30 passing. No database migration or production deployment was introduced in Step 24.

### Read-only parent-child REST API — 2026-12-16

- Step 25.1 introduced `GET /api/v1/book-titles` with search, filters, bounded paging and allowed sorting via `BookTitleService.search`. Dedicated `BookTitleSummaryResponse` and `BookTitlePageResponse` records prevent exposing JPA entities or the unstable raw `Page` JSON structure. Eight MVC tests were added.
- One pagination test initially failed because a `PageImpl` fixture declared seven total elements but supplied only one element on page index 1 with size five. Spring Data adjusted that total to six. The test data was corrected to contain two records; no production fix was required.
- Step 25.2 added public `GET /api/v1/book-titles/{id}` via `BookTitleService.findById` and `BookTitleDetailsResponse`. The API advice maps `BookTitleNotFoundException` to a 404 `ProblemDetail`; malformed path identifiers return 400. Six MVC tests were added.
- Step 25.3 added public nested `GET /api/v1/book-titles/{bookTitleId}/copies` and `GET /api/v1/book-titles/{bookTitleId}/copies/{copyId}` via `BookCopyService`, with `BookCopyResponse`. `BookCopyNotFoundException` maps to 404. Copy-parent ownership remains enforced by the service; the MVC layer checks the response mapping, not the database rule independently. Eleven MVC tests were added.
- `WebSecurityConfig` explicitly permits these four GET routes. Other security, CSRF, session-revocation and web UI behavior is preserved. The developer confirmed the JSON endpoints, negative/malformed identifier errors and existing catalog behavior manually. The local full-suite test target is 357 tests after adding 25 API MVC tests.
- No database migrations or service/repository changes were required. Step 25 was committed as `ffce648`, and GitHub Actions run #31 passed. REST mutations were implemented separately in Step 26; OpenAPI and API-specific authentication error semantics are pending.

### REST write operations — 2026-12-16

- Step 26.1 added `POST /api/v1/book-titles`, `BookTitleCreateRequest` with Bean Validation and `201 Created` plus a `Location` header. The API advice maps request validation and service validation to `400 ProblemDetail`. Nine MVC tests were added. Manual creation succeeded, and the temporary title was removed.
- Step 26.2 added `PUT /api/v1/book-titles/{id}` and reused the validated title request record. Thirteen MVC tests were added. Manual update preserved Book Title identity and its category links; the result was verified through REST GET and the HTML details screen.
- Step 26.3 added title deactivation (`POST .../{id}/deactivate`) and permanent deletion (`DELETE .../{id}`), both returning `204` when successful. Existing service lifecycle safeguards map to `409 Conflict`, while missing resources map to `404`. Eighteen MVC tests were added. Manual deactivation, deletion and subsequent `404` lookup passed.
- Step 26.4 added `POST /api/v1/book-titles/{bookTitleId}/copies` and a validated `BookCopyCreateRequest` using the existing copy command. Creation returns `201` and a nested `Location` header. Duplicate inventory codes map to `409`; other create-validation failures map to `400`. Fifteen MVC tests were added. Manual creation of Copy 5183 under Title 8386 and subsequent GET/HTML display passed.
- Step 26.5 added `PUT /api/v1/book-titles/{bookTitleId}/copies/{copyId}` with the same validated copy request. Nineteen MVC tests were added. Manual update of Copy 5183 from GOOD to FAIR preserved identity and availability, with REST GET and HTML persistence checks passed.
- Step 26.6 added copy maintenance release (`POST .../{copyId}/release`), withdrawal (`POST .../{copyId}/withdraw`) and permanent deletion (`DELETE .../{copyId}`). Successful release/withdrawal return updated JSON; deletion returns `204`. Lifecycle conflicts map to `409`; missing titles/copies to `404`. Twenty-nine MVC tests were added.
- Manual lifecycle verification of Copy 5183: `DAMAGED` moved it to `MAINTENANCE`; release while damaged returned `409`; repair to `GOOD` retained maintenance; explicit release returned `AVAILABLE`; withdrawal returned `WITHDRAWN`; deletion returned `204` and a subsequent GET returned `404`. Remaining copies for Title 8386 were `[]`. These checks did not use real active loan or reservation data; those restrictions are covered by existing service integration tests.
- Step 26 added 103 MVC tests. The developer confirmed the full `./mvnw clean verify` suite passed (expected total: 460). No new database migration, repository or service implementation was required. Step 26 was committed as `a41ea89` and passed GitHub Actions CI #32.
- The API currently uses form-login sessions and CSRF protection. Anonymous write attempts redirect to the login page rather than returning an API-specific `401` response; any refinement should be planned and tested separately. OpenAPI now documents this existing behavior; API-native 401 semantics are not implemented.

### OpenAPI and Swagger UI — 2026-12-17

- Step 27.1 integrated `springdoc-openapi-starter-webmvc-ui` 3.3.0 with Spring Boot 4.1.2. The documentation is restricted to package `web.api` and `/api/v1/**`; public GET routes provide `/swagger-ui.html`, `/v3/api-docs` and related assets without relaxing any REST write authorization or CSRF enforcement.
- Step 27.1 introduced four `OpenApiIntegrationTests` checking generated paths (seven) and operations (13), Swagger UI and configuration availability, and unchanged restrictions on anonymous writes. The developer manually reviewed Swagger UI and the generated OpenAPI 3.1 JSON.
- Step 27.2 added `OpenApiConfig` with title/version, Book Titles/Physical Copies tags and the `JSESSIONID` cookie security scheme. Controller annotations describe all 13 operations with accurate 201/200/204 success and relevant 400/404/409, 302 and 403 cases. Protected write operations include a required `X-CSRF-TOKEN` documentation header. Schema annotations explain category, condition and copy-status constraints. Five more OpenAPI integration tests verify the generated spec.
- The developer confirmed `./mvnw clean verify` passed with 469 tests and manually executed an authenticated, CSRF-protected Physical Copy creation in Swagger UI. This verifies runtime interaction with the API, not support for a separate authentication mechanism.
- No database migrations or service/business logic changes were introduced in Step 27. Documentation describes existing session login/CSRF; it does not implement a bearer-token flow or replace the 302 login redirect with 401. Step 27 commit `3769b33` passed GitHub Actions CI #33.

### Member purchase suggestion submission — 2026-12-18

- Step 28.1a introduces `PurchaseSuggestionCommand`, `PurchaseSuggestionSubmission`, `InvalidPurchaseSuggestionException`, `PurchaseSuggestionService` and its transactional implementation. MEMBER role authorization is applied at the service boundary; member identity is resolved from the current principal and verified against enabled accounts in PostgreSQL.
- Required title and description are trimmed and validated against the existing title column and a bounded 4,000-character description policy. New suggestions are persisted as PENDING, with no AI processing inside the transaction. Existing entity, repositories and Flyway migrations remain unchanged.
- The developer reported that both the focused tests and `./mvnw clean verify` passed (18 new tests; 487 total). Unit tests use Mockito; six Spring/PostgreSQL tests verify persistence and role denial. Commit `74772ba` passed GitHub Actions CI #34.

### Librarian purchase-suggestion review — 2026-12-18

- Step 28.1b.1 introduced `ReviewNotes` through shared Flyway V5, with a check constraint that pending requests have no review data and final decisions have a reviewer and timestamp. V4 is demo-only, so shared migration version V5 avoids a collision. The developer verified V5 in PostgreSQL Flyway history, two added repository tests and 489 locally passing tests.
- Step 28.1b.2 introduced review command/details DTOs, not-found and review-conflict exceptions, and three LIBRARIAN/ADMIN service operations: pending queue, review details and final decision. Status is checked under a pessimistic write lock; the reviewer is derived from the enabled authenticated account. Review is independent of AI processing and does not create catalog records.
- The developer reported `./mvnw clean verify` passing locally with 517 tests after 28 new review tests (17 Mockito, ten Spring/PostgreSQL and one concurrent-review test with independent transactions). Step 28.1b passed CI #35 at `90d4880`. No new UI or API endpoints have been introduced.
- Next increment implemented: Step 28.2 offline AI workflow (see below).

### Offline AI analysis workflow — 2026-12-18

Step 28.2 implements a provider-independent AI interface, immutable typed contracts and a deterministic offline stub (default via `library.ai.provider`). The input factory loads database categories and up to 30 relevant catalog titles, including inactive titles. PostgreSQL ranks exact normalized matches before shared-word matches. The validator rejects unknown or repeated identifiers, non-finite/out-of-range scores, excessive recommendations and invalid explanations. Empty recommendations are valid.

Staff can explicitly analyze pending suggestions. Short transactions lock the parent suggestion when creating and finishing an attempt; provider execution occurs outside a database transaction. Valid results are persisted as COMPLETED JSONB snapshots; failures are recorded as FAILED without recommendations. Prior attempts are retained, retries are explicit and a subsequent request can recover a PENDING attempt after five minutes. Late results cannot overwrite recovered attempts. AI never changes catalog records or makes the final purchase decision.

The developer reported all 562 tests passing locally: 517 baseline plus 12 stub unit tests, 12 validator unit tests, six PostgreSQL input-factory integration tests and 15 workflow integration tests. Step 28.2 passed [Java CI #36](https://github.com/LeoBrcina/library-lending-system/actions/runs/50385846715) at `7fd3a84`. No live provider calls, new dependencies or database migrations were introduced.

Lexical candidate retrieval cannot guarantee translated or semantic matches. Stub scores are heuristic, not calibrated probabilities. AI workflow tests simulate interleaved requests, not a parallel load test. Live Gemini, provider/model provenance, privacy and request controls, ADR-002 and formal evaluation remain outstanding.

### Member purchase suggestion web workflow — 2026-12-19

Members can submit a title (255 characters) and description (4,000 characters) at `/member/purchase-suggestions` and view their own history, status, timestamps and librarian feedback. History requires MEMBER authority and an enabled database account still holding MEMBER; member identity is resolved from the principal, never from request data. Results are ordered by submission timestamp descending, then ID descending. A dedicated DTO excludes reviewer identity and AI data. The MVC form uses validation, CSRF, Post/Redirect/Get and success flash messages; desktop and mobile navigation are role-aware.

Step 28.3a adds 12 Spring/PostgreSQL history integration tests and 29 MVC tests (24 controller and five navigation tests). The developer confirmed all 603 tests passing locally; Step 28.3a passed [Java CI #37](https://github.com/LeoBrcina/library-lending-system/actions/runs/50431643346) at `2a91141`. The developer verified the browser workflow and corrected a misnamed stylesheet. No new migration or dependency. Submission/review authorization harmonization was subsequently implemented in Step 28.3d; localization and final Figma checks remain pending.

### Staff acquisition and offline AI web workflow — 2026-12-19

Staff can open the pending acquisition queue at `/staff/acquisitions` and inspect a suggestion at `/staff/acquisitions/{id}`. The queue retains oldest-first service ordering. LIBRARIAN and ADMIN authority is required for `/staff/**`; desktop and mobile navigation is role-aware. Details remain accessible after a decision. Staff can explicitly submit a CSRF-protected POST to `/staff/acquisitions/{id}/analyze`; the controller uses Post/Redirect/Get with outcome messages. A GET or refresh only retrieves persisted results. Analysis history requires an enabled database account still holding a staff role. Immutable DTOs present original JSONB category and title snapshots, scores and explanations, newest attempt first with descending ID as tie-breaker. Pending and failed attempts expose no recommendations. Prior results remain available after a failed retry or final human decision. The newest attempt expands by default, with responsive category and duplicate displays, catalog links and advisory notices. Retry eligibility remains enforced by the existing analysis service.

The developer reported 678 passing tests after Steps 28.3b–28.3c: 603 baseline plus 26 staff MVC tests, 27 PostgreSQL analysis-history integration tests and 22 AI MVC tests. That increment passed [Java CI #38](https://github.com/LeoBrcina/library-lending-system/actions/runs/50475001722) at `d1e0450`.

The developer reported successful desktop/mobile and manual workflow checks. A local screenshot of Clean Code suggestion #961 shows two analysis attempts, latest attempt #629 COMPLETED, Technology & Computing (`TECHNOLOGY_COMPUTING`) at 90.0% heuristic confidence and no identified duplicates. This is offline stub evidence, not live Gemini evaluation or an accuracy measurement. The screenshot does not establish that the catalog contains no duplicate. The developer corrected misplaced acquisition HTML templates after 68 initial rendering errors, then reported all 629 tests passing for Step 28.3b. No new dependencies or migrations were introduced.

At the end of Step 28.3c, human confirmation and persisted-role harmonization were still pending; Step 28.3d completes both. MVC history remains unpaginated; REST history supports pagination from C.4. Malformed stored essential fields cause a mapping error and the MVC panel degrades to an unavailable notice. The current controller catches IllegalStateException for that fallback. Historical catalog links may return 404 if titles are deleted.

### Step 28.3d — Human confirmation and final acquisition decision

Shared Flyway V6 adds `ReviewedAiResultId`, `ConfirmedCategories` and `ConfirmedDuplicates` to purchase suggestions. A composite foreign key ensures the referenced attempt belongs to the same suggestion and prevents its deletion while referenced. JSONB arrays distinguish explicit empty selections from null legacy/pending data; the existing V5 review constraints remain intact. Human snapshots are independent of original AI output.

The confirmation resolver executes within the locked review transaction. It validates completed analysis ownership, category codes, duplicate identifiers and membership in the selected attempt; it resolves snapshot names from current reference/catalog data rather than request text. Manual reviews may select existing catalog titles through the service. Inactive titles remain eligible; nonexistent titles are rejected. Staff and member purchase-suggestion operations now check enabled persisted accounts and roles in addition to method security. The final decision, reviewer, timestamp, notes and confirmation are persisted atomically; second decisions remain conflicts. No purchases or catalog modifications are performed.

The acquisition page supports server-rendered selection of a completed attempt (latest completed by default) or independent manual review, unchecked category/duplicate choices, alternative categories, optional member-visible notes, validation feedback and CSRF-protected final submission to `/staff/acquisitions/{id}/review`. Post/Redirect/Get displays the saved decision and historical confirmation read-only. The review command retains a two-argument manual-review constructor with explicit empty collections. No new dependencies were introduced.

Developer-provided PostgreSQL output confirms V6 applied successfully and all four new purchase-suggestion constraints present. Suggestion #961 (Clean Code) was APPROVED by reviewer #1094 on 2026-12-19 at 10:45:17.455287 UTC, with analysis #629, category `TECHNOLOGY_COMPUTING` (Technology & Computing), an empty confirmed-duplicates array and notes “Relevant addition to the library's software development collection.” Original completed attempts #628 and #629 both retained their 0.9 stub confidence and empty duplicate candidates. This is actual offline workflow evidence, not live model evaluation. The developer reported successful manual checks; individual manual scenarios were not independently observed by AI.

Step 28.3d adds 121 tests: 20 persistence, 26 confirmation-resolver integration, 19 transactional review, 23 form/category and 33 review MVC tests. The developer confirmed all 799 tests passing locally and successful manual browser checks. Step 28.3d passed [Java CI #39](https://github.com/LeoBrcina/library-lending-system/actions/runs/50478711522) at `d8ad26b`.

Remaining work includes live Gemini with provider/model provenance and privacy/request controls, formal evaluation, localization and final Figma/PDF acceptance. MVC analysis history remains unpaginated; REST history supports pagination from C.4; malformed stored AI history allows intentional manual review; an unresolved submitted AI basis requires explicit reselection before resubmission. Malformed stored human-confirmation snapshots may cause a mapping error. Switching review basis clears unsaved selections and notes; manual duplicate searching is not exposed in the MVC form. Historical catalog links may return 404 if titles are deleted. The database allows legacy reviews without confirmation, but the review service records both collections for every new decision.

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

### Steps 28.4f–28.4g — Live Gemini verification and loading feedback (2026-12-23)

Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved.

On 2026-12-23, the developer enabled `AI_PROVIDER=gemini` in IntelliJ with a runtime-only key and model `gemini-3.5-flash-lite`. Existing synthetic suggestion #5201, Clean Code, used the description: “A practical book by Robert C. Martin about software development, clean coding principles, refactoring and writing maintainable Java applications. It would be a valuable addition to the library's technology and computing collection.” Analysis #4710 was created at 2026-12-23T18:15:49.762711Z and completed. PostgreSQL, the staff page and the staff REST detail response showed GEMINI, requested and reported model `gemini-3.5-flash-lite`, prompt `acquisition-v1`, category `TECHNOLOGY_COMPUTING` (Technology & Computing) at 0.95 confidence and an empty duplicate list. The developer reported approximately 10–15 seconds elapsed and 758 input / 51 output tokens. These are one observed request's reported values, not a latency benchmark, total billed-token measurement or accuracy estimate. Duplicate absence was not independently checked against the candidate set.

The librarian approved #5201 at 2026-12-23T18:24:31.930089Z (reviewer #1094), recording analysis #4710 as the review basis, the technology category, no confirmed duplicates and no review notes. The developer confirmed the member-facing approval. After restoring `AI_PROVIDER=stub` and removing the runtime key, the reviewed suggestion remained read-only with all three attempts (#4710 Gemini, #4339 stub, #2513 unknown historical provenance) and the human decision intact. The REST detail payload did not expose raw provider data or credentials. Queue removal, member-payload privacy and absence of catalog mutations were not independently rechecked for this particular live case. No expenditure was reported; billing must remain disabled. Local compatibility for one request does not establish general model quality, quota guarantees or permission for public EEA live-AI deployment. Use only permitted synthetic inputs and check current provider terms before further live requests.

The existing synchronous Thymeleaf POST/Redirect/GET form now uses a small external JavaScript file and dedicated stylesheet for progressive loading feedback. On submission it shows “Analyzing...”, a spinner and an accessible status message, disables the submit button and prevents repeated submit events. The pageshow handler resets the state on browser navigation. The normal form action and CSRF token remain intact; reviewed suggestions have no loading controls. No asynchronous backend, dependency, migration or provider change was introduced.

The developer manually verified loading feedback, prevention of repeated clicks, normal state after completion, back navigation and the 390 × 844 mobile layout (overflow check true), using the stub. A short freeze/slow refresh under 3G throttling was observed and accepted. Exact network request counts were not supplied. Reduced-motion styling was retained, but reduced-motion and JavaScript-disabled behavior were not manually checked. Nine MVC cases cover resource references, form hooks/CSRF, initial markup, status attributes, existing button labels and reviewed states; these do not execute JavaScript. Live Gemini loading feedback has not yet been rechecked.

The first full run executed 1,585 tests with one failure in `AiProviderActivationTests.geminiHttpClientIsShutDownWhenContextCloses`: immediate termination was false. The test now uses `awaitTermination(Duration.ofSeconds(5))` before checking `isTerminated()`, retaining the existing Spring-managed shutdown behavior. The developer subsequently reported all 1,585 tests passing. No production shutdown change or independent local suite execution by the assistant is claimed.

### C.1-C.2 — Testing infrastructure (2026-12-25)

Use JaCoCo 0.8.16 to measure the full application and enforce 80% aggregate service-package line coverage during Maven verify. Keep the report outside the ignored build directory for submission and refresh it after the final regression run. The developer verified the normal threshold and the expected failure at 100%; the XML shows 1,819 of 1,864 service lines covered (97.59%) and 3,419 of 3,580 application lines covered (95.50%).

Retain existing PostgreSQL integration tests. Use Spring Boot-managed PostgreSQL 17 Testcontainers with test-scoped dependencies (2.0.5), service connections and actual Flyway migrations for new repository slices and full-context tests. Repository slices roll back transactions; the full application tests use normal committed service transactions and unique fixtures in the disposable database. The developer reported 1,597 tests passing, including eight repository slices and four full application tests. No production changes were required. The subsequent combined regression build passed [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156) at `201bd3e`. The duplicate fine constraint test is not a verification of scheduled fine processing.

### C.3 — Internationalization foundation (2026-12-25)

Use Spring MVC locale resolution with a persistent language cookie and English as the default. Keep English and Croatian text in UTF-8 message bundles instead of duplicating templates. Disable system-locale fallback to keep the default predictable. Generate language-switching links centrally through `LanguageNavigationAdvice`, preserving safe query parameters and avoiding unsafe navigation targets.

Shared sidebar, workspace header and mobile navigation use translated labels and a common language switcher. Preserve existing authorization, active navigation indicators and CSRF-protected logout. Verify the selected language in each switcher through HTML-specific assertions rather than XML XPath parsing.

The developer reported 1,676 passing tests and successful manual browser checks. Full screen translation, validation messages and locale-aware formatting remain outstanding. C.3 passed [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156) at `201bd3e`.

### C.5 — Clock abstraction and date policy (2026-12-26)

Use a single Spring-managed Java `Clock` configured for Europe/Zagreb, as established in ADR-001. Inject it through service constructors. Use `LocalDate` for business calendar dates and calendar-day arithmetic. When both a business date and an audit timestamp are required, capture one instant and derive both values from it. Retain the existing UTC timestamp conventions and persistence types. Do not use the server's default time zone or elapsed 24-hour periods for overdue calendar-day calculations.

Physical-copy acquisition date validation and demo provisioning now use the shared clock. Demo due dates follow the library calendar; existing demo loans are unchanged. Existing acquisition analysis timestamps, entity lifecycle callbacks and monotonic Gemini quota timing are not refactored. Reservation deadline semantics will be confirmed during circulation implementation.

The developer reported 1,707 passing tests (31 additional cases) and successful manual physical-copy regression checks. Fixed-clock tests cover midnight, DST transitions, calendar arithmetic and service date validation. No migration or dependency was added. C.5 passed [Java CI #54](https://github.com/LeoBrcina/library-lending-system/actions/runs/51956367697) at `c952ebf`.

### C.6a-C.6c — Containerization and local hosting feasibility (2026-12-26)

Retain Render and Neon as hosting candidates subject to public verification. Use a multi-stage Java 25 Docker build, non-root runtime, explicit production profile and runtime database credentials. Keep the existing database-only Compose configuration and add separate application and resource-test overlays. Use a public catalog HTTP 200 check for initial readiness. Keep the AI stub active for infrastructure verification. Do not treat this as satisfying the final deployed real AI requirement; public Gemini eligibility remains unresolved under the zero-expenditure constraint.

Start with a 64 MiB initial heap, 256 MiB maximum heap, five database connections and zero minimum idle connections. Require secure session cookies by default and override them only for local HTTP testing. Enable forwarded headers only after verifying the hosting proxy configuration. Retain the current password hashing settings.

The developer verified a successful 52.2-second image build, Java 25.0.5.1, non-root execution, PostgreSQL 17.11 connectivity, six validated migrations at schema V7 and manual application checks. The local 0.1 CPU/512 MiB/no-extra-swap experiment started in 134.187 seconds versus 7.454 seconds unrestricted. Memory after manual checks was 357.2 MiB versus 415.2 MiB unrestricted; mean catalog response over five requests was 744.96 ms versus 238.68 ms. Constrained authentication took approximately five seconds. The inspected container was healthy with zero unexpected restarts and no OOM termination. The provisional 120-second startup target was missed; retain the configuration for public experimentation rather than tune without further measurements. No sustained-load or remote database conclusions are established.

Future scheduled processing must recover missed work after application suspension or restart, and enforce deadline rules during business operations independently of job execution. Public hosting, fresh remote migrations and compliant live AI deployment remain pending.

### C.6d — Public Render and Neon demonstration deployment (2026-12-26–29)

Retain Render Free in Frankfurt for the Dockerized Spring Boot application and Neon Free in Frankfurt for PostgreSQL 18.7. Use manual deployment from verified GitHub commits, `/catalog` for health checks and a separate `library_lending_demo` database. Retain the five-connection HikariCP maximum, zero minimum idle, bounded heap, secure cookies and framework forwarded headers. Local development and CI retain PostgreSQL 17.

The December 26 normal cloud database applied six migrations (V1–V3, V5–V7); the December 27 fresh demo database applied V1–V7 including V4. Use a fresh demo database rather than enabling out-of-order migrations. The initial pgJDBC TLS failure was resolved with `sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory` using JVM trust roots, retaining `sslmode=verify-full` and `channelBinding=require`. Runtime database credentials remain outside source control. Initial populated catalog and API means were 437.51 ms and 215.17 ms (five requests each, HTTP 200); browser and mobile access were developer-verified. These samples are not load benchmarks.

### C.6d.4c — Initial administrator provisioning (2026-12-27–29)

Use the opt-in `AdminAccountBootstrap` ApplicationRunner and transactional `AdminAccountProvisioningService` without schema changes or development fixtures. Validate supplied account details and password, reuse the existing ADMIN role and BCrypt encoder, preserve an existing enabled ADMIN, reject non-ADMIN elevation and disabled ADMIN reactivation. This mechanism is not a global single-administrator restriction. The developer verified fourteen new tests (eight unit, three PostgreSQL integration, three activation), 1,721 local tests and successful cloud account creation and login on December 29. CI #56 passed.

Enable `LIBRARY_ADMINBOOTSTRAP_ENABLED` and `LIBRARY_DEMODATA_ENABLED` only for intentional provisioning. Disable both and remove the four administrator and two demo temporary variables afterwards. Retain `prod,demo` and the database URL/credentials so V4 remains recognized. No development profile on Render. SQL before and after redeployment confirmed the same account IDs 1–4, emails, roles and enabled flags, with four users, four role rows, ten titles, twenty copies, three loans, zero reservations and zero purchase suggestions. Startup succeeded without bootstrap execution messages; schema remained V7. Full login regression was subsequently verified after correcting root navigation.

### C.6d.5a.1–2 — Public root navigation correction (2026-12-29)

The developer reproduced HTTP 404 at `/?continue` after initial administrator login from the public root; direct login and manual access to `/admin/users` succeeded. The root was protected but unmapped, so the existing saved-request mechanism restored a nonexistent destination. Add `HomeController` and permit GET `/` to redirect to the public catalog. Preserve the default success URL and legitimate saved requests, CSRF and all protected-route role restrictions. Seven new integration cases, 1,728 local tests, local browser checks and public regression checks passed. CI #57 passed at `0323f4e`. Swagger/OpenAPI GET endpoints are publicly permitted by the existing configuration, not authenticated-only; protected operations remain authorized separately.

### C.6d.5b–6 — Idle-wake evidence and feasibility closure (2026-12-29)

The developer measured a natural idle-wake cycle using five warm catalog requests, approximately 25 minutes of inactivity, one cold request and five subsequent warm requests. All eleven returned HTTP 200. Mean warm latency was 527.51 ms before and 911.66 ms after recovery. The first request took 193.432226 seconds, with 193.424084 seconds to first byte. Runtime logs confirmed a fresh Spring Boot startup (142.999 seconds, JVM process runtime 153.731 seconds), database connectivity and seven validated migrations at V7. No manual restart or retry was needed. Neon compute suspension itself was not independently verified. These measurements do not establish peak resource use, sustained-load performance or a performance improvement.

Accept the free-tier startup limitation for feasibility; document it to users. Design fine accrual and reservation expiry with persistent coordination, missed-period recovery and idempotency, and enforce deadlines in transactional business operations regardless of scheduler execution. Do not rely on an always-running free host or artificial keep-alive traffic. The exact scheduler implementation and ADR-003 remain Phase E work.

[Java CI #55](https://github.com/LeoBrcina/library-lending-system/actions/runs/51970281712) at `9b64956`, [Java CI #56](https://github.com/LeoBrcina/library-lending-system/actions/runs/52110041650) at `adfc52b` and [Java CI #57](https://github.com/LeoBrcina/library-lending-system/actions/runs/52569518392) at `0323f4e` passed. C.6 hosting feasibility is closed in scope. Final deployment acceptance and compliant deployed real AI remain mandatory outstanding requirements; public stub operation is not live AI. Retain the zero-expenditure constraint and seek a compliant provider or professor clarification rather than bypassing terms or enabling billing.

### Next development work

- Carry forward final deployment acceptance and the unresolved public real-AI requirement.
- C.4 shared REST pagination and sorting is verified. Proceed to D.1 circulation transaction and lock-order design.
- Begin Phase D with D.1 transaction and lock-order design, then D.2 checkout and D.3 waiting reservations. Bring E.1/E.2 fine reconciliation forward before final D.4 return verification; retain stable roadmap step IDs and focused concurrency tests.
- Extend member-facing functionality, reservations and renewals incrementally, applying localization and authorization as each workflow is introduced.
- Implement reliable scheduled processing and prepare ADR-003 when the scheduling design is established.
- Resolve public live-AI deployment eligibility without enabling billing or bypassing provider terms.
- Complete remaining M2 Figma and prototype PDF acceptance checks.
- Keep README, decision register and AI usage log synchronized with verified implementation.

## 9. Change management

Record new decisions when they affect the architecture, business rules or implementation approach. Keep the corresponding documentation synchronized with the code.

Verify implemented behavior before marking a requirement complete. Use focused commits for reviewed changes.

## C.4 — Shared REST pagination and sorting (2026-12-30)

### Pagination architecture

Reuse `PaginationSupport`, `PaginationCriteria` and `PageResponse`
rather than duplicating validation and mapping in each controller.
Keep business ordering and authorization in the service layer.
Return named immutable REST response DTOs rather than serializing
JPA entities or Spring Data Page implementation details.

Use zero-based pages, default size 10, maximum size 100 and validate
offset multiplication using a wider numeric type. Reject offsets
outside the supported integer range. Preserve scoped totals for
out-of-range pages.

Catalog title and physical-copy collections support allowlisted
sorting. Add ID ascending as a deterministic tie-breaker when
the primary field is not ID. Physical copies default to inventoryCode
ascending and permit id, inventoryCode, copyCondition, status and
acquiredAt. Native PostgreSQL null ordering is retained.

Member purchase-suggestion history uses submittedAt DESC, id DESC
and remains scoped to the enabled authenticated member.

The staff acquisition queue uses submittedAt ASC, id ASC and
includes only pending suggestions in both content and total counts.
Retain existing member fetching and active persisted-role validation.

AI analysis history uses createdAt DESC, id DESC, includes all
processing statuses and is scoped to an existing parent suggestion.
Reuse the existing recommendation and provenance mapping. Reading
history never executes a provider request.

The four previously array-based operational collections intentionally
adopt the standard seven-property page envelope. Category reference
data remains an array. Existing individual-resource, write and MVC
contracts are preserved. No compatibility endpoint or new API
version is introduced during this development phase.

Offset pagination does not guarantee snapshot consistency across
separate requests when the underlying collection changes.

### Maintenance-release locking correction

The C.4c.1 full-file replacement unintentionally changed the parent
lookup in `BookCopyServiceImpl.releaseFromMaintenance()` from
`findTitle` to `findTitleForUpdate`.

Restore the original lookup in the separate commit `817fec7`.
The copy-level pessimistic lock remains unchanged. This restores
the previously implemented behavior rather than claiming that the
original locking strategy has been proven sufficient for concurrent
circulation.

Reassess parent-title, copy, member and circulation locking together
during D.1. Avoid introducing unrelated transactional changes in
pagination increments.

### Verification and coverage policy

The developer confirmed successful local automated regression and
manual smoke verification. All C.4 implementation and correction
CI runs #59-69 passed. The expected cumulative automated test
baseline is 1,957.

Measured Phase C service line coverage is 1,870/1,914 (97.70%).
Application line coverage is 3,684/3,850 (95.69%). Service branch
coverage is 634/718 (88.30%). The aggregate service coverage gate
remains 80%.

Refresh the committed JaCoCo evidence at major checkpoints.
Use comprehensive automated regression tests and representative
manual smoke tests for bounded increments. Perform broader
end-to-end verification for new circulation workflows, deployment
acceptance and final milestone evidence.

### Phase C closure

C.1-C.6 engineering foundations are verified. This does not mean
the full course project is complete.

Proceed to D.1 transaction and lock-order design, followed by
incremental circulation implementation. Fines, reliable scheduled
processing, full internationalization, final prototype acceptance,
performance evidence and final public deployment acceptance remain
pending. Public live-AI deployment eligibility remains unresolved.
