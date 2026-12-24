package fleet.app;

import java.util.List;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** With arguments, runs one command and exits. Without arguments, stays up without serving requests. */
@SpringBootApplication(scanBasePackages = "fleet")
@ConfigurationPropertiesScan("fleet")
@EntityScan("fleet")
@EnableJpaRepositories("fleet")
public class FleetApplication {

    public static void main(String[] args) {
        if (0 == args.length) {
            SpringApplication.run(FleetApplication.class);
        } else {
            System.exit(runCommand(List.of(args)));
        }
    }

    static int runCommand(List<String> arguments) {
        SpringApplication application = new SpringApplication(FleetApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setBannerMode(Banner.Mode.OFF);
        application.setLogStartupInfo(false);
        // The arguments are not given to Spring, so that they cannot override its settings.
        try (ConfigurableApplicationContext context = application.run()) {
            return context.getBean(CommandDispatcher.class).dispatch(arguments, System.out, System.err);
        }
    }
}
