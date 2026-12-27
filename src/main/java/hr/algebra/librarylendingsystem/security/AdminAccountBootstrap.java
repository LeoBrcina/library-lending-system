package hr.algebra.librarylendingsystem.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "library.admin-bootstrap",
        name = "enabled",
        havingValue = "true"
)
public class AdminAccountBootstrap implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(AdminAccountBootstrap.class);

    private final AdminAccountProvisioningService provisioningService;
    private final String email;
    private final String password;
    private final String firstName;
    private final String lastName;

    public AdminAccountBootstrap(
            AdminAccountProvisioningService provisioningService,
            @Value("${BOOTSTRAP_ADMIN_EMAIL:}") String email,
            @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String password,
            @Value("${BOOTSTRAP_ADMIN_FIRST_NAME:}") String firstName,
            @Value("${BOOTSTRAP_ADMIN_LAST_NAME:}") String lastName
    ) {
        this.provisioningService = provisioningService;
        this.email = email;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean created = provisioningService.provision(
                email,
                password,
                firstName,
                lastName
        );

        if (created) {
            log.info(
                    "Administrator bootstrap completed: account created."
            );
        } else {
            log.info(
                    "Administrator bootstrap completed: existing account retained."
            );
        }
    }
}