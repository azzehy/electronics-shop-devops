package ms.ensaj.catalogue.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** One line of a reservation: this product, this many units (at least 1). */
public record ArticleReservation(
        @NotBlank String skuCode,
        @NotNull @Min(1) Integer quantite) {
}
