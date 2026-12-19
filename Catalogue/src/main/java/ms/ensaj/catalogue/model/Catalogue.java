package ms.ensaj.catalogue.model;

import jakarta.persistence.*;

/**
 * Stock of one product. skuCode = the product's id in the Produit service (MongoDB),
 * so the frontend, Commande and Catalogue all speak about the same thing.
 */
@Entity
@Table(name = "t_catalogue")
public class Catalogue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unique: two rows for the same product would make "how many are left?" ambiguous.
    @Column(nullable = false, unique = true)
    private String skuCode;

    @Column(nullable = false)
    private Integer quantite;

    public Catalogue() {
    }

    public Catalogue(String skuCode, Integer quantite) {
        this.skuCode = skuCode;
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

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
    }
}
