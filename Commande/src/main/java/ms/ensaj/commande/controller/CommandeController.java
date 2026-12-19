package ms.ensaj.commande.controller;

import jakarta.validation.Valid;
import ms.ensaj.commande.dto.CommandeReponse;
import ms.ensaj.commande.dto.CommandeRequest;
import ms.ensaj.commande.service.CommandeService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/commande")
public class CommandeController {

    private final CommandeService commandeService;

    public CommandeController(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    /**
     * 201 + order number on success. Errors are real HTTP errors (see ApiExceptionHandler):
     * the old @CircuitBreaker fallback here turned EVERY exception, even "out of stock",
     * into "201 Created". The circuit breaker now sits on the Catalogue call only.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommandeReponse etablirCommande(@Valid @RequestBody CommandeRequest commandeRequest) {
        return commandeService.etablirCommande(commandeRequest);
    }
}
