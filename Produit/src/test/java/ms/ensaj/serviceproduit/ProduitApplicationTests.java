package ms.ensaj.serviceproduit;

import ms.ensaj.serviceproduit.repository.ProduitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the Produit service against a real MongoDB started in Docker (Testcontainers)
 * and checks create / list / update / delete through the HTTP API.
 */
@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest
@ActiveProfiles("test")
class ProduitApplicationTests {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired
    MockMvc mvc;

    @Autowired
    ProduitRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    private void createProduct(String libelle, String prix) throws Exception {
        // multipart/form-data like the admin page sends it, without an image
        mvc.perform(multipart("/api/produit")
                        .param("libelle", libelle)
                        .param("description", "Test product")
                        .param("prix", prix))
                .andExpect(status().isCreated());
    }

    @Test
    void createdProductsAppearInTheList() throws Exception {
        createProduct("TV", "5000");
        createProduct("Phone", "2999.5");

        mvc.perform(get("/api/produit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].libelle").value("TV"))
                .andExpect(jsonPath("$[1].prix").value(2999.5));
    }

    @Test
    void productsCanBeFetchedByIdAndUnknownIdsAreLeftOut() throws Exception {
        createProduct("TV", "5000");
        String id = repository.findAll().get(0).getId();

        // what Commande calls to get the real price of each ordered product
        mvc.perform(get("/api/produit").param("id", id).param("id", "does-not-exist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].prix").value(5000.0));
    }

    @Test
    void aProductCanBeUpdated() throws Exception {
        createProduct("Laptop", "8000");
        String id = repository.findAll().get(0).getId();

        mvc.perform(put("/api/produit/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"libelle":"Gaming Laptop","description":"Updated","prix":7500}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.libelle").value("Gaming Laptop"))
                .andExpect(jsonPath("$.prix").value(7500.0));
    }

    @Test
    void aProductCanBeDeleted() throws Exception {
        createProduct("Mouse", "150");
        String id = repository.findAll().get(0).getId();

        mvc.perform(delete("/api/produit/{id}", id)).andExpect(status().isOk());

        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void missingFieldsAreRejected() throws Exception {
        mvc.perform(multipart("/api/produit").param("libelle", "No price"))
                .andExpect(status().isBadRequest());
    }
}
