package hr.algebra.librarylendingsystem;

import com.jayway.jsonpath.JsonPath;
import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.BookCopy;
import hr.algebra.librarylendingsystem.domain.BookTitle;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.BookCopyRepository;
import hr.algebra.librarylendingsystem.repository.BookTitleRepository;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.MemberRegistrationService;
import hr.algebra.librarylendingsystem.service.ai.PurchaseSuggestionAiProvider;
import hr.algebra.librarylendingsystem.service.ai.StubPurchaseSuggestionAiProvider;
import hr.algebra.librarylendingsystem.service.dto.MemberRegistrationCommand;
import hr.algebra.librarylendingsystem.support.PostgresTestcontainersConfiguration;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.datasource.password=library_test",
        "library.ai.provider=stub",
        "library.ai.gemini.api-key="
})
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfiguration.class)
class PostgresApplicationIntegrationTests {

    private static final String CATALOG_PATH =
            "/api/v1/book-titles";

    private static final String PASSWORD =
            "ContainerTestPassword123!";

    @Autowired
    private PostgreSQLContainer postgresContainer;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Flyway flyway;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRegistrationService registrationService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BookTitleRepository bookTitleRepository;

    @Autowired
    private BookCopyRepository bookCopyRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PurchaseSuggestionAiProvider aiProvider;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void verifyContainerDatabase() throws SQLException {
        assertThat(postgresContainer.isRunning()).isTrue();

        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getURL())
                    .isEqualTo(postgresContainer.getJdbcUrl());

            assertThat(connection.getCatalog())
                    .isEqualTo("library_lending_test");
        }
    }

    @Test
    void shouldInitializeApplicationAgainstPostgresContainer()
            throws SQLException {

        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName())
                    .isEqualTo("PostgreSQL");

            assertThat(connection.getMetaData().getDatabaseMajorVersion())
                    .isEqualTo(17);
        }

        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().applied()).isNotEmpty();

        assertThat(roleRepository.findAll())
                .extracting(Role::getName)
                .contains("MEMBER", "LIBRARIAN", "ADMIN");

        assertThat(categoryRepository.findByCode("FICTION"))
                .isPresent();

        assertThat(aiProvider)
                .isInstanceOf(StubPurchaseSuggestionAiProvider.class);
    }

    @Test
    void shouldRegisterAndAuthenticateMemberAgainstContainer()
            throws Exception {

        String email = registerMember();

        AppUser member = appUserRepository
                .findWithRolesByEmailIgnoreCase(email)
                .orElseThrow();

        assertThat(member.getId()).isNotNull();
        assertThat(member.isEnabled()).isTrue();

        assertThat(member.getFirstName())
                .isEqualTo("Container");

        assertThat(member.getLastName())
                .isEqualTo("Member");

        assertThat(member.getPasswordHash())
                .isNotEqualTo(PASSWORD)
                .startsWith("$2");

        assertThat(passwordEncoder.matches(
                PASSWORD,
                member.getPasswordHash()
        )).isTrue();

        assertThat(member.getRoles())
                .extracting(Role::getName)
                .containsExactly("MEMBER");

        mockMvc.perform(
                        formLogin()
                                .user(email)
                                .password(PASSWORD)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(authenticated()
                        .withUsername(email)
                        .withRoles("MEMBER"));
    }

    @Test
    void shouldCreateCatalogTitleAndCopyThroughAuthenticatedRest()
            throws Exception {

        String librarianEmail = createLibrarian();

        MockHttpSession librarianSession = login(
                librarianEmail,
                "LIBRARIAN"
        );

        String title = "Container Catalog " + UUID.randomUUID();
        Long categoryId = fictionCategoryId();

        MvcResult createdTitle = mockMvc.perform(
                        post(CATALOG_PATH)
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(titleRequest(title, categoryId))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.primaryCategoryId")
                        .value(categoryId))
                .andReturn();

        Long titleId = responseId(createdTitle);

        String titlePath = CATALOG_PATH + "/" + titleId;

        assertThat(createdTitle.getResponse().getHeader("Location"))
                .isEqualTo(titlePath);

        String inventoryCode = "TC-" + UUID.randomUUID();

        String copyRequest = """
                {
                    "inventoryCode": "%s",
                    "copyCondition": "GOOD"
                }
                """.formatted(inventoryCode);

        MvcResult createdCopy = mockMvc.perform(
                        post(titlePath + "/copies")
                                .session(librarianSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(copyRequest)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookTitleId").value(titleId))
                .andExpect(jsonPath("$.inventoryCode")
                        .value(inventoryCode))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andReturn();

        Long copyId = responseId(createdCopy);

        BookTitle persistedTitle = bookTitleRepository
                .findById(titleId)
                .orElseThrow();

        assertThat(persistedTitle.getTitle())
                .isEqualTo(title);

        BookCopy persistedCopy = bookCopyRepository
                .findByInventoryCode(inventoryCode)
                .orElseThrow();

        assertThat(persistedCopy.getId())
                .isEqualTo(copyId);

        assertThat(persistedCopy.getBookTitle().getId())
                .isEqualTo(titleId);

        assertThat(persistedCopy.getStatus())
                .isEqualTo("AVAILABLE");

        mockMvc.perform(get(titlePath))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(titleId))
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.categoryIds[0]")
                        .value(categoryId));

        mockMvc.perform(get(titlePath + "/copies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(copyId))
                .andExpect(jsonPath("$.content[0].bookTitleId")
                        .value(titleId))
                .andExpect(jsonPath("$.content[0].inventoryCode")
                        .value(inventoryCode))
                .andExpect(jsonPath("$.content[0].status")
                        .value("AVAILABLE"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void shouldRejectMemberCatalogModificationWithoutPersistingData()
            throws Exception {

        String memberEmail = registerMember();

        MockHttpSession memberSession = login(
                memberEmail,
                "MEMBER"
        );

        String title = "Forbidden Catalog " + UUID.randomUUID();

        long titleCountBefore = bookTitleRepository.count();

        mockMvc.perform(
                        post(CATALOG_PATH)
                                .session(memberSession)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(titleRequest(
                                        title,
                                        fictionCategoryId()
                                ))
                )
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(403));

        assertThat(bookTitleRepository.count())
                .isEqualTo(titleCountBefore);
    }

    private String registerMember() {
        String email = "tc-member-"
                + UUID.randomUUID()
                + "@example.com";

        registrationService.register(
                new MemberRegistrationCommand(
                        "Container",
                        "Member",
                        email,
                        PASSWORD,
                        PASSWORD
                )
        );

        return email;
    }

    private String createLibrarian() {
        String email = "tc-librarian-"
                + UUID.randomUUID()
                + "@example.com";

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status -> {
            Role librarianRole = roleRepository
                    .findByName("LIBRARIAN")
                    .orElseThrow();

            AppUser librarian = new AppUser(
                    email,
                    passwordEncoder.encode(PASSWORD),
                    "Container",
                    "Librarian"
            );

            librarian.addRole(librarianRole);

            appUserRepository.saveAndFlush(librarian);
        });

        return email;
    }

    private MockHttpSession login(
            String email,
            String role
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        formLogin()
                                .user(email)
                                .password(PASSWORD)
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(authenticated()
                        .withUsername(email)
                        .withRoles(role))
                .andReturn();

        MockHttpSession session = (MockHttpSession)
                result.getRequest().getSession(false);

        assertThat(session).isNotNull();

        return session;
    }

    private Long fictionCategoryId() {
        return categoryRepository
                .findByCode("FICTION")
                .orElseThrow()
                .getId();
    }

    private String titleRequest(
            String title,
            Long categoryId
    ) {
        return """
                {
                    "title": "%s",
                    "authors": "Container Test Author",
                    "publicationYear": 2020,
                    "description": "Catalog integration test.",
                    "categoryIds": [%d],
                    "primaryCategoryId": %d
                }
                """.formatted(
                title,
                categoryId,
                categoryId
        );
    }

    private Long responseId(MvcResult result)
            throws Exception {

        Number id = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id"
        );

        return id.longValue();
    }
}