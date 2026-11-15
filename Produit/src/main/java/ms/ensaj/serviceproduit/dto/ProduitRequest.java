package ms.ensaj.serviceproduit.dto;


import lombok.Builder;
import org.springframework.data.annotation.Id;



// une classe DTO pour les requetes du client
public class ProduitRequest {

    private String id;
    private String libelle;
    private String description;
    private Double prix;
    private String imageUrl;

    public ProduitRequest(String libelle, String description, String imageUrl, Double prix) {
        this.libelle = libelle;
        this.description = description;
        this.imageUrl = imageUrl;
        this.prix = prix;
    }

    public ProduitRequest() {
    }


    public String getId() {
        return id;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getDescription() {
        return description;
    }

    public Double getPrix() {
        return prix;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setPrix(Double prix) {
        this.prix = prix;
    }

}