package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.repository.CategoryRepository;
import hr.algebra.librarylendingsystem.service.dto.AcquisitionCategoryOption;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AcquisitionCategoryQueryService {

    private final CategoryRepository categoryRepository;

    public AcquisitionCategoryQueryService(
            CategoryRepository categoryRepository
    ) {
        this.categoryRepository = categoryRepository;
    }

    @PreAuthorize("hasAnyRole('LIBRARIAN', 'ADMIN')")
    @Transactional(readOnly = true)
    public List<AcquisitionCategoryOption> findAll() {
        return categoryRepository.findAll(
                        Sort.by(
                                Sort.Order.asc("name"),
                                Sort.Order.asc("code")
                        )
                )
                .stream()
                .map(category ->
                        new AcquisitionCategoryOption(
                                category.getCode(),
                                category.getName()
                        )
                )
                .toList();
    }
}