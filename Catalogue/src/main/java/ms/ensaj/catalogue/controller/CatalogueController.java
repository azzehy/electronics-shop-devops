package ms.ensaj.catalogue.controller;

import jakarta.validation.Valid;
import ms.ensaj.catalogue.dto.CatalogueReponse;
import ms.ensaj.catalogue.dto.ReservationRequest;
import ms.ensaj.catalogue.dto.StockRequest;
import ms.ensaj.catalogue.service.CatalogueService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Who may call what is decided by the Gateway:
 *   GET  /api/catalogue?skuCode=...            anyone (show "in stock" / "sold out")
 *   PUT  /api/catalogue/{skuCode}/stock        admin only
 *   POST /api/catalogue/reservations/**        nobody from outside: only Commande, inside the network
 */
@RestController
@RequestMapping("/api/catalogue")
public class CatalogueController {

    private final CatalogueService catalogueService;

    public CatalogueController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @GetMapping
    public List<CatalogueReponse> etatDuStock(@RequestParam List<String> skuCode) {
        return catalogueService.etatDuStock(skuCode);
    }

    @PutMapping("/{skuCode}/stock")
    public CatalogueReponse definirStock(@PathVariable String skuCode, @Valid @RequestBody StockRequest request) {
        return catalogueService.definirStock(skuCode, request.quantite());
    }

    /** 200 = reserved (or already reserved by this order). 409 = not enough stock, nothing reserved. */
    @PostMapping("/reservations")
    public void reserver(@Valid @RequestBody ReservationRequest request) {
        try {
            catalogueService.reserver(request);
        } catch (DataIntegrityViolationException e) {
            // Two identical requests raced: the other one won the unique constraint.
            // If it did reserve, this retry is a success too (idempotent); otherwise report the error.
            if (!catalogueService.estReservee(request.numCommande())) {
                throw e;
            }
        }
    }

    /** Gives the units back. Idempotent: always 200, even if already released or unknown. */
    @PostMapping("/reservations/{numCommande}/liberation")
    public void liberer(@PathVariable String numCommande) {
        catalogueService.liberer(numCommande);
    }
}
