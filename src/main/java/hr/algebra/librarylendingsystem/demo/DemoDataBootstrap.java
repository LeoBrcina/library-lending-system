package hr.algebra.librarylendingsystem.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
@ConditionalOnProperty(
        prefix = "library.demo-data",
        name = "enabled",
        havingValue = "true"
)
public class DemoDataBootstrap implements ApplicationRunner {

    private final DemoDataProvisioningService provisioningService;
    private final String memberPassword;
    private final String librarianPassword;

    public DemoDataBootstrap(
            DemoDataProvisioningService provisioningService,
            @Value("${DEMO_MEMBER_PASSWORD:}") String memberPassword,
            @Value("${DEMO_LIBRARIAN_PASSWORD:}") String librarianPassword
    ) {
        this.provisioningService = provisioningService;
        this.memberPassword = memberPassword;
        this.librarianPassword = librarianPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        provisioningService.provision(
                memberPassword,
                librarianPassword
        );
    }
}
