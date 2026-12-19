

export interface ArticleLigneCommande {

  skuCode: string;
  // No price: the server reads the real price from the Produit service.
  quantite: number;
}
