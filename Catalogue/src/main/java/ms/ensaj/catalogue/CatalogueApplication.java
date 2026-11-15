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

    @Bean
    public CommandLineRunner commandLineRunner(CatalogueRepository
                                                       catalogueRepository) {
        return args -> {
            Catalogue catalogue1= new Catalogue();
            catalogue1.setSkuCode("iphone_13");
            catalogue1.setQuantite(100);
            Catalogue catalogue2= new Catalogue();
            catalogue2.setSkuCode("iphone_15");
            catalogue2.setQuantite(0);
            catalogueRepository.save(catalogue1);
            catalogueRepository.save(catalogue2);
        };
    }

}
