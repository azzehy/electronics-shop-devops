package ms.ensaj.serviceproduit.dto;


import org.springframework.data.annotation.Id;

public class ProduitResponse {


    private String id;
    private String libelle;
    private String description;
    private Double prix;
    private String imageUrl;

    public ProduitResponse() {
    }
    public ProduitResponse(String id, String libelle,  String description, Double prix, String imageUrl) {
        this.id = id;
        this.libelle = libelle;
        this.prix = prix;
        this.description = description;
        this.imageUrl = imageUrl;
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

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setPrix(Double prix) {
        this.prix = prix;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

}
