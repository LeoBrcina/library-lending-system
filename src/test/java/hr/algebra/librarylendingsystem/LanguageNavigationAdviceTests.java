package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.web.LanguageNavigationAdvice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class LanguageNavigationAdviceTests {

    private LanguageNavigationAdvice advice;

    @BeforeEach
    void setUp() {
        advice = new LanguageNavigationAdvice();
    }

    @Test
    void shouldBuildEnglishUrlWithoutExistingQuery() {
        MockHttpServletRequest request =
                request("/catalog", null);

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog?lang=en");
    }

    @Test
    void shouldBuildCroatianUrlWithoutExistingQuery() {
        MockHttpServletRequest request =
                request("/catalog", null);

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog?lang=hr");
    }

    @Test
    void shouldPreserveCatalogSearchAndPagination() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=Java&page=2&size=10"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/catalog?searchText=Java&page=2&size=10&lang=hr"
                );
    }

    @Test
    void shouldPreserveCatalogFiltersAndSorting() {
        MockHttpServletRequest request = request(
                "/catalog",
                "categoryId=5&active=true&sortBy=title&ascending=false"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo(
                        "/catalog?categoryId=5&active=true"
                                + "&sortBy=title&ascending=false&lang=en"
                );
    }

    @Test
    void shouldReplaceExistingLanguageParameter() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=Java&lang=en&page=1"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/catalog?searchText=Java&page=1&lang=hr"
                );
    }

    @Test
    void shouldRemoveRepeatedLanguageParameters() {
        MockHttpServletRequest request = request(
                "/catalog",
                "lang=en&page=1&lang=hr&lang=de"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog?page=1&lang=en");
    }

    @Test
    void shouldRemoveEncodedLanguageParameterName() {
        MockHttpServletRequest request = request(
                "/catalog",
                "%6Cang=en&page=2"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog?page=2&lang=hr");
    }

    @Test
    void shouldPreserveRepeatedNonLanguageParameters() {
        MockHttpServletRequest request = request(
                "/catalog",
                "categoryId=1&categoryId=2"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/catalog?categoryId=1&categoryId=2&lang=hr"
                );
    }

    @Test
    void shouldPreserveEncodedCroatianCharacters() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=knji%C5%BEnica"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo(
                        "/catalog?searchText=knji%C5%BEnica&lang=en"
                );
    }

    @Test
    void shouldPreserveEncodedQuerySeparators() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=Java%20%26%20SQL%3DProgramming"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/catalog?searchText=Java%20%26%20SQL%3DProgramming"
                                + "&lang=hr"
                );
    }

    @Test
    void shouldPreservePlusEncodedSpaces() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=Clean+Code"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/catalog?searchText=Clean+Code&lang=hr"
                );
    }

    @Test
    void shouldPreserveEmptyQueryValue() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=&page=0"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo(
                        "/catalog?searchText=&page=0&lang=en"
                );
    }

    @Test
    void shouldPreserveQueryFlagWithoutValue() {
        MockHttpServletRequest request = request(
                "/login",
                "logout"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/login?logout&lang=hr");
    }

    @Test
    void shouldPreserveLoginErrorFlag() {
        MockHttpServletRequest request = request(
                "/login",
                "error"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/login?error&lang=en");
    }

    @Test
    void shouldPreserveCurrentBookTitleDetailsPage() {
        MockHttpServletRequest request = request(
                "/catalog/42",
                null
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog/42?lang=hr");
    }

    @Test
    void shouldPreserveSelectedAcquisitionReviewBasis() {
        MockHttpServletRequest request = request(
                "/staff/acquisitions/42",
                "reviewedAiResultId=10"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/staff/acquisitions/42"
                                + "?reviewedAiResultId=10&lang=hr"
                );
    }

    @Test
    void shouldPreserveApplicationContextPath() {
        MockHttpServletRequest request = request(
                "/library/catalog",
                "page=2"
        );

        request.setContextPath("/library");

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo(
                        "/library/catalog?page=2&lang=en"
                );
    }

    @Test
    void shouldNotIncludeSubmittedRegistrationFields() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/register"
                );

        request.setParameter(
                "email",
                "member@example.com"
        );

        request.setParameter(
                "password",
                "SensitiveTestPassword123!"
        );

        request.setParameter(
                "confirmPassword",
                "SensitiveTestPassword123!"
        );

        request.setParameter(
                "_csrf",
                "test-csrf-token"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/register?lang=hr");
    }

    @Test
    void shouldNotIncludeSubmittedReviewFields() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/staff/acquisitions/42/review"
                );

        request.setParameter("decision", "APPROVED");
        request.setParameter(
                "reviewNotes",
                "Internal test notes"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo(
                        "/staff/acquisitions/42?lang=en"
                );
    }

    @Test
    void shouldPreserveUrlParametersOnPostWithoutBodyFields() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/register"
                );

        request.setQueryString("lang=en");
        request.setParameter("lang", "en");
        request.setParameter("password", "TestPassword123!");

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/register?lang=hr");
    }

    @Test
    void shouldFallbackForProtocolRelativeRequestPath() {
        MockHttpServletRequest request = request(
                "//example.com/catalog",
                null
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog?lang=hr");
    }

    @Test
    void shouldFallbackForAbsoluteExternalRequestPath() {
        MockHttpServletRequest request = request(
                "https://example.com/catalog",
                null
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog?lang=en");
    }

    @Test
    void shouldFallbackForBackslashInRequestPath() {
        MockHttpServletRequest request = request(
                "/\\example.com/catalog",
                null
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog?lang=en");
    }

    @Test
    void shouldKeepExternalParameterAsQueryData() {
        MockHttpServletRequest request = request(
                "/catalog",
                "returnUrl=https%3A%2F%2Fexample.com"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/catalog?returnUrl=https%3A%2F%2Fexample.com"
                                + "&lang=hr"
                );
    }

    @Test
    void shouldIgnoreMalformedEncodedParameterName() {
        MockHttpServletRequest request = request(
                "/catalog",
                "invalid%ZZ=value&page=2"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog?page=2&lang=en");
    }

    @Test
    void shouldIgnoreMalformedEncodedParameterValue() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=%ZZ&page=2"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog?page=2&lang=hr");
    }

    @Test
    void shouldIgnoreIncompletePercentEncoding() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=Java%&size=10"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog?size=10&lang=hr");
    }

    @Test
    void shouldIgnoreUnencodedInvalidQueryCharacters() {
        MockHttpServletRequest request = request(
                "/catalog",
                "searchText=Clean Code&page=1"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog?page=1&lang=en");
    }

    @Test
    void shouldExcludeSensitiveQueryParameters() {
        MockHttpServletRequest request = request(
                "/register",
                "password=test&confirmPassword=test&_csrf=token"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/register?lang=hr");
    }

    @Test
    void shouldExcludeEncodedSensitiveParameterNames() {
        MockHttpServletRequest request = request(
                "/register",
                "%70assword=test&%5Fcsrf=token"
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/register?lang=en");
    }

    @Test
    void shouldExcludeCaseInsensitiveSensitiveParameters() {
        MockHttpServletRequest request = request(
                "/register",
                "PASSWORD=test&ConfirmPassword=test"
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/register?lang=hr");
    }

    @Test
    void shouldMapReviewPostToAcquisitionDetailsGet() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/staff/acquisitions/42/review"
                );

        request.setQueryString("reviewedAiResultId=10");

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/staff/acquisitions/42"
                                + "?reviewedAiResultId=10&lang=hr"
                );
    }

    @Test
    void shouldMapAnalysisPostToAcquisitionDetailsGet() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/staff/acquisitions/42/analyze"
                );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/staff/acquisitions/42?lang=en");
    }

    @Test
    void shouldMapCopyReleasePostToBookTitleDetailsGet() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/catalog/42/copies/7/release"
                );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog/42?lang=hr");
    }

    @Test
    void shouldMapLogoutPostToLoginGet() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/logout"
                );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/login?lang=en");
    }

    @Test
    void shouldPreserveCreateFormGetDestination() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/catalog/new"
                );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog/new?lang=hr");
    }

    @Test
    void shouldPreserveEditFormGetDestination() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/catalog/42/edit"
                );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog/42/edit?lang=en");
    }

    @Test
    void shouldPreserveContextPathForReviewPost() {
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/library/staff/acquisitions/42/review"
                );

        request.setContextPath("/library");

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo(
                        "/library/staff/acquisitions/42?lang=hr"
                );
    }

    @Test
    void shouldFallbackForEncodedProtocolRelativePath() {
        MockHttpServletRequest request = request(
                "/%2Fexample.com/catalog",
                null
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog?lang=en");
    }

    @Test
    void shouldFallbackForEncodedBackslash() {
        MockHttpServletRequest request = request(
                "/%5Cexample.com/catalog",
                null
        );

        assertThat(advice.croatianLanguageUrl(request))
                .isEqualTo("/catalog?lang=hr");
    }

    @Test
    void shouldFallbackForMalformedEncodedPath() {
        MockHttpServletRequest request = request(
                "/catalog/%ZZ",
                null
        );

        assertThat(advice.englishLanguageUrl(request))
                .isEqualTo("/catalog?lang=en");
    }

    private MockHttpServletRequest request(
            String path,
            String query
    ) {
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", path);

        request.setQueryString(query);

        return request;
    }
}
