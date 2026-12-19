package ms.ensaj.catalogue.exception;

import java.util.List;

/** Thrown when at least one product of a reservation is unknown or has too few units left. */
public class StockInsuffisantException extends RuntimeException {

    private final List<String> skuCodes;

    public StockInsuffisantException(List<String> skuCodes) {
        super("Stock insuffisant pour : " + String.join(", ", skuCodes));
        this.skuCodes = List.copyOf(skuCodes);
    }

    public List<String> getSkuCodes() {
        return skuCodes;
    }
}
