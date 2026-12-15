package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.service.dto.UserAccountSummary;
import hr.algebra.librarylendingsystem.service.exception.InvalidUserAccountOperationException;
import hr.algebra.librarylendingsystem.service.exception.UserAccountNotFoundException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminUserServiceImpl implements AdminUserService {

    private final AppUserRepository appUserRepository;

    public AdminUserServiceImpl(
            AppUserRepository appUserRepository
    ) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<UserAccountSummary> findAllUsers() {
        return appUserRepository.findAllWithRolesOrderByEmailAsc()
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void setAccountEnabled(Long userId, boolean enabled) {
        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID is required."
            );
        }

        AppUser account = appUserRepository.findByIdForUpdate(userId)
                .orElseThrow(() ->
                        new UserAccountNotFoundException(userId)
                );

        String currentUserEmail = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        if (!enabled && account.getEmail()
                .equalsIgnoreCase(currentUserEmail)) {
            throw new InvalidUserAccountOperationException(
                    "You cannot disable your own account."
            );
        }

        boolean isAdministrator = account.getRoles()
                .stream()
                .map(Role::getName)
                .anyMatch("ADMIN"::equals);

        if (isAdministrator) {
            throw new InvalidUserAccountOperationException(
                    "Administrator accounts cannot be enabled or disabled."
            );
        }

        if (account.isEnabled() == enabled) {
            return;
        }

        account.setEnabled(enabled);

        appUserRepository.saveAndFlush(account);
    }

    private UserAccountSummary toSummary(AppUser user) {
        List<String> roles = user.getRoles()
                .stream()
                .map(Role::getName)
                .sorted()
                .toList();

        return new UserAccountSummary(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.isEnabled(),
                roles
        );
    }
}
