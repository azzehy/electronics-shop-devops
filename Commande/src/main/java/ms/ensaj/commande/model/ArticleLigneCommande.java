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
    //Stok keeping Unit (unité de gestion des stocks):.
    private String skucode;
    private BigDecimal prix;
    private Integer quantite;

    public ArticleLigneCommande() {
    }

    public ArticleLigneCommande(String skucode, BigDecimal prix, Integer quantite) {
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


    public Integer getQuantite() {
        return quantite;
    }

    public BigDecimal getPrix() {
        return prix;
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

    public void setId(Long id) {
        this.id = id;
    }
}
