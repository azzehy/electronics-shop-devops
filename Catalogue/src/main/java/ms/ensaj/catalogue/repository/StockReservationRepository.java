package ms.ensaj.catalogue.repository;

import ms.ensaj.catalogue.model.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {

    List<StockReservation> findByNumCommande(String numCommande);

    /**
     * Flips ONE reservation from RESERVEE to LIBEREE, only if it is still RESERVEE.
     * Returns 1 if this call did the flip, 0 if it was already released.
     * Two releases arriving together: only one gets 1, so the stock is given back once.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update StockReservation r set r.statut = ms.ensaj.catalogue.model.StockReservation.Statut.LIBEREE "
            + "where r.id = :id and r.statut = ms.ensaj.catalogue.model.StockReservation.Statut.RESERVEE")
    int marquerLiberee(@Param("id") Long id);
}
