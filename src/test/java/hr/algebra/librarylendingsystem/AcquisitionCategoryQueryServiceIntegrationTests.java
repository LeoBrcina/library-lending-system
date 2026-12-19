package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.Category;
import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.service.AcquisitionCategoryQueryService;
import hr.algebra.librarylendingsystem.service.dto.AcquisitionCategoryOption;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AcquisitionCategoryQueryServiceIntegrationTests {

    @Autowired
    private AcquisitionCategoryQueryService service;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void librarianCanRetrieveCategoryOptions() {
        Category category =
                categoryRepository.saveAndFlush(
                        new Category(
                                "ACQUISITION_TEST",
                                "Acquisition Test Category"
                        )
                );

        List<AcquisitionCategoryOption> options =
                service.findAll();

        assertTrue(
                options.contains(
                        new AcquisitionCategoryOption(
                                category.getCode(),
                                category.getName()
                        )
                )
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanRetrieveCategoryOptions() {
        List<AcquisitionCategoryOption> options =
                service.findAll();

        assertFalse(options.isEmpty());

        assertTrue(
                options.stream()
                        .allMatch(option ->
                                option.code() != null
                                        && option.name() != null
                        )
        );
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void memberCannotRetrieveAcquisitionCategoryOptions() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.findAll()
        );
    }

    @Test
    @WithAnonymousUser
    void anonymousVisitorCannotRetrieveCategoryOptions() {
        assertThrows(
                AccessDeniedException.class,
                () -> service.findAll()
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void shouldOrderCategoryOptionsByName() {
        categoryRepository.saveAndFlush(
                new Category(
                        "ACQUISITION_ORDER_Z",
                        "ZZ Acquisition Category"
                )
        );

        categoryRepository.saveAndFlush(
                new Category(
                        "ACQUISITION_ORDER_A",
                        "AA Acquisition Category"
                )
        );

        List<String> codes = service.findAll()
                .stream()
                .map(AcquisitionCategoryOption::code)
                .toList();

        int firstIndex = codes.indexOf(
                "ACQUISITION_ORDER_A"
        );

        int secondIndex = codes.indexOf(
                "ACQUISITION_ORDER_Z"
        );

        assertTrue(firstIndex >= 0);
        assertTrue(secondIndex >= 0);
        assertTrue(firstIndex < secondIndex);
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void shouldUseCategoryCodeAsSecondaryOrdering() {
        categoryRepository.saveAndFlush(
                new Category(
                        "ACQUISITION_TIE_B",
                        "Acquisition Shared Name"
                )
        );

        categoryRepository.saveAndFlush(
                new Category(
                        "ACQUISITION_TIE_A",
                        "Acquisition Shared Name"
                )
        );

        List<String> codes = service.findAll()
                .stream()
                .filter(option ->
                        "Acquisition Shared Name"
                                .equals(option.name())
                )
                .map(AcquisitionCategoryOption::code)
                .toList();

        assertEquals(
                List.of(
                        "ACQUISITION_TIE_A",
                        "ACQUISITION_TIE_B"
                ),
                codes
        );
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    void shouldReturnImmutableCategoryOptions() {
        List<AcquisitionCategoryOption> options =
                service.findAll();

        assertThrows(
                UnsupportedOperationException.class,
                () -> options.add(
                        new AcquisitionCategoryOption(
                                "OTHER",
                                "Other"
                        )
                )
        );
    }
}