package hr.algebra.librarylendingsystem.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ApiAccessDeniedHandler
        implements AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    private final AccessDeniedHandler defaultHandler =
            new AccessDeniedHandlerImpl();

    public ApiAccessDeniedHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException, ServletException {

        if (!isApiRequest(request)) {
            defaultHandler.handle(
                    request,
                    response,
                    exception
            );
            return;
        }

        if (response.isCommitted()) {
            return;
        }

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                "You are not permitted to perform this operation."
        );

        problem.setType(
                URI.create("about:blank")
        );

        problem.setTitle("Forbidden");

        problem.setInstance(
                URI.create(request.getRequestURI())
        );

        Map<String, Object> body =
                new LinkedHashMap<>();

        body.put(
                "type",
                problem.getType().toString()
        );

        body.put(
                "title",
                problem.getTitle()
        );

        body.put(
                "status",
                problem.getStatus()
        );

        body.put(
                "detail",
                problem.getDetail()
        );

        body.put(
                "instance",
                problem.getInstance().toString()
        );

        response.setStatus(
                HttpStatus.FORBIDDEN.value()
        );

        response.setContentType(
                MediaType.APPLICATION_PROBLEM_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        jsonMapper.writeValue(
                response.getOutputStream(),
                body
        );
    }

    private boolean isApiRequest(
            HttpServletRequest request
    ) {
        String requestPath = request.getRequestURI()
                .substring(
                        request.getContextPath().length()
                );

        return requestPath.equals("/api/v1")
                || requestPath.startsWith("/api/v1/");
    }
}