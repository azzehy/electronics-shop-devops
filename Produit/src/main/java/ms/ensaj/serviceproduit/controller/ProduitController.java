package ms.ensaj.serviceproduit.controller;

import lombok.RequiredArgsConstructor;
import ms.ensaj.serviceproduit.dto.ProduitRequest;
import ms.ensaj.serviceproduit.dto.ProduitResponse;
import ms.ensaj.serviceproduit.model.Produit;
import ms.ensaj.serviceproduit.service.ImageUploadService;
import ms.ensaj.serviceproduit.service.ProduitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/produit")
@RequiredArgsConstructor
public class ProduitController {

    @Autowired
    private final ProduitService produitService;
    @Autowired
    private final ImageUploadService imageUploadService;
    private static final Logger log =
            LoggerFactory.getLogger(ProduitController.class);

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public void createProduit(
            @RequestParam String libelle,
            @RequestParam String description,
            @RequestParam Double prix,
            @RequestParam(required = false) MultipartFile image) throws IOException {

        String imageUrl = null;
        if (image != null && !image.isEmpty()) {
            imageUrl = imageUploadService.uploadImage(image);
        }
        log.info("IMAGE URL FROM CLOUDINARY = {}", imageUrl);


        ProduitRequest request = new ProduitRequest(libelle,description, imageUrl,  prix);
        produitService.createProduit(request);
    }

    @GetMapping
    public List<ProduitResponse> getAllProduits() {
        return produitService.getAllProduit();
    }

    /**
     * GET /api/produit?id=a&id=b : only these products (unknown ids are simply absent).
     * Used by Commande to read the REAL prices when an order is placed, instead of trusting
     * the prices sent by the browser.
     */
    @GetMapping(params = "id")
    public List<ProduitResponse> getProduits(@RequestParam("id") List<String> ids) {
        return produitService.getProduits(ids);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public void deleteProduit(@PathVariable String id) {
        this.produitService.deleteProduit(id);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ProduitResponse updateProduit(
            @PathVariable String id,
            @RequestBody ProduitRequest produitRequest) {
        return produitService.updateProduit(id, produitRequest);
    }
}
