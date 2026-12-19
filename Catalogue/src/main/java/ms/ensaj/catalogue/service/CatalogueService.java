package ms.ensaj.catalogue.service;

import ms.ensaj.catalogue.dto.ArticleReservation;
import ms.ensaj.catalogue.dto.CatalogueReponse;
import ms.ensaj.catalogue.dto.ReservationRequest;
import ms.ensaj.catalogue.exception.ReservationDejaLibereeException;
import ms.ensaj.catalogue.exception.StockInsuffisantException;
import ms.ensaj.catalogue.model.Catalogue;
import ms.ensaj.catalogue.model.StockReservation;
import ms.ensaj.catalogue.repository.CatalogueRepository;
import ms.ensaj.catalogue.repository.StockReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class CatalogueService {

    private final CatalogueRepository catalogueRepository;
    private final StockReservationRepository reservationRepository;

    public CatalogueService(CatalogueRepository catalogueRepository,
                            StockReservationRepository reservationRepository) {
        this.catalogueRepository = catalogueRepository;
        this.reservationRepository = reservationRepository;
    }

    /** Stock of each requested product. Unknown products are reported as "0, not in stock". */
    @Transactional(readOnly = true)
    public List<CatalogueReponse> etatDuStock(List<String> skuCodes) {
        Map<String, Integer> connus = catalogueRepository.findBySkuCodeIn(skuCodes).stream()
                .collect(Collectors.toMap(Catalogue::getSkuCode, Catalogue::getQuantite));
        return skuCodes.stream()
                .distinct()
                .map(sku -> {
                    int quantite = connus.getOrDefault(sku, 0);
                    return new CatalogueReponse(sku, quantite, quantite > 0);
                })
                .toList();
    }

    /** Admin: set the number of units of a product (creates the stock row the first time). */
    @Transactional
    public CatalogueReponse definirStock(String skuCode, int quantite) {
        Catalogue stock = catalogueRepository.findBySkuCode(skuCode)
                .orElseGet(() -> new Catalogue(skuCode, 0));
        stock.setQuantite(quantite);
        catalogueRepository.save(stock);
        return new CatalogueReponse(skuCode, quantite, quantite > 0);
    }

    /**
     * Reserves ALL the articles of an order, or NONE of them.
     *
     * - All or none: everything runs in one transaction. If any product is short, we throw,
     *   and the transaction rolls back the units already taken for the other products.
     * - Idempotent: if this order number already reserved, we return without touching the stock.
     * - No overselling: each product is taken with a conditional UPDATE (see the repository).
     */
    @Transactional
    public void reserver(ReservationRequest request) {
        String numCommande = request.numCommande();

        List<StockReservation> existantes = reservationRepository.findByNumCommande(numCommande);
        if (!existantes.isEmpty()) {
            boolean dejaLiberee = existantes.stream()
                    .anyMatch(r -> r.getStatut() == StockReservation.Statut.LIBEREE);
            if (dejaLiberee) {
                throw new ReservationDejaLibereeException(numCommande);
            }
            return;   // same request again (a retry): already done, nothing to do
        }

        // Merge duplicate lines (2 lines "p1 x1" = "p1 x2"), and sort by SKU.
        // Sorting matters: two orders locking rows in the same order cannot deadlock each other.
        Map<String, Integer> parProduit = request.articles().stream()
                .collect(Collectors.toMap(ArticleReservation::skuCode, ArticleReservation::quantite,
                        Integer::sum, TreeMap::new));

        // 1) Claim the idempotency key FIRST. If the same order is being reserved right now by
        //    another request, the unique constraint (numCommande, skuCode) makes one of them fail.
        List<StockReservation> lignes = parProduit.entrySet().stream()
                .map(e -> new StockReservation(numCommande, e.getKey(), e.getValue()))
                .toList();
        reservationRepository.saveAllAndFlush(lignes);

        // 2) Take the stock. Collect every short product so the user learns all of them at once.
        List<String> manquants = new ArrayList<>();
        parProduit.forEach((sku, quantite) -> {
            if (catalogueRepository.retirerSiDisponible(sku, quantite) == 0) {
                manquants.add(sku);   // unknown product, or not enough units
            }
        });
        if (!manquants.isEmpty()) {
            throw new StockInsuffisantException(manquants);   // rollback: nothing was reserved
        }
    }

    /** True if this order number holds an active reservation (used after a duplicate-key race). */
    @Transactional(readOnly = true)
    public boolean estReservee(String numCommande) {
        return reservationRepository.findByNumCommande(numCommande).stream()
                .anyMatch(r -> r.getStatut() == StockReservation.Statut.RESERVEE);
    }

    /**
     * Gives the units of an order back (called by Commande when it could not save the order).
     * Idempotent: releasing twice, or releasing an unknown order, changes nothing.
     */
    @Transactional
    public void liberer(String numCommande) {
        for (StockReservation reservation : reservationRepository.findByNumCommande(numCommande)) {
            // Only the call that flips RESERVEE -> LIBEREE gives the units back.
            if (reservationRepository.marquerLiberee(reservation.getId()) == 1) {
                catalogueRepository.remettre(reservation.getSkuCode(), reservation.getQuantite());
            }
        }
    }
}
