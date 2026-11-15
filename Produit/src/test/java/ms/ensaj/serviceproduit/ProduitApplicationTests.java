package ms.ensaj.serviceproduit;

import com.fasterxml.jackson.databind.ObjectMapper;
import ms.ensaj.serviceproduit.dto.ProduitRequest;
import ms.ensaj.serviceproduit.repository.ProduitRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest
class ProduitApplicationTests {

    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:latest");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProduitRepository produitRepository;

    @DynamicPropertySource
    static void setProperties(DynamicPropertyRegistry dynamicPropertyRegistry) {
        dynamicPropertyRegistry.add("spring.data.mongodb.uri", mongoDBContainer::getReplicaSetUrl);
    }

    /*@Test
    void shouldCreateProduit() throws Exception {
        ProduitRequest produitRequest = ProduitRequest.builder()
                .libelle("TV")
                .description("Télévision")
                .prix(5000.0)
                .build();

        String produitRequestString = objectMapper.writeValueAsString(produitRequest);

        mockMvc.perform(MockMvcRequestBuilders.post("/api/produit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(produitRequestString))
                .andExpect(status().isCreated());

        Assertions.assertEquals(1, produitRepository.findAll().size());
    }*/

}
