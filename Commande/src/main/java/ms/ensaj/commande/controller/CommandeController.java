package ms.ensaj.commande.controller;


import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import ms.ensaj.commande.dto.CommandeRequest;
import ms.ensaj.commande.service.CommandeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/commande")
public class CommandeController {

    private final CommandeService commandeService;

    public CommandeController(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @CircuitBreaker(name = "catalogue", fallbackMethod = "fallbackMethod")
    public String etablirCommande(@RequestBody CommandeRequest commandeRequest) {
        commandeService.etablirCommande(commandeRequest);
        return "Commande etablie avec succès";
    }

    // Update fallback signature to accept Throwable instead of RuntimeException
    public String fallbackMethod(CommandeRequest commandeRequest, Throwable throwable) {
        return "Problème de connexion avec le service catalogue. Veuillez réessayer plus tard.";
    }
}