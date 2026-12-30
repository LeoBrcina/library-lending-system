# AI Usage Log

**Project:** P03 Library Lending System  
**Course:** Rapid Development of Java Applications Using Programming Frameworks (2026/27)  
**Started:** 2026-10-29  
**Last updated:** 2026-12-25

## M1 — Planning and project setup

### AI-001 — Interpret P03 requirements and plan milestones

- **Date:** M1 planning phase (documented on 2026-10-29).
- **Task:** Review the professor's P03 requirements and plan the Spring Boot application and development milestones.
- **AI assistance:** Helped break down the required domain, persistence, security, web interface, REST API, AI integration, testing and deployment work into manageable steps.
- **Developer work:** Selected the public-library domain, hybrid librarian-managed checkout and return, member dashboard and incremental development workflow. The professor's assignment was established as the primary authority.
- **Changes and decisions:** Physical checkout and return were assigned to librarians rather than implementing unrestricted self-service borrowing. Work was divided into small steps with verification before committing.
- **Verification:** The planned scope and milestone sequence were reviewed. No separate professor sign-off was independently verified.
- **Files:** `docs/decisions.md`, `docs/adr/001-persistence-model.md`.

### AI-002 — Define business rules and ER diagram

- **Date:** M1 design phase (documented on 2026-10-29).
- **Task:** Design the library data model and borrowing rules.
- **AI assistance:** Suggested database relationships, fields and constraints for the 12-table model. Explained the book title/copy distinction, association entities, optional relationships, reservation allocation and daily fine records.
- **Developer work:** Chose the 21-day loan period, two 14-day renewals, five-loan limit, €0.20 daily fine, three-day reservation pickup deadline and policy that outstanding fines do not independently prevent borrowing. Created and arranged the ER diagram manually in draw.io.
- **Changes and decisions:** Issuing and returning librarians were recorded separately. The diagram was kept at a reasonable level of detail rather than adding unnecessary entities or polishing its appearance further.
- **Verification:** The ER diagram was reviewed using screenshots. The `.drawio` source and PDF export were committed. No database migration had been implemented at this stage.
- **Files:** `docs/diagrams/LibraryLendingSystem_ERD.drawio` and its PDF export.

### AI-003 — Write ADR-001

- **Date:** 2026-10-29.
- **Task:** Prepare the persistence architecture decision record.
- **AI assistance:** Drafted the ADR covering PostgreSQL, Spring Data JPA, Flyway, transaction boundaries, reservation handling, fine idempotency, deletion policies and fetching strategies.
- **Developer work:** Reviewed the draft, requested a second check against the project specification, accepted the corrected version and committed it.
- **Changes and decisions:** Clarified overdue date boundaries, database constraints, concurrency risks and the planned N+1 investigation.
- **Verification:** Commit `3d547a6` added the ADR. This confirmed the document was committed, not that the planned functionality was implemented.
- **Files:** `docs/adr/001-persistence-model.md`.

### AI-004 — Organize GitHub repository

- **Date:** 2026-10-29.
- **Task:** Establish the repository structure and initial Git history.
- **AI assistance:** Suggested documentation directories, `.gitignore` practices and small commits for individual changes.
- **Developer work:** Created `LeoBrcina/library-lending-system`, configured Git, connected the remote repository and pushed the initial commits.
- **Changes and decisions:** Chose descriptive commit messages without conventional prefixes. Documentation and implementation changes were committed separately.
- **Verification:** Git history and branch synchronization were inspected. The original logical commit sequence was preserved during a later history rewrite.
- **Files:** Git repository and project directory structure.

### AI-005 — Configure development environment

- **Date:** 2026-10-29.
- **Task:** Check Java, IntelliJ IDEA, Maven and Docker.
- **AI assistance:** Helped identify mismatched Java versions and recommended using JDK 25 and Maven Wrapper.
- **Developer work:** Installed Eclipse Temurin JDK 25.0.5 and IntelliJ IDEA 2026.2.3, configured the JDK, activated the educational license and started Docker Desktop.
- **Changes and decisions:** Kept older JDK installations and used Maven Wrapper instead of installing Maven globally.
- **Verification:** Java commands reported JDK 25.0.5, Maven Wrapper reported 3.10.0 and Docker Engine was running.
- **Files:** Local development environment.

### AI-006 — Generate Spring Boot project

- **Date:** 2026-10-29.
- **Task:** Generate the application foundation using Spring Boot 4.1.2 and Java 25.
- **AI assistance:** Helped select Spring Web MVC, Thymeleaf, Spring Data JPA, PostgreSQL Driver, Flyway and Validation. Reviewed the generated project structure and Maven configuration.
- **Developer work:** Generated the application through IntelliJ and kept the existing repository and documentation directories.
- **Changes and decisions:** Corrected the project destination to avoid creating a nested repository. Used the generated Maven Wrapper.
- **Verification:** `./mvnw --version` confirmed Maven 3.10.0 and Java 25.0.5. `./mvnw -DskipTests package` returned `BUILD SUCCESS`. Tests were skipped.
- **Files:** `pom.xml`, Maven Wrapper files, Spring Boot application class and generated test class.
- **Git commit:** `3612469`.

### AI-007 — Configure PostgreSQL with Docker Compose

- **Date:** 2026-10-29.
- **Task:** Configure a PostgreSQL development database.
- **AI assistance:** Suggested PostgreSQL 17, Docker Compose, a persistent named volume, health check, local port binding and environment-based credentials.
- **Developer work:** Created `compose.yaml`, `.env.example`, local `.env` and Git ignore rules. Started the container and tested the connection.
- **Changes and decisions:** Bound PostgreSQL to `127.0.0.1:5433`. A real password was initially placed in `.env.example`.
- **Verification:** Docker Compose validation passed, the container reported healthy and PostgreSQL returned the expected database, user and version 17.11.
- **Files:** `compose.yaml`, `.env.example`, `.gitignore`.
- **Git commit:** `0001f35` after the history rewrite.

### AI-008 — Connect Spring Boot to PostgreSQL

- **Date:** 2026-10-29.
- **Task:** Configure database connectivity and verify application startup.
- **AI assistance:** Suggested environment-based datasource properties, Hibernate schema validation, disabling Open Session in View and enabling Flyway.
- **Developer work:** Updated `application.properties`, configured the local `DB_PASSWORD` variable and launched the application from Git Bash and IntelliJ.
- **Changes and decisions:** Kept the database password outside tracked files and stored the IntelliJ runtime configuration locally.
- **Verification:** Startup logs showed successful HikariCP connections, Flyway initialization, Hibernate initialization and Tomcat on port 8080. `curl` returned HTTP 404 at `/`, expected because no homepage had been implemented.
- **Files:** `src/main/resources/application.properties`.
- **Git commit:** `77fbe5a`.

### AI-009 — Create decision register and AI usage log

- **Date:** 2026-10-29.
- **Task:** Record accepted project decisions and previous development work.
- **AI assistance:** Prepared initial Markdown drafts from the requirements, agreed architecture and available verification evidence.
- **Developer work:** Reviewed both drafts, requested simpler writing and removed unnecessary prompt examples before committing them.
- **Changes and decisions:** Kept the documents focused on decisions, development contributions and verifiable results.
- **Verification:** Both files were committed to GitHub.
- **Files:** `docs/decisions.md`, `docs/ai-usage.md`.
- **Git commits:** `bdc2cbc`, `a93be36`.

### AI-010 — Select AI provider

- **Date:** 2026-10-29.
- **Task:** Compare suitable AI providers for classifying purchase suggestions and identifying possible duplicate book titles.
- **AI assistance:** Compared Google Gemini, OpenAI, Anthropic and other approaches against the P03 requirements.
- **Developer work:** Requested an additional comparison with the professor's assignment and selected Google Gemini as the provider.
- **Changes and decisions:** Chose a lightweight structured-output workflow instead of training a custom model. The application will supply valid categories and existing catalog candidates to the provider. Gemini 2.5 Flash-Lite is the provisional model.
- **Verification:** Provider selection was recorded. No live Gemini API requests, model evaluations or quota tests have been completed.
- **Files:** `docs/decisions.md`; ADR-002 planned.

### AI-011 — Select hosting and managed database

- **Date:** 2026-10-29.
- **Task:** Choose a deployment approach that meets the course requirements without project expenses.
- **AI assistance:** Compared hosting options and examined the professor's deployment recommendations, including limitations of sleeping free instances.
- **Developer work:** Established a €0 budget with no payment card and accepted Render Free and Neon Free.
- **Changes and decisions:** Planned Docker-based deployment to Render with PostgreSQL hosted by Neon. Proposed a short demonstration interval for scheduled jobs without changing calendar-day fine calculations.
- **Verification:** Hosting choices were recorded. Neither service has been deployed or tested. Reliable execution of scheduled jobs during Render sleep remains unresolved.
- **Files:** `docs/decisions.md`; deployment configuration planned.

### AI-012 — Prepare M1 Figma wireframes

- **Date:** 2026-10-29 to 2026-10-30.
- **Task:** Prepare low-fidelity screens for the library system.
- **AI assistance:** Helped interpret the Figma requirements, reduce the screen inventory and write a prompt for Figma AI Agent. Reviewed screenshots of the generated designs.
- **Developer work:** Activated Figma Education, created the design file and its pages, ran the generation prompt, inspected the editable elements and exported the wireframes as PDFs.
- **Changes and decisions:** Reduced the initial scope to 11 main layouts and three state variations. Kept the designs grayscale and reserved components and high-fidelity screens for M2.
- **Verification:** Screenshots showed the main layouts, state variations and editable Figma layers. Four exported PDF files are present in the GitHub repository. Full PDF content and public-link accessibility were not reverified during this update.
- **Files:** Figma prototype and `docs/wireframes-m1/`.
- **Figma link:** https://www.figma.com/design/PiQSnO17vQGKHeqz3ktlb1/P03-Library-Lending-System---UI-UX-Prototype

## M2 — Database migrations

### AI-013 — Implement initial Flyway schema

- **Date:** 2026-11-05.
- **Task:** Convert the approved ER diagram into an initial PostgreSQL migration.
- **AI assistance:** Drafted `V1__create_library_schema.sql` for the 12 application tables and reviewed its constraints and relationships.
- **Developer work:** Created the file in IntelliJ, applied it through Spring Boot and checked the database with PostgreSQL commands. Requested a second review before committing.
- **Changes and decisions:** Corrected `ReturbedById` to `ReturnedById` and `FullfilledAt` to `FulfilledAt` in the SQL. Kept the manually prepared M1 ERD unchanged. Deferred additional reservation safeguards to V2.
- **Verification:** Flyway applied V1 successfully. PostgreSQL showed 12 application tables and `flyway_schema_history`. The primary-category, active-loan and daily-fine uniqueness indexes were confirmed. JPA entities had not been created.
- **Files:** `src/main/resources/db/migration/V1__create_library_schema.sql`.
- **Git commit:** `8ec9550`.

### AI-014 — Strengthen database integrity

- **Date:** 2026-11-05.
- **Task:** Review the initial database and implement additional reservation and return constraints.
- **AI assistance:** Identified missing safeguards and prepared `V2__strengthen_reservation_constraints.sql`. Added status checks, timestamp consistency, partial unique indexes, a composite copy/title foreign key and a loan-return consistency check. Prepared six SQL integrity tests.
- **Developer work:** Requested a full architectural review before implementation, applied V2, inspected the database constraints and ran the tests.
- **Changes and decisions:** Retained historical reservation information while preventing duplicate active allocations. Kept FIFO allocation, renewal eligibility and other cross-record rules in the planned Java service layer.
- **Verification:** Flyway applied V2 successfully. PostgreSQL schema inspection showed the expected constraints. The developer reported all six negative integrity tests passing; the individual test-output transcript was not provided.
- **Files:** `src/main/resources/db/migration/V2__strengthen_reservation_constraints.sql`.
- **Remaining work:** Transactional services and automated concurrency tests.

### AI-015 — Seed application reference data

- **Date:** 2026-11-05.
- **Task:** Add the initial user roles and library subject categories.
- **AI assistance:** Proposed a Flyway migration containing permanent reference data, with demonstration data kept separate.
- **Developer work:** Approved the category list, created V3, ran Spring Boot and verified the inserted records directly in PostgreSQL.
- **Changes and decisions:** Inserted three roles and ten categories. No users, passwords, loans or time-dependent demonstration records were included.
- **Verification:** Flyway history showed versions 1, 2 and 3 applied successfully. PostgreSQL queries confirmed all three roles, ten categories and matching record counts. V3 was committed to GitHub.
- **Files:** `src/main/resources/db/migration/V3__seed_reference_data.sql`.

## M2 — Catalog persistence and continuous integration

### AI-016 — Implement catalog JPA entities

- **Date:** 2026-11-05 to 2026-11-06.
- **Task:** Map the initial catalog portion of the PostgreSQL schema to Java entities.
- **AI assistance:** Proposed and reviewed JPA mappings for book titles, physical copies, categories and the attributed book-category association. Explained lazy relationships, composite keys, `@MapsId`, entity lifecycle callbacks and parent-child association management.
- **Developer work:** Created the Java classes in IntelliJ, checked compilation and application startup, reviewed the persistence design and committed the implemented entities.
- **Changes and decisions:** Implemented `BookTitle`, `BookCopy`, `Category`, `BookCategory` and `BookCategoryId`. Used an explicit association entity for the attributed many-to-many relationship. Kept entity mappings aligned with the existing Flyway schema rather than changing applied migrations.
- **Verification:** Maven compilation and Spring Boot startup were reported successful. Subsequent repository integration tests verified persistence and relationships against PostgreSQL.
- **Files:** `src/main/java/hr/algebra/librarylendingsystem/domain/`.
- **Remaining work:** Map the other eight application tables and implement service-level business operations.

### AI-017 — Add catalog repositories and integration tests

- **Date:** 2026-11-06.
- **Task:** Implement catalog repositories and verify persistence against PostgreSQL.
- **AI assistance:** Proposed four Spring Data JPA repository interfaces and three integration tests. Helped diagnose a missing `DB_PASSWORD` environment variable in IntelliJ JUnit configurations and explained how to supply it securely in Git Bash.
- **Developer work:** Created the repository interfaces and integration test class, configured database credentials locally, ran the individual tests, ran the full Maven test suite and corrected the IntelliJ Run All Tests configuration.
- **Changes and decisions:** Kept tests transactional and used unique inventory codes for test data. Tested book title/copy persistence, attributed category associations and rejection of two primary categories for one title.
- **Verification:** All three catalog integration tests passed. The full four-test suite also passed through Maven and IntelliJ. The third test confirmed that PostgreSQL rejects a second primary category for the same title.
- **Files:** `src/main/java/hr/algebra/librarylendingsystem/repository/`, `src/test/java/hr/algebra/librarylendingsystem/CatalogRepositoryIntegrationTests.java`.
- **Remaining work:** Add service unit tests, MVC tests, `@DataJpaTest` coverage, Testcontainers integration tests and JaCoCo service coverage as development progresses.

### AI-018 — Configure GitHub Actions continuous integration

- **Date:** 2026-11-06.
- **Task:** Implement automated build and test verification for the Spring Boot application.
- **AI assistance:** Reviewed the professor's engineering and milestone requirements, inspected the committed Maven and datasource configuration and prepared a GitHub Actions workflow. Explained PostgreSQL service containers, Java setup, environment variables, Maven verification and CI status badges.
- **Developer work:** Created `.github/workflows/ci.yml` locally in IntelliJ, committed and pushed the workflow, inspected the GitHub Actions execution and reported the result.
- **Changes and decisions:** Configured the workflow to run on pushes and pull requests using Ubuntu, Eclipse Temurin Java 25 and PostgreSQL 17. The workflow supplies isolated test database credentials and overrides the local datasource URL to use port 5432. GitHub Actions permissions are limited to repository read access.
- **Verification:** The developer reported that the GitHub Actions job completed with `BUILD SUCCESS` and all four tests passing. The workflow configuration was subsequently inspected in the committed GitHub repository.
- **Files:** `.github/workflows/ci.yml`.
- **Remaining work:** Extend automated verification as more test categories are implemented. The CI badge is now present in the README.

## M2 — High-fidelity Figma design and prototype

### AI-019 — Build reusable Figma components

- **Date:** M2 design phase, reviewed by 2026-11-09.
- **Task:** Create a reusable component library for the Spring MVC application designs.
- **AI assistance:** Prepared Figma Design AI prompts for reusable buttons, inputs, selects, status badges, alerts, navigation items, catalog rows and category badges. Explained the difference between reusable Figma components and decorative groups.
- **Developer work:** Ran the prompts in Figma, reviewed the generated component library and retained the approved design system.
- **Changes and decisions:** Established forest green, warm ivory and muted gold as the principal colors. Reused Inter typography, spacing conventions and native component variants. Preserved the M1 wireframes on a separate page.
- **Verification:** The Figma component structure was inspected through the connected Figma API. Eight native component sets and 36 component variants were identified. All 36 variants had Auto Layout configured at the time of inspection.
- **Files:** Figma page `02 - Components`.
- **Limitations:** Component design verification does not establish that the corresponding HTML and CSS components have been implemented.

### AI-020 — Generate and review high-fidelity desktop screens

- **Date:** M2 design phase, reviewed by 2026-11-09.
- **Task:** Prepare the required high-fidelity librarian screens and application state variations.
- **AI assistance:** Developed sequential Figma Design AI prompts for catalog management, title editing, physical-copy details, empty results, validation errors and AI-assisted purchase suggestion review. Reviewed the generated results and recommended refinements.
- **Developer work:** Executed the prompts in Figma, checked their visual consistency and accepted the completed screens.
- **Changes and decisions:** Kept title metadata separate from physical-copy inventory. Preserved entered form values in the validation-error design. Designed the AI purchase-suggestion screen so Gemini recommendations are advisory and the librarian controls category overrides and acquisition decisions.
- **Verification:** Six desktop frames, each 1440px wide, were confirmed through Figma metadata and screenshots. The AI-assisted review frame included 17 component instances. The other approved screens were retained.
- **Files:** Figma page `03 - High-Fidelity Screens`.
- **Limitations:** The designs contain illustrative catalog and Gemini data. They do not demonstrate working persistence, validation or AI integration.

### AI-021 — Create and verify responsive mobile screens

- **Date:** 2026-11-09.
- **Task:** Adapt the approved book catalog and edit form to 390px mobile layouts.
- **AI assistance:** Prepared a Figma Design AI prompt specifying mobile navigation, stacked catalog cards, single-column form controls, category selection, responsive spacing and accessibility considerations.
- **Developer work:** Ran the prompt in the existing Figma design conversation and reviewed the generated mobile screens.
- **Changes and decisions:** Replaced the desktop sidebar with a compact mobile header. Represented catalog rows as vertically stacked cards while preserving physical-copy availability information. Kept all required form fields and primary-category selection controls.
- **Verification:** Both mobile frames were found within the `Mobile responsive variants · 390px` section. Their widths were confirmed as 390px. The catalog frame contained 23 component instances and 61 Auto Layout containers. The edit form contained 12 component instances and 60 Auto Layout containers. No text layers below 12px were found during the inspection.
- **Files:** Figma frames `Book Catalog — Mobile 390` and `Edit Book Title — Mobile 390`.
- **Limitations:** Browser reflow and mobile interaction behavior remain to be tested in the implemented application.

### AI-022 — Connect and test the clickable Figma prototype

- **Date:** 2026-11-09.
- **Task:** Create an interactive librarian catalog-management flow using the approved desktop designs.
- **AI assistance:** Prepared an interaction plan and attempted a Figma Design AI prompt. When the Figma agent reported that it could not create native prototype connections, provided step-by-step instructions for using Figma's Prototype tab manually.
- **Developer work:** Created the prototype connections in Figma and tested the navigation in presentation mode.
- **Changes and decisions:** Used existing frames instead of generating replacement screens. The main flow connects Book Catalog, Book Title Details and Edit Book Title. Save returns to the title details screen with a displayed success notification. Cancel and breadcrumb navigation were also planned and connected as part of the tested workflow.
- **Verification:** The developer reported that the prototype interactions worked correctly. Native Figma navigation demonstrates the intended workflow without saving records to a database.
- **Files:** Figma page `03 - High-Fidelity Screens`.
- **Limitations:** The static prototype does not execute server-side validation or persist data. No automated Figma interaction test was performed.

### AI-023 — Audit design contrast and prepare the rationale

- **Date:** 2026-11-09.
- **Task:** Review Figma color contrast and document the UI/UX design decisions.
- **AI assistance:** Used read-only Figma inspection to extract text and background colors, inspected relevant component styles and calculated WCAG contrast ratios using relative luminance. Drafted the design rationale.
- **Developer work:** Requested numerical evidence rather than a visual estimate, reviewed the findings and created `docs/design-rationale.md` locally.
- **Changes and decisions:** Kept the established design palette while documenting restrictions on low-contrast decorative colors. Distinguished Figma contrast measurements from complete accessibility conformance.
- **Verification:** All 20 distinct text/background combinations extracted from eight high-fidelity frames met the 4.5:1 normal-text contrast threshold. The standard input border measured approximately 3.64:1 against white, and the primary focus outline measured approximately 4.77:1 against white.
- **Files:** `docs/design-rationale.md` and the Figma component library.
- **Limitations:** Some subtle borders, pale focus halos and gold accents fall below 3:1 against light backgrounds and must not be the sole meaningful interface indicators. Keyboard navigation, screen-reader behavior and browser-rendered accessibility remain untested.

### AI-024 — Export prototype PDF and update documentation

- **Date:** 2026-11-09.
- **Task:** Prepare the M2 high-fidelity prototype export and update repository documentation.
- **AI assistance:** Explained Figma's multipage PDF export process, identified the risk of omitting mobile frames nested in a section, reviewed screenshots of the exported mobile pages and prepared updated README and AI usage documentation.
- **Developer work:** Exported the Figma designs, confirmed that the resulting PDF contained eight pages and provided screenshots showing the two mobile frames as the final pages. Prepared the prototype PDF and design rationale for inclusion in the project documentation.
- **Changes and decisions:** Kept the four M1 wireframe PDFs separate from the M2 prototype PDF. Planned `docs/prototype.pdf` as the combined high-fidelity export, with the README linking to both the prototype and design rationale.
- **Verification:** The developer confirmed an eight-page PDF. Screenshots of the final two pages were inspected and showed the complete mobile catalog and edit form. The PDF file itself was not independently opened and inspected during this review.
- **Files:** `docs/prototype.pdf`, `README.md`, `docs/ai-usage.md`.
- **Remaining work:** Save and review the updated documentation, verify Figma sharing permissions, commit and push the files, then confirm their presence on GitHub.

## M2 — Book Title management and Book Copy validation

### AI-025 — Implement Book Title details, editing and navigation

- **Date:** 2026-11-11 to 2026-11-12.
- **Task:** Complete Book Title details and editing workflows, connect the catalog management screens and add automated MVC tests.
- **AI assistance:** Proposed the Details and Edit controller endpoints, Thymeleaf templates, validation handling, redirects and navigation links. Prepared MVC tests for book details, missing titles, edit-form prepopulation, successful updates and rejected submissions. Helped refine the action-button spacing.
- **Developer work:** Implemented the changes locally, tested Book Title details and editing through the browser, checked optional metadata and inactive titles, verified responsive layouts and corrected the details-page action buttons. Ran the Maven test suite, reviewed the results and committed the completed implementation.
- **Changes and decisions:** Reused `BookTitleForm` and `BookTitleCommand` for Create and Edit. Kept business rules in the service layer. Updated Create to redirect to the newly created title's details page. Added catalog navigation, Edit actions and success messages. Preserved existing title status during metadata editing.
- **Verification:** The developer reported all manual workflow checks passing and 42 automated tests passing after completing the Book Title management implementation. The final commit was inspected on GitHub and contained the controller, templates, CSS and MVC test changes. The reported local test results were not independently executed by the AI.
- **Files:** `BookTitleManagementController.java`, `BookTitleManagementControllerTests.java`, `templates/catalog/list.html`, `templates/catalog/details.html`, `templates/catalog/edit.html`, `static/css/library.css` and `static/css/book-title-details.css`.
- **Git commit:** `9990882` (`implement and test book title details and editing`).
- **Remaining work:** Implement physical-copy management, circulation workflows, authorization and related integration tests.

### AI-026 — Define and validate Book Copy conditions and statuses

- **Date:** 2026-11-12.
- **Task:** Establish accepted physical-copy conditions and circulation statuses as the first checkpoint of Book Copy management.
- **AI assistance:** Reviewed the existing `BookCopy` entity, repository, Flyway schema and decision register. Proposed five physical conditions and five circulation statuses, explained their separation and prepared Java enums, entity validation and focused unit tests.
- **Developer work:** Reviewed and accepted the proposed values, implemented the Java classes and validation changes, ran the focused tests and executed the full Maven verification. Confirmed that all 51 tests passed.
- **Changes and decisions:** Accepted `NEW`, `GOOD`, `FAIR`, `POOR` and `DAMAGED` as physical conditions. Accepted `AVAILABLE`, `ON_LOAN`, `ON_HOLD`, `MAINTENANCE` and `WITHDRAWN` as circulation statuses. Retained string-based JPA fields and existing database columns to avoid unnecessary changes to working catalog queries and integration tests. Added inventory-code normalization and validation.
- **Verification:** Nine new unit tests covered supported and unsupported condition/status values, missing values, inventory-code validation, normalization and setter behavior. The developer reported all 51 tests passing with `./mvnw verify`. No database migration or new database constraint was applied.
- **Files:** `src/main/java/hr/algebra/librarylendingsystem/domain/BookCopy.java`, `src/main/java/hr/algebra/librarylendingsystem/domain/BookCopyCondition.java`, `src/main/java/hr/algebra/librarylendingsystem/domain/BookCopyStatus.java` and `src/test/java/hr/algebra/librarylendingsystem/BookCopyValidationTests.java`.
- **Remaining work:** Complete circulation-aware status transitions and database allowed-value constraints.
- **Git status:** Step 19.1A was locally verified at this checkpoint; it was subsequently included in the committed Book Copy service work.

### AI-027 — Implement Book Copy service and integration tests

- **Date:** 2026-11-12.
- **Task:** Implement the physical-copy service for creation, retrieval, metadata updates, withdrawal, safe deletion and maintenance release.
- **AI assistance:** Prepared service interfaces, DTOs, exceptions, repository queries and integration tests. Reviewed the inventory rules and identified an inconsistency in handling copies with `POOR` condition.
- **Developer work:** Implemented the service classes and tests in IntelliJ, corrected the `DuplicateInventoryCodeException` filename, fixed the `POOR` condition behavior and ran Maven verification after each development step.
- **Changes and decisions:** Kept inventory updates separate from loan and reservation operations. Added validation for inventory codes, restrictions on protected circulation statuses, historical-reference checks and pessimistic locking for administrative operations. Maintenance release requires an eligible condition and checks for active loans, allocated reservations and waiting reservations.
- **Verification:** Seven creation/retrieval tests, eight update tests, ten lifecycle tests and nine maintenance tests were added. The developer reported 85 passing tests after Step 19.1E, followed by successful regression verification of the corrected `POOR` behavior. The completed service checkpoint was committed and pushed, and the developer reported passing CI.
- **Files:** `BookCopyService.java`, `BookCopyServiceImpl.java`, `BookCopyCommand.java`, `BookCopyDetails.java`, `BookCopyRepository.java`, `BookCopyNotFoundException.java`, `InvalidBookCopyException.java`, `DuplicateInventoryCodeException.java`, `BookCopyServiceIntegrationTests.java`, `BookCopyUpdateIntegrationTests.java`, `BookCopyLifecycleIntegrationTests.java` and `BookCopyMaintenanceIntegrationTests.java`.
- **Remaining work:** Implement full circulation-aware transitions, concurrency tests and the other application workflows.
- **Git commit:** `e3fc57a` (`implement and test physical book copy management service`).

### AI-028 — Implement Physical Copy management screens and actions

- **Date:** 2026-11-12 to 2026-11-13.
- **Task:** Complete librarian-facing Physical Copy management with inventory listing, creation, editing, maintenance release, withdrawal and safe deletion.
- **AI assistance:** Proposed the Spring MVC controller endpoints, Thymeleaf forms, inventory table, confirmation screens and associated MVC and integration tests. Helped identify and correct future acquisition-date acceptance, duplicate field-error messages and the visual appearance of the Delete action.
- **Developer work:** Implemented the changes in IntelliJ, reviewed the application against the approved Figma design, disabled Dark Reader for the local application after identifying its CSS overrides and verified the actual color palette. Tested the inventory workflow in the browser, including validation, restricted actions, confirmation pages and mobile scrolling. Ran the Maven test suite repeatedly, committed and pushed the completed inventory-management work.
- **Changes and decisions:** Reused Book Copy service operations and DTOs instead of putting business rules in controllers. Kept creation and editing separate from circulation. Made acquisition dates optional but not future-dated. Added confirmation pages for withdrawal and deletion and POST endpoints for state changes. Kept the horizontally scrollable mobile inventory table instead of adding separate cards. Used neutral styling for Edit and Withdraw, green for Release and red for Delete.
- **Verification:** The developer reported successful automated tests and manual checks for inventory listing, Add, Edit, Release, Withdraw and Delete. Manual checks included status changes, inventory counts, error feedback, cancellation, protected statuses and responsive layout. The developer confirmed that the final red Delete button styling was corrected and that the full test suite passed. The completed implementation was pushed, and GitHub Actions passed as reported by the developer.
- **Limitations:** A read-only join between `BookCopies` and `Loans` returned no rows in the local development database. Therefore, deletion rejection due specifically to existing loan history was not demonstrated manually. Service integration tests cover historical-reference restrictions. Concurrent circulation operations and authorization remain future work.
- **Files:** `BookCopyManagementController.java`, `BookCopyForm.java`, `BookCopyService.java`, `BookCopyServiceImpl.java`, `BookTitleManagementController.java`, `BookTitleManagementControllerTests.java`, `BookCopyManagementControllerTests.java`, `BookCopyEditControllerTests.java`, `BookCopyReleaseControllerTests.java`, `BookCopyWithdrawControllerTests.java`, `BookCopyDeleteControllerTests.java`, `BookCopyAcquisitionDateIntegrationTests.java`, `BookCopyLookupIntegrationTests.java`, `templates/catalog/details.html`, `templates/catalog/copies/create.html`, `templates/catalog/copies/edit.html`, `templates/catalog/copies/withdraw.html`, `templates/catalog/copies/delete.html`, `static/css/book-copy-list.css` and `static/css/book-copy-actions.css`.
- **Git commit:** `93d529d` (`complete and document physical copy management`).
- **Remaining work:** Review the completed parent-child CRUD workflows against the professor's M2 requirements.

## M2 — Remaining persistence mappings

### AI-029 — Implement User and Role persistence

- **Date:** 2026-11-13.
- **Task:** Implement the remaining user and role JPA mappings, repositories and persistence integration tests.
- **AI assistance:** Reviewed the existing `AppUsers`, `Roles` and `UserRoles` tables and proposed the `AppUser` and `Role` entities, repository methods and integration tests. Explained case-insensitive email uniqueness, lazy role associations and loading roles for future authentication.
- **Developer work:** Implemented the entities, repositories and tests in IntelliJ. Reviewed the mappings against the existing Flyway schema, ran Maven verification and committed the completed step.
- **Changes and decisions:** Used a many-to-many relationship through the existing `UserRoles` table without creating an unnecessary association entity. Normalized user emails to lowercase and used an entity graph to retrieve users together with their roles when required.
- **Verification:** Eight repository integration tests passed, covering user persistence, email lookup, duplicate email rejection, seeded roles, multiple role assignments, association removal and entity-graph loading. The developer reported successful local verification and GitHub Actions passed after the commit was pushed.
- **Files:** `AppUser.java`, `Role.java`, `AppUserRepository.java`, `RoleRepository.java`, `AppUserRepositoryIntegrationTests.java`.
- **Git commit:** `9838fdd` (`implement and test user and role persistence`).
- **Remaining work:** Implement authentication, password hashing, authorization and account management services.

### AI-030 — Implement circulation persistence mappings

- **Date:** 2026-11-13.
- **Task:** Implement JPA mappings and repositories for reservations, loans and daily fine accruals.
- **AI assistance:** Reviewed the existing database schema and constraints, prepared entity mappings and repository methods, and proposed integration tests for persistence, uniqueness constraints and optimistic locking. Discussed the difference between database integrity and future transactional circulation operations.
- **Developer work:** Implemented the classes and tests in IntelliJ, ran the full Maven verification and committed the completed persistence step.
- **Changes and decisions:** Introduced `ReservationStatus`, `Reservation`, `Loan` and `FineAccrual`. Used lazy relationships, separate issuing and returning librarian references, `BigDecimal` for fine amounts and `@Version` for optimistic locking on loans. Preserved the existing Flyway schema.
- **Verification:** Nine integration tests passed, covering reservation persistence and FIFO ordering, duplicate active reservations, loan persistence, duplicate active loans, optimistic-lock version updates, stale-update rejection, fine accrual persistence and duplicate daily fine rejection. The developer reported successful local verification and GitHub Actions passed after the commit was pushed.
- **Files:** `ReservationStatus.java`, `Reservation.java`, `Loan.java`, `FineAccrual.java`, `ReservationRepository.java`, `LoanRepository.java`, `FineAccrualRepository.java`, `CirculationRepositoryIntegrationTests.java`.
- **Git commit:** `54775c2` (`implement and test circulation persistence mappings`).
- **Remaining work:** Implement checkout, return, renewal, reservation allocation, fine calculation and scheduled processing services.

### AI-031 — Implement Purchase Suggestion and AI Result persistence

- **Date:** 2026-11-14.
- **Task:** Complete the remaining JPA mappings and repositories for purchase suggestions and their associated AI analysis results.
- **AI assistance:** Reviewed the existing Flyway tables, entity conventions and repository implementations. Prepared `PurchaseSuggestion` and `AiSuggestionResult` entities, status enums, repository methods and eight PostgreSQL integration tests. Helped diagnose JSON mapping compatibility and a timestamp-precision test failure.
- **Developer work:** Implemented the classes in IntelliJ and ran Maven verification after each step. Reported that the initial Jackson `JsonNode` import could not be resolved. Requested a correction based on the project's actual dependencies and existing conventions. Implemented the revised JSONB mapping and repository tests, corrected the timestamp assertion and repeated full verification.
- **Changes and decisions:** Used `PurchaseSuggestionStatus` values `PENDING`, `APPROVED` and `REJECTED`, and `AiProcessingStatus` values `PENDING`, `COMPLETED` and `FAILED`. Retained optional reviewer information and separate AI processing status. Replaced the initial Jackson 2 `JsonNode` approach with `List<Map<String, Object>>` and Hibernate's `@JdbcTypeCode(SqlTypes.JSON)` for PostgreSQL JSONB columns. No new dependencies or Flyway migration were required.
- **Verification:** Eight integration tests were added for purchase suggestion persistence, member history, status filtering, librarian review information, pending AI results, JSONB serialization and retrieval, multiple analysis results and processing-status queries. The initial run had one failed assertion because PostgreSQL stored the review timestamp with microsecond precision. The test timestamp was truncated to microseconds, and the developer subsequently reported all 158 tests passing with `./mvnw clean verify`. The implementation was committed and pushed, and the developer reported that GitHub Actions passed.
- **Files:** `PurchaseSuggestion.java`, `PurchaseSuggestionStatus.java`, `AiSuggestionResult.java`, `AiProcessingStatus.java`, `PurchaseSuggestionRepository.java`, `AiSuggestionResultRepository.java`, `PurchaseSuggestionRepositoryIntegrationTests.java`.
- **Git commit:** `507ec60` (`implement and test purchase suggestion and AI result persistence`).
- **Remaining work:** Implement member submission, AI processing, librarian review, provider integration and deterministic AI stub tests.

## M2 — Book Title lifecycle completion

### AI-032 — Implement Book Title deletion and deactivation

- **Date:** 2026-11-14.
- **Task:** Complete the Book Title lifecycle operations and the remaining parent-child CRUD requirements for M2.
- **AI assistance:** Reviewed the existing Book Title and Physical Copy services, repositories, web controllers and tests. Prepared the deactivation and deletion workflows, repository checks, confirmation pages, MVC tests and PostgreSQL integration tests. Helped review the concurrency risk between creating a Physical Copy and deactivating its parent Book Title.
- **Developer work:** Implemented the service, repository, controller, template and test changes locally in IntelliJ. Ran Maven verification throughout the implementation, manually tested the title lifecycle operations and corrected issues found during review. Added the concurrency test, confirmed the final test suite passed and pushed the completed implementation.
- **Changes and decisions:** Deactivation preserves the title but is rejected when active loans, active reservations or copies in `ON_LOAN` or `ON_HOLD` status exist. Permanent deletion requires no physical copies and no reservation history. Deleting an eligible title removes its book-category associations while retaining shared category records. Deactivation and deletion use a pessimistic lock on the Book Title row. Physical Copy creation now locks the same parent row before checking whether the title is active.
- **Corrections:** During concurrency-test preparation, an initial proposal referenced an `existsPhysicalCopies` method on `BookCopyRepository` that was not present in the project. The implementation was corrected to use the existing `BookTitleRepository` query, and the revised test passed.
- **Verification:** The work added 23 automated tests, increasing the full suite from 158 to 181. The tests covered Book Title lifecycle restrictions, category preservation, MVC confirmation and POST workflows, and concurrent deactivation and copy creation. The developer reported that all manual tests passed, followed by a successful `./mvnw clean verify` with 181 tests passing. The implementation was pushed to GitHub, and the developer reported a successful CI run. The AI did not independently execute the local test suite.
- **Files:** `BookTitleService.java`, `BookTitleServiceImpl.java`, `BookTitleRepository.java`, `BookCopyServiceImpl.java`, `BookTitleManagementController.java`, Book Title lifecycle integration and MVC tests, the concurrency test, `templates/catalog/details.html`, `templates/catalog/deactivate.html`, `templates/catalog/delete.html` and related styling.
- **Git commit:** `2da618f` (`implement and test book title deletion and deactivation`).
- **Remaining work:** Complete the final M2 deliverable checks and documentation review. Authentication, circulation services and the remaining M3 and M4 features are not part of this implementation.

## M3 preparation — Authentication and registration

### AI-033 — Implement authentication and role-based catalog access

- **Date:** 2026-12-11.
- **Task:** Implement Spring Security authentication and HTTP authorization for the existing catalog.
- **AI assistance:** Reviewed the user and role mappings, security dependencies, MVC controllers and Thymeleaf templates. Prepared the password encoder, database-backed user details service, authentication provider, development account provisioning, login page, security filter chain and access-denied page. Added role-aware header, sidebar and catalog controls, and proposed automated tests.
- **Developer work:** Implemented the security changes locally, ran Maven verification after each increment and manually checked login, logout, CSRF protection, role restrictions and rendered catalog controls.
- **Changes and decisions:** Used BCrypt password hashing, form-based session authentication and CSRF protection. Public browsing remained available while catalog management required LIBRARIAN or ADMIN. Development accounts required explicit dev configuration and environment-supplied passwords.
- **Corrections:** Replaced the standalone Spring Security test dependency with the Spring Boot security test starter and corrected a MockMvc login redirect assertion during testing.
- **Verification:** The developer reported 226 passing tests at the end of the authentication-interface work and verified the expected 403 response for a MEMBER accessing protected pages. The implementation was committed and pushed as `a342e09`.
- **Remaining work:** Service-level authorization and additional security hardening.

### AI-034 — Implement public member registration

- **Date:** 2026-12-11.
- **Task:** Allow anonymous visitors to register MEMBER accounts through a validated Spring MVC form.
- **AI assistance:** Reviewed the existing AppUser model, role repository, case-insensitive unique email index, authentication configuration and login templates. Prepared the registration command, service, form, controller, Thymeleaf page and automated tests. Added handling for a database uniqueness violation during concurrent registration attempts.
- **Developer work:** Implemented the files locally and ran full Maven verification after the service, MVC, PostgreSQL integration and database-conflict test increments. Manually verified registration, sign-in, duplicate email handling and member access restrictions.
- **Changes and decisions:** New accounts receive only the MEMBER role. Passwords require at least 12 characters and are limited to 72 UTF-8 bytes before BCrypt hashing. Emails are normalized to lowercase. Successful registration redirects to the login page without automatically signing in.
- **Verification:** The developer reported 247 tests passing with `./mvnw clean verify`. Registration persistence, role assignment, BCrypt password storage, normalized email uniqueness and MVC form validation were covered by automated tests. The two database-conflict tests simulate constraint failures; a dedicated concurrent-registration test was not performed.
- **Files:** `MemberRegistrationCommand.java`, `MemberRegistrationService.java`, `DuplicateEmailException.java`, `MemberRegistrationForm.java`, `MemberRegistrationController.java`, `templates/auth/register.html`, related security and login changes, and registration unit, MVC and integration tests.
- **Remaining work:** Service-level method authorization, further security hardening and circulation workflows.

## M2 — Professor Feedback Improvements

### AI-035 — Add demonstration data and update ERD documentation

- **Date:** 2026-12-12.
- **Task:** Address the M1 and M2 review suggestions concerning the ER diagram and demonstration data.
- **AI assistance:** Reviewed the existing Flyway migrations, database configuration, JPA entities, repositories and development-account provisioning. Proposed a separate demo profile, catalog seed migration and account and loan provisioning services. Prepared unit and PostgreSQL integration tests and provided verification commands.
- **Developer work:** Updated the README with the ERD PNG link. Implemented the demo profile, catalog migration, provisioning services and tests locally. Created the separate demo database and manually verified the inserted records.
- **Changes and decisions:** Kept the applied V1-V3 migrations unchanged. Used a separate demo database with a profile-specific V4 migration for book titles and physical copies. Added optional account and loan provisioning with environment-based passwords. Demo records are preserved during repeated application startup.
- **Corrections:** Initial SQL checks showed no demo accounts or loans because the required program argument had not been supplied. After enabling `library.demo-data.enabled=true`, the developer confirmed that provisioning worked correctly.
- **Verification:** Ten demo titles and twenty physical copies were manually verified. The developer confirmed successful account provisioning, loan creation, role-based login and repeated startup without duplicated records. Three unit tests and one PostgreSQL integration test were added, increasing the reported full Maven test count from 247 to 251.
- **Files:** `README.md`, `application-demo.properties`, `V4__seed_demo_catalog.sql`, `DemoDataProvisioningService.java`, `DemoDataBootstrap.java`, `DemoDataProvisioningServiceTests.java` and `DemoDataProvisioningIntegrationTests.java`.
- **Remaining work:** Complete service-level authorization and the actual circulation workflows. The demo loan provisioning code is for test data and does not replace the business checkout service.

## M3 preparation — Service-level authorization

### AI-036 — Enable method security and protect Book Title service operations

- **Date:** 2026-12-15.
- **Task:** Prevent unauthorized direct calls to Book Title administration methods, independently of the HTTP layer.
- **AI assistance:** Inspected the committed security configuration, Book Title service and affected integration tests. Proposed enabling `@EnableMethodSecurity`, adding `@PreAuthorize` to four management operations and retaining unauthenticated access to catalog reads. Prepared test changes and a direct service authorization test class.
- **Developer work:** Applied complete Java classes locally, executed focused and full Maven verification and reported results at each checkpoint. The developer requested full paste-ready class replacements rather than partial editing instructions; subsequent changes followed that workflow.
- **Changes and decisions:** Only LIBRARIAN and ADMIN can call `create`, `update`, `deactivate` and `delete` through the Spring-managed Book Title service. The `findById` and `search` methods remain public. Existing HTTP restrictions, transactions and business validations were preserved.
- **Corrections:** Propagated the security context to worker threads in the Book Title concurrency test. Two new authorization tests initially failed with a Hibernate transient-reference error when a title was deleted with category associations in the same persistence context. The tests were adjusted to flush and clear before deletion, following the existing lifecycle integration-test pattern; the production service was not modified for that error.
- **Verification:** The developer reported 254 passing tests after enabling method security and 260 after the Book Title authorization test corrections. Anonymous and MEMBER denials, LIBRARIAN and ADMIN management operations and public read access were covered. No AI-executed local tests are claimed.
- **Files:** `WebSecurityConfig.java`, `MethodSecurityConfigurationTests.java`, `BookTitleServiceImpl.java`, `BookTitleServiceAuthorizationTests.java` and related Book Title and catalog integration tests.

### AI-037 — Complete Physical Copy service authorization

- **Date:** 2026-12-15.
- **Task:** Enforce role checks for physical-copy creation, editing, withdrawal, deletion and maintenance release at the service boundary.
- **AI assistance:** Inspected `BookCopyServiceImpl` and the existing physical-copy integration tests. Prepared complete Java file replacements and direct role-based service tests in small increments, preserving validation, transaction and locking behavior.
- **Developer work:** Applied and verified the withdrawal/deletion increment, then maintenance release, then creation/editing. Reported passing `./mvnw clean verify` after each increment and manually checked the resulting application workflows.
- **Changes and decisions:** Protected five write methods using `@PreAuthorize` for LIBRARIAN and ADMIN. Left `findById` and `findByBookTitleId` publicly callable. Retained existing physical-copy lifecycle and maintenance restrictions. Existing integration tests that create or modify copies now use authenticated librarian contexts.
- **Verification:** The developer reported 264 passing tests after withdrawal/deletion authorization, 268 after maintenance-release authorization and **274** after creation/editing authorization. The final full suite had zero failures and zero errors. Browser checks were also reported successful for public catalog access and MEMBER, LIBRARIAN and ADMIN roles. No new database migration was introduced.
- **Files:** `BookCopyServiceImpl.java`, `BookCopyServiceAuthorizationTests.java` and the affected Physical Copy service, lifecycle, maintenance, lookup, acquisition-date, condition-policy and update integration tests.

### AI-038 — Diagnose development-account login mismatch and synchronize documentation

- **Date:** 2026-12-15.
- **Task:** Diagnose rejected logins after local development-account password resets and document the verified security milestone.
- **AI assistance:** Inspected the authentication provider, `e`, BCrypt configuration, login form and normal/demo datasource properties. Guided verification of the database connection, enabled accounts and password-hash matching. Proposed targeted local password resets without deleting account records.
- **Developer work:** Tested the login flows and identified the active `demo` Spring profile as the source of the database mismatch. After switching to the normal development environment, the developer reported successful MEMBER, LIBRARIAN and ADMIN login and authorization checks. Local account passwords were reset in PostgreSQL; secret values were not supplied to the AI or stored in documentation.
- **Findings:** Disabling the optional `library.demo-data.enabled` provisioning flag does not disable the `demo` Spring profile. The profile uses `library_lending_demo`, while development accounts such as `member@library.test` live in the normal `library_lending` database. Development provisioning creates only missing accounts and does not reset existing passwords.
- **Documentation:** Updated the README's current security status and test count, added a decision-register checkpoint and recorded AI contributions, developer verification and the authentication troubleshooting outcome. GitHub CI for the new service authorization changes must be verified after committing.

## M3 preparation — Thymeleaf Security dialect

### AI-039 — Apply role-aware template authorization to the catalog

- **Date:** 2026-12-15.
- **Task:** Meet the Thymeleaf Spring Security dialect requirement for role-specific UI controls without weakening HTTP or service-layer authorization.
- **AI assistance:** Inspected the committed Maven dependencies, security configuration, catalog list and details templates, reusable sidebar/header fragments and existing MVC tests. Prepared complete file replacements to add `thymeleaf-extras-springsecurity6`, introduce `sec:authorize` and `sec:authentication`, and verify generated HTML across user roles and copy states.
- **Developer work:** Applied Step 21.1 to the catalog list, Step 21.2 to the shared sidebar/header and Step 21.3 to the Book Title Details page. Executed focused and full Maven verification, manually checked catalog and shared navigation/header behavior and reported the results.
- **Decisions:** Restricted catalog management controls to LIBRARIAN/ADMIN at render time. Retained existing conditions for active titles, copy statuses and maintenance release. Kept `canManageCatalog` for display wording. Existing HTTP and `@PreAuthorize` restrictions remain the real access-control boundaries. No new business service or database migration was introduced.
- **Correction:** The initially supplied `BookTitleDetailsRoleVisibilityTests` class contained extra closing parentheses in chained MockMvc expectations. The developer identified the syntax error in IntelliJ; a corrected full class was supplied and the tests then passed.
- **Verification:** The developer reported 276 full-suite tests passing after Step 21.1, 280 after Step 21.2 and **286 tests passing** after Step 21.3. The final six new Book Title Details MVC tests cover role and lifecycle-dependent action visibility. No new CI result for the Thymeleaf changes or separate manual Book Title Details check is claimed yet.
- **Files:** `pom.xml`, `templates/catalog/list.html`, `templates/fragments/sidebar.html`, `templates/fragments/workspace-header.html`, `templates/catalog/details.html`, `CatalogRoleVisibilityTests.java` and new `BookTitleDetailsRoleVisibilityTests.java`.
- **Next:** Synchronize documentation, commit this focused increment and verify GitHub Actions. A distinct ADMIN-only capability remains pending.

## M3 preparation — ADMIN-only account management

### AI-040 — ADMIN-only account listing and safe user DTOs

- **Date:** 2026-12-15.
- **Task:** Give ADMIN a genuinely distinct read-only user-management capability.
- **AI assistance:** Inspected the committed `AppUser`, `Role`, repositories, security configuration and service patterns. Proposed an account summary DTO without password hashes, repository loading of roles, and ADMIN-only service method authorization with integration tests.
- **Developer work:** Implemented the service and tests; reported 291 tests passing after correcting one ordering assertion.
- **Correction:** A test incorrectly assumed Java sorting must match PostgreSQL collation. The test was changed to verify the relative order of two controlled email values; production code was unchanged.
- **Files:** `AppUserRepository.java`, `UserAccountSummary.java`, `AdminUserService.java`, `AdminUserServiceImpl.java`, `AdminUserServiceAuthorizationTests.java`.

### AI-041 — ADMIN-only account status changes

- **Date:** 2026-12-15.
- **Task:** Allow eligible accounts to be enabled and disabled without allowing privilege escalation or administrator lockout.
- **AI assistance:** Proposed locked transactional status updates and `@PreAuthorize` protection. Added checks against disabling the current administrator and modifying any ADMIN account, plus separate not-found/invalid-operation exceptions and authorization tests.
- **Developer work:** Applied full files and reported 300 tests passing.
- **Limitation:** Changes to the `enabled` flag block future authentication but do not invalidate existing authenticated sessions automatically. This remains open, not verified as complete.
- **Files:** `AppUserRepository.java`, `AdminUserService.java`, `AdminUserServiceImpl.java`, `UserAccountNotFoundException.java`, `InvalidUserAccountOperationException.java`, `AdminUserStatusServiceAuthorizationTests.java`.

### AI-042 — Administrator web management and responsive layout

- **Date:** 2026-12-15.
- **Task:** Present account listing and permitted status changes through a responsive ADMIN-only web interface.
- **AI assistance:** Reviewed the security filter chain, Thymeleaf fragments, catalog design and CSS. Proposed `/admin/**` HTTP restrictions, the `AdminUserManagementController`, a Thymeleaf list page, role-restricted navigation and MVC tests. Upon seeing screenshots that showed the entire account table missing on mobile (because existing CSS hides `.catalog-table-wrapper`), supplied dedicated mobile account cards and `admin-users.css`, and moved the interim ADMIN shortcut away from the catalog action toolbar.
- **Developer work:** Applied the updates, tested the page visually at a 396px mobile viewport, identified the hidden account table, then reported the responsive adjustments were good. The latest full Maven verification was reported at 317 passing tests after the changes.
- **Decision:** Preserve backend role and account-state rules; mobile cards use the existing CSRF-protected endpoints. Shared mobile navigation is deliberately deferred to a separate increment.
- **Files:** `WebSecurityConfig.java`, `AdminUserManagementController.java`, `templates/admin/users.html`, `templates/catalog/list.html`, `templates/fragments/sidebar.html`, `templates/fragments/workspace-header.html`, `static/css/admin-users.css`, `AdminUserManagementControllerTests.java`.
- **Verification boundary:** The ADMIN increment is locally verified, but a post-push GitHub Actions result and immediate session revocation have not been claimed.

### AI-043 — Shared role-aware mobile navigation

- **Date:** 2026-12-15.
- **Task:** Replace the temporary ADMIN mobile shortcut with consistent responsive navigation for anonymous visitors and all authenticated roles.
- **AI assistance:** Inspected the committed workspace header, desktop sidebar, CSS breakpoints, catalog and administrator templates and existing MVC tests. Proposed a native `<details>`/`<summary>` menu requiring no custom JavaScript, responsive CSS, role-dependent Thymeleaf links and reuse of the CSRF-protected sign-out form. Prepared complete file replacements and six MVC tests.
- **Developer work:** Applied the shared header and CSS changes, removed the temporary shortcut and reported that the mobile menu worked in the browser.
- **Verification:** Developer reported 323 tests passing with `./mvnw clean verify` after Step 23. Six new MVC tests cover role-specific rendered links and the shared header; viewport interaction was checked manually, not through MockMvc. GitHub Actions verification for this new increment is pending until push.
- **Files:** `templates/fragments/workspace-header.html`, `static/css/mobile-navigation.css`, `static/css/library.css`, `templates/catalog/list.html`, `static/css/admin-users.css`, `MobileNavigationTests.java`.
- **Remaining limitations:** Existing sessions are not revoked automatically when a user account is disabled. Member dashboard and circulation links cannot yet be activated because their workflows are not implemented.

## M3 preparation — Disabled-account session enforcement

### AI-044 — Reject disabled accounts on the next authenticated request

- **Date:** 2026-12-16.
- **Task:** Prevent an account disabled by ADMIN from continuing to use a previously authenticated server-side session.
- **AI assistance:** Inspected the committed `WebSecurityConfig`, `LibraryUserDetailsService`, account repository and ADMIN status service. Proposed a dedicated database-authenticated `LibraryUserPrincipal`, an enabled-account existence check and a Spring Security filter that performs logout and session invalidation before authorization. Provided full code and six focused filter tests.
- **Developer work:** Applied the implementation, corrected a source-file paste error and a Spring Security `UserDetails` variable type mismatch, then reported 329 passing tests.
- **Decision:** Preserve existing authentication, CSRF, role checks and ADMIN-account protections. Check active database-backed user status on each authenticated request rather than building a session registry. Actual sessions are invalidated on their next request, not proactively at disable time.
- **Files:** `AppUserRepository.java`, new `LibraryUserPrincipal.java`, `LibraryUserDetailsService.java`, new `ActiveAccountSessionFilter.java`, `WebSecurityConfig.java`, new `ActiveAccountSessionFilterTests.java`.

### AI-045 — Verify login–disable–reuse-session lifecycle

- **Date:** 2026-12-16.
- **Task:** Prove that the new filter behaves correctly in a real Spring Security login session backed by PostgreSQL rather than only in a standalone unit test.
- **AI assistance:** Reviewed the committed `AppUser`/`Role` entities, authentication provider, MVC security tests and PostgreSQL test patterns. Prepared three integration tests using BCrypt, MockMvc login, an ADMIN disable request, reuse of the original authenticated HTTP session, fresh login rejection and re-enablement.
- **Developer work:** Added `DisabledAccountSessionIntegrationTests.java`, reported all 332 full-suite tests passing and manually verified the result using separate normal and Private Brave browser sessions. Initial manual confusion arose because two ordinary Brave windows shared the same `JSESSIONID`; isolated sessions resolved it.
- **Verification boundary:** Integration tests and manual browser checks confirm current-session rejection on the next request and re-enabled fresh login. They do not prove immediate invalidation of every idle session at the moment of disable. Step 24 later passed GitHub Actions CI #30 on commit `de208e8`.
- **Files:** `DisabledAccountSessionIntegrationTests.java`.

## M3 preparation — Read-only REST API

### AI-046 — Book Title search endpoint

- **Date:** 2026-12-16.
- **Task:** Introduce versioned public REST access to the searchable Book Title catalog with stable paging, filtering and JSON response DTOs.
- **AI assistance:** Inspected the committed `BookTitleService`, catalog query service, search criteria, existing DTOs and Spring Security configuration. Proposed `GET /api/v1/book-titles`, immutable API response records, API-scoped `ProblemDetail` errors and eight MVC slice tests.
- **Correction:** A `PageImpl` test fixture incorrectly supplied one element on the second page (size five, claimed total seven), which Spring Data adjusted to six. AI supplied a corrected two-item fixture and complete replacement test class; no production logic changed.
- **Developer work and verification:** Implemented the endpoint and fixture correction, reported the corrected tests passing, and manually checked the JSON, invalid-page response and existing Thymeleaf catalog.
- **Files:** `BookTitleSummaryResponse.java`, `BookTitlePageResponse.java`, `BookTitleApiController.java`, `ApiExceptionHandler.java`, `WebSecurityConfig.java`, `BookTitleApiControllerTests.java`.

### AI-047 — Individual Book Title REST details

- **Date:** 2026-12-16.
- **Task:** Expose public Book Title detail retrieval by ID with proper not-found behavior.
- **AI assistance:** Reviewed `BookTitleService.findById`, `BookTitleDetails`, `BookTitleNotFoundException` and MVC patterns. Provided `BookTitleDetailsResponse`, a new GET method, 404 `ProblemDetail` mapping, GET security rule and six MVC tests for valid, inactive, missing, negative and malformed IDs.
- **Developer work and verification:** Applied changes and reported the endpoints and error responses working as expected.
- **Files:** `BookTitleDetailsResponse.java`, `BookTitleApiController.java`, `ApiExceptionHandler.java`, `WebSecurityConfig.java`, `BookTitleApiDetailsControllerTests.java`.

### AI-048 — Nested read-only Physical Copy REST endpoints

- **Date:** 2026-12-16.
- **Task:** Complete read-only parent-child REST access with copy listing and individual copy details under a Book Title.
- **AI assistance:** Inspected `BookCopyService`, its implementation, copy DTO and not-found exceptions. Proposed two nested GET endpoints, a dedicated `BookCopyResponse`, 404 `ProblemDetail` handling and 11 MVC tests covering public access, empty inventory, missing parents/copies, wrong-parent mapping and malformed identifiers.
- **Developer work and verification:** Applied changes and reported satisfactory API behavior and manual checks. The real parent-child ownership rule is already implemented and tested at service level; the REST MVC test mocks that exception to verify its HTTP representation.
- **Files:** `BookCopyResponse.java`, `BookCopyApiController.java`, `ApiExceptionHandler.java`, `WebSecurityConfig.java`, `BookCopyApiControllerTests.java`.
- **Remaining limitations at the time of Step 25:** API mutations, OpenAPI documentation and API-specific authentication/authorization responses were not yet implemented. Step 25 was subsequently committed as `ffce648` and passed GitHub Actions CI #31; Step 26 then implemented mutations.

## M3 preparation — REST write operations

### AI-049 — REST Book Title creation

- **Date:** 2026-12-16.
- **Task:** Expose authenticated Book Title creation through `POST /api/v1/book-titles`.
- **AI assistance:** Reviewed the title command, validation form, service and security chain. Provided `BookTitleCreateRequest` with Bean Validation, controller creation mapping, `201 Created` plus `Location`, API-scoped validation/exception handling and nine MVC tests.
- **Developer work and verification:** Implemented the endpoint, confirmed nine new tests and full local verification, manually created a temporary title using a browser session and CSRF token, checked the response and removed the temporary record.
- **Files:** `BookTitleCreateRequest.java`, `BookTitleApiController.java`, `ApiExceptionHandler.java`, `WebSecurityConfig.java`, `BookTitleApiCreateControllerTests.java`.

### AI-050 — REST Book Title update

- **Date:** 2026-12-16.
- **Task:** Add `PUT /api/v1/book-titles/{id}` without duplicating creation validation or business logic.
- **AI assistance:** Reused the validated title request record and existing `BookTitleService.update`, added HTTP authorization and 13 MVC tests.
- **Developer work and verification:** Reported the Maven checks passing; manually updated the disposable Book Title 8165 using actual category IDs obtained through the GET endpoint. Confirmed metadata persistence and unchanged category association through REST and the HTML interface.
- **Files:** `BookTitleApiController.java`, `WebSecurityConfig.java`, `BookTitleApiUpdateControllerTests.java`.

### AI-051 — REST Book Title lifecycle

- **Date:** 2026-12-16.
- **Task:** Provide protected REST deactivation and permanent deletion with lifecycle conflict handling.
- **AI assistance:** Reviewed existing service safeguards and designed POST deactivation, DELETE, `204` success and `409` state-conflict mapping while preserving 400 input validation. Provided 18 MVC tests.
- **Developer work and verification:** Confirmed the suite passing and manually deactivated/deleted the disposable title 8165. A browser-console variable-scope issue during manual testing was corrected using a standalone script; it was not a production defect.
- **Files:** `BookTitleApiController.java`, `WebSecurityConfig.java`, `BookTitleApiLifecycleControllerTests.java`.

### AI-052 — REST Physical Copy creation

- **Date:** 2026-12-16.
- **Task:** Add nested POST creation for a copy under an existing Book Title.
- **AI assistance:** Reviewed copy condition rules, form validation, inventory uniqueness and read API. Added `BookCopyCreateRequest`, `201`/`Location`, `409` duplicate handling, POST authorization and 15 MVC tests.
- **Developer work and verification:** Confirmed full verification passing and created Physical Copy 5183 under Title 8386 through browser-console HTTP POST; GET returned 200 and the HTML inventory displayed the new record.
- **Files:** `BookCopyCreateRequest.java`, `BookCopyApiController.java`, `ApiExceptionHandler.java`, `WebSecurityConfig.java`, `BookCopyApiCreateControllerTests.java`.

### AI-053 — REST Physical Copy update

- **Date:** 2026-12-16.
- **Task:** Expose copy metadata PUT using existing validation and title/copy ownership checks.
- **AI assistance:** Inspected `BookCopyServiceImpl.update` and PostgreSQL integration tests. Added a PUT mapping using the existing request record, secured it and supplied 19 MVC tests.
- **Developer work and verification:** Confirmed 431 tests passing and manually updated Copy 5183 to FAIR while preserving its ID, inventory code and AVAILABLE status. Confirmed subsequent GET and HTML persistence.
- **Files:** `BookCopyApiController.java`, `WebSecurityConfig.java`, `BookCopyApiUpdateControllerTests.java`.

### AI-054 — REST Physical Copy lifecycle

- **Date:** 2026-12-16.
- **Task:** Expose maintenance release, withdrawal and deletion as REST operations with lifecycle constraints.
- **AI assistance:** Inspected service rules for maintenance conditions, active loans, reservation allocation and historical references. Proposed secured POST release/withdrawal and DELETE mappings, 200/204 success and 409 lifecycle conflicts, with 29 MVC tests.
- **Developer work and verification:** Confirmed all full-suite tests passing (expected 460 total). Manually verified Copy 5183: DAMAGED to MAINTENANCE, 409 on release while damaged, GOOD while still in MAINTENANCE, 200 release to AVAILABLE, 200 withdrawal to WITHDRAWN, 204 deletion and 404 afterward. The remaining copy list was empty. These checks verified the HTTP lifecycle, not active-loan or reservation conflict cases with real data.
- **Files:** `BookCopyApiController.java`, `WebSecurityConfig.java`, `BookCopyApiLifecycleControllerTests.java`.

## M3 preparation — OpenAPI and Swagger UI

### AI-055 — Springdoc integration and baseline OpenAPI verification

- **Date:** 2026-12-17.
- **Task:** Expose generated OpenAPI JSON and Swagger UI for the verified REST API without changing business behavior.
- **AI assistance:** Inspected the committed Maven configuration, Spring Security filter chain and REST controllers. Selected Springdoc OpenAPI 3.3.0 for Spring Boot 4.1.2; proposed the dependency, API-only scan filters, public documentation GET security matchers and four integration tests for routes, Swagger assets and unchanged anonymous write restrictions.
- **Developer work and verification:** Applied changes, reviewed Swagger UI and the generated OpenAPI JSON showing seven paths and 13 operations, and reported all 464 tests passing locally. The first generated schema had generic tags, default API metadata and some incorrect inferred success statuses; those were reserved for Step 27.2.
- **Files:** `pom.xml`, `application.properties`, `WebSecurityConfig.java`, `OpenApiIntegrationTests.java`.

### AI-056 — Accurate OpenAPI contracts, schemas and session/CSRF documentation

- **Date:** 2026-12-17.
- **Task:** Document the existing 13 REST operations precisely, without inventing JWT authentication or changing request handling.
- **AI assistance:** Reviewed the generated specification, controller return codes, request/response records and existing Bean Validation/service constraints. Proposed `OpenApiConfig` and OpenAPI annotations for API title/version, tags, operation IDs, parameters, real HTTP statuses, DTO examples, copy condition/status values and `JSESSIONID`/`X-CSRF-TOKEN` requirements. Extended the OpenAPI integration suite from four tests to nine.
- **Developer work and verification:** Applied the documentation changes, reported an authenticated CSRF-protected Physical Copy POST working in Swagger UI and confirmed the full `./mvnw clean verify` suite passing with 469 tests. The AI did not run the developer's local Maven suite independently.
- **Files:** `OpenApiConfig.java`, `BookTitleCreateRequest.java`, `BookCopyCreateRequest.java`, `BookCopyResponse.java`, `BookTitleApiController.java`, `BookCopyApiController.java`, `OpenApiIntegrationTests.java`.
- **Limitations:** Swagger UI continues to rely on form login/session and CSRF. Anonymous writes redirect to `/login` rather than returning an API-specific 401. Step 27 commit `3769b33` passed GitHub Actions Java CI #33.

## M3 — AI-assisted purchase suggestions

### AI-057 — Implement member purchase-suggestion submission service

- **Date:** 2026-12-18.
- **Task:** Begin Step 28.1a with a secure, validated service for member purchase suggestions, independently of any AI provider or web interface.
- **AI assistance:** Inspected the committed PurchaseSuggestion entity, repositories, account model, Spring Security setup and existing service/test conventions. Proposed a member-only transactional service, immutable command/result DTOs, domain exception, 255-character title and 4,000-character description limits, authenticated account resolution, and 12 Mockito unit plus six PostgreSQL/Spring integration tests.
- **Developer work and verification:** Applied seven new Java files and reported passing focused tests and full `./mvnw clean verify` (expected total 487, including 18 new tests). Results are developer-reported; the AI did not execute the local suite.
- **Files:** `PurchaseSuggestionCommand.java`, `PurchaseSuggestionSubmission.java`, `InvalidPurchaseSuggestionException.java`, `PurchaseSuggestionService.java`, `PurchaseSuggestionServiceImpl.java`, `PurchaseSuggestionServiceTests.java`, `PurchaseSuggestionSubmissionIntegrationTests.java`.
- **Scope and limitations:** Step 28.1a introduced no web form or REST route, Gemini API, deterministic AI stub, librarian approval/rejection logic or database migration. It was committed as `74772ba` and passed GitHub Actions CI #34; later Step 28.1b added the review service and V5 migration.

### AI-058 — Persist purchase-suggestion review notes and constraints

- **Date:** 2026-12-18.
- **Task:** Implement Step 28.1b.1 database foundation for accountable staff decisions.
- **AI assistance:** Inspected Flyway V1–V3 and demo-only V4, the PurchaseSuggestion entity, repository and existing PostgreSQL tests. Proposed a shared V5 migration, a nullable review-notes field (2,000-character limit), consistency constraints and a pessimistic lock query. Updated repository tests to use valid reviewed records.
- **Developer work and verification:** Implemented the migration, entity/repository changes and repository tests; reported 489 tests passing locally. Queried `flyway_schema_history` in the PostgreSQL Docker container and confirmed that V5 was applied successfully.
- **Files:** `V5__add_purchase_suggestion_review_notes.sql`, `PurchaseSuggestion.java`, `PurchaseSuggestionRepository.java`, `PurchaseSuggestionRepositoryIntegrationTests.java`.
- **Scope:** Migration and repository checkpoint only; no staff service or UI in this substep.

### AI-059 — Implement staff review service and concurrency handling

- **Date:** 2026-12-18.
- **Task:** Implement Step 28.1b.2 staff decisions with role authorization, validation and one-time state transitions.
- **AI assistance:** Proposed immutable staff review DTOs, a transactionally locked review method, a pending queue and details lookup, reviewer-account validation, final-decision checks and focused tests. Added a concurrency test using two independent transactions and opposing decisions.
- **Developer work and verification:** Implemented the new service methods and tests and reported 517 tests passing in the full Maven suite. This includes 28 new review tests (17 unit, ten Spring/PostgreSQL integration and one concurrent-review test). The AI did not execute the developer's local suite independently.
- **Files:** `PurchaseSuggestionService.java`, `PurchaseSuggestionServiceImpl.java`, `PurchaseSuggestionReviewCommand.java`, `PurchaseSuggestionReviewDetails.java`, `PurchaseSuggestionNotFoundException.java`, `PurchaseSuggestionReviewConflictException.java`, `PurchaseSuggestionReviewServiceTests.java`, `PurchaseSuggestionReviewIntegrationTests.java`, `PurchaseSuggestionReviewConcurrencyTests.java`.
- **Limitations:** No staff/member web interface, REST endpoint, real Gemini provider, deterministic stub or AI evaluation has been completed. Step 28.1b passed CI #35 at `90d4880`.

### AI-060 — Provider-independent AI contracts and deterministic stub

- **Date:** 2026-12-18.
- **Task:** Step 28.2a: establish an offline, interchangeable AI provider.
- **AI assistance:** Proposed immutable input/output records, provider interface, conditional stub bean, keyword classification, normalized title matching and Jaccard similarity, stable ordering and recommendation limits. Supplied 12 unit tests.
- **Developer work and verification:** Applied the files and reported passing verification (529 total tests). AI did not execute the local suite.
- **Files:** `PurchaseSuggestionAnalysisInput.java`, `PurchaseSuggestionAnalysisOutput.java`, `PurchaseSuggestionAiProvider.java`, `StubPurchaseSuggestionAiProvider.java`, `StubPurchaseSuggestionAiProviderTests.java`.
- **Limitations:** Heuristic scores are not calibrated probabilities; lexical matching is not semantic analysis. No external calls.

### AI-061 — Database candidate retrieval and output validation

- **Date:** 2026-12-18.
- **Task:** Step 28.2b: ground provider input and validate untrusted output.
- **AI assistance:** Proposed PostgreSQL title-ranking projection, input factory using real categories and up to 30 catalog candidates, strict identifier/score/reason validation and 18 unit/integration tests.
- **Developer work and verification:** Applied the changes and reported passing verification (547 total tests). AI did not independently execute the local suite.
- **Files:** `BookTitleRepository.java`, `PurchaseSuggestionAnalysisInputFactory.java`, `PurchaseSuggestionAnalysisValidator.java`, `InvalidAiAnalysisOutputException.java`, `PurchaseSuggestionAnalysisValidatorTests.java`, `PurchaseSuggestionAnalysisInputFactoryIntegrationTests.java`.
- **Limitations:** Lexical candidate retrieval can miss translations and semantic matches; Java and PostgreSQL normalization differ for some characters. Validation does not establish semantic correctness.

### AI-062 — Persisted offline analysis lifecycle

- **Date:** 2026-12-18.
- **Task:** Step 28.2c: orchestrate authorized analysis, persist outcomes and preserve independent human review.
- **AI assistance:** Proposed TransactionTemplate boundaries, parent-row locking, provider execution outside transactions, JSONB snapshots, failure/retry behavior, five-minute stale-attempt recovery and 15 Spring/PostgreSQL workflow tests.
- **Developer work and verification:** Implemented the files and confirmed all 562 tests passing. AI did not run the local suite independently. Step 28.2 passed [Java CI #36](https://github.com/LeoBrcina/library-lending-system/actions/runs/50385846715) at `7fd3a84`.
- **Files:** `PurchaseSuggestionAnalysisResult.java`, `PurchaseSuggestionAnalysisConflictException.java`, `PurchaseSuggestionAnalysisService.java`, `PurchaseSuggestionAnalysisWorkflowIntegrationTests.java`.
- **Limitations:** Interleaving tests are not a parallel AI stress test. No live Gemini, provider provenance, UI/REST, explicit recommendation confirmation or formal evaluation completed. No new migrations or external API requests.

### AI-063 — Secure member purchase-suggestion history

- **Date:** 2026-12-19.
- **Task:** Step 28.3a.1: implement personal history before exposing the member interface.
- **AI assistance:** Inspected the committed suggestion service, repository, user/role entities and integration test conventions. Proposed an immutable member DTO, identity derived from the principal, persisted MEMBER role checks, deterministic ordering and 12 integration tests, including cross-member isolation and stale authority denial.
- **Developer work and verification:** Applied five files and confirmed all 574 tests passing locally. AI did not independently execute the local suite.
- **Files:** `PurchaseSuggestionHistoryItem.java`, `PurchaseSuggestionRepository.java`, `PurchaseSuggestionService.java`, `PurchaseSuggestionServiceImpl.java`, `PurchaseSuggestionHistoryIntegrationTests.java`.
- **Limitations:** No pagination, web interface or migration in this substep. Existing submit/review authorization remains unchanged; review notes are member-visible feedback.

### AI-064 — Member submission and history web interface

- **Date:** 2026-12-19.
- **Task:** Step 28.3a.2: expose secure member submission and history using Spring MVC and Thymeleaf.
- **AI assistance:** Proposed a validated form, controller, MEMBER route restriction, CSRF-protected PRG workflow, role-aware navigation, responsive stylesheet and 29 MVC tests. Reviewed screenshots and identified that the dedicated stylesheet was not loading. Corrected two test assertions from a URL pattern to the actual relative `/login` redirect.
- **Developer work and verification:** Implemented nine affected files, corrected the two redirect assertions and misnamed CSS file, submitted Clean Code in the local browser (suggestion #961), reported successful remaining manual checks and satisfactory styling, and confirmed all 603 tests passing. AI did not execute the local suite or independently verify every browser check.
- **Files:** `PurchaseSuggestionForm.java`, `MemberPurchaseSuggestionController.java`, `WebSecurityConfig.java`, `member/purchase-suggestions.html`, `fragments/sidebar.html`, `fragments/workspace-header.html`, `purchase-suggestions.css`, `MemberPurchaseSuggestionControllerTests.java`, `PurchaseSuggestionNavigationTests.java`.
- **Limitations:** Staff UI, purchase-suggestion REST, live Gemini, explicit human recommendation confirmation, full localization and final Figma alignment remain pending. No new migrations or dependencies. Step 28.3a passed [Java CI #37](https://github.com/LeoBrcina/library-lending-system/actions/runs/50431643346) at `2a91141`.

### AI-065 — Staff acquisition queue and suggestion details

- **Date:** 2026-12-19.
- **Task:** Step 28.3b: expose existing staff read operations through MVC.
- **AI assistance:** Inspected committed services, DTOs, security and navigation. Proposed staff route authorization, controller, desktop queue/mobile cards, details page, navigation and 26 MVC tests; diagnosed misplaced acquisition templates from the Maven error log and provided recovery commands.
- **Developer work and verification:** Implemented the files, corrected the misplaced HTML templates after 68 rendering errors, confirmed all 629 tests passing and reported successful desktop/mobile and authorization checks. AI did not independently execute the suite.
- **Files:** `AcquisitionController.java`, `WebSecurityConfig.java`, `staff/acquisitions/list.html`, `staff/acquisitions/details.html`, `acquisitions.css`, `fragments/sidebar.html`, `fragments/workspace-header.html`, `AcquisitionControllerTests.java`, `AcquisitionNavigationTests.java`, `MobileNavigationTests.java`.
- **Limitations:** Read-only staff UI at this checkpoint; final decision actions deferred. Existing persisted-role checks are not yet harmonized.

### AI-066 — Secure persisted AI history

- **Date:** 2026-12-19.
- **Task:** Step 28.3c.1: retrieve existing analysis results independently of provider execution.
- **AI assistance:** Inspected the committed JSONB mapping and existing fixtures. Proposed typed immutable history DTOs, numeric conversion, legacy display-field fallbacks, persisted staff role checks and 27 PostgreSQL integration tests.
- **Developer work and verification:** Applied three new files and reported 656 passing tests. AI did not independently execute the suite.
- **Files:** `PurchaseSuggestionAnalysisHistoryItem.java`, `PurchaseSuggestionAnalysisHistoryService.java`, `PurchaseSuggestionAnalysisHistoryIntegrationTests.java`.
- **Limitations:** Unpaginated history; invalid essential stored data causes a mapping exception. No provider calls or schema changes.

### AI-067 — Explicit AI analysis and recommendation presentation

- **Date:** 2026-12-19.
- **Task:** Step 28.3c.2: connect offline AI execution and history to the acquisition details page.
- **AI assistance:** Proposed CSRF-protected POST/redirect/get, outcome messages, history retrieval, failure fallback, a reusable Thymeleaf fragment, responsive score meters, duplicate catalog links and 22 MVC tests. Reissued complete replacement files on developer request to reduce editing mistakes.
- **Developer work and verification:** Applied six files, confirmed 678 passing tests and successful manual desktop/mobile checks. Provided screenshot showing suggestion #961, latest analysis #629 COMPLETED, two attempts, Technology & Computing at 90.0% and no identified duplicates. AI reviewed the screenshot but did not independently execute the suite or browser workflow.
- **Files:** `AcquisitionController.java`, `fragments/acquisition-analysis.html`, `staff/acquisitions/details.html`, `acquisitions.css`, `AcquisitionControllerTests.java`, `AcquisitionAnalysisControllerTests.java`.
- **Limitations:** Offline deterministic stub only; no live Gemini, evaluation, final decision submission or explicit human recommendation confirmation. Historical-data fallback catches IllegalStateException. No migrations or dependencies. Final Figma alignment remains pending.

### AI-068 — Human confirmation persistence (28.3d.1)

- **Task:** Extend the review model to preserve the exact analysis and human selections without changing AI results.
- **AI contribution:** Proposed shared V6, composite ownership FK, JSONB array and state constraints, entity mappings and 20 persistence tests.
- **Developer work and verification:** Applied code, reported 698 passing tests and supplied read-only PostgreSQL results confirming Flyway V6, the four new constraints and pending suggestion #961 with null confirmation fields.
- **Limitations:** Legacy null confirmations remain permitted; the database does not validate completed analysis status or catalog identifiers. Those rules belong to the service.

### AI-069 — Confirmation resolver (28.3d.2a)

- **Task:** Validate selected attempt, categories and duplicate title identifiers and produce trusted historical snapshots.
- **AI contribution:** Proposed immutable snapshots, mandatory existing transaction, exact numeric ID validation and 26 PostgreSQL integration tests.
- **Developer work and verification:** Applied the three new files and reported 724 passing tests. No browser work needed for this internal component.
- **Limitations:** Resolver requires an authorized transactional caller; no AI provider calls, migration or dependency changes.

### AI-070 — Atomic final decision and persisted-role checks (28.3d.2b)

- **Task:** Integrate confirmation into existing review service and harmonize authorization.
- **AI contribution:** Extended command/read DTOs, integrated resolver after pessimistic locking, added role validation, adapted fixtures and proposed 19 additional tests.
- **Developer work and verification:** Applied seven files and reported all 743 tests passing. Existing concurrent-review and interleaved-analysis tests remained in the regression suite.
- **Limitations:** Historical malformed human snapshots may fail mapping; legacy manual constructor represents explicit empty selections.

### AI-071 — Review form and category options (28.3d.3a)

- **Task:** Prepare validated form and staff category-code reference query without changing the existing MVC page.
- **AI contribution:** Provided five files, including 16 form unit tests and seven category integration tests.
- **Developer work and verification:** Applied the files and reported all 766 tests passing.
- **Limitations:** Form and category options were not yet connected to MVC in this substep.

### AI-072 — Final human review interface (28.3d.3b)

- **Task:** Complete the browser workflow with analysis selection, explicit confirmation and final acquisition decision.
- **AI contribution:** Provided full controller/template/test replacements, review fragment, separate responsive CSS and 33 new MVC tests. Preserved original AI history panel and existing review transaction.
- **Developer work and verification:** Reported 799 passing tests and successful manual checks. Supplied PostgreSQL output for suggestion #961: APPROVED, reviewer #1094, 2026-12-19 10:45:17.455287 UTC, selected analysis #629, Technology & Computing (`TECHNOLOGY_COMPUTING`), empty confirmed duplicates and member-visible notes. Original attempts #628/#629 remained COMPLETED with 0.9 stub confidence and empty duplicate candidates. AI inspected the supplied output, but did not independently execute tests or browser scenarios.
- **Limitations:** No live Gemini, measured accuracy, REST adapter, manual duplicate search UI or final Figma verification. Switching review basis resets unsaved form data. Step 28.3d subsequently passed CI #39.

### AI-073 — Acquisition REST adapters and ownership (28.3e.1–3b)

- **Date:** 2026-12-22 (checkpoint reconciliation).
- **Task/prompt summary:** Extend the member and staff acquisition workflow through REST while preserving the existing services and human decision authority.
- **AI assistance:** Proposed DTOs, owner-scoped and parent-scoped queries, timestamp normalization, member submission/history/details, staff queue/details/categories and analysis execution/history/detail adapters, with OpenAPI contracts and tests.
- **Developer work and verification:** Applied changes incrementally and reported passing totals 833, 854, 889, 918, 945 and 978. Immediate and persisted submission timestamps use PostgreSQL microsecond precision. No new migration/dependency.

### AI-074 — Final review semantics and full REST integration (28.3e.3c–4a)

- **Task/prompt summary:** Expose the final human review and distinguish invalid structure from unacceptable business confirmation selections.
- **AI assistance:** Proposed the semantic confirmation exception subtype, 422 mapping, review controller and real PostgreSQL workflow tests with actual form login, separate roles, preserved history and rollback checks.
- **Developer work and verification:** Reported 997, 1,036 and 1,043 passing tests after the respective increments. Seven new full-workflow tests use the deterministic stub, not live AI.

### AI-075 — Strict review JSON identifier contract (28.3e.4b.1)

- **Task/prompt summary:** Verify strict integer IDs and avoid Jackson silently coercing inappropriate values.
- **AI assistance:** Proposed 26 JSON contract tests and a scoped Jackson 3 deserializer for the review analysis ID and duplicate ID array elements. Ten tests initially exposed unexpected HTTP 200 responses. The assistant supplied corrected DTO/deserializer files without a global mapper change.
- **Developer work and verification:** Ran the tests and reported all 1,069 passing. Later authenticated Swagger retests with fractional IDs returned 400. An initial unexpected 422 was investigated; the supplied Swagger curl showed its example body rather than the intended fractional ID. Corrected payload verified the application behavior.

### AI-076 — Security ProblemDetail and OpenAPI (28.3e.4b.3a)

- **Task/prompt summary:** Complete the REST error contract after the LO5 review without changing role rules or MVC behavior.
- **AI assistance:** Proposed the API access-denied handler, security wiring and 18 tests. Initial direct ProblemDetail serialization failed thirteen assertions for missing `type`; assistant supplied explicit mapping of the five standard properties. Proposed guarded source updater for nineteen OpenAPI annotations and one integration test.
- **Developer work and verification:** Supplied the current security config and local controller/test sources, applied fixes and source updater, inspected diff, removed temporary script and reported 1,088 tests passing. All original assertions remained unchanged. No global mapper or dependency changes.

### AI-077 — Strategic review, manual Swagger and documentation (28.3e.4b.2–4c)

- **Task/prompt summary:** Reconcile the whole project roadmap and finish the acquisition REST checkpoint before live AI and circulation.
- **AI assistance:** Reviewed outstanding requirements, proposed a bounded sequence, prepared the private roadmap, guided authenticated Swagger and seven sequential retests, and prepared this guarded documentation update using exact committed documentation and the verified CI result.
- **Developer work and verification:** Uploaded the revised private roadmap, executed the browser workflow and provided actual response bodies. Suggestion #4978 and analysis #2403 demonstrate a completed stub attempt, human approval by reviewer #1094 and unchanged final snapshots after rejected requests. Both fractional identifier tests returned 400, valid integer replay 409, invalid CSRF 403, final queue/details/history checks passed. Member history showed final notes without internal staff data. No live model or accuracy measurement. Creation Location headers are tested automatically but were not included in manual output. CI #39 verified for the preceding commit; this new commit's CI is not yet verified.
- **Files:** README, decision register, AI usage log, acquisition REST DTOs/controllers/services/repositories, API error/security handling and tests. The private roadmap and temporary updater are not repository deliverables.

### AI-078 — Preserve acquisition review basis (28.3f.1)

- **Developer request:** Complete the bounded acquisition UI review before inspecting Figma; correct the risk of changing review basis after a validation failure.
- **AI assistance:** Inspected the committed controller, fragment, form and existing tests; proposed regression-first verification, authored eight focused MVC tests and a guarded controller/template updater.
- **Developer work:** Created the test class, executed the regression baseline, applied the production correction, verified the focused and full suites and removed the temporary script.
- **Verification:** Eight tests initially produced six failures and two passes, with no execution errors. Developer subsequently confirmed all tests pass (1,096 expected total). No separate production load, security penetration test or live AI evaluation was conducted.

### AI-079 — Acquisition prototype alignment and responsive check (28.3f.2–4)

- **Developer request:** Inspect Figma through MCP without editing it; provide engineered prompts for Figma AI instead, then verify the developer-applied changes.
- **AI assistance:** Compared existing prototype content with implemented MVC behavior, prepared a targeted Figma AI prompt and inspected the resulting frame through read-only MCP. Proposed desktop/mobile checks and prepared documentation update.
- **Developer work:** Applied the prompt in Figma AI, checked the acquisition review at desktop and mobile widths and ran the mobile horizontal-overflow expression. Reported an intermittent post-login 404 with screenshot evidence.
- **Verification:** Existing frame ID preserved, width 1440px, height 2983px (previously 2747px). Requested content changes confirmed; other desktop frame IDs and dimensions preserved. Developer confirmed both browser checks and `true` for the overflow expression. No direct assistant Figma edits, fresh contrast calculations, full visual audit or updated PDF export are claimed. Login redirect cause was subsequently verified in Step 28.3g.

### AI-080 — Correct Chrome DevTools saved login request (28.3g)

- **Developer request:** Investigate an intermittent post-login 404 during member/librarian account switching, observed in a screenshot at the DevTools discovery URL.
- **AI assistance:** Inspected committed security configuration and database-authenticated session tests; proposed regression-first diagnosis, authored ten integration tests and a complete security configuration with a narrowly scoped GET exception. Preserved legitimate saved requests rather than forcing every login to the catalog.
- **Developer work:** Added tests, ran the failing baseline, applied the security correction, ran full verification and manually switched accounts with DevTools open.
- **Verification:** Initial Maven output showed ten tests, six failures, zero errors and zero skips. Redirect assertions reproduced the exact DevTools URL ending in `?continue`, including overwritten legitimate destinations. Developer reported 1,106 passing tests after correction and successful browser verification. No independent browser recording, live deployment test or broad security audit was performed.

### AI-081 — Gemini architecture and validated configuration (28.4a)

- **Task:** Select a free-tier Gemini model and implement configuration without activating the live provider.
- **AI assistance:** Reviewed committed AI contracts and configuration; proposed Spring RestClient, stateless Interactions API, structured output, no retries, provenance and conservative request safeguards. Supplied the complete properties record, registration class, application properties and 28 configuration tests. Proposed validation bounds and key redaction.
- **Developer work:** Confirmed zero expenditure as a constraint, created a free-tier key without billing and supplied actual model quotas. Applied the configuration and tests locally; reported all tests passing.
- **Files:** `GeminiProperties.java`, `GeminiConfiguration.java`, `application.properties`, `GeminiPropertiesTests.java`.
- **Verification:** 1,134 locally passing tests reported (1,106 baseline plus 28). Previous commit passed CI #42. No live calls, actual quota enforcement or provider connectivity verified. No key disclosed. No independent execution of the local test suite by the assistant.
- **Limitations:** Free-tier availability and terms may change; live public EEA deployment eligibility remains unresolved. Configuration bounds do not themselves enforce requests or guarantee billing limits.

### AI-082 — Versioned Gemini prompt and structured request (28.4b.1)

- **Task / prompt:** Developer requested continuation of Gemini implementation after configuration passed CI #43, keeping the integration free of charge and offline during automated testing.
- **AI assistance:** Proposed separate prompt, schema and request factories; drafted `acquisition-v1` instructions, JSON serialization, bounded structured output, stateless request settings and 25 unit tests. Selected a static schema, English explanations and provider-default thinking behavior. Referred to Google's Interactions API and structured-output documentation during design; live compatibility remains to be verified.
- **Developer work:** Applied the four Java files and ran the local verification suite. No additional developer modifications were reported.
- **Files:** `GeminiPromptFactory.java`, `GeminiResponseSchema.java`, `GeminiRequestFactory.java`, `GeminiRequestFactoryTests.java`.
- **Verification:** Developer reported all 1,159 tests passing (1,134 + 25); previous configuration commit independently verified at CI #43. No live call, actual quota enforcement, measured accuracy or API acceptance is claimed. Prompt separation is not a guarantee against prompt injection. No API key was shared or required for these tests.

### AI-083 — Strict Gemini response parser (28.4b.2a)

- **Task:** Parse the expected Interactions API response into existing typed recommendations while preserving reported-model metadata and rejecting unsafe or malformed output.
- **AI assistance:** Proposed a dedicated strict Jackson tree parser, bounded response/output lengths, sanitized failure categories and parameterized offline tests. Separated parsing from transport and retained the existing business validator as the authority for candidate membership and uniqueness.
- **Developer work:** Added the four Java files, identified and corrected the misplaced exception class after IntelliJ reported cascading throwable-type errors, retained the original exception implementation and ran the test suite.
- **Verification:** Developer reported 1,277 passing tests, an increase of 118 over the previous baseline. CI #44 was independently verified for the preceding commit. No live Gemini calls or independent local execution by the assistant are claimed.
- **Files:** `GeminiProviderException.java`, `GeminiParsedResponse.java`, `GeminiResponseParser.java`, `GeminiResponseParserTests.java`.
- **Limitations:** Synthetic envelopes are not evidence of live API compatibility. Strict single-output-step policy may require evidence-based refinement. Character limits apply after receipt; HTTP byte bounds and actual request safeguards remain pending. No new dependency or migration.

### AI-084 — Gemini HTTP transport (28.4b.2b)

- **Task:** Implement the isolated HTTP transport using the existing request and response contracts, with sanitized failure mapping and offline verification.
- **AI assistance:** Proposed and supplied the dedicated RestClient adapter, JDK HTTP configuration and mock HTTP tests. Selected a fixed Google endpoint, header-based authentication, disabled redirects, bounded application reads, strict UTF-8 decoding and no application-level retries.
- **Developer work:** Applied the implementation, retained the existing property-registration configuration and ran local verification.
- **Files:** `GeminiHttpClient.java`, `GeminiHttpConfiguration.java`, `GeminiHttpClientTests.java`.
- **Verification:** Developer reported 1,328 passing tests (51 added). Previous commit independently verified at CI #45. No live Gemini requests or independent local test execution by the assistant are claimed.
- **Limitations:** Mock transport does not verify actual network behavior; overall execution deadline, underlying transport cleanup, quota/concurrency enforcement and live API compatibility remain outstanding. No billing activation or real API key is required for these tests.

### AI-085 — Gemini request admission safeguards (28.4c.1)

- **Prompt:** Proceed with request safeguards after the HTTP transport checkpoint, maintaining zero AI expenditure and focused commits.
- **AI contribution:** Designed and supplied the monotonic rolling-window limiter, idempotent permit, HTTP-client integration and deterministic concurrency and mocked transport tests. Chose a synchronized bounded timestamp queue rather than external infrastructure.
- **Developer changes and verification:** Developer integrated the supplied files and reported 1,361 passing tests (33 additional cases). No further code modifications were reported. Assistant independently verified CI #46 for the preceding commit, not independent local execution of the new suite.
- **Limitations:** Per-instance volatile quotas, no token-per-minute enforcement, shared RATE_LIMITED reason for local and remote limits, no live API verification. Execution deadline and actual network cleanup tests remain outstanding. Billing remains disabled and the stub remains active.

### AI-086 — Real network safeguards (28.4c.2)

- **Prompt:** Proceed with execution safeguards and real local HTTP verification.
- **AI contribution:** Supplied managed JDK client configuration and loopback tests for response deadlines, redirects, cleanup and permit recovery; retained synchronous RestClient instead of adding a separate executor.
- **Developer changes and verification:** Corrected test placement to src/test/java and the Jackson 3 JsonMapper import after compilation errors; discussed reorganizing Gemini tests. Reported all tests passing, with 1,378 expected and subsequent confirmed totals consistent with 17 new cases. No live calls or hard JVM-wide deadline claimed.

### AI-087 — Provenance persistence (28.4d.1)

- **Prompt:** Proceed with provenance persistence while retaining the combined commit workflow.
- **AI contribution:** Designed V7, provider enum, entity mappings and constructor/write-once validation, PostgreSQL constraints and entity/persistence tests. Preserved historical unknown provenance.
- **Developer verification:** Reported 1,449 passing tests (71 added). No independent local execution or separate migration replay against a pre-V7 production database is claimed.

### AI-088 — Provider-independent metadata contract (28.4d.2a)

- **Prompt:** Proceed with provider contract and stub integration.
- **AI contribution:** Supplied metadata and execution-result records, explicit stub identity and compatible default execute method; retained existing recommendation algorithm.
- **Developer verification:** Reported 1,485 passing tests (36 added, one more than the assistant's initial estimate). Gemini remains inactive.

### AI-089 — Analysis lifecycle provenance (28.4d.2b)

- **Prompt:** Proceed with commit size in mind.
- **AI contribution:** Supplied service lifecycle changes and 19 PostgreSQL integration cases covering pending metadata, success/failure, invalid recommendations, retries, stale recovery, authorization and human review independence. Proposed a combined backend commit rather than further accumulating presentation changes.
- **Developer verification:** Reported all 1,504 tests passing. Assistant independently verified CI #47 for the preceding commit. No live Gemini calls, accuracy evaluation, staff presentation verification or independent local execution by the assistant is claimed.

### AI-090 — Staff REST provenance (28.4d.2c.1)

- **Prompt:** Continue the provenance implementation with the existing service and REST contracts.
- **AI contribution:** Proposed four nullable DTO fields, staff history mapping and 17 integration cases without changing the execution service or member-facing exposure.
- **Developer work and verification:** Applied the code, ran the suite and corrected the two existing exact-schema assertions following regression failures. Confirmed 1,521 tests passing.

### AI-091 — Staff Thymeleaf provenance (28.4d.2c.2)

- **Prompt:** Continue with staff-facing provenance presentation and verify the browser workflow incrementally.
- **AI contribution:** Supplied the reusable fragment, guarded template changes and 12 MVC tests covering historical, stub and synthetic Gemini metadata and HTML escaping.
- **Developer work and verification:** Confirmed 1,533 tests passing; supplied screenshots of attempts #2513 and #4339 and independent older review-basis selection; confirmed mobile overflow check returned true and layout looked good. No live Gemini rendering or new comprehensive accessibility audit is claimed.

### AI-092 — Gemini provider adapter (28.4e.1)

- **Prompt:** lets proceed
- **AI contribution:** Inspected the committed contracts and supplied the unregistered adapter and 24 offline unit cases. Preserved configured versus reported model identity and existing failure propagation without retry or fallback.
- **Developer work and verification:** Applied implementation and reported all tests passing; expected total 1,557. No live request or independent assistant compilation is claimed.

### AI-093 — Conditional activation (28.4e.2)

- **Prompt:** lets proceed
- **AI contribution:** Supplied conditional HTTP/provider bean configuration, supported-provider validation, environment-backed selection, explicit stub CI configuration and 19 context tests. Chose to retain independent Gemini property validation in stub mode.
- **Developer work and verification:** Reported all tests passing; expected total 1,576. Confirmed stub startup, supplied logs of missing-key and invalid-provider startup failures (both exit code 1 with clean shutdown). Restoring stub mode was instructed. No live requests, billing change or live model accuracy evidence is claimed. New checkpoint CI remains pending.

### AI-094 — Live Gemini workflow verification (28.4f)

- **Date:** 2026-12-23.
- **Developer request:** Verify the real provider without enabling billing, then restore offline operation.
- **AI assistance:** Guided runtime configuration, inspection of persisted results, REST output and the human review record. Distinguished compatibility evidence from evaluation and cost guarantees.
- **Developer work and verification:** Configured the runtime key privately, executed the live request, supplied browser and SQL evidence, approved the suggestion and restored stub mode.
- **Evidence and limitations:**

On 2026-12-23, the developer enabled `AI_PROVIDER=gemini` in IntelliJ with a runtime-only key and model `gemini-3.5-flash-lite`. Existing synthetic suggestion #5201, Clean Code, used the description: “A practical book by Robert C. Martin about software development, clean coding principles, refactoring and writing maintainable Java applications. It would be a valuable addition to the library's technology and computing collection.” Analysis #4710 was created at 2026-12-23T18:15:49.762711Z and completed. PostgreSQL, the staff page and the staff REST detail response showed GEMINI, requested and reported model `gemini-3.5-flash-lite`, prompt `acquisition-v1`, category `TECHNOLOGY_COMPUTING` (Technology & Computing) at 0.95 confidence and an empty duplicate list. The developer reported approximately 10–15 seconds elapsed and 758 input / 51 output tokens. These are one observed request's reported values, not a latency benchmark, total billed-token measurement or accuracy estimate. Duplicate absence was not independently checked against the candidate set.

The librarian approved #5201 at 2026-12-23T18:24:31.930089Z (reviewer #1094), recording analysis #4710 as the review basis, the technology category, no confirmed duplicates and no review notes. The developer confirmed the member-facing approval. After restoring `AI_PROVIDER=stub` and removing the runtime key, the reviewed suggestion remained read-only with all three attempts (#4710 Gemini, #4339 stub, #2513 unknown historical provenance) and the human decision intact. The REST detail payload did not expose raw provider data or credentials. Queue removal, member-payload privacy and absence of catalog mutations were not independently rechecked for this particular live case. No expenditure was reported; billing must remain disabled. Local compatibility for one request does not establish general model quality, quota guarantees or permission for public EEA live-AI deployment. Use only permitted synthetic inputs and check current provider terms before further live requests.

### AI-095 — Analysis loading feedback and shutdown regression correction (28.4g)

- **Date:** 2026-12-23.
- **Developer request:** Add lightweight feedback during the observed analysis wait, without unnecessary UI complexity.
- **AI assistance:** Proposed progressive enhancement; drafted JavaScript, CSS, guarded template updater, nine MVC cases and the bounded shutdown-test correction.
- **Developer work:** Integrated the changes, manually tested the stub workflow and mobile layout, ran the regression suite, reported the shutdown failure and applied the test correction. Chose to omit further dedicated accessibility checks.
- **Verification and limitations:**

The existing synchronous Thymeleaf POST/Redirect/GET form now uses a small external JavaScript file and dedicated stylesheet for progressive loading feedback. On submission it shows “Analyzing...”, a spinner and an accessible status message, disables the submit button and prevents repeated submit events. The pageshow handler resets the state on browser navigation. The normal form action and CSRF token remain intact; reviewed suggestions have no loading controls. No asynchronous backend, dependency, migration or provider change was introduced.

The developer manually verified loading feedback, prevention of repeated clicks, normal state after completion, back navigation and the 390 × 844 mobile layout (overflow check true), using the stub. A short freeze/slow refresh under 3G throttling was observed and accepted. Exact network request counts were not supplied. Reduced-motion styling was retained, but reduced-motion and JavaScript-disabled behavior were not manually checked. Nine MVC cases cover resource references, form hooks/CSRF, initial markup, status attributes, existing button labels and reviewed states; these do not execute JavaScript. Live Gemini loading feedback has not yet been rechecked.

The first full run executed 1,585 tests with one failure in `AiProviderActivationTests.geminiHttpClientIsShutDownWhenContextCloses`: immediate termination was false. The test now uses `awaitTermination(Duration.ofSeconds(5))` before checking `isTerminated()`, retaining the existing Spring-managed shutdown behavior. The developer subsequently reported all 1,585 tests passing. No production shutdown change or independent local suite execution by the assistant is claimed.

### AI-096 — Live AI evaluation and architecture documentation

- **Date:** 2026-12-25.
- **Task:** Evaluate the implemented Gemini acquisition workflow against ten predefined cases using the existing local catalog. Include classification, duplicate detection, Croatian input, ambiguous descriptions and embedded instructions. Compare actual recommendations with expected results, preserve failed attempts and document the architecture and limitations without introducing unnecessary infrastructure or expenditure.
- **AI assistance:** Helped inspect the candidate retrieval rules, prepare test inputs and expected results, assess the returned recommendations and draft the evaluation document and ADR-002.
- **Developer work:** Inspected the local catalog and categories, configured the provider privately, submitted and analyzed the ten suggestions through the application, supplied browser results and database records, checked the first failure warning and restored stub mode after evaluation.
- **Changes and decisions:** Retained the existing implementation. Documented the false-positive duplicate, unsupported edition assumption, additional categories and cross-language retrieval limitation instead of introducing an untested threshold or semantic search infrastructure.
- **Verification:** Ten completed cases (six passes and four partial passes), with twelve persisted attempts including two failures recovered through manual retries. PostgreSQL records matched the displayed recommendations and provenance. The specific failure causes were not established. CI #50 passed for the preceding implementation commit. The evaluation does not establish general model accuracy or production reliability.
- **Files:** `docs/ai-evaluation.md`, `docs/adr/002-ai-integration-and-human-review.md`, `README.md`, `docs/decisions.md`, `docs/ai-usage.md`.

### AI-097 — Coverage and PostgreSQL test infrastructure (C.1-C.2)

- **Date:** 2026-12-25.
- **Task:** Establish the required service-layer coverage measurement and build enforcement, then add PostgreSQL-backed repository slice and full application Testcontainers tests without replacing the existing integration suite.
- **AI assistance:** Inspected the Maven configuration and existing repository, registration and REST tests; proposed JaCoCo configuration, Spring Boot service connections, test cases and verification commands; supplied the new test classes and reviewed the coverage XML.
- **Developer work:** Applied the Maven changes and test classes locally, checked resolved dependencies and Docker, ran the focused and full tests, verified the positive and negative coverage checks, copied the generated report and supplied the XML and working-tree status.
- **Changes and decisions:** Enforce 80% aggregate service line coverage, report the full application, retain existing database tests and use disposable PostgreSQL 17 containers for new slices and full-context tests. No production code changes.
- **Verification:** Developer reported all 1,597 tests passing (1,585 baseline plus eight repository slice and four full application tests). The 80% check passed and a temporary 100% check failed as expected. XML counters confirmed 97.59% service line coverage (1,819/1,864) and 95.50% application line coverage (3,419/3,580). Testcontainers 2.0.5 resolved successfully. The subsequent combined regression build passed [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156) at `201bd3e`; the assistant did not independently execute the local test suite.
- **Files:** `pom.xml`, `PostgresTestcontainersConfiguration.java`, `PostgresRepositorySliceTests.java`, `PostgresApplicationIntegrationTests.java`, `docs/coverage/`, `README.md`, `docs/decisions.md`, `docs/ai-usage.md`.

### AI-098 — Internationalization foundation (C.3)

- **Date:** 2026-12-25.
- **Task:** Introduce persistent English/Croatian language selection and translate shared navigation while preserving existing access rules and catalog search state.
- **AI assistance:** Proposed locale configuration, message bundle conventions, safe language links, shared navigation changes and regression tests. Diagnosed two XPath test errors caused by parsing rendered HTML as XML and supplied a targeted HTML assertion helper.
- **Developer work:** Integrated the configuration, templates, styles and tests, ran the regression suite, supplied the failing test output and applied the test correction. Checked language switching and navigation in the browser.
- **Changes and decisions:** Use cookie-based locale persistence, UTF-8 message bundles and centralized language links. Retain role-aware navigation and verify the current language separately in both switchers. The test correction does not change production HTML or add a dependency.
- **Verification:** Developer reported all 1,676 tests passing and successful manual navigation verification. Full application translation and locale-aware formatting remain pending. C.3 passed [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156) at `201bd3e`; no independent local test execution by the assistant is claimed.
- **Files:** `InternationalizationConfig.java`, `LanguageNavigationAdvice.java`, `application.properties`, `messages.properties`, `messages_hr.properties`, shared navigation fragments and styles, `InternationalizationIntegrationTests.java`, `LanguageNavigationAdviceTests.java`, `LocalizedNavigationTests.java`.

### AI-099 — Clock abstraction and date policy (C.5)

- **Date:** 2026-12-26.
- **Task:** Implement the clock decision from ADR-001 and establish deterministic business-date handling before circulation development.
- **AI assistance:** Reviewed existing date consumers and persistence mappings, proposed the shared clock configuration and supplied service changes and fixed-clock tests.
- **Developer work:** Integrated the configuration, service changes and tests in IntelliJ, ran the regression suite and checked physical-copy creation and editing in the browser.
- **Changes and decisions:** Use constructor-injected `Clock` with Europe/Zagreb for business dates. Preserve existing UTC audit timestamps and database mappings. Align demo loan due dates with the library calendar.
- **Verification:** Developer reported 1,707 passing tests (1,676 baseline plus five configuration, 21 calendar and five service cases) and successful manual regression checks covering current, past, future and optional acquisition dates. No migration or dependency was added. C.5 passed [Java CI #54](https://github.com/LeoBrcina/library-lending-system/actions/runs/51956367697) at `c952ebf`; no independent local test execution by the assistant is claimed.
- **Files:** `TimeConfig.java`, `BookCopyServiceImpl.java`, `DemoDataProvisioningService.java`, `TimeConfigTests.java`, `LibraryCalendarTests.java`, `BookCopyAcquisitionDateIntegrationTests.java`, `DemoDataProvisioningServiceTests.java`.

### AI-100 — Containerization and local hosting feasibility (C.6a-C.6c)

- **Date:** 2026-12-26.
- **Task:** Assess hosting constraints and package the application for local production-profile and resource-constrained execution before public deployment.
- **AI assistance:** Reviewed the existing configuration, proposed the Dockerfile, build exclusions, production profile and Compose overlays, and supplied verification commands. Helped resolve IDE health check inspection warnings and interpret resource measurements.
- **Developer work:** Created the files, validated Compose, built and started the image, checked logs, runtime identity and HTTP responses, performed manual browser tests and repeated measurements with CPU and memory limits.
- **Changes and decisions:** Use Java 25, a non-root runtime, environment-based database credentials, a bounded heap and connection pool, and separate Compose overlays. Retain stub mode for infrastructure checks and existing security settings.
- **Verification:** Developer reported a 52.2-second build, 7.454-second unrestricted startup and 134.187-second constrained startup. At 0.1 CPU and 512 MiB without extra swap, memory after manual checks was 357.2 MiB and mean catalog response was 744.96 ms (five requests). Constrained authentication took approximately five seconds. All sampled HTTP requests returned 200; manual checks passed and no OOM termination or unexpected restart was observed. The provisional startup target was missed. Public deployment, fresh remote migrations and sustained-load performance remain unverified. The preceding 1,707-test baseline passed CI #54; containerization subsequently passed CI #55. No new Java tests were added and no independent local execution by the assistant is claimed.
- **Files:** `Dockerfile`, `.dockerignore`, `application-prod.properties`, `compose.app.yaml`, `compose.render-test.yaml`.

### AI-101 — Initial administrator provisioning (C.6d.4c)

- **Date:** 2026-12-27–29.
- **Task:** Establish an initial cloud administrator without enabling development fixtures or committing credentials.
- **AI assistance:** Reviewed existing user, role, password encoding and startup conventions; proposed the transactional provisioning service, conditional runner and fourteen tests. Supplied runtime variable names and verification steps.
- **Developer work:** Implemented the classes and tests, reported 1,721 passing tests with `./mvnw clean verify`, committed the increment, configured Render secrets, deployed and verified administrator login and permissions.
- **Changes and decisions:** Validate details and BCrypt password length; preserve an existing enabled ADMIN, refuse account elevation and reactivation, disable bootstrap by default. No schema migration or dependency added.
- **Verification:** Eight unit, three PostgreSQL integration and three activation tests passed locally as reported. CI #56 passed at `adfc52b`. Render logs on December 29 confirmed account creation; manual administrator checks passed. Both bootstrap flags were subsequently disabled and six temporary variables removed. SQL before and after redeployment showed identical account IDs, roles, enabled flags and entity counts. See README for the baseline and configuration.
- **Files:** `AdminAccountBootstrap.java`, `AdminAccountProvisioningService.java` and their three test classes.

### AI-102 — Public hosting configuration and recovery verification (C.6d.2–6)

- **Date:** 2026-12-26–29.
- **Task:** Establish a zero-expenditure public deployment, validate migrations, persistence, bootstrap cleanup and real idle-wake behavior before circulation development.
- **AI assistance:** Proposed Render/Neon configuration and deployment checks, helped diagnose the initial TLS root certificate failure, recommended the JVM trust-store SSL factory without weakening verification, and advised using a fresh demo database for V4. Provided read-only SQL, curl commands and log interpretation. The assistant initially described the seven-migration demo deployment as the initial cloud deployment; the closure documentation corrects this distinction and the earlier catalog mean.
- **Developer work:** Configured the services and credentials, performed the actual deployments, browser/mobile checks, SQL verification, credential cleanup and timed HTTP requests. Supplied logs and observed results. No passwords were required in the conversation or documentation.
- **Verification:** Normal database applied six migrations; fresh demo applied seven, both at V7. Four account records and counts persisted across redeployment after bootstrap deactivation. On December 29 the first catalog request after approximately 25 minutes of inactivity returned HTTP 200 in 193.432226 seconds; runtime logs confirmed Spring Boot startup in 142.999 seconds. Five warm requests before and after averaged 527.51 and 911.66 ms respectively; all eleven returned HTTP 200. Neon suspension itself was not confirmed. CI #55 passed for containerization. These are developer measurements, not assistant-executed benchmarks or measured optimizations.
- **Changes and decisions:** Retain stub mode, manual deploy, TLS verification and bounded runtime configuration. Record the free-host limitation and require persistent job coordination and recovery. Public live AI remains unresolved; no billing or terms workaround was introduced.

### AI-103 — Correct public root and saved-request login regression (C.6d.5a.1–2)

- **Date:** 2026-12-29.
- **Task:** Investigate the developer's report of first administrator login returning HTTP 404 at `/?continue`, while direct `/login` and authenticated `/admin/users` worked.
- **AI assistance:** Inspected the committed security configuration, controllers and saved-request integration tests; identified the protected unmapped root. Proposed a public GET root redirect to `/catalog`, preserving existing success-handler and authorization behavior. Supplied full replacement security configuration, a new controller and seven integration cases.
- **Developer work:** Applied the correction, ran focused and complete tests, performed local browser checks, committed and deployed the fix, then confirmed deployed manual checks including role logins and public API access.
- **Verification:** Developer reported all 1,728 tests passing and successful local and deployed manual regression checks. CI #57 independently verified at `0323f4e`; deployment logs confirmed V7 without new migrations. No new dependencies or database migrations. The fix is scoped to the root, not all arbitrary nonexistent saved destinations.
- **Files:** `WebSecurityConfig.java`, `HomeController.java`, `HomeNavigationIntegrationTests.java`.

## Verification summary

### M1 — 2026-10-29 to 2026-10-30

| Area | Verified result |
|---|---|
| Development environment | Java 25.0.5, IntelliJ IDEA 2026.2.3 and Maven Wrapper 3.10.0. |
| Build | Initial Maven package completed successfully with tests skipped. |
| PostgreSQL | Docker container healthy; version 17.11 and expected database/user confirmed. |
| Spring Boot | Database connection and startup verified on port 8080. |
| HTTP | Root endpoint returned 404 before implementing controllers. |
| Git | Repository history and remote synchronization checked during M1. |
| Design | 11 wireframe layouts and three state variations reviewed; four PDF exports saved in GitHub. |

### M2 — 2026-11-05 to 2026-11-09

| Area | Verified result |
|---|---|
| V1 | 12 application tables created; selected uniqueness indexes inspected. |
| V2 | Reservation and loan-return constraints inspected in PostgreSQL. |
| V2 tests | Six manual negative SQL tests reported passing; full output not independently reviewed. |
| V3 | Three roles and ten categories verified through SQL queries. |
| JPA mappings | Five catalog domain classes created and committed. |
| Repositories | Four Spring Data JPA repositories created and committed. |
| Integration tests | Three catalog integration tests passed against PostgreSQL. |
| Local test suite | Four tests passed through Maven and IntelliJ. |
| Continuous integration | GitHub Actions build succeeded with four passing tests, as reported by the developer. |
| Git | Migration, domain, repository, test and CI workflow files are present on GitHub `main`. |
| Figma components | Eight native component sets and 36 variants inspected. |
| Desktop designs | Six high-fidelity desktop frames verified at 1440px width. |
| Mobile designs | Two high-fidelity mobile frames verified at 390px width. |
| Prototype | Main librarian navigation flow reported working in Figma presentation mode. |
| Contrast | Twenty extracted text/background combinations met the 4.5:1 threshold. |
| Design rationale | Drafted and added locally by the developer. |
| Prototype PDF | Eight pages confirmed by the developer; final two mobile pages visually inspected. |
| Documentation | README and AI usage log prepared for local review and commit. |

### M2 — 2026-11-11 to 2026-11-12

| Area | Verified result |
|---|---|
| Book Title management | Create, Details and Edit workflows manually tested by the developer. |
| Catalog navigation | Desktop and mobile title links, Add Book Title action and Edit navigation verified manually. |
| Form validation | Required fields, primary-category selection and invalid updates tested. |
| Missing titles | HTTP 404 behavior tested for Details and Edit requests. |
| Optional metadata | Missing ISBN, publisher, publication year and description displayed correctly. |
| Responsive layout | Catalog and management screens reviewed at desktop, tablet and mobile widths. |
| Book Title MVC tests | Existing tests extended to cover details and editing. |
| Book Title test suite | 42 tests reported passing after completing Step 18. |
| Book Title Git commit | Commit `9990882` confirmed on GitHub with seven changed files. |
| Book Copy values | Five conditions and five statuses accepted and implemented in Java. |
| Book Copy validation | Nine focused unit tests reported passing. |
| Full Maven verification | 51 tests reported passing after Step 19.1A. |
| Database changes | No new migration introduced for Step 19.1A. |
| Book Copy Git status | Changes subsequently included in the committed service checkpoint. |

### M2 — Physical-copy service verification, 2026-11-12

| Area | Verified result |
|---|---|
| Copy creation and retrieval | Seven PostgreSQL integration tests reported passing. |
| Copy metadata updates | Eight PostgreSQL integration tests reported passing. |
| Withdrawal and safe deletion | Ten lifecycle integration tests reported passing. |
| Maintenance release | Nine integration tests reported passing. |
| Historical integrity | Tests covered references from loans and reservations. |
| Pessimistic locking | Implemented for administrative copy modifications; concurrent circulation integration remains untested. |
| Build after Step 19.1B | 58 tests reported passing. |
| Build after Step 19.1C | 66 tests reported passing. |
| Build after Step 19.1D | 76 tests reported passing. |
| Build after Step 19.1E | 85 tests reported passing. |
| Final review | `POOR` condition handling corrected and regression-tested. |
| Database migrations | No new Flyway migrations introduced. |
| Git | Service implementation committed and pushed; CI passed as reported by the developer. |

### M2 — Physical-copy web verification, 2026-11-12 to 2026-11-13

| Area | Verified result |
|---|---|
| Inventory listing | Physical-copy details, statuses and inventory counts displayed on Book Title Details. |
| Add Physical Copy | Form, required fields, optional date and service-derived initial status manually verified. |
| Acquisition-date validation | Future dates rejected in creation and editing; regression tests reported passing. |
| Edit Physical Copy | Prefilled form, metadata changes and protected-status restrictions tested. |
| Maintenance release | Repaired copies released through POST; status and availability changes checked. |
| Withdrawal | Confirmation, cancellation, success feedback and retained withdrawn records verified. |
| Permanent deletion | Confirmation, cancellation, eligible deletions, success feedback and inventory count updates verified. |
| Validation presentation | Duplicate field-level messages removed from Physical Copy forms. |
| Responsive interface | Mobile inventory table scrolling and confirmation pages manually checked. |
| Design review | Local Dark Reader overrides identified and disabled; underlying green and ivory palette confirmed. |
| Historical deletion protection | Service tests cover historical references; no matching loan records found during manual SQL inspection. |
| Local build | Full Maven verification reported passing after the final Delete styling correction. |
| Git and CI | Completed Physical Copy management committed and pushed; GitHub Actions passed as reported by the developer. |

### M2 — Remaining persistence verification, 2026-11-13 to 2026-11-14

| Area | Verified result |
|---|---|
| User and Role persistence | Eight PostgreSQL integration tests passed. |
| User role associations | Multiple role assignments and association removal tested. |
| User email uniqueness | Case-insensitive lookup and duplicate rejection tested. |
| User role fetching | Entity-graph retrieval tested. |
| Circulation persistence | Nine PostgreSQL integration tests passed. |
| Reservation persistence | FIFO ordering and duplicate active reservation rejection tested. |
| Loan persistence | Active-loan uniqueness and optimistic-lock behavior tested. |
| Fine persistence | Daily accrual persistence and duplicate date rejection tested. |
| Purchase Suggestion persistence | Member associations, review information and status queries tested. |
| AI Result persistence | Pending results, multiple analysis records and processing-status queries tested. |
| JSONB mapping | Structured category and duplicate-candidate data saved and retrieved from PostgreSQL. |
| Timestamp precision | Review timestamp test corrected to use PostgreSQL microsecond precision. |
| Full Maven verification | 158 tests passed with `./mvnw clean verify`, as reported by the developer. |
| Git | Commits `9838fdd`, `54775c2` and `507ec60` pushed to `main`. |
| Continuous integration | GitHub Actions passed after the latest persistence commit, as reported by the developer. |
| Database migrations | No new migrations required for Steps 19.3A–19.3C. |

### M2 — Book Title lifecycle verification, 2026-11-14

| Area | Verified result |
|---|---|
| Book Title deactivation | Eligible titles can be deactivated while active circulation and protected copy states prevent deactivation. |
| Book Title deletion | Eligible titles without physical copies or reservation history can be deleted. |
| Category associations | Deleting a title preserves shared category records. |
| Confirmation workflows | Deactivate and Delete confirmation pages and POST actions covered by MVC tests and manual checks. |
| Concurrency | Automated test covers coordination between Book Title deactivation and Physical Copy creation using parent-row locking. |
| Additional tests | 23 tests added after the previous 158-test checkpoint. |
| Full Maven verification | 181 tests passed with `./mvnw clean verify`, as reported by the developer. |
| Manual verification | The developer reported all Book Title lifecycle scenarios passing. |
| Git | Implementation committed and pushed as `2da618f`. |
| Continuous integration | GitHub Actions passed after the lifecycle commit, as reported by the developer. |
| Database migrations | No additional Flyway migration required. |

### Authentication and registration — 2026-12-11

| Area | Verified result |
|---|---|
| Login and logout | Developer manually verified form login, logout and session behavior. |
| Access restrictions | MEMBER received HTTP 403 for protected management pages; LIBRARIAN and ADMIN permissions covered by HTTP tests. |
| CSRF | MVC tests covered rejected requests without a token and accepted authorized requests with a token. |
| Role-aware catalog | Sidebar, listing and book-details management controls covered by MVC tests and manual review. |
| Public registration | Registration form, validation, duplicate handling, successful redirect and login manually verified. |
| PostgreSQL persistence | Integration tests verified MEMBER role, enabled state, password hashing and case-insensitive email handling. |
| Constraint translation | Unit tests simulated email and unrelated database constraint violations. |
| Full Maven verification | Developer reported 247 passing tests with `./mvnw clean verify`. |
| Git | Authentication and HTTP security work committed as `a342e09`; registration changes awaiting commit. |

### Catalog service authorization and browser verification — 2026-12-15

| Area | Verified result |
|---|---|
| Method security | `@EnableMethodSecurity` verified with a protected test-only service. |
| Book Title service | Four write operations restricted to LIBRARIAN/ADMIN; public reads preserved; direct role tests passed. |
| Physical Copy service | Five write operations restricted to LIBRARIAN/ADMIN; two public reads preserved; direct role tests passed. |
| Concurrency | Existing parent-row locking test continued to pass after explicit security context propagation. |
| Business regression | Existing catalog lifecycle, validation and PostgreSQL integration tests remained passing. |
| Full Maven verification | Developer reported 274 tests passing with `./mvnw clean verify`, zero failures and zero errors. |
| Browser verification | Developer reported successful checks of anonymous, MEMBER, LIBRARIAN and ADMIN workflows. |
| Login troubleshooting | Wrong database caused by active `demo` profile; normal development datasource restored expected account logins. |
| Deployment and CI | No new production deployment or post-change GitHub Actions run claimed at this checkpoint. |

### Thymeleaf Security dialect and catalog role visibility — 2026-12-15

| Area | Verified result |
|---|---|
| Catalog list | `sec:authorize` restricts Add Book Title; rendered output tested for anonymous, MEMBER, LIBRARIAN and ADMIN. |
| Shared sidebar | Staff-only navigation uses `sec:authorize`; role-visibility MVC tests and developer manual checks passed. |
| Shared account header | Login state and signed-in email rendered through the dialect; MVC tests and developer manual checks passed. |
| Book Title Details | Catalog and copy-management controls use role checks with existing title/copy state checks; six new MVC tests passed. |
| Correction | Java syntax error in the initially proposed new MVC test class corrected and verified by the developer. |
| Full Maven verification | Developer reported 286 tests passing with `./mvnw clean verify`. |
| GitHub Actions | Prior service-authorization commit `d3ee6afb` passed CI run #26; the subsequent Thymeleaf increment has not yet been pushed or CI-verified. |

### ADMIN-only account management — 2026-12-15

| Area | Verified result |
|---|---|
| Service listing | ADMIN-only, safe user DTO, roles and status; 291 tests passed after listing increment. |
| Account state | Locked ADMIN-only enable/disable operations, ADMIN-account protection and no-op updates; 300 tests passed after this increment. |
| HTTP and UI | ADMIN-only endpoints, CSRF-protected POST actions and role-restricted links covered by 17 MVC tests. |
| Responsive correction | Screenshots identified a hidden mobile table; account cards and standalone mobile shortcut were added, and the developer reported the result good. |
| Full Maven verification | Developer reported 317 tests passing with `./mvnw clean verify`. |
| CI | Previous Thymeleaf commit `993d358` passed run #27; this increment awaits GitHub Actions after push. |
| Remaining limitation | Disabled accounts cannot start new sessions, but an existing authenticated session is not automatically revoked. |

### Shared mobile navigation — 2026-12-15

| Area | Verified result |
|---|---|
| Menu | Native mobile disclosure menu and role-restricted destinations rendered through the shared header. |
| Responsive behavior | Developer manually checked the mobile navigation and reported it working. Desktop sidebar retained. |
| Automated tests | Six new MVC tests; developer reported 323 passing in the full `./mvnw clean verify` run. |
| CI | Previous ADMIN increment `eafb557` passed GitHub Actions run #28; Step 23 awaits push and CI. |

### Disabled-account session enforcement — 2026-12-16

| Area | Verified result |
|---|---|
| Filter unit tests | Six new tests passed; developer reported 329 tests in the full suite after Step 24.1. |
| Real authenticated sessions | Three new PostgreSQL-backed MockMvc tests passed: existing-session rejection after disable, public-catalog rejection and fresh login denial/re-enablement. |
| Manual browser check | Normal Brave and Private Brave maintained separate sessions; librarian was rejected after ADMIN disable, and a fresh login worked after enable. |
| Full Maven verification | Developer reported 332 passing tests with `./mvnw clean verify`. |
| CI | Step 24 committed as `de208e8` and passed GitHub Actions run #30. |
| Scope | Revocation on the affected user's next request, not proactive invalidation of all idle sessions. |

### Read-only REST API — 2026-12-16

| Area | Verified result |
|---|---|
| Public routes | Four GET endpoints for title search/details and nested copy list/details. |
| Response contracts | Dedicated API records; consistent pagination across five operational REST collections; no direct JPA entity serialization. |
| Errors | API-scoped 400 invalid input and 404 missing title/copy `ProblemDetail` responses. |
| Automated tests | 25 new `@WebMvcTest` tests: 8 search, 6 details and 11 copy endpoints. The full-suite target is 357 tests after this increment. |
| Manual checks | Developer reported JSON search/details and error responses working, with existing Thymeleaf catalog unaffected. |
| CI | Step 25 committed as `ffce648` and passed GitHub Actions run #31. |

### REST write operations — 2026-12-16

| Area | Verified result |
|---|---|
| Protected routes | Nine new session-authenticated, CSRF-protected Book Title and Physical Copy write routes, restricted to LIBRARIAN and ADMIN. |
| Response contracts | 201 with Location and JSON for creation; 200 for updates/release/withdrawal; 204 for deactivation/deletion. |
| Error handling | 400 request validation; 404 missing resources; 409 duplicate inventory or disallowed lifecycle transition, through API-scoped `ProblemDetail`. |
| Automated tests | 103 new MVC tests (9 + 13 + 18 + 15 + 19 + 29). Developer reported full `./mvnw clean verify` success; expected total 460. |
| Manual title checks | Created, updated, deactivated and deleted disposable Book Titles; verified persistence and 404 after deletion. |
| Manual copy checks | Created and edited Copy 5183; verified maintenance conflict, repair/release, withdrawal, deletion and GET/list after deletion. |
| CI | Step 26 committed as `a41ea89` and passed GitHub Actions Java CI #32. |
| Limitations | No new loan/reservation workflow was exercised manually. REST uses session login and CSRF; API-specific 401 behavior remains pending. |

### OpenAPI and Swagger UI — 2026-12-17

| Area | Verified result |
|---|---|
| Generated specification | OpenAPI 3.1; seven `/api/v1` paths and 13 operations, excluding Thymeleaf and administration routes. |
| Swagger UI | Loaded in the developer's browser; public documentation and generated configuration endpoints verified. |
| Contract quality | API title/version, controller tags, accurate success/error responses, parameters, schema descriptions and allowed condition/status values documented. |
| Security documentation | `JSESSIONID` session cookie, `X-CSRF-TOKEN` header, LIBRARIAN/ADMIN write requirements and existing 302/403 behavior; no JWT claim. |
| Automated tests | Nine OpenAPI integration tests in the final suite (four from Step 27.1 and five more from Step 27.2); developer confirmed 469 passing locally. |
| Manual interaction | Developer used authenticated Swagger UI with a real CSRF token to create a disposable Physical Copy through POST successfully. |
| CI | Step 27 commit `3769b33` passed GitHub Actions Java CI #33. |

### Purchase suggestion submission — 2026-12-18

| Area | Verified result |
|---|---|
| Authenticated submission | Service resolves the current MEMBER account from database email and requires it to be enabled; membership is not accepted from client input. |
| Validation and persistence | Required title and description have bounded lengths, are trimmed, and persist as PENDING using the existing schema. |
| Tests | Developer reported 12 Mockito unit tests, six Spring/PostgreSQL integration/method-security tests and full Maven verification passing; expected total 487. |
| CI | Step 28.1a commit `74772ba` passed GitHub Actions Java CI #34. |

### Purchase suggestion review — 2026-12-18

| Area | Verified result |
|---|---|
| Schema | Developer confirmed Flyway V5 applied successfully; nullable review notes and final-decision consistency constraints added. Demo-only V4 remains separate. |
| Review service | LIBRARIAN/ADMIN queue, details and final APPROVED/REJECTED decisions implemented. Review notes are optional and bounded; reviewer identity is derived from an enabled authenticated account. |
| Concurrency | Two-transaction test passed locally; only one competing review succeeded. No concurrent production-load measurement is claimed. |
| Automated tests | Developer reported 489 passing after 28.1b.1 and 517 after 28.1b.2, including 28 new service/concurrency tests. |
| CI | Step 28.1b commit `90d4880` passed GitHub Actions CI #35. |

### Offline AI analysis — 2026-12-18

| Area | Verified result |
|---|---|
| Stub | 12 new unit tests; deterministic offline behavior. |
| Retrieval and validation | 12 validator unit and six PostgreSQL integration tests. |
| Workflow | 15 integration tests covering persistence, transaction boundaries, authorization, failure/retry, stale recovery and manual review independence. |
| Regression | Developer confirmed 562 passing tests; 45 new tests in Step 28.2. |
| CI | Step 28.2 passed [Java CI #36](https://github.com/LeoBrcina/library-lending-system/actions/runs/50385846715) at `7fd3a84`. |
| Scope | No live provider calls, UI/REST, formal evaluation or migration. |

### Member purchase suggestion workflow — 2026-12-19

| Area | Verified result |
|---|---|
| History | 12 new Spring/PostgreSQL integration tests; ownership, ordering, status and role checks. |
| Web | 24 controller and five navigation MVC tests; validation, CSRF, role restrictions, escaping and PRG. |
| Browser | Developer reported successful checks and corrected stylesheet filename; Clean Code suggestion #961 submitted locally. |
| Regression | Developer confirmed 603 passing tests, 41 added in Step 28.3a. |
| CI | Step 28.3a passed [Java CI #37](https://github.com/LeoBrcina/library-lending-system/actions/runs/50431643346) at `2a91141`. |

### Staff acquisition and offline AI workflow — 2026-12-19

| Area | Verified result |
|---|---|
| Staff MVC | 26 new tests; queue/details, role restrictions, navigation and error mapping. |
| AI history | 27 PostgreSQL integration tests; snapshots, ordering, isolation, mapping and persisted staff authorization. |
| AI MVC | 22 new tests; explicit execution, CSRF, read-only GET, retry/conflict handling and history rendering. |
| Browser | Developer confirmed desktop/mobile checks; screenshot shows two attempts and latest completed #629 for suggestion #961, Technology & Computing at 90.0% heuristic confidence, no identified duplicates. |
| Regression | Developer confirmed 678 passing tests (75 added since CI #37); CI #38 passed. |
| Regression | Developer confirmed 799 passing tests (121 added since CI #38). |
| CI | Steps 28.3b–28.3c passed [Java CI #38](https://github.com/LeoBrcina/library-lending-system/actions/runs/50475001722) at `d1e0450`; Step 28.3d passed [Java CI #39](https://github.com/LeoBrcina/library-lending-system/actions/runs/50478711522) at `d8ad26b`. |
| Scope | Offline stub only, no live AI evaluation or new migration. |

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

### Steps 28.4f–28.4g — Live workflow and loading feedback (2026-12-23)

Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved. See AI-094 and AI-095 for the observed request, human decision, browser checks and corrected regression failure.

### AI-104 — Shared REST pagination, regression and Phase C closure (C.4)

- **Date:** 2026-12-30.
- **Developer objective:** Complete shared pagination and sorting
  infrastructure for existing operational REST collections before
  starting circulation implementation.
- **AI contribution:** Reviewed current repository, service, controller
  and integration test sources; proposed shared pagination validation
  and response mapping; supplied replacement Java files, database
  integration tests, MVC contract tests, OpenAPI regression tests
  and guarded updates to existing workflow assertions.
- **Developer contribution:** Applied and reviewed the changes in the
  local project, executed Maven verification, performed browser and
  Swagger smoke checks, resolved integration regressions, committed
  each increment and pushed the verified implementation to GitHub.
- **Implementation:** Added database-level pagination for physical
  copies, member suggestions, pending staff acquisitions and AI
  analysis history; integrated existing title search with shared
  pagination infrastructure. Preserved fixed business ordering,
  authorization, parent and member scoping, scoped total counts,
  provider provenance and existing MVC methods.
- **Corrections:** Initial regression runs exposed existing array-based
  assertions that required updating, and an OpenAPI sort parameter
  default that required an explicit schema annotation. During the
  physical-copy service replacement, the assistant unintentionally
  changed the title lookup in maintenance release to a pessimistic
  lock. The assistant disclosed the discrepancy, compared the
  committed source against its pre-pagination version and recommended
  restoring the original behavior. The developer applied the isolated
  correction in `817fec7`. Lock-order design remains a D.1 task.
- **Verification:** Developer reported successful local automated
  regression and manual smoke checks. Expected cumulative baseline:
  1,957 tests. The assistant independently checked GitHub commit
  contents and successful CI results, but did not independently
  execute the developer's local Maven build.
- **Coverage evidence:** Developer-provided JaCoCo counters show
  3,684/3,850 application lines (95.69%), 935/1,118 application
  branches (83.63%), 13,247/13,911 application instructions (95.23%)
  and 767/793 application methods (96.72%). Service counters show
  1,870/1,914 lines (97.70%), 634/718 branches (88.30%),
  6,890/7,086 instructions (97.23%) and 303/305 methods (99.34%).
  The developer refreshed `docs/coverage/` from the generated
  JaCoCo report.
- **Workflow improvement:** The developer questioned the need to
  manually repeat numerous automated scenarios. Agreed to use
  representative smoke checks for bounded increments while retaining
  comprehensive automated tests and broader verification for new
  business workflows and milestone acceptance.
- **Limitations:** Offset pagination is not a cross-request snapshot.
  Existing MVC collections remain unpaginated. No live AI provider
  requests, deployment changes, database migrations, circulation
  services or scheduled jobs were introduced by C.4.

| Increment | Commit | CI result |
|---|---|---|
| Shared pagination infrastructure | `d9a83cd` | #59 passed |
| Book Title integration | `00df360` | #60 passed |
| Physical Copy service pagination | `8e5e838` | #61 passed |
| Physical Copy REST pagination | `a04eae0` | #62 passed |
| Member suggestion service pagination | `b492bd0` | #63 passed |
| Member suggestion REST pagination | `d909c4e` | #64 passed |
| Staff acquisition queue service pagination | `afdeb70` | #65 passed |
| Staff acquisition queue REST pagination | `9b5a61c` | #66 passed |
| AI analysis history service pagination | `c474981` | #67 passed |
| AI analysis history REST pagination | `019ea70` | #68 passed |
| Maintenance-release lookup correction | `817fec7` | #69 passed |

CI runs #61-66 were initially delayed in the GitHub Actions queue.
They subsequently completed successfully without changing the CI
configuration.

Final implementation checkpoint:
[Java CI #69](https://github.com/LeoBrcina/library-lending-system/actions/runs/52835150388).

## Remaining work

The database migrations, permanent reference data, JPA mappings, repositories, Book Title management screens, Book Copy service operations, physical-copy management screens, integration tests and GitHub Actions CI workflow are in place.

All 12 application tables have the required JPA persistence mappings, including the `UserRoles` join table represented through the existing many-to-many relationship. The remaining persistence work concerns future application features rather than unmapped tables.

Book Title creation, editing, deactivation and deletion are implemented through the web interface. Physical Copy creation, editing, withdrawal, maintenance release and deletion are also implemented. The parent-child catalog management functionality has passed local automated verification and the developer's manual checks.

The developer previously verified the Figma share link and clickable flow. A final audit of the existing prototype PDF remains before submission; the Figma artifact does not hold up Step 28 development.

Circulation services, administrator role assignment, scheduling and full application internationalization remain pending. The public Render/Neon demonstration deployment is operational. C.6 hosting feasibility is verified, including cloud administrator provisioning, bootstrap deactivation, persistence, root navigation and idle-wake recovery (AI-101–103). The developer reports 1,728 passing tests; [Java CI #55](https://github.com/LeoBrcina/library-lending-system/actions/runs/51970281712) at `9b64956`, [Java CI #56](https://github.com/LeoBrcina/library-lending-system/actions/runs/52110041650) at `adfc52b` and [Java CI #57](https://github.com/LeoBrcina/library-lending-system/actions/runs/52569518392) at `0323f4e` passed. C.4 pagination and sorting is verified (AI-104). D.1 circulation transaction and lock-order design is next. Public live-AI deployment eligibility remains unresolved. Shared navigation and language persistence are verified in C.3 (AI-098; [Java CI #53](https://github.com/LeoBrcina/library-lending-system/actions/runs/51841970156)). The shared clock and business calendar are verified in C.5 (AI-099; [Java CI #54](https://github.com/LeoBrcina/library-lending-system/actions/runs/51956367697)). Local containerization and constrained operation are verified in C.6a-C.6c (AI-100); the public Render/Neon demonstration deployment is verified in C.6d. Public live-AI deployment eligibility remains unresolved. Step 28.1a submission service passed GitHub Actions CI #34. Step 28.1b staff review and V5 passed CI #35. Step 28.2 passed [Java CI #36](https://github.com/LeoBrcina/library-lending-system/actions/runs/50385846715) at `7fd3a84`. Step 28.3a passed [Java CI #37](https://github.com/LeoBrcina/library-lending-system/actions/runs/50431643346) at `2a91141`. The developer reported 678 passing tests after Steps 28.3b–28.3c: 603 baseline plus 26 staff MVC tests, 27 PostgreSQL analysis-history integration tests and 22 AI MVC tests. That increment passed [Java CI #38](https://github.com/LeoBrcina/library-lending-system/actions/runs/50475001722) at `d1e0450`. Step 28.3d adds 121 tests: 20 persistence, 26 confirmation-resolver integration, 19 transactional review, 23 form/category and 33 review MVC tests. The developer confirmed all 799 tests passing locally and successful manual browser checks. Step 28.3d passed [Java CI #39](https://github.com/LeoBrcina/library-lending-system/actions/runs/50478711522) at `d8ad26b`. Step 28.3e passed [Java CI #40](https://github.com/LeoBrcina/library-lending-system/actions/runs/51160248356) at `0506c6c` with 1,088 locally passing tests (289 added since Step 28.3d). Step 28.3f passed [Java CI #41](https://github.com/LeoBrcina/library-lending-system/actions/runs/51167955611) at `9fcade5` with 1,096 locally passing tests. Step 28.3g passed [Java CI #42](https://github.com/LeoBrcina/library-lending-system/actions/runs/51172489175) at `bc2fa02` with 1,106 locally passing tests. Step 28.4a.1 passed [Java CI #43](https://github.com/LeoBrcina/library-lending-system/actions/runs/51374244134) at `6c088bd` with 1,134 locally passing tests. Step 28.4b.1 passed [Java CI #44](https://github.com/LeoBrcina/library-lending-system/actions/runs/51377581462) at `4ea4fea` with 1,159 locally passing tests. Step 28.4b.2a passed [Java CI #45](https://github.com/LeoBrcina/library-lending-system/actions/runs/51381089458) at `4675cbf` with 1,277 locally passing tests. Step 28.4b.2b passed [Java CI #46](https://github.com/LeoBrcina/library-lending-system/actions/runs/51384102156) at `2f57792` with 1,328 locally passing tests. Step 28.4c.1 passed [Java CI #47](https://github.com/LeoBrcina/library-lending-system/actions/runs/51385969725) at `974b8b6` with 1,361 locally passing tests. Steps 28.4c.2–28.4d.2b passed [Java CI #48](https://github.com/LeoBrcina/library-lending-system/actions/runs/51393647036) at `1169fac` with 1,504 locally passing tests (143 additional cases). Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved.

The required test categories and initial service coverage are locally verified in C.1-C.2 (AI-097). Continue testing new workflows, broaden concurrency verification and collect performance measurements. Final deployment acceptance remains pending; the public demonstration deployment is operational.

The M2 Figma work includes reusable components, desktop and mobile screens, a clickable prototype, contrast measurements, design rationale and PDF export. The implemented application's accessibility and functional behavior must be tested separately from the prototype.

Shared mobile navigation and disabled-account session enforcement are implemented and checked. Disabled user sessions are rejected on their next request, not proactively terminated everywhere. The Book Title/Physical Copy API has four public reads and nine protected writes; Springdoc documents all 13 routes. Steps 28.1a–28.1b add secured member submission and staff review services, including V5 integrity rules and row locking. The offline AI stub/provider workflow passed CI #36. The member submission and history web interface is locally verified with 603 total passing tests. Staff queue/details and offline AI presentation are locally verified. Human confirmation and final decision UI are locally verified with 799 tests. Purchase-suggestion REST access passed CI #40 with 1,088 local tests; Step 28.3f adds eight regression tests and bounded Figma alignment, CI #41 passed. Step 28.3g adds ten login regression tests; all 1,106 tests pass locally, browser account switching is verified and CI #42 passed. Step 28.4a.1 adds 28 configuration tests (1,134 locally passing; CI #43 passed). Step 28.4b.1 adds 25 offline prompt/schema/request tests (1,159 locally passing; CI #44 passed). Step 28.4b.2a adds 118 offline parser cases (1,277 locally passing; CI #45 passed). Step 28.4b.2b adds 51 offline HTTP cases (1,328 locally passing; CI #46 passed). Step 28.4c.1 adds 33 safeguard tests (1,361 locally passing; CI #47 passed). Steps 28.4c.2–28.4d.2b add 143 network and provenance cases, bringing the local baseline to 1,504. Steps 28.4d.2c–28.4e.2 passed [Java CI #49](https://github.com/LeoBrcina/library-lending-system/actions/runs/51402753328) at `0861c85`; the developer reported successful local verification with an expected baseline of 1,576 tests. Steps 28.4f–28.4g passed [Java CI #50](https://github.com/LeoBrcina/library-lending-system/actions/runs/51412054981) at `cded44b` with 1,585 locally passing tests (nine additional MVC cases). Step 28.5 completed ten local live evaluation cases and ADR-002. Public live-AI deployment remains unresolved.
