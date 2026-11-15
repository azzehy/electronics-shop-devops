package ms.ensaj.catalogue.service;


import ms.ensaj.catalogue.dto.CatalogueReponse;
import ms.ensaj.catalogue.repository.CatalogueRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class CatalogueService {

    @Autowired
    private final CatalogueRepository catalogueRepository;

    public CatalogueService(CatalogueRepository catalogueRepository) {
        this.catalogueRepository = catalogueRepository;
    }


    @Transactional(readOnly = true)
    //indique que la méthode ou la classe annotée devrait être exécutée dans une transaction qui est en mode lecture seule
    public boolean estEnStocke(String skuCode){
        return catalogueRepository.findBySkuCode(skuCode).isPresent();
    }

    @Transactional(readOnly = true)
    public List<CatalogueReponse> estEnStocke(List<String> skuCodes ){
        return catalogueRepository.findBySkuCodeIn(skuCodes).stream()
                .map(catalogue -> {
                    CatalogueReponse response = new CatalogueReponse();
                    response.setSkuCode(catalogue.getSkuCode());
                    response.setEstEnStock(catalogue.getQuantite() > 0);
                    return response;
                })
                .toList();
    }
}
