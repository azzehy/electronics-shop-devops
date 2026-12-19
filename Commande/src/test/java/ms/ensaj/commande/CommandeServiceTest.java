package ms.ensaj.commande;

import ms.ensaj.commande.client.CatalogueClient;
import ms.ensaj.commande.client.ProduitClient;
import ms.ensaj.commande.dto.ArticleLigneCommandeDto;
import ms.ensaj.commande.dto.CommandeRequest;
import ms.ensaj.commande.kafka.CommandeEtablieEvent;
import ms.ensaj.commande.model.Commande;
import ms.ensaj.commande.repository.CommandeRepository;
import ms.ensaj.commande.service.CommandeService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Unit test (no Spring, no database): the compensation when saving the order fails. */
class CommandeServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void siLaSauvegardeEchoueLeStockEstLibere() {
        CommandeRepository repository = mock(CommandeRepository.class);
        CatalogueClient catalogue = mock(CatalogueClient.class);
        KafkaTemplate<String, CommandeEtablieEvent> kafka = mock(KafkaTemplate.class);
        ProduitClient produits = mock(ProduitClient.class);
        when(produits.prix(anyList())).thenReturn(Map.of("p1", BigDecimal.TEN));
        when(repository.save(any(Commande.class))).thenThrow(new IllegalStateException("database down"));

        CommandeService service = new CommandeService(repository, catalogue, produits, kafka);
        CommandeRequest request = new CommandeRequest(
                List.of(new ArticleLigneCommandeDto("p1", 1)), "Doe", "Jane", "jane@shop.test");

        assertThatThrownBy(() -> service.etablirCommande(request)).hasMessage("database down");

        // the stock reserved for THIS order number is given back
        ArgumentCaptor<String> reserve = ArgumentCaptor.forClass(String.class);
        verify(catalogue).reserver(reserve.capture(), anyList());
        verify(catalogue).liberer(reserve.getValue());
        verifyNoInteractions(kafka);   // and no confirmation e-mail for an order that does not exist
    }
}
