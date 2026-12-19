package ms.ensaj.commande.exception;

/** Catalogue could not be reached, timed out or failed (5xx). The order was NOT placed. */
public class CatalogueIndisponibleException extends RuntimeException {

    public CatalogueIndisponibleException(Throwable cause) {
        super("Le service catalogue est indisponible", cause);
    }
}
