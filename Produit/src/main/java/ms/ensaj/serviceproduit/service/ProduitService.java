package ms.ensaj.serviceproduit.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ms.ensaj.serviceproduit.controller.ProduitController;
import ms.ensaj.serviceproduit.dto.ProduitRequest;
import ms.ensaj.serviceproduit.dto.ProduitResponse;
import ms.ensaj.serviceproduit.model.Produit;
import ms.ensaj.serviceproduit.repository.ProduitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor

public class ProduitService {


    private final ProduitRepository produitRepository;
    private static final Logger log =
            LoggerFactory.getLogger(ProduitService.class);

    public void createProduit(ProduitRequest produitRequest){

        Double prix = produitRequest.getPrix();
        double prixValue = (prix != null) ? prix : 0.0;

        Produit produit = new Produit(
                produitRequest.getLibelle(),
                produitRequest.getDescription(),
                produitRequest.getImageUrl(),
                produitRequest.getPrix()
        );
        produitRepository.save(produit);
        log.info("le Produit {} est enregistré",produit.getId());
        log.info("IMAGE URL IN REQUEST = {}", produitRequest.getImageUrl());

    }

    public ProduitResponse updateProduit(String id, ProduitRequest produitRequest) {
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produit avec id " + id + " introuvable"));

        // Update fields
        produit.setLibelle(produitRequest.getLibelle());
        produit.setDescription(produitRequest.getDescription());
        produit.setPrix(produitRequest.getPrix());

        // Save and return
        Produit updatedProduit = produitRepository.save(produit);
        log.info("le Produit {} est mis à jour", updatedProduit.getId());

        return mapToProduitResponse(updatedProduit);
    }

    public void deleteProduit(String id) {
        produitRepository.deleteById(id);
    }

    public List<ProduitResponse> getAllProduit(){
        List<Produit> produits = this.produitRepository.findAll();

        return produits.stream().map(this::mapToProduitResponse).toList();
    }
    public List<ProduitResponse> getProduits(List<String> ids) {
        List<ProduitResponse> produits = new java.util.ArrayList<>();
        produitRepository.findAllById(ids).forEach(p -> produits.add(mapToProduitResponse(p)));
        return produits;
    }

    private ProduitResponse mapToProduitResponse(Produit produit) {
        return new ProduitResponse(
            produit.getId(),
            produit.getLibelle(),
            produit.getDescription(),
                produit.getPrix(),
                produit.getImageUrl()

    );
    }
}
