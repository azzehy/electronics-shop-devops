package ms.ensaj.serviceproduit.repository;

import ms.ensaj.serviceproduit.model.Produit;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ProduitRepository extends MongoRepository<Produit, String> {

    public Optional<Produit> findById(String id);

}