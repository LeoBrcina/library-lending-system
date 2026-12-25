# ADR-002: AI Integration and Human Review

**Status:** Accepted (implemented and locally evaluated)  
**Date:** 2026-12-25  
**Project:** P03 Library Lending System  
**Milestone:** M3

## 1. Context

The Library Lending System allows members to submit purchase suggestions for books that they would like the library to acquire.

The application uses artificial intelligence to recommend relevant library categories and identify potential duplicate titles within the existing catalog.

The main challenges are obtaining structured and usable recommendations, limiting incorrect or unsupported AI output, handling external service failures and preserving the librarian's authority over acquisition decisions.

The AI integration must support both the Thymeleaf interface and REST API. Automated tests must remain independent of external service availability and API credentials.

The project also aims to avoid additional service expenditure.

## 2. Decision

### 2.1 AI provider

Google Gemini was selected as the external AI provider.

The model is configurable through the application environment. The implemented integration was locally verified and evaluated using `gemini-3.5-flash-lite`.

The application communicates with Gemini through its Interactions API using Spring RestClient and a dedicated JDK HTTP client.

The model is not embedded directly into the acquisition business logic, allowing the provider or model to be changed without redesigning the purchase suggestion workflow.

### 2.2 Provider abstraction

The application defines the `PurchaseSuggestionAiProvider` interface with two implementations:

- `StubPurchaseSuggestionAiProvider` for deterministic offline recommendations.
- `GeminiPurchaseSuggestionAiProvider` for external AI execution.

The active provider is selected through the `AI_PROVIDER` environment variable.

Stub mode is the default and does not require external credentials. Continuous integration also explicitly uses the stub.

Gemini mode requires an API key at startup. Unsupported provider values and incomplete Gemini configuration prevent application startup.

The application does not silently switch to another provider when an analysis fails.

This separation allows acquisition services, persistence and web functionality to be tested without making external API requests.

### 2.3 Analysis input and catalog retrieval

Each analysis receives the following information:

- Suggested book title.
- Member's description.
- Existing library category codes and names.
- Relevant catalog titles, including their identifiers, authors and ISBNs.

The application retrieves up to 30 catalog candidates using normalized title-word overlap. Exact normalized title matches receive priority, followed by the number of shared words and the catalog identifier.

The candidate selection includes inactive titles because these records may still represent relevant bibliographic matches.

Gemini is not expected to know the contents of the library catalog independently.

This approach limits the amount of information sent to the provider while providing relevant context for duplicate detection.

The retrieval mechanism does not guarantee that all relevant titles will be found. Translated titles, alternative names and titles without shared words may be missed.

### 2.4 Prompt and structured output

The application separates system instructions from the serialized suggestion and catalog data.

The system prompt is versioned as `acquisition-v1`.

Member-provided content is treated as untrusted input rather than instructions that may modify the provider's assigned task.

Gemini is instructed to return a structured JSON object containing:

- Up to three category recommendations with category codes and confidence scores.
- Up to five potential duplicate recommendations with catalog title identifiers, similarity scores and explanations.

Both recommendation collections are required, but they may be empty when insufficient evidence is available.

Confidence and similarity scores must be between zero and one.

The scores are advisory estimates and are not treated as calibrated probabilities.

### 2.5 Response validation

External AI responses are not trusted automatically.

The Gemini response parser validates the response structure, processing status, data types and required fields.

A separate business validator verifies that:

- Recommended categories exist in the supplied category collection.
- Duplicate identifiers belong to the supplied catalog candidate collection.
- Recommendation limits are respected.
- Categories and duplicate identifiers are not repeated.
- Scores are within their permitted range.
- Duplicate explanations satisfy the required length restrictions.

Malformed or invalid recommendations are rejected rather than partially persisted.

Structural validation does not guarantee that a recommendation is semantically correct. A valid catalog identifier may still represent an incorrect duplicate recommendation.

The librarian remains responsible for assessing recommendation quality.

### 2.6 Analysis lifecycle and transaction boundaries

Each analysis is stored as a separate AiSuggestionResults record associated with its purchase suggestion.

An analysis may have one of three processing states:

- PENDING
- COMPLETED
- FAILED

The application creates the pending analysis record within a database transaction before executing the AI provider.

External provider execution takes place outside the database transaction to avoid holding database locks and connections during network requests.

A separate transaction records the final result.

The application uses database locking to coordinate conflicting operations against the same purchase suggestion and prevent competing analysis attempts.

Interrupted pending attempts may be recovered after the configured recovery interval.

A late provider response cannot overwrite an analysis attempt that has already been finalized or recovered.

Previous successful and failed attempts remain available as analysis history.

### 2.7 Analysis provenance

Each newly created analysis records its provider identity.

Gemini analyses also record the requested model, prompt version and reported model when available.

The requested model and prompt version are captured before provider execution.

Historical records without provenance remain unchanged rather than being assigned an assumed provider identity.

Flyway V7 introduces the corresponding database columns and consistency constraints.

Provenance is displayed in the staff interface and exposed through staff analysis REST responses.

This makes it possible to distinguish recommendations produced by different providers or model configurations and identify the analysis used during human review.

### 2.8 Human review

AI recommendations are advisory.

Members may submit purchase suggestions, while librarians and administrators may initiate analysis and perform the final review.

Staff may select a completed analysis as the basis for their decision or perform an independent manual review.

The reviewer explicitly confirms relevant categories and genuine duplicate matches before recording an approval or rejection.

The application stores:

- Final decision.
- Reviewer identity.
- Review timestamp.
- Optional review notes.
- Selected analysis identifier, when applicable.
- Confirmed category and duplicate information.

The selected analysis does not have to be the most recent attempt.

A failed analysis does not prevent manual review.

Neither AI analysis nor approval of a purchase suggestion automatically creates a catalog record or purchases a book.

Final decisions cannot be changed through the existing review interface.

### 2.9 Failure handling and request limits

The Gemini integration uses configurable connection and read timeouts, bounded response processing and sanitized error handling.

HTTP redirects are disabled and the external API destination is fixed.

The default request admission limits are:

- Two concurrent requests.
- Five requests within a rolling 60-second period.
- Fifty requests within a rolling 24-hour period.

All admitted attempts count towards the request limits, including unsuccessful attempts.

The application does not automatically retry failed requests. Authorized staff may initiate a new attempt manually.

The limits are maintained in memory and apply to the individual application instance. They reset when the application restarts and do not enforce a project-wide token or spending limit.

The existing synchronous form submission workflow is retained. The staff interface displays loading feedback and prevents repeated submissions while an analysis request is being processed.

### 2.10 Credentials, privacy and deployment

The Gemini API key is supplied through the runtime environment and must not be committed to the repository.

The provider receives suggestion content, category information and relevant bibliographic records. Account email addresses, password hashes, reviewer identities and borrowing histories are not intentionally included in the analysis input.

Suggestion descriptions remain free-text fields and may contain information entered by members. Data minimization alone does not guarantee that personal information is excluded.

Remote interaction storage is disabled in the request configuration. This does not constitute a guarantee regarding all provider-side processing or retention.

Local live verification and evaluation used synthetic purchase suggestions and demonstration catalog data.

Live Gemini deployment must comply with the applicable provider terms and available service conditions.

The project's zero-expenditure requirement remains in effect. Public live-AI availability and the final deployment configuration have not yet been resolved.

## 3. Alternatives Considered

### 3.1 Direct provider integration in the acquisition service

Gemini requests could be implemented directly within the purchase suggestion service.

This would reduce the number of classes but would couple acquisition business logic to the external provider and make offline testing more difficult.

A provider-independent interface was selected to separate these responsibilities.

### 3.2 Unrestricted text responses

The provider could return recommendations as ordinary natural-language text.

This approach would require interpreting inconsistent response formats and would make reliable identifier validation more difficult.

Structured JSON output was selected because it provides a predictable contract that can be validated before persistence.

### 3.3 Sending the complete library catalog

Providing the entire catalog could improve the availability of relevant duplicate candidates.

However, this approach would increase request size, external data exposure and processing requirements as the catalog grows.

Bounded lexical retrieval was selected as a simpler initial solution. Its limitations are documented in the AI evaluation.

### 3.4 Semantic retrieval and vector embeddings

Semantic search could improve candidate retrieval for translated titles and titles with different wording.

This approach would require additional infrastructure, embedding generation and maintenance of a searchable representation of the catalog.

Lexical retrieval was selected because it is sufficient for demonstrating the required acquisition workflow without introducing unnecessary infrastructure.

Semantic retrieval remains a possible future improvement.

### 3.5 Automatic acquisition decisions

AI could automatically approve or reject suggestions based on recommendation scores.

This was rejected because confidence and similarity scores do not establish that the recommendation is correct or that a book should be acquired.

Human review was selected to preserve accountability and allow staff to correct inaccurate recommendations.

### 3.6 Asynchronous analysis processing

Analysis requests could be processed through a background queue with periodic status updates.

This would reduce the time spent waiting for a synchronous HTTP response but would introduce additional execution and recovery infrastructure.

Synchronous execution with separate database transactions and persisted analysis states was selected for the current project scope.

### 3.7 Automatic retries and provider fallback

Automatic retries could improve recovery from temporary external service failures.

However, they would consume additional request quota and could obscure the original failure or the provider responsible for the result.

Explicit manual retries were selected to preserve analysis history and provide predictable request usage.

## 4. Consequences

### 4.1 Positive consequences

- Acquisition business logic remains independent of the external AI provider.
- Automated tests and continuous integration can run without external credentials.
- Structured responses can be validated before persistence.
- Database transactions remain separate from external network execution.
- Analysis history and provenance support traceability.
- Staff may continue reviewing suggestions when AI is unavailable.
- The librarian retains authority over acquisition decisions.
- Request admission limits reduce uncontrolled external service usage.
- Both the Thymeleaf interface and REST API use the same acquisition services.

### 4.2 Negative consequences and trade-offs

- The provider abstraction and validation layers introduce additional implementation complexity.
- External AI execution depends on provider availability and service conditions.
- Synchronous execution may require the librarian to wait several seconds for a response.
- Lexical candidate retrieval may miss translated titles and semantic matches.
- Structurally valid recommendations may still contain incorrect classifications or duplicate matches.
- Analysis history requires additional database storage.
- In-memory request limits do not provide distributed quota enforcement.
- Free-tier access does not guarantee that public live-AI deployment is permitted or cost-free.

These trade-offs are accepted for the current project scope. The AI feature provides decision support rather than an independent acquisition authority.

## 5. Verification

The provider abstraction, request construction, response parsing, business validation, persistence and acquisition workflow have been verified through automated tests.

The application has also been tested against the live Gemini API using the configured model and versioned prompt.

The evaluation conducted on December 25, 2026 included ten purchase suggestions covering classification, duplicate detection, Croatian-language input, ambiguous descriptions and embedded instructions.

Six cases passed completely and four received partial-pass judgments.

Ten of the twelve recorded analysis attempts completed successfully. Two attempts failed and were recovered through manual retries. The underlying causes were not established.

The evaluation identified additional category recommendations, an unsupported assumption about edition information, a false-positive duplicate recommendation and a missed translated title caused by candidate retrieval.

The persisted recommendations and analysis provenance were checked directly in PostgreSQL.

These results demonstrate the implemented workflow and its limitations within the selected evaluation cases. They do not establish general model accuracy or production reliability.

The application was returned to stub mode after evaluation.

Detailed inputs, expected results, actual results and individual judgments are recorded in `docs/ai-evaluation.md`.

## 6. Related Documentation

- `docs/adr/001-persistence-model.md`
- `docs/decisions.md`
- `docs/ai-usage.md`
- `docs/ai-evaluation.md`
- `README.md`

The AI integration and human review workflow are implemented and locally verified. Final deployment verification remains part of the subsequent project development.
