package ms.ensaj.commande.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name="t_article_commande")

public class ArticleLigneCommande {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // Stock Keeping Unit = the product's id. The Java name follows the API (skuCode);
    // the column keeps its old name so existing orders stay readable.
    @Column(name = "skucode")
    private String skuCode;
    private BigDecimal prix;
    private Integer quantite;

    public ArticleLigneCommande() {
    }

    public ArticleLigneCommande(String skuCode, BigDecimal prix, Integer quantite) {
        this.skuCode = skuCode;
        this.prix = prix;
        this.quantite = quantite;
    }

    public Long getId() {
        return id;
    }

    public String getSkuCode() {
        return skuCode;
    }


    public Integer getQuantite() {
        return quantite;
    }

    public BigDecimal getPrix() {
        return prix;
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

    public void setId(Long id) {
        this.id = id;
    }
}
