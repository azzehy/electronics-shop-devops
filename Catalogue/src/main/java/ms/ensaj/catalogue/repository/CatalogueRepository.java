package ms.ensaj.catalogue.repository;

import ms.ensaj.catalogue.model.Catalogue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CatalogueRepository extends JpaRepository<Catalogue, Long> {

    Optional<Catalogue> findBySkuCode(String skuCode);

    List<Catalogue> findBySkuCodeIn(List<String> skuCode);

    /**
     * Takes stock ONLY if enough is left, in one SQL statement:
     *   UPDATE t_catalogue SET quantite = quantite - ? WHERE sku_code = ? AND quantite >= ?
     * Returns the number of rows changed: 1 = reserved, 0 = not enough stock (or unknown product).
     *
     * Why not "read the quantity, check it in Java, then save"? Two orders for the last unit
     * would both read 1, both pass the check, and both save: the shop sells 2 of 1.
     * Here MySQL locks the row during the UPDATE: the second order waits, then re-checks
     * the condition against the NEW value (0) and changes nothing.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Catalogue c set c.quantite = c.quantite - :quantite "
            + "where c.skuCode = :skuCode and c.quantite >= :quantite")
    int retirerSiDisponible(@Param("skuCode") String skuCode, @Param("quantite") int quantite);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Catalogue c set c.quantite = c.quantite + :quantite where c.skuCode = :skuCode")
    int remettre(@Param("skuCode") String skuCode, @Param("quantite") int quantite);
}
