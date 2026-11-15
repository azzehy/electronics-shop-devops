package ms.ensaj.catalogue.model;

import jakarta.persistence.*;


@Entity
@Table(name="t_catalogue")

public class Catalogue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String skuCode;
    private Integer quantite;


    public String getSkuCode() {
        return skuCode;
    }

    public Integer getQuantite() {
        return quantite;
    }

    public Long getId() {
        return id;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
    }
}