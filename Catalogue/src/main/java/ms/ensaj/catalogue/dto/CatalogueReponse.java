package ms.ensaj.catalogue.dto;

import lombok.Builder;

@Builder
public class CatalogueReponse {
    private String skuCode;
    private Boolean estEnStock;

    public CatalogueReponse() {
    }

    public CatalogueReponse(String skuCode, Boolean estEnStock) {
        this.skuCode = skuCode;
        this.estEnStock = estEnStock;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public Boolean getEstEnStock() {
        return estEnStock;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public void setEstEnStock(Boolean estEnStock) {
        this.estEnStock = estEnStock;
    }
}