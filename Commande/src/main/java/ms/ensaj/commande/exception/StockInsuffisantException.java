package ms.ensaj.commande.exception;

import java.util.List;

/** Catalogue answered 409: at least one product is unknown or short. Nothing was reserved. */
public class StockInsuffisantException extends RuntimeException {

    private final List<String> skuCodes;

    public StockInsuffisantException(List<String> skuCodes) {
        super("Stock insuffisant" + (skuCodes.isEmpty() ? "" : " pour : " + String.join(", ", skuCodes)));
        this.skuCodes = List.copyOf(skuCodes);
    }

    public List<String> getSkuCodes() {
        return skuCodes;
    }
}
