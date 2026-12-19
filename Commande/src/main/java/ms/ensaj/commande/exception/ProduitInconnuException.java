package ms.ensaj.commande.exception;

import java.util.List;

/** The order contains products that do not exist (deleted, or a forged id). */
public class ProduitInconnuException extends RuntimeException {

    private final List<String> skuCodes;

    public ProduitInconnuException(List<String> skuCodes) {
        super("Produit inconnu : " + String.join(", ", skuCodes));
        this.skuCodes = List.copyOf(skuCodes);
    }

    public List<String> getSkuCodes() {
        return skuCodes;
    }
}
