import { ArticleLigneCommande } from './article-commande';

export interface CommandeRequest {
  articleLigneCommandeDtoList: ArticleLigneCommande[];
  nom: string;
  prenom: string;
  email: string;
}

/** 201 answer of Commande: the order number of the placed order. */
export interface CommandeReponse {
  numCommande: string;
  total: number;      // what the server charged, from its own prices
  message: string;
}
