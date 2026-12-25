package hr.algebra.librarylendingsystem.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

@ControllerAdvice(annotations = Controller.class)
public class LanguageNavigationAdvice {

    private static final String LANGUAGE_PARAMETER = "lang";

    private static final Set<String> EXCLUDED_PARAMETERS =
            Set.of(
                    "lang",
                    "password",
                    "confirmpassword",
                    "_csrf"
            );

    @ModelAttribute("englishLanguageUrl")
    public String englishLanguageUrl(
            HttpServletRequest request
    ) {
        return buildLanguageUrl(request, "en");
    }

    @ModelAttribute("croatianLanguageUrl")
    public String croatianLanguageUrl(
            HttpServletRequest request
    ) {
        return buildLanguageUrl(request, "hr");
    }

    private String buildLanguageUrl(
            HttpServletRequest request,
            String language
    ) {
        String requestUri = resolveGetPath(request);

        UriComponentsBuilder builder =
                UriComponentsBuilder.fromPath(requestUri);

        appendExistingQueryParameters(
                builder,
                request.getQueryString()
        );

        builder.queryParam(LANGUAGE_PARAMETER, language);

        try {
            return builder.build(true).toUriString();
        } catch (IllegalArgumentException exception) {
            return request.getContextPath()
                    + "/catalog?lang="
                    + language;
        }
    }

    private String resolveGetPath(
            HttpServletRequest request
    ) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();

        if (!isSafeRequestPath(requestUri)) {
            return contextPath + "/catalog";
        }

        String applicationPath =
                requestUri.substring(contextPath.length());

        if ("POST".equals(request.getMethod())) {

            if (applicationPath.matches(
                    "/staff/acquisitions/[0-9]+/(review|analyze)"
            )) {
                return requestUri.substring(
                        0,
                        requestUri.lastIndexOf('/')
                );
            }

            if (applicationPath.matches(
                    "/catalog/[0-9]+/copies/[0-9]+/release"
            )) {
                String titleId = applicationPath.split("/")[2];

                return contextPath + "/catalog/" + titleId;
            }

            if ("/logout".equals(applicationPath)) {
                return contextPath + "/login";
            }
        }

        return requestUri;
    }

    private boolean isSafeRequestPath(
            String path
    ) {
        if (path == null
                || !path.startsWith("/")
                || path.startsWith("//")
                || path.contains("\\")
                || path.contains("\r")
                || path.contains("\n")) {
            return false;
        }

        try {
            String decodedPath = UriUtils.decode(
                    path,
                    StandardCharsets.UTF_8
            );

            return !decodedPath.startsWith("//")
                    && !decodedPath.contains("\\")
                    && !decodedPath.contains("\r")
                    && !decodedPath.contains("\n");

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private void appendExistingQueryParameters(
            UriComponentsBuilder builder,
            String queryString
    ) {
        if (queryString == null || queryString.isBlank()) {
            return;
        }

        for (String parameter : queryString.split("&")) {

            if (parameter.isEmpty()) {
                continue;
            }

            String[] parts = parameter.split("=", 2);

            try {
                String decodedName = UriUtils.decode(
                        parts[0],
                        StandardCharsets.UTF_8
                );

                if (EXCLUDED_PARAMETERS.contains(
                        decodedName.toLowerCase(Locale.ROOT)
                )) {
                    continue;
                }

                UriComponentsBuilder parameterBuilder =
                        UriComponentsBuilder.newInstance();

                if (parts.length == 2) {
                    UriUtils.decode(
                            parts[1],
                            StandardCharsets.UTF_8
                    );

                    parameterBuilder.queryParam(
                            parts[0],
                            parts[1]
                    );
                } else {
                    parameterBuilder.queryParam(parts[0]);
                }

                // Validate the encoded parameter before adding it.
                parameterBuilder.build(true);

                builder.queryParams(
                        parameterBuilder.build(true)
                                .getQueryParams()
                );

            } catch (IllegalArgumentException exception) {
                // Ignore malformed parameters without discarding
                // the remaining valid query parameters.
            }
        }
    }
}
