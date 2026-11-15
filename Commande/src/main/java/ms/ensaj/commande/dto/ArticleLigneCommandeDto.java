package ms.ensaj.commande.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;



public class ArticleLigneCommandeDto{
    private Long id;
    private String skucode;
    private BigDecimal prix;
    private Integer quantite;

    public ArticleLigneCommandeDto() {
    }

    public ArticleLigneCommandeDto(String skucode, BigDecimal prix, Integer quantite) {
        this.skucode = skucode;
        this.prix = prix;
        this.quantite = quantite;
    }

    public Long getId() {
        return id;
    }

    public String getSkucode() {
        return skucode;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public Integer getQuantite() {
        return quantite;
    }

    public void setSkucode(String skucode) {
        this.skucode = skucode;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
    }
}