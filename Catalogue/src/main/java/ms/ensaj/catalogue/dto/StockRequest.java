package ms.ensaj.catalogue.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Admin sets how many units of a product are available (0 = sold out). */
public record StockRequest(@NotNull @Min(0) Integer quantite) {
}
