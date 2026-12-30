
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AiProcessingStatus;
import hr.algebra.librarylendingsystem.domain.AiProviderType;
import hr.algebra.librarylendingsystem.domain.AiSuggestionResult;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.repository.AiSuggestionResultRepository;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAnalysisHistoryService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionAnalysisHistoryItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "library.ai.provider=stub")
@WithMockUser(
        username = "provenance-api-librarian@library.test",
        roles = "LIBRARIAN"
)
class AcquisitionProvenanceIntegrationTests {

    private static final String REQUESTED_MODEL =
            "gemini-3.5-flash-lite";

    private static final String REPORTED_MODEL =
            "gemini-reported-revision";

    private static final String PROMPT_VERSION =
            "acquisition-v1";

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private PurchaseSuggestionAnalysisHistoryService historyService;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AiSuggestionResultRepository aiResultRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private MockMvc mockMvc;

    private final List<Long> createdUserIds =
            new ArrayList<>();

    private final List<Long> createdSuggestionIds =
            new ArrayList<>();

    private Long suggestionId;

    private AppUser member;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(applicationContext)
                .apply(springSecurity())
                .build();

        member = createUser(
                "provenance-api-member-"
                        + UUID.randomUUID()
                        + "@library.test",
                "MEMBER"
        );

        createUser(
                "provenance-api-librarian@library.test",
                "LIBRARIAN"
        );

        suggestionId = createSuggestion();
    }

    @AfterEach
    void tearDown() {

        for (Long id : createdSuggestionIds) {

            List<Long> analysisIds =
                    aiResultRepository
                            .findByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                    id
                            )
                            .stream()
                            .map(AiSuggestionResult::getId)
                            .toList();

            aiResultRepository.deleteAllById(
                    analysisIds
            );

            suggestionRepository.deleteById(id);
        }

        userRepository.deleteAllById(
                createdUserIds
        );
    }

    @Test
    void historyServicePreservesCompletedGeminiProvenance() {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.COMPLETED,
                        REPORTED_MODEL
                );

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestionId,
                        stored.getId()
                );

        assertThat(item.provider())
                .isEqualTo(AiProviderType.GEMINI);

        assertThat(item.requestedModel())
                .isEqualTo(REQUESTED_MODEL);

        assertThat(item.reportedModel())
                .isEqualTo(REPORTED_MODEL);

        assertThat(item.promptVersion())
                .isEqualTo(PROMPT_VERSION);

        assertThat(item.suggestedCategories())
                .hasSize(1);
    }

    @Test
    void historyServicePreservesFailedGeminiProvenance() {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.FAILED,
                        REPORTED_MODEL
                );

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestionId,
                        stored.getId()
                );

        assertThat(item.processingStatus())
                .isEqualTo(AiProcessingStatus.FAILED);

        assertThat(item.provider())
                .isEqualTo(AiProviderType.GEMINI);

        assertThat(item.requestedModel())
                .isEqualTo(REQUESTED_MODEL);

        assertThat(item.reportedModel())
                .isEqualTo(REPORTED_MODEL);

        assertThat(item.promptVersion())
                .isEqualTo(PROMPT_VERSION);

        assertThat(item.suggestedCategories())
                .isEmpty();

        assertThat(item.duplicateCandidates())
                .isEmpty();
    }

    @Test
    void historyServicePreservesPendingGeminiProvenance() {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.PENDING,
                        null
                );

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestionId,
                        stored.getId()
                );

        assertThat(item.provider())
                .isEqualTo(AiProviderType.GEMINI);

        assertThat(item.requestedModel())
                .isEqualTo(REQUESTED_MODEL);

        assertThat(item.promptVersion())
                .isEqualTo(PROMPT_VERSION);

        assertThat(item.reportedModel())
                .isNull();

        assertThat(item.suggestedCategories())
                .isEmpty();

        assertThat(item.duplicateCandidates())
                .isEmpty();
    }

    @Test
    void historyServiceDoesNotInventHistoricalProvenance() {

        AiSuggestionResult stored =
                createHistoricalAnalysis();

        PurchaseSuggestionAnalysisHistoryItem item =
                historyService.findAnalysis(
                        suggestionId,
                        stored.getId()
                );

        assertThat(item.provider()).isNull();
        assertThat(item.requestedModel()).isNull();
        assertThat(item.reportedModel()).isNull();
        assertThat(item.promptVersion()).isNull();
    }

    @Test
    void historyServiceDistinguishesStubFromHistoricalAttempt() {

        AiSuggestionResult historical =
                createHistoricalAnalysis();

        AiSuggestionResult stub =
                createStubAnalysis();

        List<PurchaseSuggestionAnalysisHistoryItem> history =
                historyService.findHistory(
                        suggestionId
                );

        assertThat(history)
                .hasSize(2);

        PurchaseSuggestionAnalysisHistoryItem historicalItem =
                history.stream()
                        .filter(item ->
                                item.id().equals(
                                        historical.getId()
                                )
                        )
                        .findFirst()
                        .orElseThrow();

        PurchaseSuggestionAnalysisHistoryItem stubItem =
                history.stream()
                        .filter(item ->
                                item.id().equals(
                                        stub.getId()
                                )
                        )
                        .findFirst()
                        .orElseThrow();

        assertThat(historicalItem.provider())
                .isNull();

        assertThat(stubItem.provider())
                .isEqualTo(AiProviderType.STUB);

        assertThat(stubItem.requestedModel()).isNull();
        assertThat(stubItem.reportedModel()).isNull();
        assertThat(stubItem.promptVersion()).isNull();
    }

    @Test
    void individualRestResponseContainsPersistedGeminiProvenance()
            throws Exception {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.COMPLETED,
                        REPORTED_MODEL
                );

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.id")
                                .value(stored.getId())
                )
                .andExpect(
                        jsonPath("$.provider")
                                .value("GEMINI")
                )
                .andExpect(
                        jsonPath("$.requestedModel")
                                .value(REQUESTED_MODEL)
                )
                .andExpect(
                        jsonPath("$.reportedModel")
                                .value(REPORTED_MODEL)
                )
                .andExpect(
                        jsonPath("$.promptVersion")
                                .value(PROMPT_VERSION)
                )
                .andExpect(
                        jsonPath("$.suggestedCategories[0].code")
                                .value("TECHNOLOGY_COMPUTING")
                );
    }

    @Test
    void failedRestResponseContainsProvenanceAndEmptyRecommendations()
            throws Exception {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.FAILED,
                        REPORTED_MODEL
                );

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.processingStatus")
                                .value("FAILED")
                )
                .andExpect(
                        jsonPath("$.provider")
                                .value("GEMINI")
                )
                .andExpect(
                        jsonPath("$.requestedModel")
                                .value(REQUESTED_MODEL)
                )
                .andExpect(
                        jsonPath("$.reportedModel")
                                .value(REPORTED_MODEL)
                )
                .andExpect(
                        jsonPath("$.promptVersion")
                                .value(PROMPT_VERSION)
                )
                .andExpect(
                        jsonPath("$.suggestedCategories")
                                .isEmpty()
                )
                .andExpect(
                        jsonPath("$.duplicateCandidates")
                                .isEmpty()
                );
    }

    @Test
    void failedRestResponseCanHaveUnknownReportedModel()
            throws Exception {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.FAILED,
                        null
                );

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.provider")
                                .value("GEMINI")
                )
                .andExpect(
                        jsonPath("$.requestedModel")
                                .value(REQUESTED_MODEL)
                )
                .andExpect(
                        jsonPath("$.reportedModel")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.promptVersion")
                                .value(PROMPT_VERSION)
                );
    }

    @Test
    void pendingRestResponseContainsInitialProvenance()
            throws Exception {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.PENDING,
                        null
                );

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.processingStatus")
                                .value("PENDING")
                )
                .andExpect(
                        jsonPath("$.provider")
                                .value("GEMINI")
                )
                .andExpect(
                        jsonPath("$.requestedModel")
                                .value(REQUESTED_MODEL)
                )
                .andExpect(
                        jsonPath("$.reportedModel")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.promptVersion")
                                .value(PROMPT_VERSION)
                )
                .andExpect(
                        jsonPath("$.suggestedCategories")
                                .isEmpty()
                );
    }

    @Test
    void historicalRestResponseContainsExplicitNullProvenance()
            throws Exception {

        AiSuggestionResult stored =
                createHistoricalAnalysis();

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.provider")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.requestedModel")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.reportedModel")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.promptVersion")
                                .value(nullValue())
                );
    }

    @Test
    void stubRestResponseContainsProviderWithoutModelMetadata()
            throws Exception {

        AiSuggestionResult stored =
                createStubAnalysis();

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.provider")
                                .value("STUB")
                )
                .andExpect(
                        jsonPath("$.requestedModel")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.reportedModel")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.promptVersion")
                                .value(nullValue())
                );
    }

    @Test
    void restHistoryPreservesIndividualAttemptProvenance()
            throws Exception {

        AiSuggestionResult historical =
                createHistoricalAnalysis();

        AiSuggestionResult stub =
                createStubAnalysis();

        AiSuggestionResult gemini =
                createGeminiAnalysis(
                        AiProcessingStatus.COMPLETED,
                        REPORTED_MODEL
                );

        mockMvc.perform(
                        get(baseUrl())
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.content.length()").value(3)
                )
                .andExpect(
                        jsonPath("$.content[0].id")
                                .value(gemini.getId())
                )
                .andExpect(
                        jsonPath("$.content[0].provider")
                                .value("GEMINI")
                )
                .andExpect(
                        jsonPath("$.content[0].requestedModel")
                                .value(REQUESTED_MODEL)
                )
                .andExpect(
                        jsonPath("$.content[1].id")
                                .value(stub.getId())
                )
                .andExpect(
                        jsonPath("$.content[1].provider")
                                .value("STUB")
                )
                .andExpect(
                        jsonPath("$.content[2].id")
                                .value(historical.getId())
                )
                .andExpect(
                        jsonPath("$.content[2].provider")
                                .value(nullValue())
                )
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void createAnalysisReturnsNewlyPersistedStubProvenance()
            throws Exception {

        createHistoricalAnalysis();

        mockMvc.perform(
                        post(baseUrl())
                                .with(csrf())
                )
                .andExpect(status().isCreated())
                .andExpect(
                        header().exists("Location")
                )
                .andExpect(
                        jsonPath("$.processingStatus")
                                .value("COMPLETED")
                )
                .andExpect(
                        jsonPath("$.provider")
                                .value("STUB")
                )
                .andExpect(
                        jsonPath("$.requestedModel")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.reportedModel")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.promptVersion")
                                .value(nullValue())
                );

        AiSuggestionResult persisted =
                aiResultRepository
                        .findFirstByPurchaseSuggestion_IdOrderByCreatedAtDescIdDesc(
                                suggestionId
                        )
                        .orElseThrow();

        assertThat(persisted.getProvider())
                .isEqualTo(AiProviderType.STUB);

        assertThat(persisted.getProcessingStatus())
                .isEqualTo(AiProcessingStatus.COMPLETED);
    }

    @Test
    void unrelatedSuggestionCannotExposeAnalysisProvenance()
            throws Exception {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.COMPLETED,
                        REPORTED_MODEL
                );

        Long otherSuggestionId =
                createSuggestion();

        mockMvc.perform(
                        get(
                                "/api/v1/staff/acquisitions/"
                                        + otherSuggestionId
                                        + "/analyses/"
                                        + stored.getId()
                        )
                )
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotRetrieveAnalysisProvenance()
            throws Exception {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.COMPLETED,
                        REPORTED_MODEL
                );

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        get(baseUrl())
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(
            username = "provenance-api-admin@library.test",
            roles = "ADMIN"
    )
    void administratorCanRetrieveAnalysisProvenance()
            throws Exception {

        createUser(
                "provenance-api-admin@library.test",
                "ADMIN"
        );

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.COMPLETED,
                        REPORTED_MODEL
                );

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.provider")
                                .value("GEMINI")
                )
                .andExpect(
                        jsonPath("$.reportedModel")
                                .value(REPORTED_MODEL)
                );
    }

    @Test
    void analysisResponseDoesNotExposeCredentialsOrRawPrompt()
            throws Exception {

        AiSuggestionResult stored =
                createGeminiAnalysis(
                        AiProcessingStatus.COMPLETED,
                        REPORTED_MODEL
                );

        mockMvc.perform(
                        get(analysisUrl(stored.getId()))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.apiKey").doesNotHaveJsonPath()
                )
                .andExpect(
                        jsonPath("$.systemInstruction")
                                .doesNotHaveJsonPath()
                )
                .andExpect(
                        jsonPath("$.prompt").doesNotHaveJsonPath()
                )
                .andExpect(
                        jsonPath("$.requestBody")
                                .doesNotHaveJsonPath()
                )
                .andExpect(
                        jsonPath("$.rawResponse")
                                .doesNotHaveJsonPath()
                );
    }

    private AiSuggestionResult createGeminiAnalysis(
            AiProcessingStatus status,
            String reportedModel
    ) {

        AiSuggestionResult analysis =
                new AiSuggestionResult(
                        currentSuggestion(),
                        AiProviderType.GEMINI,
                        REQUESTED_MODEL,
                        PROMPT_VERSION
                );

        if (reportedModel != null) {
            analysis.recordReportedModel(
                    reportedModel
            );
        }

        if (status == AiProcessingStatus.COMPLETED) {

            analysis.setSuggestedCategories(
                    List.of(
                            Map.of(
                                    "code",
                                    "TECHNOLOGY_COMPUTING",
                                    "name",
                                    "Technology & Computing",
                                    "confidence",
                                    0.95
                            )
                    )
            );

            analysis.setDuplicateCandidates(
                    List.of()
            );
        }

        analysis.setProcessingStatus(status);

        return aiResultRepository.saveAndFlush(
                analysis
        );
    }

    private AiSuggestionResult createHistoricalAnalysis() {

        AiSuggestionResult analysis =
                new AiSuggestionResult(
                        currentSuggestion()
                );

        analysis.setSuggestedCategories(List.of());
        analysis.setDuplicateCandidates(List.of());

        analysis.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        return aiResultRepository.saveAndFlush(
                analysis
        );
    }

    private AiSuggestionResult createStubAnalysis() {

        AiSuggestionResult analysis =
                new AiSuggestionResult(
                        currentSuggestion(),
                        AiProviderType.STUB,
                        null,
                        null
                );

        analysis.setSuggestedCategories(List.of());
        analysis.setDuplicateCandidates(List.of());

        analysis.setProcessingStatus(
                AiProcessingStatus.COMPLETED
        );

        return aiResultRepository.saveAndFlush(
                analysis
        );
    }

    private PurchaseSuggestion currentSuggestion() {

        return suggestionRepository.findById(
                suggestionId
        ).orElseThrow();
    }

    private Long createSuggestion() {

        PurchaseSuggestion suggestion =
                suggestionRepository.saveAndFlush(
                        new PurchaseSuggestion(
                                member,
                                "Clean Code",
                                "A Java programming and software book."
                        )
                );

        createdSuggestionIds.add(
                suggestion.getId()
        );

        return suggestion.getId();
    }

    private AppUser createUser(
            String email,
            String roleName
    ) {

        AppUser user = new AppUser(
                email,
                "test-password-hash",
                "Provenance",
                "Test"
        );

        user.addRole(
                roleRepository.findByName(roleName)
                        .orElseThrow()
        );

        AppUser saved =
                userRepository.saveAndFlush(user);

        createdUserIds.add(saved.getId());

        return saved;
    }

    private String baseUrl() {

        return "/api/v1/staff/acquisitions/"
                + suggestionId
                + "/analyses";
    }

    private String analysisUrl(Long analysisId) {

        return baseUrl() + "/" + analysisId;
    }
}
