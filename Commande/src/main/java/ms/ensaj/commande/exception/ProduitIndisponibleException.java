package ms.ensaj.commande.exception;

/** Produit could not be reached, timed out or failed (5xx): prices unknown, order NOT placed. */
public class ProduitIndisponibleException extends RuntimeException {

    public ProduitIndisponibleException(Throwable cause) {
        super("Le service produit est indisponible", cause);
    }
}
