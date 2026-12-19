package ms.ensaj.catalogue.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Sent by Commande (never by the browser: the Gateway blocks this endpoint).
 * numCommande is the idempotency key: sending the same request twice reserves once.
 */
public record ReservationRequest(
        @NotBlank String numCommande,
        @NotEmpty List<@Valid ArticleReservation> articles) {
}
