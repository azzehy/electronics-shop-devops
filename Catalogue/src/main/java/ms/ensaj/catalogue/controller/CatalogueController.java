package ms.ensaj.catalogue.controller;

import ms.ensaj.catalogue.dto.CatalogueReponse;
import ms.ensaj.catalogue.service.CatalogueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/catalogue")
public class CatalogueController {

    @Autowired
    private final CatalogueService catalogueService;

    public CatalogueController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @GetMapping()
    @ResponseStatus(HttpStatus.OK)
    public List<CatalogueReponse> estEnStocke(@RequestParam List<String> skuCode) {
        return catalogueService.estEnStocke(skuCode);
    }
}