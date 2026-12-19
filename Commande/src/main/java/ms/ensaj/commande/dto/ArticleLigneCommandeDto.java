package ms.ensaj.commande.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * One cart line sent by the frontend: WHICH product and HOW MANY. No price: the price is read
 * from the Produit service when the order is placed (a "prix" sent by an old client is ignored).
 *
 * skuCode = the product's id. It used to be called "skucode" here while the frontend sent
 * "skuCode": JSON names are case-sensitive, so the value was silently dropped (null).
 */
public class ArticleLigneCommandeDto {

    @NotBlank
    private String skuCode;

    @NotNull
    @Min(1)
    private Integer quantite;

    public ArticleLigneCommandeDto() {
    }

    public ArticleLigneCommandeDto(String skuCode, Integer quantite) {
        this.skuCode = skuCode;
        this.quantite = quantite;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public Integer getQuantite() {
        return quantite;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
    }
}
