package ms.ensaj.catalogue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CatalogueApplication {

    // No demo seed any more: stock rows are keyed by the real product ids (MongoDB),
    // and the admin sets the quantities from the "Manage products" page.
    public static void main(String[] args) {
        SpringApplication.run(CatalogueApplication.class, args);
    }
}
