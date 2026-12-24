package fleet.app;

import fleet.permissions.service.DataLoader;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/** Starts the whole application on a PostgreSQL that runs the real schema files, and loads test data. */
@SpringBootTest(
        classes = FleetApplication.class,
        properties = {
            "fleet.data-folder=src/test/resources/fixtures",
            // Counts the statements, for the tests of list reads.
            "spring.jpa.properties.hibernate.generate_statistics=true",
            "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=warn"
        })
@AutoConfigureMockMvc
@ActiveProfiles({"test", "local"})
public abstract class DatabaseTest {

    // One container for all database tests. Testcontainers removes it when the test run ends.
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17.12-alpine3.25")
            .withDatabaseName("fleet")
            .withUsername("postgres")
            .withEnv("POSTGRES_HOST_AUTH_METHOD", "trust")
            .withCopyFileToContainer(
                    MountableFile.forHostPath("../a/db/schema.sql"),
                    "/docker-entrypoint-initdb.d/10-permissions.sql")
            .withCopyFileToContainer(
                    MountableFile.forHostPath("../b/db/schema.sql"),
                    "/docker-entrypoint-initdb.d/20-fleet-health.sql")
            .withCopyFileToContainer(
                    MountableFile.forHostPath("../c/db/schema.sql"),
                    "/docker-entrypoint-initdb.d/30-releases.sql")
            .withCopyFileToContainer(
                    MountableFile.forHostPath("db/roles.sql"), "/docker-entrypoint-initdb.d/90-roles.sql");

    static {
        POSTGRES.start();
    }

    @Autowired
    DataLoader loader;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("fleet.owner-datasource.url", POSTGRES::getJdbcUrl);
    }

    @BeforeEach
    void loadTheTestData() {
        loader.load();
    }
}
