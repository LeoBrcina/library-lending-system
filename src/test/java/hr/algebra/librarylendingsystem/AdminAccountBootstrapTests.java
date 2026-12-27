
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.AdminAccountBootstrap;
import hr.algebra.librarylendingsystem.security.AdminAccountProvisioningService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AdminAccountBootstrapTests {

    @Test
    void shouldNotRegisterBootstrapWhenPropertyIsMissing() {
        AdminAccountProvisioningService service =
                mock(AdminAccountProvisioningService.class);

        contextRunner(service)
                .run(context -> {
                    assertThat(context)
                            .doesNotHaveBean(AdminAccountBootstrap.class);
                });

        verifyNoInteractions(service);
    }

    @Test
    void shouldNotRegisterBootstrapWhenDisabled() {
        AdminAccountProvisioningService service =
                mock(AdminAccountProvisioningService.class);

        contextRunner(service)
                .withPropertyValues(
                        "library.admin-bootstrap.enabled=false"
                )
                .run(context -> {
                    assertThat(context)
                            .doesNotHaveBean(AdminAccountBootstrap.class);
                });

        verifyNoInteractions(service);
    }

    @Test
    void shouldExecuteProvisioningWhenExplicitlyEnabled() {
        AdminAccountProvisioningService service =
                mock(AdminAccountProvisioningService.class);

        contextRunner(service)
                .withPropertyValues(
                        "library.admin-bootstrap.enabled=true",
                        "BOOTSTRAP_ADMIN_EMAIL=admin@example.com",
                        "BOOTSTRAP_ADMIN_PASSWORD=BootstrapPassword123!",
                        "BOOTSTRAP_ADMIN_FIRST_NAME=Test",
                        "BOOTSTRAP_ADMIN_LAST_NAME=Administrator"
                )
                .run(context -> {
                    assertThat(context)
                            .hasSingleBean(AdminAccountBootstrap.class);

                    AdminAccountBootstrap bootstrap =
                            context.getBean(AdminAccountBootstrap.class);

                    bootstrap.run(new DefaultApplicationArguments(
                            new String[0]
                    ));
                });

        verify(service).provision(
                "admin@example.com",
                "BootstrapPassword123!",
                "Test",
                "Administrator"
        );

        verifyNoMoreInteractions(service);
    }

    private ApplicationContextRunner contextRunner(
            AdminAccountProvisioningService service
    ) {
        return new ApplicationContextRunner()
                .withBean(
                        AdminAccountProvisioningService.class,
                        () -> service
                )
                .withUserConfiguration(AdminAccountBootstrap.class);
    }
}
