package ms.ensaj.catalogue;

import ms.ensaj.catalogue.repository.CatalogueRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Smoke test: the whole Spring application starts against a real MySQL
 * (started in Docker by Testcontainers). Catches broken config, bad JPA mappings, missing beans...
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class CatalogueApplicationTests {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    CatalogueRepository catalogueRepository;

    @Autowired
    CommandLineRunner seeder;

    @Test
    void contextLoads() {
    }

    // Regression test: the startup seeder used to insert the demo rows again on every restart
    @Test
    void seedingTwiceDoesNotCreateDuplicates() throws Exception {
        seeder.run();   // the application already ran it once at startup; simulate a restart

        assertThat(catalogueRepository.count()).isEqualTo(2);
        assertThat(catalogueRepository.findBySkuCode("iphone_13")).isPresent();
    }
}
