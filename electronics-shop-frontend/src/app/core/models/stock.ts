/** Stock of one product, as returned by the Catalogue service (skuCode = product id). */
export interface StockInfo {
  skuCode: string;
  quantite: number;
  estEnStock: boolean;
}
