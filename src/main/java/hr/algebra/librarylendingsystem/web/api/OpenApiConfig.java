package hr.algebra.librarylendingsystem.web.api;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Library Lending System API",
                version = "1.0.0",
                description = """
                        Versioned REST API for managing Book Titles and
                        Physical Copies in the Library Lending System.

                        Catalog GET operations are public.

                        Write operations require a LIBRARIAN or ADMIN
                        account authenticated through the existing
                        Spring Security form-login session.

                        The browser sends the JSESSIONID cookie.
                        Write requests also require a valid
                        X-CSRF-TOKEN header.

                        Anonymous write requests with a valid CSRF
                        token redirect to /login. Unauthorized roles
                        or missing CSRF tokens produce HTTP 403.

                        This API does not use JWT authentication.
                        """
        ),
        tags = {
                @Tag(
                        name = "Book Titles",
                        description = "Book Title catalog and lifecycle management"
                ),
                @Tag(
                        name = "Physical Copies",
                        description = "Physical inventory and copy lifecycle management"
                )
        }
)
@SecurityScheme(
        name = "sessionCookie",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.COOKIE,
        paramName = "JSESSIONID",
        description = """
                Spring Security session cookie obtained through /login.

                For same-origin requests, the browser sends its
                authenticated session cookie automatically.

                Only LIBRARIAN and ADMIN may execute write operations.
                A valid X-CSRF-TOKEN header is also required.

                The cookie is not a JWT or bearer token.
                """
)
public class OpenApiConfig {
}
