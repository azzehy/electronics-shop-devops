package ms.ensaj.catalogue;

import ms.ensaj.catalogue.model.Catalogue;
import ms.ensaj.catalogue.repository.CatalogueRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CatalogueApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogueApplication.class, args);
    }

    // Demo stock, inserted at startup. Idempotent: a SKU already in the database is not inserted again,
    // so restarting the service no longer creates duplicate rows.
    @Bean
    public CommandLineRunner commandLineRunner(CatalogueRepository catalogueRepository) {
        return args -> {
            seed(catalogueRepository, "iphone_13", 100);
            seed(catalogueRepository, "iphone_15", 0);
        };
    }

    private static void seed(CatalogueRepository catalogueRepository, String skuCode, int quantite) {
        if (catalogueRepository.existsBySkuCode(skuCode)) {
            return;
        }
        Catalogue catalogue = new Catalogue();
        catalogue.setSkuCode(skuCode);
        catalogue.setQuantite(quantite);
        catalogueRepository.save(catalogue);
    }

}
