package ms.ensaj.commande.dto;

import java.math.BigDecimal;

/**
 * Answer to a successful order (201): the order number lets the user and support find it,
 * and the total is what the SERVER charged (computed from Produit's prices).
 */
public record CommandeReponse(String numCommande, BigDecimal total, String message) {
}
