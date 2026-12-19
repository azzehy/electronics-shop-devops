package ms.ensaj.commande.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * One cart line sent by the frontend.
 * skuCode = the product's id. It used to be called "skucode" here while the frontend sent
 * "skuCode": JSON names are case-sensitive, so the value was silently dropped (null).
 */
public class ArticleLigneCommandeDto {

    @NotBlank
    private String skuCode;

    private BigDecimal prix;

    @NotNull
    @Min(1)
    private Integer quantite;

    public ArticleLigneCommandeDto() {
    }

    public ArticleLigneCommandeDto(String skuCode, BigDecimal prix, Integer quantite) {
        this.skuCode = skuCode;
        this.prix = prix;
        this.quantite = quantite;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public Integer getQuantite() {
        return quantite;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
    }
}
