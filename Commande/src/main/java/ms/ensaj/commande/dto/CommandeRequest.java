package ms.ensaj.commande.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;


public class CommandeRequest {
    private List<ArticleLigneCommandeDto> articleLigneCommandeDtoList;
    private String nom;
    private String prenom;
    private String email;

    public CommandeRequest() {
    }

    public CommandeRequest(List<ArticleLigneCommandeDto> articleLigneCommandeDtoList, String nom, String prenom, String email) {
        this.articleLigneCommandeDtoList = articleLigneCommandeDtoList;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public CommandeRequest(List<ArticleLigneCommandeDto> articleLigneCommandeDtoList) {
        this.articleLigneCommandeDtoList = articleLigneCommandeDtoList;
    }

    public List<ArticleLigneCommandeDto> getArticleLigneCommandeDtoList() {
        return articleLigneCommandeDtoList;
    }

    public void setArticleLigneCommandeDtoList(List<ArticleLigneCommandeDto> articleLigneCommandeDtoList) {
        this.articleLigneCommandeDtoList = articleLigneCommandeDtoList;
    }
}