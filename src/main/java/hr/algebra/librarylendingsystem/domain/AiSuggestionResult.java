
package hr.algebra.librarylendingsystem.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "aisuggestionresults")
public class AiSuggestionResult {

    private static final String REQUESTED_MODEL_PATTERN =
            "[a-zA-Z0-9][a-zA-Z0-9._-]{0,99}";

    private static final String REPORTED_MODEL_PATTERN =
            "[a-zA-Z0-9][a-zA-Z0-9._/-]{0,99}";

    private static final String PROMPT_VERSION_PATTERN =
            "[a-zA-Z0-9][a-zA-Z0-9._-]{0,49}";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchasesuggestionid", nullable = false)
    private PurchaseSuggestion purchaseSuggestion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "suggestedcategories", columnDefinition = "jsonb")
    private List<Map<String, Object>> suggestedCategories;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "duplicatecandidates", columnDefinition = "jsonb")
    private List<Map<String, Object>> duplicateCandidates;

    @Enumerated(EnumType.STRING)
    @Column(name = "processingstatus", nullable = false, length = 30)
    private AiProcessingStatus processingStatus =
            AiProcessingStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", length = 30, updatable = false)
    private AiProviderType provider;

    @Column(name = "requestedmodel", length = 100, updatable = false)
    private String requestedModel;

    @Column(name = "reportedmodel", length = 100)
    private String reportedModel;

    @Column(name = "promptversion", length = 50, updatable = false)
    private String promptVersion;

    @Column(name = "createdat", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected AiSuggestionResult() {
        // Required by JPA.
    }

    public AiSuggestionResult(
            PurchaseSuggestion purchaseSuggestion
    ) {

        if (purchaseSuggestion == null) {

            throw new IllegalArgumentException(
                    "Purchase suggestion is required."
            );
        }

        this.purchaseSuggestion = purchaseSuggestion;

        this.processingStatus =
                AiProcessingStatus.PENDING;
    }

    public AiSuggestionResult(
            PurchaseSuggestion purchaseSuggestion,
            AiProviderType provider,
            String requestedModel,
            String promptVersion
    ) {

        this(purchaseSuggestion);

        validateProvenance(
                provider,
                requestedModel,
                promptVersion
        );

        this.provider = provider;
        this.requestedModel = requestedModel;
        this.promptVersion = promptVersion;
    }

    @PrePersist
    protected void onCreate() {

        if (createdAt == null) {

            createdAt = OffsetDateTime.now(
                    ZoneOffset.UTC
            );
        }
    }

    private void validateProvenance(
            AiProviderType provider,
            String requestedModel,
            String promptVersion
    ) {

        if (provider == null) {

            throw new IllegalArgumentException(
                    "AI provider is required."
            );
        }

        switch (provider) {

            case STUB -> {

                if (requestedModel != null
                        || promptVersion != null) {

                    throw new IllegalArgumentException(
                            "Stub analyses cannot have model or prompt metadata."
                    );
                }
            }

            case GEMINI -> {

                if (requestedModel == null
                        || !requestedModel.matches(
                        REQUESTED_MODEL_PATTERN
                )) {

                    throw new IllegalArgumentException(
                            "A valid requested model is required for Gemini."
                    );
                }

                if (promptVersion == null
                        || !promptVersion.matches(
                        PROMPT_VERSION_PATTERN
                )) {

                    throw new IllegalArgumentException(
                            "A valid prompt version is required for Gemini."
                    );
                }
            }
        }
    }

    public Long getId() {

        return id;
    }

    public PurchaseSuggestion getPurchaseSuggestion() {

        return purchaseSuggestion;
    }

    public List<Map<String, Object>> getSuggestedCategories() {

        return suggestedCategories;
    }

    public void setSuggestedCategories(
            List<Map<String, Object>> suggestedCategories
    ) {

        this.suggestedCategories = suggestedCategories;
    }

    public List<Map<String, Object>> getDuplicateCandidates() {

        return duplicateCandidates;
    }

    public void setDuplicateCandidates(
            List<Map<String, Object>> duplicateCandidates
    ) {

        this.duplicateCandidates = duplicateCandidates;
    }

    public AiProcessingStatus getProcessingStatus() {

        return processingStatus;
    }

    public void setProcessingStatus(
            AiProcessingStatus processingStatus
    ) {

        if (processingStatus == null) {

            throw new IllegalArgumentException(
                    "AI processing status is required."
            );
        }

        if (processingStatus == AiProcessingStatus.PENDING
                && reportedModel != null) {

            throw new IllegalArgumentException(
                    "A pending analysis cannot have a reported model."
            );
        }

        this.processingStatus = processingStatus;
    }

    public AiProviderType getProvider() {

        return provider;
    }

    public String getRequestedModel() {

        return requestedModel;
    }

    public String getReportedModel() {

        return reportedModel;
    }

    public void recordReportedModel(String reportedModel) {

        if (provider != AiProviderType.GEMINI) {

            throw new IllegalStateException(
                    "Only Gemini analyses can have a reported model."
            );
        }

        if (processingStatus != AiProcessingStatus.PENDING) {

            throw new IllegalStateException(
                    "Reported model must be recorded before finalizing the analysis."
            );
        }

        if (reportedModel == null
                || !reportedModel.matches(
                REPORTED_MODEL_PATTERN
        )) {

            throw new IllegalArgumentException(
                    "A valid reported model is required."
            );
        }

        if (this.reportedModel != null) {

            throw new IllegalStateException(
                    "The reported model has already been recorded."
            );
        }

        this.reportedModel = reportedModel;
    }

    public String getPromptVersion() {

        return promptVersion;
    }

    public OffsetDateTime getCreatedAt() {

        return createdAt;
    }
}
