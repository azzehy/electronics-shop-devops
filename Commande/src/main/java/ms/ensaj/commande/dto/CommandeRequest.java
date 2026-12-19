package ms.ensaj.commande.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** An order as sent by the frontend. Invalid input is rejected with 400 before any stock is touched. */
public class CommandeRequest {

    @NotEmpty
    private List<@Valid ArticleLigneCommandeDto> articleLigneCommandeDtoList;

    @NotBlank
    private String nom;

    @NotBlank
    private String prenom;

    @NotBlank
    @Email
    private String email;

    public CommandeRequest() {
    }

    public CommandeRequest(List<ArticleLigneCommandeDto> articleLigneCommandeDtoList, String nom, String prenom, String email) {
        this.articleLigneCommandeDtoList = articleLigneCommandeDtoList;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
    }

    public List<ArticleLigneCommandeDto> getArticleLigneCommandeDtoList() {
        return articleLigneCommandeDtoList;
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

    public void setArticleLigneCommandeDtoList(List<ArticleLigneCommandeDto> articleLigneCommandeDtoList) {
        this.articleLigneCommandeDtoList = articleLigneCommandeDtoList;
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
}
