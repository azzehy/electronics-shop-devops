package ms.ensaj.commande.dto;

/** Answer to a successful order (201): the order number lets the user and support find it. */
public record CommandeReponse(String numCommande, String message) {
}
