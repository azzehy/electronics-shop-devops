package ms.ensaj.catalogue.model;

import jakarta.persistence.*;

/**
 * "Order X took N units of product Y". One row per (order, product).
 *
 * Why keep this? It makes reserve and release IDEMPOTENT: if Commande retries a reservation
 * (network hiccup, timeout), the second call finds the rows and does not take the stock twice;
 * a release gives back exactly what was taken, once.
 */
@Entity
@Table(name = "t_reservation",
        // The idempotency key: the same order cannot reserve the same product twice,
        // even if two identical requests arrive at the same moment.
        uniqueConstraints = @UniqueConstraint(columnNames = {"numCommande", "skuCode"}))
public class StockReservation {

    public enum Statut { RESERVEE, LIBEREE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String numCommande;

    @Column(nullable = false)
    private String skuCode;

    @Column(nullable = false)
    private Integer quantite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut;

    public StockReservation() {
    }

    public StockReservation(String numCommande, String skuCode, Integer quantite) {
        this.numCommande = numCommande;
        this.skuCode = skuCode;
        this.quantite = quantite;
        this.statut = Statut.RESERVEE;
    }

    public Long getId() {
        return id;
    }

    public String getNumCommande() {
        return numCommande;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public Integer getQuantite() {
        return quantite;
    }

    public Statut getStatut() {
        return statut;
    }
}
