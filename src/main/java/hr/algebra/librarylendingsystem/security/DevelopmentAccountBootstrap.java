package hr.algebra.librarylendingsystem.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@ConditionalOnProperty(
        prefix = "library.dev-accounts",
        name = "enabled",
        havingValue = "true"
)
public class DevelopmentAccountBootstrap implements ApplicationRunner {

    private final DevelopmentAccountProvisioningService provisioningService;
    private final String memberPassword;
    private final String librarianPassword;
    private final String adminPassword;

    public DevelopmentAccountBootstrap(
            DevelopmentAccountProvisioningService provisioningService,
            @Value("${DEV_MEMBER_PASSWORD:}") String memberPassword,
            @Value("${DEV_LIBRARIAN_PASSWORD:}") String librarianPassword,
            @Value("${DEV_ADMIN_PASSWORD:}") String adminPassword
    ) {
        this.provisioningService = provisioningService;
        this.memberPassword = memberPassword;
        this.librarianPassword = librarianPassword;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        provisioningService.provisionAccounts(
                memberPassword,
                librarianPassword,
                adminPassword
        );
    }
}
