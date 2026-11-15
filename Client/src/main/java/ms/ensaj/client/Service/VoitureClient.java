package ms.ensaj.client.Service;

import ms.ensaj.client.Model.Voiture;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(
        name = "service-voiture",
        contextId = "voitureClient"
)
public interface VoitureClient {

    @GetMapping("/clients/{id}/voitures")
    List<Voiture> voituresByClient(@PathVariable("id") Long clientId);
}
