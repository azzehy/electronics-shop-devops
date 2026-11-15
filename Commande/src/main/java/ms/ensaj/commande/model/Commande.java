package ms.ensaj.commande.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Entity
@Table(name = "t_commande")

public class Commande {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    private String NumCommande;

    @OneToMany(cascade = CascadeType.ALL)
    private List<ArticleLigneCommande> articleLigneCommande;

    public Commande() {
    }

    public Commande(String numCommande, List<ArticleLigneCommande> articleLigneCommande) {
        NumCommande = numCommande;
        this.articleLigneCommande = articleLigneCommande;
    }

    public Long getId() {
        return id;
    }

    public String getNumCommande() {
        return NumCommande;
    }

    public List<ArticleLigneCommande> getArticleLigneCommande() {
        return articleLigneCommande;
    }

    public void setNumCommande(String numCommande) {
        NumCommande = numCommande;
    }

    public void setArticleLigneCommande(List<ArticleLigneCommande> articleLigneCommande) {
        this.articleLigneCommande = articleLigneCommande;
    }
}