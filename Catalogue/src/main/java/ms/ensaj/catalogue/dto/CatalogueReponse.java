package ms.ensaj.catalogue.dto;

/**
 * Stock of one product as seen from outside.
 * An unknown product is reported too (quantite 0, not in stock) instead of being left out:
 * leaving it out is what made Commande believe "no answer = everything is in stock".
 */
public record CatalogueReponse(String skuCode, int quantite, boolean estEnStock) {
}
