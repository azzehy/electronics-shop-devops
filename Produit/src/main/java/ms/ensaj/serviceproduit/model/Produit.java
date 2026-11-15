package ms.ensaj.serviceproduit.model;


import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.repository.MongoRepository;

@Document(collection = "produits")
public class Produit {
    @Id
    private String id;
    private String libelle;
    private String description;
    private Double prix;
    private String imageUrl;

    public Produit() {
    }
    public Produit(String libelle, Double prix, String description) {
        this.libelle = libelle;
        this.prix = prix;
        this.description = description;
    }

    public Produit(String libelle, String description,  String imageUrl, Double prix) {
        this.libelle = libelle;
        this.description = description;
        this.prix = prix;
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


